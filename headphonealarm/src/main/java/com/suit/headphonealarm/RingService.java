package com.suit.headphonealarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

/**
 * Rings the alarm. With headphones connected the sound plays as media, so it comes out of the
 * headphones only. Without them it either vibrates or rings on the speaker, as the user chose.
 * If the headphones come off while it rings, the sound stops at once instead of jumping to the speaker.
 */
public class RingService extends Service {

    static final String ACTION_RING = "com.suit.headphonealarm.service.RING";
    static final String ACTION_STOP = "com.suit.headphonealarm.service.STOP";
    static final String ACTION_SNOOZE = "com.suit.headphonealarm.service.SNOOZE";
    static final String ACTION_DONE = "com.suit.headphonealarm.DONE";
    private static final String CHANNEL = "alarm";
    private static final int NOTIFICATION_ID = 7;
    private static final long MAX_RING_MS = 10 * 60_000L;

    /** True while the alarm is ringing (the screens use it to show Stop). */
    static volatile boolean ringing;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AudioManager audio;
    private MediaPlayer player;
    private Vibrator vibrator;
    private PowerManager.WakeLock wakeLock;
    private int savedVolume = -1;
    private boolean onHeadphones;
    /** The alarm that is ringing now. */
    private int alarmId = -1;
    private float fade;

    private final AudioManager.OnAudioFocusChangeListener focus = change -> { };
    private final Runnable timeout = () -> finish(false);
    private final Runnable fadeIn = new Runnable() {
        @Override public void run() {
            if (player == null) return;
            fade = Math.min(1f, fade + 0.05f);
            player.setVolume(fade, fade);
            if (fade < 1f) handler.postDelayed(this, 500);
        }
    };
    private final BroadcastReceiver noisy = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { routeChanged(); }
    };
    private final AudioDeviceCallback devices = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] added) { routeChanged(); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) { routeChanged(); }
    };

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_RING.equals(action)) {
            int id = intent.getIntExtra(Alarms.EXTRA_ID, -1);
            if (ringing) {
                // A second alarm came due while one is ringing: the ring that is playing counts for both.
                startForegroundCompat();
                if (id != alarmId) Alarms.afterRing(this, id, false);
            } else {
                alarmId = id;
                ring();
            }
        } else {
            finish(ACTION_SNOOZE.equals(action));
        }
        return START_NOT_STICKY;
    }

    private void ring() {
        ringing = true;
        startForegroundCompat();
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "headphonealarm:ring");
            wakeLock.acquire(MAX_RING_MS + 10_000);
        }
        ContextCompat.registerReceiver(this, noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        if (audio != null) audio.registerAudioDeviceCallback(devices, handler);
        // Pauses music or a podcast while the alarm rings.
        if (audio != null) audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT);
        onHeadphones = Headphones.connected(this);
        startOutput();
        handler.postDelayed(timeout, MAX_RING_MS);
        // If the app is on screen, go straight to the Stop screen (otherwise the notification opens it).
        try {
            startActivity(new Intent(this, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
        } catch (RuntimeException ignored) {
        }
    }

    /** Headphones were plugged in or pulled out while ringing. */
    private void routeChanged() {
        if (!ringing) return;
        boolean now = Headphones.connected(this);
        if (now == onHeadphones) return;
        onHeadphones = now;
        stopOutput();
        startOutput();
    }

    private void startOutput() {
        boolean speaker = Alarms.prefs(this).getBoolean("speakerFallback", false);
        if (onHeadphones) {
            if (audio != null) {
                int max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
                int want = Math.max(1, Math.round(max * Alarms.prefs(this).getInt("volume", 60) / 100f));
                savedVolume = audio.getStreamVolume(AudioManager.STREAM_MUSIC);
                try {
                    audio.setStreamVolume(AudioManager.STREAM_MUSIC, want, 0);
                } catch (SecurityException ignored) {   // Do Not Disturb can forbid volume changes
                }
            }
            play(AudioAttributes.USAGE_MEDIA, true);
        } else if (speaker) {
            play(AudioAttributes.USAGE_ALARM, false);
        } else {
            vibrate();
        }
    }

    private void play(int usage, boolean gentle) {
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(usage)
                    .setContentType(usage == AudioAttributes.USAGE_MEDIA ? AudioAttributes.CONTENT_TYPE_MUSIC
                            : AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(this, Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.alarm));
            player.setLooping(true);
            player.prepare();
            fade = gentle ? 0.15f : 1f;
            player.setVolume(fade, fade);
            player.start();
            if (gentle) handler.postDelayed(fadeIn, 500);
        } catch (Exception e) {
            player = null;
            vibrate();
        }
    }

    private void vibrate() {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        long[] pattern = {0, 600, 400, 600, 900};
        if (Build.VERSION.SDK_INT >= 26) {
            AudioAttributes attrs = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build();
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs);
        } else {
            vibrator.vibrate(pattern, 0);
        }
    }

    private void stopOutput() {
        handler.removeCallbacks(fadeIn);
        if (player != null) {
            try { player.stop(); } catch (IllegalStateException ignored) { }
            player.release();
            player = null;
        }
        if (vibrator != null) vibrator.cancel();
        if (savedVolume >= 0 && audio != null) {
            try {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, savedVolume, 0);
            } catch (SecurityException ignored) {
            }
            savedVolume = -1;
        }
    }

    private void finish(boolean snooze) {
        if (ringing) {
            ringing = false;
            handler.removeCallbacks(timeout);
            stopOutput();
            try { unregisterReceiver(noisy); } catch (IllegalArgumentException ignored) { }
            if (audio != null) {
                audio.unregisterAudioDeviceCallback(devices);
                audio.abandonAudioFocus(focus);
            }
            if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
            Alarms.afterRing(this, alarmId, snooze);
            sendBroadcast(new Intent(ACTION_DONE).setPackage(getPackageName()));
        }
        stopForegroundCompat();
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (ringing) finish(false);
        super.onDestroy();
    }

    /** Shows the alarm notification and keeps the service alive; never lets a refusal stop the ring. */
    private void startForegroundCompat() {
        try {
            showNotification();
        } catch (RuntimeException ignored) {
        }
    }

    private void showNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, getString(R.string.channel), NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(ch);
        }
        int immutable = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent open = PendingIntent.getActivity(this, 10,
                new Intent(this, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP), immutable);
        PendingIntent stop = PendingIntent.getService(this, 11, new Intent(this, RingService.class).setAction(ACTION_STOP), immutable);
        PendingIntent snooze = PendingIntent.getService(this, 12, new Intent(this, RingService.class).setAction(ACTION_SNOOZE), immutable);
        Notification n = new NotificationCompat.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.ringing))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setSilent(true)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .addAction(0, getString(R.string.stop), stop)
                .addAction(0, getString(R.string.snooze, Alarms.SNOOZE_MINUTES), snooze)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED);
        } else {
            startForeground(NOTIFICATION_ID, n);
        }
    }

    private void stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
    }
}
