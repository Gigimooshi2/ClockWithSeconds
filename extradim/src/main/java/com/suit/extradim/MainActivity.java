package com.suit.extradim;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

/** One switch and one slider: makes the whole screen darker than the lowest brightness setting. */
public class MainActivity extends BaseActivity {

    private SwitchCompat onSwitch;
    private SeekBar amount;
    private TextView level;
    private View permission;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        prefs = DimService.prefs(this);
        onSwitch = findViewById(R.id.onSwitch); amount = findViewById(R.id.amount);
        level = findViewById(R.id.level); permission = findViewById(R.id.permission);
        findViewById(R.id.limit).setVisibility(Build.VERSION.SDK_INT >= 31 ? View.VISIBLE : View.GONE);

        amount.setMax(DimService.max() - 5);
        amount.setProgress(Math.min(DimService.max(), prefs.getInt("amount", 50)) - 5);
        amount.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                prefs.edit().putInt("amount", p + 5).apply();
                showLevel();
                if (user) DimService.apply(MainActivity.this);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        onSwitch.setOnCheckedChangeListener((b, checked) -> {
            if (checked && !Settings.canDrawOverlays(this)) {
                b.setChecked(false);
                permission.setVisibility(View.VISIBLE);
                return;
            }
            prefs.edit().putBoolean("on", checked).apply();
            DimService.apply(this);
        });
        findViewById(R.id.allow).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
            }
        });
        showLevel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean can = Settings.canDrawOverlays(this);
        permission.setVisibility(can ? View.GONE : View.VISIBLE);
        if (!can) prefs.edit().putBoolean("on", false).apply();
        onSwitch.setChecked(prefs.getBoolean("on", false));
        DimService.apply(this);   // brings the layer back if Android closed it while the app was away
    }

    private void showLevel() { level.setText(getString(R.string.level, amount.getProgress() + 5)); }
}
