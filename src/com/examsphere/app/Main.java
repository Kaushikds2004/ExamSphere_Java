package com.examsphere.app;

import java.util.Scanner;

import com.examsphere.model.Admin;
import com.examsphere.model.Student;
import com.examsphere.service.AuthenticationService;
import com.examsphere.exception.InvalidUserException;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        AuthenticationService authService =
                new AuthenticationService();

        boolean running = true;

        while (running) {

            System.out.println();
            System.out.println("=================================");
            System.out.println("        Welcome to ExamSphere");
            System.out.println("=================================");
            System.out.println("1. Student");
            System.out.println("2. Admin");
            System.out.println("3. Exit");

            System.out.print("\nEnter your choice: ");

            String choice = scanner.nextLine();


            // ==========================================
            // STUDENT
            // ==========================================

            if (choice.equals("1")) {

                System.out.println();
                System.out.println(
                        "===== ExamSphere Student Registration ====="
                );

                System.out.print("Enter Student Name: ");
                String name = scanner.nextLine();

                System.out.print("Enter Email: ");
                String email = scanner.nextLine();

                System.out.print("Enter Password: ");
                String password = scanner.nextLine();

                System.out.print("Enter Course: ");
                String course = scanner.nextLine();


                Student student = new Student(
                        101,
                        name,
                        email,
                        password,
                        1001,
                        course
                );


                // ==========================================
                // REGISTER STUDENT
                // ==========================================

                try {

                    authService.registerStudent(student);

                    System.out.println();
                    System.out.println(
                            "===== Registration Successful ====="
                    );

                    System.out.println(
                            "Name: " + student.getName()
                    );

                    System.out.println(
                            "Email: " + student.getEmail()
                    );

                    System.out.println(
                            "Course: " + student.getCourse()
                    );

                    System.out.println(
                            "Student data saved to students.json."
                    );

                } catch (InvalidUserException e) {

                    System.out.println();
                    System.out.println(
                            "Registration Error: "
                            + e.getMessage()
                    );

                    continue;
                }


                // ==========================================
                // STUDENT LOGIN
                // ==========================================

                System.out.println();
                System.out.println(
                        "===== ExamSphere Student Login ====="
                );

                System.out.print("Enter Email: ");
                String loginEmail = scanner.nextLine();

                System.out.print("Enter Password: ");
                String loginPassword = scanner.nextLine();


                // Login now reads student from students.json

                Student loggedInStudent =
                        authService.loginStudent(
                                loginEmail,
                                loginPassword
                        );


                if (loggedInStudent != null) {

                    System.out.println();
                    System.out.println(
                            "===== Login Successful ====="
                    );

                    System.out.println(
                            "Welcome, "
                            + loggedInStudent.getName()
                            + "!"
                    );

                    System.out.println(
                            "Course: "
                            + loggedInStudent.getCourse()
                    );


                    // Open Student Dashboard

                    StudentDashboard.showDashboard(
                            loggedInStudent,
                            scanner
                    );

                } else {

                    System.out.println();
                    System.out.println(
                            "Invalid email or password."
                    );
                }
            }


            // ==========================================
            // ADMIN
            // ==========================================

            else if (choice.equals("2")) {

                System.out.println();
                System.out.println(
                        "===== ExamSphere Admin Login ====="
                );

                System.out.print(
                        "Enter Admin Email: "
                );

                String adminEmail =
                        scanner.nextLine();

                System.out.print(
                        "Enter Admin Password: "
                );

                String adminPassword =
                        scanner.nextLine();


                String correctEmail =
                        "admin@examsphere.com";

                String correctPassword =
                        "admin123";


                if (adminEmail.equals(correctEmail)
                        && adminPassword.equals(correctPassword)) {


                    Admin admin = new Admin(
                            201,
                            "Admin User",
                            correctEmail,
                            correctPassword,
                            5001,
                            "Administrator"
                    );


                    System.out.println();
                    System.out.println(
                            "===== Admin Login Successful ====="
                    );

                    System.out.println(
                            "Welcome, "
                            + admin.getName()
                            + "!"
                    );

                    System.out.println(
                            "Role: "
                            + admin.getRole()
                    );


                    AdminDashboard.showDashboard(
                            admin,
                            scanner
                    );

                } else {

                    System.out.println();
                    System.out.println(
                            "Invalid admin email or password."
                    );
                }
            }


            // ==========================================
            // EXIT
            // ==========================================

            else if (choice.equals("3")) {

                System.out.println();
                System.out.println(
                        "Thank you for using ExamSphere."
                );

                running = false;
            }


            // ==========================================
            // INVALID CHOICE
            // ==========================================

            else {

                System.out.println();
                System.out.println(
                        "Invalid choice. "
                        + "Please enter 1, 2 or 3."
                );
            }
        }


        scanner.close();
    }
}