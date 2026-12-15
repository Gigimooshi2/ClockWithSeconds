package com.suit.flashlight;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.widget.RemoteViews;

/** A one-cell button for the home screen: a tap turns the light on or off, no app in between. */
public class ToggleWidget extends AppWidgetProvider {
    static final String TOGGLE = "com.suit.flashlight.TOGGLE";

    @Override
    public void onReceive(Context c, Intent i) {
        if (TOGGLE.equals(i.getAction())) {
            final PendingResult wait = goAsync();
            Light.get(c).toggle();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                refresh(c);
                if (wait != null) wait.finish();
            }, 700);
            return;
        }
        super.onReceive(c, i);
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        refresh(c);
    }

    static void refresh(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, ToggleWidget.class));
        if (ids == null || ids.length == 0) return;
        Light light = Light.get(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setImageViewResource(R.id.icon,
                light.isActive() ? R.drawable.widget_on : R.drawable.widget_off);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent tap = light.hasFlash()
                ? PendingIntent.getBroadcast(c, 0,
                        new Intent(c, ToggleWidget.class).setAction(TOGGLE), flags)
                // No flash on this phone: the widget opens the screen light.
                : PendingIntent.getActivity(c, 1,
                        new Intent(c, ScreenLightActivity.class)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags);
        v.setOnClickPendingIntent(R.id.icon, tap);
        m.updateAppWidget(ids, v);
    }
}
