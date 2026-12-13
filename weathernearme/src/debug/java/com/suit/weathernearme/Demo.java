package com.suit.weathernearme;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Test builds only: a made-up forecast in the same format as the real one, so screenshots need no network. */
final class Demo {
    private Demo() { }

    static String sample() {
        SimpleDateFormat iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        iso.setTimeZone(TimeZone.getTimeZone("UTC"));
        String[] sym = {"partlycloudy_day", "fair_day", "clearsky_day", "cloudy", "lightrain", "rainshowers_day",
                "clearsky_night", "fair_night", "heavyrain", "snow", "fog", "rainandthunder"};
        long start = System.currentTimeMillis() / 3_600_000L * 3_600_000L;
        StringBuilder b = new StringBuilder("{\"properties\":{\"timeseries\":[");
        int n = 0;
        for (int i = 0; i < 54 + 30; i++) {
            long t = i < 54 ? start + i * 3_600_000L : start + (54 + (i - 54) * 6L) * 3_600_000L;
            double hour = (t / 3_600_000L) % 24;
            double temp = 13 + 6 * Math.sin((hour - 14) / 24.0 * 2 * Math.PI) + (i / 24) * 0.7;
            String s = sym[(i / 5) % sym.length];
            if (n++ > 0) b.append(',');
            b.append("{\"time\":\"").append(iso.format(new Date(t))).append("\",\"data\":{\"instant\":{\"details\":{")
                    .append("\"air_temperature\":").append(Math.round(temp * 10) / 10.0)
                    .append(",\"wind_speed\":").append(2.5 + (i % 7) * 0.6)
                    .append(",\"relative_humidity\":").append(48 + (i % 9) * 4).append("}},");
            if (i < 54) b.append("\"next_1_hours\":{\"summary\":{\"symbol_code\":\"").append(s)
                    .append("\"},\"details\":{\"precipitation_amount\":").append(s.contains("rain") ? 0.8 : 0.0).append("}},");
            b.append("\"next_6_hours\":{\"summary\":{\"symbol_code\":\"").append(s)
                    .append("\"},\"details\":{\"precipitation_amount\":").append(s.contains("rain") ? 2.4 : 0.0).append("}}}}");
        }
        return b.append("]}}").toString();
    }
}
