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

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;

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
        });

        adView = findViewById(R.id.adView);
        new Thread(() -> MobileAds.initialize(this, status -> {})).start();
        adView.loadAd(new AdRequest.Builder().build());
    }

    private void buildDigits() {
        float dp = getResources().getDisplayMetrics().density;
        boolean landscape = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        int gap = (int) (4 * dp);
        for (int i = 0; i < 6; i++) {
            if (i == 2 || i == 4) {
                TextView colon = new TextView(this);
                colon.setText(":");
                colon.setTextColor(Color.rgb(200, 200, 200));
                colon.setTextSize(landscape ? 56 : 32);
                colon.setGravity(Gravity.CENTER);
                digitsRow.addView(colon, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            }
            digits[i] = new FlipDigit(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 0, 1);
            lp.setMargins(gap, 0, gap, 0);
            digitsRow.addView(digits[i], lp);
        }
        // Cards are 1.45x taller than wide.
        digitsRow.post(() -> {
            int w = digits[0].getWidth();
            int h = (int) Math.min(w * 1.45f, digitsRow.getHeight() * 0.9f);
            for (FlipDigit d : digits) {
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) d.getLayoutParams();
                lp.height = h;
                d.setLayoutParams(lp);
            }
        });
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
        digitsRow.removeAllViews();
        buildDigits();
        update(false);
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
