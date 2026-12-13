package com.suit.weathernearme;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/**
 * Gets the forecast from MET Norway and keeps the last answer on the phone.
 * Follows their terms: identifies the app, never asks again before the answer expires,
 * uses If-Modified-Since, and sends coordinates with two decimals only (about 1 km).
 */
final class Net {

    private static final String UA = "WeatherNearMe/1.1 (com.suit.weathernearme; https://sites.google.com/view/suit-apps)";
    private static final String URL_FMT = "https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=%s&lon=%s";

    static final class Result {
        String json; long fetchedAt; boolean fresh;   // fresh = the server was reached (or the copy has not expired)
    }

    private Net() { }

    static String round(double v) { return String.format(Locale.US, "%.2f", v); }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("weather", Context.MODE_PRIVATE); }

    /** The saved forecast for these coordinates, or null. */
    static Result cached(Context c, double lat, double lon) {
        SharedPreferences p = prefs(c);
        String key = round(lat) + "," + round(lon);
        if (!key.equals(p.getString("key", null)) || p.getString("json", null) == null) return null;
        Result r = new Result();
        r.json = p.getString("json", null); r.fetchedAt = p.getLong("fetchedAt", 0);
        r.fresh = System.currentTimeMillis() < p.getLong("expires", 0);
        return r;
    }

    /** Blocking. Returns the saved copy when it has not expired or when the network fails; null when there is nothing at all. */
    static Result load(Context c, double lat, double lon) {
        Result old = cached(c, lat, lon);
        if (old != null && old.fresh) return old;
        SharedPreferences p = prefs(c);
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(String.format(Locale.US, URL_FMT, round(lat), round(lon))).openConnection();
            conn.setConnectTimeout(12_000); conn.setReadTimeout(15_000);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept", "application/json");
            String modified = old == null ? null : p.getString("modified", null);
            if (modified != null) conn.setRequestProperty("If-Modified-Since", modified);
            int code = conn.getResponseCode();
            long now = System.currentTimeMillis();
            // Never earlier than the server allows, and never more often than every 10 minutes.
            long expires = Math.max(conn.getHeaderFieldDate("Expires", now + 30 * 60_000L), now + 10 * 60_000L);
            if (code == 304 && old != null) {
                p.edit().putLong("expires", expires).apply();
                old.fresh = true;
                return old;
            }
            if (code != 200) {
                // Refused or throttled: wait before trying again.
                if (old != null) p.edit().putLong("expires", now + 10 * 60_000L).apply();
                return old;
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = conn.getInputStream()) {
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            Result r = new Result();
            r.json = out.toString("UTF-8"); r.fetchedAt = now; r.fresh = true;
            Forecast.parse(r.json);   // only keep answers that can be read
            p.edit().putString("key", round(lat) + "," + round(lon)).putString("json", r.json).putLong("fetchedAt", now)
                    .putLong("expires", expires).putString("modified", conn.getHeaderField("Last-Modified")).apply();
            return r;
        } catch (Exception e) {
            return old;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
