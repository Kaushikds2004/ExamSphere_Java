package com.examsphere.service;

import com.examsphere.model.ExamDefinition;
import com.examsphere.model.Question;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ExamDataMigration {

    public static void main(String[] args) {

        ExamDataStore store = ExamDataStore.getInstance();

        ExamDAO examDAO = new ExamDAO();
        QuestionDAO questionDAO = new QuestionDAO();

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Copy exams if they do not already exist.
                for (ExamDefinition exam : store.getAllExams()) {

                    if (!examExists(connection, exam.getId())) {
                        examDAO.addExam(exam);

                        System.out.println(
                                "Exam migrated: " + exam.getTitle());
                    } else {
                        System.out.println(
                                "Exam already exists: " + exam.getTitle());
                    }
                }

                // Copy questions if they do not already exist.
                List<Question> questions = store.getAllQuestions();

                for (Question question : questions) {

                    if (!questionExists(connection, question.getId())) {
                        questionDAO.addQuestion(question);

                        System.out.println(
                                "Question migrated: " + question.getId());
                    } else {
                        System.out.println(
                                "Question already exists: " + question.getId());
                    }
                }

                connection.commit();

                System.out.println("\nMigration completed successfully!");

            } catch (Exception e) {

                connection.rollback();

                System.out.println(
                        "Migration failed. Database changes rolled back.");

                e.printStackTrace();

            } finally {
                connection.setAutoCommit(true);
            }

        } catch (Exception e) {
            System.out.println("Database connection failed.");
            e.printStackTrace();
        }
    }

    private static boolean examExists(
            Connection connection, String examId) throws SQLException {

        String sql = "SELECT 1 FROM exams WHERE exam_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, examId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private static boolean questionExists(
            Connection connection, String questionId) throws SQLException {

        String sql = "SELECT 1 FROM questions WHERE question_id = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, questionId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }
}