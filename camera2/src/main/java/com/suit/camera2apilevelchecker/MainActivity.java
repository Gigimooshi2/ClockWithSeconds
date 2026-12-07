package com.suit.camera2apilevelchecker;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Range;
import android.util.Size;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Lists every camera on the phone with its Camera2 hardware level (Legacy, Limited, Full,
 * Level 3) and the manual features it reports. It only reads what each camera says about
 * itself, so it needs no camera permission and never opens a camera.
 */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;
    private static final String[] CAPABILITIES = {"BACKWARD_COMPATIBLE", "MANUAL_SENSOR",
            "MANUAL_POST_PROCESSING", "RAW", "PRIVATE_REPROCESSING", "READ_SENSOR_SETTINGS",
            "BURST_CAPTURE", "YUV_REPROCESSING", "DEPTH_OUTPUT", "CONSTRAINED_HIGH_SPEED_VIDEO",
            "MOTION_TRACKING", "LOGICAL_MULTI_CAMERA", "MONOCHROME", "SECURE_IMAGE_DATA",
            "SYSTEM_CAMERA", "OFFLINE_PROCESSING", "ULTRA_HIGH_RESOLUTION_SENSOR",
            "REMOSAIC_REPROCESSING", "DYNAMIC_RANGE_TEN_BIT", "STREAM_USE_CASE",
            "COLOR_SPACE_PROFILES"};

    /** What one camera reports. Plain fields so a sample can be shown in test builds. */
    private static final class Cam {
        String id;
        int facing = -1;            // 0 front, 1 back, 2 external
        int level = -1;             // the API's own numbers: 2 legacy, 0 limited, 1 full, 3 level 3, 4 external
        int[] caps = new int[0];
        boolean ois, flash, autofocus;
        String resolution, focal, aperture, iso, shutter, zoom;
    }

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

        show(isDemo() ? demoCameras() : readCameras());

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    // ------------------------------------------------------------------ reading

    private List<Cam> readCameras() {
        List<Cam> out = new ArrayList<>();
        CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
        if (manager == null) return out;
        String[] ids;
        try {
            ids = manager.getCameraIdList();
        } catch (Throwable t) {
            return out;
        }
        for (String id : ids) {
            try {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Cam cam = new Cam();
                cam.id = id;
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                if (facing != null) cam.facing = facing;
                Integer level = c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);
                if (level != null) cam.level = level;
                int[] caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
                if (caps != null) cam.caps = caps;

                int[] ois = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION);
                if (ois != null) for (int mode : ois) if (mode == 1) cam.ois = true;
                Boolean flash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                cam.flash = flash != null && flash;
                Float nearest = c.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
                cam.autofocus = nearest != null && nearest > 0;

                Size pixels = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                if (pixels != null) {
                    cam.resolution = String.format(Locale.US, "%.1f MP (%d × %d)",
                            pixels.getWidth() * (double) pixels.getHeight() / 1e6,
                            pixels.getWidth(), pixels.getHeight());
                }
                cam.focal = join(c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS), "%.2f mm");
                cam.aperture = join(c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES), "f/%.1f");
                Range<Integer> iso = c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);
                if (iso != null) cam.iso = iso.getLower() + " – " + iso.getUpper();
                Range<Long> time = c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);
                if (time != null) cam.shutter = seconds(time.getLower()) + " – " + seconds(time.getUpper());
                Float zoom = c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);
                if (zoom != null) cam.zoom = String.format(Locale.US, "%.1f×", zoom);
                out.add(cam);
            } catch (Throwable ignored) {
                // A camera that will not describe itself is left out.
            }
        }
        return out;
    }

    private static String join(float[] values, String format) {
        if (values == null || values.length == 0) return null;
        StringBuilder b = new StringBuilder();
        for (float v : values) {
            if (b.length() > 0) b.append(", ");
            b.append(String.format(Locale.US, format, v));
        }
        return b.toString();
    }

    /** A shutter time in nanoseconds as photographers write it: 1/8000 s or 30 s. */
    static String seconds(long nanos) {
        double s = nanos / 1e9;
        if (s <= 0) return "0 s";
        if (s >= 1) return String.format(Locale.US, s == Math.floor(s) ? "%.0f s" : "%.1f s", s);
        return "1/" + Math.round(1 / s) + " s";
    }

    // ------------------------------------------------------------------ showing

    /** Legacy is the lowest and Level 3 the highest; the API's own numbers are not in that order. */
    private static int rank(int level) {
        switch (level) {
            case 2: return 0;
            case 4: return 1;
            case 0: return 2;
            case 1: return 3;
            case 3: return 4;
            default: return -1;
        }
    }

    private static String levelName(int level) {
        switch (level) {
            case 2: return "LEGACY";
            case 4: return "EXTERNAL";
            case 0: return "LIMITED";
            case 1: return "FULL";
            case 3: return "LEVEL 3";
            default: return "?";
        }
    }

    /** Green for Full and Level 3, amber for Limited and External, red for Legacy. */
    private static int levelColor(int level) {
        switch (level) {
            case 1: case 3: return 0xFF2E7D32;
            case 0: case 4: return 0xFFE65100;
            case 2: return 0xFFC62828;
            default: return 0xFF616161;
        }
    }

    private int levelExplanation(int level) {
        switch (level) {
            case 3: return R.string.explain_level3;
            case 1: return R.string.explain_full;
            case 0: return R.string.explain_limited;
            case 2: return R.string.explain_legacy;
            case 4: return R.string.explain_external;
            default: return R.string.explain_none;
        }
    }

    private static boolean has(Cam cam, int capability) {
        for (int c : cam.caps) if (c == capability) return true;
        return false;
    }

    private void show(List<Cam> cams) {
        // The headline is the first back camera, which is the one camera apps open by default.
        Cam main = null;
        for (Cam c : cams) if (c.facing == 1) { main = c; break; }
        if (main == null && !cams.isEmpty()) main = cams.get(0);

        int level = main == null ? -1 : main.level;
        ((TextView) findViewById(R.id.level)).setText(main == null ? "—" : levelName(level));
        ((TextView) findViewById(R.id.explain)).setText(levelExplanation(main == null ? -1 : level));
        ((GradientDrawable) findViewById(R.id.dot).getBackground().mutate()).setColor(levelColor(level));

        report.setLength(0);
        report.append(getString(R.string.app_name)).append('\n')
                .append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(", Android ").append(Build.VERSION.RELEASE).append('\n');

        LinearLayout list = findViewById(R.id.cameras);
        list.removeAllViews();
        for (Cam cam : cams) {
            View card = LayoutInflater.from(this).inflate(R.layout.camera_card, list, false);
            String where = getString(cam.facing == 1 ? R.string.facing_back
                    : cam.facing == 0 ? R.string.facing_front : R.string.facing_external);
            String title = getString(R.string.camera_title, cam.id) + " · " + where;
            ((TextView) card.findViewById(R.id.title)).setText(title);
            TextView chip = card.findViewById(R.id.chip);
            chip.setText(levelName(cam.level));
            ((GradientDrawable) chip.getBackground().mutate()).setColor(levelColor(cam.level));
            report.append('\n').append(title).append('\n');

            LinearLayout rows = card.findViewById(R.id.rows);
            row(rows, R.string.row_level, levelName(cam.level));
            row(rows, R.string.row_raw, yesNo(has(cam, 3)));
            row(rows, R.string.row_manual, yesNo(has(cam, 1)));
            row(rows, R.string.row_post, yesNo(has(cam, 2)));
            row(rows, R.string.row_burst, yesNo(has(cam, 6)));
            row(rows, R.string.row_af, yesNo(cam.autofocus));
            row(rows, R.string.row_ois, yesNo(cam.ois));
            row(rows, R.string.row_flash, yesNo(cam.flash));
            row(rows, R.string.row_resolution, cam.resolution);
            row(rows, R.string.row_focal, cam.focal);
            row(rows, R.string.row_aperture, cam.aperture);
            row(rows, R.string.row_iso, cam.iso);
            row(rows, R.string.row_shutter, cam.shutter);
            row(rows, R.string.row_zoom, cam.zoom);
            StringBuilder names = new StringBuilder();
            for (int c : cam.caps) {
                if (names.length() > 0) names.append('\n');
                // Spaces instead of underscores so long names wrap between words.
                names.append(c >= 0 && c < CAPABILITIES.length
                        ? CAPABILITIES[c].replace('_', ' ') : String.valueOf(c));
            }
            row(rows, R.string.row_caps, names.toString());
            list.addView(card);
        }
    }

    private String yesNo(boolean yes) {
        return getString(yes ? R.string.yes : R.string.no);
    }

    /** Adds one label and value line, and the same line to the shareable report. Skips blanks. */
    private void row(LinearLayout parent, int label, String value) {
        if (value == null || value.isEmpty()) return;
        View row = LayoutInflater.from(this).inflate(R.layout.row, parent, false);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        ((TextView) row.findViewById(R.id.value)).setText(value);
        parent.addView(row);
        report.append(getString(label)).append(": ").append(value.replace("\n", ", ")).append('\n');
    }

    // ------------------------------------------------------------------ test builds only

    /** Test builds started with "--ez demo true" show a sample phone, because emulator cameras are all Limited. */
    private boolean isDemo() {
        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        return debuggable && getIntent().getBooleanExtra("demo", false);
    }

    private static List<Cam> demoCameras() {
        List<Cam> out = new ArrayList<>();
        Cam back = new Cam();
        back.id = "0"; back.facing = 1; back.level = 3;
        back.caps = new int[] {0, 1, 2, 3, 5, 6, 4, 7, 11};
        back.ois = true; back.flash = true; back.autofocus = true;
        back.resolution = "50.3 MP (8192 × 6144)"; back.focal = "6.81 mm"; back.aperture = "f/1.7";
        back.iso = "50 – 10000"; back.shutter = "1/50000 s – 30 s"; back.zoom = "10.0×";
        out.add(back);
        Cam front = new Cam();
        front.id = "1"; front.facing = 0; front.level = 1;
        front.caps = new int[] {0, 1, 2, 5, 6};
        front.resolution = "10.5 MP (3744 × 2808)"; front.focal = "2.74 mm"; front.aperture = "f/2.2";
        front.iso = "50 – 3200"; front.shutter = "1/25000 s – 1/4 s"; front.zoom = "8.0×";
        out.add(front);
        return out;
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
