package com.suit.militarytimeconverter;

import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private AdView adView;
    private NumberPicker hourPicker, minutePicker, ampmPicker;
    private TextView toMilitaryResult, toStandardResult;
    private EditText militaryInput;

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

        hourPicker = findViewById(R.id.hour);
        minutePicker = findViewById(R.id.minute);
        ampmPicker = findViewById(R.id.ampm);
        toMilitaryResult = findViewById(R.id.toMilitaryResult);
        militaryInput = findViewById(R.id.militaryInput);
        toStandardResult = findViewById(R.id.toStandardResult);

        hourPicker.setMinValue(1);
        hourPicker.setMaxValue(12);
        minutePicker.setMinValue(0);
        minutePicker.setMaxValue(59);
        minutePicker.setFormatter(i -> String.format(Locale.US, "%02d", i));
        ampmPicker.setMinValue(0);
        ampmPicker.setMaxValue(1);
        ampmPicker.setDisplayedValues(new String[]{"AM", "PM"});

        Calendar now = Calendar.getInstance();
        int h = now.get(Calendar.HOUR);
        hourPicker.setValue(h == 0 ? 12 : h);
        minutePicker.setValue(now.get(Calendar.MINUTE));
        ampmPicker.setValue(now.get(Calendar.AM_PM));

        NumberPicker.OnValueChangeListener change = (p, o, n) -> updateToMilitary();
        hourPicker.setOnValueChangedListener(change);
        minutePicker.setOnValueChangedListener(change);
        ampmPicker.setOnValueChangedListener(change);
        updateToMilitary();

        militaryInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { updateToStandard(); }
        });
        updateToStandard();

        ((TextView) findViewById(R.id.chart)).setText(buildChart());

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void updateToMilitary() {
        int h12 = hourPicker.getValue();
        int h24 = h12 % 12 + (ampmPicker.getValue() == 1 ? 12 : 0);
        int m = minutePicker.getValue();
        String mil = String.format(Locale.US, "%02d%02d", h24, m);
        android.text.SpannableString s = new android.text.SpannableString(getString(R.string.military_result, mil, spoken(h24, m)));
        s.setSpan(new android.text.style.RelativeSizeSpan(2f), 0, 4, 0);
        s.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, 4, 0);
        toMilitaryResult.setText(s);
    }

    private void updateToStandard() {
        String raw = militaryInput.getText().toString().replace(":", "").trim();
        if (raw.isEmpty()) {
            toStandardResult.setText(R.string.military_hint);
            return;
        }
        if (raw.length() < 3) {
            toStandardResult.setText(R.string.military_need_more);
            return;
        }
        int value = Integer.parseInt(raw);
        int h = value / 100, m = value % 100;
        if (h > 24 || m > 59 || (h == 24 && m != 0)) {
            toStandardResult.setText(R.string.military_invalid);
            return;
        }
        String note = h == 24 ? getString(R.string.midnight_end) : "";
        h = h % 24;
        toStandardResult.setText(getString(R.string.standard_result, standard(h, m), note));
    }

    static String standard(int h24, int m) {
        int h12 = h24 % 12 == 0 ? 12 : h24 % 12;
        return String.format(Locale.US, "%d:%02d %s", h12, m, h24 < 12 ? "AM" : "PM");
    }

    /** How the time is said aloud, e.g. "fourteen thirty-five hours". */
    static String spoken(int h, int m) {
        String[] ones = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
                "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
        String[] tens = {"", "", "twenty", "thirty", "forty", "fifty"};
        String hourWord = h < 10 ? "zero " + ones[h] : (h < 20 ? ones[h] : "twenty" + (h % 10 == 0 ? "" : "-" + ones[h % 10]));
        String minuteWord;
        if (m == 0) minuteWord = "hundred";
        else if (m < 10) minuteWord = "zero " + ones[m];
        else if (m < 20) minuteWord = ones[m];
        else minuteWord = tens[m / 10] + (m % 10 == 0 ? "" : "-" + ones[m % 10]);
        return hourWord + " " + minuteWord + " hours";
    }

    private String buildChart() {
        StringBuilder sb = new StringBuilder();
        for (int h = 0; h < 24; h++) {
            sb.append(String.format(Locale.US, "%-10s  %02d00", standard(h, 0), h));
            if (h < 23) sb.append('\n');
        }
        return sb.toString();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
    }

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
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
