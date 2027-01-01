package com.sahil.docvault.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.SecuritySettingsModel;
import com.sahil.docvault.security.PinSecurityHelper;
import com.sahil.docvault.storage.StorageManager;

public class PinLoginActivity extends AppCompatActivity {

    private static final String PREFS_NAME = "VaultPrefs";
    private static final String KEY_LOCKOUT_UNTIL = "lockout_until";
    private static final String KEY_FAILED_ATTEMPTS = "failed_attempts";
    private static final int MAX_FAILED_ATTEMPTS = 3;
    private static final long LOCKOUT_DURATION_MS = 30000L;

    private EditText etPinInput;
    private Button btnLoginPin;
    private TextView tvForgotPin;
    private View[] pinDots;
    private DatabaseHelper databaseHelper;
    private SharedPreferences prefs;
    private CountDownTimer lockoutTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_login);

        databaseHelper = new DatabaseHelper(this);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        etPinInput = findViewById(R.id.etPinInput);
        btnLoginPin = findViewById(R.id.btnLoginPin);
        tvForgotPin = findViewById(R.id.tvForgotPin);
        pinDots = new View[]{
                findViewById(R.id.dot1),
                findViewById(R.id.dot2),
                findViewById(R.id.dot3),
                findViewById(R.id.dot4)
        };

        etPinInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updatePinDots(s != null ? s.length() : 0);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnLoginPin.setOnClickListener(v -> attemptLogin());
        tvForgotPin.setOnClickListener(v -> showForgotPinDialog());

        long lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L);
        long remainingMs = lockoutUntil - System.currentTimeMillis();
        if (remainingMs > 0) {
            startLockoutCountdown(remainingMs);
        }
    }

    private void updatePinDots(int length) {
        int activeColor = ContextCompat.getColor(this, R.color.vault_primary);
        int inactiveColor = ContextCompat.getColor(this, R.color.vault_border);
        for (int i = 0; i < pinDots.length; i++) {
            if (pinDots[i] != null) {
                int color = i < length ? activeColor : inactiveColor;
                ViewCompat.setBackgroundTintList(pinDots[i], ColorStateList.valueOf(color));
            }
        }
    }

    private void attemptLogin() {
        String pin = etPinInput.getText().toString().trim();
        if (pin.isEmpty()) {
            Toast.makeText(this, "Please enter your PIN", Toast.LENGTH_SHORT).show();
            return;
        }

        SecuritySettingsModel settings = databaseHelper.getPinSettings();
        if (settings == null) {
            Toast.makeText(this, "No PIN setup found. Please set up PIN.", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, PinSetupActivity.class));
            finish();
            return;
        }

        boolean isValid = PinSecurityHelper.verifyPin(pin, settings.getSalt(), settings.getPinHash());
        if (isValid) {
            prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, 0)
                    .putLong(KEY_LOCKOUT_UNTIL, 0L)
                    .apply();
            Intent intent = new Intent(PinLoginActivity.this, DashboardActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } else {
            int failedAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1;
            etPinInput.setText("");
            if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                long lockoutUntil = System.currentTimeMillis() + LOCKOUT_DURATION_MS;
                prefs.edit()
                        .putInt(KEY_FAILED_ATTEMPTS, 0)
                        .putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
                        .apply();
                Toast.makeText(this, "Too many incorrect attempts. Locked for 30 seconds.", Toast.LENGTH_LONG).show();
                startLockoutCountdown(LOCKOUT_DURATION_MS);
            } else {
                prefs.edit().putInt(KEY_FAILED_ATTEMPTS, failedAttempts).apply();
                Toast.makeText(this, "Incorrect PIN. Attempts remaining: " + (MAX_FAILED_ATTEMPTS - failedAttempts), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startLockoutCountdown(long durationMs) {
        if (lockoutTimer != null) {
            lockoutTimer.cancel();
        }
        btnLoginPin.setEnabled(false);
        etPinInput.setEnabled(false);

        lockoutTimer = new CountDownTimer(durationMs, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                btnLoginPin.setText("Locked (" + ((millisUntilFinished / 1000) + 1) + "s)");
            }

            @Override
            public void onFinish() {
                prefs.edit()
                        .putInt(KEY_FAILED_ATTEMPTS, 0)
                        .putLong(KEY_LOCKOUT_UNTIL, 0L)
                        .apply();
                btnLoginPin.setEnabled(true);
                etPinInput.setEnabled(true);
                btnLoginPin.setText("Unlock Vault");
            }
        }.start();
    }

    private void showForgotPinDialog() {
        SecuritySettingsModel settings = databaseHelper.getPinSettings();
        if (settings != null && settings.hasSecurityQuestion()) {
            showSecurityQuestionDialog(settings);
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("No Recovery Question Set")
                    .setMessage("No security question has been configured for this vault yet. If you know your PIN, unlock and add one in Settings > Recovery Question. Otherwise, you can reset the vault (this wipes all encrypted documents).")
                    .setPositiveButton("Reset Vault", (dialog, which) -> showFullVaultResetConfirmDialog())
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }

    private void showSecurityQuestionDialog(SecuritySettingsModel settings) {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        TextView tvQuestion = new TextView(this);
        tvQuestion.setText(settings.getSecurityQuestion());
        tvQuestion.setTextSize(15f);
        tvQuestion.setTextColor(ContextCompat.getColor(this, R.color.vault_text_primary));
        container.addView(tvQuestion);

        EditText etAnswer = new EditText(this);
        etAnswer.setHint("Enter your answer");
        etAnswer.setInputType(InputType.TYPE_CLASS_TEXT);
        etAnswer.setBackgroundResource(R.drawable.bg_input);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (50 * getResources().getDisplayMetrics().density)
        );
        lp.topMargin = (int) (14 * getResources().getDisplayMetrics().density);
        etAnswer.setLayoutParams(lp);
        etAnswer.setPadding(pad / 2, 0, pad / 2, 0);
        etAnswer.setTextColor(ContextCompat.getColor(this, R.color.vault_text_primary));
        etAnswer.setHintTextColor(ContextCompat.getColor(this, R.color.vault_text_tertiary));
        container.addView(etAnswer);

        new AlertDialog.Builder(this)
                .setTitle("Answer Recovery Question")
                .setView(container)
                .setPositiveButton("Verify", (dialog, which) -> {
                    String normalizedAnswer = PinSecurityHelper.normalizeAnswer(etAnswer.getText().toString());
                    boolean isCorrect = PinSecurityHelper.verifyPin(
                            normalizedAnswer,
                            settings.getSecurityAnswerSalt(),
                            settings.getSecurityAnswerHash()
                    );
                    if (isCorrect) {
                        showResetPinOnlyDialog(settings);
                    } else {
                        Toast.makeText(this, "Incorrect answer. Please try again.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton("Reset Vault", (dialog, which) -> showFullVaultResetConfirmDialog())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showResetPinOnlyDialog(SecuritySettingsModel settings) {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        TextView tvInfo = new TextView(this);
        tvInfo.setText("Answer verified! Set a new 4–6 digit PIN. All your documents will stay safe.");
        tvInfo.setTextSize(13f);
        tvInfo.setTextColor(ContextCompat.getColor(this, R.color.vault_text_secondary));
        container.addView(tvInfo);

        EditText etNewPin = new EditText(this);
        etNewPin.setHint("New PIN (4–6 digits)");
        etNewPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etNewPin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        etNewPin.setBackgroundResource(R.drawable.bg_input);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (50 * getResources().getDisplayMetrics().density)
        );
        lp1.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        etNewPin.setLayoutParams(lp1);
        etNewPin.setPadding(pad / 2, 0, pad / 2, 0);
        container.addView(etNewPin);

        EditText etConfirmPin = new EditText(this);
        etConfirmPin.setHint("Confirm new PIN");
        etConfirmPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etConfirmPin.setFilters(new InputFilter[]{new InputFilter.LengthFilter(6)});
        etConfirmPin.setBackgroundResource(R.drawable.bg_input);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (50 * getResources().getDisplayMetrics().density)
        );
        lp2.topMargin = (int) (10 * getResources().getDisplayMetrics().density);
        etConfirmPin.setLayoutParams(lp2);
        etConfirmPin.setPadding(pad / 2, 0, pad / 2, 0);
        container.addView(etConfirmPin);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Create New PIN")
                .setView(container)
                .setPositiveButton("Save & Unlock", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newPin = etNewPin.getText().toString().trim();
            String confirmPin = etConfirmPin.getText().toString().trim();
            if (newPin.length() < 4 || newPin.length() > 6 || !newPin.matches("\\d+")) {
                Toast.makeText(this, "PIN must be 4 to 6 digits.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!newPin.equals(confirmPin)) {
                Toast.makeText(this, "PINs do not match.", Toast.LENGTH_SHORT).show();
                return;
            }

            String newSalt = PinSecurityHelper.generateSaltBase64();
            String newPinHash = PinSecurityHelper.hashPin(newPin, newSalt);
            int rows = databaseHelper.updatePinSettings(settings.getId(), newPinHash, newSalt);
            if (rows > 0) {
                prefs.edit()
                        .putInt(KEY_FAILED_ATTEMPTS, 0)
                        .putLong(KEY_LOCKOUT_UNTIL, 0L)
                        .apply();
                if (lockoutTimer != null) lockoutTimer.cancel();
                dialog.dismiss();
                Toast.makeText(this, "PIN updated! Your documents are safe.", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(PinLoginActivity.this, DashboardActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Failed to update PIN.", Toast.LENGTH_SHORT).show();
            }
        }));
        dialog.show();
    }

    private void showFullVaultResetConfirmDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Full Vault Reset")
                .setMessage("This will permanently wipe ALL encrypted documents, database records, and your PIN. This action cannot be undone. Do you want to continue?")
                .setPositiveButton("Wipe & Reset", (dialog, which) -> {
                    databaseHelper.clearAllData();
                    new StorageManager(this).clearAllVaultFiles();
                    prefs.edit().clear().apply();

                    Toast.makeText(this, "Vault data wiped successfully.", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(PinLoginActivity.this, PinSetupActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (lockoutTimer != null) {
            lockoutTimer.cancel();
        }
    }
}
