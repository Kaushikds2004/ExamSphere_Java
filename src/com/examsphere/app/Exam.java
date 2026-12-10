package com.examsphere.app;

import java.util.Scanner;

import com.examsphere.model.Student;
import com.examsphere.service.JsonDataService;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public class Exam {

    private static int lastScore = 0;
    private static boolean examCompleted = false;

    private static JsonDataService jsonDataService =
            new JsonDataService();


    // ==========================================
    // START EXAM
    // ==========================================

    public static void startExam(
            Student student,
            Scanner scanner) {

        JsonObject examData =
                jsonDataService.getExamData();

        if (examData == null) {

            System.out.println();
            System.out.println(
                    "Unable to load exam data."
            );

            System.out.println(
                    "Please check data/exams.json"
            );

            System.out.println();
            System.out.println(
                    "Press Enter to return to Dashboard..."
            );

            scanner.nextLine();

            return;
        }


        // ==========================================
        // READ EXAM INFORMATION
        // ==========================================

        String examName =
                examData.get("examName").getAsString();

        String subject =
                examData.get("subject").getAsString();

        int totalQuestions =
                examData
                        .get("totalQuestions")
                        .getAsInt();

        int totalMarks =
                examData
                        .get("totalMarks")
                        .getAsInt();


        JsonArray questions =
                examData
                        .getAsJsonArray("questions");


        int score = 0;


        // ==========================================
        // EXAM HEADER
        // ==========================================

        System.out.println();

        System.out.println(
                "================================="
        );

        System.out.println(
                "        ExamSphere Exam"
        );

        System.out.println(
                "================================="
        );

        System.out.println(
                "Exam: " + examName
        );

        System.out.println(
                "Subject: " + subject
        );

        System.out.println(
                "Student: " + student.getName()
        );

        System.out.println(
                "Course: " + student.getCourse()
        );

        System.out.println(
                "Total Questions: " + totalQuestions
        );

        System.out.println(
                "Total Marks: " + totalMarks
        );

        System.out.println();


        // ==========================================
        // DISPLAY QUESTIONS FROM JSON
        // ==========================================

        for (int i = 0; i < questions.size(); i++) {

            JsonObject question =
                    questions
                            .get(i)
                            .getAsJsonObject();


            String questionText =
                    question
                            .get("question")
                            .getAsString();


            JsonArray options =
                    question
                            .getAsJsonArray("options");


            int correctAnswer =
                    question
                            .get("correctAnswer")
                            .getAsInt();


            System.out.println();

            System.out.println(
                    "Q" + (i + 1) + ". "
                    + questionText
            );


            for (int j = 0; j < options.size(); j++) {

                System.out.println(
                        (j + 1)
                        + ". "
                        + options
                                .get(j)
                                .getAsString()
                );
            }


            System.out.print(
                    "Your answer: "
            );


            String answer =
                    scanner.nextLine();


            try {

                int selectedAnswer =
                        Integer.parseInt(answer);


                if (selectedAnswer ==
                        correctAnswer) {

                    score++;
                }

            } catch (NumberFormatException e) {

                System.out.println(
                        "Invalid answer. "
                        + "Question marked incorrect."
                );
            }
        }


        // ==========================================
        // STORE SCORE
        // ==========================================

        lastScore = score;

        examCompleted = true;


        // ==========================================
        // SAVE RESULT TO JSON
        // ==========================================

        int examId = 1;

        jsonDataService.saveResult(
                student.getStudentId(),
                examId,
                score,
                totalMarks
        );


        // ==========================================
        // DISPLAY RESULT
        // ==========================================

        System.out.println();

        System.out.println(
                "================================="
        );

        System.out.println(
                "          EXAM RESULT"
        );

        System.out.println(
                "================================="
        );

        System.out.println(
                "Student: "
                + student.getName()
        );

        System.out.println(
                "Exam: "
                + examName
        );

        System.out.println(
                "Score: "
                + score
                + " / "
                + totalMarks
        );


        if (score >=
                (totalMarks / 2.0)) {

            System.out.println(
                    "Status: PASS"
            );

        } else {

            System.out.println(
                    "Status: FAIL"
            );
        }


        System.out.println();

        System.out.println(
                "Result saved to results.json."
        );

        System.out.println();

        System.out.println(
                "Press Enter to return to Dashboard..."
        );

        scanner.nextLine();
    }


    // ==========================================
    // VIEW RESULT
    // ==========================================

    public static void viewResult(
            Student student,
            Scanner scanner) {

        System.out.println();

        System.out.println(
                "================================="
        );

        System.out.println(
                "          EXAM RESULTS"
        );

        System.out.println(
                "================================="
        );

        System.out.println(
                "Student: "
                + student.getName()
        );

        System.out.println(
                "Course: "
                + student.getCourse()
        );


        if (examCompleted) {

            System.out.println(
                    "Exam: Java Programming"
            );

            System.out.println(
                    "Score: "
                    + lastScore
                    + " / 5"
            );


            if (lastScore >= 3) {

                System.out.println(
                        "Status: PASS"
                );

            } else {

                System.out.println(
                        "Status: FAIL"
                );
            }

        } else {

            System.out.println(
                    "No exam has been completed yet."
            );
        }


        System.out.println();

        System.out.println(
                "Press Enter to return to Dashboard..."
        );

        scanner.nextLine();
    }
}