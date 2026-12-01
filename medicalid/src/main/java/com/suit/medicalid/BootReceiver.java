package com.suit.medicalid;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Puts the lock-screen Medical ID back after a restart or an app update. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        MedicalId.refreshNotification(context);
    }
}
