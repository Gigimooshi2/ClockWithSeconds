package com.suit.flashlight;

import android.content.Context;
import android.content.SharedPreferences;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

/**
 * The phone's torch, one for the whole app: the screen and the widget both drive this.
 * Needs no permission. The torch belongs to the process that lit it, so it stays on after
 * the screen is left for as long as Android keeps the app in memory.
 */
final class Light {
    static final int STEADY = 0, SOS = 1, STROBE = 2;
    static final int SOS_UNIT_MS = 200;

    interface Listener {
        void onLightChanged();
    }

    private static Light instance;

    static synchronized Light get(Context c) {
        if (instance == null) instance = new Light(c.getApplicationContext());
        return instance;
    }

    private final Context app;
    private final SharedPreferences prefs;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Listener> listeners = new ArrayList<>();
    private CameraManager cm;
    private String camId;
    private int maxLevel = 1;

    private Handler blink;
    private volatile int generation;

    private boolean active;       // the user wants light (steady or a pattern)
    private boolean known;        // the system has told us the torch's state at least once
    private boolean pendingToggle;
    private boolean failed;       // the last try to light it was refused
    private boolean patternRunning;
    private volatile boolean lastWritten;
    private volatile long lastWriteAt = -10_000;
    private int mode = STEADY;
    private int level;
    private int strobeHz;

    private Light(Context app) {
        this.app = app;
        prefs = app.getSharedPreferences("flashlight", Context.MODE_PRIVATE);
        strobeHz = Math.max(1, Math.min(10, prefs.getInt("strobe_hz", 2)));
        try {
            cm = (CameraManager) app.getSystemService(Context.CAMERA_SERVICE);
            findCamera();
        } catch (RuntimeException e) {
            camId = null;
        } catch (Exception e) {
            camId = null;
        }
        level = Math.max(1, Math.min(maxLevel, prefs.getInt("level", maxLevel)));
        if (camId != null) {
            try {
                cm.registerTorchCallback(new CameraManager.TorchCallback() {
                    @Override
                    public void onTorchModeChanged(String id, boolean enabled) {
                        if (id.equals(camId)) torchReported(enabled);
                    }

                    @Override
                    public void onTorchModeUnavailable(String id) {
                        if (id.equals(camId)) torchTaken();
                    }
                }, main);
            } catch (RuntimeException ignored) {
            }
        }
    }

    /** The back camera's flash if there is one, else any camera with a flash. */
    private void findCamera() throws Exception {
        if (cm == null) return;
        String any = null;
        for (String id : cm.getCameraIdList()) {
            CameraCharacteristics ch = cm.getCameraCharacteristics(id);
            Boolean flash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            if (flash == null || !flash) continue;
            Integer facing = ch.get(CameraCharacteristics.LENS_FACING);
            if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) {
                any = id;
                break;
            }
            if (any == null) any = id;
        }
        camId = any;
        if (camId != null && Build.VERSION.SDK_INT >= 33) {
            Integer max = cm.getCameraCharacteristics(camId)
                    .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL);
            if (max != null && max > 1) maxLevel = max;
        }
    }

    boolean hasFlash() { return camId != null; }
    boolean isActive() { return active; }
    boolean hasFailed() { return failed; }
    int mode() { return mode; }
    /** More than 1 where the phone can dim its torch (Android 13 and up, on some phones). */
    int maxLevel() { return maxLevel; }
    int level() { return level; }
    int strobeHz() { return strobeHz; }

    void addListener(Listener l) { if (!listeners.contains(l)) listeners.add(l); }
    void removeListener(Listener l) { listeners.remove(l); }

    /** Light on or off, in the mode chosen. False when the phone refused. */
    boolean setActive(boolean on) {
        pendingToggle = false;
        stopPattern();
        failed = false;
        if (!on) {
            active = false;
            write(false);
            changed();
            return true;
        }
        if (camId == null) {
            active = false;
            failed = true;
            changed();
            return false;
        }
        if (mode == STEADY) {
            active = write(true);
            failed = !active;
        } else {
            active = true;
            startPattern();
        }
        changed();
        return active;
    }

    /** For the widget: the other state, once the system has said which state it is in. */
    void toggle() {
        if (known || camId == null) {
            setActive(!active);
            return;
        }
        pendingToggle = true;
        main.postDelayed(() -> {
            if (pendingToggle) setActive(!active);
        }, 400);
    }

    void setMode(int m) {
        if (m == mode) return;
        mode = m;
        if (active) setActive(true);
        else changed();
    }

    void setLevel(int l) {
        level = Math.max(1, Math.min(maxLevel, l));
        prefs.edit().putInt("level", level).apply();
        if (active && mode == STEADY) write(true);
    }

    void setStrobeHz(int hz) {
        strobeHz = Math.max(1, Math.min(10, hz));
        prefs.edit().putInt("strobe_hz", strobeHz).apply();
        if (active && mode == STROBE) startPattern();
    }

    // The system's word on the torch: how a change from the quick-settings tile arrives.
    // Echoes of our own writes arrive here too, late and out of step while blinking, so only
    // a report that differs from our last write, well after it, counts as someone else's.
    private void torchReported(boolean enabled) {
        known = true;
        boolean settled = SystemClock.uptimeMillis() - lastWriteAt > 1000;
        if (!patternRunning && settled && enabled != lastWritten) {
            lastWritten = enabled;
            if (active != enabled) {
                active = enabled;
                if (enabled) failed = false;
                changed();
            }
        }
        if (pendingToggle) setActive(!active);
    }

    // The camera is in use by something else: the torch cannot be lit now.
    private void torchTaken() {
        known = true;
        if (active) {
            stopPattern();
            active = false;
            failed = true;
            changed();
        }
        if (pendingToggle) setActive(true);
    }

    private synchronized boolean write(boolean on) {
        if (camId == null) return false;
        try {
            if (on && maxLevel > 1 && Build.VERSION.SDK_INT >= 33) {
                cm.turnOnTorchWithStrengthLevel(camId, level);
            } else {
                cm.setTorchMode(camId, on);
            }
            lastWritten = on;
            lastWriteAt = SystemClock.uptimeMillis();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private synchronized boolean writeIfCurrent(int gen, boolean on) {
        return gen != generation || write(on);
    }

    private synchronized void stopPattern() {
        generation++;
        patternRunning = false;
        if (blink != null) blink.removeCallbacksAndMessages(null);
    }

    private void startPattern() {
        stopPattern();
        if (blink == null) {
            HandlerThread t = new HandlerThread("blink");
            t.start();
            blink = new Handler(t.getLooper());
        }
        patternRunning = true;
        final int gen = generation;
        final int[] ms = mode == SOS ? Pattern.sos(SOS_UNIT_MS) : Pattern.strobe(strobeHz);
        blink.post(new Runnable() {
            int i;

            @Override
            public void run() {
                if (gen != generation) return;
                if (!writeIfCurrent(gen, i % 2 == 0)) {
                    main.post(() -> {
                        if (gen != generation) return;
                        stopPattern();
                        active = false;
                        failed = true;
                        changed();
                    });
                    return;
                }
                blink.postDelayed(this, ms[i]);
                i = (i + 1) % ms.length;
            }
        });
    }

    private void changed() {
        for (Listener l : new ArrayList<>(listeners)) l.onLightChanged();
        ToggleWidget.refresh(app);
    }
}
