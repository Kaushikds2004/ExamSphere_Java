package com.examsphere.service;

import java.io.FileReader;
import java.io.IOException;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class JsonExamService {

    public void readExamData() {

        String filePath = "data/exams.json";

        try (FileReader reader = new FileReader(filePath)) {

            JsonObject examData = JsonParser.parseReader(reader).getAsJsonObject();

            String examName = examData.get("examName").getAsString();
            String subject = examData.get("subject").getAsString();

            int totalQuestions =
                    examData.get("totalQuestions").getAsInt();

            int totalMarks =
                    examData.get("totalMarks").getAsInt();

            System.out.println("===== Exam Data from JSON =====");
            System.out.println("Exam Name: " + examName);
            System.out.println("Subject: " + subject);
            System.out.println("Total Questions: " + totalQuestions);
            System.out.println("Total Marks: " + totalMarks);

            JsonArray questions =
                    examData.getAsJsonArray("questions");

            System.out.println("\n===== Questions =====");

            for (int i = 0; i < questions.size(); i++) {

                JsonObject question =
                        questions.get(i).getAsJsonObject();

                String questionText =
                        question.get("question").getAsString();

                JsonArray options =
                        question.getAsJsonArray("options");

                int correctAnswer =
                        question.get("correctAnswer").getAsInt();

                System.out.println();
                System.out.println("Q" + (i + 1) + ". " + questionText);

                for (int j = 0; j < options.size(); j++) {
                    System.out.println(
                            (j + 1) + ". " +
                            options.get(j).getAsString()
                    );
                }

                System.out.println(
                        "Correct Answer: " + correctAnswer
                );
            }

        } catch (IOException e) {

            System.out.println(
                    "Error reading exams.json: " + e.getMessage()
            );

        } catch (Exception e) {

            System.out.println(
                    "Error processing JSON data: " + e.getMessage()
            );
        }
    }
}