package com.suit.stopwatchwithmilliseconds;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.content.SharedPreferences;
import android.os.SystemClock;

/** Home-screen stopwatch (to the second) with Start/Stop and Reset. Tap the time to open the app for milliseconds. */
public class AppWidget extends AppWidgetProvider {

    private static final String ACTION_TOGGLE = "com.suit.stopwatchwithmilliseconds.WIDGET_TOGGLE";
    private static final String ACTION_RESET = "com.suit.stopwatchwithmilliseconds.WIDGET_RESET";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, build(context));
    }

    /** Redraws every placed widget. */
    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, AppWidget.class));
        for (int id : ids) manager.updateAppWidget(id, build(context));
    }

    static PendingIntent openApp(Context context, int requestCode, String extraKey, String extraValue) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (extraKey != null) intent.putExtra(extraKey, extraValue);
        return PendingIntent.getActivity(context, requestCode, intent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (!ACTION_TOGGLE.equals(action) && !ACTION_RESET.equals(action)) return;
        SharedPreferences p = context.getSharedPreferences("widget", Context.MODE_PRIVATE);
        long now = SystemClock.elapsedRealtime();
        boolean running = p.getBoolean("running", false);
        long base = p.getLong("base", now);
        long acc = p.getLong("acc", 0);
        if (ACTION_TOGGLE.equals(action)) {
            if (running) p.edit().putBoolean("running", false).putLong("acc", now - base).apply();
            else p.edit().putBoolean("running", true).putLong("base", now - acc).apply();
        } else {
            p.edit().putBoolean("running", false).putLong("acc", 0).putLong("base", now).apply();
        }
        updateAll(context);
    }

    private static PendingIntent action(Context context, String action, int requestCode) {
        Intent i = new Intent(context, AppWidget.class).setAction(action);
        return PendingIntent.getBroadcast(context, requestCode, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static RemoteViews build(Context context) {
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
        SharedPreferences p = context.getSharedPreferences("widget", Context.MODE_PRIVATE);
        long now = SystemClock.elapsedRealtime();
        boolean running = p.getBoolean("running", false);
        long base = running ? p.getLong("base", now) : now - p.getLong("acc", 0);
        v.setChronometer(R.id.widgetChrono, base, null, running);
        v.setTextViewText(R.id.widgetStartStop, context.getString(running ? R.string.stop : R.string.start));
        v.setOnClickPendingIntent(R.id.widgetStartStop, action(context, ACTION_TOGGLE, 1));
        v.setOnClickPendingIntent(R.id.widgetReset, action(context, ACTION_RESET, 2));
        v.setOnClickPendingIntent(R.id.widgetChrono, openApp(context, 0, null, null));
        return v;
    }
}
