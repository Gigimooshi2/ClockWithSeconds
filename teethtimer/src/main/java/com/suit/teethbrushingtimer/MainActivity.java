package com.suit.teethbrushingtimer;

import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    static final String EXTRA_START = "start";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AdView adView;
    private MouthView mouth;
    private TextView countdown, zoneLabel, status;
    private Button startButton;
    private RadioGroup duration;
    private ToneGenerator tone;

    private long totalMs = 120_000;
    private long remainingMs = totalMs;
    private long endAt = 0;          // elapsedRealtime when the timer ends, 0 when not running
    private int lastZone = -1;

    private final int[] zoneNames = {R.string.zone_top_left, R.string.zone_top_right, R.string.zone_bottom_right, R.string.zone_bottom_left};

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (endAt == 0) return;
            remainingMs = Math.max(0, endAt - SystemClock.elapsedRealtime());
            render();
            if (remainingMs == 0) finishSession();
            else handler.postDelayed(this, 50);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        mouth = findViewById(R.id.mouth);
        mouth.setAccent(ContextCompat.getColor(this, R.color.colorAccent));
        countdown = findViewById(R.id.countdown);
        zoneLabel = findViewById(R.id.zone);
        status = findViewById(R.id.status);
        startButton = findViewById(R.id.start);
        duration = findViewById(R.id.duration);

        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        duration.check(prefs.getBoolean("three", false) ? R.id.three : R.id.two);
        totalMs = duration.getCheckedRadioButtonId() == R.id.three ? 180_000 : 120_000;
        remainingMs = totalMs;
        duration.setOnCheckedChangeListener((g, id) -> {
            totalMs = id == R.id.three ? 180_000 : 120_000;
            prefs.edit().putBoolean("three", id == R.id.three).apply();
            reset();
        });

        startButton.setOnClickListener(v -> {
            if (endAt == 0) start(); else pause();
        });
        findViewById(R.id.reset).setOnClickListener(v -> reset());

        try {
            tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 80);
        } catch (RuntimeException e) {
            tone = null;
        }

        render();
        refreshStatus();
        countdown.post(() -> handleWidgetIntent(getIntent()));

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleWidgetIntent(intent);
    }

    /** The widget's start button opens the app and starts brushing straight away. */
    private void handleWidgetIntent(Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_START, false)) return;
        intent.removeExtra(EXTRA_START);
        reset();
        start();
    }

    private void start() {
        if (remainingMs <= 0) remainingMs = totalMs;
        endAt = SystemClock.elapsedRealtime() + remainingMs;
        startButton.setText(R.string.pause);
        duration.setEnabled(false);
        for (int i = 0; i < duration.getChildCount(); i++) duration.getChildAt(i).setEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private void pause() {
        remainingMs = Math.max(0, endAt - SystemClock.elapsedRealtime());
        endAt = 0;
        handler.removeCallbacks(tick);
        startButton.setText(R.string.resume);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void reset() {
        endAt = 0;
        handler.removeCallbacks(tick);
        remainingMs = totalMs;
        lastZone = -1;
        startButton.setText(R.string.start);
        for (int i = 0; i < duration.getChildCount(); i++) duration.getChildAt(i).setEnabled(true);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        render();
    }

    private void render() {
        long shown = (remainingMs + 999) / 1000;
        countdown.setText(String.format(Locale.US, "%d:%02d", shown / 60, shown % 60));
        long elapsed = totalMs - remainingMs;
        long zoneMs = totalMs / 4;
        boolean running = endAt != 0 || (remainingMs < totalMs && remainingMs > 0);
        if (!running && remainingMs == totalMs) {
            mouth.setState(-1, 0);
            zoneLabel.setText(R.string.ready);
            return;
        }
        int zone = (int) Math.min(3, elapsed / zoneMs);
        float progress = (elapsed - zone * zoneMs) / (float) zoneMs;
        mouth.setState(zone, progress);
        zoneLabel.setText(zoneNames[zone]);
        if (endAt != 0 && zone != lastZone) {
            if (lastZone != -1) signal(false);
            lastZone = zone;
        }
    }

    private void finishSession() {
        endAt = 0;
        handler.removeCallbacks(tick);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        mouth.setState(4, 0);
        zoneLabel.setText(R.string.done);
        countdown.setText("0:00");
        startButton.setText(R.string.again);
        remainingMs = 0;
        lastZone = -1;
        for (int i = 0; i < duration.getChildCount(); i++) duration.getChildAt(i).setEnabled(true);
        signal(true);
        Brushing.record(this);
        refreshStatus();
        AppWidget.updateAll(this);
    }

    /** A short beep and buzz to move to the next zone; a longer one when finished. */
    private void signal(boolean finished) {
        if (tone != null) tone.startTone(finished ? ToneGenerator.TONE_PROP_ACK : ToneGenerator.TONE_PROP_BEEP, finished ? 600 : 150);
        Vibrator vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vib == null || !vib.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= 26) {
            vib.vibrate(finished ? VibrationEffect.createWaveform(new long[]{0, 200, 120, 200, 120, 400}, -1)
                    : VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vib.vibrate(finished ? 700 : 150);
        }
    }

    private void refreshStatus() {
        status.setText(Brushing.status(this));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        if (adView != null) adView.resume();
    }

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(tick);
        if (tone != null) tone.release();
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    private static final int MENU_PRIVACY = 1001;
    private static final int MENU_WIDGET = 1002;

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, MENU_WIDGET, 0, R.string.add_widget);
        menu.add(0, MENU_PRIVACY, 1, R.string.privacy_settings);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        menu.findItem(MENU_WIDGET).setVisible(Build.VERSION.SDK_INT >= 26
                && getSystemService(android.appwidget.AppWidgetManager.class).isRequestPinAppWidgetSupported());
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_WIDGET && Build.VERSION.SDK_INT >= 26) {
            getSystemService(android.appwidget.AppWidgetManager.class).requestPinAppWidget(
                    new android.content.ComponentName(this, AppWidget.class), null, null);
            return true;
        }
        if (item.getItemId() == MENU_PRIVACY) {
            AdsConsent.showPrivacyOptions(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
