package com.suit.compasswithcoordinates;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

/** A compass with the phone's coordinates underneath. Everything stays on the phone. */
public class MainActivity extends BaseActivity implements SensorEventListener, LocationListener {

    private static final int REQ = 5;
    private TextView heading, northKind, coords, dms, accuracy, note;
    private View allow, actions;
    private CompassView compass;
    private SensorManager sensors;
    private Sensor rotation, accel, magnet;
    private final float[] matrix = new float[9], angles = new float[3], gravity = new float[3], field = new float[3];
    private boolean haveGravity, haveField;
    private float shown = Float.NaN, declination;
    private boolean trueNorth;
    private Location last;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setup(R.layout.main_activity);
        heading = findViewById(R.id.heading); northKind = findViewById(R.id.northKind); coords = findViewById(R.id.coords);
        dms = findViewById(R.id.dms); accuracy = findViewById(R.id.accuracy); note = findViewById(R.id.note);
        allow = findViewById(R.id.allow); actions = findViewById(R.id.actions); compass = findViewById(R.id.compass);

        sensors = (SensorManager) getSystemService(SENSOR_SERVICE);
        rotation = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        accel = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnet = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (magnet == null) { heading.setText("—"); note.setText(R.string.no_sensor); }
        northKind.setText(R.string.magnetic_north);

        allow.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ));
        findViewById(R.id.copy).setOnClickListener(v -> {
            if (last == null) return;
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("coordinates", decimal(last)));
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.share).setOnClickListener(v -> {
            if (last == null) return;
            String text = decimal(last) + "\nhttps://maps.google.com/?q=" + decimal(last).replace(" ", "");
            startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), getString(R.string.share)));
        });
        if (savedInstanceState == null && !allowed()) allow.performClick();
    }

    private boolean allowed() {
        return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (magnet != null) {
            if (rotation != null) sensors.registerListener(this, rotation, SensorManager.SENSOR_DELAY_UI);
            else if (accel != null) {
                sensors.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI);
                sensors.registerListener(this, magnet, SensorManager.SENSOR_DELAY_UI);
            }
        }
        startLocation();
    }

    @Override
    protected void onPause() {
        sensors.unregisterListener(this);
        try { ((LocationManager) getSystemService(LOCATION_SERVICE)).removeUpdates(this); } catch (Exception ignored) { }
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        startLocation();
    }

    private void startLocation() {
        if (!allowed()) {
            allow.setVisibility(View.VISIBLE); actions.setVisibility(View.GONE);
            coords.setText(""); dms.setText(R.string.need_location); accuracy.setText("");
            return;
        }
        allow.setVisibility(View.GONE);
        if (last == null) { coords.setText(""); dms.setText(R.string.searching); accuracy.setText(""); }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(provider);
                if (l != null && (last == null || l.getTime() > last.getTime())) onLocationChanged(l);
                if (lm.isProviderEnabled(provider)) lm.requestLocationUpdates(provider, 2000, 0, this, Looper.getMainLooper());
            } catch (Exception ignored) { }
        }
    }

    // ------------------------------------------------------------------ location

    @Override
    public void onLocationChanged(Location l) {
        last = l;
        coords.setText(decimal(l));
        dms.setText(dms(l.getLatitude(), true) + "  " + dms(l.getLongitude(), false));
        accuracy.setText(l.hasAccuracy() ? getString(R.string.accuracy, Math.round(l.getAccuracy())) : "");
        actions.setVisibility(View.VISIBLE);
        declination = new GeomagneticField((float) l.getLatitude(), (float) l.getLongitude(), (float) l.getAltitude(), System.currentTimeMillis()).getDeclination();
        trueNorth = true;
        northKind.setText(R.string.true_north);
    }
    @Override public void onStatusChanged(String p, int s, Bundle b) { }
    @Override public void onProviderEnabled(String p) { }
    @Override public void onProviderDisabled(String p) { }

    private static String decimal(Location l) {
        return String.format(Locale.US, "%.5f, %.5f", l.getLatitude(), l.getLongitude());
    }

    private static String dms(double v, boolean lat) {
        String side = lat ? (v >= 0 ? "N" : "S") : (v >= 0 ? "E" : "W");
        v = Math.abs(v);
        int d = (int) v; double mf = (v - d) * 60; int m = (int) mf; double s = (mf - m) * 60;
        return String.format(Locale.US, "%d°%02d\u2032%04.1f\u2033%s", d, m, s, side);
    }

    // ------------------------------------------------------------------ compass

    @Override
    public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(matrix, e.values);
        } else {
            float[] target = e.sensor.getType() == Sensor.TYPE_ACCELEROMETER ? gravity : field;
            for (int i = 0; i < 3; i++) target[i] = target[i] * 0.85f + e.values[i] * 0.15f;
            if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) haveGravity = true; else haveField = true;
            if (!haveGravity || !haveField || !SensorManager.getRotationMatrix(matrix, null, gravity, field)) return;
        }
        SensorManager.getOrientation(matrix, angles);
        float deg = (float) Math.toDegrees(angles[0]) + (trueNorth ? declination : 0);
        deg = (deg % 360 + 360) % 360;
        if (Float.isNaN(shown)) shown = deg;
        float diff = ((deg - shown + 540) % 360) - 180;      // shortest way round
        shown = (shown + diff * 0.2f + 360) % 360;
        compass.setHeading(shown);
        int whole = Math.round(shown) % 360;
        String[] names = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        heading.setText(whole + "° " + names[Math.round(whole / 45f) % 8]);
    }
    @Override public void onAccuracyChanged(Sensor s, int accuracy) { }
}
