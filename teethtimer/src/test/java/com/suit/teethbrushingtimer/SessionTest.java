package com.suit.teethbrushingtimer;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SessionTest {

    @Test public void lengths() {
        assertEquals(120_000, Session.totalMs(Session.MODE_TWO, 999));
        assertEquals(180_000, Session.totalMs(Session.MODE_THREE, 999));
        assertEquals(95_000, Session.totalMs(Session.MODE_CUSTOM, 95));
        assertEquals(20_000, Session.totalMs(Session.MODE_CUSTOM, 3));
        assertEquals(1_800_000, Session.totalMs(Session.MODE_CUSTOM, 99_999));
    }

    @Test public void countDownStartsAtTheFullTimeAndEndsAtZero() {
        assertEquals("2:00", Session.shown(120_000, 120_000, false));
        assertEquals("2:00", Session.shown(120_000, 119_001, false));
        assertEquals("1:59", Session.shown(120_000, 119_000, false));
        assertEquals("0:01", Session.shown(120_000, 1, false));
        assertEquals("0:00", Session.shown(120_000, 0, false));
    }

    @Test public void countUpStartsAtZeroAndEndsAtTheFullTime() {
        assertEquals("0:00", Session.shown(120_000, 120_000, true));
        assertEquals("0:00", Session.shown(120_000, 119_001, true));
        assertEquals("0:01", Session.shown(120_000, 119_000, true));
        assertEquals("1:59", Session.shown(120_000, 1, true));
        assertEquals("2:00", Session.shown(120_000, 0, true));
        assertEquals("1:35", Session.shown(95_000, 0, true));
    }

    @Test public void bothDirectionsChangeAtTheSameMoments() {
        long total = 95_000;
        for (long left = total; left >= 0; left -= 37) {
            long down = seconds(Session.shown(total, left, false)), up = seconds(Session.shown(total, left, true));
            assertEquals(95, down + up);
        }
    }

    @Test public void zonesAreEqualQuartersFromTheVeryStart() {
        for (long total : new long[]{120_000, 180_000, 95_000, 20_000, 61_000}) {
            assertEquals(0, Session.zone(total, total));
            assertEquals(0f, Session.zoneProgress(total, total), 0f);
            for (int z = 1; z < 4; z++) {
                long at = total * z / 4;   // elapsed time at which zone z begins
                assertEquals(z - 1, Session.zone(total, total - at + 1));
                assertEquals(z, Session.zone(total, total - at));
                assertEquals(0f, Session.zoneProgress(total, total - at), 0.001f);
            }
            assertEquals(3, Session.zone(total, 0));
            assertEquals(1f, Session.zoneProgress(total, 0), 0.001f);
        }
    }

    private static long seconds(String clock) {
        String[] p = clock.split(":");
        return Long.parseLong(p[0]) * 60 + Long.parseLong(p[1]);
    }
}
