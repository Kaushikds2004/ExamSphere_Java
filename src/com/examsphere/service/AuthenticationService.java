package com.examsphere.service;

import com.examsphere.model.Student;
import com.examsphere.exception.InvalidUserException;

public class AuthenticationService {

    private JsonDataService jsonDataService;

    public AuthenticationService() {
        jsonDataService = new JsonDataService();
    }

    // ==========================================
    // STUDENT REGISTRATION
    // ==========================================

    public Student registerStudent(Student student)
            throws InvalidUserException {

        if (student.getName() == null
                || student.getName().isEmpty()) {

            throw new InvalidUserException(
                    "Student name cannot be empty."
            );
        }

        if (student.getEmail() == null
                || student.getEmail().isEmpty()) {

            throw new InvalidUserException(
                    "Student email cannot be empty."
            );
        }

        if (student.getPassword() == null
                || student.getPassword().isEmpty()) {

            throw new InvalidUserException(
                    "Password cannot be empty."
            );
        }

        if (student.getCourse() == null
                || student.getCourse().isEmpty()) {

            throw new InvalidUserException(
                    "Course cannot be empty."
            );
        }


        // Save student into students.json

        boolean saved =
                jsonDataService.registerStudent(student);


        if (!saved) {

            throw new InvalidUserException(
                    "Email already registered."
            );
        }


        System.out.println(
                "Student account created successfully."
        );

        return student;
    }


    // ==========================================
    // STUDENT LOGIN
    // ==========================================

    public Student loginStudent(
            String email,
            String password) {

        return jsonDataService.loginStudent(
                email,
                password
        );
    }
}