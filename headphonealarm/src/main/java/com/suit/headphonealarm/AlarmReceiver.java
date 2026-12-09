package com.suit.headphonealarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import androidx.core.content.ContextCompat;

/** Receives the alarm time from Android and starts the ringing. */
public class AlarmReceiver extends BroadcastReceiver {

    static final String ACTION_RING = "com.suit.headphonealarm.RING";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_RING.equals(intent.getAction())) {
            ContextCompat.startForegroundService(context, new Intent(context, RingService.class).setAction(RingService.ACTION_RING)
                    .putExtra(Alarms.EXTRA_ID, intent.getIntExtra(Alarms.EXTRA_ID, -1)));
        }
    }
}
