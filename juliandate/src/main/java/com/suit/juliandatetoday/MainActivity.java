package com.suit.juliandatetoday;

import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.text.DateFormat;
import java.util.Calendar;

/** Shows today's Julian (ordinal) date in the usual formats and converts both ways. */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;

    private TextView dateLine, big, longForm, shortForm, dayOf, daysLeft, week, jdn, pickResult, typeResult;
    private EditText input;
    private AdView adView;
    private Calendar picked;
    private int shownDay = -1;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            showToday();
            handler.postDelayed(this, 30_000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        dateLine = findViewById(R.id.dateLine);
        big = findViewById(R.id.big);
        longForm = findViewById(R.id.longForm);
        shortForm = findViewById(R.id.shortForm);
        dayOf = findViewById(R.id.dayOf);
        daysLeft = findViewById(R.id.daysLeft);
        week = findViewById(R.id.week);
        jdn = findViewById(R.id.jdn);
        pickResult = findViewById(R.id.pickResult);
        typeResult = findViewById(R.id.typeResult);
        input = findViewById(R.id.input);

        View.OnClickListener copy = v -> copy(((TextView) v).getText().toString());
        big.setOnClickListener(copy);
        longForm.setOnClickListener(copy);
        shortForm.setOnClickListener(copy);
        pickResult.setOnClickListener(v -> { if (picked != null) copy(Julian.yyddd(picked)); });

        findViewById(R.id.pick).setOnClickListener(v -> pickDate());
        input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { showTyped(); }
        });

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void showToday() {
        Calendar now = Calendar.getInstance();
        int key = now.get(Calendar.YEAR) * 1000 + Julian.dayOfYear(now);
        if (key == shownDay) return;
        shownDay = key;
        dateLine.setText(DateFormat.getDateInstance(DateFormat.FULL).format(now.getTime()));
        big.setText(Julian.yyddd(now));
        longForm.setText(Julian.yyyyddd(now));
        shortForm.setText(Julian.ddd(now));
        int day = Julian.dayOfYear(now), total = Julian.daysInYear(now);
        dayOf.setText(getString(R.string.day_of_year, day, total));
        daysLeft.setText(getString(R.string.days_left, total - day));
        week.setText(getString(R.string.week, now.get(Calendar.WEEK_OF_YEAR)));
        jdn.setText(getString(R.string.jdn, String.valueOf(Julian.dayNumber(now))));
        showTyped();
        JulianWidget.refresh(this);
    }

    private void pickDate() {
        Calendar start = picked != null ? picked : Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            picked = Calendar.getInstance();
            picked.clear();
            picked.set(y, m, d);
            pickResult.setText(DateFormat.getDateInstance(DateFormat.MEDIUM).format(picked.getTime())
                    + "  →  " + Julian.yyddd(picked) + "  ·  " + Julian.yyyyddd(picked));
            pickResult.setVisibility(View.VISIBLE);
        }, start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTyped() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            typeResult.setText("");
            return;
        }
        Calendar c = Julian.parse(text, Calendar.getInstance());
        typeResult.setText(c == null ? getString(R.string.invalid)
                : DateFormat.getDateInstance(DateFormat.FULL).format(c.getTime()));
    }

    private void copy(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text));
        // Android 13+ shows its own "copied" bubble.
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        shownDay = -1;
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
