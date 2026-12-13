package com.suit.compasswithcoordinates;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/** A compass dial that turns so that N points to north; the marker at the top is the way the phone points. */
public class CompassView extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private float heading;
    private final int ink, soft, accent, face;

    public CompassView(Context c, AttributeSet a) {
        super(c, a);
        TypedValue v = new TypedValue();
        c.getTheme().resolveAttribute(android.R.attr.textColorPrimary, v, true);
        ink = v.resourceId != 0 ? c.getColor(v.resourceId) : v.data;
        c.getTheme().resolveAttribute(android.R.attr.textColorSecondary, v, true);
        soft = v.resourceId != 0 ? c.getColor(v.resourceId) : v.data;
        accent = c.getColor(R.color.colorAccent);
        face = c.getColor(R.color.card);
    }

    void setHeading(float degrees) { heading = degrees; invalidate(); }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = Math.min(MeasureSpec.getSize(wSpec), Math.round(250 * getResources().getDisplayMetrics().density));
        setMeasuredDimension(MeasureSpec.getSize(wSpec), w);
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f, r = Math.min(cx, cy) * 0.86f;
        // fixed marker
        p.setStyle(Paint.Style.FILL); p.setColor(accent);
        path.reset(); path.moveTo(cx, cy - r * 1.02f); path.lineTo(cx - r * 0.07f, cy - r * 1.16f); path.lineTo(cx + r * 0.07f, cy - r * 1.16f); path.close();
        c.drawPath(path, p);

        c.save();
        c.rotate(-heading, cx, cy);
        p.setColor(face); c.drawCircle(cx, cy, r, p);
        p.setStyle(Paint.Style.STROKE); p.setColor(soft); p.setStrokeWidth(r * 0.012f); c.drawCircle(cx, cy, r, p);
        for (int d = 0; d < 360; d += 10) {
            boolean big = d % 30 == 0;
            p.setStrokeWidth(r * (big ? 0.02f : 0.01f)); p.setColor(big ? ink : soft);
            c.save(); c.rotate(d, cx, cy);
            c.drawLine(cx, cy - r, cx, cy - r * (big ? 0.88f : 0.93f), p);
            c.restore();
        }
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setFakeBoldText(true);
        String[] names = {"N", "E", "S", "W"};
        for (int i = 0; i < 4; i++) {
            c.save(); c.rotate(i * 90, cx, cy);
            p.setTextSize(r * 0.22f); p.setColor(i == 0 ? accent : ink);
            c.drawText(names[i], cx, cy - r * 0.62f, p);
            c.restore();
        }
        p.setFakeBoldText(false); p.setTextSize(r * 0.09f); p.setColor(soft);
        for (int d = 30; d < 360; d += 30) {
            if (d % 90 == 0) continue;
            c.save(); c.rotate(d, cx, cy); c.drawText(String.valueOf(d), cx, cy - r * 0.72f, p); c.restore();
        }
        // needle: red half to north
        p.setColor(accent);
        path.reset(); path.moveTo(cx, cy - r * 0.5f); path.lineTo(cx - r * 0.06f, cy); path.lineTo(cx + r * 0.06f, cy); path.close(); c.drawPath(path, p);
        p.setColor(soft);
        path.reset(); path.moveTo(cx, cy + r * 0.5f); path.lineTo(cx - r * 0.06f, cy); path.lineTo(cx + r * 0.06f, cy); path.close(); c.drawPath(path, p);
        p.setColor(ink); c.drawCircle(cx, cy, r * 0.035f, p);
        c.restore();
    }
}
