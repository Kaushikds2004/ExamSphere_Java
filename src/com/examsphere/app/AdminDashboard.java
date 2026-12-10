package com.examsphere.app;

import java.util.Scanner;
import com.examsphere.model.Admin;

public class AdminDashboard {

    public static void showDashboard(Admin admin, Scanner scanner) {

        boolean running = true;

        while (running) {

            System.out.println();
            System.out.println("===== ExamSphere Admin Dashboard =====");
            System.out.println("Welcome, " + admin.getName() + "!");
            System.out.println("Role: " + admin.getRole());

            System.out.println();
            System.out.println("1. View Profile");
            System.out.println("2. Manage Exams");
            System.out.println("3. Manage Questions");
            System.out.println("4. View Student Results");
            System.out.println("5. Logout");

            System.out.print("\nEnter your choice: ");

            String choice = scanner.nextLine();

            // OPTION 1 - VIEW PROFILE
            if (choice.equals("1")) {

                System.out.println();
                System.out.println("===== Admin Profile =====");
                System.out.println("Admin ID: " + admin.getAdminId());
                System.out.println("Name: " + admin.getName());
                System.out.println("Email: " + admin.getEmail());
                System.out.println("Role: " + admin.getRole());

                System.out.println("\nPress Enter to return to Dashboard...");
                scanner.nextLine();
            }

            // OPTION 2 - MANAGE EXAMS
            else if (choice.equals("2")) {

                ExamManager.manageExams(scanner);
            }

            // OPTION 3 - MANAGE QUESTIONS
            else if (choice.equals("3")) {

                System.out.println();
                System.out.println("===== Manage Questions =====");
                System.out.println("Question management module will be added next.");

                System.out.println("\nPress Enter to return to Dashboard...");
                scanner.nextLine();
            }

            // OPTION 4 - VIEW STUDENT RESULTS
            else if (choice.equals("4")) {

                System.out.println();
                System.out.println("===== Student Results =====");
                System.out.println("Student result module will be added next.");

                System.out.println("\nPress Enter to return to Dashboard...");
                scanner.nextLine();
            }

            // OPTION 5 - LOGOUT
            else if (choice.equals("5")) {

                System.out.println();
                System.out.println("Admin logging out...");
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