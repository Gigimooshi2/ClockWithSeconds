package com.suit.compasswithcoordinates;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

/** Shared screen plumbing: system-bar padding, the ad banner's life cycle and the privacy menu entry. */
abstract class BaseActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;
    protected AdView adView;

    protected void setup(int layout) {
        setContentView(layout);
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    @Override protected void onResume() { super.onResume(); if (adView != null) adView.resume(); }
    @Override protected void onPause() { if (adView != null) adView.pause(); super.onPause(); }
    @Override protected void onDestroy() { if (adView != null) adView.destroy(); super.onDestroy(); }

    @Override public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, MENU_PRIVACY, 0, R.string.privacy_settings);
        return super.onCreateOptionsMenu(menu);
    }
    @Override public boolean onPrepareOptionsMenu(Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        return super.onPrepareOptionsMenu(menu);
    }
    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_PRIVACY) { AdsConsent.showPrivacyOptions(this); return true; }
        return super.onOptionsItemSelected(item);
    }
}
