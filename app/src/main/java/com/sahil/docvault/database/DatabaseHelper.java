package com.sahil.docvault.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.sahil.docvault.model.DocumentModel;
import com.sahil.docvault.model.SecuritySettingsModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "docvault.db";
    private static final int DATABASE_VERSION = 2;

    // Table Names
    public static final String TABLE_DOCUMENTS = "documents";
    public static final String TABLE_SECURITY_SETTINGS = "security_settings";

    // Documents Table Columns
    public static final String COLUMN_DOC_ID = "id";
    public static final String COLUMN_DOC_NAME = "document_name";
    public static final String COLUMN_ORIGINAL_FILENAME = "original_filename";
    public static final String COLUMN_CATEGORY = "category";
    public static final String COLUMN_ENCRYPTED_FILE_NAME = "encrypted_file_name";
    public static final String COLUMN_MIME_TYPE = "mime_type";
    public static final String COLUMN_FILE_SIZE = "file_size";
    public static final String COLUMN_DOC_CREATED_AT = "created_at";
    public static final String COLUMN_DOC_UPDATED_AT = "updated_at";

    // Security Settings Table Columns
    public static final String COLUMN_SEC_ID = "id";
    public static final String COLUMN_PIN_HASH = "pin_hash";
    public static final String COLUMN_SALT = "salt";
    public static final String COLUMN_SECURITY_QUESTION = "security_question";
    public static final String COLUMN_SECURITY_ANSWER_HASH = "security_answer_hash";
    public static final String COLUMN_SECURITY_ANSWER_SALT = "security_answer_salt";
    public static final String COLUMN_SEC_CREATED_AT = "created_at";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String CREATE_DOCUMENTS_TABLE = "CREATE TABLE " + TABLE_DOCUMENTS + "("
                + COLUMN_DOC_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_DOC_NAME + " TEXT NOT NULL, "
                + COLUMN_ORIGINAL_FILENAME + " TEXT, "
                + COLUMN_CATEGORY + " TEXT, "
                + COLUMN_ENCRYPTED_FILE_NAME + " TEXT NOT NULL, "
                + COLUMN_MIME_TYPE + " TEXT, "
                + COLUMN_FILE_SIZE + " INTEGER, "
                + COLUMN_DOC_CREATED_AT + " INTEGER, "
                + COLUMN_DOC_UPDATED_AT + " INTEGER"
                + ")";

        String CREATE_SECURITY_SETTINGS_TABLE = "CREATE TABLE " + TABLE_SECURITY_SETTINGS + "("
                + COLUMN_SEC_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_PIN_HASH + " TEXT NOT NULL, "
                + COLUMN_SALT + " TEXT NOT NULL, "
                + COLUMN_SECURITY_QUESTION + " TEXT, "
                + COLUMN_SECURITY_ANSWER_HASH + " TEXT, "
                + COLUMN_SECURITY_ANSWER_SALT + " TEXT, "
                + COLUMN_SEC_CREATED_AT + " INTEGER"
                + ")";

        db.execSQL(CREATE_DOCUMENTS_TABLE);
        db.execSQL(CREATE_SECURITY_SETTINGS_TABLE);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_SECURITY_SETTINGS + " ADD COLUMN " + COLUMN_SECURITY_QUESTION + " TEXT");
            db.execSQL("ALTER TABLE " + TABLE_SECURITY_SETTINGS + " ADD COLUMN " + COLUMN_SECURITY_ANSWER_HASH + " TEXT");
            db.execSQL("ALTER TABLE " + TABLE_SECURITY_SETTINGS + " ADD COLUMN " + COLUMN_SECURITY_ANSWER_SALT + " TEXT");
        }
    }

    // --- Document CRUD Methods ---

    public long insertDocument(DocumentModel doc) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_DOC_NAME, doc.getDocumentName());
        values.put(COLUMN_ORIGINAL_FILENAME, doc.getOriginalFilename());
        values.put(COLUMN_CATEGORY, doc.getCategory());
        values.put(COLUMN_ENCRYPTED_FILE_NAME, doc.getEncryptedFileName());
        values.put(COLUMN_MIME_TYPE, doc.getMimeType());
        values.put(COLUMN_FILE_SIZE, doc.getFileSize());
        long now = System.currentTimeMillis();
        values.put(COLUMN_DOC_CREATED_AT, doc.getCreatedAt() > 0 ? doc.getCreatedAt() : now);
        values.put(COLUMN_DOC_UPDATED_AT, doc.getUpdatedAt() > 0 ? doc.getUpdatedAt() : now);

        return db.insert(TABLE_DOCUMENTS, null, values);
    }

    public List<DocumentModel> getAllDocuments() {
        List<DocumentModel> documentList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_DOCUMENTS + " ORDER BY " + COLUMN_DOC_CREATED_AT + " DESC";
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(selectQuery, null)) {
            if (cursor.moveToFirst()) {
                do {
                    documentList.add(cursorToDocument(cursor));
                } while (cursor.moveToNext());
            }
        }
        return documentList;
    }

    public List<DocumentModel> getDocumentsByCategory(String category) {
        List<DocumentModel> documentList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_DOCUMENTS + " WHERE " + COLUMN_CATEGORY + " = ? ORDER BY " + COLUMN_DOC_CREATED_AT + " DESC";
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(selectQuery, new String[]{category})) {
            if (cursor.moveToFirst()) {
                do {
                    documentList.add(cursorToDocument(cursor));
                } while (cursor.moveToNext());
            }
        }
        return documentList;
    }

    public List<DocumentModel> searchDocuments(String query) {
        List<DocumentModel> documentList = new ArrayList<>();
        String selectQuery = "SELECT * FROM " + TABLE_DOCUMENTS + " WHERE "
                + COLUMN_DOC_NAME + " LIKE ? OR "
                + COLUMN_ORIGINAL_FILENAME + " LIKE ? OR "
                + COLUMN_CATEGORY + " LIKE ? "
                + "ORDER BY " + COLUMN_DOC_CREATED_AT + " DESC";
        String searchPattern = "%" + query + "%";
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(selectQuery, new String[]{searchPattern, searchPattern, searchPattern})) {
            if (cursor.moveToFirst()) {
                do {
                    documentList.add(cursorToDocument(cursor));
                } while (cursor.moveToNext());
            }
        }
        return documentList;
    }

    public int updateDocument(DocumentModel doc) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_DOC_NAME, doc.getDocumentName());
        values.put(COLUMN_ORIGINAL_FILENAME, doc.getOriginalFilename());
        values.put(COLUMN_CATEGORY, doc.getCategory());
        values.put(COLUMN_ENCRYPTED_FILE_NAME, doc.getEncryptedFileName());
        values.put(COLUMN_MIME_TYPE, doc.getMimeType());
        values.put(COLUMN_FILE_SIZE, doc.getFileSize());
        values.put(COLUMN_DOC_UPDATED_AT, System.currentTimeMillis());

        return db.update(TABLE_DOCUMENTS, values, COLUMN_DOC_ID + " = ?", new String[]{String.valueOf(doc.getId())});
    }

    public boolean deleteDocument(long id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_DOCUMENTS, COLUMN_DOC_ID + " = ?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public DocumentModel getDocumentById(long id) {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_DOCUMENTS, null,
                COLUMN_DOC_ID + " = ?", new String[]{String.valueOf(id)},
                null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursorToDocument(cursor);
            }
        }
        return null;
    }

    public int getDocumentCount() {
        String countQuery = "SELECT COUNT(*) FROM " + TABLE_DOCUMENTS;
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(countQuery, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }
        return 0;
    }

    public Map<String, Integer> getCategoryCounts() {
        Map<String, Integer> counts = new HashMap<>();
        String query = "SELECT " + COLUMN_CATEGORY + ", COUNT(*) FROM " + TABLE_DOCUMENTS + " GROUP BY " + COLUMN_CATEGORY;
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(query, null)) {
            if (cursor.moveToFirst()) {
                do {
                    String category = cursor.isNull(0) ? "Uncategorized" : cursor.getString(0);
                    int count = cursor.getInt(1);
                    counts.put(category, count);
                } while (cursor.moveToNext());
            }
        }
        return counts;
    }

    // --- Security Settings Methods ---

    public SecuritySettingsModel getPinSettings() {
        SQLiteDatabase db = this.getReadableDatabase();
        try (Cursor cursor = db.query(TABLE_SECURITY_SETTINGS, null,
                null, null, null, null, COLUMN_SEC_ID + " DESC", "1")) {
            if (cursor != null && cursor.moveToFirst()) {
                return cursorToSecuritySettings(cursor);
            }
        }
        return null;
    }

    public long savePinSettings(String pinHash, String salt) {
        return savePinSettings(pinHash, salt, null, null, null);
    }

    public long savePinSettings(String pinHash, String salt, String question, String answerHash, String answerSalt) {
        SQLiteDatabase db = this.getWritableDatabase();
        // Clear existing security settings to ensure single PIN record
        db.delete(TABLE_SECURITY_SETTINGS, null, null);

        ContentValues values = new ContentValues();
        values.put(COLUMN_PIN_HASH, pinHash);
        values.put(COLUMN_SALT, salt);
        values.put(COLUMN_SECURITY_QUESTION, question);
        values.put(COLUMN_SECURITY_ANSWER_HASH, answerHash);
        values.put(COLUMN_SECURITY_ANSWER_SALT, answerSalt);
        values.put(COLUMN_SEC_CREATED_AT, System.currentTimeMillis());

        return db.insert(TABLE_SECURITY_SETTINGS, null, values);
    }

    public int updateSecurityQuestion(long id, String question, String answerHash, String answerSalt) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_SECURITY_QUESTION, question);
        values.put(COLUMN_SECURITY_ANSWER_HASH, answerHash);
        values.put(COLUMN_SECURITY_ANSWER_SALT, answerSalt);

        return db.update(TABLE_SECURITY_SETTINGS, values, COLUMN_SEC_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public int updatePinSettings(long id, String pinHash, String salt) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_PIN_HASH, pinHash);
        values.put(COLUMN_SALT, salt);

        return db.update(TABLE_SECURITY_SETTINGS, values, COLUMN_SEC_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public int updatePinSettings(String pinHash, String salt) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COLUMN_PIN_HASH, pinHash);
        values.put(COLUMN_SALT, salt);

        return db.update(TABLE_SECURITY_SETTINGS, values, null, null);
    }

    public void clearAllData() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_DOCUMENTS, null, null);
            db.delete(TABLE_SECURITY_SETTINGS, null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // --- Helper Mapping Methods ---

    private DocumentModel cursorToDocument(Cursor cursor) {
        DocumentModel doc = new DocumentModel();
        doc.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DOC_ID)));
        doc.setDocumentName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DOC_NAME)));
        doc.setOriginalFilename(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ORIGINAL_FILENAME)));
        doc.setCategory(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_CATEGORY)));
        doc.setEncryptedFileName(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ENCRYPTED_FILE_NAME)));
        doc.setMimeType(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_MIME_TYPE)));
        doc.setFileSize(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_FILE_SIZE)));
        doc.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DOC_CREATED_AT)));
        doc.setUpdatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DOC_UPDATED_AT)));
        return doc;
    }

    private SecuritySettingsModel cursorToSecuritySettings(Cursor cursor) {
        SecuritySettingsModel settings = new SecuritySettingsModel();
        settings.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SEC_ID)));
        settings.setPinHash(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PIN_HASH)));
        settings.setSalt(cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_SALT)));
        int qIdx = cursor.getColumnIndex(COLUMN_SECURITY_QUESTION);
        int hIdx = cursor.getColumnIndex(COLUMN_SECURITY_ANSWER_HASH);
        int sIdx = cursor.getColumnIndex(COLUMN_SECURITY_ANSWER_SALT);
        if (qIdx != -1) settings.setSecurityQuestion(cursor.getString(qIdx));
        if (hIdx != -1) settings.setSecurityAnswerHash(cursor.getString(hIdx));
        if (sIdx != -1) settings.setSecurityAnswerSalt(cursor.getString(sIdx));
        settings.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_SEC_CREATED_AT)));
        return settings;
    }
}
