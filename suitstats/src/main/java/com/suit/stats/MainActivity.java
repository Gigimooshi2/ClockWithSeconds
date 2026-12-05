package com.suit.stats;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private static final int PICK_KEY = 7;

    private TextView status, table, keyInfo;
    private android.widget.ImageView chart;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        table = findViewById(R.id.table);
        keyInfo = findViewById(R.id.key_info);
        chart = findViewById(R.id.chart);
        ((TextView) findViewById(R.id.head)).setText(Format.header());

        Button refresh = findViewById(R.id.btn_refresh);
        refresh.setOnClickListener(v -> refresh());

        findViewById(R.id.btn_import).setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            startActivityForResult(i, PICK_KEY);
        });

        findViewById(R.id.btn_paste).setOnClickListener(v -> {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            ClipData clip = cm.getPrimaryClip();
            String text = clip != null && clip.getItemCount() > 0
                    ? String.valueOf(clip.getItemAt(0).coerceToText(this)) : "";
            useKey(text);
        });

        findViewById(R.id.btn_bucket).setOnClickListener(v -> {
            EditText e = new EditText(this);
            e.setText(Store.bucket(this));
            new AlertDialog.Builder(this).setTitle("Reports bucket")
                    .setView(e)
                    .setPositiveButton("Save", (d, w) -> {
                        String s = e.getText().toString().trim()
                                .replace("gs://", "").replaceAll("/.*", "");
                        Store.setBucket(this, s);
                        show();
                    })
                    .setNegativeButton("Cancel", null).show();
        });

        RefreshJob.schedulePeriodic(this);
        show();
        if (Store.key(this) != null) refresh();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_KEY || res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            useKey(new String(bos.toByteArray(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            toast("Couldn't read that file: " + e.getMessage());
        }
    }

    private void useKey(String json) {
        try {
            JSONObject o = new JSONObject(json.trim());
            if (!"service_account".equals(o.optString("type"))
                    || o.optString("private_key").isEmpty()
                    || o.optString("client_email").isEmpty()) {
                toast("That isn't a service-account key file");
                return;
            }
            Store.setKey(this, json.trim());
            toast("Key saved");
            show();
            refresh();
        } catch (Exception e) {
            toast("That isn't a service-account key file");
        }
    }

    private void refresh() {
        status.setText("Refreshing…");
        new Thread(() -> {
            String err = RefreshJob.refresh(getApplicationContext());
            runOnUiThread(() -> {
                show();
                if (err != null) toast(err);
            });
        }).start();
    }

    private void show() {
        String key = Store.key(this);
        String email = "";
        try { if (key != null) email = new JSONObject(key).optString("client_email"); } catch (Exception ignored) { }
        keyInfo.setText(key == null
                ? "Step 1: import the service-account key (.json)"
                : "Key: " + email + "\nBucket: " + Store.bucket(this));
        table.setText(key == null ? "" : Format.table(Store.rows(this)));
        status.setText(key == null ? "" : Format.status(this));
        chart.post(this::drawChart);
        StatsWidget.render(this);
    }

    /** The same picture the widget shows, at the size of the box on this screen. */
    private void drawChart() {
        if (chart.getWidth() <= 0 || chart.getHeight() <= 0) return;
        java.util.List<StatsFetcher.Row> rows = Store.rows(this);
        chart.setImageBitmap(ChartRenderer.draw(rows.isEmpty() ? null : Model.from(rows),
                StatsWidget.message(this, rows), null, chart.getWidth(), chart.getHeight(),
                getResources().getDisplayMetrics().density));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
