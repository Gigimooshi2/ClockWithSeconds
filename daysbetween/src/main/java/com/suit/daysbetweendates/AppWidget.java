package com.suit.daysbetweendates;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import java.text.NumberFormat;
import java.util.Calendar;

/** Home-screen countdown: how many days until (or since) the date saved in the app. */
public class AppWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        updateAll(context);
    }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, AppWidget.class));
        SharedPreferences p = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE);
        Calendar today = Days.utcOf(Calendar.getInstance());
        Calendar target;
        if (p.contains("date")) {
            target = Calendar.getInstance(Days.UTC);
            target.setTimeInMillis(p.getLong("date", 0));
        } else {
            target = Days.utc(today.get(Calendar.YEAR), Calendar.DECEMBER, 31);
        }
        String label = p.getString("label", "");
        if (label.isEmpty()) label = MainActivity.pretty(target);

        long days = Days.between(today, target);
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.widgetNumber, days == 0 ? "🎉" : NumberFormat.getIntegerInstance().format(Math.abs(days)));
        String caption;
        if (days == 0) caption = context.getString(R.string.widget_today, label);
        else if (days > 0) caption = context.getResources().getQuantityString(R.plurals.widget_until, (int) Math.min(days, Integer.MAX_VALUE), label);
        else caption = context.getResources().getQuantityString(R.plurals.widget_since, (int) Math.min(-days, Integer.MAX_VALUE), label);
        v.setTextViewText(R.id.widgetCaption, caption);

        Intent open = new Intent(context, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.widgetRoot, PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        for (int id : ids) manager.updateAppWidget(id, v);
    }
}
