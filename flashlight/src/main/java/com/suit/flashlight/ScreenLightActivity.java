package com.suit.flashlight;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/** The whole screen as a lamp, at full brightness: a soft light, and the light of phones with no flash. */
public class ScreenLightActivity extends Activity {
    private static final int[] IDS = {R.id.white, R.id.warm, R.id.red};
    private static final int[] COLORS = {R.color.light_white, R.color.light_warm, R.color.light_red};
    private SharedPreferences prefs;
    private View root, controls;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.screen_light);
        prefs = getSharedPreferences("flashlight", MODE_PRIVATE);
        root = findViewById(R.id.root);
        controls = findViewById(R.id.controls);

        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL;
        getWindow().setAttributes(lp);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        for (int i = 0; i < IDS.length; i++) {
            final int n = i;
            findViewById(IDS[i]).setOnClickListener(v -> choose(n, true));
        }
        findViewById(R.id.close).setOnClickListener(v -> finish());
        // A tap on the light hides the buttons, for a clean lamp; another brings them back.
        root.setOnClickListener(v -> controls.setVisibility(
                controls.getVisibility() == View.VISIBLE ? View.INVISIBLE : View.VISIBLE));
        choose(Math.max(0, Math.min(IDS.length - 1, prefs.getInt("screen_color", 0))), false);
    }

    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) hideBars();
    }

    private void choose(int n, boolean save) {
        root.setBackgroundColor(getColor(COLORS[n]));
        for (int i = 0; i < IDS.length; i++) findViewById(IDS[i]).setActivated(i == n);
        if (save) prefs.edit().putInt("screen_color", n).apply();
    }

    @SuppressWarnings("deprecation")
    private void hideBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }
}
