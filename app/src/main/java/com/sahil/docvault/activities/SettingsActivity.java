package com.sahil.docvault.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.SecuritySettingsModel;
import com.sahil.docvault.security.PinSecurityHelper;
import com.sahil.docvault.storage.StorageManager;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private ImageView btnBackSettings;
    private SwitchCompat switchAutoLock;
    private TextView tvStorageUsageValue, tvSecurityQuestionStatus;
    private LinearLayout layoutChangePin, layoutSecurityQuestion, layoutStorage, layoutPrivacy, layoutAbout, layoutClearVault;
    private DatabaseHelper databaseHelper;
    private StorageManager storageManager;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        databaseHelper = new DatabaseHelper(this);
        storageManager = new StorageManager(this);
        prefs = getSharedPreferences("VaultPrefs", MODE_PRIVATE);

        btnBackSettings = findViewById(R.id.btnBackSettings);
        switchAutoLock = findViewById(R.id.switchAutoLock);
        tvStorageUsageValue = findViewById(R.id.tvStorageUsageValue);
        tvSecurityQuestionStatus = findViewById(R.id.tvSecurityQuestionStatus);
        layoutChangePin = findViewById(R.id.layoutChangePin);
        layoutSecurityQuestion = findViewById(R.id.layoutSecurityQuestion);
        layoutStorage = findViewById(R.id.layoutStorage);
        layoutPrivacy = findViewById(R.id.layoutPrivacy);
        layoutAbout = findViewById(R.id.layoutAbout);
        layoutClearVault = findViewById(R.id.layoutClearVault);

        boolean autoLock = prefs.getBoolean("auto_lock", true);
        switchAutoLock.setChecked(autoLock);

        switchAutoLock.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean("auto_lock", isChecked).apply());

        calculateStorageUsage();
        updateSecurityQuestionStatus();

        btnBackSettings.setOnClickListener(v -> finish());

        layoutChangePin.setOnClickListener(v ->
                startActivity(new Intent(SettingsActivity.this, ChangePinActivity.class)));

        layoutSecurityQuestion.setOnClickListener(v -> showSetupSecurityQuestionDialog());

        layoutStorage.setOnClickListener(v -> showStorageDialog());

        layoutPrivacy.setOnClickListener(v -> showPrivacyDialog());

        layoutAbout.setOnClickListener(v ->
                startActivity(new Intent(SettingsActivity.this, AboutActivity.class)));

        layoutClearVault.setOnClickListener(v -> showClearVaultDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        calculateStorageUsage();
        updateSecurityQuestionStatus();
    }

    private void updateSecurityQuestionStatus() {
        SecuritySettingsModel settings = databaseHelper.getPinSettings();
        if (settings != null && settings.hasSecurityQuestion()) {
            tvSecurityQuestionStatus.setText("Configured");
        } else {
            tvSecurityQuestionStatus.setText("Not set — tap to configure");
        }
    }

    private void showSetupSecurityQuestionDialog() {
        SecuritySettingsModel settings = databaseHelper.getPinSettings();
        if (settings == null) {
            Toast.makeText(this, "Security settings not found.", Toast.LENGTH_SHORT).show();
            return;
        }

        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText etCurrentPin = new EditText(this);
        etCurrentPin.setHint("Current PIN (to verify)");
        etCurrentPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etCurrentPin.setBackgroundResource(R.drawable.bg_input);
        etCurrentPin.setPadding(pad / 2, 0, pad / 2, 0);
        LinearLayout.LayoutParams lpPin = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (48 * getResources().getDisplayMetrics().density)
        );
        etCurrentPin.setLayoutParams(lpPin);
        container.addView(etCurrentPin);

        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                PinSecurityHelper.SECURITY_QUESTIONS
        );
        spinner.setAdapter(adapter);
        spinner.setBackgroundResource(R.drawable.bg_input);
        LinearLayout.LayoutParams lpSpin = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (48 * getResources().getDisplayMetrics().density)
        );
        lpSpin.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        spinner.setLayoutParams(lpSpin);
        container.addView(spinner);

        EditText etAnswer = new EditText(this);
        etAnswer.setHint("Your secret answer");
        etAnswer.setInputType(InputType.TYPE_CLASS_TEXT);
        etAnswer.setBackgroundResource(R.drawable.bg_input);
        etAnswer.setPadding(pad / 2, 0, pad / 2, 0);
        LinearLayout.LayoutParams lpAns = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (48 * getResources().getDisplayMetrics().density)
        );
        lpAns.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        etAnswer.setLayoutParams(lpAns);
        container.addView(etAnswer);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Recovery Question")
                .setView(container)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String currentPin = etCurrentPin.getText().toString().trim();
            if (!PinSecurityHelper.verifyPin(currentPin, settings.getSalt(), settings.getPinHash())) {
                Toast.makeText(this, "Incorrect current PIN.", Toast.LENGTH_SHORT).show();
                return;
            }
            String normalizedAnswer = PinSecurityHelper.normalizeAnswer(etAnswer.getText().toString());
            if (normalizedAnswer.length() < 2) {
                Toast.makeText(this, "Please enter an answer (min 2 characters).", Toast.LENGTH_SHORT).show();
                return;
            }
            String question = spinner.getSelectedItem().toString();
            String answerSalt = PinSecurityHelper.generateSaltBase64();
            String answerHash = PinSecurityHelper.hashPin(normalizedAnswer, answerSalt);

            int updated = databaseHelper.updateSecurityQuestion(settings.getId(), question, answerHash, answerSalt);
            if (updated > 0) {
                updateSecurityQuestionStatus();
                dialog.dismiss();
                Toast.makeText(this, "Recovery question saved!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Failed to save recovery question.", Toast.LENGTH_SHORT).show();
            }
        }));
        dialog.show();
    }

    private void calculateStorageUsage() {
        long totalSize = storageManager.getTotalVaultStorageBytes();
        tvStorageUsageValue.setText(formatSize(totalSize) + " used");
    }

    private String formatSize(long bytes) {
        if (bytes <= 0) return "0.0 MB";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.getDefault(), "%.1f MB", mb);
    }

    private void showStorageDialog() {
        int docCount = databaseHelper.getDocumentCount();
        long totalBytes = storageManager.getTotalVaultStorageBytes();
        String message = "Stored Documents: " + docCount + "\n"
                + "Encrypted Storage Used: " + formatSize(totalBytes) + "\n\n"
                + "Temporary preview cache files can be cleared safely without affecting your vault documents.";

        new AlertDialog.Builder(this)
                .setTitle("Storage Usage")
                .setMessage(message)
                .setPositiveButton("Clear Preview Cache", (dialog, which) -> {
                    storageManager.clearPreviewCache();
                    calculateStorageUsage();
                    Toast.makeText(this, "Temporary preview cache cleared.", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Close", null)
                .show();
    }

    private void showPrivacyDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Privacy & Security")
                .setMessage("DocVault utilizes hardware-backed Android Keystore and strong AES-GCM (Advanced Encryption Standard in Galois/Counter Mode) encryption with 256-bit keys. All documents are securely encrypted before being stored on your device, ensuring maximum confidentiality and privacy.")
                .setPositiveButton("Got It", null)
                .show();
    }

    private void showClearVaultDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Clear Vault")
                .setMessage("Are you sure you want to delete all documents and security settings? This action cannot be undone and will permanently wipe all encrypted files.")
                .setPositiveButton("Delete All", (dialog, which) -> {
                    databaseHelper.clearAllData();
                    storageManager.clearAllVaultFiles();
                    prefs.edit().clear().apply();

                    Toast.makeText(this, "Vault cleared successfully.", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(SettingsActivity.this, PinSetupActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
