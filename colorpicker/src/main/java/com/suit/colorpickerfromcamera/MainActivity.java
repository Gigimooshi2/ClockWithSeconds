package com.suit.colorpickerfromcamera;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCaptureSession;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraDevice;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.CaptureRequest;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Size;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Collections;
import java.util.Locale;

/** Shows the camera and reads the color under the ring in the middle. Nothing is saved or sent. */
public class MainActivity extends BaseActivity implements TextureView.SurfaceTextureListener {

    private static final int REQ = 3;
    private TextureView preview;
    private View swatch, ask;
    private TextView hex, rgb, hsl, askText;
    private Button freeze;
    private ImageButton torch;
    private CaptureRequest.Builder request;
    private boolean hasFlash, torchOn;
    private CameraDevice camera;
    private CameraCaptureSession session;
    private Size size;
    private boolean frozen, resumed;
    private int color = Color.GRAY;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable sample = new Runnable() {
        @Override public void run() {
            if (!frozen && camera != null && preview.isAvailable()) read();
            main.postDelayed(this, 150);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        preview = findViewById(R.id.preview); swatch = findViewById(R.id.swatch); ask = findViewById(R.id.ask);
        hex = findViewById(R.id.hex); rgb = findViewById(R.id.rgb); hsl = findViewById(R.id.hsl);
        askText = findViewById(R.id.askText); freeze = findViewById(R.id.freeze);
        preview.setSurfaceTextureListener(this);
        findViewById(R.id.allow).setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ));
        freeze.setOnClickListener(v -> { frozen = !frozen; freeze.setText(frozen ? R.string.resume : R.string.freeze); });
        View.OnClickListener copy = v -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("color", hex.getText()));
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        };
        findViewById(R.id.copy).setOnClickListener(copy);
        swatch.setOnClickListener(copy);
        torch = findViewById(R.id.torch);
        torch.setOnClickListener(v -> setTorch(!torchOn));
        show();
        if (savedInstanceState == null && !allowed()) requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ);
    }

    private boolean allowed() { return checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED; }

    @Override protected void onResume() { super.onResume(); resumed = true; open(); main.post(sample); }

    @Override
    protected void onPause() {
        resumed = false;
        main.removeCallbacks(sample);
        close();
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        open();
    }

    // ------------------------------------------------------------------ camera

    private void open() {
        if (!allowed()) { ask.setVisibility(View.VISIBLE); return; }
        if (camera != null || !resumed || !preview.isAvailable()) { if (allowed()) ask.setVisibility(View.GONE); return; }
        CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            String pick = null;
            for (String id : cm.getCameraIdList()) {
                Integer facing = cm.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING);
                if (pick == null) pick = id;
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) { pick = id; break; }
            }
            if (pick == null) { noCamera(); return; }
            Boolean flash = cm.getCameraCharacteristics(pick).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
            hasFlash = flash != null && flash;
            StreamConfigurationMap map = cm.getCameraCharacteristics(pick).get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            size = new Size(640, 480);
            if (map != null && map.getOutputSizes(SurfaceTexture.class) != null) {
                long best = Long.MAX_VALUE;
                for (Size s : map.getOutputSizes(SurfaceTexture.class)) {   // closest to 1280x960, 4:3 preferred
                    long score = Math.abs((long) s.getWidth() * s.getHeight() - 1280L * 960) + (s.getWidth() * 3 == s.getHeight() * 4 ? 0 : 400_000);
                    if (score < best) { best = score; size = s; }
                }
            }
            ask.setVisibility(View.GONE);
            cm.openCamera(pick, new CameraDevice.StateCallback() {
                @Override public void onOpened(CameraDevice c) { camera = c; if (resumed) startPreview(); else close(); }
                @Override public void onDisconnected(CameraDevice c) { c.close(); camera = null; }
                @Override public void onError(CameraDevice c, int error) { c.close(); camera = null; noCamera(); }
            }, main);
        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
            noCamera();
        }
    }

    private void startPreview() {
        try {
            SurfaceTexture texture = preview.getSurfaceTexture();
            if (texture == null) return;
            texture.setDefaultBufferSize(size.getWidth(), size.getHeight());
            fit();
            Surface surface = new Surface(texture);
            CaptureRequest.Builder b = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            b.addTarget(surface);
            b.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE);
            b.set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF);
            camera.createCaptureSession(Collections.singletonList(surface), new CameraCaptureSession.StateCallback() {
                @Override public void onConfigured(CameraCaptureSession s) {
                    session = s; request = b;
                    try { s.setRepeatingRequest(b.build(), null, main); } catch (Exception ignored) { }
                    showTorch();
                }
                @Override public void onConfigureFailed(CameraCaptureSession s) { noCamera(); }
            }, main);
        } catch (Exception e) {
            noCamera();
        }
    }

    /** Scales the picture so it fills the view without being stretched (the phone is held upright). */
    private void fit() {
        float vw = preview.getWidth(), vh = preview.getHeight();
        if (vw == 0 || vh == 0 || size == null) return;
        float pw = size.getHeight(), ph = size.getWidth();          // upright: the picture is turned a quarter
        float scale = Math.max(vw / pw, vh / ph);
        Matrix m = new Matrix();
        m.setScale(pw * scale / vw, ph * scale / vh, vw / 2, vh / 2);
        preview.setTransform(m);
    }

    private void close() {
        try { if (session != null) session.close(); } catch (Exception ignored) { }
        try { if (camera != null) camera.close(); } catch (Exception ignored) { }
        session = null; camera = null; request = null;
        torchOn = false;                                            // the light goes out with the camera
        showTorch();
    }

    // ------------------------------------------------------------------ flashlight

    /** Turns the camera's light on or off while the picture keeps running. */
    private void setTorch(boolean on) {
        if (session == null || request == null || !hasFlash) return;
        try {
            request.set(CaptureRequest.FLASH_MODE, on ? CaptureRequest.FLASH_MODE_TORCH : CaptureRequest.FLASH_MODE_OFF);
            session.setRepeatingRequest(request.build(), null, main);
            torchOn = on;
        } catch (Exception ignored) { }
        showTorch();
    }

    /** The button is there only when this camera has a light and the picture is running. */
    private void showTorch() {
        if (torch == null) return;
        torch.setVisibility(hasFlash && session != null ? View.VISIBLE : View.GONE);
        torch.setSelected(torchOn);
        torch.setColorFilter(torchOn ? Color.BLACK : Color.WHITE);
    }

    private void noCamera() {
        askText.setText(R.string.no_camera);
        findViewById(R.id.allow).setVisibility(View.GONE);
        ask.setVisibility(View.VISIBLE);
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture s, int w, int h) { open(); }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s, int w, int h) { fit(); }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { close(); return true; }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture s) { }

    // ------------------------------------------------------------------ color

    private void read() {
        Bitmap b = preview.getBitmap(96, 96 * Math.max(1, preview.getHeight()) / Math.max(1, preview.getWidth()));
        if (b == null) return;
        int cx = b.getWidth() / 2, cy = b.getHeight() / 2, r = 0, g = 0, bl = 0, n = 0;
        for (int x = cx - 1; x <= cx + 1; x++) for (int y = cy - 1; y <= cy + 1; y++) {
            int c = b.getPixel(x, y); r += Color.red(c); g += Color.green(c); bl += Color.blue(c); n++;
        }
        b.recycle();
        // a little smoothing so the numbers do not flicker
        color = Color.rgb((Color.red(color) + r / n) / 2, (Color.green(color) + g / n) / 2, (Color.blue(color) + bl / n) / 2);
        show();
    }

    private void show() {
        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        swatch.setBackgroundColor(color);
        hex.setText(String.format(Locale.US, "#%02X%02X%02X", r, g, b));
        rgb.setText(String.format(Locale.US, "RGB %d, %d, %d", r, g, b));
        float max = Math.max(r, Math.max(g, b)) / 255f, min = Math.min(r, Math.min(g, b)) / 255f, l = (max + min) / 2, d = max - min, h = 0;
        float s = d == 0 ? 0 : d / (1 - Math.abs(2 * l - 1));
        if (d != 0) {
            float rf = r / 255f, gf = g / 255f, bf = b / 255f;
            h = max == rf ? ((gf - bf) / d) % 6 : max == gf ? (bf - rf) / d + 2 : (rf - gf) / d + 4;
            h = (h * 60 + 360) % 360;
        }
        hsl.setText(String.format(Locale.US, "HSL %d°, %d%%, %d%%", Math.round(h), Math.round(s * 100), Math.round(l * 100)));
    }
}
