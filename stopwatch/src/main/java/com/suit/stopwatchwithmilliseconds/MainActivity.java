package com.suit.stopwatchwithmilliseconds;

import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private AdView adView;
    private TextView timeView;
    private Button startStop, lapReset;
    private LinearLayout lapsView;

    private boolean running = false;
    private long startedAt = 0;      // elapsedRealtime when the current run started
    private long accumulated = 0;    // time from earlier runs (before pauses)
    private long lastLapTotal = 0;
    private int lapCount = 0;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            timeView.setText(format(elapsed()));
            if (running) timeView.postOnAnimation(this);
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

        timeView = findViewById(R.id.time);
        startStop = findViewById(R.id.startStop);
        lapReset = findViewById(R.id.lapReset);
        lapsView = findViewById(R.id.laps);

        startStop.setOnClickListener(v -> {
            if (running) stop(); else start();
        });
        lapReset.setOnClickListener(v -> {
            if (running) lap(); else reset();
        });

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private long elapsed() {
        return running ? accumulated + (SystemClock.elapsedRealtime() - startedAt) : accumulated;
    }

    private void start() {
        startedAt = SystemClock.elapsedRealtime();
        running = true;
        startStop.setText(R.string.stop);
        lapReset.setText(R.string.lap);
        lapReset.setEnabled(true);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        timeView.postOnAnimation(ticker);
    }

    private void stop() {
        accumulated = elapsed();
        running = false;
        startStop.setText(R.string.start);
        lapReset.setText(R.string.reset);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        timeView.setText(format(accumulated));
    }

    private void lap() {
        long total = elapsed();
        lapCount++;
        TextView row = new TextView(this);
        row.setTypeface(android.graphics.Typeface.MONOSPACE);
        row.setTextSize(18);
        row.setPadding(0, 12, 0, 12);
        row.setText(String.format(Locale.US, "%s %-3d  %s   %s",
                getString(R.string.lap), lapCount, format(total - lastLapTotal), format(total)));
        lapsView.addView(row, 0);
        lastLapTotal = total;
    }

    private void reset() {
        accumulated = 0;
        lastLapTotal = 0;
        lapCount = 0;
        lapsView.removeAllViews();
        timeView.setText(format(0));
        lapReset.setText(R.string.lap);
        lapReset.setEnabled(false);
    }

    static String format(long ms) {
        long h = ms / 3_600_000;
        long m = (ms / 60_000) % 60;
        long s = (ms / 1000) % 60;
        long milli = ms % 1000;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d.%03d", h, m, s, milli);
        return String.format(Locale.US, "%02d:%02d.%03d", m, s, milli);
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
        if (running) timeView.postOnAnimation(ticker);
    }

    @Override
    protected void onDestroy() {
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
