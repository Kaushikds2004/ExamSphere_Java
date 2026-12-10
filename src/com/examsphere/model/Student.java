package com.examsphere.model;

public class Student extends User {

    private int studentId;
    private String course;

    public Student() {
        super();
    }

    public Student(int userId, String name, String email, String password,
                   int studentId, String course) {

        super(userId, name, email, password);

        this.studentId = studentId;
        this.course = course;
    }

    public int getStudentId() {
        return studentId;
    }

    public void setStudentId(int studentId) {
        this.studentId = studentId;
    }

    public String getCourse() {
        return course;
    }

    public void setCourse(String course) {
        this.course = course;
    }
}