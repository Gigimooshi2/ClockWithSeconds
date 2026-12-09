package com.suit.juliandatetoday;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;

/** Julian (ordinal) date maths: day of the year, YYDDD formats and the astronomers' Julian Day Number. */
final class Julian {

    private Julian() { }

    static int dayOfYear(Calendar c) { return c.get(Calendar.DAY_OF_YEAR); }

    static int daysInYear(Calendar c) { return c.getActualMaximum(Calendar.DAY_OF_YEAR); }

    /** 26343 for 9 Dec 2026. */
    static String yyddd(Calendar c) {
        return String.format(Locale.US, "%02d%03d", c.get(Calendar.YEAR) % 100, dayOfYear(c));
    }

    /** 2026343 for 9 Dec 2026. */
    static String yyyyddd(Calendar c) {
        return String.format(Locale.US, "%04d%03d", c.get(Calendar.YEAR), dayOfYear(c));
    }

    static String ddd(Calendar c) { return String.format(Locale.US, "%03d", dayOfYear(c)); }

    /** Julian Day Number of the calendar day (the day that starts at noon UT). */
    static long dayNumber(Calendar c) {
        int year = c.get(Calendar.YEAR), month = c.get(Calendar.MONTH) + 1, day = c.get(Calendar.DAY_OF_MONTH);
        int a = (14 - month) / 12;
        long y = year + 4800L - a;
        int m = month + 12 * a - 3;
        return day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045;
    }

    /**
     * Reads a Julian date typed as YYYYDDD, YYDDD, YDDD or DDD and returns that day, or null if it is
     * not a real day. Short forms are read as close to today as possible.
     */
    static Calendar parse(String text, Calendar today) {
        String digits = text.replaceAll("[^0-9]", "");
        int n = digits.length();
        if (n == 0 || n > 7 || n == 6) return null;
        int thisYear = today.get(Calendar.YEAR);
        int year, day;
        try {
            if (n <= 3) {
                year = thisYear;
                day = Integer.parseInt(digits);
            } else {
                day = Integer.parseInt(digits.substring(n - 3));
                int y = Integer.parseInt(digits.substring(0, n - 3));
                if (n == 7) {
                    year = y;
                } else if (n == 5) {            // two-digit year: within 20 years ahead, else last century
                    year = thisYear / 100 * 100 + y;
                    if (year > thisYear + 20) year -= 100;
                } else {                         // one-digit year: this decade, or the last one
                    year = thisYear / 10 * 10 + y;
                    if (year > thisYear + 1) year -= 10;
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
        if (year < 1583 || year > 9999 || day < 1) return null;
        Calendar c = new GregorianCalendar(year, Calendar.JANUARY, 1);
        if (day > c.getActualMaximum(Calendar.DAY_OF_YEAR)) return null;
        c.set(Calendar.DAY_OF_YEAR, day);
        return c;
    }
}
