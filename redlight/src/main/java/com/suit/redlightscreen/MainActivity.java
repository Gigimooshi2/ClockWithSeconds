package com.suit.redlightscreen;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/** Fills the screen with red light. Tap to hide everything else; the screen stays on. */
public class MainActivity extends BaseActivity {

    private View light, controls;
    private SeekBar bright, shade;
    private TextView brightLabel, shadeLabel;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        if (getSupportActionBar() != null) getSupportActionBar().hide();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        prefs = getSharedPreferences("red", MODE_PRIVATE);
        light = findViewById(R.id.light); controls = findViewById(R.id.controls);
        bright = findViewById(R.id.bright); shade = findViewById(R.id.shade);
        brightLabel = findViewById(R.id.brightLabel); shadeLabel = findViewById(R.id.shadeLabel);

        bright.setProgress(prefs.getInt("bright", 59));
        shade.setProgress(prefs.getInt("shade", 90));
        SeekBar.OnSeekBarChangeListener l = new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) { apply(); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) {
                prefs.edit().putInt("bright", bright.getProgress()).putInt("shade", shade.getProgress()).apply();
            }
        };
        bright.setOnSeekBarChangeListener(l); shade.setOnSeekBarChangeListener(l);
        light.setOnClickListener(v -> showControls(controls.getVisibility() != View.VISIBLE));
        controls.setOnClickListener(v -> { });   // taps on the panel do not hide it
        apply();
    }

    private void apply() {
        int b = bright.getProgress() + 1, s = shade.getProgress() + 10;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = b / 100f;
        getWindow().setAttributes(lp);
        light.setBackgroundColor(Color.rgb(Math.round(255 * s / 100f), 0, 0));
        brightLabel.setText(getString(R.string.brightness, b));
        shadeLabel.setText(getString(R.string.intensity, s));
    }

    private void showControls(boolean show) {
        controls.setVisibility(show ? View.VISIBLE : View.GONE);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), light);
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        if (show) { c.show(WindowInsetsCompat.Type.systemBars()); if (adView != null) adView.resume(); }
        else { c.hide(WindowInsetsCompat.Type.systemBars()); if (adView != null) adView.pause(); }
    }
}
