package com.suit.speakertestleftright;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Bundle;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_HZ = "hz";

    int rate = 48000;
    private AdView adView;
    private TextView status, freqLabel;
    private AudioTrack track;
    private SeekBar seek;
    private View minus, plus;
    private int freq = 440;
    private final android.os.Handler repeat = new android.os.Handler(android.os.Looper.getMainLooper());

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

        status = findViewById(R.id.status);
        freqLabel = findViewById(R.id.freqLabel);

        findViewById(R.id.left).setOnClickListener(v -> play(1, 0, 1.5, R.string.playing_left));
        findViewById(R.id.right).setOnClickListener(v -> play(0, 1, 1.5, R.string.playing_right));
        findViewById(R.id.both).setOnClickListener(v -> play(1, 1, 1.5, R.string.playing_both));
        findViewById(R.id.sweep).setOnClickListener(v -> playSweep());

        rate = Tone.sampleRate(deviceRate());
        if (savedInstanceState != null) freq = Tone.clamp(savedInstanceState.getInt(STATE_HZ, freq));

        seek = findViewById(R.id.freq);
        seek.setMax(Tone.SLIDER_MAX);
        seek.setProgress(Tone.toSlider(freq));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                // Only a drag sets the tone from the slider: the − and + buttons set values between its stops.
                if (!fromUser) return;
                freq = Tone.fromSlider(p);
                updateFreqLabel();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        minus = findViewById(R.id.freqDown);
        plus = findViewById(R.id.freqUp);
        stepper(minus, -1);
        stepper(plus, 1);
        updateFreqLabel();
        status.post(() -> handleWidgetIntent(getIntent()));

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        handleWidgetIntent(intent);
    }

    /** The widget's L / Both / R buttons open the app and play that side straight away. */
    private void handleWidgetIntent(android.content.Intent intent) {
        if (intent == null) return;
        String side = intent.getStringExtra(AppWidget.EXTRA_PLAY);
        if (side == null) return;
        intent.removeExtra(AppWidget.EXTRA_PLAY);
        if ("left".equals(side)) play(1, 0, 1.5, R.string.playing_left);
        else if ("right".equals(side)) play(0, 1, 1.5, R.string.playing_right);
        else play(1, 1, 1.5, R.string.playing_both);
    }

    private void updateFreqLabel() {
        freqLabel.setText(getString(R.string.tone, freq));
        minus.setEnabled(freq > Tone.MIN_HZ);
        plus.setEnabled(freq < Tone.MAX_HZ);
    }

    /** The phone's own output rate, or 0 when it doesn't say. */
    private int deviceRate() {
        try {
            android.media.AudioManager am = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
            return Integer.parseInt(am.getProperty(android.media.AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    /** A tap moves the tone one round step; holding the button keeps it moving. */
    private void stepper(View button, int direction) {
        Runnable again = new Runnable() {
            @Override public void run() {
                if (!button.isPressed() || !nudge(direction)) return;
                repeat.postDelayed(this, 70);
            }
        };
        button.setOnClickListener(v -> nudge(direction));
        button.setOnLongClickListener(v -> {
            repeat.post(again);
            return true;
        });
    }

    /** Moves the tone one step; false at the end of the range. */
    private boolean nudge(int direction) {
        int next = Tone.step(freq, direction);
        if (next == freq) return false;
        freq = next;
        seek.setProgress(Tone.toSlider(freq));
        updateFreqLabel();
        return true;
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_HZ, freq);
    }

    private void play(double leftGain, double rightGain, double seconds, int statusRes) {
        status.setText(start(Tone.steady(rate, freq, leftGain, rightGain, seconds)) ? statusRes : R.string.no_sound);
    }

    private void playSweep() {
        status.setText(start(Tone.sweep(rate, freq, 4)) ? R.string.playing_sweep : R.string.no_sound);
    }

    /** False when the phone would not take the tone. */
    private boolean start(short[] pcm) {
        stopTrack();
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build())
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.length * 2)
                    .build();
            track.write(pcm, 0, pcm.length);
            track.play();
            return true;
        } catch (IllegalStateException | IllegalArgumentException | UnsupportedOperationException e) {
            stopTrack();
            return false;
        }
    }

    private void stopTrack() {
        if (track != null) {
            try { track.stop(); } catch (IllegalStateException ignored) { }
            track.release();
            track = null;
        }
    }

    @Override
    protected void onPause() {
        repeat.removeCallbacksAndMessages(null);
        stopTrack();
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
        stopTrack();
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    private static final int MENU_PRIVACY = 1001;
    private static final int MENU_WIDGET = 1002;

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, MENU_WIDGET, 0, R.string.add_widget);
        menu.add(0, MENU_PRIVACY, 1, R.string.privacy_settings);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        menu.findItem(MENU_WIDGET).setVisible(android.os.Build.VERSION.SDK_INT >= 26
                && getSystemService(android.appwidget.AppWidgetManager.class).isRequestPinAppWidgetSupported());
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_WIDGET && android.os.Build.VERSION.SDK_INT >= 26) {
            // Asks the home screen to place this app's widget (the user confirms in a system dialog).
            getSystemService(android.appwidget.AppWidgetManager.class).requestPinAppWidget(
                    new android.content.ComponentName(this, AppWidget.class), null, null);
            return true;
        }
        if (item.getItemId() == MENU_PRIVACY) {
            AdsConsent.showPrivacyOptions(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
