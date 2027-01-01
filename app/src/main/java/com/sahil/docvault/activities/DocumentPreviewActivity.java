package com.sahil.docvault.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.sahil.docvault.R;
import com.sahil.docvault.database.DatabaseHelper;
import com.sahil.docvault.model.DocumentModel;
import com.sahil.docvault.storage.StorageManager;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DocumentPreviewActivity extends AppCompatActivity {

    public static final String EXTRA_DOCUMENT_ID = "document_id";
    private static final int MAX_TEXT_PREVIEW_CHARS = 100_000;
    private static final int MAX_IMAGE_DIMENSION = 2048;

    private ImageView btnBackPreview, btnShareDoc, ivPreviewImage;
    private TextView tvPreviewTitle, tvTextPreviewContent;
    private ScrollView svTextPreview;
    private View layoutPdfPreview;
    private Button btnOpenExternalPdf;

    private DatabaseHelper databaseHelper;
    private StorageManager storageManager;
    private DocumentModel currentDocument;
    private File tempPreviewFile;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_preview);

        databaseHelper = new DatabaseHelper(this);
        storageManager = new StorageManager(this);

        long docId = getIntent().getLongExtra(EXTRA_DOCUMENT_ID, -1);

        btnBackPreview = findViewById(R.id.btnBackPreview);
        btnShareDoc = findViewById(R.id.btnShareDoc);
        ivPreviewImage = findViewById(R.id.ivPreviewImage);
        tvPreviewTitle = findViewById(R.id.tvPreviewTitle);
        tvTextPreviewContent = findViewById(R.id.tvTextPreviewContent);
        svTextPreview = findViewById(R.id.svTextPreview);
        layoutPdfPreview = findViewById(R.id.layoutPdfPreview);
        btnOpenExternalPdf = findViewById(R.id.btnOpenExternalPdf);

        btnBackPreview.setOnClickListener(v -> finish());
        btnShareDoc.setEnabled(false);

        loadDocumentAndPreview(docId);
    }

    private void loadDocumentAndPreview(long docId) {
        if (docId == -1) {
            Toast.makeText(this, "Invalid document ID.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        currentDocument = databaseHelper.getDocumentById(docId);
        if (currentDocument == null) {
            Toast.makeText(this, "Document not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        tvPreviewTitle.setText(currentDocument.getDocumentName());

        executor.execute(() -> {
            try {
                File decryptedFile = storageManager.createTempPreviewFile(
                        currentDocument.getEncryptedFileName(),
                        currentDocument.getMimeType()
                );

                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    tempPreviewFile = decryptedFile;
                    btnShareDoc.setEnabled(true);
                    btnShareDoc.setOnClickListener(v -> shareDocument(tempPreviewFile, currentDocument.getMimeType()));
                    displayPreviewContent(currentDocument.getMimeType(), tempPreviewFile);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }
                    Toast.makeText(this, "Error preparing preview: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    finish();
                });
            }
        });
    }

    private void displayPreviewContent(String mimeType, File file) {
        String type = mimeType != null ? mimeType.toLowerCase() : "";

        if (type.contains("image")) {
            ivPreviewImage.setVisibility(View.VISIBLE);
            svTextPreview.setVisibility(View.GONE);
            layoutPdfPreview.setVisibility(View.GONE);

            Bitmap bitmap = decodeSampledBitmap(file.getAbsolutePath());
            if (bitmap != null) {
                ivPreviewImage.setImageBitmap(bitmap);
            } else {
                ivPreviewImage.setImageResource(android.R.drawable.ic_menu_gallery);
                Toast.makeText(this, "Unable to render image preview.", Toast.LENGTH_SHORT).show();
            }
        } else if (type.contains("text")) {
            ivPreviewImage.setVisibility(View.GONE);
            svTextPreview.setVisibility(View.VISIBLE);
            layoutPdfPreview.setVisibility(View.GONE);

            StringBuilder textContent = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null && textContent.length() < MAX_TEXT_PREVIEW_CHARS) {
                    textContent.append(line).append("\n");
                }
                if (textContent.length() >= MAX_TEXT_PREVIEW_CHARS) {
                    textContent.append("\n... [Preview truncated]");
                }
            } catch (Exception e) {
                textContent.append("Error reading text content: ").append(e.getMessage());
            }
            tvTextPreviewContent.setText(textContent.toString());
        } else {
            ivPreviewImage.setVisibility(View.GONE);
            svTextPreview.setVisibility(View.GONE);
            layoutPdfPreview.setVisibility(View.VISIBLE);

            btnOpenExternalPdf.setText(type.contains("pdf") ? "Open PDF Viewer" : "Open Document");
            btnOpenExternalPdf.setOnClickListener(v -> {
                try {
                    Uri fileUri = FileProvider.getUriForFile(
                            this,
                            getPackageName() + ".fileprovider",
                            file
                    );
                    Intent intent = new Intent(Intent.ACTION_VIEW);
                    intent.setDataAndType(fileUri, mimeType != null ? mimeType : "*/*");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(this, "No app found to open this document type.", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private Bitmap decodeSampledBitmap(String path) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, bounds);

            int inSampleSize = 1;
            int width = bounds.outWidth;
            int height = bounds.outHeight;
            while (width / inSampleSize > MAX_IMAGE_DIMENSION || height / inSampleSize > MAX_IMAGE_DIMENSION) {
                inSampleSize *= 2;
            }

            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = inSampleSize;
            return BitmapFactory.decodeFile(path, options);
        } catch (OutOfMemoryError | Exception e) {
            return null;
        }
    }

    private void shareDocument(File file, String mimeType) {
        try {
            Uri fileUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mimeType != null ? mimeType : "*/*");
            intent.putExtra(Intent.EXTRA_STREAM, fileUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(intent, "Share Document"));
        } catch (Exception e) {
            Toast.makeText(this, "Error sharing document: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
