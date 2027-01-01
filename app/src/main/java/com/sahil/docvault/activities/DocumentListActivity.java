package com.sahil.docvault.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.sahil.docvault.R;
import com.sahil.docvault.adapter.DocumentAdapter;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.DocumentModel;

import java.util.ArrayList;
import java.util.List;

public class DocumentListActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY = "category_name";

    private ImageView btnBackDocList, btnSortDocs;
    private TextView tvDocListTitle;
    private EditText etDocumentFilter;
    private RecyclerView rvDocumentList;

    private DatabaseHelper databaseHelper;
    private DocumentAdapter documentAdapter;
    private List<DocumentModel> displayedDocuments = new ArrayList<>();
    private String categoryFilter = null;
    private String currentQuery = "";
    private int currentSortOption = 0; // 0: Newest, 1: Oldest, 2: Name A-Z, 3: File Size

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_list);

        databaseHelper = new DatabaseHelper(this);
        btnBackDocList = findViewById(R.id.btnBackDocList);
        btnSortDocs = findViewById(R.id.btnSortDocs);
        tvDocListTitle = findViewById(R.id.tvDocListTitle);
        rvDocumentList = findViewById(R.id.rvDocumentList);
        etDocumentFilter = findViewById(R.id.etDocumentFilter);

        categoryFilter = getIntent().getStringExtra(EXTRA_CATEGORY);
        if (tvDocListTitle != null) {
            if (categoryFilter != null && !categoryFilter.isEmpty()) {
                tvDocListTitle.setText(categoryFilter);
            } else {
                tvDocListTitle.setText("All Documents");
            }
        }

        if (btnBackDocList != null) {
            btnBackDocList.setOnClickListener(v -> finish());
        }

        if (btnSortDocs != null) {
            btnSortDocs.setOnClickListener(v -> showSortDialog());
        }

        setupRecyclerView();
        setupSearchFilter();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshDocuments();
    }

    private void setupRecyclerView() {
        if (rvDocumentList != null) {
            rvDocumentList.setLayoutManager(new LinearLayoutManager(this));
            documentAdapter = new DocumentAdapter(new ArrayList<>(), document -> {
                Intent intent = new Intent(DocumentListActivity.this, DocumentDetailsActivity.class);
                intent.putExtra(DocumentDetailsActivity.EXTRA_DOCUMENT_ID, document.getId());
                startActivity(intent);
            });
            rvDocumentList.setAdapter(documentAdapter);
        }
    }

    private void setupSearchFilter() {
        if (etDocumentFilter != null) {
            etDocumentFilter.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    currentQuery = s != null ? s.toString().trim() : "";
                    refreshDocuments();
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }
    }

    private void refreshDocuments() {
        List<DocumentModel> results;
        if (currentQuery.isEmpty()) {
            if (categoryFilter != null && !categoryFilter.isEmpty()) {
                results = databaseHelper.getDocumentsByCategory(categoryFilter);
            } else {
                results = databaseHelper.getAllDocuments();
            }
        } else {
            results = databaseHelper.searchDocuments(currentQuery);
            if (categoryFilter != null && !categoryFilter.isEmpty()) {
                results.removeIf(doc -> doc.getCategory() == null || !categoryFilter.equalsIgnoreCase(doc.getCategory()));
            }
        }

        applySort(results);
        displayedDocuments = results;
        if (documentAdapter != null) {
            documentAdapter.updateData(displayedDocuments);
        }
    }

    private void applySort(List<DocumentModel> list) {
        switch (currentSortOption) {
            case 0:
                list.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                break;
            case 1:
                list.sort((a, b) -> Long.compare(a.getCreatedAt(), b.getCreatedAt()));
                break;
            case 2:
                list.sort((a, b) -> {
                    String nameA = a.getDocumentName() != null ? a.getDocumentName() : "";
                    String nameB = b.getDocumentName() != null ? b.getDocumentName() : "";
                    return nameA.compareToIgnoreCase(nameB);
                });
                break;
            case 3:
                list.sort((a, b) -> Long.compare(b.getFileSize(), a.getFileSize()));
                break;
        }
    }

    private void showSortDialog() {
        String[] options = {"Newest First", "Oldest First", "Name (A-Z)", "File Size"};
        new AlertDialog.Builder(this)
                .setTitle("Sort Documents")
                .setSingleChoiceItems(options, currentSortOption, (dialog, which) -> {
                    currentSortOption = which;
                    refreshDocuments();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
