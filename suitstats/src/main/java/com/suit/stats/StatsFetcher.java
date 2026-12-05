package com.suit.stats;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads Google Play's install reports (the "stats/installs" CSVs Play writes to the
 * developer's Cloud Storage bucket) using a read-only service account.
 */
final class StatsFetcher {

    static final String SCOPE = "https://www.googleapis.com/auth/devstorage.read_only";

    /** One app's latest numbers. */
    static final class Row {
        String pkg;
        String name;
        String date;        // last day in the report, yyyy-MM-dd
        long active = -1;   // Active Device Installs (phones that have it now)
        long newInstalls = -1; // Daily Device Installs on that day
        long totalUsers = -1;  // Total User Installs (ever)
        /** Day by day, oldest first: yyyy-MM-dd -> {Active Device Installs, Daily Device Installs}. */
        final TreeMap<String, long[]> days = new TreeMap<>();
    }

    private final String keyJson;
    private final String bucket;

    StatsFetcher(String keyJson, String bucket) {
        this.keyJson = keyJson;
        this.bucket = bucket;
    }

    List<Row> fetch() throws Exception {
        String token = accessToken();

        // 1. List every monthly installs "overview" report in the bucket.
        Map<String, String> latestFile = new TreeMap<>();      // pkg -> newest file
        Map<String, String> previousFile = new HashMap<>();    // pkg -> the month before
        String pageToken = null;
        do {
            String url = "https://storage.googleapis.com/storage/v1/b/" + enc(bucket)
                    + "/o?prefix=" + enc("stats/installs/installs_")
                    + "&fields=" + enc("items(name),nextPageToken")
                    + (pageToken != null ? "&pageToken=" + enc(pageToken) : "");
            JSONObject page = new JSONObject(new String(get(url, token), StandardCharsets.UTF_8));
            JSONArray items = page.optJSONArray("items");
            if (items != null) {
                for (int i = 0; i < items.length(); i++) {
                    String name = items.getJSONObject(i).getString("name");
                    if (!name.endsWith("_overview.csv")) continue;
                    // stats/installs/installs_<pkg>_<yyyyMM>_overview.csv
                    String base = name.substring("stats/installs/installs_".length(),
                            name.length() - "_overview.csv".length());
                    int us = base.lastIndexOf('_');
                    if (us <= 0) continue;
                    String pkg = base.substring(0, us);
                    if (isExcluded(pkg)) continue;
                    String cur = latestFile.get(pkg);
                    if (cur == null || name.compareTo(cur) > 0) {
                        if (cur != null) previousFile.put(pkg, cur);
                        latestFile.put(pkg, name);
                    } else {
                        String prev = previousFile.get(pkg);
                        if (prev == null || name.compareTo(prev) > 0) previousFile.put(pkg, name);
                    }
                }
            }
            pageToken = page.optString("nextPageToken", null);
            if (pageToken != null && pageToken.isEmpty()) pageToken = null;
        } while (pageToken != null);

        // 2. Read every day of each app's newest report, plus the month before so the
        //    graph always has about a month behind it.
        List<Row> rows = new ArrayList<>();
        for (Map.Entry<String, String> e : latestFile.entrySet()) {
            Row r = new Row();
            r.pkg = e.getKey();
            r.name = Names.forPackage(e.getKey());
            String prev = previousFile.get(e.getKey());
            if (prev != null) readDays(prev, token, r);
            readDays(e.getValue(), token, r);
            rows.add(r);
        }
        rows.sort((a, b) -> Long.compare(b.active, a.active));
        return rows;
    }

    static boolean isExcluded(String pkg) {
        return false; // show every app in the account, Clock with Seconds included
    }

    /** Adds every day in one monthly report to the row; the newest day becomes its headline numbers. */
    private void readDays(String objectName, String token, Row r) throws Exception {
        String url = "https://storage.googleapis.com/download/storage/v1/b/" + enc(bucket)
                + "/o/" + enc(objectName) + "?alt=media";
        String csv = decode(get(url, token));
        String[] lines = csv.split("\r?\n");
        if (lines.length < 2) return;
        String[] head = splitCsv(lines[0]);
        int iDate = col(head, "Date");
        int iActive = col(head, "Active Device Installs");
        int iDaily = col(head, "Daily Device Installs");
        int iTotal = col(head, "Total User Installs");
        if (iDate < 0) return;
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].trim().isEmpty()) continue;
            String[] f = splitCsv(lines[i]);
            if (iDate >= f.length) continue;
            String d = f[iDate];
            if (!d.matches("\\d{4}-\\d{2}-\\d{2}")) continue;
            r.days.put(d, new long[] {num(f, iActive), num(f, iDaily)});
            if (r.date == null || d.compareTo(r.date) >= 0) {
                r.date = d;
                r.active = num(f, iActive);
                r.newInstalls = num(f, iDaily);
                r.totalUsers = num(f, iTotal);
            }
        }
    }

    // ---- Google OAuth for a service account (JWT bearer grant) ----

    private String accessToken() throws Exception {
        JSONObject key = new JSONObject(keyJson);
        String email = key.getString("client_email");
        String pem = key.getString("private_key");
        String tokenUri = key.optString("token_uri", "https://oauth2.googleapis.com/token");

        long now = System.currentTimeMillis() / 1000;
        JSONObject header = new JSONObject().put("alg", "RS256").put("typ", "JWT");
        JSONObject claims = new JSONObject()
                .put("iss", email)
                .put("scope", SCOPE)
                .put("aud", tokenUri)
                .put("iat", now)
                .put("exp", now + 3600);
        String unsigned = b64(header.toString().getBytes(StandardCharsets.UTF_8)) + "."
                + b64(claims.toString().getBytes(StandardCharsets.UTF_8));

        String body = pem.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        PrivateKey pk = KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(body)));
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(pk);
        sig.update(unsigned.getBytes(StandardCharsets.UTF_8));
        String jwt = unsigned + "." + b64(sig.sign());

        String form = "grant_type=" + enc("urn:ietf:params:oauth:grant-type:jwt-bearer")
                + "&assertion=" + enc(jwt);
        HttpURLConnection c = (HttpURLConnection) new URL(tokenUri).openConnection();
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setConnectTimeout(20000);
        c.setReadTimeout(20000);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try (OutputStream os = c.getOutputStream()) {
            os.write(form.getBytes(StandardCharsets.UTF_8));
        }
        byte[] resp = readAll(c);
        return new JSONObject(new String(resp, StandardCharsets.UTF_8)).getString("access_token");
    }

    // ---- helpers ----

    private static byte[] get(String url, String token) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(30000);
        c.setRequestProperty("Authorization", "Bearer " + token);
        return readAll(c);
    }

    private static byte[] readAll(HttpURLConnection c) throws Exception {
        int code = c.getResponseCode();
        InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
        }
        c.disconnect();
        if (code >= 400) {
            String msg = bos.toString("UTF-8");
            throw new ApiException(code, msg);
        }
        return bos.toByteArray();
    }

    static final class ApiException extends Exception {
        final int code;
        ApiException(int code, String body) {
            super("HTTP " + code + ": " + shorten(body));
            this.code = code;
        }
        private static String shorten(String s) {
            try {
                JSONObject o = new JSONObject(s);
                Object err = o.opt("error");
                if (err instanceof JSONObject) return ((JSONObject) err).optString("message", s);
                String d = o.optString("error_description", null);
                if (d != null) return d;
                if (err != null) return err.toString();
            } catch (Exception ignored) { }
            return s.length() > 200 ? s.substring(0, 200) : s;
        }
    }

    /** Play's report CSVs are UTF-16LE with a byte-order mark. */
    private static String decode(byte[] b) {
        if (b.length >= 2 && (b[0] & 0xff) == 0xFF && (b[1] & 0xff) == 0xFE) {
            return new String(b, 2, b.length - 2, StandardCharsets.UTF_16LE);
        }
        if (b.length >= 2 && (b[0] & 0xff) == 0xFE && (b[1] & 0xff) == 0xFF) {
            return new String(b, 2, b.length - 2, StandardCharsets.UTF_16BE);
        }
        if (b.length >= 3 && (b[0] & 0xff) == 0xEF && (b[1] & 0xff) == 0xBB && (b[2] & 0xff) == 0xBF) {
            return new String(b, 3, b.length - 3, StandardCharsets.UTF_8);
        }
        return new String(b, StandardCharsets.UTF_8);
    }

    private static String[] splitCsv(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                q = !q;
            } else if (ch == ',' && !q) {
                out.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                sb.append(ch);
            }
        }
        out.add(sb.toString().trim());
        return out.toArray(new String[0]);
    }

    private static int col(String[] head, String name) {
        for (int i = 0; i < head.length; i++) {
            if (head[i].equalsIgnoreCase(name)) return i;
        }
        return -1;
    }

    private static long num(String[] f, int i) {
        if (i < 0 || i >= f.length) return -1;
        try {
            return Long.parseLong(f[i].replace(",", "").trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String b64(byte[] b) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String enc(String s) throws Exception {
        return URLEncoder.encode(s, "UTF-8");
    }
}
