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

    private static final int RATE = 44100;
    private static final double MIN_HZ = 50, MAX_HZ = 15000;

    private AdView adView;
    private TextView status, freqLabel;
    private AudioTrack track;
    private double freq = 440;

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

        SeekBar seek = findViewById(R.id.freq);
        // Log scale so low and high frequencies get equal room on the slider.
        seek.setProgress((int) Math.round(1000 * Math.log(440 / MIN_HZ) / Math.log(MAX_HZ / MIN_HZ)));
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                freq = MIN_HZ * Math.pow(MAX_HZ / MIN_HZ, p / 1000.0);
                updateFreqLabel();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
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
        freqLabel.setText(getString(R.string.tone, (int) Math.round(freq)));
    }

    /** Plays a sine tone with the given left/right gains, with short fades so it doesn't click. */
    private void play(double leftGain, double rightGain, double seconds, int statusRes) {
        int frames = (int) (RATE * seconds);
        short[] pcm = new short[frames * 2];
        int fade = RATE / 50;
        for (int i = 0; i < frames; i++) {
            double env = Math.min(1, Math.min(i, frames - 1 - i) / (double) fade);
            double s = Math.sin(2 * Math.PI * freq * i / RATE) * env * 0.8 * Short.MAX_VALUE;
            pcm[2 * i] = (short) (s * leftGain);
            pcm[2 * i + 1] = (short) (s * rightGain);
        }
        start(pcm);
        status.setText(statusRes);
    }

    /** Pans the tone smoothly from left to right and back. */
    private void playSweep() {
        double seconds = 4;
        int frames = (int) (RATE * seconds);
        short[] pcm = new short[frames * 2];
        int fade = RATE / 50;
        for (int i = 0; i < frames; i++) {
            double env = Math.min(1, Math.min(i, frames - 1 - i) / (double) fade);
            double pan = (1 - Math.cos(2 * Math.PI * i / frames)) / 2; // 0 = left, 1 = right, back to left
            double s = Math.sin(2 * Math.PI * freq * i / RATE) * env * 0.8 * Short.MAX_VALUE;
            pcm[2 * i] = (short) (s * Math.cos(pan * Math.PI / 2));
            pcm[2 * i + 1] = (short) (s * Math.sin(pan * Math.PI / 2));
        }
        start(pcm);
        status.setText(R.string.playing_sweep);
    }

    private void start(short[] pcm) {
        stopTrack();
        track = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build())
                .setAudioFormat(new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build())
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.length * 2)
                .build();
        track.write(pcm, 0, pcm.length);
        track.play();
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
