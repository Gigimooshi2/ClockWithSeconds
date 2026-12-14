package com.suit.esimchecker;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.telephony.euicc.EuiccManager;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/**
 * Says whether this phone can use an eSIM. The answer is what Android itself reports:
 * whether the phone has an eSIM chip and whether eSIM is switched on right now.
 * The check needs no permission.
 */
public class MainActivity extends BaseActivity {

    private static final int YES = 0, OFF = 1, NO = 2, OLD = 3, WIFI = 4;

    private final StringBuilder report = new StringBuilder();
    private String phone;
    private boolean ready;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);

        PackageManager pm = getPackageManager();
        boolean mobile = pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY);
        boolean chip = Build.VERSION.SDK_INT >= 28 && pm.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_EUICC);
        ready = esimReady();
        int slots = simSlots();
        boolean old = Build.VERSION.SDK_INT < 28;

        // Test builds can show each answer on any phone: adb ... --es demo yes|off|no|old|wifi
        String demo = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                ? getIntent().getStringExtra("demo") : null;
        phone = demo != null ? "Example Phone" : phoneName();
        if (demo != null) {
            mobile = !"wifi".equals(demo);
            chip = "yes".equals(demo) || "off".equals(demo);
            ready = "yes".equals(demo);
            old = "old".equals(demo);
            slots = mobile ? 2 : 0;
        }

        // A phone that says eSIM is switched on has the chip, even if it forgot to list it.
        int state = ready ? YES : chip ? OFF : !mobile ? WIFI : old ? OLD : NO;
        show(state, chip || ready, slots);

        View open = findViewById(R.id.openSettings);
        open.setVisibility(mobile ? View.VISIBLE : View.GONE);
        open.setOnClickListener(v -> openSimSettings());
        findViewById(R.id.copy).setOnClickListener(v -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), report.toString()));
            // Android 13 and later show their own "copied" note.
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.share).setOnClickListener(v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report.toString()),
                getString(R.string.share))));
    }

    // ------------------------------------------------------------------ reading

    /** True when Android says eSIM can be used on this phone right now. */
    private boolean esimReady() {
        if (Build.VERSION.SDK_INT < 28) return false;
        try {
            EuiccManager manager = (EuiccManager) getSystemService(Context.EUICC_SERVICE);
            return manager != null && manager.isEnabled();
        } catch (Throwable t) {
            return false;
        }
    }

    /** How many SIMs (cards and eSIMs together) can be active at the same time; 0 when unknown. */
    @SuppressWarnings("deprecation")
    private int simSlots() {
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);
            if (tm == null) return 0;
            return Build.VERSION.SDK_INT >= 30 ? tm.getActiveModemCount() : tm.getPhoneCount();
        } catch (Throwable t) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ showing

    private void show(int state, boolean chip, int slots) {
        int color, verdict, headline, explain;
        switch (state) {
            case YES:
                color = 0xFF2E7D32; verdict = R.string.yes; headline = R.string.head_yes; explain = R.string.exp_yes; break;
            case OFF:
                color = 0xFFE65100; verdict = R.string.not_now; headline = R.string.head_off; explain = R.string.exp_off; break;
            case WIFI:
                color = 0xFF546E7A; verdict = R.string.no; headline = R.string.head_wifi; explain = R.string.exp_wifi; break;
            case OLD:
                color = 0xFFC62828; verdict = R.string.no; headline = R.string.head_no; explain = R.string.exp_old; break;
            default:
                color = 0xFFC62828; verdict = R.string.no; headline = R.string.head_no; explain = R.string.exp_no; break;
        }
        GradientDrawable card = new GradientDrawable();
        card.setColor(color);
        card.setCornerRadius(14 * getResources().getDisplayMetrics().density);
        findViewById(R.id.result).setBackground(card);
        ((TextView) findViewById(R.id.verdict)).setText(verdict);
        ((TextView) findViewById(R.id.headline)).setText(headline);
        ((TextView) findViewById(R.id.explain)).setText(explain);

        report.setLength(0);
        report.append(getString(R.string.app_name)).append('\n').append(getString(headline)).append('\n');
        LinearLayout rows = findViewById(R.id.rows);
        rows.removeAllViews();
        row(rows, R.string.row_chip, getString(chip ? R.string.yes : R.string.no));
        row(rows, R.string.row_on, getString(state == YES ? R.string.yes : R.string.no));
        if (slots > 0) row(rows, R.string.row_slots, String.format(Locale.getDefault(), "%d", slots));
        row(rows, R.string.row_phone, phone);
        row(rows, R.string.row_android, Build.VERSION.RELEASE);
    }

    private void row(LinearLayout rows, int label, String value) {
        View v = getLayoutInflater().inflate(R.layout.row, rows, false);
        ((TextView) v.findViewById(R.id.label)).setText(label);
        ((TextView) v.findViewById(R.id.value)).setText(value);
        rows.addView(v);
        report.append(getString(label)).append(": ").append(value).append('\n');
    }

    private static String phoneName() {
        String maker = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER.trim();
        String model = Build.MODEL == null ? "" : Build.MODEL.trim();
        if (!maker.isEmpty()) maker = maker.substring(0, 1).toUpperCase(Locale.ROOT) + maker.substring(1);
        return model.toLowerCase(Locale.ROOT).startsWith(maker.toLowerCase(Locale.ROOT)) ? model : (maker + " " + model).trim();
    }

    // ------------------------------------------------------------------ settings

    /** Opens the eSIM list when eSIM is on, otherwise the phone's network settings. */
    private void openSimSettings() {
        if (ready && Build.VERSION.SDK_INT >= 28 && start(new Intent(EuiccManager.ACTION_MANAGE_EMBEDDED_SUBSCRIPTIONS))) return;
        if (start(new Intent(Settings.ACTION_WIRELESS_SETTINGS))) return;
        start(new Intent(Settings.ACTION_SETTINGS));
    }

    private boolean start(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }
}
