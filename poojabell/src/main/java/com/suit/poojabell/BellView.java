package com.suit.poojabell;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Draws a brass bell that swings from its top when it is rung. */
public class BellView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path();
    private final Path shine = new Path();
    private ValueAnimator swing;
    private float angle;        // degrees, positive swings to the right
    private float glow;         // 1 right after a strike, fading to 0
    private boolean temple;     // the hanging temple bell is wider and hangs from a ring
    private int direction = 1;

    public BellView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    void setTemple(boolean temple) {
        this.temple = temple;
        invalidate();
    }

    /** Starts a swing that dies away, alternating sides on each strike. */
    void ring() {
        if (swing != null) swing.cancel();
        direction = -direction;
        final float size = temple ? 9f : 14f;
        final float seconds = temple ? 2.4f : 1.3f;
        swing = ValueAnimator.ofFloat(0f, 1f);
        swing.setDuration((long) (seconds * 1000));
        swing.setInterpolator(new LinearInterpolator());
        swing.addUpdateListener(a -> {
            float t = (float) a.getAnimatedValue();
            angle = direction * size * (float) (Math.exp(-3.2 * t) * Math.sin(t * seconds * 2 * Math.PI * 2.2));
            glow = (float) Math.exp(-5 * t);
            if (t >= 1f) {
                angle = 0;
                glow = 0;
            }
            invalidate();
        });
        swing.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (swing != null) swing.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        // Warm backdrop, brighter behind the bell.
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(w / 2, h * 0.45f, Math.max(w, h) * 0.75f,
                new int[] {0xFFE65100, 0xFFBF360C, 0xFF7F0000}, new float[] {0f, 0.5f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, paint);
        paint.setShader(null);

        // One unit is the bell's height; everything below is drawn in those units.
        float unit = Math.min(w / (temple ? 1.35f : 1.2f), h / 1.32f);
        float px = w / 2, py = (h - unit * 1.1f) / 2;

        if (glow > 0.01f) {
            paint.setColor(0xFFFFE082);
            paint.setAlpha((int) (70 * glow));
            c.drawCircle(px, py + unit * 0.62f, unit * (0.62f + 0.25f * (1 - glow)), paint);
            paint.setAlpha(255);
        }

        c.save();
        c.rotate(angle, px, py);
        c.translate(px, py);
        c.scale(unit, unit);

        float half = temple ? 0.52f : 0.44f;      // half-width at the mouth
        float top = temple ? 0.16f : 0.30f;       // where the body starts under the handle or ring
        // Handle (hand bell) or hanging ring (temple bell).
        paint.setShader(new LinearGradient(-0.08f, 0, 0.08f, 0,
                new int[] {0xFF8D6E00, 0xFFFFD54F, 0xFF8D6E00}, null, Shader.TileMode.CLAMP));
        if (temple) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(0.035f);
            c.drawCircle(0, 0.07f, 0.07f, paint);
            paint.setStyle(Paint.Style.FILL);
        } else {
            c.drawRoundRect(new RectF(-0.05f, 0.02f, 0.05f, top + 0.02f), 0.04f, 0.04f, paint);
            c.drawCircle(0, 0.03f, 0.075f, paint);
            c.drawRoundRect(new RectF(-0.09f, top - 0.05f, 0.09f, top + 0.01f), 0.03f, 0.03f, paint);
        }

        // Clapper, hanging a little behind the swing.
        paint.setShader(null);
        paint.setColor(0xFF6D4C00);
        c.drawCircle(-angle * 0.004f, 1.03f, 0.06f, paint);

        // Body: a dome that flares out to the mouth.
        body.rewind();
        body.moveTo(-0.09f, top);
        body.cubicTo(-half * 0.72f, top + 0.02f, -half * 0.74f, 0.52f, -half * 0.80f, 0.72f);
        body.cubicTo(-half * 0.84f, 0.84f, -half * 0.96f, 0.90f, -half, 0.94f);
        body.lineTo(half, 0.94f);
        body.cubicTo(half * 0.96f, 0.90f, half * 0.84f, 0.84f, half * 0.80f, 0.72f);
        body.cubicTo(half * 0.74f, 0.52f, half * 0.72f, top + 0.02f, 0.09f, top);
        body.close();
        paint.setShader(new LinearGradient(-half, 0, half, 0,
                new int[] {0xFF9A6B00, 0xFFFFC107, 0xFFFFE9A0, 0xFFFFC107, 0xFF8D6200},
                new float[] {0f, 0.28f, 0.42f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(body, paint);

        // Rim.
        paint.setShader(new LinearGradient(-half, 0, half, 0,
                new int[] {0xFF7A5400, 0xFFE0A800, 0xFF7A5400}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(-half - 0.03f, 0.915f, half + 0.03f, 0.985f), 0.035f, 0.035f, paint);

        // Two engraved bands and a streak of light.
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(0.012f);
        paint.setColor(0x66855A00);
        c.drawLine(-half * 0.80f, 0.74f, half * 0.80f, 0.74f, paint);
        c.drawLine(-half * 0.77f, 0.60f, half * 0.77f, 0.60f, paint);
        paint.setStyle(Paint.Style.FILL);
        shine.rewind();
        shine.moveTo(-half * 0.50f, top + 0.12f);
        shine.cubicTo(-half * 0.62f, 0.50f, -half * 0.62f, 0.66f, -half * 0.66f, 0.84f);
        shine.lineTo(-half * 0.54f, 0.84f);
        shine.cubicTo(-half * 0.50f, 0.66f, -half * 0.48f, 0.50f, -half * 0.36f, top + 0.12f);
        shine.close();
        paint.setColor(0x55FFFFFF);
        c.drawPath(shine, paint);

        c.restore();
    }
}
