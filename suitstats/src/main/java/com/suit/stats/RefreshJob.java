package com.suit.stats;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

import java.util.List;

/** Fetches fresh numbers in the background and redraws the widget. */
public class RefreshJob extends JobService {
    private static final int PERIODIC_ID = 100;
    private static final int NOW_ID = 101;
    private static final long EVERY = 3L * 60 * 60 * 1000; // every 3 hours

    static void schedulePeriodic(Context ctx) {
        JobScheduler js = ctx.getSystemService(JobScheduler.class);
        if (js.getPendingJob(PERIODIC_ID) != null) return;
        js.schedule(new JobInfo.Builder(PERIODIC_ID, new ComponentName(ctx, RefreshJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(EVERY)
                .setPersisted(true)
                .build());
    }

    static void runNow(Context ctx) {
        JobScheduler js = ctx.getSystemService(JobScheduler.class);
        js.schedule(new JobInfo.Builder(NOW_ID, new ComponentName(ctx, RefreshJob.class))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setOverrideDeadline(5000)
                .build());
    }

    /** Synchronous fetch + save; returns null on success or an error message. */
    static String refresh(Context ctx) {
        String key = Store.key(ctx);
        if (key == null) return "No key yet";
        try {
            List<StatsFetcher.Row> rows = new StatsFetcher(key, Store.bucket(ctx)).fetch();
            Store.saveRows(ctx, rows);
            return null;
        } catch (StatsFetcher.ApiException e) {
            String msg = e.code == 403
                    ? "No access yet (Play can take up to 24h to grant a new account)"
                    : e.getMessage();
            Store.saveError(ctx, msg);
            return msg;
        } catch (Exception e) {
            String msg = e.getClass().getSimpleName() + ": " + e.getMessage();
            Store.saveError(ctx, msg);
            return msg;
        } finally {
            StatsWidget.render(ctx);
        }
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        new Thread(() -> {
            refresh(getApplicationContext());
            jobFinished(params, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
