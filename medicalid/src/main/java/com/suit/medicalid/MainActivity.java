package com.suit.medicalid;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.ads.AdView;

/** An iPhone-style Medical ID: a card with your medical details, readable from the lock screen. */
public class MainActivity extends AppCompatActivity {

    private static final int[] FIELD_IDS = {R.id.name, R.id.birth, 0 /* blood: spinner */, R.id.allergies,
            R.id.conditions, R.id.medications, R.id.contact1Name, R.id.contact1Phone, R.id.contact2Name,
            R.id.contact2Phone, R.id.notes};

    private AdView adView;
    private SharedPreferences prefs;
    private Spinner blood;
    private CheckBox donor;
    private CompoundButton lockSwitch;

    private final ActivityResultLauncher<String> askNotifications =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, R.string.allow_notifications, Toast.LENGTH_LONG).show();
                    lockSwitch.setChecked(false);
                }
                MedicalId.refreshNotification(this);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_activity);

        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | (Build.VERSION.SDK_INT >= 30 ? WindowInsetsCompat.Type.ime() : 0));
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        prefs = MedicalId.prefs(this);
        blood = findViewById(R.id.blood);
        donor = findViewById(R.id.donor);
        lockSwitch = findViewById(R.id.lockscreen);

        String[] bloodLabels = MedicalId.BLOOD_TYPES.clone();
        bloodLabels[0] = getString(R.string.blood_unknown);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, bloodLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        blood.setAdapter(adapter);

        ((TextView) findViewById(R.id.contact1Label)).setText(getString(R.string.contact, 1));
        ((TextView) findViewById(R.id.contact2Label)).setText(getString(R.string.contact, 2));
        ((TextView) findViewById(R.id.cardTitle)).setText("✱ " + getString(R.string.app_name));

        findViewById(R.id.save).setOnClickListener(v -> save());
        findViewById(R.id.edit).setOnClickListener(v -> showForm());

        lockSwitch.setChecked(MedicalId.lockScreenOn(this));
        lockSwitch.setOnCheckedChangeListener((b, on) -> {
            prefs.edit().putBoolean("lockscreen", on).apply();
            if (on && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                MedicalId.refreshNotification(this);
            }
        });

        if (MedicalId.isEmpty(this)) showForm(); else showCard();
        MedicalId.refreshNotification(this); // in case it was swiped away

        adView = findViewById(R.id.adView);
        AdsConsent.start(this, adView, null);
    }

    private void showForm() {
        for (int i = 0; i < FIELD_IDS.length; i++) {
            if (FIELD_IDS[i] == 0) continue;
            ((EditText) findViewById(FIELD_IDS[i])).setText(MedicalId.get(this, MedicalId.FIELDS[i]));
        }
        String b = MedicalId.get(this, "blood");
        int pos = 0;
        for (int i = 0; i < MedicalId.BLOOD_TYPES.length; i++) if (MedicalId.BLOOD_TYPES[i].equals(b)) pos = i;
        blood.setSelection(pos);
        donor.setChecked(prefs.getBoolean("donor", false));
        findViewById(R.id.empty).setVisibility(MedicalId.isEmpty(this) ? View.VISIBLE : View.GONE);
        findViewById(R.id.card).setVisibility(View.GONE);
        findViewById(R.id.form).setVisibility(View.VISIBLE);
        ((ScrollView) findViewById(R.id.scroll)).scrollTo(0, 0);
    }

    private void save() {
        SharedPreferences.Editor e = prefs.edit();
        for (int i = 0; i < FIELD_IDS.length; i++) {
            String value = FIELD_IDS[i] == 0
                    ? MedicalId.BLOOD_TYPES[blood.getSelectedItemPosition()]
                    : ((EditText) findViewById(FIELD_IDS[i])).getText().toString().trim();
            e.putString(MedicalId.FIELDS[i], value);
        }
        e.putBoolean("donor", donor.isChecked()).apply();
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        if (imm != null) imm.hideSoftInputFromWindow(blood.getWindowToken(), 0);
        MedicalId.refreshNotification(this);
        if (MedicalId.isEmpty(this)) showForm(); else showCard();
    }

    private void showCard() {
        LinearLayout rows = findViewById(R.id.cardRows);
        rows.removeAllViews();
        addRow(rows, getString(R.string.name), MedicalId.get(this, "name"), 26);
        addRow(rows, getString(R.string.birth), MedicalId.get(this, "birth"), 20);
        addRow(rows, getString(R.string.blood), MedicalId.get(this, "blood"), 24);
        addRow(rows, getString(R.string.allergies), MedicalId.get(this, "allergies"), 20);
        addRow(rows, getString(R.string.conditions), MedicalId.get(this, "conditions"), 20);
        addRow(rows, getString(R.string.medications), MedicalId.get(this, "medications"), 20);
        for (int i = 1; i <= 2; i++) {
            String contact = (MedicalId.get(this, "contact" + i + "Name") + "\n"
                    + MedicalId.get(this, "contact" + i + "Phone")).trim();
            addRow(rows, getString(R.string.contact, i), contact, 20);
        }
        if (prefs.getBoolean("donor", false)) addRow(rows, getString(R.string.organ_donor), getString(R.string.yes), 20);
        addRow(rows, getString(R.string.notes), MedicalId.get(this, "notes"), 18);

        LinearLayout calls = findViewById(R.id.callButtons);
        calls.removeAllViews();
        for (int i = 1; i <= 2; i++) {
            String phone = MedicalId.get(this, "contact" + i + "Phone");
            if (phone.isEmpty()) continue;
            String who = MedicalId.get(this, "contact" + i + "Name");
            Button call = new Button(this);
            call.setText(getString(R.string.call, who.isEmpty() ? phone : who));
            call.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone))));
                } catch (Exception ignored) { }
            });
            calls.addView(call, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56)));
        }
        findViewById(R.id.form).setVisibility(View.GONE);
        findViewById(R.id.card).setVisibility(View.VISIBLE);
        ((ScrollView) findViewById(R.id.scroll)).scrollTo(0, 0);
    }

    private void addRow(LinearLayout parent, String label, String value, int valueSp) {
        if (value.isEmpty()) return;
        TextView l = new TextView(this);
        l.setText(label);
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        l.setAlpha(0.65f);
        l.setPadding(0, dp(12), 0, 0);
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, valueSp);
        v.setTextIsSelectable(true);
        parent.addView(l);
        parent.addView(v);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onPause() {
        if (adView != null) adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (adView != null) adView.resume();
    }

    @Override
    protected void onDestroy() {
        if (adView != null) adView.destroy();
        super.onDestroy();
    }

    private static final int MENU_PRIVACY = 1001;

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, MENU_PRIVACY, 0, R.string.privacy_settings);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(android.view.Menu menu) {
        menu.findItem(MENU_PRIVACY).setVisible(AdsConsent.privacyOptionsRequired(this));
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == MENU_PRIVACY) {
            AdsConsent.showPrivacyOptions(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
