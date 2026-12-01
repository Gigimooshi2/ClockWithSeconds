package com.suit.stats;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** The widget's ↻ button. */
public class RefreshReceiver extends BroadcastReceiver {
    static final String ACTION = "com.suit.stats.REFRESH";

    @Override
    public void onReceive(Context ctx, Intent intent) {
        RefreshJob.runNow(ctx);
    }
}
