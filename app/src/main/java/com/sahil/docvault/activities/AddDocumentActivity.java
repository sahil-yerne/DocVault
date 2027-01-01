package com.sahil.docvault.activities;

import android.app.Activity;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.DocumentModel;
import com.sahil.docvault.storage.StorageManager;

import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AddDocumentActivity extends AppCompatActivity {

    private ImageView btnCloseAdd;
    private TextView tvSelectedFile, tvFileSize;
    private Button btnPickFile, btnSaveDocument;
    private EditText etDocNameInput;
    private Spinner spinnerCategory;

    private Uri selectedFileUri;
    private String selectedFileName;
    private long selectedFileSize;
    private String selectedMimeType;

    private DatabaseHelper databaseHelper;
    private StorageManager storageManager;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private boolean isSaving = false;

    private final ActivityResultLauncher<Intent> filePickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    if (uri != null) {
                        processSelectedFile(uri);
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_document);

        databaseHelper = new DatabaseHelper(this);
        storageManager = new StorageManager(this);

        btnCloseAdd = findViewById(R.id.btnCloseAdd);
        tvSelectedFile = findViewById(R.id.tvSelectedFile);
        tvFileSize = findViewById(R.id.tvFileSize);
        btnPickFile = findViewById(R.id.btnPickFile);
        btnSaveDocument = findViewById(R.id.btnSaveDocument);
        etDocNameInput = findViewById(R.id.etDocNameInput);
        spinnerCategory = findViewById(R.id.spinnerCategory);

        setupSpinner();

        btnCloseAdd.setOnClickListener(v -> finish());
        btnPickFile.setOnClickListener(v -> openFilePicker());
        btnSaveDocument.setOnClickListener(v -> saveDocumentToVault());
    }

    private void setupSpinner() {
        String[] categories = {"Identity", "Financial", "Medical", "Legal", "Personal", "Work"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, categories);
        spinnerCategory.setAdapter(adapter);
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/pdf",
                "image/jpeg",
                "image/png",
                "text/plain"
        });
        filePickerLauncher.launch(intent);
    }

    private void resetSelection() {
        selectedFileUri = null;
        selectedFileName = null;
        selectedFileSize = 0;
        selectedMimeType = null;
        tvSelectedFile.setText("No file selected");
        tvFileSize.setText("Supports PDF, Images, Text (Max 50MB)");
    }

    private void processSelectedFile(Uri uri) {
        resetSelection();
        try {
            selectedFileName = uri.getLastPathSegment();
            selectedMimeType = getContentResolver().getType(uri);

            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    int sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE);
                    if (nameIndex != -1 && !cursor.isNull(nameIndex)) {
                        selectedFileName = cursor.getString(nameIndex);
                    }
                    if (sizeIndex != -1 && !cursor.isNull(sizeIndex)) {
                        selectedFileSize = cursor.getLong(sizeIndex);
                    }
                }
            }

            if (selectedMimeType == null || (!selectedMimeType.contains("pdf") && !selectedMimeType.contains("image") && !selectedMimeType.contains("text"))) {
                Toast.makeText(this, "Unsupported file type. Please select PDF, JPEG, PNG, or Text file.", Toast.LENGTH_LONG).show();
                resetSelection();
                return;
            }

            if (selectedFileSize > StorageManager.MAX_FILE_SIZE_BYTES) {
                Toast.makeText(this, "File exceeds the 50 MB maximum limit.", Toast.LENGTH_LONG).show();
                resetSelection();
                return;
            }

            if (selectedFileSize <= 0) {
                try (InputStream is = getContentResolver().openInputStream(uri)) {
                    if (is == null) {
                        Toast.makeText(this, "Selected file is inaccessible or empty.", Toast.LENGTH_SHORT).show();
                        resetSelection();
                        return;
                    }
                }
            }

            selectedFileUri = uri;
            tvSelectedFile.setText(selectedFileName != null ? selectedFileName : "Selected File");
            tvFileSize.setText(selectedFileSize > 0 ? formatFileSize(selectedFileSize) + " • Ready" : "Ready to encrypt");
            if (etDocNameInput.getText().toString().trim().isEmpty() && selectedFileName != null) {
                int dotIndex = selectedFileName.lastIndexOf('.');
                String defaultName = dotIndex > 0 ? selectedFileName.substring(0, dotIndex) : selectedFileName;
                etDocNameInput.setText(defaultName);
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error processing file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            resetSelection();
        }
    }

    private void saveDocumentToVault() {
        if (isSaving) {
            return;
        }
        if (selectedFileUri == null) {
            Toast.makeText(this, "Please select a valid file to encrypt and store.", Toast.LENGTH_SHORT).show();
            return;
        }

        String docName = etDocNameInput.getText().toString().trim();
        if (docName.isEmpty()) {
            docName = selectedFileName != null ? selectedFileName : "Untitled Document";
        }

        String category = spinnerCategory.getSelectedItem() != null ? spinnerCategory.getSelectedItem().toString() : "Personal";
        final Uri uriToSave = selectedFileUri;
        final String finalDocName = docName;
        final String finalOriginalName = selectedFileName;
        final String finalMimeType = selectedMimeType;
        final long finalFileSize = selectedFileSize;

        isSaving = true;
        btnSaveDocument.setEnabled(false);
        btnSaveDocument.setText("Encrypting & Saving...");

        executor.execute(() -> {
            String encryptedFileName = null;
            try {
                encryptedFileName = storageManager.saveDocument(uriToSave);

                long recordedSize = finalFileSize;
                if (recordedSize <= 0) {
                    java.io.File savedFile = new java.io.File(getFilesDir(), encryptedFileName);
                    recordedSize = Math.max(0, savedFile.length() - 28); // approximate plaintext (minus GCM IV + tag)
                }

                DocumentModel doc = new DocumentModel();
                doc.setDocumentName(finalDocName);
                doc.setOriginalFilename(finalOriginalName);
                doc.setCategory(category);
                doc.setEncryptedFileName(encryptedFileName);
                doc.setMimeType(finalMimeType);
                doc.setFileSize(recordedSize);
                long now = System.currentTimeMillis();
                doc.setCreatedAt(now);
                doc.setUpdatedAt(now);

                long rowId = databaseHelper.insertDocument(doc);
                if (rowId != -1) {
                    runOnUiThread(() -> {
                        Toast.makeText(this, "Document saved securely to vault!", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                } else {
                    storageManager.deleteDocumentFile(encryptedFileName);
                    runOnUiThread(() -> {
                        isSaving = false;
                        btnSaveDocument.setEnabled(true);
                        btnSaveDocument.setText("Save to Vault");
                        Toast.makeText(this, "Failed to save document metadata.", Toast.LENGTH_SHORT).show();
                    });
                }
            } catch (Exception e) {
                if (encryptedFileName != null) {
                    storageManager.deleteDocumentFile(encryptedFileName);
                }
                runOnUiThread(() -> {
                    isSaving = false;
                    btnSaveDocument.setEnabled(true);
                    btnSaveDocument.setText("Save to Vault");
                    Toast.makeText(this, "Error saving document: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private String formatFileSize(long sizeBytes) {
        if (sizeBytes <= 0) return "0 KB";
        double kb = sizeBytes / 1024.0;
        if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(Locale.getDefault(), "%.1f MB", mb);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
