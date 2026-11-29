package com.suit.daysbetweendates;

import java.util.Calendar;
import java.util.TimeZone;

/** Calendar-day arithmetic done in UTC so that daylight-saving changes never shift a day. */
final class Days {

    private Days() { }

    static final TimeZone UTC = TimeZone.getTimeZone("UTC");

    static Calendar utc(int y, int m, int d) {
        Calendar c = Calendar.getInstance(UTC);
        c.clear();
        c.set(y, m, d);
        return c;
    }

    static Calendar utcOf(Calendar local) {
        return utc(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));
    }

    static long dayNumber(Calendar utcDate) {
        long ms = utcDate.getTimeInMillis();
        // floor division (Math.floorDiv needs Android 7)
        return ms >= 0 ? ms / 86_400_000L : -((-ms + 86_399_999L) / 86_400_000L);
    }

    static long between(Calendar a, Calendar b) {
        return dayNumber(b) - dayNumber(a);
    }

    /** {years, months, days} from the earlier date to the later one. */
    static int[] ymd(Calendar a, Calendar b) {
        Calendar from = between(a, b) >= 0 ? a : b;
        Calendar to = from == a ? b : a;
        int years = 0;
        while (true) {
            Calendar t = (Calendar) from.clone();
            t.add(Calendar.YEAR, years + 1);
            if (between(t, to) < 0) break;
            years++;
        }
        Calendar afterYears = (Calendar) from.clone();
        afterYears.add(Calendar.YEAR, years);
        int months = 0;
        while (true) {
            Calendar t = (Calendar) from.clone();
            t.add(Calendar.YEAR, years);
            t.add(Calendar.MONTH, months + 1);
            if (between(t, to) < 0) break;
            months++;
        }
        Calendar afterMonths = (Calendar) from.clone();
        afterMonths.add(Calendar.YEAR, years);
        afterMonths.add(Calendar.MONTH, months);
        return new int[]{years, months, (int) between(afterMonths, to)};
    }

    /** Monday-to-Friday days from the earlier date up to (not including) the later one. */
    static long businessDays(Calendar a, Calendar b) {
        long start = Math.min(dayNumber(a), dayNumber(b));
        long end = Math.max(dayNumber(a), dayNumber(b));
        long total = end - start;
        long full = total / 7 * 5;
        // day 0 (1 Jan 1970) was a Thursday
        for (long d = start + total / 7 * 7; d < end; d++) {
            int dow = (int) (((d + 4) % 7 + 7) % 7); // 0 = Sunday
            if (dow != 0 && dow != 6) full++;
        }
        return full;
    }
}
