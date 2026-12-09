package com.suit.bingocaller;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/** The flashboard: every number in the game, with the called ones lit up. */
public class NumbersView extends View {

    static final int[] COLUMN_COLORS = {0xFF1565C0, 0xFFC62828, 0xFF546E7A, 0xFF2E7D32, 0xFFEF6C00};
    private static final String LETTERS = "BINGO";

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private boolean[] called = new boolean[91];
    private int total = 75, last = 0;
    private final int textColor, dimColor;

    public NumbersView(Context context, AttributeSet attrs) {
        super(context, attrs);
        TypedValue v = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.textColorPrimary, v, true);
        textColor = v.resourceId != 0 ? context.getResources().getColor(v.resourceId, context.getTheme()) : v.data;
        dimColor = (textColor & 0x00FFFFFF) | 0x70000000;
        paint.setTextAlign(Paint.Align.CENTER);
    }

    void set(int total, boolean[] called, int last) {
        this.total = total;
        this.called = called.clone();
        this.last = last;
        invalidate();
    }

    static int colorFor(int total, int number) {
        return total == 75 ? COLUMN_COLORS[(number - 1) / 15] : 0xFF1565C0;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        boolean us = total == 75;
        int cols = us ? 5 : 10, rows = us ? 15 : 9;
        float top = us ? h / 17f : 0;
        float cw = w / cols, ch = (h - top) / rows;
        float size = Math.min(ch * 0.62f, cw * 0.42f);
        if (us) {
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(top * 0.8f);
            for (int c = 0; c < 5; c++) {
                paint.setColor(COLUMN_COLORS[c]);
                canvas.drawText(LETTERS.substring(c, c + 1), cw * (c + 0.5f), top * 0.82f, paint);
            }
        }
        paint.setTextSize(size);
        float baseline = (paint.descent() + paint.ascent()) / 2;
        for (int n = 1; n <= total; n++) {
            int col = us ? (n - 1) / 15 : (n - 1) % 10;
            int row = us ? (n - 1) % 15 : (n - 1) / 10;
            float cx = cw * (col + 0.5f), cy = top + ch * (row + 0.5f);
            if (called[n]) {
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(colorFor(total, n));
                rect.set(cx - cw * 0.44f, cy - ch * 0.44f, cx + cw * 0.44f, cy + ch * 0.44f);
                canvas.drawRoundRect(rect, ch * 0.3f, ch * 0.3f, paint);
                if (n == last) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(ch * 0.1f);
                    paint.setColor(0xFFFFC107);
                    canvas.drawRoundRect(rect, ch * 0.3f, ch * 0.3f, paint);
                    paint.setStyle(Paint.Style.FILL);
                }
                paint.setColor(0xFFFFFFFF);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                paint.setColor(dimColor);
                paint.setTypeface(Typeface.DEFAULT);
            }
            canvas.drawText(String.valueOf(n), cx, cy - baseline, paint);
        }
    }
}
