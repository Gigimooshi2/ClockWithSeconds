package com.suit.worldclockwithseconds;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends AppCompatActivity {

    // City name | time zone id
    private static final String[] ALL_CITIES = {
            "Abu Dhabi|Asia/Dubai", "Amsterdam|Europe/Amsterdam", "Athens|Europe/Athens", "Auckland|Pacific/Auckland",
            "Bangkok|Asia/Bangkok", "Barcelona|Europe/Madrid", "Beijing|Asia/Shanghai", "Berlin|Europe/Berlin",
            "Bogota|America/Bogota", "Buenos Aires|America/Argentina/Buenos_Aires", "Cairo|Africa/Cairo",
            "Chicago|America/Chicago", "Delhi|Asia/Kolkata", "Denver|America/Denver", "Dubai|Asia/Dubai",
            "Dublin|Europe/Dublin", "Hong Kong|Asia/Hong_Kong", "Honolulu|Pacific/Honolulu", "Istanbul|Europe/Istanbul",
            "Jakarta|Asia/Jakarta", "Jerusalem|Asia/Jerusalem", "Johannesburg|Africa/Johannesburg", "Kyiv|Europe/Kyiv",
            "Lagos|Africa/Lagos", "Lima|America/Lima", "Lisbon|Europe/Lisbon", "London|Europe/London",
            "Los Angeles|America/Los_Angeles", "Madrid|Europe/Madrid", "Manila|Asia/Manila", "Melbourne|Australia/Melbourne",
            "Mexico City|America/Mexico_City", "Miami|America/New_York", "Moscow|Europe/Moscow", "Mumbai|Asia/Kolkata",
            "Nairobi|Africa/Nairobi", "New York|America/New_York", "Paris|Europe/Paris", "Rio de Janeiro|America/Sao_Paulo",
            "Riyadh|Asia/Riyadh", "Rome|Europe/Rome", "San Francisco|America/Los_Angeles", "Santiago|America/Santiago",
            "Sao Paulo|America/Sao_Paulo", "Seoul|Asia/Seoul", "Singapore|Asia/Singapore", "Stockholm|Europe/Stockholm",
            "Sydney|Australia/Sydney", "Taipei|Asia/Taipei", "Tel Aviv|Asia/Jerusalem", "Tokyo|Asia/Tokyo",
            "Toronto|America/Toronto", "Vancouver|America/Vancouver", "Vienna|Europe/Vienna", "Warsaw|Europe/Warsaw",
            "Zurich|Europe/Zurich", "UTC|UTC"
    };
    static final String DEFAULT_CITIES =
            "New York|America/New_York;London|Europe/London;Paris|Europe/Paris;Dubai|Asia/Dubai;Tokyo|Asia/Tokyo;Sydney|Australia/Sydney";

    private AdView adView;
    private SharedPreferences prefs;
    private TextView localTime, localInfo;
    private LinearLayout citiesView;
    private final List<String> cities = new ArrayList<>();
    private final List<TextView[]> rows = new ArrayList<>(); // [time, info]
    private boolean is24;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            refresh();
            long now = System.currentTimeMillis();
            localTime.postDelayed(this, 1000 - (now % 1000));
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

        prefs = getPreferences(MODE_PRIVATE);
        is24 = prefs.getBoolean("is24", false);
        localTime = findViewById(R.id.localTime);
        localInfo = findViewById(R.id.localInfo);
        citiesView = findViewById(R.id.cities);

        String saved = prefs.getString("cities", DEFAULT_CITIES);
        if (!saved.isEmpty()) cities.addAll(Arrays.asList(saved.split(";")));
        rebuildRows();

        localTime.setOnClickListener(v -> {
            is24 = !is24;
            prefs.edit().putBoolean("is24", is24).apply();
            refresh();
            AppWidget.updateAll(this);
        });
        findViewById(R.id.add).setOnClickListener(v -> showAddDialog());

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void showAddDialog() {
        String[] names = new String[ALL_CITIES.length];
        for (int i = 0; i < ALL_CITIES.length; i++) names[i] = ALL_CITIES[i].split("\\|")[0];
        new AlertDialog.Builder(this)
                .setTitle(R.string.add_city)
                .setItems(names, (d, which) -> {
                    if (!cities.contains(ALL_CITIES[which])) {
                        cities.add(ALL_CITIES[which]);
                        save();
                        rebuildRows();
                    }
                })
                .show();
    }

    private void confirmRemove(int index) {
        String name = cities.get(index).split("\\|")[0];
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.remove_q, name))
                .setPositiveButton(R.string.remove, (d, w) -> {
                    cities.remove(index);
                    save();
                    rebuildRows();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void save() {
        prefs.edit().putString("cities", TextUtils.join(";", cities)).apply();
        AppWidget.updateAll(this);
    }

    private void rebuildRows() {
        citiesView.removeAllViews();
        rows.clear();
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < cities.size(); i++) {
            final int index = i;
            String[] parts = cities.get(i).split("\\|");

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int) (10 * dp), 0, (int) (10 * dp));

            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            TextView name = new TextView(this);
            name.setText(parts[0]);
            name.setTextSize(20);
            TextView info = new TextView(this);
            info.setTextSize(13);
            info.setAlpha(0.7f);
            left.addView(name);
            left.addView(info);
            row.addView(left, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            TextView time = new TextView(this);
            time.setTypeface(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD);
            time.setTextSize(26);
            row.addView(time);

            row.setOnLongClickListener(v -> {
                confirmRemove(index);
                return true;
            });
            citiesView.addView(row);
            rows.add(new TextView[]{time, info});
        }
        refresh();
    }

    private void refresh() {
        Date now = new Date();
        String pattern = is24 ? "HH:mm:ss" : "h:mm:ss a";
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.getDefault());
        TimeZone local = TimeZone.getDefault();
        localTime.setText(f.format(now));
        SimpleDateFormat dateF = new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault());
        localInfo.setText(dateF.format(now) + " · " + local.getDisplayName(local.inDaylightTime(now), TimeZone.SHORT));

        Calendar localCal = Calendar.getInstance(local);
        for (int i = 0; i < rows.size() && i < cities.size(); i++) {
            TimeZone tz = TimeZone.getTimeZone(cities.get(i).split("\\|")[1]);
            f.setTimeZone(tz);
            rows.get(i)[0].setText(f.format(now));

            Calendar c = Calendar.getInstance(tz);
            int dayDiff = Integer.compare(
                    c.get(Calendar.YEAR) * 400 + c.get(Calendar.DAY_OF_YEAR),
                    localCal.get(Calendar.YEAR) * 400 + localCal.get(Calendar.DAY_OF_YEAR));
            String day = dayDiff > 0 ? getString(R.string.tomorrow) : dayDiff < 0 ? getString(R.string.yesterday) : getString(R.string.today);
            int diffMin = (tz.getOffset(now.getTime()) - local.getOffset(now.getTime())) / 60000;
            String diff;
            if (diffMin == 0) diff = getString(R.string.same_time);
            else {
                int h = Math.abs(diffMin) / 60, m = Math.abs(diffMin) % 60;
                diff = (diffMin > 0 ? "+" : "−") + h + (m > 0 ? ":" + String.format(Locale.US, "%02d", m) : "") + "h";
            }
            rows.get(i)[1].setText(day + ", " + diff);
        }
    }

    @Override
    protected void onPause() {
        localTime.removeCallbacks(ticker);
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        localTime.post(ticker);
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
