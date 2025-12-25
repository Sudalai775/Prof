package com.professor.attendance.model;

public class ClassSection {
    private String id;
    private String name;
    private String sheetId;
    private String range;
    private int studentCount;
    
    public ClassSection(String id, String name, String sheetId, String range) {
        this.id = id;
        this.name = name;
        this.sheetId = sheetId;
        this.range = range;
    }
    
    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    
    public String getSheetId() { return sheetId; }
    public void setSheetId(String sheetId) { this.sheetId = sheetId; }
    
    public String getRange() { return range; }
    public void setRange(String range) { this.range = range; }
    
    public int getStudentCount() { return studentCount; }
    public void setStudentCount(int studentCount) { this.studentCount = studentCount; }
}
