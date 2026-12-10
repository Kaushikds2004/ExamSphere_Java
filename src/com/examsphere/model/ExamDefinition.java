package com.examsphere.model;


public class ExamDefinition {
    private String id;
    private String title;
    private String course;
    private int durationMinutes;
    private int passingScore; // percentage or raw marks
    private String description;

    public ExamDefinition() {
    }

    public ExamDefinition(String id, String title, String course, int durationMinutes, int passingScore, String description) {
        this.id = id;
        this.title = title;
        this.course = course;
        this.durationMinutes = durationMinutes;
        this.passingScore = passingScore;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = course;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public int getPassingScore() {
        return passingScore;
    }

    public void setPassingScore(int passingScore) {
        this.passingScore = passingScore;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
