package com.suit.stats;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class StatsWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        render(ctx);
        RefreshJob.schedulePeriodic(ctx);
    }

    @Override
    public void onEnabled(Context ctx) {
        RefreshJob.schedulePeriodic(ctx);
        RefreshJob.runNow(ctx);
    }

    /** Redraw every placed widget from the stored numbers. */
    static void render(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, StatsWidget.class));
        if (ids.length == 0) return;

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget);
        v.setTextViewText(R.id.w_head, Format.header());
        v.setTextViewText(R.id.w_body, Store.key(ctx) == null
                ? "Open SUIT Stats to add the key" : Format.table(Store.rows(ctx)));
        v.setTextViewText(R.id.w_status, Format.status(ctx));

        Intent refresh = new Intent(ctx, RefreshReceiver.class).setAction(RefreshReceiver.ACTION);
        v.setOnClickPendingIntent(R.id.w_refresh, PendingIntent.getBroadcast(ctx, 1, refresh,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        Intent open = new Intent(ctx, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.setOnClickPendingIntent(R.id.w_body, PendingIntent.getActivity(ctx, 2, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        mgr.updateAppWidget(ids, v);
    }
}
