package com.examsphere.service;

import com.examsphere.model.ExamDefinition;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ExamDAO {

    public void addExam(ExamDefinition exam) throws SQLException {

        String sql = "INSERT INTO exams " +
                "(exam_id, title, category, duration_minutes, pass_percentage, description) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, exam.getId());
            ps.setString(2, exam.getTitle());
            ps.setString(3, exam.getCourse());
            ps.setInt(4, exam.getDurationMinutes());
            ps.setDouble(5, exam.getPassingScore());
            ps.setString(6, exam.getDescription());

            ps.executeUpdate();
        }
    }

    public List<ExamDefinition> getAllExams() throws SQLException {

        List<ExamDefinition> exams = new ArrayList<>();

        String sql = "SELECT * FROM exams";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                exams.add(new ExamDefinition(
                        rs.getString("exam_id"),
                        rs.getString("title"),
                        rs.getString("category"),
                        rs.getInt("duration_minutes"),
                        rs.getInt("pass_percentage"),
                        rs.getString("description")
                ));
            }
        }

        return exams;
    }

    public ExamDefinition getExam(String examId) throws SQLException {

        String sql = "SELECT * FROM exams WHERE exam_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, examId);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return new ExamDefinition(
                            rs.getString("exam_id"),
                            rs.getString("title"),
                            rs.getString("category"),
                            rs.getInt("duration_minutes"),
                            rs.getInt("pass_percentage"),
                            rs.getString("description")
                    );
                }
            }
        }

        return null;
    }

    public void deleteExam(String examId) throws SQLException {

        String sql = "DELETE FROM exams WHERE exam_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, examId);
            ps.executeUpdate();
        }
    }

    public void updateExam(ExamDefinition exam) throws SQLException {

        String sql = "UPDATE exams SET title = ?, category = ?, duration_minutes = ?, " +
                "pass_percentage = ?, description = ? WHERE exam_id = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, exam.getTitle());
            ps.setString(2, exam.getCourse());
            ps.setInt(3, exam.getDurationMinutes());
            ps.setDouble(4, exam.getPassingScore());
            ps.setString(5, exam.getDescription());
            ps.setString(6, exam.getId());

            ps.executeUpdate();
        }
    }
}