package com.suit.moonphasetoday;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.graphics.Bitmap;
import android.graphics.Canvas;

import java.util.Locale;

/** Home-screen moon: tonight's phase picture, name and % lit; refreshes every 30 minutes. */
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
        double f = MainActivity.phaseAt(System.currentTimeMillis());
        Bitmap bmp = Bitmap.createBitmap(240, 240, Bitmap.Config.ARGB_8888);
        MoonView.drawMoon(new Canvas(bmp), 240, 240, (float) f);
        v.setImageViewBitmap(R.id.widgetMoon, bmp);
        v.setTextViewText(R.id.widgetPhase, context.getString(MainActivity.phaseNameRes(f)));
        double illum = (1 - Math.cos(2 * Math.PI * f)) / 2;
        v.setTextViewText(R.id.widgetLit, context.getString(R.string.widget_lit,
                String.format(Locale.getDefault(), "%.0f", illum * 100)));
        v.setOnClickPendingIntent(R.id.widgetRoot, openApp(context, 0, null, null));
        return v;
    }
}
