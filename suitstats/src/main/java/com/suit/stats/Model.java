package com.suit.stats;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The numbers the graph draws, worked out from the stored rows: the biggest app on its
 * own, every other app added together, and the last {@link #DAYS} days of each.
 */
final class Model {
    static final int DAYS = 30;

    static final class App {
        String name;
        long users;
    }

    /** False until a refresh has brought day-by-day history. */
    boolean hasHistory;
    String leadName = "";
    /** The other apps, most users first. */
    final List<App> others = new ArrayList<>();

    LocalDate start, end;
    final long[] lead = new long[DAYS];
    final long[] rest = new long[DAYS];
    final long[] leadNew = new long[DAYS];
    final long[] restNew = new long[DAYS];

    long totalNow;
    long newLatest;

    static Model from(List<StatsFetcher.Row> rows) {
        Model m = new Model();
        StatsFetcher.Row top = null;
        String last = null;
        for (StatsFetcher.Row r : rows) {
            if (r.active > 0) m.totalNow += r.active;
            if (top == null || r.active > top.active) top = r;
            if (!r.days.isEmpty() && (last == null || r.days.lastKey().compareTo(last) > 0)) {
                last = r.days.lastKey();
            }
        }
        if (top == null) return m;
        m.leadName = top.name;
        for (StatsFetcher.Row r : rows) {
            if (r == top) continue;
            App a = new App();
            a.name = r.name;
            a.users = Math.max(0, r.active);
            m.others.add(a);
        }
        m.others.sort((a, b) -> a.users != b.users
                ? Long.compare(b.users, a.users) : a.name.compareTo(b.name));
        if (last == null) return m;

        try {
            m.end = LocalDate.parse(last);
        } catch (Exception e) {
            return m;
        }
        m.start = m.end.minusDays(DAYS - 1);
        m.hasHistory = true;
        for (int i = 0; i < DAYS; i++) {
            String day = m.start.plusDays(i).toString();
            for (StatsFetcher.Row r : rows) {
                // Users: the newest figure on or before this day (reports can lag a day).
                Map.Entry<String, long[]> at = r.days.floorEntry(day);
                long users = at == null ? 0 : Math.max(0, at.getValue()[0]);
                long[] exact = r.days.get(day);
                long fresh = exact == null ? 0 : Math.max(0, exact[1]);
                if (r == top) {
                    m.lead[i] = users;
                    m.leadNew[i] = fresh;
                } else {
                    m.rest[i] += users;
                    m.restNew[i] += fresh;
                }
            }
        }
        m.newLatest = m.leadNew[DAYS - 1] + m.restNew[DAYS - 1];
        return m;
    }

    private Model() { }
}
