package com.examsphere.service;

import com.examsphere.model.Student;
import com.examsphere.model.Admin;
import com.examsphere.exception.InvalidUserException;

public class UserServiceImpl implements UserService {

    @Override
    public void registerStudent(Student student) throws InvalidUserException {

        if (student.getName() == null || student.getName().isEmpty()) {
            throw new InvalidUserException("Student name cannot be empty.");
        }

        if (student.getEmail() == null || student.getEmail().isEmpty()) {
            throw new InvalidUserException("Student email cannot be empty.");
        }

        System.out.println("Student registered successfully.");
        displayStudent(student);
    }

    @Override
    public void registerAdmin(Admin admin) throws InvalidUserException {

        if (admin.getName() == null || admin.getName().isEmpty()) {
            throw new InvalidUserException("Admin name cannot be empty.");
        }

        if (admin.getEmail() == null || admin.getEmail().isEmpty()) {
            throw new InvalidUserException("Admin email cannot be empty.");
        }

        System.out.println("Admin registered successfully.");
        displayAdmin(admin);
    }

    @Override
    public void displayStudent(Student student) {
        System.out.println("Student ID: " + student.getStudentId());
        System.out.println("Name: " + student.getName());
        System.out.println("Email: " + student.getEmail());
        System.out.println("Course: " + student.getCourse());
    }

    @Override
    public void displayAdmin(Admin admin) {
        System.out.println("Admin ID: " + admin.getAdminId());
        System.out.println("Name: " + admin.getName());
        System.out.println("Email: " + admin.getEmail());
        System.out.println("Role: " + admin.getRole());
    }
}