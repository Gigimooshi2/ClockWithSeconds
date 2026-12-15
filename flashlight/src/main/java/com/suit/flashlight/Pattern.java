package com.suit.flashlight;

/** Blink timings in milliseconds: on, off, on, off… repeated from the start. */
final class Pattern {

    /** · · ·  — — —  · · ·  in Morse: a dot is one unit, a dash three, a word gap seven. */
    static int[] sos(int unit) {
        int[] units = {
                1, 1, 1, 1, 1, 3,
                3, 1, 3, 1, 3, 3,
                1, 1, 1, 1, 1, 7};
        int[] ms = new int[units.length];
        for (int i = 0; i < units.length; i++) ms[i] = units[i] * unit;
        return ms;
    }

    /** Equal on and off, {@code hz} flashes a second (1 to 10). */
    static int[] strobe(int hz) {
        int h = Math.max(1, Math.min(10, hz));
        int half = 500 / h;
        return new int[]{half, half};
    }

    private Pattern() { }
}
