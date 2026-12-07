package com.suit.widevinechecker;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaDrm;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Reads the phone's Widevine DRM module and says, in plain words, what its security level
 * means for streaming video quality. Nothing is sent anywhere; the report stays on the
 * phone unless the user shares it.
 */
public class MainActivity extends AppCompatActivity {

    private static final UUID WIDEVINE = new UUID(0xEDEF8BA979D64ACEL, 0xA3C827DCD51D21EDL);
    private static final UUID PLAYREADY = new UUID(0x9A04F07998404286L, 0xAB92E65BE0885F95L);
    private static final UUID CLEARKEY = new UUID(0xE2719D58A985B3C9L, 0x781AB030AF78D30EL);
    private static final int MENU_PRIVACY = 1;

    private AdView adView;
    private final StringBuilder report = new StringBuilder();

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

        findViewById(R.id.copy).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), report));
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.share).setOnClickListener(v -> startActivity(Intent.createChooser(
                new Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, report.toString()),
                getString(R.string.share))));

        // Talking to the DRM module can take a moment, so do it off the main thread.
        final String demo = demoLevel();
        new Thread(() -> {
            final Map<String, String> wv = demo != null ? demoProperties(demo) : readWidevine();
            final boolean playReady = demo != null ? false : supported(PLAYREADY);
            final boolean clearKey = demo != null ? true : supported(CLEARKEY);
            runOnUiThread(() -> show(wv, playReady, clearKey));
        }).start();

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    // ------------------------------------------------------------------ reading

    private static boolean supported(UUID scheme) {
        try {
            return MediaDrm.isCryptoSchemeSupported(scheme);
        } catch (Throwable t) {
            return false;
        }
    }

    /** The Widevine module's own answers, or null when the phone has no Widevine. */
    private static Map<String, String> readWidevine() {
        if (!supported(WIDEVINE)) return null;
        MediaDrm drm = null;
        try {
            drm = new MediaDrm(WIDEVINE);
            Map<String, String> p = new LinkedHashMap<>();
            for (String key : new String[] {"securityLevel", "vendor", "version", "description",
                    "systemId", "hdcpLevel", "maxHdcpLevel", "oemCryptoApiVersion", "algorithms",
                    "maxNumberOfSessions", "usageReportingSupport", "CurrentSRMVersion"}) {
                try {
                    String v = drm.getPropertyString(key);
                    if (v != null && !v.trim().isEmpty()) p.put(key, v.trim());
                } catch (Throwable ignored) {
                    // Older modules do not know every property.
                }
            }
            if (Build.VERSION.SDK_INT >= 28) {
                try {
                    if (!p.containsKey("hdcpLevel")) p.put("hdcpLevel", hdcpName(drm.getConnectedHdcpLevel()));
                    if (!p.containsKey("maxHdcpLevel")) p.put("maxHdcpLevel", hdcpName(drm.getMaxHdcpLevel()));
                } catch (Throwable ignored) {
                    // Not every phone answers this.
                }
            }
            return p;
        } catch (Throwable t) {
            return null;
        } finally {
            if (drm != null) {
                try {
                    if (Build.VERSION.SDK_INT >= 28) drm.close(); else drm.release();
                } catch (Throwable ignored) {
                    // Nothing useful to do if closing fails.
                }
            }
        }
    }

    private static String hdcpName(int level) {
        switch (level) {
            case 1: return "None";
            case 2: return "HDCP 1.x";
            case 3: return "HDCP 2.0";
            case 4: return "HDCP 2.1";
            case 5: return "HDCP 2.2";
            case 6: return "HDCP 2.3";
            case Integer.MAX_VALUE: return "No digital output";
            default: return null;
        }
    }

    // ------------------------------------------------------------------ showing

    private void show(Map<String, String> wv, boolean playReady, boolean clearKey) {
        String level = wv == null ? null : wv.get("securityLevel");
        TextView levelView = findViewById(R.id.level);
        TextView verdict = findViewById(R.id.verdict);
        TextView explain = findViewById(R.id.explain);
        int color, verdictText, explainText;
        if (wv == null) {
            color = 0xFF616161; verdictText = R.string.verdict_none; explainText = R.string.explain_none;
            levelView.setText("—");
        } else if ("L1".equalsIgnoreCase(level)) {
            color = 0xFF2E7D32; verdictText = R.string.verdict_l1; explainText = R.string.explain_l1;
            levelView.setText("L1");
        } else if ("L2".equalsIgnoreCase(level)) {
            color = 0xFFE65100; verdictText = R.string.verdict_l2; explainText = R.string.explain_l2;
            levelView.setText("L2");
        } else if ("L3".equalsIgnoreCase(level)) {
            color = 0xFFC62828; verdictText = R.string.verdict_l3; explainText = R.string.explain_l3;
            levelView.setText("L3");
        } else {
            color = 0xFF616161; verdictText = R.string.verdict_unknown; explainText = R.string.explain_unknown;
            levelView.setText(level == null ? "?" : level);
        }
        ((GradientDrawable) findViewById(R.id.badge).getBackground().mutate()).setColor(color);
        verdict.setText(verdictText);
        explain.setText(explainText);
        findViewById(R.id.why).setVisibility(
                wv != null && !"L1".equalsIgnoreCase(level) ? View.VISIBLE : View.GONE);

        report.setLength(0);
        report.append(getString(R.string.app_name)).append('\n');

        LinearLayout rows = findViewById(R.id.rows);
        rows.removeAllViews();
        row(rows, R.string.row_device, Build.MANUFACTURER + " " + Build.MODEL);
        row(rows, R.string.row_android, Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")");
        if (wv == null) {
            row(rows, R.string.level_caption, getString(R.string.not_supported));
        } else {
            row(rows, R.string.level_caption, level);
            row(rows, R.string.row_vendor, wv.get("vendor"));
            row(rows, R.string.row_version, wv.get("version"));
            row(rows, R.string.row_description, wv.get("description"));
            row(rows, R.string.row_system_id, wv.get("systemId"));
            row(rows, R.string.row_hdcp, wv.get("hdcpLevel"));
            row(rows, R.string.row_hdcp_max, wv.get("maxHdcpLevel"));
            row(rows, R.string.row_oemcrypto, wv.get("oemCryptoApiVersion"));
            row(rows, R.string.row_sessions, wv.get("maxNumberOfSessions"));
            String usage = wv.get("usageReportingSupport");
            row(rows, R.string.row_usage, usage == null ? null
                    : getString("true".equalsIgnoreCase(usage) ? R.string.supported : R.string.not_supported));
            row(rows, R.string.row_srm, wv.get("CurrentSRMVersion"));
            row(rows, R.string.row_algorithms, wv.get("algorithms"));
        }

        LinearLayout other = findViewById(R.id.other);
        other.removeAllViews();
        rowText(other, "PlayReady", getString(playReady ? R.string.supported : R.string.not_supported));
        rowText(other, "ClearKey", getString(clearKey ? R.string.supported : R.string.not_supported));
    }

    private void row(LinearLayout parent, int label, String value) {
        rowText(parent, getString(label), value);
    }

    /** Adds one label and value line, and the same line to the shareable report. Skips blanks. */
    private void rowText(LinearLayout parent, String label, String value) {
        if (value == null || value.isEmpty()) return;
        View row = LayoutInflater.from(this).inflate(R.layout.row, parent, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        ((TextView) row.findViewById(R.id.value)).setText(value);
        parent.addView(row);
        report.append(label).append(": ").append(value).append('\n');
    }

    // ------------------------------------------------------------------ test builds only

    /**
     * Test builds can be started with "--es demo L1" (or L3) to show how the screen looks on a
     * phone with that level, because emulators only ever have L3. Ignored in the released app.
     */
    private String demoLevel() {
        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        return debuggable ? getIntent().getStringExtra("demo") : null;
    }

    private static Map<String, String> demoProperties(String level) {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("securityLevel", level);
        p.put("vendor", "Google");
        p.put("version", "18.0.0");
        p.put("description", "Widevine CDM");
        p.put("systemId", "22594");
        p.put("hdcpLevel", "HDCP-2.2");
        p.put("maxHdcpLevel", "HDCP-2.3");
        p.put("oemCryptoApiVersion", "18");
        p.put("maxNumberOfSessions", "64");
        p.put("usageReportingSupport", "true");
        p.put("algorithms", "AES/CBC/NoPadding, HmacSHA256");
        return p;
    }

    // ------------------------------------------------------------------ plumbing

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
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
        return true;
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
