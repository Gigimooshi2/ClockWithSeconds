package com.suit.speakertestleftright;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/** Home-screen speaker test: one tap opens the app and plays the tone on the left, right or both sides. */
public class AppWidget extends AppWidgetProvider {

    static final String EXTRA_PLAY = "play";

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
        v.setOnClickPendingIntent(R.id.playLeft, openApp(context, 1, EXTRA_PLAY, "left"));
        v.setOnClickPendingIntent(R.id.playBoth, openApp(context, 2, EXTRA_PLAY, "both"));
        v.setOnClickPendingIntent(R.id.playRight, openApp(context, 3, EXTRA_PLAY, "right"));
        v.setOnClickPendingIntent(R.id.widgetTitle, openApp(context, 0, null, null));
        return v;
    }
}
