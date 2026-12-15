package com.suit.flashlight;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** The one screen: a big button, and the light is already on when it opens. */
public class MainActivity extends Activity implements Light.Listener {
    private Light light;
    private SharedPreferences prefs;
    private ImageView power;
    private TextView status, hint, steady, sos, strobe;
    private View speedRow, levelRow;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.main_activity);
        light = Light.get(this);
        prefs = getSharedPreferences("flashlight", MODE_PRIVATE);

        View root = findViewById(R.id.root);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            return in;
        });

        power = findViewById(R.id.power);
        status = findViewById(R.id.status);
        hint = findViewById(R.id.hint);
        steady = findViewById(R.id.steady);
        sos = findViewById(R.id.sos);
        strobe = findViewById(R.id.strobe);
        speedRow = findViewById(R.id.speed_row);
        levelRow = findViewById(R.id.level_row);

        power.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            if (!light.hasFlash()) {
                openScreenLight();
                return;
            }
            light.setActive(!light.isActive());
        });
        steady.setOnClickListener(v -> light.setMode(Light.STEADY));
        sos.setOnClickListener(v -> light.setMode(Light.SOS));
        strobe.setOnClickListener(v -> light.setMode(Light.STROBE));
        findViewById(R.id.screen_light).setOnClickListener(v -> openScreenLight());

        SeekBar speed = findViewById(R.id.speed);
        speed.setProgress(light.strobeHz() - 1);
        speed.setOnSeekBarChangeListener(new Seek() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) light.setStrobeHz(p + 1);
            }
        });

        SeekBar level = findViewById(R.id.level);
        level.setMax(Math.max(1, light.maxLevel() - 1));
        level.setProgress(light.level() - 1);
        level.setOnSeekBarChangeListener(new Seek() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user) light.setLevel(p + 1);
            }
        });

        Switch autoOn = findViewById(R.id.auto_on);
        autoOn.setChecked(prefs.getBoolean("auto_on", true));
        autoOn.setOnCheckedChangeListener((b, on) ->
                prefs.edit().putBoolean("auto_on", on).apply());

        // Immediate: opening the app is asking for light.
        if (saved == null && light.hasFlash() && prefs.getBoolean("auto_on", true)
                && !light.isActive()) {
            light.setActive(true);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        light.addListener(this);
        render();
    }

    @Override
    protected void onStop() {
        super.onStop();
        light.removeListener(this);
        // A steady light stays on after leaving. A blinking one needs the app awake, so it ends.
        if (!isChangingConfigurations() && light.isActive() && light.mode() != Light.STEADY) {
            light.setActive(false);
        }
    }

    @Override
    public void onLightChanged() {
        render();
    }

    private void openScreenLight() {
        startActivity(new Intent(this, ScreenLightActivity.class));
    }

    private void render() {
        boolean on = light.isActive();
        int mode = light.mode();
        power.setActivated(on);
        power.setContentDescription(getString(on ? R.string.turn_off : R.string.turn_on));
        status.setText(!on ? getString(R.string.off)
                : mode == Light.SOS ? getString(R.string.sos)
                : mode == Light.STROBE ? getString(R.string.strobe)
                : getString(R.string.on));
        status.setTextColor(getColor(on ? R.color.amber : R.color.text));
        steady.setActivated(mode == Light.STEADY);
        sos.setActivated(mode == Light.SOS);
        strobe.setActivated(mode == Light.STROBE);
        speedRow.setVisibility(mode == Light.STROBE ? View.VISIBLE : View.GONE);
        levelRow.setVisibility(light.maxLevel() > 1 && mode == Light.STEADY
                ? View.VISIBLE : View.GONE);
        findViewById(R.id.modes).setVisibility(light.hasFlash() ? View.VISIBLE : View.GONE);
        if (!light.hasFlash()) {
            hint.setText(R.string.no_flash);
            hint.setVisibility(View.VISIBLE);
        } else if (light.hasFailed()) {
            hint.setText(R.string.failed);
            hint.setVisibility(View.VISIBLE);
        } else {
            hint.setVisibility(View.GONE);
        }
        // A blinking light ends when the screen goes, so the screen stays awake for it.
        if (on && mode != Light.STEADY) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private abstract static class Seek implements SeekBar.OnSeekBarChangeListener {
        @Override
        public void onStartTrackingTouch(SeekBar s) { }

        @Override
        public void onStopTrackingTouch(SeekBar s) { }
    }
}
