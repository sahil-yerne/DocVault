package com.sahil.docvault.model;

public class SecuritySettingsModel {
    private long id;
    private String pinHash;
    private String salt;
    private String securityQuestion;
    private String securityAnswerHash;
    private String securityAnswerSalt;
    private long createdAt;

    public SecuritySettingsModel() {
    }

    public SecuritySettingsModel(long id, String pinHash, String salt, long createdAt) {
        this.id = id;
        this.pinHash = pinHash;
        this.salt = salt;
        this.createdAt = createdAt;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getPinHash() { return pinHash; }
    public void setPinHash(String pinHash) { this.pinHash = pinHash; }

    public String getSalt() { return salt; }
    public void setSalt(String salt) { this.salt = salt; }

    public String getSecurityQuestion() { return securityQuestion; }
    public void setSecurityQuestion(String securityQuestion) { this.securityQuestion = securityQuestion; }

    public String getSecurityAnswerHash() { return securityAnswerHash; }
    public void setSecurityAnswerHash(String securityAnswerHash) { this.securityAnswerHash = securityAnswerHash; }

    public String getSecurityAnswerSalt() { return securityAnswerSalt; }
    public void setSecurityAnswerSalt(String securityAnswerSalt) { this.securityAnswerSalt = securityAnswerSalt; }

    public boolean hasSecurityQuestion() {
        return securityQuestion != null && !securityQuestion.trim().isEmpty()
                && securityAnswerHash != null && !securityAnswerHash.isEmpty()
                && securityAnswerSalt != null && !securityAnswerSalt.isEmpty();
    }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
