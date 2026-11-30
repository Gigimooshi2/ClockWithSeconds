package com.suit.bigbuttoncalculator;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.math.BigDecimal;

public class MainActivity extends AppCompatActivity {

    static final String PREFS = "calc";
    static final String KEY_LAST = "last";

    private final Calc calc = new Calc();
    private AdView adView;
    private TextView display, expression;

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

        display = findViewById(R.id.display);
        expression = findViewById(R.id.expression);

        int[] digits = {R.id.b0, R.id.b1, R.id.b2, R.id.b3, R.id.b4, R.id.b5, R.id.b6, R.id.b7, R.id.b8, R.id.b9};
        for (int i = 0; i < digits.length; i++) {
            char d = (char) ('0' + i);
            findViewById(digits[i]).setOnClickListener(v -> press(v, () -> calc.digit(d)));
        }
        findViewById(R.id.bDot).setOnClickListener(v -> press(v, calc::dot));
        findViewById(R.id.bClear).setOnClickListener(v -> press(v, calc::clear));
        findViewById(R.id.bBack).setOnClickListener(v -> press(v, calc::backspace));
        findViewById(R.id.bPercent).setOnClickListener(v -> press(v, calc::percent));
        findViewById(R.id.bNeg).setOnClickListener(v -> press(v, calc::negate));
        findViewById(R.id.bAdd).setOnClickListener(v -> press(v, () -> calc.operator('+')));
        findViewById(R.id.bSub).setOnClickListener(v -> press(v, () -> calc.operator('−')));
        findViewById(R.id.bMul).setOnClickListener(v -> press(v, () -> calc.operator('×')));
        findViewById(R.id.bDiv).setOnClickListener(v -> press(v, () -> calc.operator('÷')));
        findViewById(R.id.bEq).setOnClickListener(v -> press(v, () -> {
            BigDecimal r = calc.equals();
            if (r != null) saveLast(Calc.format(r));
        }));

        // Long-press the number to copy it.
        display.setOnLongClickListener(v -> {
            android.content.ClipboardManager cm = getSystemService(android.content.ClipboardManager.class);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("result", display.getText().toString().replace(",", "")));
            if (Build.VERSION.SDK_INT < 33) android.widget.Toast.makeText(this, R.string.copied, android.widget.Toast.LENGTH_SHORT).show();
            return true;
        });

        refresh();
        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void press(View v, Runnable action) {
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
        action.run();
        refresh();
    }

    private void refresh() {
        String shown = calc.display();
        display.setText(Calc.DIVIDE_BY_ZERO.equals(shown) ? getString(R.string.divide_by_zero) : shown);
        expression.setText(calc.expression);
    }

    private void saveLast(String value) {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        p.edit().putString(KEY_LAST, value).apply();
        AppWidget.updateAll(this);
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
