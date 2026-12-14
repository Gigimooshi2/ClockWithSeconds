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
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

public class MainActivity extends AppCompatActivity {

    static final String EXTRA_START = "start";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AdView adView;
    private MouthView mouth;
    private TextView countdown, zoneLabel, status;
    private Button startButton;
    private RadioGroup duration;
    private RadioButton customButton;
    private ToneGenerator tone;
    private SharedPreferences prefs;

    /** How long "Get ready" shows after the widget's start button, before the brushing time begins. */
    static final long GET_READY_MS = 3000;

    private int customSec = Session.CUSTOM_DEFAULT_SEC;
    private boolean countUp;
    private long totalMs = 120_000;
    private long remainingMs = totalMs;
    private long endAt = 0;          // elapsedRealtime when the timer ends, 0 when not running
    private long readyAt = 0;        // elapsedRealtime when "Get ready" ends and brushing starts, 0 when not waiting
    private int lastZone = -1;
    int zoneCues, endCues;           // how many cues were given since the app opened (for the tests)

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

    /** Counts "Get ready" down. None of it is brushing time: the timer starts, full, when it ends. */
    private final Runnable getReady = new Runnable() {
        @Override public void run() {
            if (readyAt == 0) return;
            long left = readyAt - SystemClock.elapsedRealtime();
            if (left <= 0) {
                readyAt = 0;
                start();
            } else {
                zoneLabel.setText(getString(R.string.get_ready, (left + 999) / 1000));
                handler.postDelayed(this, 50);
            }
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

        customButton = findViewById(R.id.custom);

        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        // "three" is how versions up to 1.2 remembered the choice
        int mode = prefs.getInt("mode", prefs.getBoolean("three", false) ? Session.MODE_THREE : Session.MODE_TWO);
        customSec = Session.clampCustom(prefs.getInt("customSec", Session.CUSTOM_DEFAULT_SEC));
        countUp = prefs.getBoolean("countUp", false);
        customButton.setText(getString(R.string.custom_time, Session.clock(customSec)));
        duration.check(mode == Session.MODE_CUSTOM ? R.id.custom : mode == Session.MODE_THREE ? R.id.three : R.id.two);
        totalMs = Session.totalMs(mode, customSec);
        remainingMs = totalMs;
        duration.setOnCheckedChangeListener((g, id) -> {
            int m = modeOf(id);
            totalMs = Session.totalMs(m, customSec);
            prefs.edit().putInt("mode", m).putBoolean("three", m == Session.MODE_THREE).apply();
            reset();
        });
        // a tap on Custom, also when it is already chosen, asks for the time
        customButton.setOnClickListener(v -> askCustomTime());

        SwitchCompat direction = findViewById(R.id.countUp);
        direction.setChecked(countUp);
        direction.setOnCheckedChangeListener((b, checked) -> {
            countUp = checked;
            prefs.edit().putBoolean("countUp", checked).apply();
            if (remainingMs == 0 && endAt == 0) countdown.setText(Session.shown(totalMs, 0, countUp));
            else render();
        });

        startButton.setOnClickListener(v -> {
            if (readyAt != 0) reset();
            else if (endAt == 0) start();
            else pause();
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
        // The app is still opening and the brush is not in the mouth yet: wait a moment first, so that none
        // of the brushing time is lost. The start beep says when to begin.
        readyAt = SystemClock.elapsedRealtime() + GET_READY_MS;
        startButton.setText(R.string.cancel);
        setDurationEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        handler.post(getReady);
    }

    private static int modeOf(int radioId) {
        return radioId == R.id.custom ? Session.MODE_CUSTOM : radioId == R.id.three ? Session.MODE_THREE : Session.MODE_TWO;
    }

    private void setDurationEnabled(boolean enabled) {
        duration.setEnabled(enabled);
        for (int i = 0; i < duration.getChildCount(); i++) duration.getChildAt(i).setEnabled(enabled);
    }

    /** Asks for the custom brushing time in minutes and seconds, and remembers it. */
    private void askCustomTime() {
        NumberPicker minutes = new NumberPicker(this), seconds = new NumberPicker(this);
        minutes.setMinValue(0);
        minutes.setMaxValue(Session.CUSTOM_MAX_SEC / 60);
        minutes.setValue(customSec / 60);
        minutes.setWrapSelectorWheel(false);
        seconds.setMinValue(0);
        seconds.setMaxValue(59);
        seconds.setValue(customSec % 60);
        seconds.setFormatter(v -> String.format(java.util.Locale.US, "%02d", v));
        TextView minLabel = new TextView(this), secLabel = new TextView(this);
        minLabel.setText(R.string.unit_min);
        secLabel.setText(R.string.unit_sec);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);
        minLabel.setPadding(pad / 2, 0, pad * 2, 0);
        secLabel.setPadding(pad / 2, 0, 0, 0);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(android.view.Gravity.CENTER);
        row.setPadding(pad, pad, pad, 0);
        row.addView(minutes);
        row.addView(minLabel);
        row.addView(seconds);
        row.addView(secLabel);
        new AlertDialog.Builder(this)
                .setTitle(R.string.custom_title)
                .setMessage(getString(R.string.custom_hint, Session.clock(Session.CUSTOM_MIN_SEC), Session.clock(Session.CUSTOM_MAX_SEC)))
                .setView(row)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    minutes.clearFocus();   // takes in a number that was typed and not yet confirmed
                    seconds.clearFocus();
                    setCustomTime(minutes.getValue() * 60 + seconds.getValue());
                })
                .show();
    }

    void setCustomTime(int seconds) {
        customSec = Session.clampCustom(seconds);
        prefs.edit().putInt("customSec", customSec).apply();
        customButton.setText(getString(R.string.custom_time, Session.clock(customSec)));
        if (duration.getCheckedRadioButtonId() == R.id.custom && endAt == 0 && readyAt == 0) {
            totalMs = Session.totalMs(Session.MODE_CUSTOM, customSec);
            reset();
        }
    }

    private void start() {
        if (remainingMs <= 0) remainingMs = totalMs;
        boolean fresh = remainingMs == totalMs;
        // The clock runs from this moment, with the full time: nothing before it counts.
        endAt = SystemClock.elapsedRealtime() + remainingMs;
        startButton.setText(R.string.pause);
        setDurationEnabled(false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (fresh) {
            // the cue for the first part of the mouth, at the very start
            lastZone = 0;
            signal(false);
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private void pause() {
        remainingMs = Math.max(0, endAt - SystemClock.elapsedRealtime());
        endAt = 0;
        handler.removeCallbacks(tick);
        startButton.setText(R.string.resume);
        render();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void reset() {
        endAt = 0;
        readyAt = 0;
        handler.removeCallbacks(tick);
        handler.removeCallbacks(getReady);
        remainingMs = totalMs;
        lastZone = -1;
        startButton.setText(R.string.start);
        setDurationEnabled(true);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        render();
    }

    private void render() {
        countdown.setText(Session.shown(totalMs, remainingMs, countUp));
        boolean running = endAt != 0 || (remainingMs < totalMs && remainingMs > 0);
        if (!running && remainingMs == totalMs) {
            mouth.setState(-1, 0);
            zoneLabel.setText(R.string.ready);
            return;
        }
        int zone = Session.zone(totalMs, remainingMs);
        float progress = Session.zoneProgress(totalMs, remainingMs);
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
        countdown.setText(Session.shown(totalMs, 0, countUp));
        startButton.setText(R.string.again);
        remainingMs = 0;
        lastZone = -1;
        setDurationEnabled(true);
        signal(true);
        Brushing.record(this);
        refreshStatus();
        AppWidget.updateAll(this);
    }

    /** A short beep and buzz to move to the next zone; a longer one when finished. */
    private void signal(boolean finished) {
        if (finished) endCues++; else zoneCues++;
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
        handler.removeCallbacks(getReady);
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
