package com.suit.flipclockwithseconds;

import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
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
    private final FlipDigit[] digits = new FlipDigit[6];
    private LinearLayout digitsRow;
    private TextView ampm;
    private SharedPreferences prefs;
    private boolean is24;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            update(true);
            long now = System.currentTimeMillis();
            digitsRow.postDelayed(this, 1000 - (now % 1000));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); // desk clock: stays on while open

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = getPreferences(MODE_PRIVATE);
        is24 = prefs.getBoolean("is24", false);
        digitsRow = findViewById(R.id.digits);
        ampm = findViewById(R.id.ampm);
        buildDigits();

        root.setOnClickListener(v -> {
            is24 = !is24;
            prefs.edit().putBoolean("is24", is24).apply();
            update(false);
            AppWidget.updateAll(this);
        });

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, findViewById(R.id.privacyLink));
    }

    private void buildDigits() {
        digitsRow.removeAllViews();
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        digitsRow.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        for (int i = 0; i < 6; i++) digits[i] = new FlipDigit(this);
        // Size the cards once the space is known: one row in landscape, HH:MM over SS in portrait.
        digitsRow.getViewTreeObserver().addOnGlobalLayoutListener(
                new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        if (digitsRow.getWidth() == 0) return;
                        boolean wide = digitsRow.getWidth() > digitsRow.getHeight();
                        if (wide != landscape && digitsRow.getHeight() > 0) return; // old size, wait for relayout
                        digitsRow.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                        layoutCards(landscape);
                    }
                });
        digitsRow.requestLayout();
    }

    private void layoutCards(boolean landscape) {
        float dp = getResources().getDisplayMetrics().density;
        int gap = (int) (5 * dp);
        int w = digitsRow.getWidth() - digitsRow.getPaddingLeft() - digitsRow.getPaddingRight();
        int h = digitsRow.getHeight();
        int cardW, cardH;
        if (landscape) {
            cardW = (int) Math.min(w / 7.0f, h * 0.85f / 1.4f);
        } else {
            cardW = (int) Math.min(w / 4.8f, h * 0.44f / 1.4f);
        }
        cardH = (int) (cardW * 1.4f);
        if (landscape) {
            digitsRow.addView(row(0, 6, cardW, cardH, gap));
        } else {
            digitsRow.addView(row(0, 4, cardW, cardH, gap));
            LinearLayout seconds = row(4, 6, cardW, cardH, gap);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (cardH * 0.12f);
            digitsRow.addView(seconds, lp);
        }
        update(false);
    }

    /** A centered row of cards digits[from..to), with a colon between each pair. */
    private LinearLayout row(int from, int to, int cardW, int cardH, int gap) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        for (int i = from; i < to; i++) {
            if (i > from && i % 2 == 0) {
                TextView colon = new TextView(this);
                colon.setText(":");
                colon.setTextColor(Color.rgb(200, 200, 200));
                colon.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, cardH * 0.4f);
                colon.setGravity(Gravity.CENTER);
                row.addView(colon, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            if (digits[i].getParent() != null) ((android.view.ViewGroup) digits[i].getParent()).removeView(digits[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, cardH);
            lp.setMargins(gap, 0, gap, 0);
            row.addView(digits[i], lp);
        }
        return row;
    }

    private void update(boolean animate) {
        Calendar c = Calendar.getInstance();
        int h = c.get(Calendar.HOUR_OF_DAY);
        if (!is24) {
            ampm.setText(h < 12 ? "AM" : "PM");
            h = h % 12;
            if (h == 0) h = 12;
        } else {
            ampm.setText("");
        }
        String s = String.format(Locale.US, "%02d%02d%02d", h, c.get(Calendar.MINUTE), c.get(Calendar.SECOND));
        for (int i = 0; i < 6; i++) digits[i].setValue(String.valueOf(s.charAt(i)), animate);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        buildDigits();
    }

    @Override
    protected void onPause() {
        digitsRow.removeCallbacks(ticker);
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        update(false);
        digitsRow.post(ticker);
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }
}
