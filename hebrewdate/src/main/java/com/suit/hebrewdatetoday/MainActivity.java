package com.suit.hebrewdatetoday;

import android.app.DatePickerDialog;
import android.icu.text.DateFormat;
import android.icu.util.HebrewCalendar;
import android.icu.util.ULocale;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Calendar;
import java.util.Date;

public class MainActivity extends AppCompatActivity {

    private static final ULocale HEBREW = new ULocale("he_IL@calendar=hebrew");
    private static final ULocale ENGLISH = new ULocale("en_US@calendar=hebrew");

    private AdView adView;
    private TextView hebrew, english, gregorian, convertedHebrew, convertedEnglish;
    private SwitchCompat afterSunset;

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

        hebrew = findViewById(R.id.hebrew);
        english = findViewById(R.id.english);
        gregorian = findViewById(R.id.gregorian);
        convertedHebrew = findViewById(R.id.convertedHebrew);
        convertedEnglish = findViewById(R.id.convertedEnglish);
        afterSunset = findViewById(R.id.afterSunset);

        afterSunset.setOnCheckedChangeListener((b, checked) -> showToday());
        findViewById(R.id.convert).setOnClickListener(v -> pickDate());

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    /** Hebrew date for a civil date; the Hebrew day starts at sunset, so "after sunset" moves it one day on. */
    static Date hebrewDayFor(Date civil, boolean afterSunset) {
        Calendar c = Calendar.getInstance();
        c.setTime(civil);
        if (afterSunset) c.add(Calendar.DAY_OF_MONTH, 1);
        return c.getTime();
    }

    static String formatHebrew(Date d) {
        DateFormat f = DateFormat.getDateInstance(new HebrewCalendar(), DateFormat.FULL, HEBREW);
        return f.format(d);
    }

    static String formatEnglish(Date d) {
        DateFormat f = DateFormat.getDateInstance(new HebrewCalendar(), DateFormat.LONG, ENGLISH);
        return f.format(d);
    }

    private void showToday() {
        Date now = new Date();
        Date h = hebrewDayFor(now, afterSunset.isChecked());
        hebrew.setText(formatHebrew(h));
        english.setText(formatEnglish(h));
        gregorian.setText(java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL).format(now));
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar picked = Calendar.getInstance();
            picked.set(y, m, d, 12, 0, 0);
            Date date = picked.getTime();
            convertedHebrew.setText(formatHebrew(date));
            convertedEnglish.setText(java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG).format(date)
                    + "  →  " + formatEnglish(date));
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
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
        showToday(); // date may have changed while the app was in the background
        AppWidget.updateAll(this);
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
