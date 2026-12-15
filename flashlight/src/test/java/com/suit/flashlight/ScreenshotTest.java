package com.suit.flashlight;

import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Looper;
import android.view.View;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowCameraCharacteristics;

import java.io.File;
import java.io.FileOutputStream;

/** Draws the screens to build/shots/*.png, to look at them without a phone. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h800dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ScreenshotTest {

    private static void shot(Activity a, String name) throws Exception {
        shadowOf(Looper.getMainLooper()).idle();
        View v = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File("build/shots");
        dir.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
        }
    }

    @Test
    public void screens() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        CameraCharacteristics ch = ShadowCameraCharacteristics.newCameraCharacteristics();
        ShadowCameraCharacteristics s = Shadow.extract(ch);
        s.set(CameraCharacteristics.FLASH_INFO_AVAILABLE, true);
        s.set(CameraCharacteristics.LENS_FACING, CameraCharacteristics.LENS_FACING_BACK);
        shadowOf((CameraManager) app.getSystemService(Context.CAMERA_SERVICE)).addCamera("0", ch);

        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        shot(a, "1-on");
        a.findViewById(R.id.power).performClick();
        shot(a, "2-off");
        a.findViewById(R.id.strobe).performClick();
        a.findViewById(R.id.power).performClick();
        shot(a, "3-strobe");
        Light.get(app).setActive(false);

        ScreenLightActivity l = Robolectric.buildActivity(ScreenLightActivity.class).setup().get();
        l.findViewById(R.id.warm).performClick();
        shot(l, "4-screen-light");
    }
}
