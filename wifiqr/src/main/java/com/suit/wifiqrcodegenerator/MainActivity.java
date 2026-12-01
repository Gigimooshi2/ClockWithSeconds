package com.suit.wifiqrcodegenerator;

import android.content.ClipData;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import java.io.File;
import java.io.FileOutputStream;
import java.util.EnumMap;
import java.util.Map;

/** Turns a Wi-Fi name and password into the standard "WIFI:" QR code that phone cameras can join from. */
public class MainActivity extends AppCompatActivity {

    private AdView adView;
    private EditText ssid, password;
    private CheckBox hidden;
    private RadioGroup security;
    private ImageView qr;
    private TextView qrLabel;
    private Bitmap qrBitmap;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    // Android 11+ reports the keyboard as an inset; older versions resize the window instead.
                    | (android.os.Build.VERSION.SDK_INT >= 30 ? WindowInsetsCompat.Type.ime() : 0));
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = getSharedPreferences("wifi", MODE_PRIVATE);
        ssid = findViewById(R.id.ssid);
        password = findViewById(R.id.password);
        hidden = findViewById(R.id.hidden);
        security = findViewById(R.id.security);
        qr = findViewById(R.id.qr);
        qrLabel = findViewById(R.id.qrLabel);

        CheckBox show = findViewById(R.id.showPassword);
        show.setOnCheckedChangeListener((b, on) -> {
            password.setInputType(InputType.TYPE_CLASS_TEXT
                    | (on ? InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD : InputType.TYPE_TEXT_VARIATION_PASSWORD));
            password.setSelection(password.getText().length());
        });
        security.setOnCheckedChangeListener((g, id) -> password.setEnabled(id != R.id.secNone));

        ssid.setText(prefs.getString("ssid", ""));
        password.setText(prefs.getString("password", ""));
        hidden.setChecked(prefs.getBoolean("hidden", false));
        String sec = prefs.getString("security", "WPA");
        security.check("WEP".equals(sec) ? R.id.secWep : "nopass".equals(sec) ? R.id.secNone : R.id.secWpa);

        findViewById(R.id.make).setOnClickListener(v -> make(true));
        findViewById(R.id.share).setOnClickListener(v -> share());

        // Show the last code straight away, so the phone can be handed to a guest at once.
        if (ssid.getText().length() > 0) make(false);

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private String securityType() {
        int id = security.getCheckedRadioButtonId();
        if (id == R.id.secWep) return "WEP";
        if (id == R.id.secNone) return "nopass";
        return "WPA";
    }

    /** Escapes the characters that have a meaning in the WIFI: QR format. */
    private static String esc(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c == '\\' || c == ';' || c == ',' || c == ':' || c == '"') b.append('\\');
            b.append(c);
        }
        return b.toString();
    }

    private void make(boolean fromButton) {
        String name = ssid.getText().toString();
        if (name.trim().isEmpty()) {
            if (fromButton) Toast.makeText(this, R.string.need_name, Toast.LENGTH_SHORT).show();
            return;
        }
        String type = securityType();
        String pass = "nopass".equals(type) ? "" : password.getText().toString();
        prefs.edit().putString("ssid", name).putString("password", pass)
                .putString("security", type).putBoolean("hidden", hidden.isChecked()).apply();

        String payload = "WIFI:T:" + type + ";S:" + esc(name) + ";"
                + ("nopass".equals(type) ? "" : "P:" + esc(pass) + ";")
                + (hidden.isChecked() ? "H:true;" : "") + ";";
        try {
            qrBitmap = encode(payload, 900);
        } catch (WriterException e) {
            return;
        }
        qr.setImageBitmap(qrBitmap);
        qrLabel.setText(name);
        qr.setVisibility(View.VISIBLE);
        qrLabel.setVisibility(View.VISIBLE);
        findViewById(R.id.scanHint).setVisibility(View.VISIBLE);
        findViewById(R.id.share).setVisibility(View.VISIBLE);

        if (fromButton) {
            InputMethodManager imm = getSystemService(InputMethodManager.class);
            if (imm != null) imm.hideSoftInputFromWindow(ssid.getWindowToken(), 0);
            ssid.clearFocus();
            password.clearFocus();
            qr.post(() -> ((android.widget.ScrollView) qr.getParent().getParent()).smoothScrollTo(0, qr.getTop() - 40));
        }
    }

    private static Bitmap encode(String text, int size) throws WriterException {
        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);
        BitMatrix m = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints);
        int w = m.getWidth(), h = m.getHeight();
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                px[y * w + x] = m.get(x, y) ? Color.BLACK : Color.WHITE;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565);
        bmp.setPixels(px, 0, w, 0, 0, w, h);
        return bmp;
    }

    private void share() {
        if (qrBitmap == null) return;
        try {
            File dir = new File(getCacheDir(), "shared");
            dir.mkdirs();
            File f = new File(dir, "wifi-qr-code.png");
            try (FileOutputStream out = new FileOutputStream(f)) {
                qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            String type = securityType();
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra(Intent.EXTRA_TEXT, "nopass".equals(type)
                            ? ssid.getText().toString()
                            : getString(R.string.share_text, ssid.getText().toString(), password.getText().toString()))
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("", uri));
            startActivity(Intent.createChooser(send, getString(R.string.share)));
        } catch (Exception ignored) {
        }
    }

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

    private static final int MENU_PRIVACY = 1001;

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
