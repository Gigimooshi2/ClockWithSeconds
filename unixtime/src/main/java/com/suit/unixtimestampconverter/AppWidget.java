package com.suit.unixtimestampconverter;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;
import android.widget.Toast;

/** Home-screen Unix time: tap the number to refresh it and copy it; tap the title to open the app. */
public class AppWidget extends AppWidgetProvider {

    static final String ACTION_COPY = "com.suit.unixtimestampconverter.COPY_NOW";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        updateAll(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_COPY.equals(intent.getAction())) {
            String now = String.valueOf(System.currentTimeMillis() / 1000);
            updateAll(context);
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("timestamp", now));
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(context, context.getString(R.string.copied, now), Toast.LENGTH_SHORT).show();
            }
            return;
        }
        super.onReceive(context, intent);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, AppWidget.class));
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.widgetValue, String.valueOf(System.currentTimeMillis() / 1000));

        Intent copy = new Intent(context, AppWidget.class).setAction(ACTION_COPY);
        v.setOnClickPendingIntent(R.id.widgetValueBox, PendingIntent.getBroadcast(context, 1, copy,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));

        Intent open = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.widgetTitle, PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        for (int id : ids) manager.updateAppWidget(id, v);
    }
}
