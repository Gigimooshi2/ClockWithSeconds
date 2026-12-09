package com.suit.cribbageboard;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.ArrayList;

/** A cribbage pegboard for two or three players: tap a player, tap the points, the pegs move. */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;

    private final int[] score = new int[3], back = new int[3], wins = new int[3];
    private final String[] names = new String[3];
    /** One entry per peg move: player, score before, back peg before. */
    private final ArrayList<int[]> history = new ArrayList<>();
    private int players = 2, target = 121, selected = 0;
    private boolean over;

    private BoardView board;
    private final View[] panels = new View[3];
    private TextView status;
    private Button playersBtn, targetBtn;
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

        prefs = getSharedPreferences("crib", MODE_PRIVATE);
        int[] defaults = {R.string.p1, R.string.p2, R.string.p3};
        players = prefs.getInt("players", 2);
        target = prefs.getInt("target", 121);
        selected = Math.min(prefs.getInt("selected", 0), players - 1);
        over = prefs.getBoolean("over", false);
        for (int i = 0; i < 3; i++) {
            score[i] = prefs.getInt("score" + i, 0);
            back[i] = prefs.getInt("back" + i, 0);
            wins[i] = prefs.getInt("wins" + i, 0);
            names[i] = prefs.getString("name" + i, getString(defaults[i]));
        }
        for (String move : prefs.getString("history", "").split(";")) {
            String[] p = move.split(",");
            if (p.length == 3) history.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])});
        }

        board = findViewById(R.id.board);
        status = findViewById(R.id.status);
        panels[0] = findViewById(R.id.panel0);
        panels[1] = findViewById(R.id.panel1);
        panels[2] = findViewById(R.id.panel2);
        for (int i = 0; i < 3; i++) {
            final int who = i;
            panels[i].setOnClickListener(v -> { selected = who; show(); });
            panels[i].findViewById(R.id.name).setOnClickListener(v -> {
                if (selected == who) rename(who);      // tap the selected player's name to change it
                selected = who;
                show();
            });
        }

        buildKeys(findViewById(R.id.keys));
        playersBtn = findViewById(R.id.playersBtn);
        targetBtn = findViewById(R.id.targetBtn);
        playersBtn.setOnClickListener(v -> confirmIfPlaying(() -> { players = players == 2 ? 3 : 2; reset(); }));
        targetBtn.setOnClickListener(v -> confirmIfPlaying(() -> { target = target == 121 ? 61 : 121; reset(); }));
        findViewById(R.id.newGame).setOnClickListener(v -> confirmIfPlaying(this::reset));

        show();
        final View scroll = findViewById(R.id.scroll);
        scroll.getViewTreeObserver().addOnGlobalLayoutListener(this::fitKeys);
        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    /** Five rows of six keys: 1 to 29 and Undo. */
    private void buildKeys(LinearLayout box) {
        int n = 1;
        for (int row = 0; row < 5; row++) {
            LinearLayout line = new LinearLayout(this);
            line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (int col = 0; col < 6; col++) {
                Button b = new Button(this);
                b.setPadding(0, 0, 0, 0);
                b.setMinWidth(0);
                b.setMinimumWidth(0);
                b.setTextSize(20);
                b.setAllCaps(false);
                if (n <= 29) {
                    final int points = n;
                    b.setText(String.valueOf(n));
                    b.setOnClickListener(v -> peg(points));
                } else {
                    b.setText("↶");
                    b.setTextSize(24);
                    b.setContentDescription(getString(R.string.undo));
                    b.setOnClickListener(v -> undo());
                }
                n++;
                line.addView(b, new LinearLayout.LayoutParams(0, dp(46), 1));
            }
            box.addView(line, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private int keyHeight;

    /** Sizes the keys so the whole score pad fits on the screen without scrolling. */
    private void fitKeys() {
        android.view.ViewGroup scroll = findViewById(R.id.scroll);
        LinearLayout keys = findViewById(R.id.keys);
        View content = scroll.getChildAt(0);
        int avail = scroll.getHeight();
        if (avail == 0 || content.getHeight() == 0) return;
        int other = content.getHeight() - keys.getHeight();
        int h = Math.max(dp(34), Math.min(dp(58), (avail - other) / 5));
        if (h == keyHeight) return;
        keyHeight = h;
        for (int r = 0; r < keys.getChildCount(); r++) {
            LinearLayout line = (LinearLayout) keys.getChildAt(r);
            for (int c = 0; c < line.getChildCount(); c++) {
                View b = line.getChildAt(c);
                b.getLayoutParams().height = h;
                b.setMinimumHeight(0);
                if (b instanceof Button) ((Button) b).setMinHeight(0);
            }
        }
        keys.requestLayout();
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private void peg(int points) {
        if (over) return;
        history.add(new int[]{selected, score[selected], back[selected]});
        back[selected] = score[selected];
        score[selected] = Math.min(target, score[selected] + points);
        status.setText(names[selected] + "   +" + points + "  →  " + score[selected]);
        if (score[selected] >= target) {
            over = true;
            wins[selected]++;
            show();
            announceWinner(selected);
        } else {
            show();
        }
    }

    private void undo() {
        if (history.isEmpty()) return;
        int[] move = history.remove(history.size() - 1);
        if (over && score[move[0]] >= target) {
            wins[move[0]] = Math.max(0, wins[move[0]] - 1);
            over = false;
        }
        score[move[0]] = move[1];
        back[move[0]] = move[2];
        selected = move[0];
        status.setText(R.string.hint);
        show();
    }

    private void announceWinner(int who) {
        int worst = target;
        for (int i = 0; i < players; i++) if (i != who) worst = Math.min(worst, score[i]);
        String extra = "";
        if (worst < target / 2 + 1) extra = getString(R.string.double_skunk);
        else if (worst < target * 3 / 4 + 1) extra = getString(R.string.skunk);
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.wins, names[who]))
                .setMessage(extra.isEmpty() ? null : extra)
                .setPositiveButton(R.string.new_game, (d, w) -> reset())
                .setNeutralButton(R.string.undo, (d, w) -> undo())
                .show();
    }

    private void confirmIfPlaying(Runnable action) {
        boolean playing = !over && (score[0] > 0 || score[1] > 0 || score[2] > 0);
        if (!playing) {
            action.run();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.new_game_q)
                .setPositiveButton(R.string.new_game, (d, w) -> action.run())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void reset() {
        for (int i = 0; i < 3; i++) { score[i] = 0; back[i] = 0; }
        history.clear();
        over = false;
        selected = Math.min(selected, players - 1);
        status.setText(R.string.hint);
        show();
    }

    private void rename(int who) {
        EditText edit = new EditText(this);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        edit.setText(names[who]);
        edit.setSelectAllOnFocus(true);
        FrameLayout frame = new FrameLayout(this);
        frame.setPadding(dp(20), dp(8), dp(20), 0);
        frame.addView(edit);
        new AlertDialog.Builder(this)
                .setTitle(R.string.player_name)
                .setView(frame)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String name = edit.getText().toString().trim();
                    if (!name.isEmpty()) names[who] = name.length() > 14 ? name.substring(0, 14) : name;
                    show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void show() {
        board.set(players, target, score, back);
        for (int i = 0; i < 3; i++) {
            View p = panels[i];
            p.setVisibility(i < players ? View.VISIBLE : View.GONE);
            ((TextView) p.findViewById(R.id.name)).setText(names[i]);
            TextView s = p.findViewById(R.id.score);
            s.setText(String.valueOf(score[i]));
            s.setTextSize(players == 3 ? 42 : 56);
            s.setTextColor(BoardView.COLORS[i]);
            ((TextView) p.findViewById(R.id.games)).setText(getString(R.string.games, wins[i]));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(i == selected ? (BoardView.COLORS[i] & 0x00FFFFFF) | 0x24000000 : 0x00000000);
            bg.setStroke(dp(i == selected ? 3 : 1), i == selected ? BoardView.COLORS[i] : 0x55888888);
            p.setBackground(bg);
            ((TextView) p.findViewById(R.id.name)).setTypeface(null, i == selected ? Typeface.BOLD : Typeface.NORMAL);
        }
        playersBtn.setText(getString(R.string.players, players));
        targetBtn.setText(getString(R.string.play_to, target));
        if (status.getText().length() == 0) status.setText(R.string.hint);
        status.setGravity(Gravity.CENTER);
        save();
    }

    private void save() {
        SharedPreferences.Editor e = prefs.edit();
        e.putInt("players", players).putInt("target", target).putInt("selected", selected).putBoolean("over", over);
        for (int i = 0; i < 3; i++) {
            e.putInt("score" + i, score[i]).putInt("back" + i, back[i]).putInt("wins" + i, wins[i]).putString("name" + i, names[i]);
        }
        StringBuilder sb = new StringBuilder();
        for (int[] m : history) sb.append(m[0]).append(',').append(m[1]).append(',').append(m[2]).append(';');
        e.putString("history", sb.toString()).apply();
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
