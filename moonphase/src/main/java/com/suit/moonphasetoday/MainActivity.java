package com.suit.moonphasetoday;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

import java.text.DateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    static final double SYNODIC_MONTH = 29.530588853;      // days
    static final double KNOWN_NEW_MOON_JD = 2451550.1;    // 6 Jan 2000, 14:24 UTC

    private AdView adView;
    private MoonView moon;
    private TextView date, phaseName, details;
    private Date shown = new Date();
    private boolean showingToday = true;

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

        moon = findViewById(R.id.moon);
        date = findViewById(R.id.date);
        phaseName = findViewById(R.id.phaseName);
        details = findViewById(R.id.details);

        findViewById(R.id.pick).setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            c.setTime(shown);
            new DatePickerDialog(this, (view, y, m, d) -> {
                Calendar picked = Calendar.getInstance();
                picked.set(y, m, d, 21, 0, 0); // evening, when people look at the moon
                shown = picked.getTime();
                showingToday = false;
                show();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
        findViewById(R.id.today).setOnClickListener(v -> {
            shown = new Date();
            showingToday = true;
            show();
        });

        adView = findViewById(R.id.adView);
        new Thread(() -> MobileAds.initialize(this, status -> {})).start();
        adView.loadAd(new AdRequest.Builder().build());
    }

    /** Fraction of the lunar cycle at a moment: 0 = new moon, 0.5 = full moon. */
    static double phaseAt(long millis) {
        double jd = millis / 86400000.0 + 2440587.5;
        double f = ((jd - KNOWN_NEW_MOON_JD) / SYNODIC_MONTH) % 1.0;
        return f < 0 ? f + 1 : f;
    }

    private int phaseNameRes(double f) {
        if (f < 0.0339 || f >= 0.9661) return R.string.new_moon;
        if (f < 0.216) return R.string.waxing_crescent;
        if (f < 0.284) return R.string.first_quarter;
        if (f < 0.466) return R.string.waxing_gibbous;
        if (f < 0.534) return R.string.full_moon;
        if (f < 0.716) return R.string.waning_gibbous;
        if (f < 0.784) return R.string.last_quarter;
        return R.string.waning_crescent;
    }

    private void show() {
        long t = shown.getTime();
        double f = phaseAt(t);
        double illum = (1 - Math.cos(2 * Math.PI * f)) / 2;
        double age = f * SYNODIC_MONTH;
        double toFull = (f < 0.5 ? 0.5 - f : 1.5 - f) * SYNODIC_MONTH;
        double toNew = (1 - f) * SYNODIC_MONTH;

        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);
        moon.setPhase((float) f);
        date.setText((showingToday ? getString(R.string.today) + " · " : "")
                + DateFormat.getDateInstance(DateFormat.FULL).format(shown));
        phaseName.setText(phaseNameRes(f));
        details.setText(getString(R.string.details,
                String.format(Locale.getDefault(), "%.0f", illum * 100),
                String.format(Locale.getDefault(), "%.1f", age),
                df.format(new Date(t + (long) (toFull * 86400000L))),
                df.format(new Date(t + (long) (toNew * 86400000L)))));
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
        if (showingToday) shown = new Date();
        show();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }
}
