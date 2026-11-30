package com.suit.daysbetweendates;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    static final String PREFS = "countdown";

    private AdView adView;
    private Calendar start, end, base;
    private Button startButton, endButton, baseButton;
    private CheckBox includeEnd;
    private TextView bigResult, details, addResult;
    private EditText addDays, label;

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

        Calendar today = Days.utcOf(Calendar.getInstance());
        start = (Calendar) today.clone();
        end = Days.utc(today.get(Calendar.YEAR), Calendar.DECEMBER, 31);
        base = (Calendar) today.clone();

        startButton = findViewById(R.id.startDate);
        endButton = findViewById(R.id.endDate);
        baseButton = findViewById(R.id.baseDate);
        includeEnd = findViewById(R.id.includeEnd);
        bigResult = findViewById(R.id.bigResult);
        details = findViewById(R.id.details);
        addDays = findViewById(R.id.addDays);
        addResult = findViewById(R.id.addResult);
        label = findViewById(R.id.label);

        startButton.setOnClickListener(v -> pick(start, this::calculate));
        endButton.setOnClickListener(v -> pick(end, this::calculate));
        baseButton.setOnClickListener(v -> pick(base, this::addSubtract));
        findViewById(R.id.swap).setOnClickListener(v -> {
            Calendar t = start; start = end; end = t;
            calculate();
        });
        findViewById(R.id.todayStart).setOnClickListener(v -> {
            start = Days.utcOf(Calendar.getInstance());
            calculate();
        });
        includeEnd.setOnCheckedChangeListener((b, c) -> calculate());

        addDays.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { addSubtract(); }
        });
        findViewById(R.id.sign).setOnClickListener(v -> {
            Button b = (Button) v;
            b.setText(b.getText().toString().equals("+") ? "−" : "+");
            addSubtract();
        });

        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        label.setText(p.getString("label", ""));
        findViewById(R.id.pinCountdown).setOnClickListener(v -> pinCountdown());

        calculate();
        addSubtract();

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private interface Then { void run(); }

    private void pick(Calendar target, Then then) {
        new DatePickerDialog(this, (dp, y, m, d) -> {
            target.clear();
            target.set(y, m, d);
            then.run();
        }, target.get(Calendar.YEAR), target.get(Calendar.MONTH), target.get(Calendar.DAY_OF_MONTH)).show();
    }

    static String pretty(Calendar utcDate) {
        SimpleDateFormat f = new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault());
        f.setTimeZone(Days.UTC);
        return f.format(utcDate.getTime());
    }

    private void calculate() {
        startButton.setText(pretty(start));
        endButton.setText(pretty(end));
        long days = Days.between(start, end);
        boolean inclusive = includeEnd.isChecked();
        long shown = Math.abs(days) + (inclusive ? 1 : 0);
        NumberFormat nf = NumberFormat.getIntegerInstance();
        bigResult.setText(getResources().getQuantityString(R.plurals.days, (int) Math.min(shown, Integer.MAX_VALUE), nf.format(shown)));

        int[] ymd = Days.ymd(start, end);
        if (inclusive) ymd[2] += 1;
        long business = Days.businessDays(start, end);
        if (inclusive) {
            Calendar later = days >= 0 ? end : start;
            int dow = later.get(Calendar.DAY_OF_WEEK);
            if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) business++;
        }
        StringBuilder sb = new StringBuilder();
        sb.append(getString(R.string.weeks_days, nf.format(shown / 7), shown % 7)).append('\n');
        sb.append(ymdText(ymd)).append('\n');
        sb.append(getString(R.string.business, nf.format(business))).append('\n');
        sb.append(getString(R.string.hours_minutes, nf.format(shown * 24), nf.format(shown * 1440)));
        if (days < 0) sb.append('\n').append(getString(R.string.end_before_start));
        details.setText(sb.toString());
    }

    /** "1 year, 2 months and 3 days", leaving out parts that are zero. */
    private String ymdText(int[] ymd) {
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (ymd[0] > 0) parts.add(getResources().getQuantityString(R.plurals.years, ymd[0], ymd[0]));
        if (ymd[1] > 0) parts.add(getResources().getQuantityString(R.plurals.months, ymd[1], ymd[1]));
        if (ymd[2] > 0 || parts.isEmpty()) parts.add(getResources().getQuantityString(R.plurals.days_n, ymd[2], ymd[2]));
        StringBuilder b = new StringBuilder("= ");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) b.append(i == parts.size() - 1 ? " and " : ", ");
            b.append(parts.get(i));
        }
        return b.toString();
    }

    private void addSubtract() {
        baseButton.setText(pretty(base));
        String raw = addDays.getText().toString().trim();
        if (raw.isEmpty()) {
            addResult.setText(R.string.add_hint);
            return;
        }
        int n;
        try {
            n = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            addResult.setText(R.string.add_hint);
            return;
        }
        boolean minus = ((Button) findViewById(R.id.sign)).getText().toString().equals("−");
        Calendar r = (Calendar) base.clone();
        r.add(Calendar.DAY_OF_YEAR, minus ? -n : n);
        addResult.setText(pretty(r));
    }

    /** Saves the end date as the home-screen countdown and offers to place the widget. */
    private void pinCountdown() {
        String name = label.getText().toString().trim();
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putLong("date", end.getTimeInMillis())
                .putString("label", name)
                .apply();
        AppWidget.updateAll(this);
        int placed = android.appwidget.AppWidgetManager.getInstance(this)
                .getAppWidgetIds(new android.content.ComponentName(this, AppWidget.class)).length;
        if (placed == 0 && Build.VERSION.SDK_INT >= 26
                && getSystemService(android.appwidget.AppWidgetManager.class).isRequestPinAppWidgetSupported()) {
            getSystemService(android.appwidget.AppWidgetManager.class).requestPinAppWidget(
                    new android.content.ComponentName(this, AppWidget.class), null, null);
        } else {
            Toast.makeText(this, R.string.countdown_saved, Toast.LENGTH_SHORT).show();
        }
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
