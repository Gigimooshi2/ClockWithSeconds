package com.suit.worldclockwithseconds;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Home-screen world clock: the first four cities from the app, with live seconds. */
public class AppWidget extends AppWidgetProvider {

    private static final int[] ROWS = {R.id.row1, R.id.row2, R.id.row3, R.id.row4};
    private static final int[] CITIES = {R.id.city1, R.id.city2, R.id.city3, R.id.city4};
    private static final int[] TIMES = {R.id.time1, R.id.time2, R.id.time3, R.id.time4};

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) manager.updateAppWidget(id, build(context));
    }

    /** Redraws every placed widget, e.g. after a setting changes in the app. */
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

    static RemoteViews build(Context context) {
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
        android.content.SharedPreferences prefs = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
        String saved = prefs.getString("cities", MainActivity.DEFAULT_CITIES);
        String[] cities = saved.isEmpty() ? new String[0] : saved.split(";");
        String format = prefs.getBoolean("is24", false) ? "HH:mm:ss" : "h:mm:ss a";
        for (int i = 0; i < ROWS.length; i++) {
            if (i < cities.length) {
                String[] parts = cities[i].split("\\|");
                v.setViewVisibility(ROWS[i], android.view.View.VISIBLE);
                v.setTextViewText(CITIES[i], parts[0]);
                v.setString(TIMES[i], "setTimeZone", parts[1]);
                v.setCharSequence(TIMES[i], "setFormat12Hour", format);
                v.setCharSequence(TIMES[i], "setFormat24Hour", format);
            } else {
                v.setViewVisibility(ROWS[i], android.view.View.GONE);
            }
        }
        v.setOnClickPendingIntent(R.id.widgetRoot, openApp(context, 0, null, null));
        return v;
    }
}
