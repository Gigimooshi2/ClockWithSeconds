package com.suit.headphonealarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** The one alarm this app keeps: its settings, and handing the next ring time to Android. */
final class Alarms {

    static final int SNOOZE_MINUTES = 5;

    private Alarms() { }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("alarm", Context.MODE_PRIVATE);
    }

    /** Next time the alarm should ring, or 0 when it is off. */
    static long nextTrigger(Context c) {
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis();
        long snooze = p.getLong("snoozeAt", 0);
        if (snooze > now) return snooze;
        if (!p.getBoolean("enabled", false)) return 0;
        Calendar t = Calendar.getInstance();
        t.set(Calendar.HOUR_OF_DAY, p.getInt("hour", 7));
        t.set(Calendar.MINUTE, p.getInt("minute", 0));
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= now) t.add(Calendar.DAY_OF_YEAR, 1);
        return t.getTimeInMillis();
    }

    /** Sets (or clears) the system alarm to match the saved settings. */
    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent ring = PendingIntent.getBroadcast(c, 1, new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_RING),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long at = nextTrigger(c);
        if (at == 0) {
            am.cancel(ring);
            return;
        }
        PendingIntent show = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), ring);
                return;
            }
        } catch (SecurityException ignored) {
        }
        // Exact alarms were switched off in system settings: the alarm may ring a little late.
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring);
    }

    static boolean exactAllowed(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms());
    }

    /** Called when a ring ends: a one-time alarm switches itself off, a daily one waits for tomorrow. */
    static void afterRing(Context c, boolean snooze) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor e = p.edit();
        if (snooze) {
            e.putLong("snoozeAt", System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L);
        } else {
            e.putLong("snoozeAt", 0);
            if (!p.getBoolean("repeat", false)) e.putBoolean("enabled", false);
        }
        e.apply();
        schedule(c);
    }
}
