package com.suit.stats;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Draws the widget as one picture: a headline number, users over the last 30 days
 * (biggest app and all the others, each on its own scale), new users per day, and a
 * bar per smaller app when the widget is tall enough.
 *
 * Everything is drawn on a solid dark panel so it stays readable over any wallpaper.
 */
final class ChartRenderer {
    // Dark panel and inks. The two series colours are checked for colour-blind
    // separation and for contrast against this panel.
    static final int SURFACE = 0xFF202124;
    private static final int INK = 0xFFEFEFEF;
    private static final int INK2 = 0xFFA9ABB0;
    private static final int GRID = 0xFF3D3F44;
    private static final int LEAD = 0xFF338CED;   // blue: the biggest app
    private static final int REST = 0xFFE76624;   // orange: every other app

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.US);

    private final Canvas c;
    private final float d;          // pixels per dp
    private final float w, h;       // in dp
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    private ChartRenderer(Canvas c, float density, float wDp, float hDp) {
        this.c = c;
        this.d = density;
        this.w = wDp;
        this.h = hDp;
    }

    /**
     * @param m       the numbers, or null when there is nothing to draw yet
     * @param message shown instead of the graph when not null (no key, no data)
     * @param status  the small "checked at" line at the bottom
     */
    static Bitmap draw(Model m, String message, String status, int wPx, int hPx, float density) {
        Bitmap bmp = Bitmap.createBitmap(Math.max(1, wPx), Math.max(1, hPx), Bitmap.Config.ARGB_8888);
        new ChartRenderer(new Canvas(bmp), density, wPx / density, hPx / density)
                .render(m, message, status);
        return bmp;
    }

    private void render(Model m, String message, String status) {
        final float pad = 14;

        // ---- header: label, headline number, refresh arrow ----
        text("Users, all SUIT apps", pad, pad + 10, 11, INK2, false, Paint.Align.LEFT);
        refreshIcon(w - pad - 10, pad + 10);
        float heroBase = pad + 40;
        if (m != null && message == null) {
            String total = num(m.totalNow);
            text(total, pad, heroBase, 26, INK, true, Paint.Align.LEFT);
            if (m.hasHistory) {
                float x = pad + measure(total, 26, true) + 8;
                text("+" + num(m.newLatest) + " new on " + m.end.format(DAY), x, heroBase, 12, INK2,
                        false, Paint.Align.LEFT);
            }
        }

        // ---- status line ----
        float bottom = h - pad;
        if (status != null && !status.isEmpty()) {
            text(fit(status, w - 2 * pad, 10, false), pad, bottom, 10, INK2, false, Paint.Align.LEFT);
            bottom -= 16;
        }

        float top = heroBase + 12;
        if (message != null || m == null) {
            text(fit(message == null ? "No data yet" : message, w - 2 * pad, 13, false),
                    pad, top + 22, 13, INK, false, Paint.Align.LEFT);
            return;
        }
        if (!m.hasHistory) {
            text("Getting the last 30 days…", pad, top + 22, 13, INK, false, Paint.Align.LEFT);
            return;
        }

        // ---- how much fits ----
        final float title = 16, gap = 8, axis = 14;
        float avail = bottom - top;
        boolean showRest = !m.others.isEmpty() && avail >= 2 * title + gap + axis + 56;
        boolean showNew = avail >= (showRest ? 3 : 2) * title + (showRest ? 2 : 1) * gap + axis + 76;
        int charts = 1 + (showRest ? 1 : 0) + (showNew ? 1 : 0);
        float fixed = charts * title + (charts - 1) * gap + axis;
        float plots = avail - fixed;
        float want = 44 + (showRest ? 44 : 0) + (showNew ? 38 : 0);

        // A bar per smaller app, when there is room left over for at least two.
        final float rowH = 15, listHead = 26;
        int listRows = 0;
        if (showRest && showNew && plots - want >= listHead + 2 * rowH) {
            listRows = Math.min(m.others.size(), (int) ((plots - want - listHead) / rowH));
            plots -= listHead + listRows * rowH;
        }
        float k = Math.max(0.4f, Math.min(2f, plots / want));
        float hLead = 44 * k, hRest = 44 * k, hNew = 38 * k;

        // ---- scales ----
        long[] leadB = bounds(m.lead, false);
        long[] restB = bounds(m.rest, true);
        long[] sum = new long[Model.DAYS];
        for (int i = 0; i < Model.DAYS; i++) sum[i] = m.leadNew[i] + m.restNew[i];
        long[] newB = bounds(sum, true);

        // Gutters sized to the labels they hold.
        float left = pad + 6 + max(measure(num(leadB[1]), 10, false),
                measure(num(leadB[0]), 10, false),
                showRest ? measure(num(restB[1]), 10, false) : 0,
                showNew ? measure(num(newB[1]), 10, false) : 0);
        float right = w - pad - 8 - max(measure(num(m.lead[Model.DAYS - 1]), 12, true),
                showRest ? measure(num(m.rest[Model.DAYS - 1]), 12, true) : 0,
                showNew ? measure("+" + num(m.newLatest), 12, true) : 0);
        float slot = (right - left) / Model.DAYS;

        float y = top;

        // ---- users: the biggest app ----
        legend(m.leadName, LEAD, left, y + 11, right - left);
        y += title;
        frame(left, right, y, hLead, leadB);
        line(m.lead, leadB, left, slot, y, hLead, LEAD, false, right);
        y += hLead + gap;

        // ---- users: all the other apps together ----
        if (showRest) {
            String name = m.others.size() == 1 ? m.others.get(0).name
                    : "Other " + m.others.size() + " apps";
            legend(name, REST, left, y + 11, right - left);
            y += title;
            frame(left, right, y, hRest, restB);
            line(m.rest, restB, left, slot, y, hRest, REST, true, right);
            y += hRest + gap;
        }

        // ---- new users per day, stacked in the same two colours ----
        if (showNew) {
            text("New per day", left, y + 11, 11, INK2, false, Paint.Align.LEFT);
            y += title;
            frame(left, right, y, hNew, newB);
            bars(m, newB, left, slot, y, hNew, right);
            y += hNew;
        } else {
            y -= gap;
        }

        // ---- dates under the last chart ----
        text(m.start.format(DAY), left, y + 12, 10, INK2, false, Paint.Align.LEFT);
        text(m.end.format(DAY), right, y + 12, 10, INK2, false, Paint.Align.RIGHT);
        y += axis;

        // ---- one bar per smaller app ----
        if (listRows > 0) {
            y += 10;
            text("Other apps now", pad, y + 11, 11, INK2, false, Paint.Align.LEFT);
            y += 16;
            appBars(m, listRows, pad, y, rowH);
        }
    }

    // ---------------------------------------------------------------- pieces

    /** A coloured dot and the series name: the legend entry for one small chart. */
    private void legend(String name, int color, float x, float base, float room) {
        dot(x + 4, base - 4, 4, color);
        text(fit(name, room - 14, 11, false), x + 14, base, 11, INK, false, Paint.Align.LEFT);
    }

    /** Hairlines at the top and bottom of a plot with the value each one stands for. */
    private void frame(float left, float right, float y, float height, long[] b) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, d * 0.5f));
        p.setColor(GRID);
        c.drawLine(left * d, y * d, right * d, y * d, p);
        c.drawLine(left * d, (y + height) * d, right * d, (y + height) * d, p);
        text(num(b[1]), left - 6, y + 4, 10, INK2, false, Paint.Align.RIGHT);
        text(num(b[0]), left - 6, y + height + 3, 10, INK2, false, Paint.Align.RIGHT);
    }

    private void line(long[] v, long[] b, float left, float slot, float y, float height,
                      int color, boolean wash, float right) {
        Path path = new Path();
        float lastX = 0, lastY = 0;
        for (int i = 0; i < v.length; i++) {
            float px = (left + (i + 0.5f) * slot) * d;
            float py = (y + height - height * (v[i] - b[0]) / (float) (b[1] - b[0])) * d;
            if (i == 0) path.moveTo(px, py); else path.lineTo(px, py);
            lastX = px;
            lastY = py;
        }
        if (wash) {
            // A light wash under the line; only where the scale starts at zero.
            Path area = new Path(path);
            area.lineTo(lastX, (y + height) * d);
            area.lineTo((left + 0.5f * slot) * d, (y + height) * d);
            area.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor((color & 0x00FFFFFF) | 0x26000000);
            c.drawPath(area, p);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(color);
        c.drawPath(path, p);

        // End dot with a ring in the panel colour, and the latest value beside it.
        dot(lastX / d, lastY / d, 6, SURFACE);
        dot(lastX / d, lastY / d, 4, color);
        float base = Math.max(y + 9, Math.min(y + height + 3, lastY / d + 4));
        text(num(v[v.length - 1]), w - 14, base, 12, INK, true, Paint.Align.RIGHT);
    }

    private void bars(Model m, long[] b, float left, float slot, float y, float height, float right) {
        float bw = Math.max(2, Math.min(24, slot - 2));
        float unit = height / (float) b[1];
        float r = Math.min(4, bw / 2);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < Model.DAYS; i++) {
            float x0 = left + (i + 0.5f) * slot - bw / 2;
            float a = m.leadNew[i] * unit;
            float o = m.restNew[i] * unit;
            float base = y + height;
            boolean both = a > 0 && o > 0;
            if (a > 0) column(x0, base - a, bw, a, LEAD, both ? 0 : r);
            // A sliver of panel colour keeps the two segments apart.
            float sep = both ? Math.min(2, Math.max(1, o / 2)) : 0;
            if (o > 0) column(x0, base - a - o, bw, Math.max(1, o - sep), REST, r);
        }
        long latest = m.newLatest;
        float tip = y + height - latest * unit;
        float base = Math.max(y + 9, Math.min(y + height + 3, tip + 4));
        text("+" + num(latest), w - 14, base, 12, INK, true, Paint.Align.RIGHT);
    }

    /** A column with a rounded top and a square foot. */
    private void column(float x, float y, float width, float height, int color, float r) {
        r = Math.min(r, height);
        Path path = new Path();
        float[] radii = {r * d, r * d, r * d, r * d, 0, 0, 0, 0};
        path.addRoundRect(new RectF(x * d, y * d, (x + width) * d, (y + height) * d), radii,
                Path.Direction.CW);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawPath(path, p);
    }

    private void appBars(Model m, int rows, float pad, float y, float rowH) {
        boolean folded = rows < m.others.size();
        int shown = folded ? rows - 1 : rows;
        long max = 1;
        float nameW = 0, valueW = 0;
        for (int i = 0; i < shown; i++) {
            Model.App a = m.others.get(i);
            max = Math.max(max, a.users);
            nameW = Math.max(nameW, measure(a.name, 11, false));
            valueW = Math.max(valueW, measure(num(a.users), 11, false));
        }
        nameW = Math.min(nameW, (w - 2 * pad) * 0.42f);
        float x0 = pad + nameW + 8;
        float room = w - pad - valueW - 6 - x0;
        for (int i = 0; i < shown; i++) {
            Model.App a = m.others.get(i);
            float base = y + i * rowH + 11;
            text(fit(a.name, nameW, 11, false), pad, base, 11, INK, false, Paint.Align.LEFT);
            float len = room * a.users / (float) max;
            if (a.users > 0) {
                len = Math.max(len, 3);
                Path path = new Path();
                float rr = Math.min(4, len) * d;
                path.addRoundRect(new RectF(x0 * d, (base - 8) * d, (x0 + len) * d, base * d),
                        new float[] {0, 0, rr, rr, rr, rr, 0, 0}, Path.Direction.CW);
                p.setStyle(Paint.Style.FILL);
                p.setColor(REST);
                c.drawPath(path, p);
            } else {
                len = 0;
            }
            text(num(a.users), x0 + len + 6, base, 11, INK, false, Paint.Align.LEFT);
        }
        if (folded) {
            long sum = 0;
            for (int i = shown; i < m.others.size(); i++) sum += m.others.get(i).users;
            text((m.others.size() - shown) + " more apps: " + num(sum) + " users", pad,
                    y + shown * rowH + 11, 11, INK2, false, Paint.Align.LEFT);
        }
    }

    /** The round arrow in the top corner; tapping that corner refreshes. */
    private void refreshIcon(float cx, float cy) {
        float r = 7;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f * d);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(INK);
        c.drawArc(new RectF((cx - r) * d, (cy - r) * d, (cx + r) * d, (cy + r) * d), 20, 290, false, p);
        double end = Math.toRadians(310);
        float ex = cx + r * (float) Math.cos(end), ey = cy + r * (float) Math.sin(end);
        float tx = -(float) Math.sin(end), ty = (float) Math.cos(end);   // direction of travel
        float nx = (float) Math.cos(end), ny = (float) Math.sin(end);    // outwards
        Path head = new Path();
        head.moveTo((ex + tx * 4.5f) * d, (ey + ty * 4.5f) * d);
        head.lineTo((ex + nx * 3.5f) * d, (ey + ny * 3.5f) * d);
        head.lineTo((ex - nx * 3.5f) * d, (ey - ny * 3.5f) * d);
        head.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(head, p);
    }

    // ---------------------------------------------------------------- basics

    private void dot(float x, float y, float r, int color) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawCircle(x * d, y * d, r * d, p);
    }

    private void font(float size, boolean bold) {
        p.setTextSize(size * d);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
    }

    private void text(String s, float x, float base, float size, int color, boolean bold,
                      Paint.Align align) {
        font(size, bold);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        p.setTextAlign(align);
        c.drawText(s, x * d, base * d, p);
    }

    private float measure(String s, float size, boolean bold) {
        font(size, bold);
        return p.measureText(s) / d;
    }

    /** Shortens text with an ellipsis so it never runs past its room. */
    private String fit(String s, float room, float size, boolean bold) {
        if (measure(s, size, bold) <= room) return s;
        String t = s;
        while (t.length() > 1 && measure(t + "…", size, bold) > room) {
            t = t.substring(0, t.length() - 1);
        }
        return t.trim() + "…";
    }

    private static float max(float... v) {
        float m = 0;
        for (float x : v) m = Math.max(m, x);
        return m;
    }

    static String num(long v) {
        return String.format(Locale.US, "%,d", v);
    }

    /**
     * Round numbers just outside the data. Counts that start at zero keep zero as the
     * floor; the big app's line gets a floor near its lowest value so its movement shows,
     * and both ends are printed beside the chart.
     */
    static long[] bounds(long[] v, boolean fromZero) {
        long lo = Long.MAX_VALUE, hi = Long.MIN_VALUE;
        for (long x : v) {
            lo = Math.min(lo, x);
            hi = Math.max(hi, x);
        }
        if (fromZero) {
            long step = niceStep(Math.max(hi, 4));
            return new long[] {0, Math.max(step, ((hi + step - 1) / step) * step)};
        }
        long step = niceStep(Math.max(hi - lo, 2));
        long a = Math.max(0, (lo / step) * step);
        long b = ((hi + step - 1) / step) * step;
        if (b <= a) b = a + step;
        return new long[] {a, b};
    }

    /** 1, 2, 5, 10, 20, 50 … chosen so the range is one to four steps. */
    private static long niceStep(long range) {
        long step = 1;
        while (true) {
            for (long mul : new long[] {1, 2, 5}) {
                if (range <= 4 * step * mul) return step * mul;
            }
            step *= 10;
        }
    }
}
