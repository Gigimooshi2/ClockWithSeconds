package com.suit.headphonealarm;

import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.DateFormat;
import java.util.Date;

/** The screen shown while the alarm rings, also over the lock screen: Stop or Snooze. */
public class RingActivity extends AppCompatActivity {

    private final BroadcastReceiver done = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { finish(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (km != null) km.requestDismissKeyguard(this, null);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.ring_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        ((TextView) findViewById(R.id.now)).setText(DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date()));
        ((TextView) findViewById(R.id.where)).setText(Headphones.connected(this) ? R.string.headphones_on : R.string.headphones_off);
        Button snooze = findViewById(R.id.snooze);
        snooze.setText(getString(R.string.snooze, Alarms.SNOOZE_MINUTES));
        snooze.setOnClickListener(v -> send(RingService.ACTION_SNOOZE));
        findViewById(R.id.stop).setOnClickListener(v -> send(RingService.ACTION_STOP));
    }

    private void send(String action) {
        if (RingService.ringing) startService(new Intent(this, RingService.class).setAction(action));
        finish();
    }

    @Override
    protected void onStart() {
        super.onStart();
        ContextCompat.registerReceiver(this, done, new IntentFilter(RingService.ACTION_DONE), ContextCompat.RECEIVER_NOT_EXPORTED);
        if (!RingService.ringing) finish();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(done);
        super.onStop();
    }
}
