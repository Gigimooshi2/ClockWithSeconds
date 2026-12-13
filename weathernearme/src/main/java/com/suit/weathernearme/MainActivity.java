package com.suit.weathernearme;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One screen: the weather where you are now, the next hours and the next days. */
public class MainActivity extends BaseActivity {

    private static final int REQ_LOCATION = 7;

    /** Places that use Fahrenheit day to day: the United States and its territories, and a few small countries. */
    private static final Set<String> FAHRENHEIT = new HashSet<>(Arrays.asList(
            "US", "PR", "GU", "VI", "AS", "MP", "UM", "BS", "BZ", "KY", "LR", "PW", "FM", "MH"));

    private TextView message, place, icon, temp, condition, details, updated;
    private TextView unit, unitC, unitF, unitAuto;
    private EditText city;
    private LinearLayout hours, days;
    private View content;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private SharedPreferences prefs;
    private Forecast forecast;
    private long fetchedAt;
    private boolean fahrenheit, demo, locating;
    private String unitMode;   // "auto", "c" or "f"
    private LocationListener listener;
    private final Runnable giveUp = () -> { stopLocating(); if (forecast == null) say(getString(R.string.no_location)); };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        prefs = Net.prefs(this);

        message = findViewById(R.id.message); place = findViewById(R.id.place); icon = findViewById(R.id.icon);
        temp = findViewById(R.id.temp); condition = findViewById(R.id.condition); details = findViewById(R.id.details);
        updated = findViewById(R.id.updated); unit = findViewById(R.id.unit); city = findViewById(R.id.city);
        hours = findViewById(R.id.hours); days = findViewById(R.id.days); content = findViewById(R.id.content);

        unitC = findViewById(R.id.unitC); unitF = findViewById(R.id.unitF); unitAuto = findViewById(R.id.unitAuto);
        // The unit follows the place unless one was picked by hand. (Version 1.0 kept a yes/no under "fahrenheit".)
        if (prefs.contains("fahrenheit")) prefs.edit().remove("fahrenheit").apply();
        unitMode = prefs.getString("unit", "auto");
        unitC.setOnClickListener(v -> setUnit("c"));
        unitF.setOnClickListener(v -> setUnit("f"));
        unitAuto.setOnClickListener(v -> setUnit("auto"));
        findViewById(R.id.useLocation).setOnClickListener(v -> {
            prefs.edit().putBoolean("manual", false).apply();
            city.setText("");
            if (hasPermission()) locate(); else requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
        });
        city.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_DONE || action == EditorInfo.IME_NULL) {
                searchCity(city.getText().toString().trim());
                return true;
            }
            return false;
        });
        findViewById(R.id.credit).setOnClickListener(v -> open("https://creativecommons.org/licenses/by/4.0/"));

        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        demo = debuggable && getIntent().hasExtra("demo") && Demo.sample() != null;
    }

    // ------------------------------------------------------------------ °C or °F

    private void setUnit(String mode) {
        unitMode = mode;
        prefs.edit().putString("unit", mode).apply();
        paintUnits();
        show();
    }

    /** Works out the unit to show and marks the chosen option of the switch. */
    private void paintUnits() {
        fahrenheit = "f".equals(unitMode) || (!"c".equals(unitMode) && autoFahrenheit());
        boolean auto = !"c".equals(unitMode) && !"f".equals(unitMode);
        unitC.setSelected("c".equals(unitMode));
        unitF.setSelected("f".equals(unitMode));
        unitAuto.setSelected(auto);
        // In automatic mode the option says which unit it picked.
        unitAuto.setText(auto ? getString(R.string.unit_auto) + " · " + (fahrenheit ? "°F" : "°C") : getString(R.string.unit_auto));
    }

    /**
     * The automatic choice: a temperature unit set in the phone's regional preferences (Android 14 and later) comes first,
     * then the country of the place on screen, then the country of the phone's language setting.
     */
    private boolean autoFahrenheit() {
        String set = Locale.getDefault().getUnicodeLocaleType("mu");
        if (set != null) {
            if (set.startsWith("fahren")) return true;
            if (set.startsWith("celsius") || set.startsWith("kelvin")) return false;
        }
        String country = demo ? demoCountry() : prefs.getString("country", "");
        if (country == null || country.isEmpty()) country = Locale.getDefault().getCountry();
        return FAHRENHEIT.contains(country.toUpperCase(Locale.US));
    }

    /** Test builds: the country comes with the launch, or from the end of a name such as "New York, US". */
    private String demoCountry() {
        String c = getIntent().getStringExtra("country");
        String name = getIntent().getStringExtra("demo");
        if (c == null && name != null && name.matches(".*, [A-Z]{2}")) c = name.substring(name.length() - 2);
        return c;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (demo) {
            try { forecast = Forecast.parse(Demo.sample()); } catch (Exception ignored) { }
            fetchedAt = System.currentTimeMillis();
            place.setText(getIntent().getStringExtra("demo"));
            show();
            return;
        }
        // Show the saved forecast at once, then look for something newer.
        if (prefs.contains("lat")) {
            double lat = prefs.getFloat("lat", 0), lon = prefs.getFloat("lon", 0);
            place.setText(prefs.getString("place", ""));
            if (forecast == null) {
                Net.Result r = Net.cached(this, lat, lon);
                if (r != null) take(r);
            }
            if (prefs.getBoolean("manual", false) || !hasPermission()) load(lat, lon);
        }
        if (!prefs.getBoolean("manual", false)) {
            if (hasPermission()) locate();
            else if (!prefs.getBoolean("asked", false)) {
                prefs.edit().putBoolean("asked", true).apply();
                requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            } else if (forecast == null) say(getString(R.string.no_location));
        }
    }

    @Override
    protected void onPause() {
        stopLocating();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != REQ_LOCATION) return;
        if (hasPermission()) locate(); else if (forecast == null) say(getString(R.string.no_location));
    }

    private boolean hasPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    // ------------------------------------------------------------------ where am I

    private void locate() {
        if (locating) return;
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        String[] providers = Build.VERSION.SDK_INT >= 31
                ? new String[]{"fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER}
                : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER};
        Location best = null;
        for (String p : providers) {
            try {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            } catch (Exception ignored) { }
        }
        if (best != null && System.currentTimeMillis() - best.getTime() < 30 * 60_000L) { found(best); return; }
        if (forecast == null) say(getString(R.string.locating));
        listener = new LocationListener() {
            @Override public void onLocationChanged(Location l) { stopLocating(); found(l); }
            @Override public void onStatusChanged(String p, int s, Bundle b) { }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onProviderDisabled(String p) { }
        };
        boolean any = false;
        for (String p : providers) {
            if (LocationManager.PASSIVE_PROVIDER.equals(p)) continue;
            try {
                if (lm.isProviderEnabled(p)) { lm.requestLocationUpdates(p, 0, 0, listener, Looper.getMainLooper()); any = true; }
            } catch (Exception ignored) { }
        }
        locating = any;
        if (any) main.postDelayed(giveUp, 20_000);
        else if (best != null) found(best);
        else { listener = null; if (forecast == null) say(getString(R.string.no_location)); }
    }

    private void stopLocating() {
        main.removeCallbacks(giveUp);
        if (listener != null) {
            try { ((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(listener); } catch (Exception ignored) { }
        }
        listener = null; locating = false;
    }

    private void found(Location l) {
        final double lat = l.getLatitude(), lon = l.getLongitude();
        // Still in the same area (about 3 km): keep the saved spot, so small GPS changes cause no new requests.
        // (A spot saved by version 1.0 has no country yet, so it is looked up once more.)
        if (prefs.contains("country") && prefs.contains("lat") && Math.abs(prefs.getFloat("lat", 0) - lat) < 0.03 && Math.abs(prefs.getFloat("lon", 0) - lon) < 0.03) {
            load(prefs.getFloat("lat", 0), prefs.getFloat("lon", 0));
            return;
        }
        worker.execute(() -> {
            String name = Net.round(lat) + ", " + Net.round(lon), country = null;
            try {
                List<Address> a = new Geocoder(this, Locale.getDefault()).getFromLocation(lat, lon, 1);
                if (a != null && !a.isEmpty()) { name = nameOf(a.get(0), name); country = a.get(0).getCountryCode(); }
            } catch (Exception ignored) { }
            final String placeName = name, placeCountry = country;
            main.post(() -> { remember(lat, lon, placeName, placeCountry); load(lat, lon); });
        });
    }

    private void searchCity(String text) {
        if (text.isEmpty()) return;
        ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(city.getWindowToken(), 0);
        city.clearFocus();
        stopLocating();
        worker.execute(() -> {
            Address hit = null;
            try {
                List<Address> a = new Geocoder(this, Locale.getDefault()).getFromLocationName(text, 1);
                if (a != null && !a.isEmpty() && a.get(0).hasLatitude()) hit = a.get(0);
            } catch (Exception ignored) { }
            final Address found = hit;
            main.post(() -> {
                if (found == null) { say(getString(R.string.not_found)); return; }
                prefs.edit().putBoolean("manual", true).apply();
                remember(found.getLatitude(), found.getLongitude(), nameOf(found, text), found.getCountryCode());
                forecast = null;
                load(found.getLatitude(), found.getLongitude());
            });
        });
    }

    private static String nameOf(Address a, String fallback) {
        String n = a.getLocality() != null ? a.getLocality() : a.getSubAdminArea() != null ? a.getSubAdminArea()
                : a.getAdminArea() != null ? a.getAdminArea() : a.getFeatureName();
        if (n == null) return fallback;
        return a.getCountryCode() != null && !n.contains(",") ? n + ", " + a.getCountryCode() : n;
    }

    private void remember(double lat, double lon, String name, String country) {
        prefs.edit().putFloat("lat", (float) lat).putFloat("lon", (float) lon).putString("place", name)
                .putString("country", country == null ? "" : country).apply();
        place.setText(name);
        show();   // the automatic unit may have changed with the country
    }

    // ------------------------------------------------------------------ forecast

    private void load(double lat, double lon) {
        worker.execute(() -> {
            Net.Result r = Net.load(this, lat, lon);
            main.post(() -> {
                if (isFinishing()) return;
                if (r == null) { if (forecast == null) say(getString(R.string.no_network)); return; }
                take(r);
                if (!r.fresh) say(getString(R.string.no_network)); else message.setVisibility(View.GONE);
            });
        });
    }

    private void take(Net.Result r) {
        try {
            forecast = Forecast.parse(r.json);
            fetchedAt = r.fetchedAt;
            show();
        } catch (Exception ignored) { }
    }

    private void say(String text) {
        message.setText(text);
        message.setVisibility(View.VISIBLE);
    }

    private void show() {
        if (forecast == null) return;
        long now = System.currentTimeMillis();
        Forecast.Point cur = forecast.current(now);
        paintUnits();
        content.setVisibility(View.VISIBLE);
        if (message.getText().toString().equals(getString(R.string.locating))) message.setVisibility(View.GONE);
        icon.setText(Forecast.emoji(cur.symbol));
        temp.setText(degrees(cur.temp));
        unit.setText(fahrenheit ? "°F" : "°C");
        condition.setText(Forecast.label(cur.symbol));
        StringBuilder d = new StringBuilder();
        if (!Double.isNaN(cur.wind)) d.append(getString(R.string.wind, fahrenheit
                ? Math.round(cur.wind * 2.237) + " mph" : Math.round(cur.wind * 3.6) + " km/h"));
        if (!Double.isNaN(cur.humidity)) d.append("  ·  ").append(getString(R.string.humidity, (int) Math.round(cur.humidity)));
        if (cur.rain >= 0) d.append('\n').append(getString(R.string.rain, fahrenheit
                ? String.format(Locale.getDefault(), "%.2f in", cur.rain / 25.4) : String.format(Locale.getDefault(), "%.1f mm", cur.rain)));
        details.setText(d);

        java.text.DateFormat time = DateFormat.getTimeFormat(this);
        hours.removeAllViews();
        for (Forecast.Point p : forecast.hours(now, 24)) {
            hours.addView(cell(time.format(new Date(p.time)), Forecast.emoji(p.symbol), degrees(p.temp) + "°"));
        }
        days.removeAllViews();
        SimpleDateFormat dayName = new SimpleDateFormat("EEEE", Locale.getDefault());
        for (Forecast.Day day : forecast.days(now, 7)) {
            days.addView(row(dayName.format(new Date(day.time)), Forecast.emoji(day.symbol),
                    degrees(day.max) + "° / " + degrees(day.min) + "°"));
        }
        updated.setText(getString(R.string.updated, time.format(new Date(fetchedAt))));
    }

    private String degrees(double celsius) {
        return String.valueOf(Math.round(fahrenheit ? celsius * 9 / 5 + 32 : celsius));
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, float sp, boolean strong) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setGravity(Gravity.CENTER);
        t.setTextColor(strong ? place.getCurrentTextColor() : details.getCurrentTextColor());
        return t;
    }

    private View cell(String time, String emoji, String degrees) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL); c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setBackgroundResource(R.drawable.card_bg);
        c.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(6)); c.setLayoutParams(lp); c.setMinimumWidth(dp(64));
        c.addView(text(time, 13, false)); c.addView(text(emoji, 24, true)); c.addView(text(degrees, 17, true));
        return c;
    }

    private View row(String day, String emoji, String range) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(7), 0, dp(7));
        TextView name = text(day, 17, true); name.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        r.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        r.addView(text(emoji, 22, true), new LinearLayout.LayoutParams(dp(48), LinearLayout.LayoutParams.WRAP_CONTENT));
        TextView range2 = text(range, 17, true); range2.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        r.addView(range2, new LinearLayout.LayoutParams(dp(110), LinearLayout.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception ignored) { }
    }
}
