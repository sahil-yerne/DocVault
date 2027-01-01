package com.sahil.docvault.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.DocumentModel;
import com.sahil.docvault.storage.StorageManager;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DocumentDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_DOCUMENT_ID = "document_id";

    private ImageView btnBackDetails;
    private TextView tvDetailName, tvDetailFilename, tvDetailCategory, tvDetailSize, tvDetailDate;
    private Button btnPreviewDoc, btnRenameDoc, btnChangeCategory, btnDeleteDoc;

    private DatabaseHelper databaseHelper;
    private StorageManager storageManager;
    private long documentId = -1;
    private DocumentModel currentDocument;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_details);

        databaseHelper = new DatabaseHelper(this);
        storageManager = new StorageManager(this);

        documentId = getIntent().getLongExtra(EXTRA_DOCUMENT_ID, -1);

        btnBackDetails = findViewById(R.id.btnBackDetails);
        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailFilename = findViewById(R.id.tvDetailFilename);
        tvDetailCategory = findViewById(R.id.tvDetailCategory);
        tvDetailSize = findViewById(R.id.tvDetailSize);
        tvDetailDate = findViewById(R.id.tvDetailDate);

        btnPreviewDoc = findViewById(R.id.btnPreviewDoc);
        btnRenameDoc = findViewById(R.id.btnRenameDoc);
        btnChangeCategory = findViewById(R.id.btnChangeCategory);
        btnDeleteDoc = findViewById(R.id.btnDeleteDoc);

        btnBackDetails.setOnClickListener(v -> finish());

        loadDocumentDetails();

        btnPreviewDoc.setOnClickListener(v -> {
            if (currentDocument != null) {
                Intent intent = new Intent(DocumentDetailsActivity.this, DocumentPreviewActivity.class);
                intent.putExtra(DocumentPreviewActivity.EXTRA_DOCUMENT_ID, currentDocument.getId());
                startActivity(intent);
            }
        });

        btnRenameDoc.setOnClickListener(v -> showRenameDialog());
        btnChangeCategory.setOnClickListener(v -> showChangeCategoryDialog());
        btnDeleteDoc.setOnClickListener(v -> showDeleteConfirmationDialog());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDocumentDetails();
    }

    private void loadDocumentDetails() {
        if (documentId == -1) {
            Toast.makeText(this, "Invalid document ID.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentDocument = databaseHelper.getDocumentById(documentId);
        if (currentDocument == null) {
            Toast.makeText(this, "Document not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvDetailName.setText(currentDocument.getDocumentName());
        tvDetailFilename.setText(currentDocument.getOriginalFilename() != null ? currentDocument.getOriginalFilename() : "N/A");
        tvDetailCategory.setText(currentDocument.getCategory() != null ? currentDocument.getCategory() : "Uncategorized");
        tvDetailSize.setText(formatFileSize(currentDocument.getFileSize()));
        tvDetailDate.setText(formatDate(currentDocument.getCreatedAt()));
    }

    private void showRenameDialog() {
        if (currentDocument == null) return;

        EditText input = new EditText(this);
        input.setText(currentDocument.getDocumentName());
        input.setSelection(input.getText().length());
        int padding = (int) (20 * getResources().getDisplayMetrics().density);
        input.setPadding(padding, padding / 2, padding, padding / 2);

        new AlertDialog.Builder(this)
                .setTitle("Rename Document")
                .setView(input)
                .setPositiveButton("Save", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (newName.isEmpty()) {
                        Toast.makeText(this, "Document name cannot be empty.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    currentDocument.setDocumentName(newName);
                    currentDocument.setUpdatedAt(System.currentTimeMillis());
                    int rows = databaseHelper.updateDocument(currentDocument);
                    if (rows > 0) {
                        Toast.makeText(this, "Document renamed successfully.", Toast.LENGTH_SHORT).show();
                        loadDocumentDetails();
                    } else {
                        Toast.makeText(this, "Failed to rename document.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showChangeCategoryDialog() {
        if (currentDocument == null) return;

        String[] categories = {"Identity", "Financial", "Medical", "Legal", "Personal", "Work"};
        int selectedIndex = 0;
        for (int i = 0; i < categories.length; i++) {
            if (categories[i].equalsIgnoreCase(currentDocument.getCategory())) {
                selectedIndex = i;
                break;
            }
        }

        final int[] chosenIndex = {selectedIndex};

        new AlertDialog.Builder(this)
                .setTitle("Change Category")
                .setSingleChoiceItems(categories, selectedIndex, (dialog, which) -> chosenIndex[0] = which)
                .setPositiveButton("Update", (dialog, which) -> {
                    String newCategory = categories[chosenIndex[0]];
                    currentDocument.setCategory(newCategory);
                    currentDocument.setUpdatedAt(System.currentTimeMillis());
                    int rows = databaseHelper.updateDocument(currentDocument);
                    if (rows > 0) {
                        Toast.makeText(this, "Category updated successfully.", Toast.LENGTH_SHORT).show();
                        loadDocumentDetails();
                    } else {
                        Toast.makeText(this, "Failed to update category.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showDeleteConfirmationDialog() {
        if (currentDocument == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Delete Document")
                .setMessage("Are you sure you want to delete '" + currentDocument.getDocumentName() + "'? This will permanently remove the encrypted file from storage.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // Delete DB record first, then encrypted file from storage
                    boolean dbDeleted = databaseHelper.deleteDocument(currentDocument.getId());
                    if (dbDeleted) {
                        storageManager.deleteDocumentFile(currentDocument.getEncryptedFileName());
                        Toast.makeText(this, "Document deleted successfully.", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(this, "Error deleting document from database.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String formatFileSize(long sizeBytes) {
        if (sizeBytes <= 0) return "0 KB";
        double kb = sizeBytes / 1024.0;
        if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.getDefault(), "%.1f MB", mb);
    }

    private String formatDate(long timestamp) {
        if (timestamp <= 0) return "";
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM dd, yyyy 'at' HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
