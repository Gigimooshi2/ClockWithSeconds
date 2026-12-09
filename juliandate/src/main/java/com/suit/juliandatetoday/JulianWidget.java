package com.suit.juliandatetoday;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.text.DateFormat;
import java.util.Calendar;

/** Home-screen widget with today's Julian date. Redraws itself just after midnight. */
public class JulianWidget extends AppWidgetProvider {

    static final String ACTION_MIDNIGHT = "com.suit.juliandatetoday.MIDNIGHT";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        draw(context, manager, ids);
        scheduleMidnight(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_MIDNIGHT.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            refresh(context);
        }
    }

    @Override
    public void onDisabled(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(midnightIntent(context));
    }

    /** Redraws every placed widget (also called by the app when it opens). */
    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, JulianWidget.class));
        if (ids == null || ids.length == 0) return;
        draw(context, manager, ids);
        scheduleMidnight(context);
    }

    private static void draw(Context context, AppWidgetManager manager, int[] ids) {
        Calendar now = Calendar.getInstance();
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
        views.setTextViewText(R.id.wBig, Julian.yyddd(now));
        views.setTextViewText(R.id.wSmall, context.getString(R.string.day_of_year, Julian.dayOfYear(now), Julian.daysInYear(now))
                + "\n" + DateFormat.getDateInstance(DateFormat.MEDIUM).format(now.getTime()));
        Intent open = new Intent(context, MainActivity.class);
        views.setOnClickPendingIntent(R.id.wRoot, PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        for (int id : ids) manager.updateAppWidget(id, views);
    }

    private static PendingIntent midnightIntent(Context context) {
        Intent intent = new Intent(context, JulianWidget.class).setAction(ACTION_MIDNIGHT);
        return PendingIntent.getBroadcast(context, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** An ordinary (inexact) alarm a few seconds after midnight; no special permission needed. */
    private static void scheduleMidnight(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Calendar next = Calendar.getInstance();
        next.add(Calendar.DAY_OF_YEAR, 1);
        next.set(Calendar.HOUR_OF_DAY, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.SECOND, 5);
        next.set(Calendar.MILLISECOND, 0);
        am.setWindow(AlarmManager.RTC, next.getTimeInMillis(), 60_000, midnightIntent(context));
    }
}
