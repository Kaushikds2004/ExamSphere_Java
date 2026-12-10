package com.examsphere.app;

import java.util.Scanner;
import com.examsphere.model.Student;

public class StudentDashboard {

    public static void showDashboard(Student student, Scanner scanner) {

boolean running = true;
    

        while (running) {

            System.out.println();
            System.out.println("===== ExamSphere Student Dashboard =====");
            System.out.println("Welcome, " + student.getName() + "!");
            System.out.println("Course: " + student.getCourse());

            System.out.println();
            System.out.println("1. View Profile");
            System.out.println("2. View Available Exams");
            System.out.println("3. Start Exam");
            System.out.println("4. View Results");
            System.out.println("5. Logout");

            System.out.print("\nEnter your choice: ");

            String choice = scanner.nextLine();

            // OPTION 1 - VIEW PROFILE
            if (choice.equals("1")) {

                System.out.println();
                System.out.println("===== Student Profile =====");
                System.out.println("Student ID: " + student.getStudentId());
                System.out.println("Name: " + student.getName());
                System.out.println("Email: " + student.getEmail());
                System.out.println("Course: " + student.getCourse());

                System.out.println("\nPress Enter to return to Dashboard...");
                scanner.nextLine();
            }

            // OPTION 2 - VIEW AVAILABLE EXAMS
            else if (choice.equals("2")) {

                System.out.println();
                System.out.println("===== Available Exams =====");
                System.out.println("1. Java Programming Exam");
                System.out.println("Questions: 5");
                System.out.println("Total Marks: 5");

                System.out.println("\nPress Enter to return to Dashboard...");
                scanner.nextLine();
            }

            // OPTION 3 - START EXAM
            else if (choice.equals("3")) {

                Exam.startExam(student, scanner);
            }

            // OPTION 4 - VIEW RESULTS
            else if (choice.equals("4")) {

                Exam.viewResult(student, scanner);
            }

            // OPTION 5 - LOGOUT
            else if (choice.equals("5")) {

                System.out.println();
                System.out.println("Logging out...");
                running = false;
            }

            // INVALID CHOICE
            else {

                System.out.println();
                System.out.println("Invalid choice. Please enter 1 to 5.");

                System.out.println("\nPress Enter to continue...");
                scanner.nextLine();
            }
        }
    }
}