package com.suit.analogclockwithseconds;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;

/** A classic analog clock face with hour, minute and a red second hand that ticks each second. */
public class AnalogClockView extends View {

    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tick = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint second = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hub = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            invalidate();
            long now = System.currentTimeMillis();
            postDelayed(this, 1000 - (now % 1000)); // wake exactly on the next second
        }
    };

    public AnalogClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        boolean dark = (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int fg = dark ? 0xFFEEEEEE : 0xFF212121;
        int red = 0xFFD81B60;

        face.setStyle(Paint.Style.STROKE);
        face.setColor(fg);
        tick.setColor(fg);
        tick.setStrokeCap(Paint.Cap.BUTT);
        hand.setColor(fg);
        hand.setStrokeCap(Paint.Cap.ROUND);
        second.setColor(red);
        second.setStrokeCap(Paint.Cap.ROUND);
        hub.setColor(red);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(tickRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tickRunnable);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float r = Math.min(cx, cy) * 0.92f;

        face.setStrokeWidth(r * 0.035f);
        c.drawCircle(cx, cy, r, face);

        for (int i = 0; i < 60; i++) {
            boolean hourMark = i % 5 == 0;
            tick.setStrokeWidth(r * (hourMark ? 0.035f : 0.012f));
            float outer = r * 0.9f, inner = r * (hourMark ? 0.76f : 0.85f);
            double a = Math.toRadians(i * 6);
            float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
            c.drawLine(cx + outer * sin, cy - outer * cos, cx + inner * sin, cy - inner * cos, tick);
        }

        Calendar now = Calendar.getInstance();
        int h = now.get(Calendar.HOUR), m = now.get(Calendar.MINUTE), s = now.get(Calendar.SECOND);

        drawHand(c, cx, cy, (h + m / 60f) * 30f, r * 0.5f, r * 0.07f, hand);
        drawHand(c, cx, cy, (m + s / 60f) * 6f, r * 0.75f, r * 0.045f, hand);
        drawHand(c, cx, cy, s * 6f, r * 0.82f, r * 0.018f, second);
        c.drawCircle(cx, cy, r * 0.05f, hub);
    }

    private static void drawHand(Canvas c, float cx, float cy, float deg, float len, float width, Paint p) {
        p.setStrokeWidth(width);
        double a = Math.toRadians(deg);
        float sin = (float) Math.sin(a), cos = (float) Math.cos(a);
        float tail = len * 0.15f;
        c.drawLine(cx - tail * sin, cy + tail * cos, cx + len * sin, cy - len * cos, p);
    }
}
