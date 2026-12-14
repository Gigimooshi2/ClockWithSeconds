package com.suit.speakertestleftright;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ToneTest {

    @Test public void sliderEndsAreExact() {
        assertEquals(50, Tone.fromSlider(0));
        assertEquals(22000, Tone.fromSlider(Tone.SLIDER_MAX));
    }

    @Test public void sliderRisesAndComesBack() {
        int last = 0;
        for (int p = 0; p <= Tone.SLIDER_MAX; p++) {
            int hz = Tone.fromSlider(p);
            assertTrue("rises at " + p, hz >= last);
            assertEquals(p, Tone.toSlider(hz), 3); // whole hertz are coarser than the stops at the low end
            last = hz;
        }
        assertEquals(Tone.SLIDER_MAX, Tone.toSlider(22000));
        assertEquals(0, Tone.toSlider(50));
    }

    @Test public void stepsAreRoundAndStopAtTheEnds() {
        assertEquals(450, Tone.step(440, 1));
        assertEquals(430, Tone.step(440, -1));
        assertEquals(440, Tone.step(437, 1));
        assertEquals(1000, Tone.step(990, 1));
        assertEquals(1100, Tone.step(1000, 1));
        assertEquals(990, Tone.step(1000, -1));
        assertEquals(15100, Tone.step(15000, 1));
        assertEquals(21800, Tone.step(21874, -1));
        assertEquals(22000, Tone.step(21950, 1));
        assertEquals(22000, Tone.step(22000, 1));
        assertEquals(21900, Tone.step(22000, -1));
        assertEquals(50, Tone.step(50, -1));
        assertEquals(60, Tone.step(50, 1));
    }

    @Test public void everyValueFromFifteenThousandUpCanBeReachedInHundreds() {
        int hz = 15000, taps = 0;
        while (hz < Tone.MAX_HZ) { hz = Tone.step(hz, 1); taps++; }
        assertEquals(70, taps);
    }

    @Test public void theRateCanAlwaysCarryTheTop() {
        assertEquals(48000, Tone.sampleRate(48000));
        assertEquals(44100, Tone.sampleRate(44100));
        assertEquals(48000, Tone.sampleRate(96000));
        assertEquals(48000, Tone.sampleRate(0));
        assertEquals(48000, Tone.sampleRate(16000));
        for (int rate : new int[] {44100, 48000}) assertTrue(Tone.MAX_HZ < rate / 2.0);
    }

    /** The samples really hold the tone asked for, right up to the top: no folding back to a lower pitch. */
    @Test public void theSamplesHoldTheToneAskedFor() {
        for (int rate : new int[] {44100, 48000}) {
            for (int hz : new int[] {440, 15000, 20000, 22000}) {
                short[] pcm = Tone.steady(rate, hz, 1, 1, 1.5);
                double best = -1; int bestHz = 0;
                for (int f = 100; f < rate / 2; f += 100) {
                    double power = power(pcm, rate, f);
                    if (power > best) { best = power; bestHz = f; }
                }
                // 440 lies between the 100 Hz stops of this search
                assertEquals(rate + " Hz rate, " + hz + " Hz tone", hz, bestHz, hz == 440 ? 60 : 0);
            }
        }
    }

    @Test public void oneSideIsSilentWhenTheOtherPlays() {
        short[] left = Tone.steady(48000, 22000, 1, 0, 0.5);
        long l = 0, r = 0;
        for (int i = 0; i < left.length; i += 2) { l += Math.abs(left[i]); r += Math.abs(left[i + 1]); }
        assertTrue(l > 0);
        assertEquals(0, r);
    }

    @Test public void theToneStartsAndEndsQuiet() {
        short[] pcm = Tone.sweep(44100, 22000, 4);
        assertEquals(44100 * 4 * 2, pcm.length);
        assertEquals(0, pcm[0]);
        assertTrue(Math.abs(pcm[pcm.length - 2]) < 400 && Math.abs(pcm[pcm.length - 1]) < 400);
    }

    /** Strength of one frequency in the left channel (Goertzel). */
    private static double power(short[] pcm, int rate, double hz) {
        double w = 2 * Math.PI * hz / rate, c = 2 * Math.cos(w), s1 = 0, s2 = 0;
        for (int i = 0; i < pcm.length; i += 2) {
            double s0 = pcm[i] + c * s1 - s2;
            s2 = s1; s1 = s0;
        }
        return s1 * s1 + s2 * s2 - c * s1 * s2;
    }
}
