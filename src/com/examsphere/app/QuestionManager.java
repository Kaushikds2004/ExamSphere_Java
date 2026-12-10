package com.examsphere.app;

import java.util.ArrayList;
import java.util.Scanner;

public class QuestionManager {

    // Stores all questions
    private static ArrayList<String> questions = new ArrayList<>();

    // Add a new question
    public static void addQuestion(Scanner scanner) {

        System.out.println();
        System.out.println("===== Add New Question =====");

        System.out.print("Enter Question: ");
        String question = scanner.nextLine();

        if (question.isEmpty()) {
            System.out.println("Question cannot be empty.");
            return;
        }

        System.out.print("Enter Option 1: ");
        String option1 = scanner.nextLine();

        System.out.print("Enter Option 2: ");
        String option2 = scanner.nextLine();

        System.out.print("Enter Option 3: ");
        String option3 = scanner.nextLine();

        System.out.print("Enter Option 4: ");
        String option4 = scanner.nextLine();

        System.out.print("Enter Correct Answer (1-4): ");
        String correctAnswer = scanner.nextLine();

        String questionData =
                question + " | "
                + option1 + " | "
                + option2 + " | "
                + option3 + " | "
                + option4 + " | "
                + correctAnswer;

        questions.add(questionData);

        System.out.println("\nQuestion added successfully.");
    }

    // View all questions
    public static void viewQuestions(Scanner scanner) {

        System.out.println();
        System.out.println("===== All Questions =====");

        if (questions.isEmpty()) {

            System.out.println("No questions available yet.");

        } else {

            for (int i = 0; i < questions.size(); i++) {

                String[] data = questions.get(i).split(" \\| ");

                System.out.println();
                System.out.println("Question " + (i + 1) + ": " + data[0]);
                System.out.println("1. " + data[1]);
                System.out.println("2. " + data[2]);
                System.out.println("3. " + data[3]);
                System.out.println("4. " + data[4]);
                System.out.println("Correct Answer: " + data[5]);
            }
        }

        System.out.println("\nPress Enter to continue...");
        scanner.nextLine();
    }

    // Manage questions menu
    public static void manageQuestions(Scanner scanner) {

        boolean running = true;

        while (running) {

            System.out.println();
            System.out.println("===== Manage Questions =====");
            System.out.println("1. Add Question");
            System.out.println("2. View Questions");
            System.out.println("3. Back to Admin Dashboard");

            System.out.print("\nEnter your choice: ");

            String choice = scanner.nextLine();

            if (choice.equals("1")) {

                addQuestion(scanner);

            } else if (choice.equals("2")) {

                viewQuestions(scanner);

            } else if (choice.equals("3")) {

                running = false;

            } else {

                System.out.println("Invalid choice.");
            }
        }
    }
}