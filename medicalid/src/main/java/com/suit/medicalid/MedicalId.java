package com.suit.medicalid;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

/** The saved Medical ID, and the lock-screen notification that shows it. */
final class MedicalId {

    static final String[] FIELDS = {"name", "birth", "blood", "allergies", "conditions", "medications",
            "contact1Name", "contact1Phone", "contact2Name", "contact2Phone", "notes"};
    static final String[] BLOOD_TYPES = {"", "A+", "A−", "B+", "B−", "AB+", "AB−", "O+", "O−"};
    private static final String CHANNEL = "medical_id";
    private static final int NOTIFICATION_ID = 1;

    private MedicalId() { }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("medical_id", Context.MODE_PRIVATE);
    }

    static String get(Context c, String field) {
        return prefs(c).getString(field, "").trim();
    }

    static boolean isEmpty(Context c) {
        for (String f : FIELDS) if (!get(c, f).isEmpty()) return false;
        return !prefs(c).getBoolean("donor", false);
    }

    static boolean lockScreenOn(Context c) {
        return prefs(c).getBoolean("lockscreen", false);
    }

    /** One short line for the collapsed notification: blood type and allergies matter most. */
    private static String summary(Context c) {
        StringBuilder b = new StringBuilder();
        if (!get(c, "blood").isEmpty()) b.append(c.getString(R.string.blood)).append(": ").append(get(c, "blood"));
        if (!get(c, "allergies").isEmpty()) {
            if (b.length() > 0) b.append(" · ");
            b.append(c.getString(R.string.allergies)).append(": ").append(get(c, "allergies").replace('\n', ' '));
        }
        if (b.length() == 0 && !get(c, "contact1Phone").isEmpty())
            b.append(c.getString(R.string.ice)).append(": ").append(get(c, "contact1Phone"));
        return b.toString();
    }

    /** Everything, line by line, for the expanded notification. */
    static String details(Context c) {
        StringBuilder b = new StringBuilder();
        line(b, c.getString(R.string.birth), get(c, "birth"));
        line(b, c.getString(R.string.blood), get(c, "blood"));
        line(b, c.getString(R.string.allergies), get(c, "allergies"));
        line(b, c.getString(R.string.conditions), get(c, "conditions"));
        line(b, c.getString(R.string.medications), get(c, "medications"));
        for (int i = 1; i <= 2; i++) {
            String n = get(c, "contact" + i + "Name"), p = get(c, "contact" + i + "Phone");
            if (!n.isEmpty() || !p.isEmpty()) line(b, c.getString(R.string.ice), (n + "  " + p).trim());
        }
        if (prefs(c).getBoolean("donor", false)) line(b, c.getString(R.string.organ_donor), c.getString(R.string.yes));
        line(b, c.getString(R.string.notes), get(c, "notes"));
        return b.toString();
    }

    private static void line(StringBuilder b, String label, String value) {
        if (value.isEmpty()) return;
        if (b.length() > 0) b.append('\n');
        b.append(label).append(": ").append(value);
    }

    /** Shows or removes the lock-screen card to match the saved setting. */
    static void refreshNotification(Context c) {
        NotificationManagerCompat nm = NotificationManagerCompat.from(c);
        if (!lockScreenOn(c) || isEmpty(c)) {
            nm.cancel(NOTIFICATION_ID);
            return;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, c.getString(R.string.notif_channel),
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setSound(null, null);
            ch.enableVibration(false);
            ch.setShowBadge(false);
            ch.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
        String name = get(c, "name");
        String title = c.getString(R.string.notif_title, name.isEmpty() ? "" : name).trim();
        PendingIntent open = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder n = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_medical)
                .setColor(0xFFC62828)
                .setContentTitle(title)
                .setContentText(summary(c))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(details(c)))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setSilent(true)
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setContentIntent(open);
        try {
            nm.notify(NOTIFICATION_ID, n.build());
        } catch (SecurityException ignored) {
            // Notifications not allowed (Android 13+): the app asks again when the switch is turned on.
        }
    }
}
