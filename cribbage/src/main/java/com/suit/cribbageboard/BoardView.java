package com.suit.cribbageboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** Draws the pegboard: one lane per player, 30 holes to a row in groups of five, two pegs each. */
public class BoardView extends View {

    static final int[] COLORS = {0xFFD32F2F, 0xFF2E7D32, 0xFF1565C0};
    private static final int COLS = 30;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int players = 2, target = 121;
    private int[] front = new int[3], back = new int[3];

    public BoardView(Context context, AttributeSet attrs) { super(context, attrs); }

    void set(int players, int target, int[] front, int[] back) {
        boolean resize = players != this.players || target != this.target;
        this.players = players;
        this.target = target;
        this.front = front.clone();
        this.back = back.clone();
        if (resize) requestLayout();
        invalidate();
    }

    private int rowsPerPlayer() { return (target - 1) / COLS; }

    private float cell(float width) { return (width - 2 * pad(width)) / (COLS + 2 + 5 * 0.6f); }

    private float pad(float width) { return width * 0.025f; }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        float w = MeasureSpec.getSize(widthSpec);
        float c = cell(w);
        float h = 2 * pad(w) + players * rowsPerPlayer() * c * 1.35f + (players - 1) * c * 0.8f;
        setMeasuredDimension((int) w, (int) Math.ceil(h));
    }

    /** Centre of a hole: 0 is the start, 1..target-1 the track, target the finish hole. */
    private void holeXY(int player, int hole, float[] out) {
        float w = getWidth(), c = cell(w), p = pad(w);
        int rows = rowsPerPlayer();
        float top = p + player * (rows * c * 1.35f + c * 0.8f) + c * 0.675f;
        float left = p + c * 1.5f;
        if (hole <= 0) {
            out[0] = p + c * 0.5f;
            out[1] = top;
            return;
        }
        if (hole >= target) {
            out[0] = p + c * 0.5f;
            out[1] = top + (rows - 1) * c * 1.35f;
            return;
        }
        int row = (hole - 1) / COLS, col = (hole - 1) % COLS;
        if (row % 2 == 1) col = COLS - 1 - col;
        out[0] = left + col * c + (col / 5) * c * 0.6f;
        out[1] = top + row * c * 1.35f;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), c = cell(w), p = pad(w);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFC8A06A);
        rect.set(0, 0, w, h);
        canvas.drawRoundRect(rect, c * 0.8f, c * 0.8f, paint);
        int rows = rowsPerPlayer();
        float[] xy = new float[2];
        for (int pl = 0; pl < players; pl++) {
            // lane tint
            float laneTop = p + pl * (rows * c * 1.35f + c * 0.8f);
            paint.setColor((COLORS[pl] & 0x00FFFFFF) | 0x26000000);
            rect.set(p * 0.4f, laneTop, w - p * 0.4f, laneTop + rows * c * 1.35f);
            canvas.drawRoundRect(rect, c * 0.5f, c * 0.5f, paint);
            // holes
            paint.setColor(0xFF5D4037);
            for (int hole = 0; hole <= target; hole++) {
                holeXY(pl, hole, xy);
                float r = (hole == 0 || hole == target) ? c * 0.30f : c * 0.22f;
                canvas.drawCircle(xy[0], xy[1], r, paint);
            }
            // finish hole gets a ring in the player's colour
            holeXY(pl, target, xy);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(c * 0.12f);
            paint.setColor(COLORS[pl]);
            canvas.drawCircle(xy[0], xy[1], c * 0.42f, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        for (int pl = 0; pl < players; pl++) {
            drawPeg(canvas, pl, back[pl], c, false, front[pl] == back[pl]);
            drawPeg(canvas, pl, front[pl], c, true, false);
        }
    }

    private void drawPeg(Canvas canvas, int player, int hole, float c, boolean lead, boolean shifted) {
        float[] xy = new float[2];
        holeXY(player, hole, xy);
        float x = xy[0], y = xy[1];
        if (shifted) y += c * 0.55f;                 // both pegs in the start hole: show them side by side
        if (lead && front[player] == back[player]) y -= c * 0.1f;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(x, y, c * 0.46f, paint);
        paint.setColor(lead ? COLORS[player] : (COLORS[player] & 0x00FFFFFF) | 0xB0000000);
        canvas.drawCircle(x, y, c * 0.37f, paint);
        if (lead) {
            paint.setColor(0x66FFFFFF);
            canvas.drawCircle(x - c * 0.1f, y - c * 0.1f, c * 0.12f, paint);
        }
    }
}
