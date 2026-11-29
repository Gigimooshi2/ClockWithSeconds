package com.suit.teethbrushingtimer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Draws the upper and lower teeth as two arches split into four zones
 * (top left, top right, bottom right, bottom left). The zone being brushed fills up as time passes.
 */
public class MouthView extends View {

    private static final int GREY = 0xFFB0BEC5, DONE = 0xFF43A047;
    private final Paint arch = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gap = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF upper = new RectF(), lower = new RectF();
    private int current = -1;
    private float progress = 0;
    private int accent = 0xFFE91E63;

    // start angle and sweep of each zone, in the order they are brushed
    private static final float[][] ZONES = {{182, 86}, {272, 86}, {2, 86}, {92, 86}};

    public MouthView(Context c, AttributeSet a) {
        super(c, a);
        arch.setStyle(Paint.Style.STROKE);
        arch.setStrokeCap(Paint.Cap.ROUND);
        gap.setStyle(Paint.Style.STROKE);
        gap.setColor(Color.WHITE);
    }

    void setAccent(int color) { accent = color; invalidate(); }

    /** @param zone the zone being brushed (0-3), -1 when idle, 4 when finished */
    void setState(int zone, float zoneProgress) {
        current = zone;
        progress = zoneProgress;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, (int) (width * 0.8f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float stroke = w * 0.12f;
        arch.setStrokeWidth(stroke);
        gap.setStrokeWidth(w * 0.008f);
        float cx = w / 2, rx = w * 0.36f, ry = h * 0.36f;
        float split = h * 0.06f;
        upper.set(cx - rx, h / 2 - split - ry, cx + rx, h / 2 - split + ry);
        lower.set(cx - rx, h / 2 + split - ry, cx + rx, h / 2 + split + ry);

        for (int z = 0; z < 4; z++) {
            RectF oval = z < 2 ? upper : lower;
            float start = ZONES[z][0], sweep = ZONES[z][1];
            arch.setColor(z < current ? DONE : GREY);
            canvas.drawArc(oval, start, sweep, false, arch);
            if (z == current) {
                arch.setColor(accent);
                canvas.drawArc(oval, start, Math.max(1, sweep * progress), false, arch);
            }
            // thin lines between teeth
            for (float a = start + 12; a < start + sweep - 4; a += 14) {
                double r = Math.toRadians(a);
                float ox = oval.centerX() + (float) Math.cos(r) * rx, oy = oval.centerY() + (float) Math.sin(r) * ry;
                float dx = (float) Math.cos(r) * stroke / 2, dy = (float) Math.sin(r) * stroke / 2;
                canvas.drawLine(ox - dx, oy - dy * ry / rx, ox + dx, oy + dy * ry / rx, gap);
            }
        }
    }
}
