package com.sahil.docvault.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.sahil.docvault.R;
import com.sahil.docvault.adapter.DocumentAdapter;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.DocumentModel;
import com.sahil.docvault.storage.StorageManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {

    private static final long STORAGE_VISUAL_CAP_BYTES = 100L * 1024L * 1024L; // 100 MB visual gauge
    private static final int RECENT_DOCS_LIMIT = 5;

    private TextView tvGreeting, tvTotalDocsCount, tvTotalDocsLabel, tvStorageUsed, tvCategoriesCount;
    private TextView tvSeeAllDocs, tvSeeAllCategories;
    private TextView tvCatIdentityCount, tvCatFinancialCount, tvCatMedicalCount;
    private TextView tvCatLegalCount, tvCatPersonalCount, tvCatWorkCount;
    private View cardCatIdentity, cardCatFinancial, cardCatMedical;
    private View cardCatLegal, cardCatPersonal, cardCatWork;
    private View btnQuickAdd, btnQuickSearch, btnQuickAllDocs;
    private View searchBarContainer, layoutEmptyRecent, dashboardContent;
    private ImageView btnSettings, btnSearchHeader;
    private ProgressBar progressStorage;
    private RecyclerView rvRecentDocs;
    private ExtendedFloatingActionButton fabAddDocument;

    private DatabaseHelper databaseHelper;
    private StorageManager storageManager;
    private DocumentAdapter documentAdapter;
    private boolean navigatingInternally = false;
    private boolean needsRelock = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        databaseHelper = new DatabaseHelper(this);
        storageManager = new StorageManager(this);

        bindViews();
        updateGreeting();
        setupRecyclerView();
        setupClickListeners();

        if (dashboardContent != null) {
            dashboardContent.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_in_up));
        }
    }

    private void bindViews() {
        dashboardContent = findViewById(R.id.dashboardContent);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvTotalDocsCount = findViewById(R.id.tvTotalDocsCount);
        tvTotalDocsLabel = findViewById(R.id.tvTotalDocsLabel);
        tvStorageUsed = findViewById(R.id.tvStorageUsed);
        tvCategoriesCount = findViewById(R.id.tvCategoriesCount);
        progressStorage = findViewById(R.id.progressStorage);

        tvSeeAllDocs = findViewById(R.id.tvSeeAllDocs);
        tvSeeAllCategories = findViewById(R.id.tvSeeAllCategories);

        tvCatIdentityCount = findViewById(R.id.tvCatIdentityCount);
        tvCatFinancialCount = findViewById(R.id.tvCatFinancialCount);
        tvCatMedicalCount = findViewById(R.id.tvCatMedicalCount);
        tvCatLegalCount = findViewById(R.id.tvCatLegalCount);
        tvCatPersonalCount = findViewById(R.id.tvCatPersonalCount);
        tvCatWorkCount = findViewById(R.id.tvCatWorkCount);

        cardCatIdentity = findViewById(R.id.cardCatIdentity);
        cardCatFinancial = findViewById(R.id.cardCatFinancial);
        cardCatMedical = findViewById(R.id.cardCatMedical);
        cardCatLegal = findViewById(R.id.cardCatLegal);
        cardCatPersonal = findViewById(R.id.cardCatPersonal);
        cardCatWork = findViewById(R.id.cardCatWork);

        btnQuickAdd = findViewById(R.id.btnQuickAdd);
        btnQuickSearch = findViewById(R.id.btnQuickSearch);
        btnQuickAllDocs = findViewById(R.id.btnQuickAllDocs);

        btnSettings = findViewById(R.id.btnSettings);
        btnSearchHeader = findViewById(R.id.btnSearchHeader);
        searchBarContainer = findViewById(R.id.searchBarContainer);
        layoutEmptyRecent = findViewById(R.id.layoutEmptyRecent);
        rvRecentDocs = findViewById(R.id.rvRecentDocs);
        fabAddDocument = findViewById(R.id.fabAddDocument);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (needsRelock) {
            needsRelock = false;
            Intent intent = new Intent(DashboardActivity.this, PinLoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
        navigatingInternally = false;
        updateGreeting();
        loadDashboardData();
    }

    @Override
    protected void onStop() {
        super.onStop();
        SharedPreferences prefs = getSharedPreferences("VaultPrefs", MODE_PRIVATE);
        boolean autoLockEnabled = prefs.getBoolean("auto_lock", true);
        if (autoLockEnabled && !navigatingInternally && !isChangingConfigurations()) {
            needsRelock = true;
        }
    }

    private void updateGreeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        String greeting;
        if (hour < 12) {
            greeting = "Good morning";
        } else if (hour < 17) {
            greeting = "Good afternoon";
        } else {
            greeting = "Good evening";
        }
        tvGreeting.setText(greeting);
    }

    private void startInternalActivity(Intent intent) {
        navigatingInternally = true;
        startActivity(intent);
    }

    private void loadDashboardData() {
        int totalCount = databaseHelper.getDocumentCount();
        tvTotalDocsCount.setText(String.valueOf(totalCount));
        tvTotalDocsLabel.setText(totalCount == 1 ? "Document secured on device" : "Documents secured on device");

        long storageBytes = storageManager.getTotalVaultStorageBytes();
        tvStorageUsed.setText(formatStorageSize(storageBytes) + " used");
        int progress = storageBytes <= 0 ? 0 : (int) Math.min(100, Math.max(4, (storageBytes * 100L) / STORAGE_VISUAL_CAP_BYTES));
        progressStorage.setProgress(progress);

        Map<String, Integer> categoryCounts = databaseHelper.getCategoryCounts();
        updateCategoryCount(tvCatIdentityCount, categoryCounts.get("Identity"));
        updateCategoryCount(tvCatFinancialCount, categoryCounts.get("Financial"));
        updateCategoryCount(tvCatMedicalCount, categoryCounts.get("Medical"));
        updateCategoryCount(tvCatLegalCount, categoryCounts.get("Legal"));
        updateCategoryCount(tvCatPersonalCount, categoryCounts.get("Personal"));
        updateCategoryCount(tvCatWorkCount, categoryCounts.get("Work"));

        int activeCategories = 0;
        for (Integer count : categoryCounts.values()) {
            if (count != null && count > 0) activeCategories++;
        }
        tvCategoriesCount.setText(activeCategories > 0 ? activeCategories + " active categories" : "6 categories");

        List<DocumentModel> allDocs = databaseHelper.getAllDocuments();
        List<DocumentModel> recentDocs = allDocs.size() > RECENT_DOCS_LIMIT
                ? new ArrayList<>(allDocs.subList(0, RECENT_DOCS_LIMIT))
                : allDocs;
        documentAdapter.updateData(recentDocs);

        boolean isEmpty = recentDocs.isEmpty();
        layoutEmptyRecent.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvRecentDocs.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private void updateCategoryCount(TextView tv, Integer countObj) {
        int count = countObj != null ? countObj : 0;
        tv.setText(count + (count == 1 ? " doc" : " docs"));
    }

    private String formatStorageSize(long bytes) {
        if (bytes <= 0) return "0.0 MB";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.getDefault(), "%.1f MB", mb);
    }

    private void setupRecyclerView() {
        rvRecentDocs.setLayoutManager(new LinearLayoutManager(this));
        documentAdapter = new DocumentAdapter(new ArrayList<>(), document -> {
            Intent intent = new Intent(DashboardActivity.this, DocumentDetailsActivity.class);
            intent.putExtra(DocumentDetailsActivity.EXTRA_DOCUMENT_ID, document.getId());
            startInternalActivity(intent);
        });
        rvRecentDocs.setAdapter(documentAdapter);
    }

    private void openCategory(String categoryName) {
        Intent intent = new Intent(DashboardActivity.this, DocumentListActivity.class);
        intent.putExtra(DocumentListActivity.EXTRA_CATEGORY, categoryName);
        startInternalActivity(intent);
    }

    private void setupClickListeners() {
        View.OnClickListener openSearch = v ->
                startInternalActivity(new Intent(DashboardActivity.this, SearchResultsActivity.class));
        View.OnClickListener openAdd = v ->
                startInternalActivity(new Intent(DashboardActivity.this, AddDocumentActivity.class));
        View.OnClickListener openAllDocs = v ->
                startInternalActivity(new Intent(DashboardActivity.this, DocumentListActivity.class));

        searchBarContainer.setOnClickListener(openSearch);
        btnSearchHeader.setOnClickListener(openSearch);
        btnQuickSearch.setOnClickListener(openSearch);

        fabAddDocument.setOnClickListener(openAdd);
        btnQuickAdd.setOnClickListener(openAdd);

        tvSeeAllDocs.setOnClickListener(openAllDocs);
        btnQuickAllDocs.setOnClickListener(openAllDocs);

        btnSettings.setOnClickListener(v ->
                startInternalActivity(new Intent(DashboardActivity.this, SettingsActivity.class)));

        tvSeeAllCategories.setOnClickListener(v ->
                startInternalActivity(new Intent(DashboardActivity.this, CategoriesActivity.class)));

        cardCatIdentity.setOnClickListener(v -> openCategory("Identity"));
        cardCatFinancial.setOnClickListener(v -> openCategory("Financial"));
        cardCatMedical.setOnClickListener(v -> openCategory("Medical"));
        cardCatLegal.setOnClickListener(v -> openCategory("Legal"));
        cardCatPersonal.setOnClickListener(v -> openCategory("Personal"));
        cardCatWork.setOnClickListener(v -> openCategory("Work"));
    }
}
