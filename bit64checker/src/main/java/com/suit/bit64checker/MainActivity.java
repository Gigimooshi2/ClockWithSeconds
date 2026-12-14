package com.suit.bit64checker;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.Locale;

/**
 * Says whether this phone is 64-bit or 32-bit. Android and the processor are checked separately,
 * because a phone can have a 64-bit processor and still run 32-bit Android.
 * The check needs no permission.
 */
public class MainActivity extends BaseActivity {

    private final StringBuilder report = new StringBuilder();
    private String phone;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);

        boolean system64 = Build.SUPPORTED_64_BIT_ABIS.length > 0;
        boolean runs32 = Build.SUPPORTED_32_BIT_ABIS.length > 0;
        boolean cpu64 = system64 || processorIs64();
        String type = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "";

        // Test builds can show each answer on any phone: adb ... --es demo 64|64only|mixed|32
        String demo = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                ? getIntent().getStringExtra("demo") : null;
        phone = demo != null ? "Example Phone" : phoneName();
        if (demo != null) {
            system64 = demo.startsWith("64");
            runs32 = !"64only".equals(demo);
            cpu64 = !"32".equals(demo);
            type = system64 ? "arm64-v8a" : "armeabi-v7a";
        }
        show(system64, cpu64, runs32, type);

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

    /**
     * Whether the processor itself is 64-bit, for phones whose Android is 32-bit.
     * Android's own name for the processor says so on most phones; the kernel's processor list covers the rest.
     */
    private static boolean processorIs64() {
        String arch = System.getProperty("os.arch");
        arch = arch == null ? "" : arch.toLowerCase(Locale.ROOT);
        if (arch.contains("64") || arch.startsWith("armv8")) return true;
        try (BufferedReader reader = new BufferedReader(new FileReader("/proc/cpuinfo"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String l = line.toLowerCase(Locale.ROOT);
                if (l.contains("aarch64") || l.contains("armv8")) return true;
                if (l.startsWith("cpu architecture") && l.replace(" ", "").replace("\t", "").endsWith(":8")) return true;
                if (l.startsWith("flags") && (l + " ").contains(" lm ")) return true;   // x86 "long mode"
                if (l.startsWith("cpu part")) {
                    // ARM's own 64-bit cores are numbered 0xd03 and up (0xd01 is the 32-bit Cortex-A32).
                    String part = l.substring(l.indexOf(':') + 1).trim();
                    if (part.startsWith("0xd") && part.length() == 5 && !part.equals("0xd01") && !part.equals("0xd13")) return true;
                }
            }
        } catch (Throwable ignored) {
            // Some phones do not let apps read the list; then the answer above stands.
        }
        return false;
    }

    // ------------------------------------------------------------------ showing

    private void show(boolean system64, boolean cpu64, boolean runs32, String type) {
        int color, verdict, headline, explain;
        if (system64) {
            color = 0xFF2E7D32; verdict = R.string.v64; headline = R.string.head_64;
            explain = runs32 ? R.string.exp_both : R.string.exp_64only;
        } else if (cpu64) {
            color = 0xFFE65100; verdict = R.string.v32; headline = R.string.head_mixed; explain = R.string.exp_mixed;
        } else {
            color = 0xFFC62828; verdict = R.string.v32; headline = R.string.head_32; explain = R.string.exp_32;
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
        row(rows, R.string.row_system, getString(system64 ? R.string.v64 : R.string.v32));
        row(rows, R.string.row_cpu, getString(cpu64 ? R.string.v64 : R.string.v32));
        if (!type.isEmpty()) row(rows, R.string.row_type, type);
        row(rows, R.string.row_run64, getString(system64 ? R.string.yes : R.string.no));
        row(rows, R.string.row_run32, getString(runs32 || !system64 ? R.string.yes : R.string.no));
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
}
