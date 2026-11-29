package com.suit.timerwithseconds;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Home-screen quick timers: one tap opens the app with a 1, 5 or 10 minute countdown running. */
public class AppWidget extends AppWidgetProvider {

    static final String EXTRA_START_SECONDS = "start_seconds";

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

    static RemoteViews build(Context context) {
        RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.widget);
        v.setOnClickPendingIntent(R.id.preset1, openApp(context, 60, EXTRA_START_SECONDS, "60"));
        v.setOnClickPendingIntent(R.id.preset5, openApp(context, 300, EXTRA_START_SECONDS, "300"));
        v.setOnClickPendingIntent(R.id.preset10, openApp(context, 600, EXTRA_START_SECONDS, "600"));
        v.setOnClickPendingIntent(R.id.widgetTitle, openApp(context, 0, null, null));
        return v;
    }
}
