package com.sahil.docvault.model;

public class DocumentModel {
    private long id;
    private String documentName;
    private String originalFilename;
    private String category;
    private String encryptedFileName;
    private String mimeType;
    private long fileSize;
    private long createdAt;
    private long updatedAt;

    public DocumentModel() {
    }

    public DocumentModel(long id, String documentName, String originalFilename, String category,
                         String encryptedFileName, String mimeType, long fileSize, long createdAt, long updatedAt) {
        this.id = id;
        this.documentName = documentName;
        this.originalFilename = originalFilename;
        this.category = category;
        this.encryptedFileName = encryptedFileName;
        this.mimeType = mimeType;
        this.fileSize = fileSize;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getDocumentName() { return documentName; }
    public void setDocumentName(String documentName) { this.documentName = documentName; }

    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getEncryptedFileName() { return encryptedFileName; }
    public void setEncryptedFileName(String encryptedFileName) { this.encryptedFileName = encryptedFileName; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
