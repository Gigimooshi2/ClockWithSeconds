package com.suit.poojabell;

import android.content.SharedPreferences;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Locale;

/**
 * A bell for pooja and aarti: tap or shake to ring it, or let it ring by itself for a few
 * minutes while your hands are busy with the aarti plate.
 */
public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private static final int MENU_PRIVACY = 1;
    private static final int[] MINUTES = {1, 3, 5, 10};
    /** Gap between strikes while ringing by itself: quick for the hand bell, slow for the big one. */
    private static final long HAND_GAP_MS = 300, TEMPLE_GAP_MS = 1600;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private SoundPool sounds;
    private int handSound, templeSound;
    private BellView bell;
    private Button aartiButton, minutesButton;
    private TextView aartiLabel;
    private SensorManager sensors;
    private AdView adView;

    private boolean temple, shakeOn;
    private int minutesIndex;
    private long aartiEndsAt;       // 0 when not ringing by itself (elapsedRealtime clock)
    private long lastShake;
    private float lastX, lastY, lastZ;
    private boolean haveLast;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = getSharedPreferences("bell", MODE_PRIVATE);
        temple = prefs.getBoolean("temple", false);
        shakeOn = prefs.getBoolean("shake", false);
        minutesIndex = Math.min(MINUTES.length - 1, Math.max(0, prefs.getInt("minutes", 1)));

        sounds = new SoundPool.Builder().setMaxStreams(8)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .build();
        handSound = sounds.load(this, R.raw.bell_hand, 1);
        templeSound = sounds.load(this, R.raw.bell_temple, 1);

        bell = findViewById(R.id.bell);
        bell.setTemple(temple);
        bell.setOnClickListener(v -> ring());

        RadioGroup kind = findViewById(R.id.kind);
        kind.check(temple ? R.id.kindTemple : R.id.kindHand);
        kind.setOnCheckedChangeListener((g, id) -> {
            temple = id == R.id.kindTemple;
            bell.setTemple(temple);
            prefs.edit().putBoolean("temple", temple).apply();
            ring();
        });

        sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
        CheckBox shake = findViewById(R.id.shake);
        shake.setChecked(shakeOn);
        shake.setOnCheckedChangeListener((b, on) -> {
            shakeOn = on;
            prefs.edit().putBoolean("shake", on).apply();
            listenForShakes(on);
        });

        aartiLabel = findViewById(R.id.aartiLabel);
        minutesButton = findViewById(R.id.minutes);
        aartiButton = findViewById(R.id.aarti);
        minutesButton.setOnClickListener(v -> {
            minutesIndex = (minutesIndex + 1) % MINUTES.length;
            prefs.edit().putInt("minutes", minutesIndex).apply();
            showAarti();
        });
        aartiButton.setOnClickListener(v -> {
            if (aartiEndsAt == 0) startAarti(); else stopAarti();
        });
        showAarti();

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void ring() {
        sounds.play(temple ? templeSound : handSound, 1f, 1f, 1, 0, 1f);
        bell.ring();
        findViewById(R.id.hint).setVisibility(View.INVISIBLE);
    }

    // ------------------------------------------------------------------ ringing by itself

    private final Runnable strike = new Runnable() {
        @Override
        public void run() {
            if (aartiEndsAt == 0) return;
            if (SystemClock.elapsedRealtime() >= aartiEndsAt) {
                stopAarti();
                return;
            }
            ring();
            showAarti();
            handler.postDelayed(this, temple ? TEMPLE_GAP_MS : HAND_GAP_MS);
        }
    };

    private void startAarti() {
        aartiEndsAt = SystemClock.elapsedRealtime() + MINUTES[minutesIndex] * 60_000L;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.post(strike);
        showAarti();
    }

    private void stopAarti() {
        aartiEndsAt = 0;
        handler.removeCallbacks(strike);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        showAarti();
    }

    private void showAarti() {
        boolean running = aartiEndsAt != 0;
        aartiButton.setText(running ? R.string.stop : R.string.start);
        minutesButton.setEnabled(!running);
        minutesButton.setText(getString(R.string.minutes, MINUTES[minutesIndex]));
        if (running) {
            long left = Math.max(0, aartiEndsAt - SystemClock.elapsedRealtime() + 999) / 1000;
            aartiLabel.setText(String.format(Locale.US, "%d:%02d", left / 60, left % 60));
        } else {
            aartiLabel.setText(R.string.aarti);
        }
    }

    // ------------------------------------------------------------------ shake to ring

    private void listenForShakes(boolean on) {
        if (sensors == null) return;
        sensors.unregisterListener(this);
        haveLast = false;
        Sensor accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (on && accel != null) sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        float x = e.values[0], y = e.values[1], z = e.values[2];
        if (haveLast) {
            // A flick of the wrist changes the reading sharply between two samples.
            float jolt = Math.abs(x - lastX) + Math.abs(y - lastY) + Math.abs(z - lastZ);
            long now = SystemClock.elapsedRealtime();
            if (jolt > 14f && now - lastShake > 220) {
                lastShake = now;
                ring();
            }
        }
        lastX = x; lastY = y; lastZ = z;
        haveLast = true;
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    // ------------------------------------------------------------------ plumbing

    @Override
    protected void onPause() {
        // The bell only rings while the app is on screen.
        if (aartiEndsAt != 0) stopAarti();
        listenForShakes(false);
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        listenForShakes(shakeOn);
        if (adView != null) adView.resume();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(strike);
        if (sounds != null) sounds.release();
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, MENU_PRIVACY, 0, R.string.privacy_settings);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_PRIVACY) {
            AdsConsent.showPrivacyOptions(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
