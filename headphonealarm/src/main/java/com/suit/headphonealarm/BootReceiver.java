package com.suit.headphonealarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Sets the alarm again after the phone restarts, the clock or time zone changes, or the app updates. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        Alarms.schedule(context);
    }
}
