package com.suit.stats;

import java.util.HashMap;
import java.util.Map;

/** Short display names for the SUIT apps; anything unknown falls back to its package. */
final class Names {
    private static final Map<String, String> M = new HashMap<>();
    static {
        M.put("com.suit.unixtimestampconverter", "Unix Time");
        M.put("com.suit.bigbuttoncalculator", "Calculator");
        M.put("com.suit.teethbrushingtimer", "Teeth Timer");
        M.put("com.suit.daysbetweendates", "Days Between");
        M.put("com.suit.speakertestleftright", "Speaker Test");
        M.put("com.suit.militarytimeconverter", "Military Time");
        M.put("com.suit.stopwatchwithmilliseconds", "Stopwatch");
        M.put("com.suit.timerwithseconds", "Timer");
        M.put("com.suit.analogclockwithseconds", "Analog Clock");
        M.put("com.suit.worldclockwithseconds", "World Clock");
        M.put("com.suit.flipclockwithseconds", "Flip Clock");
        M.put("com.suit.hebrewdatetoday", "Hebrew Date");
        M.put("com.suit.moonphasetoday", "Moon Phase");
        M.put("com.suit.wifiqrcodegenerator", "WiFi QR");
        M.put("com.suit.copytextfromimage", "Copy Text");
        M.put("com.suit.medicalid", "Medical ID");
        M.put("com.ClockwithSeconds.gigim.basicclockwithseconds", "Clock w/ Secs");
    }

    static String forPackage(String pkg) {
        String n = M.get(pkg);
        if (n != null) return n;
        String last = pkg.substring(pkg.lastIndexOf('.') + 1);
        // The two older apps, whatever their exact package names are.
        String low = last.toLowerCase(java.util.Locale.US);
        if (low.startsWith("starcatcher")) return "Star Catcher";
        if (low.startsWith("simpleflashli")) return "Flashlight";
        return last.isEmpty() ? pkg : Character.toUpperCase(last.charAt(0)) + last.substring(1);
    }

    private Names() { }
}
