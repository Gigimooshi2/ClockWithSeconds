package com.suit.stats;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Draws the widget with made-up numbers at several sizes, over a loud background, and
 * saves each as a PNG in build/chart-preview so the layout can be checked by eye.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, manifest = Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ChartPreviewTest {
    private static final float DENSITY = 3f;

    @Test
    public void modelAddsUpTheDays() {
        Model m = Model.from(today());
        assertTrue(m.hasHistory);
        assertEquals("Clock w/ Secs", m.leadName);
        assertEquals(Model.DAYS, m.lead.length);
        assertEquals(3695, m.lead[Model.DAYS - 1]);
        long rest = 0;
        for (Model.App a : m.others) rest += a.users;
        assertEquals(rest, m.rest[Model.DAYS - 1]);
        assertEquals(3695 + rest, m.totalNow);
        assertEquals(LocalDate.parse("2026-12-03"), m.end);
    }

    @Test
    public void drawPreviews() throws Exception {
        Model now = Model.from(today());
        Model later = Model.from(later());
        String status = "Checked 5 Dec 17:02";
        save("now-320x250", now, null, status, 320, 250);
        save("now-340x300", now, null, status, 340, 300);
        save("now-360x380", now, null, status, 360, 380);
        save("now-360x470", now, null, status, 360, 470);
        save("now-250x180", now, null, status, 250, 180);
        save("later-340x300", later, null, status, 340, 300);
        save("later-360x470", later, null,
                "Checked 5 Dec 17:02 · last try failed: No access yet (Play can take up to 24h)", 360, 470);
        save("nokey-320x250", null, "Open SUIT Stats to add the key", "Not checked yet", 320, 250);
    }

    private static void save(String name, Model m, String message, String status, int wDp, int hDp)
            throws Exception {
        int w = Math.round(wDp * DENSITY), h = Math.round(hDp * DENSITY);
        Bitmap chart = ChartRenderer.draw(m, message, status, w, h, DENSITY);
        assertEquals(w, chart.getWidth());

        // A busy "wallpaper", the widget's panel, then the chart on top.
        int margin = Math.round(12 * DENSITY);
        Bitmap out = Bitmap.createBitmap(w + 2 * margin, h + 2 * margin, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Random rnd = new Random(7);
        int[] loud = {0xFFE91E63, 0xFFFFEB3B, 0xFF00BCD4, 0xFFFFFFFF, 0xFF4CAF50, 0xFFFF9800, 0xFF3F51B5};
        c.drawColor(0xFF87CEEB);
        for (int i = 0; i < 260; i++) {
            p.setColor(loud[rnd.nextInt(loud.length)]);
            float x = rnd.nextFloat() * out.getWidth(), y = rnd.nextFloat() * out.getHeight();
            c.drawCircle(x, y, (8 + rnd.nextFloat() * 40) * DENSITY / 2, p);
        }
        p.setColor(ChartRenderer.SURFACE);
        float r = 20 * DENSITY;
        c.drawRoundRect(new RectF(margin, margin, margin + w, margin + h), r, r, p);
        c.drawBitmap(chart, margin, margin, null);

        File dir = new File("build/chart-preview");
        dir.mkdirs();
        try (FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"))) {
            out.compress(Bitmap.CompressFormat.PNG, 100, fos);
        }
    }

    // ---- made-up numbers ----

    /** Roughly today: one app with thousands of users, the new ones just starting. */
    private static List<StatsFetcher.Row> today() {
        List<StatsFetcher.Row> rows = new ArrayList<>();
        LocalDate end = LocalDate.parse("2026-12-03");
        Random rnd = new Random(3);
        StatsFetcher.Row clock = row("Clock w/ Secs");
        long[] clockNew = new long[45], clockUsers = new long[45];
        long sum = 0;
        for (int i = 0; i < 45; i++) {
            clockNew[i] = 3 + rnd.nextInt(7);
            sum += clockNew[i] - (2 + rnd.nextInt(5));
            clockUsers[i] = sum;
        }
        clockNew[44] = 7;
        for (int i = 0; i < 45; i++) {
            put(clock, end.minusDays(44 - i), 3695 - clockUsers[44] + clockUsers[i], clockNew[i]);
        }
        rows.add(clock);
        String[] names = {"World Clock", "Military Time", "Speaker Test", "Days Between", "Unix Time",
                "Teeth Timer", "Calculator", "WiFi QR", "Copy Text", "Stopwatch", "Starcatcherv3",
                "SimpleFlashLi"};
        int[] age = {3, 3, 12, 11, 11, 10, 10, 8, 8, 2, 40, 40};
        int[] reach = {5, 3, 4, 2, 2, 1, 1, 1, 0, 1, 2, 1};
        for (int n = 0; n < names.length; n++) {
            StatsFetcher.Row r = row(names[n]);
            long u = age[n] >= 40 ? reach[n] : 0;
            for (int i = Math.min(age[n], 44); i >= 0; i--) {
                long fresh = 0;
                if (u < reach[n] && rnd.nextInt(Math.max(1, age[n] / Math.max(1, reach[n]))) == 0) {
                    u++;
                    fresh = 1;
                }
                if (i == 0) { fresh += reach[n] - u; u = reach[n]; }
                put(r, end.minusDays(i), u, fresh);
            }
            rows.add(r);
        }
        return rows;
    }

    /** A few months on: the smaller apps have grown and have longer names to fit. */
    private static List<StatsFetcher.Row> later() {
        List<StatsFetcher.Row> rows = new ArrayList<>();
        LocalDate end = LocalDate.parse("2027-03-14");
        Random rnd = new Random(11);
        StatsFetcher.Row clock = row("Clock w/ Secs");
        long users = 12180;
        for (int i = 44; i >= 0; i--) {
            long fresh = 60 + rnd.nextInt(60);
            users += fresh - (50 + rnd.nextInt(60));
            put(clock, end.minusDays(i), users, fresh);
        }
        rows.add(clock);
        String[] names = {"Widevine Checker", "Tola Gram Converter", "Camera2 API Level Checker",
                "Pooja Bell", "Headphone Alarm", "Julian Date", "Cribbage Board", "Chovihar Time",
                "World Clock", "Military Time", "Speaker Test", "Days Between", "Unix Time",
                "Teeth Timer", "Calculator", "WiFi QR", "Copy Text", "Stopwatch"};
        for (int n = 0; n < names.length; n++) {
            StatsFetcher.Row r = row(names[n]);
            double u = 2600.0 / (n + 2) * (0.5 + rnd.nextDouble() * 0.3);
            for (int i = 44; i >= 0; i--) {
                long fresh = Math.round(u * (0.02 + rnd.nextDouble() * 0.03));
                u += fresh * 0.6;
                put(r, end.minusDays(i), Math.round(u), fresh);
            }
            rows.add(r);
        }
        return rows;
    }

    private static StatsFetcher.Row row(String name) {
        StatsFetcher.Row r = new StatsFetcher.Row();
        r.name = name;
        r.pkg = "test." + name;
        return r;
    }

    private static void put(StatsFetcher.Row r, LocalDate day, long users, long fresh) {
        r.days.put(day.toString(), new long[] {users, fresh});
        r.date = day.toString();
        r.active = users;
        r.newInstalls = fresh;
    }
}
