package com.examsphere.service;

import com.examsphere.model.Student;

public class StudentDAOTest {

    public static void main(String[] args) {

        StudentDAO studentDAO = new StudentDAO();

        // Test registration with a new email address.
        String email = "teststudent2@example.com";

        try {
            Student registeredStudent = studentDAO.registerStudent(
                    "Test Student 2",
                    email,
                    "Test123",
                    "MCA"
            );

            if (registeredStudent != null) {
                System.out.println("Student registered successfully!");
                System.out.println("Student ID: "
                        + registeredStudent.getStudentId());
                System.out.println("Name: "
                        + registeredStudent.getName());
                System.out.println("Email: "
                        + registeredStudent.getEmail());
                System.out.println("Course: "
                        + registeredStudent.getCourse());
            }

        } catch (Exception e) {
            System.out.println("Registration failed: " + e.getMessage());
        }

        // Test login.
        try {
            Student loggedInStudent = studentDAO.loginStudent(
                    email,
                    "Test123"
            );

            if (loggedInStudent != null) {
                System.out.println("\nStudent login successful!");
                System.out.println("Welcome, "
                        + loggedInStudent.getName());
            } else {
                System.out.println("\nInvalid email or password.");
            }

        } catch (Exception e) {
            System.out.println("Login failed: " + e.getMessage());
        }
    }
}