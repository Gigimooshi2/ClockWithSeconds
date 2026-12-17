package com.suit.teethbrushingtimer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Looper;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.time.Duration;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class TimerTest {

    private static SharedPreferences prefs() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    private static MainActivity open() {
        return Robolectric.buildActivity(MainActivity.class).setup().get();
    }

    private static String text(MainActivity a, int id) {
        return ((TextView) a.findViewById(id)).getText().toString();
    }

    private static void pass(long ms) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    private static int brushings() {
        return RuntimeEnvironment.getApplication().getSharedPreferences("brushing", Context.MODE_PRIVATE).getInt("total", 0);
    }

    /** Runs one whole session of the given length and checks the clock and the cues on the way. */
    private static void runSession(MainActivity a, long totalSec, boolean up) {
        pass(1_000);   // lets the switch finish sliding: under Robolectric its frames move the clock by themselves
        String zero = "0:00", full = Session.clock(totalSec);
        assertEquals("Ready to brush?", text(a, R.id.zone));
        assertEquals(up ? zero : full, text(a, R.id.countdown));
        assertEquals(0, a.zoneCues);

        a.findViewById(R.id.start).performClick();
        pass(1);
        // brushing starts at the press: the first cue is given, the clock is at its start value
        assertEquals(1, a.zoneCues);
        assertEquals("Brush top left", text(a, R.id.zone));
        assertEquals(up ? zero : full, text(a, R.id.countdown));

        long quarter = totalSec * 1000 / 4;
        String[] zones = {"Brush top left", "Brush top right", "Brush bottom right", "Brush bottom left"};
        // the screen is redrawn every 50 ms, so look 100 ms before and after each moment
        pass(99);
        for (int z = 1; z < 4; z++) {
            pass(quarter - 200);
            assertEquals("just before zone " + z, z, a.zoneCues);
            assertEquals(zones[z - 1], text(a, R.id.zone));
            pass(200);
            assertEquals("at zone " + z, z + 1, a.zoneCues);
            assertEquals(zones[z], text(a, R.id.zone));
            long elapsed = z * quarter / 1000;
            assertEquals(Session.clock(up ? elapsed : totalSec - elapsed), text(a, R.id.countdown));
        }
        assertEquals(0, a.endCues);
        pass(quarter - 200);
        assertEquals(0, a.endCues);
        assertEquals(up ? Session.clock(totalSec - 1) : "0:01", text(a, R.id.countdown));
        pass(200);
        assertEquals(1, a.endCues);
        assertEquals(4, a.zoneCues);
        assertEquals(up ? full : zero, text(a, R.id.countdown));
        assertEquals("Brush again", text(a, R.id.start));
    }

    @Test public void twoMinutesCountingDown() {
        MainActivity a = open();
        runSession(a, 120, false);
        assertEquals(1, brushings());
    }

    @Test public void twoMinutesCountingUp() {
        MainActivity a = open();
        ((CompoundButton) a.findViewById(R.id.countUp)).setChecked(true);
        runSession(a, 120, true);
        assertEquals(1, brushings());
    }

    @Test public void customTimeBothWays() {
        MainActivity a = open();
        a.findViewById(R.id.custom).performClick();   // chooses Custom and opens the dialog
        a.setCustomTime(96);
        assertEquals("Custom 1:36", text(a, R.id.custom));
        runSession(a, 96, false);

        a.findViewById(R.id.reset).performClick();
        a.zoneCues = a.endCues = 0;
        ((CompoundButton) a.findViewById(R.id.countUp)).setChecked(true);
        runSession(a, 96, true);
    }

    @Test public void choicesAreRememberedBetweenLaunches() {
        MainActivity a = open();
        ((RadioGroup) a.findViewById(R.id.duration)).check(R.id.custom);
        a.setCustomTime(4 * 60 + 5);
        ((CompoundButton) a.findViewById(R.id.countUp)).setChecked(true);

        MainActivity b = open();
        assertEquals(R.id.custom, ((RadioGroup) b.findViewById(R.id.duration)).getCheckedRadioButtonId());
        assertEquals("Custom 4:05", text(b, R.id.custom));
        assertTrue(((CompoundButton) b.findViewById(R.id.countUp)).isChecked());
        assertEquals("0:00", text(b, R.id.countdown));
        ((CompoundButton) b.findViewById(R.id.countUp)).setChecked(false);
        assertEquals("4:05", text(b, R.id.countdown));

        MainActivity c = open();
        assertFalse(((CompoundButton) c.findViewById(R.id.countUp)).isChecked());
        assertEquals("4:05", text(c, R.id.countdown));
    }

    @Test public void customTimeIsKeptWithinItsLimits() {
        MainActivity a = open();
        ((RadioGroup) a.findViewById(R.id.duration)).check(R.id.custom);
        a.setCustomTime(0);
        assertEquals("Custom 0:20", text(a, R.id.custom));
        assertEquals("0:20", text(a, R.id.countdown));
    }

    @Test public void threeMinutesChosenInAnOlderVersionIsKept() {
        prefs().edit().putBoolean("three", true).commit();
        MainActivity a = open();
        assertEquals(R.id.three, ((RadioGroup) a.findViewById(R.id.duration)).getCheckedRadioButtonId());
        assertEquals("3:00", text(a, R.id.countdown));
    }

    @Test public void pauseAndResumeGiveNoExtraCueAndLoseNoTime() {
        MainActivity a = open();
        a.findViewById(R.id.start).performClick();
        pass(10_000);
        a.findViewById(R.id.start).performClick();   // pause
        assertEquals("Resume", text(a, R.id.start));
        pass(60_000);
        assertEquals("1:50", text(a, R.id.countdown));
        a.findViewById(R.id.start).performClick();   // resume
        pass(19_900);
        assertEquals(1, a.zoneCues);
        assertEquals("1:31", text(a, R.id.countdown));
        pass(200);
        assertEquals(2, a.zoneCues);
    }

    @Test public void theDirectionCanBeSwitchedWhileBrushing() {
        MainActivity a = open();
        a.findViewById(R.id.start).performClick();
        pass(45_100);
        assertEquals("1:15", text(a, R.id.countdown));
        ((CompoundButton) a.findViewById(R.id.countUp)).setChecked(true);
        assertEquals("0:45", text(a, R.id.countdown));
        assertEquals(2, a.zoneCues);
        pass(14_800);
        assertEquals(2, a.zoneCues);
        assertEquals("0:59", text(a, R.id.countdown));
        pass(200);
        assertEquals(3, a.zoneCues);
        assertEquals("1:00", text(a, R.id.countdown));
    }

    @Test public void theWidgetsStartWaitsFirstAndTheWaitIsNotBrushingTime() {
        Intent start = new Intent(RuntimeEnvironment.getApplication(), MainActivity.class).putExtra(MainActivity.EXTRA_START, true);
        MainActivity a = Robolectric.buildActivity(MainActivity.class, start).setup().get();
        pass(100);
        assertEquals("Get ready… 3", text(a, R.id.zone));
        assertEquals("2:00", text(a, R.id.countdown));
        assertEquals("Cancel", text(a, R.id.start));
        pass(2_800);
        assertEquals("Get ready… 1", text(a, R.id.zone));
        assertEquals(0, a.zoneCues);
        pass(150);
        assertEquals(1, a.zoneCues);
        assertEquals("Brush top left", text(a, R.id.zone));
        assertEquals("2:00", text(a, R.id.countdown));
        // the whole two minutes follow the wait
        pass(119_500);
        assertEquals(0, a.endCues);
        assertEquals("0:01", text(a, R.id.countdown));
        pass(600);
        assertEquals(1, a.endCues);
    }

    @Test public void theWaitCanBeCancelled() {
        Intent start = new Intent(RuntimeEnvironment.getApplication(), MainActivity.class).putExtra(MainActivity.EXTRA_START, true);
        MainActivity a = Robolectric.buildActivity(MainActivity.class, start).setup().get();
        pass(1_000);
        a.findViewById(R.id.start).performClick();
        assertEquals("Start", text(a, R.id.start));
        pass(10_000);
        assertEquals(0, a.zoneCues);
        assertEquals("Ready to brush?", text(a, R.id.zone));
        assertEquals("2:00", text(a, R.id.countdown));
    }
}
