package com.suit.hebrewdatetoday;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Date;

/** Home-screen Hebrew date; refreshes every 30 minutes and shows the date that begins at sunset. */
public class AppWidget extends AppWidgetProvider {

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
        Date now = new Date();
        v.setTextViewText(R.id.widgetHebrew, MainActivity.formatHebrew(now));
        v.setTextViewText(R.id.widgetEnglish, MainActivity.formatEnglish(now));
        v.setTextViewText(R.id.widgetSunset, context.getString(R.string.widget_from_sunset,
                MainActivity.formatEnglish(MainActivity.hebrewDayFor(now, true))));
        v.setOnClickPendingIntent(R.id.widgetRoot, openApp(context, 0, null, null));
        return v;
    }
}
