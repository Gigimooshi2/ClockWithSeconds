package com.ClockwithSeconds.gigim.basicclockwithseconds;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextClock;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

public class MainActivity extends AppCompatActivity {

    private AdView mAdView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        // Android 15+ draws apps edge-to-edge; keep the clock and banner clear of system bars.
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Tap the clock to switch between 12-hour and 24-hour time; the choice is remembered.
        TextClock clock = findViewById(R.id.textClock);
        SharedPreferences prefs = getSharedPreferences("clock", MODE_PRIVATE);
        applyFormat(clock, prefs.getBoolean("is24", false));
        clock.setOnClickListener(v -> {
            boolean is24 = !prefs.getBoolean("is24", false);
            prefs.edit().putBoolean("is24", is24).apply();
            applyFormat(clock, is24);
            AppWidget.updateAll(this);
        });

        mAdView = findViewById(R.id.adView);
        AdsConsent.start(this, mAdView, null);
    }

    private static void applyFormat(TextClock clock, boolean is24) {
        String format = is24 ? "HH:mm:ss" : "hh:mm:ss a";
        clock.setFormat12Hour(format);
        clock.setFormat24Hour(format);
    }

    @Override
    protected void onPause() {
        if (mAdView != null) mAdView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mAdView != null) mAdView.resume();
    }

    @Override
    protected void onDestroy() {
        if (mAdView != null) mAdView.destroy();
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
