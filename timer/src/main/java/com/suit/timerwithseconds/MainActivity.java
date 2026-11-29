package com.suit.timerwithseconds;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private enum State { IDLE, RUNNING, PAUSED, RINGING }

    private AdView adView;
    private NumberPicker hours, minutes, seconds;
    private View pickers;
    private TextView timeView;
    private Button startPause, reset;

    private State state = State.IDLE;
    private long endAt = 0;       // elapsedRealtime when the countdown hits zero
    private long remaining = 0;   // ms left while paused
    private Ringtone ringtone;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (state != State.RUNNING) return;
            long left = endAt - SystemClock.elapsedRealtime();
            if (left <= 0) {
                ring();
                return;
            }
            timeView.setText(format(left));
            timeView.postDelayed(this, Math.min(left, 100));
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

        pickers = findViewById(R.id.pickers);
        hours = findViewById(R.id.hours);
        minutes = findViewById(R.id.minutes);
        seconds = findViewById(R.id.seconds);
        timeView = findViewById(R.id.time);
        startPause = findViewById(R.id.startPause);
        reset = findViewById(R.id.reset);

        setupPicker(hours, 23);
        setupPicker(minutes, 59);
        setupPicker(seconds, 59);

        // Remember the last time that was set, so a repeat timer is one tap.
        SharedPreferences prefs = getPreferences(Context.MODE_PRIVATE);
        hours.setValue(prefs.getInt("h", 0));
        minutes.setValue(prefs.getInt("m", 1));
        seconds.setValue(prefs.getInt("s", 0));

        startPause.setOnClickListener(v -> {
            switch (state) {
                case IDLE: startFromPickers(); break;
                case RUNNING: pause(); break;
                case PAUSED: resume(remaining); break;
                case RINGING: stopRinging(); break;
            }
        });
        reset.setOnClickListener(v -> resetToIdle());
        handleWidgetIntent(getIntent());

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        handleWidgetIntent(intent);
    }

    /** A quick-timer button on the widget opens the app with a countdown that starts right away. */
    private void handleWidgetIntent(android.content.Intent intent) {
        if (intent == null) return;
        String secs = intent.getStringExtra(AppWidget.EXTRA_START_SECONDS);
        if (secs == null) return;
        intent.removeExtra(AppWidget.EXTRA_START_SECONDS);
        int total = Integer.parseInt(secs);
        if (state != State.IDLE) resetToIdle();
        hours.setValue(total / 3600);
        minutes.setValue((total / 60) % 60);
        seconds.setValue(total % 60);
        startFromPickers();
    }

    private static void setupPicker(NumberPicker p, int max) {
        p.setMinValue(0);
        p.setMaxValue(max);
        p.setFormatter(v -> String.format(Locale.US, "%02d", v));
        p.setWrapSelectorWheel(true);
    }

    private void startFromPickers() {
        long total = (hours.getValue() * 3600L + minutes.getValue() * 60L + seconds.getValue()) * 1000L;
        if (total == 0) return;
        getPreferences(Context.MODE_PRIVATE).edit()
                .putInt("h", hours.getValue())
                .putInt("m", minutes.getValue())
                .putInt("s", seconds.getValue())
                .apply();
        pickers.setVisibility(View.GONE);
        timeView.setVisibility(View.VISIBLE);
        resume(total);
    }

    private void resume(long ms) {
        endAt = SystemClock.elapsedRealtime() + ms;
        state = State.RUNNING;
        startPause.setText(R.string.pause);
        reset.setEnabled(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        timeView.setText(format(ms));
        timeView.removeCallbacks(ticker);
        timeView.post(ticker);
    }

    private void pause() {
        remaining = Math.max(0, endAt - SystemClock.elapsedRealtime());
        state = State.PAUSED;
        startPause.setText(R.string.resume);
        timeView.removeCallbacks(ticker);
        timeView.setText(format(remaining));
    }

    private void ring() {
        state = State.RINGING;
        timeView.setText(format(0));
        startPause.setText(R.string.stop_alarm);
        reset.setEnabled(false);

        Uri uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        ringtone = RingtoneManager.getRingtone(this, uri);
        if (ringtone != null) {
            ringtone.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            if (Build.VERSION.SDK_INT >= 28) ringtone.setLooping(true);
            ringtone.play();
        }
        Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vib != null && vib.hasVibrator()) {
            long[] pattern = {0, 600, 400};
            if (Build.VERSION.SDK_INT >= 26) vib.vibrate(VibrationEffect.createWaveform(pattern, 0));
            else vib.vibrate(pattern, 0);
        }
    }

    private void stopRinging() {
        if (ringtone != null) ringtone.stop();
        Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vib != null) vib.cancel();
        resetToIdle();
    }

    private void resetToIdle() {
        if (state == State.RINGING) {
            if (ringtone != null) ringtone.stop();
            Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (vib != null) vib.cancel();
        }
        timeView.removeCallbacks(ticker);
        state = State.IDLE;
        startPause.setText(R.string.start);
        reset.setEnabled(false);
        timeView.setVisibility(View.GONE);
        pickers.setVisibility(View.VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    static String format(long ms) {
        long totalSec = (ms + 999) / 1000; // round up so it shows 00:00:01 until the very end
        return String.format(Locale.US, "%02d:%02d:%02d",
                totalSec / 3600, (totalSec / 60) % 60, totalSec % 60);
    }

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        if (state == State.RUNNING) {
            timeView.removeCallbacks(ticker);
            timeView.post(ticker);
        }
    }

    @Override
    protected void onDestroy() {
        timeView.removeCallbacks(ticker);
        if (ringtone != null) ringtone.stop();
        Vibrator vib = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vib != null) vib.cancel();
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
        menu.findItem(MENU_WIDGET).setVisible(android.os.Build.VERSION.SDK_INT >= 26
                && getSystemService(android.appwidget.AppWidgetManager.class).isRequestPinAppWidgetSupported());
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_WIDGET && android.os.Build.VERSION.SDK_INT >= 26) {
            // Asks the home screen to place this app's widget (the user confirms in a system dialog).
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
