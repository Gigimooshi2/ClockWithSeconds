package com.suit.extradim;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;

/** Holds a see-through black layer over the whole screen. Touches pass through it. */
public class DimService extends Service {

    static boolean running;
    private View layer;

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("dim", MODE_PRIVATE); }

    /** Highest darkness in percent. Android 12 and later block touches under layers darker than 80%. */
    static int max() { return Build.VERSION.SDK_INT >= 31 ? 80 : 90; }

    static void apply(Context c) {
        boolean on = prefs(c).getBoolean("on", false) && Settings.canDrawOverlays(c);
        Intent i = new Intent(c, DimService.class);
        try {
            if (on) c.startService(i); else c.stopService(i);
        } catch (Exception ignored) { }   // not allowed to start from the background: stays off until the app is opened
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!prefs(this).getBoolean("on", false) || !Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY; }
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        float alpha = Math.min(max(), Math.max(5, prefs(this).getInt("amount", 50))) / 100f;
        try {
            if (layer == null) {
                layer = new View(this);
                layer.setBackgroundColor(Color.BLACK);
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                                | WindowManager.LayoutParams.FLAG_FULLSCREEN,
                        PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.TOP | Gravity.START;
                lp.alpha = alpha;
                if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                // Big enough to also cover the status bar and the navigation bar.
                android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(dm);
                int side = Math.max(dm.widthPixels, dm.heightPixels) + 400;
                lp.width = side; lp.height = side; lp.x = -200; lp.y = -200;
                wm.addView(layer, lp);
            } else {
                WindowManager.LayoutParams lp = (WindowManager.LayoutParams) layer.getLayoutParams();
                lp.alpha = alpha;
                wm.updateViewLayout(layer, lp);
            }
            running = true;
        } catch (Exception e) {
            layer = null; running = false;
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (layer != null) {
            try { ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(layer); } catch (Exception ignored) { }
        }
        layer = null; running = false;
        super.onDestroy();
    }
}
