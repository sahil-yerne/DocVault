package com.sahil.docvault.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.security.PinSecurityHelper;

public class PinConfirmActivity extends AppCompatActivity {

    private EditText etPinInput, etSecurityAnswer;
    private Spinner spinnerSecurityQuestion;
    private Button btnConfirmPin;
    private View[] pinDots;
    private String originalPin;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_confirm);

        originalPin = getIntent().getStringExtra("EXTRA_PIN");
        if (originalPin == null) {
            finish();
            return;
        }

        databaseHelper = new DatabaseHelper(this);
        etPinInput = findViewById(R.id.etPinInput);
        etSecurityAnswer = findViewById(R.id.etSecurityAnswer);
        spinnerSecurityQuestion = findViewById(R.id.spinnerSecurityQuestion);
        btnConfirmPin = findViewById(R.id.btnConfirmPin);
        pinDots = new View[]{
                findViewById(R.id.dot1),
                findViewById(R.id.dot2),
                findViewById(R.id.dot3),
                findViewById(R.id.dot4)
        };

        ArrayAdapter<String> questionAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                PinSecurityHelper.SECURITY_QUESTIONS
        );
        spinnerSecurityQuestion.setAdapter(questionAdapter);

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

        btnConfirmPin.setOnClickListener(v -> {
            String confirmPin = etPinInput.getText().toString().trim();
            if (!confirmPin.equals(originalPin)) {
                Toast.makeText(PinConfirmActivity.this, "PINs do not match. Please try again.", Toast.LENGTH_SHORT).show();
                etPinInput.setText("");
                return;
            }

            String rawAnswer = etSecurityAnswer.getText().toString();
            String normalizedAnswer = PinSecurityHelper.normalizeAnswer(rawAnswer);
            if (normalizedAnswer.length() < 2) {
                Toast.makeText(PinConfirmActivity.this, "Please enter a security answer (min 2 characters).", Toast.LENGTH_SHORT).show();
                return;
            }

            String selectedQuestion = spinnerSecurityQuestion.getSelectedItem() != null
                    ? spinnerSecurityQuestion.getSelectedItem().toString()
                    : PinSecurityHelper.SECURITY_QUESTIONS[0];

            try {
                String salt = PinSecurityHelper.generateSaltBase64();
                String pinHash = PinSecurityHelper.hashPin(originalPin, salt);

                String answerSalt = PinSecurityHelper.generateSaltBase64();
                String answerHash = PinSecurityHelper.hashPin(normalizedAnswer, answerSalt);

                long result = databaseHelper.savePinSettings(pinHash, salt, selectedQuestion, answerHash, answerSalt);
                if (result != -1) {
                    Toast.makeText(PinConfirmActivity.this, "PIN and recovery question saved!", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(PinConfirmActivity.this, DashboardActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(PinConfirmActivity.this, "Failed to save security settings.", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(PinConfirmActivity.this, "Error securing PIN: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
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
}
