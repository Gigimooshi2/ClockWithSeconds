package com.suit.stats;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** App-private storage: the service-account key, the bucket, and the last result. */
final class Store {
    /** Days of history kept per app (the graph shows the last 30). */
    private static final int KEEP_DAYS = 62;
    static final String DEFAULT_BUCKET = "pubsite_prod_rev_14553257416351582005";

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("suit_stats", Context.MODE_PRIVATE);
    }

    static String key(Context c) { return p(c).getString("key", null); }
    static void setKey(Context c, String json) { p(c).edit().putString("key", json).apply(); }

    static String bucket(Context c) { return p(c).getString("bucket", DEFAULT_BUCKET); }
    static void setBucket(Context c, String b) { p(c).edit().putString("bucket", b).apply(); }

    static long updatedAt(Context c) { return p(c).getLong("updated", 0); }
    static String error(Context c) { return p(c).getString("error", null); }

    static void saveRows(Context c, List<StatsFetcher.Row> rows) throws Exception {
        JSONArray a = new JSONArray();
        for (StatsFetcher.Row r : rows) {
            JSONArray h = new JSONArray();
            int skip = Math.max(0, r.days.size() - KEEP_DAYS);
            for (java.util.Map.Entry<String, long[]> d : r.days.entrySet()) {
                if (skip-- > 0) continue;
                h.put(new JSONArray().put(d.getKey()).put(d.getValue()[0]).put(d.getValue()[1]));
            }
            a.put(new JSONObject()
                    .put("pkg", r.pkg).put("name", r.name)
                    .put("date", r.date == null ? "" : r.date)
                    .put("active", r.active).put("new", r.newInstalls).put("total", r.totalUsers)
                    .put("h", h));
        }
        p(c).edit().putString("rows", a.toString())
                .putLong("updated", System.currentTimeMillis())
                .remove("error").apply();
    }

    static void saveError(Context c, String msg) {
        p(c).edit().putString("error", msg).apply();
    }

    static List<StatsFetcher.Row> rows(Context c) {
        List<StatsFetcher.Row> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p(c).getString("rows", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                StatsFetcher.Row r = new StatsFetcher.Row();
                r.pkg = o.optString("pkg");
                r.name = o.optString("name");
                r.date = o.optString("date");
                r.active = o.optLong("active", -1);
                r.newInstalls = o.optLong("new", -1);
                r.totalUsers = o.optLong("total", -1);
                JSONArray h = o.optJSONArray("h");
                if (h != null) {
                    for (int j = 0; j < h.length(); j++) {
                        JSONArray d = h.getJSONArray(j);
                        r.days.put(d.getString(0), new long[] {d.getLong(1), d.getLong(2)});
                    }
                }
                out.add(r);
            }
        } catch (Exception ignored) { }
        return out;
    }

    private Store() { }
}
