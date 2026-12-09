package com.suit.headphonealarm;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

import java.util.Calendar;

/** One alarm that rings in the headphones only. This screen sets its time and options. */
public class MainActivity extends AppCompatActivity {

    private static final int MENU_PRIVACY = 1;

    private SharedPreferences prefs;
    private TextView timeView, status, headphones, exactNote;
    private SwitchCompat onSwitch;
    private Button test;
    private AudioManager audio;
    private MediaPlayer testPlayer;
    private AdView adView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            show();
            handler.postDelayed(this, 15_000);
        }
    };
    private final Runnable stopTest = this::stopTest;
    private final AudioDeviceCallback devices = new AudioDeviceCallback() {
        @Override public void onAudioDevicesAdded(AudioDeviceInfo[] added) { show(); }
        @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] removed) { stopTest(); show(); }
    };
    private final BroadcastReceiver done = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { show(); }
    };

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

        prefs = Alarms.prefs(this);
        audio = (AudioManager) getSystemService(AUDIO_SERVICE);
        timeView = findViewById(R.id.time);
        status = findViewById(R.id.status);
        headphones = findViewById(R.id.headphones);
        exactNote = findViewById(R.id.exactNote);
        onSwitch = findViewById(R.id.onSwitch);
        test = findViewById(R.id.test);
        CheckBox repeat = findViewById(R.id.repeat);
        RadioGroup fallback = findViewById(R.id.fallback);
        SeekBar volume = findViewById(R.id.volume);

        timeView.setOnClickListener(v -> pickTime());
        onSwitch.setChecked(prefs.getBoolean("enabled", false));
        onSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("enabled", on).putLong("snoozeAt", 0).apply();
            if (on) askNotifications();
            Alarms.schedule(this);
            show();
        });
        repeat.setChecked(prefs.getBoolean("repeat", false));
        repeat.setOnCheckedChangeListener((b, on) -> prefs.edit().putBoolean("repeat", on).apply());
        fallback.check(prefs.getBoolean("speakerFallback", false) ? R.id.fallbackSpeaker : R.id.fallbackVibrate);
        fallback.setOnCheckedChangeListener((g, id) -> prefs.edit().putBoolean("speakerFallback", id == R.id.fallbackSpeaker).apply());
        volume.setMax(100);
        volume.setProgress(prefs.getInt("volume", 60));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int value, boolean fromUser) {
                if (fromUser) prefs.edit().putInt("volume", Math.max(5, value)).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        test.setOnClickListener(v -> { if (testPlayer == null) startTest(); else stopTest(); });
        exactNote.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
                } catch (RuntimeException ignored) {
                }
            }
        });

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void pickTime() {
        new TimePickerDialog(this, (view, hour, minute) -> {
            prefs.edit().putInt("hour", hour).putInt("minute", minute).putBoolean("enabled", true).putLong("snoozeAt", 0).apply();
            onSwitch.setChecked(true);
            askNotifications();
            Alarms.schedule(this);
            show();
        }, prefs.getInt("hour", 7), prefs.getInt("minute", 0), DateFormat.is24HourFormat(this)).show();
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    private void show() {
        if (RingService.ringing) {
            startActivity(new Intent(this, RingActivity.class));
        }
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, prefs.getInt("hour", 7));
        t.set(Calendar.MINUTE, prefs.getInt("minute", 0));
        timeView.setText(DateFormat.getTimeFormat(this).format(t.getTime()));
        boolean enabled = prefs.getBoolean("enabled", false);
        if (onSwitch.isChecked() != enabled) onSwitch.setChecked(enabled);
        timeView.setAlpha(enabled ? 1f : 0.45f);
        long at = Alarms.nextTrigger(this);
        if (at == 0) {
            status.setText(R.string.alarm_off);
        } else {
            long minutes = Math.max(1, (at - System.currentTimeMillis() + 59_999) / 60_000);
            status.setText(getString(R.string.rings_in, getString(R.string.duration, (int) (minutes / 60), (int) (minutes % 60))));
        }
        boolean on = Headphones.connected(this);
        headphones.setText(on ? R.string.headphones_on : R.string.headphones_off);
        headphones.setTextColor(ContextCompat.getColor(this, on ? R.color.good : R.color.warn));
        exactNote.setVisibility(enabled && !Alarms.exactAllowed(this) ? View.VISIBLE : View.GONE);
        test.setText(testPlayer == null ? R.string.test : R.string.stop);
    }

    /** Plays the alarm sound for a few seconds the same way the alarm will: as media. */
    private void startTest() {
        try {
            testPlayer = new MediaPlayer();
            testPlayer.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            testPlayer.setDataSource(this, Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.alarm));
            testPlayer.setLooping(true);
            testPlayer.prepare();
            testPlayer.start();
            handler.postDelayed(stopTest, 6_000);
        } catch (Exception e) {
            testPlayer = null;
        }
        show();
    }

    private void stopTest() {
        handler.removeCallbacks(stopTest);
        if (testPlayer != null) {
            try { testPlayer.stop(); } catch (IllegalStateException ignored) { }
            testPlayer.release();
            testPlayer = null;
            show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
        if (audio != null) audio.registerAudioDeviceCallback(devices, handler);
        ContextCompat.registerReceiver(this, done, new IntentFilter(RingService.ACTION_DONE), ContextCompat.RECEIVER_NOT_EXPORTED);
        handler.post(tick);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        stopTest();
        unregisterReceiver(done);
        if (audio != null) audio.unregisterAudioDeviceCallback(devices);
        if (adView != null) adView.pause();
        super.onPause();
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
