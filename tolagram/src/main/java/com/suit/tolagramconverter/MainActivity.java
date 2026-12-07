package com.suit.tolagramconverter;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;

/**
 * Converts gold and silver weights between tola, masha, ratti and grams, and works out the
 * price of that weight from a rate the user types in. Big keys, no system keyboard.
 */
public class MainActivity extends AppCompatActivity {

    /** The traditional tola: 180 grains. Many Indian jewellers instead round a tola to 10 grams. */
    private static final double TOLA_GRAMS = 11.6638038;
    private static final int TOLA = 0, MASHA = 1, RATTI = 2, GRAM = 3, RATE = 4;
    private static final int MAX_DIGITS = 12;
    private static final int MENU_PRIVACY = 1;

    private final View[] rows = new View[5];
    private TextView breakdown, price;
    private SharedPreferences prefs;
    private AdView adView;

    private int active = TOLA;          // which line the keys type into
    private String weightText = "1";    // what was typed, in the unit of weightUnit
    private int weightUnit = TOLA;
    private String rateText = "";
    private boolean ratePerTola = true;
    private boolean tenGramTola;
    private boolean fresh = true;       // the next digit replaces the number instead of adding to it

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

        prefs = getSharedPreferences("tola", MODE_PRIVATE);
        weightText = prefs.getString("weight", "1");
        weightUnit = prefs.getInt("unit", TOLA);
        rateText = prefs.getString("rate", "");
        ratePerTola = prefs.getBoolean("perTola", true);
        tenGramTola = prefs.getBoolean("tenGram", false);
        active = weightUnit;

        breakdown = findViewById(R.id.breakdown);
        price = findViewById(R.id.price);
        LinearLayout units = findViewById(R.id.units);
        int[] names = {R.string.unit_tola, R.string.unit_masha, R.string.unit_ratti, R.string.unit_gram};
        for (int i = 0; i < 4; i++) {
            rows[i] = addRow(units, getString(names[i]), i);
        }
        rows[RATE] = addRow(findViewById(R.id.rateBox), "", RATE);
        // Tapping the rate line a second time switches between "per tola" and "per 10 g".
        rows[RATE].setOnClickListener(v -> {
            if (active == RATE) ratePerTola = !ratePerTola;
            select(RATE);
        });

        int[] digitIds = {R.id.key_k0, R.id.key_k1, R.id.key_k2, R.id.key_k3, R.id.key_k4,
                R.id.key_k5, R.id.key_k6, R.id.key_k7, R.id.key_k8, R.id.key_k9};
        for (int i = 0; i < 10; i++) {
            final String digit = String.valueOf(i);
            findViewById(digitIds[i]).setOnClickListener(v -> type(digit));
        }
        findViewById(R.id.key_dot).setOnClickListener(v -> type("."));
        View back = findViewById(R.id.key_back);
        back.setOnClickListener(v -> backspace());
        back.setOnLongClickListener(v -> {
            setText("");
            refresh();
            return true;
        });

        RadioGroup size = findViewById(R.id.tolaSize);
        size.check(tenGramTola ? R.id.tolaTen : R.id.tolaStandard);
        size.setOnCheckedChangeListener((g, id) -> {
            tenGramTola = id == R.id.tolaTen;
            refresh();
        });

        refresh();
        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private View addRow(LinearLayout parent, String name, int index) {
        View row = LayoutInflater.from(this).inflate(R.layout.unit_row, parent, false);
        ((TextView) row.findViewById(R.id.unit)).setText(name);
        row.setOnClickListener(v -> select(index));
        parent.addView(row);
        return row;
    }

    // ------------------------------------------------------------------ typing

    /** Makes a line the one the keys type into. A weight line keeps the amount it was showing. */
    private void select(int index) {
        if (index != RATE && index != weightUnit) {
            weightText = plain(gramsNow() / gramsPer(index));
            weightUnit = index;
        }
        active = index;
        fresh = true;
        refresh();
    }

    private String text() {
        return active == RATE ? rateText : weightText;
    }

    private void setText(String s) {
        if (active == RATE) rateText = s; else weightText = s;
    }

    private void type(String key) {
        String s = fresh ? "" : text();
        fresh = false;
        if (key.equals(".")) {
            if (s.contains(".")) return;
            if (s.isEmpty()) s = "0";
        } else if (s.equals("0")) {
            s = "";
        }
        if (s.replace(".", "").length() >= MAX_DIGITS) return;
        setText(s + key);
        refresh();
    }

    private void backspace() {
        String s = text();
        fresh = false;
        setText(s.isEmpty() ? "" : s.substring(0, s.length() - 1));
        refresh();
    }

    // ------------------------------------------------------------------ sums

    private double tolaGrams() {
        return tenGramTola ? 10.0 : TOLA_GRAMS;
    }

    private double gramsPer(int unit) {
        switch (unit) {
            case TOLA: return tolaGrams();
            case MASHA: return tolaGrams() / 12;
            case RATTI: return tolaGrams() / 96;
            default: return 1;
        }
    }

    private static double parse(String s) {
        try {
            return s.isEmpty() || s.equals(".") ? 0 : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private double gramsNow() {
        return parse(weightText) * gramsPer(weightUnit);
    }

    private static final DecimalFormat PLAIN =
            new DecimalFormat("0.####", DecimalFormatSymbols.getInstance(Locale.US));

    /** A number with Western digits and up to four decimals, the same on every phone. */
    private static String plain(double v) {
        return PLAIN.format(v);
    }

    // ------------------------------------------------------------------ showing

    private void refresh() {
        double grams = gramsNow();
        for (int i = 0; i < 4; i++) {
            String shown = i == weightUnit
                    ? (weightText.isEmpty() ? "0" : weightText)
                    : plain(grams / gramsPer(i));
            ((TextView) rows[i].findViewById(R.id.value)).setText(shown);
            rows[i].setSelected(i == active);
        }

        // The same weight the traditional way: whole tola, whole masha, then ratti.
        double ratti = grams / gramsPer(RATTI);
        long wholeTola = (long) Math.floor(ratti / 96 + 1e-9);
        double rest = Math.max(0, ratti - wholeTola * 96);
        long wholeMasha = (long) Math.floor(rest / 8 + 1e-9);
        double lastRatti = Math.max(0, rest - wholeMasha * 8);
        breakdown.setText(getString(R.string.breakdown, String.valueOf(wholeTola),
                String.valueOf(wholeMasha), new DecimalFormat("0.#",
                        DecimalFormatSymbols.getInstance(Locale.US)).format(lastRatti)));

        ((TextView) rows[RATE].findViewById(R.id.unit)).setText(
                ratePerTola ? R.string.rate_per_tola : R.string.rate_per_10g);
        TextView rateValue = rows[RATE].findViewById(R.id.value);
        rateValue.setText(rateText.isEmpty() ? "0" : rateText);
        rows[RATE].setSelected(active == RATE);

        double rate = parse(rateText);
        if (rate > 0) {
            double amount = rate * (ratePerTola ? grams / tolaGrams() : grams / 10);
            NumberFormat money = NumberFormat.getNumberInstance(Locale.getDefault());
            money.setMaximumFractionDigits(2);
            price.setText(getString(R.string.price, money.format(amount)));
        } else {
            price.setText(R.string.rate_hint);
        }

        prefs.edit().putString("weight", weightText).putInt("unit", weightUnit)
                .putString("rate", rateText).putBoolean("perTola", ratePerTola)
                .putBoolean("tenGram", tenGramTola).apply();
    }

    // ------------------------------------------------------------------ plumbing

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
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
        return true;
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
