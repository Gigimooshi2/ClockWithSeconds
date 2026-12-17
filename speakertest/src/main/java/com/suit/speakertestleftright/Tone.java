package com.suit.speakertestleftright;

/** The tone's numbers: the range of the slider, the steps of the − and + buttons, and the samples. */
final class Tone {

    static final int MIN_HZ = 50;
    /** Above what almost anyone hears. Kept under half of 44100 so that every output rate can carry it. */
    static final int MAX_HZ = 22000;
    static final int SLIDER_MAX = 1000;

    private Tone() { }

    /** Log scale, so low and high frequencies get equal room on the slider. Whole hertz, exact at both ends. */
    static int fromSlider(int progress) {
        if (progress <= 0) return MIN_HZ;
        if (progress >= SLIDER_MAX) return MAX_HZ;
        return clamp((int) Math.round(MIN_HZ * Math.pow((double) MAX_HZ / MIN_HZ, progress / (double) SLIDER_MAX)));
    }

    static int toSlider(int hz) {
        double p = SLIDER_MAX * Math.log((double) clamp(hz) / MIN_HZ) / Math.log((double) MAX_HZ / MIN_HZ);
        return Math.max(0, Math.min(SLIDER_MAX, (int) Math.round(p)));
    }

    /** The − and + buttons move in round steps: 10 Hz below 1000 Hz, 100 Hz from there up. */
    static int stepSize(int hz) {
        return hz < 1000 ? 10 : 100;
    }

    /** The next round value above (direction +1) or below (−1) the given one, kept inside the range. */
    static int step(int hz, int direction) {
        if (direction > 0) {
            int s = stepSize(hz);
            return clamp((hz / s + 1) * s);
        }
        int s = stepSize(hz - 1);
        return clamp(((hz - 1) / s) * s);
    }

    static int clamp(int hz) {
        return Math.max(MIN_HZ, Math.min(MAX_HZ, hz));
    }

    /**
     * The rate to make the samples at: 48000, which leaves the most room above the top of the range and is what
     * nearly every phone plays at, so nothing is resampled on the way out; 44100 on the phones that play at that.
     * Higher rates are not followed: the whole tone is handed over at once and would grow too large.
     */
    static int sampleRate(int deviceRate) {
        return deviceRate == 44100 ? 44100 : 48000;
    }

    /** A sine tone with the given left and right gains, with short fades so that it doesn't click. */
    static short[] steady(int rate, double hz, double leftGain, double rightGain, double seconds) {
        int frames = (int) (rate * seconds);
        short[] pcm = new short[frames * 2];
        int fade = rate / 50;
        for (int i = 0; i < frames; i++) {
            double s = sample(rate, hz, i, frames, fade);
            pcm[2 * i] = (short) (s * leftGain);
            pcm[2 * i + 1] = (short) (s * rightGain);
        }
        return pcm;
    }

    /** The tone panned smoothly from left to right and back. */
    static short[] sweep(int rate, double hz, double seconds) {
        int frames = (int) (rate * seconds);
        short[] pcm = new short[frames * 2];
        int fade = rate / 50;
        for (int i = 0; i < frames; i++) {
            double pan = (1 - Math.cos(2 * Math.PI * i / frames)) / 2; // 0 = left, 1 = right, back to left
            double s = sample(rate, hz, i, frames, fade);
            pcm[2 * i] = (short) (s * Math.cos(pan * Math.PI / 2));
            pcm[2 * i + 1] = (short) (s * Math.sin(pan * Math.PI / 2));
        }
        return pcm;
    }

    private static double sample(int rate, double hz, int i, int frames, int fade) {
        double env = Math.min(1, Math.min(i, frames - 1 - i) / (double) fade);
        return Math.sin(2 * Math.PI * hz * i / rate) * env * 0.8 * Short.MAX_VALUE;
    }
}
