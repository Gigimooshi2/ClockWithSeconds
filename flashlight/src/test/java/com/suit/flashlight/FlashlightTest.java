package com.suit.flashlight;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Looper;
import android.view.View;
import android.widget.Switch;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowCameraCharacteristics;
import org.robolectric.shadows.ShadowCameraManager;

import java.lang.reflect.Field;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class FlashlightTest {
    private Context app;
    private ShadowCameraManager cam;

    @Before
    public void setUp() throws Exception {
        app = RuntimeEnvironment.getApplication();
        cam = shadowOf((CameraManager) app.getSystemService(Context.CAMERA_SERVICE));
        Field f = Light.class.getDeclaredField("instance");
        f.setAccessible(true);
        f.set(null, null);
    }

    private void addCamera(boolean flash) {
        CameraCharacteristics ch = ShadowCameraCharacteristics.newCameraCharacteristics();
        ShadowCameraCharacteristics s = Shadow.extract(ch);
        s.set(CameraCharacteristics.FLASH_INFO_AVAILABLE, flash);
        s.set(CameraCharacteristics.LENS_FACING, CameraCharacteristics.LENS_FACING_BACK);
        cam.addCamera("0", ch);
    }

    private void idle() {
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void sosIsThreeShortThreeLongThreeShort() {
        assertArrayEquals(new int[]{
                200, 200, 200, 200, 200, 600,
                600, 200, 600, 200, 600, 600,
                200, 200, 200, 200, 200, 1400}, Pattern.sos(200));
    }

    @Test
    public void strobeHalvesThePeriodAndStaysInRange() {
        assertArrayEquals(new int[]{250, 250}, Pattern.strobe(2));
        assertArrayEquals(new int[]{50, 50}, Pattern.strobe(10));
        assertArrayEquals(new int[]{50, 50}, Pattern.strobe(99));
        assertArrayEquals(new int[]{500, 500}, Pattern.strobe(0));
    }

    @Test
    public void openingTheAppLightsTheTorchAndTheButtonTurnsItOff() {
        addCamera(true);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        idle();
        assertTrue(cam.getTorchMode("0"));
        assertEquals("On", ((TextView) a.findViewById(R.id.status)).getText().toString());
        a.findViewById(R.id.power).performClick();
        idle();
        assertFalse(cam.getTorchMode("0"));
        assertEquals("Off", ((TextView) a.findViewById(R.id.status)).getText().toString());
        a.findViewById(R.id.power).performClick();
        idle();
        assertTrue(cam.getTorchMode("0"));
    }

    @Test
    public void theSwitchStopsTheLightAtOpening() {
        addCamera(true);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        ((Switch) a.findViewById(R.id.auto_on)).setChecked(false);
        a.findViewById(R.id.power).performClick();
        idle();
        assertFalse(cam.getTorchMode("0"));
        MainActivity b = Robolectric.buildActivity(MainActivity.class).setup().get();
        idle();
        assertFalse(cam.getTorchMode("0"));
        assertFalse(((Switch) b.findViewById(R.id.auto_on)).isChecked());
    }

    @Test
    public void aSteadyLightStaysOnAfterLeavingAndABlinkingOneEnds() {
        addCamera(true);
        ActivityController<MainActivity> c = Robolectric.buildActivity(MainActivity.class).setup();
        idle();
        c.pause().stop();
        assertTrue(cam.getTorchMode("0"));
        c.restart().resume();
        MainActivity a = c.get();
        a.findViewById(R.id.sos).performClick();
        assertTrue(Light.get(app).isActive());
        assertEquals("SOS", ((TextView) a.findViewById(R.id.status)).getText().toString());
        c.pause().stop();
        assertFalse(Light.get(app).isActive());
        assertFalse(cam.getTorchMode("0"));
    }

    @Test
    public void strobeShowsItsSpeedAndSteadyHidesIt() {
        addCamera(true);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertEquals(View.GONE, a.findViewById(R.id.speed_row).getVisibility());
        a.findViewById(R.id.strobe).performClick();
        assertEquals(View.VISIBLE, a.findViewById(R.id.speed_row).getVisibility());
        a.findViewById(R.id.steady).performClick();
        idle();
        assertEquals(View.GONE, a.findViewById(R.id.speed_row).getVisibility());
        assertTrue(cam.getTorchMode("0"));
    }

    @Test
    public void aPhoneWithNoFlashGetsTheScreenLight() {
        addCamera(false);
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertFalse(Light.get(app).hasFlash());
        assertEquals(View.VISIBLE, a.findViewById(R.id.hint).getVisibility());
        assertEquals(View.GONE, a.findViewById(R.id.modes).getVisibility());
        a.findViewById(R.id.power).performClick();
        Intent next = shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(ScreenLightActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test
    public void theScreenLightIsFullBrightAndRemembersItsColour() {
        ScreenLightActivity a = Robolectric.buildActivity(ScreenLightActivity.class).setup().get();
        assertEquals(1f, a.getWindow().getAttributes().screenBrightness, 0f);
        a.findViewById(R.id.red).performClick();
        ScreenLightActivity b = Robolectric.buildActivity(ScreenLightActivity.class).setup().get();
        assertTrue(b.findViewById(R.id.red).isActivated());
        assertFalse(b.findViewById(R.id.white).isActivated());
    }

    @Test
    public void theWidgetTapTogglesTheTorch() {
        addCamera(true);
        Intent tap = new Intent(app, ToggleWidget.class).setAction(ToggleWidget.TOGGLE);
        new ToggleWidget().onReceive(app, tap);
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        assertTrue(cam.getTorchMode("0"));
        new ToggleWidget().onReceive(app, tap);
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(1));
        assertFalse(cam.getTorchMode("0"));
    }
}
