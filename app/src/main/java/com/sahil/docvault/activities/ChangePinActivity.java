package com.sahil.docvault.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.SecuritySettingsModel;
import com.sahil.docvault.security.PinSecurityHelper;

public class ChangePinActivity extends AppCompatActivity {

    private ImageView btnBackChangePin;
    private EditText etOldPin, etNewPin, etConfirmNewPin;
    private Button btnSaveNewPin;
    private DatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_pin);

        databaseHelper = new DatabaseHelper(this);

        btnBackChangePin = findViewById(R.id.btnBackChangePin);
        etOldPin = findViewById(R.id.etOldPin);
        etNewPin = findViewById(R.id.etNewPin);
        etConfirmNewPin = findViewById(R.id.etConfirmNewPin);
        btnSaveNewPin = findViewById(R.id.btnSaveNewPin);

        btnBackChangePin.setOnClickListener(v -> finish());

        btnSaveNewPin.setOnClickListener(v -> {
            String oldPin = etOldPin.getText().toString().trim();
            String newPin = etNewPin.getText().toString().trim();
            String confirmPin = etConfirmNewPin.getText().toString().trim();

            if (oldPin.isEmpty()) {
                Toast.makeText(this, "Please enter current PIN", Toast.LENGTH_SHORT).show();
                return;
            }

            if (newPin.length() < 4 || newPin.length() > 6) {
                Toast.makeText(this, "New PIN must be between 4 and 6 digits", Toast.LENGTH_SHORT).show();
                return;
            }

            if (!newPin.equals(confirmPin)) {
                Toast.makeText(this, "New PINs do not match", Toast.LENGTH_SHORT).show();
                return;
            }

            SecuritySettingsModel settings = databaseHelper.getPinSettings();
            if (settings == null) {
                Toast.makeText(this, "Security settings not found", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean isCurrentPinValid = PinSecurityHelper.verifyPin(oldPin, settings.getSalt(), settings.getPinHash());
            if (!isCurrentPinValid) {
                Toast.makeText(this, "Incorrect current PIN", Toast.LENGTH_SHORT).show();
                return;
            }

            String newSalt = PinSecurityHelper.generateSaltBase64();
            String newPinHash = PinSecurityHelper.hashPin(newPin, newSalt);

            int updatedRows = databaseHelper.updatePinSettings(settings.getId(), newPinHash, newSalt);
            if (updatedRows > 0) {
                Toast.makeText(this, "PIN updated successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update PIN", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
