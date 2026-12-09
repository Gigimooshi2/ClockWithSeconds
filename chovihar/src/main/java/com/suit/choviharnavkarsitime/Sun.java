package com.suit.choviharnavkarsitime;

/** Sunrise and sunset from the date and place (NOAA's short solar formulas, good to about a minute). */
final class Sun {

    private Sun() { }

    /**
     * @return {sunrise, sunset} in minutes after 00:00 UTC of the given calendar date (can be below 0 or
     * above 1440 far from Greenwich), or null when the sun does not rise or set that day.
     */
    static double[] riseSet(int dayOfYear, int daysInYear, double lat, double lon) {
        double rise = event(dayOfYear, daysInYear, lat, lon, true, 6);
        double set = event(dayOfYear, daysInYear, lat, lon, false, 18);
        if (Double.isNaN(rise) || Double.isNaN(set)) return null;
        // Second pass with the sun's position at the moment itself.
        rise = event(dayOfYear, daysInYear, lat, lon, true, rise / 60 + lon / 15);
        set = event(dayOfYear, daysInYear, lat, lon, false, set / 60 + lon / 15);
        if (Double.isNaN(rise) || Double.isNaN(set)) return null;
        return new double[]{rise, set};
    }

    private static double event(int n, int daysInYear, double lat, double lon, boolean rising, double localHour) {
        double g = 2 * Math.PI / daysInYear * (n - 1 + (localHour - 12) / 24);
        double eq = 229.18 * (0.000075 + 0.001868 * Math.cos(g) - 0.032077 * Math.sin(g)
                - 0.014615 * Math.cos(2 * g) - 0.040849 * Math.sin(2 * g));
        double decl = 0.006918 - 0.399912 * Math.cos(g) + 0.070257 * Math.sin(g) - 0.006758 * Math.cos(2 * g)
                + 0.000907 * Math.sin(2 * g) - 0.002697 * Math.cos(3 * g) + 0.00148 * Math.sin(3 * g);
        double phi = Math.toRadians(lat);
        double cosHa = Math.cos(Math.toRadians(90.833)) / (Math.cos(phi) * Math.cos(decl)) - Math.tan(phi) * Math.tan(decl);
        if (cosHa > 1 || cosHa < -1) return Double.NaN;
        double ha = Math.toDegrees(Math.acos(cosHa));
        return 720 - 4 * (lon + (rising ? ha : -ha)) - eq;
    }
}
