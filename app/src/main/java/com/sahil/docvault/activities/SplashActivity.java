package com.sahil.docvault.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AnimationUtils;

import androidx.appcompat.app.AppCompatActivity;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.SecuritySettingsModel;
import com.sahil.docvault.storage.StorageManager;

public class SplashActivity extends AppCompatActivity {

    private DatabaseHelper databaseHelper;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable routeRunnable = this::checkPinAndRoute;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View brandContainer = findViewById(R.id.splashBrandContainer);
        if (brandContainer != null) {
            brandContainer.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_in_up));
        }

        databaseHelper = new DatabaseHelper(this);
        // Clean up any stale decrypted temp previews left behind by a previous session
        new StorageManager(this).clearPreviewCache();

        handler.postDelayed(routeRunnable, 1100);
    }

    private void checkPinAndRoute() {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        SecuritySettingsModel securitySettings = databaseHelper.getPinSettings();
        Intent intent;
        if (securitySettings == null || securitySettings.getPinHash() == null || securitySettings.getPinHash().isEmpty()) {
            intent = new Intent(SplashActivity.this, PinSetupActivity.class);
        } else {
            intent = new Intent(SplashActivity.this, PinLoginActivity.class);
        }
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(routeRunnable);
        super.onDestroy();
    }
}
