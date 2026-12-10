package com.examsphere.service;

import com.examsphere.model.Question;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class QuestionDAO {

    public void addQuestion(Question question) throws SQLException {

        String sql = "INSERT INTO questions " +
                "(question_id, exam_id, question_text, option_a, option_b, " +
                "option_c, option_d, correct_option, explanation) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";


        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, question.getId());
            ps.setString(2, question.getExamId());
            ps.setString(3, question.getQuestionText());

            List<String> options = question.getOptions();

            ps.setString(4, options.get(0));
            ps.setString(5, options.get(1));
            ps.setString(6, options.get(2));
            ps.setString(7, options.get(3));

            ps.setInt(8, question.getCorrectOptionIndex());
            ps.setString(9, question.getExplanation());

            ps.executeUpdate();
        }
    }

    public List<Question> getQuestionsForExam(String examId)
            throws SQLException {

        List<Question> questions = new ArrayList<>();

        String sql = "SELECT * FROM questions WHERE exam_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, examId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    questions.add(mapQuestion(rs));
                }
            }
        }

        return questions;
    }

    public List<Question> getAllQuestions() throws SQLException {

        List<Question> questions = new ArrayList<>();

        String sql = "SELECT * FROM questions";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                questions.add(mapQuestion(rs));
            }
        }

        return questions;
    }

    public void deleteQuestion(String questionId) throws SQLException {

        String sql = "DELETE FROM questions WHERE question_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, questionId);
            ps.executeUpdate();
        }
    }

    public void updateQuestion(Question question) throws SQLException {

        String sql = "UPDATE questions SET exam_id = ?, question_text = ?, option_a = ?, " +
                "option_b = ?, option_c = ?, option_d = ?, correct_option = ?, explanation = ? " +
                "WHERE question_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, question.getExamId());
            ps.setString(2, question.getQuestionText());

            List<String> options = question.getOptions();
            ps.setString(3, options != null && options.size() > 0 ? options.get(0) : "");
            ps.setString(4, options != null && options.size() > 1 ? options.get(1) : "");
            ps.setString(5, options != null && options.size() > 2 ? options.get(2) : "");
            ps.setString(6, options != null && options.size() > 3 ? options.get(3) : "");

            ps.setInt(7, question.getCorrectOptionIndex());
            ps.setString(8, question.getExplanation());
            ps.setString(9, question.getId());

            ps.executeUpdate();
        }
    }

    public Question getQuestion(String questionId) throws SQLException {

        String sql = "SELECT * FROM questions WHERE question_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, questionId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapQuestion(rs);
                }
            }
        }

        return null;
    }

    private Question mapQuestion(ResultSet rs) throws SQLException {

        List<String> options = Arrays.asList(
                rs.getString("option_a"),
                rs.getString("option_b"),
                rs.getString("option_c"),
                rs.getString("option_d")
        );

        return new Question(
                rs.getString("question_id"),
                rs.getString("exam_id"),
                rs.getString("question_text"),
                options,
                rs.getInt("correct_option"),
                rs.getString("explanation")
        );
    }
}