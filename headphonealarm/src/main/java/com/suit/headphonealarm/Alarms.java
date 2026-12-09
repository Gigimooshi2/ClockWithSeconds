package com.suit.headphonealarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/** The saved alarms, and handing each one's next ring time to Android. */
final class Alarms {

    static final int SNOOZE_MINUTES = 5;
    static final int MAX = 20;
    static final String EXTRA_ID = "id";

    static final class Alarm {
        int id, hour = 7, minute;
        boolean enabled, repeat;
        long snoozeAt;
    }

    private Alarms() { }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("alarm", Context.MODE_PRIVATE);
    }

    /** All alarms, earliest time of day first. There is always at least one. */
    static List<Alarm> load(Context c) {
        SharedPreferences p = prefs(c);
        List<Alarm> list = new ArrayList<>();
        String json = p.getString("list", null);
        if (json != null) {
            try {
                JSONArray a = new JSONArray(json);
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    Alarm x = new Alarm();
                    x.id = o.getInt("id");
                    x.hour = o.optInt("hour", 7);
                    x.minute = o.optInt("minute", 0);
                    x.enabled = o.optBoolean("enabled", false);
                    x.repeat = o.optBoolean("repeat", false);
                    x.snoozeAt = o.optLong("snoozeAt", 0);
                    list.add(x);
                }
            } catch (JSONException ignored) {
                list.clear();
            }
        }
        if (list.isEmpty()) {
            // First start, or the single alarm kept by version 1.0.
            Alarm x = new Alarm();
            x.id = 1;
            x.hour = p.getInt("hour", 7);
            x.minute = p.getInt("minute", 0);
            x.enabled = p.getBoolean("enabled", false);
            x.repeat = p.getBoolean("repeat", false);
            x.snoozeAt = p.getLong("snoozeAt", 0);
            list.add(x);
        }
        Collections.sort(list, (a, b) -> a.hour != b.hour ? a.hour - b.hour : a.minute != b.minute ? a.minute - b.minute : a.id - b.id);
        return list;
    }

    static void save(Context c, List<Alarm> list) {
        JSONArray a = new JSONArray();
        try {
            for (Alarm x : list) {
                a.put(new JSONObject().put("id", x.id).put("hour", x.hour).put("minute", x.minute)
                        .put("enabled", x.enabled).put("repeat", x.repeat).put("snoozeAt", x.snoozeAt));
            }
        } catch (JSONException ignored) {
        }
        prefs(c).edit().putString("list", a.toString()).apply();
    }

    static Alarm find(List<Alarm> list, int id) {
        for (Alarm x : list) if (x.id == id) return x;
        return null;
    }

    /** A new alarm with an id no other alarm has used. It is not saved yet. */
    static Alarm create(List<Alarm> list) {
        Alarm x = new Alarm();
        for (Alarm o : list) x.id = Math.max(x.id, o.id);
        x.id++;
        return x;
    }

    /** Next time this alarm should ring, or 0 when it is off. */
    static long next(Alarm x, long now) {
        if (x.snoozeAt > now) return x.snoozeAt;
        if (!x.enabled) return 0;
        Calendar t = Calendar.getInstance();
        t.setTimeInMillis(now);
        t.set(Calendar.HOUR_OF_DAY, x.hour);
        t.set(Calendar.MINUTE, x.minute);
        t.set(Calendar.SECOND, 0);
        t.set(Calendar.MILLISECOND, 0);
        if (t.getTimeInMillis() <= now) t.add(Calendar.DAY_OF_YEAR, 1);
        return t.getTimeInMillis();
    }

    /** The earliest ring among all alarms, or 0 when every alarm is off. */
    static long nextTrigger(Context c) {
        long now = System.currentTimeMillis(), best = 0;
        for (Alarm x : load(c)) {
            long at = next(x, now);
            if (at != 0 && (best == 0 || at < best)) best = at;
        }
        return best;
    }

    private static PendingIntent ringIntent(Context c, int id) {
        return PendingIntent.getBroadcast(c, 100 + id,
                new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_RING).putExtra(EXTRA_ID, id),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Sets (or clears) the system alarm of every saved alarm. */
    static void schedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        // The one system alarm version 1.0 used.
        am.cancel(PendingIntent.getBroadcast(c, 1, new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_RING),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        PendingIntent show = PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        long now = System.currentTimeMillis();
        for (Alarm x : load(c)) {
            PendingIntent ring = ringIntent(c, x.id);
            long at = next(x, now);
            if (at == 0) {
                am.cancel(ring);
                continue;
            }
            try {
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                    am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), ring);
                    continue;
                }
            } catch (SecurityException ignored) {
            }
            // Exact alarms were switched off in system settings: the alarm may ring a little late.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, ring);
        }
    }

    /** Clears the system alarm of an alarm that is being deleted. */
    static void cancel(Context c, int id) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(ringIntent(c, id));
    }

    static boolean exactAllowed(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        return Build.VERSION.SDK_INT < 31 || (am != null && am.canScheduleExactAlarms());
    }

    /** Called when a ring ends: a one-time alarm switches itself off, a daily one waits for tomorrow. */
    static void afterRing(Context c, int id, boolean snooze) {
        List<Alarm> list = load(c);
        Alarm x = find(list, id);
        if (x != null) {
            if (snooze) {
                x.snoozeAt = System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L;
            } else {
                x.snoozeAt = 0;
                if (!x.repeat) x.enabled = false;
            }
            save(c, list);
        }
        schedule(c);
    }
}
