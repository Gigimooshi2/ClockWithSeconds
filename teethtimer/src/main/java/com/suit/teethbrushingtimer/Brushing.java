package com.suit.teethbrushingtimer;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Remembers which days the user brushed (morning and evening) and works out the streak. */
final class Brushing {

    private static final String PREFS = "brushing";
    private Brushing() { }

    static String dayKey(Calendar c) {
        return new SimpleDateFormat("yyyyMMdd", Locale.US).format(c.getTime());
    }

    static void record(Context context) {
        Calendar now = Calendar.getInstance();
        String day = dayKey(now);
        boolean morning = now.get(Calendar.HOUR_OF_DAY) < 15;
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Set<String> days = new HashSet<>(p.getStringSet("days", new HashSet<>()));
        days.add(day);
        // keep about a year of history
        if (days.size() > 400) {
            Calendar cut = Calendar.getInstance();
            cut.add(Calendar.DAY_OF_YEAR, -380);
            String cutKey = dayKey(cut);
            for (java.util.Iterator<String> it = days.iterator(); it.hasNext(); ) {
                if (it.next().compareTo(cutKey) < 0) it.remove();
            }
        }
        p.edit().putStringSet("days", days)
                .putBoolean((morning ? "am_" : "pm_") + day, true)
                .putInt("total", p.getInt("total", 0) + 1)
                .apply();
    }

    static boolean morningDone(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("am_" + dayKey(Calendar.getInstance()), false);
    }

    static boolean eveningDone(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean("pm_" + dayKey(Calendar.getInstance()), false);
    }

    /** Days in a row with at least one brushing, counting today (or ending yesterday if not yet today). */
    static int streak(Context context) {
        Set<String> days = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getStringSet("days", new HashSet<>());
        Calendar c = Calendar.getInstance();
        if (!days.contains(dayKey(c))) c.add(Calendar.DAY_OF_YEAR, -1);
        int n = 0;
        while (days.contains(dayKey(c))) {
            n++;
            c.add(Calendar.DAY_OF_YEAR, -1);
        }
        return n;
    }

    static String status(Context context) {
        return context.getString(R.string.today_status,
                morningDone(context) ? "✓" : "–",
                eveningDone(context) ? "✓" : "–",
                streak(context));
    }
}
