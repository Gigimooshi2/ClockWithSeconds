package com.suit.moonphasetoday;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Draws the moon lit to match a phase fraction (0 = new, 0.5 = full), as seen from the northern hemisphere. */
public class MoonView extends View {

    private float phase = 0f;

    public MoonView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setPhase(float phase) {
        this.phase = phase;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        drawMoon(c, getWidth(), getHeight(), phase);
    }

    /** Draws the moon for a phase fraction into any canvas (also used by the home-screen widget). */
    static void drawMoon(Canvas c, int width, int height, float phase) {
        Paint dark = new Paint(Paint.ANTI_ALIAS_FLAG);
        dark.setColor(Color.rgb(55, 60, 78));
        Paint lit = new Paint(Paint.ANTI_ALIAS_FLAG);
        lit.setColor(Color.rgb(245, 240, 215));
        float cx = width / 2f, cy = height / 2f;
        float r = Math.min(cx, cy) * 0.9f;
        c.drawCircle(cx, cy, r, dark);

        double angle = 2 * Math.PI * phase;
        float rx = (float) Math.abs(Math.cos(angle)) * r;
        boolean waxing = phase < 0.5f;
        boolean crescent = (1 - Math.cos(angle)) / 2 < 0.5;

        RectF circle = new RectF(cx - r, cy - r, cx + r, cy + r);
        RectF ellipse = new RectF(cx - rx, cy - r, cx + rx, cy + r);
        Path path = new Path();
        path.moveTo(cx, cy - r);
        // Lit half of the disc: right side while waxing, left side while waning.
        path.arcTo(circle, -90, waxing ? 180 : -180);
        // Terminator back to the top: bulges toward the lit side for a crescent, away from it for a gibbous moon.
        boolean bulgeRight = waxing == crescent;
        path.arcTo(ellipse, 90, bulgeRight ? -180 : 180);
        path.close();
        c.drawPath(path, lit);
    }
}
