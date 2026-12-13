"""Creates the shared boilerplate for the Dec 13 batch modules (gradle file, ads consent, base activity, theme)."""
import os, re, sys
R = '/home/claude/clockwithseconds'
MODS = {  # module: (package, primary, dark, accent, card, minSdk)
    'weathernearme': ('com.suit.weathernearme', '#1565C0', '#0D47A1', '#FF8F00', '#E3F2FD', 24),
    'invisiblechar': ('com.suit.invisiblecharacter', '#37474F', '#263238', '#00ACC1', '#ECEFF1', 24),
    'extradim': ('com.suit.extradim', '#311B92', '#1A0F5C', '#FFB300', '#EDE7F6', 26),
    'compasscoords': ('com.suit.compasswithcoordinates', '#00695C', '#004D40', '#D32F2F', '#E0F2F1', 24),
    'colorpicker': ('com.suit.colorpickerfromcamera', '#6A1B9A', '#4A148C', '#00BFA5', '#F3E5F5', 24),
    'redlight': ('com.suit.redlightscreen', '#B71C1C', '#7F0000', '#FF5252', '#FFEBEE', 24),
}
NIGHT = {'weathernearme': ('#90CAF9', '#FFB74D', '#1B2836'), 'invisiblechar': ('#80DEEA', '#4DD0E1', '#1F2A30'),
         'extradim': ('#B39DDB', '#FFD54F', '#231A45'), 'compasscoords': ('#80CBC4', '#EF5350', '#1A2E2B'),
         'colorpicker': ('#CE93D8', '#64FFDA', '#2A1B33'), 'redlight': ('#EF9A9A', '#FF5252', '#331414')}
STYLES = '''<resources>
    <style name="AppTheme" parent="Theme.AppCompat.DayNight.DarkActionBar">
        <item name="colorPrimary">@color/colorPrimary</item>
        <item name="colorPrimaryDark">@color/colorPrimaryDark</item>
        <item name="colorAccent">@color/colorAccent</item>
        <item name="actionBarStyle">@style/Bar</item>
    </style>
    <!-- The top bar keeps a dark colour in dark mode, so its white title stays readable. -->
    <style name="Bar" parent="Widget.AppCompat.ActionBar.Solid">
        <item name="background">@color/bar</item>
    </style>
</resources>
'''
BASE = '''package PKG;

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
'''
AD = '''
    <com.google.android.gms.ads.AdView
        android:id="@+id/adView"
        android:layout_width="wrap_content"
        android:layout_height="50dp"
        android:layout_gravity="center_horizontal"
        android:layout_marginTop="4dp"
        ads:adSize="BANNER"
        ads:adUnitId="@string/banner_id" />
'''
def w(path, s):
    os.makedirs(os.path.dirname(path), exist_ok=True); open(path, 'w', encoding='utf-8').write(s)
def main():
    for mod, (pkg, prim, dark, acc, card, minsdk) in MODS.items():
        d = f'{R}/{mod}'; j = f'{d}/src/main/java/' + pkg.replace('.', '/')
        g = open(f'{R}/juliandate/build.gradle.kts').read().replace('com.suit.juliandatetoday', pkg).replace('minSdk = 24', f'minSdk = {minsdk}')
        w(f'{d}/build.gradle.kts', g)
        w(f'{d}/proguard-rules.pro', '# Google Mobile Ads ships its own consumer rules.\n')
        w(f'{j}/AdsConsent.java', open(f'{R}/juliandate/src/main/java/com/suit/juliandatetoday/AdsConsent.java').read().replace('com.suit.juliandatetoday', pkg))
        w(f'{j}/BaseActivity.java', BASE.replace('PKG', pkg))
        w(f'{d}/src/main/res/values/colors.xml', f'<resources>\n    <color name="colorPrimary">{prim}</color>\n    <color name="colorPrimaryDark">{dark}</color>\n    <color name="colorAccent">{acc}</color>\n    <color name="card">{card}</color>\n    <color name="bar">{prim}</color>\n</resources>\n')
        np_, nacc, ncard = NIGHT[mod]
        w(f'{d}/src/main/res/values-night/colors.xml', f'<resources>\n    <color name="colorPrimary">{np_}</color>\n    <color name="colorPrimaryDark">{dark}</color>\n    <color name="colorAccent">{nacc}</color>\n    <color name="card">{ncard}</color>\n    <color name="bar">{dark}</color>\n</resources>\n')
        w(f'{d}/src/main/res/values/styles.xml', STYLES)
        w(f'{d}/src/main/res/drawable/card_bg.xml', open(f'{R}/juliandate/src/main/res/drawable/card_bg.xml').read())
if __name__ == '__main__': main()
