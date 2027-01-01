package com.sahil.docvault.storage;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.sahil.docvault.security.SecurityManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;

public class StorageManager {
    private static final String TAG = "StorageManager";
    public static final long MAX_FILE_SIZE_BYTES = 50L * 1024L * 1024L; // 50 MB
    private final Context context;
    private final SecurityManager securityManager;

    public StorageManager(Context context) {
        this.context = context.getApplicationContext();
        this.securityManager = new SecurityManager();
    }

    public StorageManager(Context context, SecurityManager securityManager) {
        this.context = context.getApplicationContext();
        this.securityManager = securityManager;
    }

    /**
     * Saves document data from an InputStream into app's private internal storage, encrypted via SecurityManager.
     * Returns the unique encrypted file name.
     */
    public String saveDocument(InputStream inputStream) throws Exception {
        byte[] plaintextBytes = readAllBytes(inputStream);
        byte[] encryptedBytes = securityManager.encrypt(plaintextBytes);

        String encryptedFileName = UUID.randomUUID().toString() + ".enc";
        File file = new File(context.getFilesDir(), encryptedFileName);

        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(encryptedBytes);
        }

        return encryptedFileName;
    }

    /**
     * Saves document data from a content Uri into app's private internal storage, encrypted via SecurityManager.
     */
    public String saveDocument(Uri sourceUri) throws Exception {
        try (InputStream is = context.getContentResolver().openInputStream(sourceUri)) {
            if (is == null) {
                throw new IllegalArgumentException("Unable to open input stream from URI: " + sourceUri);
            }
            return saveDocument(is);
        }
    }

    /**
     * Saves raw byte array document into app's private internal storage, encrypted via SecurityManager.
     */
    public String saveDocument(byte[] plaintextBytes) throws Exception {
        byte[] encryptedBytes = securityManager.encrypt(plaintextBytes);
        String encryptedFileName = UUID.randomUUID().toString() + ".enc";
        File file = new File(context.getFilesDir(), encryptedFileName);

        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(encryptedBytes);
        }

        return encryptedFileName;
    }

    /**
     * Loads and decrypts a document given its encrypted file name.
     */
    public byte[] loadDocument(String encryptedFileName) throws Exception {
        File file = new File(context.getFilesDir(), encryptedFileName);
        if (!file.exists()) {
            throw new java.io.FileNotFoundException("Encrypted document file not found: " + encryptedFileName);
        }

        byte[] encryptedBytes;
        try (FileInputStream fis = new FileInputStream(file)) {
            encryptedBytes = readAllBytes(fis);
        }

        return securityManager.decrypt(encryptedBytes);
    }

    /**
     * Creates a temporary cache file containing the decrypted document for preview or sharing purposes.
     */
    public File createTempPreviewFile(String encryptedFileName, String mimeType) throws Exception {
        clearPreviewCache();
        byte[] decryptedBytes = loadDocument(encryptedFileName);

        // Determine file extension from mimeType or default to .tmp
        String suffix = ".tmp";
        if (mimeType != null) {
            if (mimeType.contains("pdf")) suffix = ".pdf";
            else if (mimeType.contains("image/jpeg") || mimeType.contains("jpg")) suffix = ".jpg";
            else if (mimeType.contains("image/png")) suffix = ".png";
            else if (mimeType.contains("text")) suffix = ".txt";
        }

        File cacheDir = new File(context.getCacheDir(), "previews");
        if (!cacheDir.exists()) {
            cacheDir.mkdirs();
        }

        File tempFile = File.createTempFile("preview_", suffix, cacheDir);
        tempFile.deleteOnExit();

        try (FileOutputStream fos = new FileOutputStream(tempFile)) {
            fos.write(decryptedBytes);
        }

        return tempFile;
    }

    /**
     * Deletes all temporary decrypted preview files from the cache directory.
     */
    public void clearPreviewCache() {
        File cacheDir = new File(context.getCacheDir(), "previews");
        if (cacheDir.exists() && cacheDir.isDirectory()) {
            File[] files = cacheDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (!f.delete()) {
                        Log.w(TAG, "Failed to delete temp preview file: " + f.getName());
                    }
                }
            }
        }
    }

    /**
     * Safely deletes all encrypted files inside internal files storage.
     */
    public void clearAllVaultFiles() {
        File filesDir = context.getFilesDir();
        if (filesDir != null && filesDir.exists() && filesDir.isDirectory()) {
            File[] files = filesDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile() && f.getName().endsWith(".enc")) {
                        if (!f.delete()) {
                            Log.w(TAG, "Failed to delete vault file: " + f.getName());
                        }
                    }
                }
            }
        }
        clearPreviewCache();
    }

    /**
     * Returns total bytes used by encrypted vault documents.
     */
    public long getTotalVaultStorageBytes() {
        long totalSize = 0;
        File filesDir = context.getFilesDir();
        if (filesDir != null && filesDir.exists() && filesDir.isDirectory()) {
            File[] files = filesDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isFile()) {
                        totalSize += f.length();
                    }
                }
            }
        }
        return totalSize;
    }

    /**
     * Deletes the encrypted document file from internal storage.
     */
    public boolean deleteDocumentFile(String encryptedFileName) {
        if (encryptedFileName == null || encryptedFileName.isEmpty()) {
            return false;
        }
        File file = new File(context.getFilesDir(), encryptedFileName);
        if (file.exists()) {
            return file.delete();
        }
        return false;
    }

    private byte[] readAllBytes(InputStream inputStream) throws Exception {
        try (java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream()) {
            int nRead;
            long totalRead = 0;
            byte[] data = new byte[16384];
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                totalRead += nRead;
                if (totalRead > MAX_FILE_SIZE_BYTES) {
                    throw new IllegalArgumentException("File exceeds the maximum allowed size of 50 MB.");
                }
                buffer.write(data, 0, nRead);
            }
            return buffer.toByteArray();
        }
    }
}
