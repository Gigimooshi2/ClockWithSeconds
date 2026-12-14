package com.suit.teethbrushingtimer;

import java.util.Locale;

/** The arithmetic of one brushing session: its length, what the clock shows, and which zone is being brushed. */
final class Session {

    static final int MODE_TWO = 0, MODE_THREE = 1, MODE_CUSTOM = 2;
    static final int CUSTOM_MIN_SEC = 20, CUSTOM_MAX_SEC = 30 * 60, CUSTOM_DEFAULT_SEC = 150;
    static final int ZONES = 4;

    private Session() { }

    static int clampCustom(int seconds) {
        return Math.max(CUSTOM_MIN_SEC, Math.min(CUSTOM_MAX_SEC, seconds));
    }

    static long totalMs(int mode, int customSec) {
        if (mode == MODE_THREE) return 180_000;
        if (mode == MODE_CUSTOM) return clampCustom(customSec) * 1000L;
        return 120_000;
    }

    static String clock(long seconds) {
        return String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60);
    }

    /**
     * What the big clock reads. Counting down it starts at the full time and reaches 0:00 at the end;
     * counting up it starts at 0:00 and reaches the full time at the end. Both change at the same moments.
     */
    static String shown(long totalMs, long remainingMs, boolean countUp) {
        long left = (remainingMs + 999) / 1000;
        return clock(countUp ? (totalMs + 999) / 1000 - left : left);
    }

    /** The zone (0-3) being brushed when this much time is left. The first zone starts at the very start. */
    static int zone(long totalMs, long remainingMs) {
        long elapsed = totalMs - remainingMs;
        return (int) Math.max(0, Math.min(ZONES - 1, elapsed * ZONES / totalMs));
    }

    /** How far through its zone the brushing is, 0 at the zone's first moment and up to 1 at its end. */
    static float zoneProgress(long totalMs, long remainingMs) {
        long elapsed = totalMs - remainingMs;
        int zone = zone(totalMs, remainingMs);
        float zoneMs = totalMs / (float) ZONES;
        return Math.max(0f, Math.min(1f, (elapsed - zone * zoneMs) / zoneMs));
    }
}
