package com.suit.unixtimestampconverter;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private AdView adView;
    private TextView nowSeconds, nowMillis, tsResult, dateResultSec, dateResultMs, pickedDate;
    private EditText tsInput;
    private SwitchCompat utcSwitch;
    private final Calendar picked = Calendar.getInstance();
    private long pickedMillis;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            nowSeconds.setText(String.valueOf(now / 1000));
            nowMillis.setText(getString(R.string.millis_value, now));
            handler.postDelayed(this, 100);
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

        nowSeconds = findViewById(R.id.nowSeconds);
        nowMillis = findViewById(R.id.nowMillis);
        tsInput = findViewById(R.id.tsInput);
        tsResult = findViewById(R.id.tsResult);
        pickedDate = findViewById(R.id.pickedDate);
        dateResultSec = findViewById(R.id.dateResultSec);
        dateResultMs = findViewById(R.id.dateResultMs);
        utcSwitch = findViewById(R.id.utcSwitch);

        findViewById(R.id.copyNow).setOnClickListener(v -> copy(String.valueOf(System.currentTimeMillis() / 1000)));
        findViewById(R.id.copyNowMs).setOnClickListener(v -> copy(String.valueOf(System.currentTimeMillis())));
        findViewById(R.id.useNow).setOnClickListener(v -> {
            tsInput.setText(String.valueOf(System.currentTimeMillis() / 1000));
            tsInput.setSelection(tsInput.getText().length());
        });

        tsInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { convertTimestamp(); }
        });

        Button pickDay = findViewById(R.id.pickDay);
        Button pickTime = findViewById(R.id.pickTime);
        pickDay.setOnClickListener(v -> new DatePickerDialog(this, (dp, y, m, d) -> {
            picked.set(y, m, d);
            convertDate();
        }, picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH)).show());
        pickTime.setOnClickListener(v -> new TimePickerDialog(this, (tp, h, min) -> {
            picked.set(Calendar.HOUR_OF_DAY, h);
            picked.set(Calendar.MINUTE, min);
            picked.set(Calendar.SECOND, 0);
            convertDate();
        }, picked.get(Calendar.HOUR_OF_DAY), picked.get(Calendar.MINUTE), DateFormat.is24HourFormat(this)).show());
        utcSwitch.setOnCheckedChangeListener((b, checked) -> convertDate());
        dateResultSec.setOnClickListener(v -> copy(String.valueOf(pickedMillis / 1000)));
        dateResultMs.setOnClickListener(v -> copy(String.valueOf(pickedMillis)));

        picked.set(Calendar.SECOND, 0);
        picked.set(Calendar.MILLISECOND, 0);
        convertDate();
        convertTimestamp();

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    /** Reads the typed number as seconds, milliseconds or microseconds (by its size) and shows the date. */
    private void convertTimestamp() {
        String raw = tsInput.getText().toString().trim();
        if (raw.isEmpty() || raw.equals("-")) {
            tsResult.setText(R.string.ts_hint);
            return;
        }
        long value;
        try {
            value = Long.parseLong(raw);
        } catch (NumberFormatException e) {
            tsResult.setText(R.string.ts_invalid);
            return;
        }
        long abs = Math.abs(value);
        long millis;
        int unit;
        if (abs >= 100_000_000_000_000L) { millis = value / 1000; unit = R.string.unit_micro; }
        else if (abs >= 100_000_000_000L) { millis = value; unit = R.string.unit_milli; }
        else { millis = value * 1000; unit = R.string.unit_sec; }

        SimpleDateFormat utc = new SimpleDateFormat("EEE, d MMM yyyy HH:mm:ss 'UTC'", Locale.US);
        utc.setTimeZone(TimeZone.getTimeZone("UTC"));
        SimpleDateFormat local = new SimpleDateFormat("EEE, d MMM yyyy " + (DateFormat.is24HourFormat(this) ? "HH:mm:ss" : "h:mm:ss a") + " zzz", Locale.getDefault());
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));
        CharSequence relative = DateUtils.getRelativeTimeSpanString(millis, System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS);

        tsResult.setText(getString(R.string.ts_result, getString(unit), utc.format(millis), local.format(millis), iso.format(millis), relative));
    }

    /** Turns the picked date and time (in local time or UTC) into a timestamp. */
    private void convertDate() {
        Calendar c = Calendar.getInstance(utcSwitch.isChecked() ? TimeZone.getTimeZone("UTC") : TimeZone.getDefault());
        c.clear();
        c.set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH),
                picked.get(Calendar.HOUR_OF_DAY), picked.get(Calendar.MINUTE), 0);
        pickedMillis = c.getTimeInMillis();
        SimpleDateFormat f = new SimpleDateFormat("EEE, d MMM yyyy " + (DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm a"), Locale.getDefault());
        pickedDate.setText(getString(R.string.picked, f.format(picked.getTime()), utcSwitch.isChecked() ? "UTC" : TimeZone.getDefault().getID()));
        dateResultSec.setText(getString(R.string.result_seconds, pickedMillis / 1000));
        dateResultMs.setText(getString(R.string.result_millis, pickedMillis));
    }

    private void copy(String text) {
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        cm.setPrimaryClip(ClipData.newPlainText("timestamp", text));
        // Android 13+ shows its own "copied" confirmation.
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, getString(R.string.copied, text), Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
        if (adView != null) adView.resume();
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
