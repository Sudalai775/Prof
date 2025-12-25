package com.professor.attendance.model;

import java.util.List;

public class AttendanceRecord {

    private String id;
    private String classSectionId;
    private long timestamp;
    private List<String> presentStudentIds;
    private String signaturePath;

    public AttendanceRecord(String id, String classSectionId, long timestamp, List<String> presentStudentIds) {
        this.id = id;
        this.classSectionId = classSectionId;
        this.timestamp = timestamp;
        this.presentStudentIds = presentStudentIds;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getClassSectionId() {
        return classSectionId;
    }

    public void setClassSectionId(String classSectionId) {
        this.classSectionId = classSectionId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public List<String> getPresentStudentIds() {
        return presentStudentIds;
    }

    public void setPresentStudentIds(List<String> presentStudentIds) {
        this.presentStudentIds = presentStudentIds;
    }

    public String getSignaturePath() {
        return signaturePath;
    }

    public void setSignaturePath(String signaturePath) {
        this.signaturePath = signaturePath;
    }
}
