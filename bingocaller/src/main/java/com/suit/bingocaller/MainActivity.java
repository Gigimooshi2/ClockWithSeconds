package com.suit.bingocaller;

import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;

/** Draws bingo numbers at random (75 or 90 balls), reads them out loud and keeps the board. */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;
    private static final int[] INTERVALS = {3, 5, 8, 10, 15};
    private static final String LETTERS = "BINGO";

    private final ArrayList<Integer> order = new ArrayList<>();
    private final boolean[] called = new boolean[91];
    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable autoTick = this::autoCall;
    private int total = 75, interval = 5;
    private boolean auto, voice = true, ttsReady;

    private TextView letter, number, lastView, counter;
    private View ball;
    private NumbersView board;
    private Button next, every, balls;
    private SwitchCompat autoSwitch, voiceSwitch;
    private TextToSpeech tts;
    private SharedPreferences prefs;
    private AdView adView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = getSharedPreferences("bingo", MODE_PRIVATE);
        total = prefs.getInt("total", 75);
        interval = prefs.getInt("interval", 5);
        voice = prefs.getBoolean("voice", true);
        for (String s : prefs.getString("order", "").split(",")) {
            if (s.isEmpty()) continue;
            int n = Integer.parseInt(s);
            if (n >= 1 && n <= total && !called[n]) { order.add(n); called[n] = true; }
        }

        ball = findViewById(R.id.ball);
        letter = findViewById(R.id.letter);
        number = findViewById(R.id.number);
        lastView = findViewById(R.id.last);
        counter = findViewById(R.id.counter);
        board = findViewById(R.id.board);
        next = findViewById(R.id.next);
        every = findViewById(R.id.every);
        balls = findViewById(R.id.balls);
        autoSwitch = findViewById(R.id.autoSwitch);
        voiceSwitch = findViewById(R.id.voiceSwitch);

        next.setOnClickListener(v -> { callNext(); restartAuto(); });
        ball.setOnClickListener(v -> speakCurrent());
        every.setOnClickListener(v -> {
            int i = 0;
            while (i < INTERVALS.length && INTERVALS[i] != interval) i++;
            interval = INTERVALS[(i + 1) % INTERVALS.length];
            restartAuto();
            show();
        });
        balls.setOnClickListener(v -> confirmNewGame(() -> total = total == 75 ? 90 : 75));
        findViewById(R.id.newGame).setOnClickListener(v -> confirmNewGame(() -> { }));
        voiceSwitch.setChecked(voice);
        voiceSwitch.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            voice = on;
            if (!on && tts != null) tts.stop();
            show();
        });
        autoSwitch.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            auto = on;
            restartAuto();
        });

        tts = new TextToSpeech(getApplicationContext(), status -> {
            if (status != TextToSpeech.SUCCESS || tts == null) return;
            int r = tts.setLanguage(Locale.getDefault());
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) tts.setLanguage(Locale.US);
            ttsReady = true;
        });

        show();
        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void callNext() {
        int left = total - order.size();
        if (left <= 0) return;
        int pick = random.nextInt(left);
        for (int n = 1; n <= total; n++) {
            if (called[n]) continue;
            if (pick-- == 0) {
                called[n] = true;
                order.add(n);
                break;
            }
        }
        show();
        speakCurrent();
        if (order.size() >= total) {
            auto = false;
            autoSwitch.setChecked(false);
        }
    }

    private void autoCall() {
        if (!auto) return;
        callNext();
        if (auto && order.size() < total) handler.postDelayed(autoTick, interval * 1000L);
    }

    private void restartAuto() {
        handler.removeCallbacks(autoTick);
        if (auto && order.size() < total) handler.postDelayed(autoTick, interval * 1000L);
    }

    private String name(int n) {
        return total == 75 ? LETTERS.charAt((n - 1) / 15) + " " + n : String.valueOf(n);
    }

    private void speakCurrent() {
        if (!voice || !ttsReady || order.isEmpty()) return;
        int n = order.get(order.size() - 1);
        String text = total == 75 ? LETTERS.charAt((n - 1) / 15) + ", " + n : String.valueOf(n);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ball" + n);
    }

    private void confirmNewGame(Runnable change) {
        Runnable go = () -> {
            change.run();
            order.clear();
            java.util.Arrays.fill(called, false);
            auto = false;
            autoSwitch.setChecked(false);
            handler.removeCallbacks(autoTick);
            if (tts != null) tts.stop();
            show();
        };
        if (order.isEmpty()) {
            go.run();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.new_game_q)
                .setPositiveButton(R.string.new_game, (d, w) -> go.run())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void show() {
        int count = order.size();
        int current = count == 0 ? 0 : order.get(count - 1);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(current == 0 ? 0xFF90A4AE : NumbersView.colorFor(total, current));
        circle.setStroke(Math.round(6 * getResources().getDisplayMetrics().density), 0xFFFFFFFF);
        ball.setBackground(circle);
        if (current == 0) {
            letter.setVisibility(View.GONE);
            number.setText("–");
        } else {
            letter.setVisibility(total == 75 ? View.VISIBLE : View.GONE);
            letter.setText(String.valueOf(LETTERS.charAt((current - 1) / 15 % 5)));
            number.setText(String.valueOf(current));
        }
        StringBuilder sb = new StringBuilder();
        for (int i = count - 2; i >= 0 && i >= count - 6; i--) {
            if (sb.length() > 0) sb.append("   ");
            sb.append(name(order.get(i)));
        }
        lastView.setText(count == 0 ? getString(R.string.start_hint)
                : count >= total ? getString(R.string.all_called) : sb.toString());
        counter.setText(getString(R.string.called, count, total));
        board.set(total, called, current);
        next.setEnabled(count < total);
        every.setText(getString(R.string.every, interval));
        balls.setText(getString(R.string.balls, total));
        StringBuilder save = new StringBuilder();
        for (int n : order) save.append(n).append(',');
        prefs.edit().putInt("total", total).putInt("interval", interval).putBoolean("voice", voice)
                .putString("order", save.toString()).apply();
    }

    @Override
    protected void onPause() {
        // Auto call stops when the app leaves the screen, so no numbers are missed.
        auto = false;
        autoSwitch.setChecked(false);
        handler.removeCallbacks(autoTick);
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
        handler.removeCallbacks(autoTick);
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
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
        return super.onPrepareOptionsMenu(menu);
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
