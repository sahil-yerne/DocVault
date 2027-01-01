package com.sahil.docvault.activities;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.sahil.docvault.R;

public class PinSetupActivity extends AppCompatActivity {

    private EditText etPinInput;
    private Button btnContinuePin;
    private View[] pinDots;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin_setup);

        etPinInput = findViewById(R.id.etPinInput);
        btnContinuePin = findViewById(R.id.btnContinuePin);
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

        btnContinuePin.setOnClickListener(v -> {
            String pin = etPinInput.getText().toString().trim();
            if (pin.length() < 4 || pin.length() > 6 || !pin.matches("\\d+")) {
                Toast.makeText(PinSetupActivity.this, "PIN must be between 4 and 6 digits", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(PinSetupActivity.this, PinConfirmActivity.class);
            intent.putExtra("EXTRA_PIN", pin);
            startActivity(intent);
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
