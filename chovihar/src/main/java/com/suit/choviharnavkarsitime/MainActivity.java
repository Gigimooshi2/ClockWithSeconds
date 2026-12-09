package com.suit.choviharnavkarsitime;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Shows the day's Jain pachchakhan times for a chosen city: navkarsi (48 minutes after sunrise),
 * porsi, sadh porsi, purimaddh, avaddh and chovihar (sunset).
 */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;
    private static final long MINUTE = 60_000L;

    private Button cityBtn;
    private TextView dateView, nextView;
    private LinearLayout rows;
    private SharedPreferences prefs;
    private AdView adView;

    private String placeName;
    private double lat, lon;
    private TimeZone zone;
    private int dayOffset;                 // 0 = today in the chosen city
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            show();
            handler.postDelayed(this, 20_000);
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

        prefs = getSharedPreferences("chovihar", MODE_PRIVATE);
        if (prefs.contains("lat")) {
            placeName = prefs.getString("name", "");
            lat = prefs.getFloat("lat", 19.076f);
            lon = prefs.getFloat("lon", 72.878f);
            zone = TimeZone.getTimeZone(prefs.getString("zone", "Asia/Kolkata"));
        } else {
            useCity(Cities.guess(TimeZone.getDefault().getID()));
        }

        cityBtn = findViewById(R.id.city);
        dateView = findViewById(R.id.date);
        nextView = findViewById(R.id.next);
        rows = findViewById(R.id.rows);
        cityBtn.setOnClickListener(v -> chooseCity());
        findViewById(R.id.prev).setOnClickListener(v -> { dayOffset--; show(); });
        findViewById(R.id.nextDay).setOnClickListener(v -> { dayOffset++; show(); });
        dateView.setOnClickListener(v -> { dayOffset = 0; show(); });

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void useCity(int index) {
        String[] c = Cities.LIST[index];
        setPlace(c[0], Double.parseDouble(c[1]), Double.parseDouble(c[2]), c[3]);
    }

    private void setPlace(String name, double latitude, double longitude, String zoneId) {
        placeName = name;
        lat = latitude;
        lon = longitude;
        zone = TimeZone.getTimeZone(zoneId);
        prefs.edit().putString("name", name).putFloat("lat", (float) lat).putFloat("lon", (float) lon)
                .putString("zone", zoneId).apply();
    }

    private void show() {
        cityBtn.setText(placeName + "  ▾");
        Calendar day = Calendar.getInstance(zone);
        day.add(Calendar.DAY_OF_YEAR, dayOffset);
        DateFormat dateFormat = DateFormat.getDateInstance(DateFormat.FULL);
        dateFormat.setTimeZone(zone);
        String date = dateFormat.format(day.getTime());
        dateView.setText(dayOffset == 0 ? getString(R.string.today) + " · " + date : date);

        rows.removeAllViews();
        double[] sun = Sun.riseSet(day.get(Calendar.DAY_OF_YEAR), day.getActualMaximum(Calendar.DAY_OF_YEAR), lat, lon);
        if (sun == null) {
            nextView.setText(R.string.no_sun);
            return;
        }
        // 00:00 UTC of that calendar date.
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH));
        long base = utc.getTimeInMillis();
        // Rounded to stay on the safe side: morning times up to the next minute, sunset down.
        long sunrise = base + (long) Math.ceil(sun[0]) * MINUTE;
        long sunset = base + (long) Math.floor(sun[1]) * MINUTE;
        long length = sunset - sunrise;
        long navkarsi = sunrise + 48 * MINUTE;

        DateFormat time = DateFormat.getTimeInstance(DateFormat.SHORT);
        time.setTimeZone(zone);
        addRow(R.string.sunrise, 0, time.format(new Date(sunrise)), false);
        addRow(R.string.navkarsi, R.string.navkarsi_sub, time.format(new Date(navkarsi)), true);
        addRow(R.string.porsi, R.string.porsi_sub, time.format(new Date(up(sunrise + length / 4))), false);
        addRow(R.string.sadh_porsi, R.string.sadh_sub, time.format(new Date(up(sunrise + length * 3 / 8))), false);
        addRow(R.string.purimaddh, R.string.purimaddh_sub, time.format(new Date(up(sunrise + length / 2))), false);
        addRow(R.string.avaddh, R.string.avaddh_sub, time.format(new Date(up(sunrise + length * 3 / 4))), false);
        addRow(R.string.chovihar, R.string.chovihar_sub, time.format(new Date(sunset)), true);

        long now = System.currentTimeMillis();
        if (dayOffset != 0) {
            nextView.setText("");
            nextView.setVisibility(View.GONE);
        } else {
            nextView.setVisibility(View.VISIBLE);
            if (now < navkarsi) nextView.setText(getString(R.string.next_in, getString(R.string.navkarsi), span(navkarsi - now)));
            else if (now < sunset) nextView.setText(getString(R.string.next_in, getString(R.string.chovihar), span(sunset - now)));
            else nextView.setText(R.string.sun_set);
        }
    }

    private static long up(long millis) { return (millis + MINUTE - 1) / MINUTE * MINUTE; }

    private String span(long millis) {
        long minutes = (millis + MINUTE - 1) / MINUTE;
        return getString(R.string.duration, (int) (minutes / 60), (int) (minutes % 60));
    }

    private void addRow(int label, int sub, String time, boolean strong) {
        View row = LayoutInflater.from(this).inflate(R.layout.time_row, rows, false);
        TextView l = row.findViewById(R.id.label), s = row.findViewById(R.id.sub), t = row.findViewById(R.id.time);
        l.setText(label);
        if (sub != 0) s.setText(sub); else s.setVisibility(View.GONE);
        t.setText(time);
        if (strong) {
            row.setBackgroundResource(R.drawable.row_strong);
            l.setTextSize(22);
            t.setTextSize(30);
        }
        rows.addView(row);
    }

    private void chooseCity() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        EditText search = new EditText(this);
        search.setHint(R.string.search);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setMaxLines(1);
        ListView list = new ListView(this);
        ArrayList<String> items = new ArrayList<>();
        items.add(getString(R.string.other_place));
        for (String n : Cities.names()) items.add(n);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        list.setAdapter(adapter);
        box.addView(search);
        box.addView(list);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.choose_city).setView(box)
                .setNegativeButton(android.R.string.cancel, null).create();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { adapter.getFilter().filter(s); }
            @Override public void afterTextChanged(Editable s) { }
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            String name = adapter.getItem(position);
            dialog.dismiss();
            int index = Cities.indexOf(name);
            if (index >= 0) {
                useCity(index);
                dayOffset = 0;
                show();
            } else {
                otherPlace();
            }
        });
        dialog.show();
    }

    private void otherPlace() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        EditText la = new EditText(this), lo = new EditText(this);
        int type = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED;
        la.setInputType(type);
        lo.setInputType(type);
        la.setHint(getString(R.string.latitude) + "  (19.076)");
        lo.setHint(getString(R.string.longitude) + "  (72.878)");
        box.addView(la);
        box.addView(lo);
        new AlertDialog.Builder(this).setTitle(R.string.other_place).setView(box)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    try {
                        double a = Double.parseDouble(la.getText().toString().trim().replace(',', '.'));
                        double o = Double.parseDouble(lo.getText().toString().trim().replace(',', '.'));
                        if (a < -90 || a > 90 || o < -180 || o > 180) return;
                        // A typed place uses the phone's own time zone.
                        setPlace(String.format(Locale.US, "%.3f, %.3f", a, o), a, o, TimeZone.getDefault().getID());
                        dayOffset = 0;
                        show();
                    } catch (NumberFormatException ignored) {
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, MENU_PRIVACY, 0, R.string.privacy_settings);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_PRIVACY) {
            AdsConsent.showPrivacyOptions(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
