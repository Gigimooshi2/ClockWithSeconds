package com.suit.speakertestleftright;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.time.Duration;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ScreenTest {

    private static String text(MainActivity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    private static void drag(MainActivity a, int progress) {
        SeekBar seek = a.findViewById(R.id.freq);
        seek.setProgress(progress);
        shadowOf(seek).getOnSeekBarChangeListener().onProgressChanged(seek, progress, true);
    }

    @Test public void opensAtFourFortyWithBothButtonsLive() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals("Tone: 440 Hz", text(a, R.id.freqLabel));
        assertTrue(a.findViewById(R.id.freqDown).isEnabled());
        assertTrue(a.findViewById(R.id.freqUp).isEnabled());
    }

    @Test public void theSliderNowEndsAtTwentyTwoThousand() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        drag(a, ((SeekBar) a.findViewById(R.id.freq)).getMax());
        assertEquals("Tone: 22000 Hz", text(a, R.id.freqLabel));
        assertFalse(a.findViewById(R.id.freqUp).isEnabled());
        drag(a, 0);
        assertEquals("Tone: 50 Hz", text(a, R.id.freqLabel));
        assertFalse(a.findViewById(R.id.freqDown).isEnabled());
    }

    @Test public void theButtonsStepInHundredsNearTheTop() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        drag(a, 1000);
        View minus = a.findViewById(R.id.freqDown), plus = a.findViewById(R.id.freqUp);
        for (int i = 0; i < 3; i++) minus.performClick();
        assertEquals("Tone: 21700 Hz", text(a, R.id.freqLabel));
        // the slider follows, and following doesn't pull the tone back to one of its own stops
        assertEquals(Tone.toSlider(21700), ((SeekBar) a.findViewById(R.id.freq)).getProgress());
        plus.performClick();
        assertEquals("Tone: 21800 Hz", text(a, R.id.freqLabel));
        for (int i = 0; i < 5; i++) plus.performClick();
        assertEquals("Tone: 22000 Hz", text(a, R.id.freqLabel));
    }

    @Test public void holdingAButtonKeepsItMoving() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        drag(a, 1000);
        View minus = a.findViewById(R.id.freqDown);
        minus.setPressed(true);
        minus.performLongClick();
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1000));
        minus.setPressed(false);
        int held = Integer.parseInt(text(a, R.id.freqLabel).replaceAll("\\D", ""));
        assertTrue("moved well down: " + held, held <= 21000 && held >= 20000);
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(1000));
        assertEquals("stops on release", held, Integer.parseInt(text(a, R.id.freqLabel).replaceAll("\\D", "")));
    }

    /**
     * Robolectric's stand-in for the sound output doesn't play tones that are handed over whole, so what is
     * checked here is the rate chosen and that a refusal is said on the screen instead of crashing the app.
     * The samples themselves are checked in ToneTest.
     */
    @Test public void theRateCanCarryTheTopAndARefusalIsSaid() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertTrue("rate " + a.rate, a.rate >= 44100 && Tone.MAX_HZ < a.rate / 2.0);
        drag(a, 1000);
        a.findViewById(R.id.left).performClick();
        assertEquals("Couldn't play the tone. Try again.", text(a, R.id.status));
        a.findViewById(R.id.sweep).performClick();
        assertEquals("Couldn't play the tone. Try again.", text(a, R.id.status));
    }

    @Test public void theToneSurvivesARebuildOfTheScreen() {
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        drag(c.get(), 1000);
        c.get().findViewById(R.id.freqDown).performClick();
        c.recreate();
        assertEquals("Tone: 21900 Hz", text(c.get(), R.id.freqLabel));
    }
}
