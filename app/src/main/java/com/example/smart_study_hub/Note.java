package com.example.smart_study_hub;

import com.google.firebase.Timestamp;

public class Note {
    private String id;
    private String uploaderId;
    private String uploaderName;
    private int semester;
    private String branch;
    private String subject;
    private String title;
    private String description;
    private String fileUrl;
    private String fileType;
    private Object uploadTimestamp;
    private int downloadCount;

    public Note() {} // Required for Firestore

    public Note(String id, String uploaderId, String uploaderName, int semester, String branch, String subject, String title, String description, String fileUrl, String fileType, long uploadTimestamp) {
        this.id = id;
        this.uploaderId = uploaderId;
        this.uploaderName = uploaderName;
        this.semester = semester;
        this.branch = branch;
        this.subject = subject;
        this.title = title;
        this.description = description;
        this.fileUrl = fileUrl;
        this.fileType = fileType;
        this.uploadTimestamp = uploadTimestamp;
        this.downloadCount = 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUploaderId() { return uploaderId; }
    public String getUploaderName() { return uploaderName; }
    public int getSemester() { return semester; }
    public String getBranch() { return branch; }
    public String getSubject() { return subject; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getFileUrl() { return fileUrl; }
    public String getFileType() { return fileType; }
    public long getUploadTimestamp() {
        if (uploadTimestamp instanceof Timestamp) {
            return ((Timestamp) uploadTimestamp).toDate().getTime();
        }
        if (uploadTimestamp instanceof Number) {
            return ((Number) uploadTimestamp).longValue();
        }
        return System.currentTimeMillis();
    }
    public int getDownloadCount() { return downloadCount; }
}
