package com.suit.stats;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.util.List;

public class StatsWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        render(ctx);
        RefreshJob.schedulePeriodic(ctx);
        // Numbers saved by an older version have no day-by-day history yet: fetch it now.
        if (Store.key(ctx) != null && !Model.from(Store.rows(ctx)).hasHistory) {
            RefreshJob.runNow(ctx);
        }
    }

    @Override
    public void onEnabled(Context ctx) {
        RefreshJob.schedulePeriodic(ctx);
        RefreshJob.runNow(ctx);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, Bundle options) {
        render(ctx); // resized: draw the graph again at the new size
    }

    /** Redraw every placed widget from the stored numbers. */
    static void render(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, StatsWidget.class));
        if (ids.length == 0) return;

        List<StatsFetcher.Row> rows = Store.rows(ctx);
        Model model = rows.isEmpty() ? null : Model.from(rows);
        String message = message(ctx, rows);
        String status = Format.widgetStatus(ctx);
        float density = ctx.getResources().getDisplayMetrics().density;
        boolean landscape = ctx.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        for (int id : ids) {
            Bundle o = mgr.getAppWidgetOptions(id);
            int wDp = o.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH
                    : AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
            int hDp = o.getInt(landscape ? AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT
                    : AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            if (wDp <= 0) wDp = 320;
            if (hDp <= 0) hDp = 300;
            wDp = Math.max(180, Math.min(700, wDp));
            hDp = Math.max(110, Math.min(900, hDp));

            // Keep the picture small enough to hand to the launcher.
            float scale = density;
            float pixels = wDp * scale * hDp * scale;
            if (pixels > 1_300_000f) scale *= (float) Math.sqrt(1_300_000f / pixels);
            Bitmap bmp = ChartRenderer.draw(model, message, status,
                    Math.round(wDp * scale), Math.round(hDp * scale), scale);

            RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget);
            v.setImageViewBitmap(R.id.w_chart, bmp);
            v.setContentDescription(R.id.w_chart, describe(model, message));

            Intent refresh = new Intent(ctx, RefreshReceiver.class).setAction(RefreshReceiver.ACTION);
            v.setOnClickPendingIntent(R.id.w_refresh, PendingIntent.getBroadcast(ctx, 1, refresh,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

            Intent open = new Intent(ctx, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            v.setOnClickPendingIntent(R.id.w_chart, PendingIntent.getActivity(ctx, 2, open,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

            mgr.updateAppWidget(id, v);
        }
    }

    /** What to say instead of a graph, or null when there is a graph to draw. */
    static String message(Context ctx, List<StatsFetcher.Row> rows) {
        if (Store.key(ctx) == null) return "Open SUIT Stats to add the key";
        if (rows.isEmpty()) return "No data yet";
        return null;
    }

    /** The graph in words, for screen readers. */
    static String describe(Model m, String message) {
        if (message != null || m == null) return message == null ? "No data yet" : message;
        String s = ChartRenderer.num(m.totalNow) + " users across all SUIT apps";
        return m.hasHistory ? s + ", " + ChartRenderer.num(m.newLatest) + " new on the latest day" : s;
    }
}
