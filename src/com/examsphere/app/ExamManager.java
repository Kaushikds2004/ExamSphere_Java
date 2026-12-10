package com.examsphere.app;

import java.util.ArrayList;
import java.util.Scanner;

public class ExamManager {

    // Stores exam names
    private static ArrayList<String> exams = new ArrayList<>();

    // Add a new exam
    public static void addExam(Scanner scanner) {

        System.out.println();
        System.out.println("===== Add New Exam =====");

        System.out.print("Enter Exam Name: ");
        String examName = scanner.nextLine();

        if (examName.isEmpty()) {
            System.out.println("Exam name cannot be empty.");
            return;
        }

        exams.add(examName);

        System.out.println("Exam added successfully.");
    }

    // View all exams
    public static void viewExams(Scanner scanner) {

        System.out.println();
        System.out.println("===== Available Exams =====");

        if (exams.isEmpty()) {

            System.out.println("No exams available yet.");

        } else {

            for (int i = 0; i < exams.size(); i++) {

                System.out.println((i + 1) + ". " + exams.get(i));
            }
        }

        System.out.println("\nPress Enter to continue...");
        scanner.nextLine();
    }

    // Manage exams menu
    public static void manageExams(Scanner scanner) {

        boolean running = true;

        while (running) {

            System.out.println();
            System.out.println("===== Manage Exams =====");
            System.out.println("1. Add Exam");
            System.out.println("2. View Exams");
            System.out.println("3. Back to Admin Dashboard");

            System.out.print("\nEnter your choice: ");

            String choice = scanner.nextLine();

            if (choice.equals("1")) {

                addExam(scanner);

            } else if (choice.equals("2")) {

                viewExams(scanner);

            } else if (choice.equals("3")) {

                running = false;

            } else {

                System.out.println("Invalid choice.");
            }
        }
    }
}