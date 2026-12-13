package com.suit.invisiblecharacter;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

/** Copies an invisible (blank) character, one or many, for names, messages and empty posts. */
public class MainActivity extends BaseActivity {

    static final String FILLER = "\u3164", BRAILLE = "\u2800", ZERO = "\u200B";

    private RadioGroup kinds;
    private SeekBar count;
    private TextView howMany, testCount;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        prefs = getSharedPreferences("blank", MODE_PRIVATE);
        kinds = findViewById(R.id.kinds); count = findViewById(R.id.count);
        howMany = findViewById(R.id.howMany); testCount = findViewById(R.id.testCount);

        int kind = prefs.getInt("kind", 0);
        kinds.check(kind == 1 ? R.id.kBraille : kind == 2 ? R.id.kZero : R.id.kFiller);
        kinds.setOnCheckedChangeListener((g, id) -> prefs.edit().putInt("kind", id == R.id.kBraille ? 1 : id == R.id.kZero ? 2 : 0).apply());
        count.setProgress(prefs.getInt("count", 1) - 1);
        count.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) { showCount(); prefs.edit().putInt("count", p + 1).apply(); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        showCount();

        findViewById(R.id.copy).setOnClickListener(v -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("blank", text()));
            // Android 13 and later show their own "copied" note.
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.share).setOnClickListener(v -> {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text());
            startActivity(Intent.createChooser(send, getString(R.string.share)));
        });
        EditText test = findViewById(R.id.test);
        test.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { testCount.setText(getString(R.string.test_count, s.length())); }
        });
        testCount.setText(getString(R.string.test_count, 0));
    }

    private void showCount() { howMany.setText(getString(R.string.how_many, count.getProgress() + 1)); }

    private String text() {
        int id = kinds.getCheckedRadioButtonId();
        String c = id == R.id.kBraille ? BRAILLE : id == R.id.kZero ? ZERO : FILLER;
        StringBuilder b = new StringBuilder();
        for (int i = 0; i <= count.getProgress(); i++) b.append(c);
        return b.toString();
    }
}
