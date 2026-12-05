package com.suit.stats;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Turns the stored rows into the text the widget and the app show. */
final class Format {

    static String table(List<StatsFetcher.Row> rows) {
        if (rows.isEmpty()) return "No data yet";
        StringBuilder sb = new StringBuilder();
        long sumActive = 0, sumNew = 0;
        for (StatsFetcher.Row r : rows) {
            String name = r.name.length() > 13 ? r.name.substring(0, 13) : r.name;
            sb.append(String.format(Locale.US, "%-13s %5s %5s%n", name,
                    n(r.active), r.newInstalls > 0 ? "+" + r.newInstalls : n(r.newInstalls)));
            if (r.active > 0) sumActive += r.active;
            if (r.newInstalls > 0) sumNew += r.newInstalls;
        }
        sb.append(String.format(Locale.US, "%-13s %5d %5s", "TOTAL", sumActive,
                sumNew > 0 ? "+" + sumNew : "0"));
        return sb.toString();
    }

    static String header() {
        return String.format(Locale.US, "%-13s %5s %5s", "App", "Users", "New");
    }

    static String status(Context c) {
        String err = Store.error(c);
        long t = Store.updatedAt(c);
        String when = t == 0 ? "never" : new SimpleDateFormat("d MMM HH:mm", Locale.US).format(new Date(t));
        String day = latestDay(Store.rows(c));
        String s = "Checked " + when + (day.isEmpty() ? "" : " · data for " + day);
        return err == null ? s : s + "\n⚠ " + err;
    }

    /** One line for the bottom of the widget. */
    static String widgetStatus(Context c) {
        String err = Store.error(c);
        long t = Store.updatedAt(c);
        String when = t == 0 ? "Not checked yet"
                : "Checked " + new SimpleDateFormat("d MMM HH:mm", Locale.US).format(new Date(t));
        return err == null ? when : when + " · last try failed: " + err;
    }

    private static String latestDay(List<StatsFetcher.Row> rows) {
        String best = "";
        for (StatsFetcher.Row r : rows) if (r.date != null && r.date.compareTo(best) > 0) best = r.date;
        return best;
    }

    private static String n(long v) { return v < 0 ? "–" : String.valueOf(v); }

    private Format() { }
}
