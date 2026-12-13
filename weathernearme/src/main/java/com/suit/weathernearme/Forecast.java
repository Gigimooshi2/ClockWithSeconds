package com.suit.weathernearme;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Reads a MET Norway Locationforecast (compact JSON) into the few numbers the screen shows. */
final class Forecast {

    static final class Point {
        long time;
        double temp, wind, humidity, rain = -1;
        String symbol;      // for the hour (or the 6 hours) after this point
        String symbol6;     // for the 6 hours after this point, when given
    }

    static final class Day {
        long time;          // local midnight
        double min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        String symbol;
        private long bestGap = Long.MAX_VALUE;
    }

    final List<Point> points = new ArrayList<>();

    static Forecast parse(String json) throws Exception {
        Forecast f = new Forecast();
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));
        JSONArray series = new JSONObject(json).getJSONObject("properties").getJSONArray("timeseries");
        for (int i = 0; i < series.length(); i++) {
            JSONObject item = series.getJSONObject(i);
            JSONObject data = item.getJSONObject("data");
            JSONObject now = data.getJSONObject("instant").getJSONObject("details");
            Point p = new Point();
            p.time = iso.parse(item.getString("time")).getTime();
            p.temp = now.optDouble("air_temperature", Double.NaN);
            p.wind = now.optDouble("wind_speed", Double.NaN);
            p.humidity = now.optDouble("relative_humidity", Double.NaN);
            JSONObject h1 = data.optJSONObject("next_1_hours"), h6 = data.optJSONObject("next_6_hours"), h12 = data.optJSONObject("next_12_hours");
            if (h6 != null) p.symbol6 = symbolOf(h6);
            p.symbol = h1 != null ? symbolOf(h1) : p.symbol6 != null ? p.symbol6 : h12 != null ? symbolOf(h12) : null;
            if (h1 != null && h1.optJSONObject("details") != null) p.rain = h1.getJSONObject("details").optDouble("precipitation_amount", -1);
            if (!Double.isNaN(p.temp)) f.points.add(p);
        }
        if (f.points.isEmpty()) throw new Exception("empty forecast");
        return f;
    }

    private static String symbolOf(JSONObject block) {
        JSONObject s = block.optJSONObject("summary");
        return s == null ? null : s.optString("symbol_code", null);
    }

    /** The point that describes "now": the last one that started at or before the given time. */
    Point current(long now) {
        Point best = points.get(0);
        for (Point p : points) if (p.time <= now) best = p; else break;
        return best;
    }

    /** Hourly points from the current hour on. */
    List<Point> hours(long now, int count) {
        List<Point> out = new ArrayList<>();
        Point cur = current(now);
        for (Point p : points) {
            if (p.time < cur.time) continue;
            out.add(p);
            if (out.size() == count) break;
        }
        return out;
    }

    /** Lowest and highest temperature per local day, with the weather around the middle of the day. */
    List<Day> days(long now, int count) {
        List<Day> out = new ArrayList<>();
        Calendar c = Calendar.getInstance();
        for (Point p : points) {
            if (p.time < now - 3_600_000L) continue;
            c.setTimeInMillis(p.time);
            int hour = c.get(Calendar.HOUR_OF_DAY);
            c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
            long midnight = c.getTimeInMillis();
            Day d = out.isEmpty() ? null : out.get(out.size() - 1);
            if (d == null || d.time != midnight) {
                if (out.size() == count) break;
                d = new Day(); d.time = midnight; out.add(d);
            }
            d.min = Math.min(d.min, p.temp); d.max = Math.max(d.max, p.temp);
            String s = p.symbol6 != null ? p.symbol6 : p.symbol;
            long gap = Math.abs(hour - 12);
            if (s != null && gap < d.bestGap) { d.bestGap = gap; d.symbol = s; }
        }
        return out;
    }

    // ------------------------------------------------------------------ weather symbols

    /** Picture for a MET symbol code such as "partlycloudy_day" or "heavyrainshowers_night". */
    static String emoji(String symbol) {
        if (symbol == null) return "";
        boolean night = symbol.endsWith("_night");
        String s = base(symbol);
        if (s.contains("thunder")) return "⛈️";
        if (s.contains("sleet")) return "🌨️";
        if (s.contains("snow")) return "❄️";
        if (s.contains("showers") || s.equals("lightrain")) return "🌦️";
        if (s.contains("rain")) return "🌧️";
        switch (s) {
            case "clearsky": return night ? "🌙" : "☀️";
            case "fair": return night ? "🌙" : "🌤️";
            case "partlycloudy": return "⛅";
            case "fog": return "🌫️";
            default: return "☁️";
        }
    }

    /** Words for a MET symbol code. */
    static int label(String symbol) {
        if (symbol == null) return R.string.c_cloudy;
        String s = base(symbol);
        if (s.contains("thunder")) return R.string.c_thunder;
        if (s.contains("sleet")) return R.string.c_sleet;
        if (s.contains("snow")) return R.string.c_snow;
        if (s.contains("showers")) return R.string.c_showers;
        if (s.startsWith("lightrain")) return R.string.c_lightrain;
        if (s.startsWith("heavyrain")) return R.string.c_heavyrain;
        if (s.contains("rain")) return R.string.c_rain;
        switch (s) {
            case "clearsky": return R.string.c_clear;
            case "fair": return R.string.c_fair;
            case "partlycloudy": return R.string.c_partly;
            case "fog": return R.string.c_fog;
            default: return R.string.c_cloudy;
        }
    }

    private static String base(String symbol) {
        int i = symbol.indexOf('_');
        return i < 0 ? symbol : symbol.substring(0, i);
    }
}
