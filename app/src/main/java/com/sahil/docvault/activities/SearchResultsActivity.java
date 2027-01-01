package com.sahil.docvault.activities;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sahil.docvault.R;
import com.sahil.docvault.adapter.DocumentAdapter;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.DocumentModel;

import java.util.List;

public class SearchResultsActivity extends AppCompatActivity {

    private EditText etSearchQuery;
    private ImageView btnBackSearch, btnClearSearch;
    private RecyclerView rvSearchResults;
    private DatabaseHelper databaseHelper;
    private DocumentAdapter documentAdapter;

    private String selectedCategory = "All";
    private TextView[] filterChips;
    private static final String[] CHIP_CATEGORIES = {
            "All", "Identity", "Financial", "Medical", "Legal", "Personal", "Work"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        databaseHelper = new DatabaseHelper(this);
        etSearchQuery = findViewById(R.id.etSearchQuery);
        btnBackSearch = findViewById(R.id.btnBackSearch);
        btnClearSearch = findViewById(R.id.btnClearSearch);
        rvSearchResults = findViewById(R.id.rvSearchResults);

        filterChips = new TextView[]{
                findViewById(R.id.chipAll),
                findViewById(R.id.chipIdentity),
                findViewById(R.id.chipFinancial),
                findViewById(R.id.chipMedical),
                findViewById(R.id.chipLegal),
                findViewById(R.id.chipPersonal),
                findViewById(R.id.chipWork)
        };

        rvSearchResults.setLayoutManager(new LinearLayoutManager(this));
        documentAdapter = new DocumentAdapter(databaseHelper.getAllDocuments(), document -> {
            Intent intent = new Intent(SearchResultsActivity.this, DocumentDetailsActivity.class);
            intent.putExtra(DocumentDetailsActivity.EXTRA_DOCUMENT_ID, document.getId());
            startActivity(intent);
        });
        rvSearchResults.setAdapter(documentAdapter);

        btnBackSearch.setOnClickListener(v -> finish());
        btnClearSearch.setOnClickListener(v -> etSearchQuery.setText(""));

        setupFilterChips();

        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterDocuments(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        filterDocuments(etSearchQuery.getText() != null ? etSearchQuery.getText().toString() : "");
    }

    private void setupFilterChips() {
        for (int i = 0; i < filterChips.length; i++) {
            final int index = i;
            if (filterChips[i] != null) {
                filterChips[i].setOnClickListener(v -> {
                    selectedCategory = CHIP_CATEGORIES[index];
                    updateChipStyles();
                    filterDocuments(etSearchQuery.getText() != null ? etSearchQuery.getText().toString() : "");
                });
            }
        }
        updateChipStyles();
    }

    private void updateChipStyles() {
        int activeColor = ContextCompat.getColor(this, R.color.vault_primary);
        int inactiveColor = ContextCompat.getColor(this, R.color.vault_text_primary);
        for (int i = 0; i < filterChips.length; i++) {
            TextView chip = filterChips[i];
            if (chip != null) {
                boolean isSelected = CHIP_CATEGORIES[i].equalsIgnoreCase(selectedCategory);
                chip.setTextColor(isSelected ? activeColor : inactiveColor);
                chip.setTypeface(null, isSelected ? Typeface.BOLD : Typeface.NORMAL);
            }
        }
    }

    private void filterDocuments(String query) {
        String trimmed = query.trim();
        List<DocumentModel> results;
        if (trimmed.isEmpty()) {
            if ("All".equalsIgnoreCase(selectedCategory)) {
                results = databaseHelper.getAllDocuments();
            } else {
                results = databaseHelper.getDocumentsByCategory(selectedCategory);
            }
        } else {
            results = databaseHelper.searchDocuments(trimmed);
            if (!"All".equalsIgnoreCase(selectedCategory)) {
                results.removeIf(doc -> doc.getCategory() == null || !selectedCategory.equalsIgnoreCase(doc.getCategory()));
            }
        }
        documentAdapter.updateData(results);
    }
}
