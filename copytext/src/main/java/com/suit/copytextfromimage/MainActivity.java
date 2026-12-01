package com.suit.copytextfromimage;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.content.IntentCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;
import com.google.android.gms.common.moduleinstall.ModuleInstall;
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest;
import com.google.mlkit.common.MlKitException;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Reads the text in a photo or screenshot on the device (ML Kit), so it can be copied. */
public class MainActivity extends AppCompatActivity {

    private static final int MAX_SIDE = 2560; // big enough for small print, small enough for old phones' memory

    private AdView adView;
    private Spinner script;
    private ImageView preview;
    private TextView status;
    private EditText result;
    private View actions;
    private SharedPreferences prefs;
    private Uri lastUri, photoUri;
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextRecognizer recognizer;
    private int recognizerScript = -1;
    private int retries;

    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> { if (uri != null) read(uri); });
    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> { if (ok && photoUri != null) read(photoUri); });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | (android.os.Build.VERSION.SDK_INT >= 30 ? WindowInsetsCompat.Type.ime() : 0));
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        script = findViewById(R.id.script);
        preview = findViewById(R.id.preview);
        status = findViewById(R.id.status);
        result = findViewById(R.id.result);
        actions = findViewById(R.id.actions);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new String[]{
                getString(R.string.script_latin), getString(R.string.script_chinese), getString(R.string.script_japanese),
                getString(R.string.script_korean), getString(R.string.script_devanagari)});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        script.setAdapter(adapter);
        script.setSelection(prefs.getInt("script", defaultScript()));
        script.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos == prefs.getInt("script", defaultScript())) return;
                prefs.edit().putInt("script", pos).apply();
                ensureReader(pos);
                if (lastUri != null) read(lastUri); // read the same image again with the new text type
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });

        findViewById(R.id.pick).setOnClickListener(v -> {
            try { pickImage.launch("image/*"); } catch (ActivityNotFoundException ignored) { }
        });
        findViewById(R.id.camera).setOnClickListener(v -> takePhoto());
        findViewById(R.id.copy).setOnClickListener(v -> copy());
        findViewById(R.id.share).setOnClickListener(v -> {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, result.getText().toString());
            startActivity(Intent.createChooser(send, getString(R.string.share)));
        });

        ensureReader(script.getSelectedItemPosition());
        handleShare(getIntent());

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    /** Picks the text type that matches the phone's language. */
    private static int defaultScript() {
        String lang = Locale.getDefault().getLanguage();
        if (lang.equals("zh")) return 1;
        if (lang.equals("ja")) return 2;
        if (lang.equals("ko")) return 3;
        if (lang.equals("hi") || lang.equals("mr") || lang.equals("ne") || lang.equals("sa")) return 4;
        return 0;
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleShare(intent);
    }

    private void handleShare(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) return;
        Uri uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri.class);
        if (uri != null) read(uri);
    }

    private void takePhoto() {
        try {
            File dir = new File(getCacheDir(), "photos");
            dir.mkdirs();
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".files", new File(dir, "photo.jpg"));
            takePhoto.launch(photoUri);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_camera, Toast.LENGTH_SHORT).show();
        }
    }

    /** Asks Google Play services to download the reader for this text type now, if it isn't there yet. */
    private void ensureReader(int s) {
        try {
            ModuleInstall.getClient(this).installModules(
                    ModuleInstallRequest.newBuilder().addApi(recognizerFor(s)).build());
        } catch (Exception ignored) {
            // Older Play services: the reader is still fetched on first use.
        }
    }

    private TextRecognizer recognizerFor(int s) {
        if (recognizer != null && recognizerScript == s) return recognizer;
        if (recognizer != null) recognizer.close();
        switch (s) {
            case 1: recognizer = TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build()); break;
            case 2: recognizer = TextRecognition.getClient(new JapaneseTextRecognizerOptions.Builder().build()); break;
            case 3: recognizer = TextRecognition.getClient(new KoreanTextRecognizerOptions.Builder().build()); break;
            case 4: recognizer = TextRecognition.getClient(new DevanagariTextRecognizerOptions.Builder().build()); break;
            default: recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
        }
        recognizerScript = s;
        return recognizer;
    }

    private void read(Uri uri) { read(uri, false); }

    private void read(Uri uri, boolean retry) {
        if (isFinishing() || isDestroyed() || worker.isShutdown()) return;
        if (!retry) retries = 0;
        lastUri = uri;
        status.setText(R.string.reading);
        actions.setVisibility(View.GONE);
        result.setVisibility(View.GONE);
        final int s = script.getSelectedItemPosition();
        worker.execute(() -> {
            Bitmap bmp = load(uri);
            main.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (bmp == null) { status.setText(R.string.error); preview.setVisibility(View.GONE); return; }
                preview.setImageBitmap(bmp);
                preview.setVisibility(View.VISIBLE);
                recognizerFor(s).process(InputImage.fromBitmap(bmp, 0))
                        .addOnSuccessListener(text -> show(byRows(text)))
                        .addOnFailureListener(e -> {
                            boolean downloading = e instanceof MlKitException
                                    && ((MlKitException) e).getErrorCode() == MlKitException.UNAVAILABLE;
                            status.setText(downloading ? R.string.downloading : R.string.error);
                            if (downloading && retries == 0) ensureReader(s);
                            // Play services fetches the reader for this text type on first use: try again shortly.
                            if (downloading && retries++ < 12) main.postDelayed(() -> { if (uri.equals(lastUri)) read(uri, true); }, 10_000);
                        });
            });
        });
    }

    /**
     * Puts text that sits on the same line of the picture on one line, so a receipt or a timetable
     * reads "Saturday  9:00 – 14:00" instead of listing all the labels and then all the values.
     */
    private static String byRows(Text text) {
        List<Text.Line> lines = new ArrayList<>();
        for (Text.TextBlock b : text.getTextBlocks())
            for (Text.Line l : b.getLines()) {
                if (l.getBoundingBox() == null) return text.getText();
                lines.add(l);
            }
        if (lines.isEmpty()) return text.getText();
        Collections.sort(lines, (a, b) -> Integer.compare(a.getBoundingBox().centerY(), b.getBoundingBox().centerY()));
        StringBuilder out = new StringBuilder();
        List<Text.Line> row = new ArrayList<>();
        float rowY = 0, rowH = 0;
        for (Text.Line l : lines) {
            Rect r = l.getBoundingBox();
            if (!row.isEmpty() && Math.abs(r.centerY() - rowY) > Math.min(rowH, r.height()) * 0.6f) {
                appendRow(out, row);
                row.clear();
            }
            if (row.isEmpty()) { rowY = r.centerY(); rowH = r.height(); }
            row.add(l);
        }
        appendRow(out, row);
        return out.toString();
    }

    private static void appendRow(StringBuilder out, List<Text.Line> row) {
        Collections.sort(row, (a, b) -> Integer.compare(a.getBoundingBox().left, b.getBoundingBox().left));
        if (out.length() > 0) out.append('\n');
        for (int i = 0; i < row.size(); i++) {
            if (i > 0) out.append("   ");
            out.append(row.get(i).getText());
        }
    }

    private void show(String text) {
        if (text == null || text.trim().isEmpty()) {
            status.setText(R.string.no_text);
            return;
        }
        status.setText(R.string.select_hint);
        result.setText(text);
        result.setVisibility(View.VISIBLE);
        actions.setVisibility(View.VISIBLE);
    }

    private void copy() {
        ClipboardManager cm = getSystemService(ClipboardManager.class);
        if (cm == null) return;
        cm.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), result.getText().toString()));
        // Android 13+ shows its own "Copied" confirmation.
        if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
    }

    /** Decodes the image at a reduced size and turns it upright using its EXIF orientation. */
    private Bitmap load(Uri uri) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(in, null, o); }
            if (o.outWidth <= 0 || o.outHeight <= 0) return null;
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / sample > MAX_SIDE) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) { bmp = BitmapFactory.decodeStream(in, null, o); }
            if (bmp == null) return null;
            int rotation = 0;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                int or = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                rotation = or == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                        : or == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                        : or == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            } catch (Exception ignored) { }
            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap r = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                if (r != bmp) bmp.recycle();
                bmp = r;
            }
            return bmp;
        } catch (Exception | OutOfMemoryError e) {
            return null;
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
        main.removeCallbacksAndMessages(null); // drop pending "try again" reads
        if (recognizer != null) recognizer.close();
        worker.shutdown();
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
