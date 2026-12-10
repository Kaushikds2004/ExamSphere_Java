package com.examsphere.service;

import com.examsphere.model.ExamResult;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExamResultDAO {

    /**
     * Save an exam result to MySQL.
     */
    public void saveResult(ExamResult result) throws SQLException {

        String sql = """
                INSERT INTO exam_results
                (result_id, student_id, exam_id, score,
                 total_questions, percentage, passed)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, result.getId());
            statement.setInt(2, result.getStudentId());
            statement.setString(3, result.getExamId());
            statement.setInt(4, result.getScore());
            statement.setInt(5, result.getTotalQuestions());

            statement.setBigDecimal(
                    6,
                    BigDecimal.valueOf(result.getPercentage())
            );

            statement.setBoolean(7, result.isPassed());

            statement.executeUpdate();

            System.out.println("Exam result saved successfully.");
        }
    }

    /**
     * Retrieve all exam results for the admin.
     */
    public List<ExamResult> getAllResults() throws SQLException {

        List<ExamResult> results = new ArrayList<>();

        String sql = """
                SELECT er.result_id,
                       er.student_id,
                       s.name AS student_name,
                       er.exam_id,
                       e.title AS exam_title,
                       er.score,
                       er.total_questions,
                       er.percentage,
                       er.passed,
                       er.submitted_at
                FROM exam_results er
                LEFT JOIN students s
                    ON er.student_id = s.student_id
                LEFT JOIN exams e
                    ON er.exam_id = e.exam_id
                ORDER BY er.submitted_at DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {

            while (rs.next()) {
                results.add(mapResult(rs));
            }
        }

        return results;
    }

    /**
     * Retrieve results belonging to a particular student.
     */
    public List<ExamResult> getResultsForStudent(int studentId)
            throws SQLException {

        List<ExamResult> results = new ArrayList<>();

        String sql = """
                SELECT er.result_id,
                       er.student_id,
                       s.name AS student_name,
                       er.exam_id,
                       e.title AS exam_title,
                       er.score,
                       er.total_questions,
                       er.percentage,
                       er.passed,
                       er.submitted_at
                FROM exam_results er
                LEFT JOIN students s
                    ON er.student_id = s.student_id
                LEFT JOIN exams e
                    ON er.exam_id = e.exam_id
                WHERE er.student_id = ?
                ORDER BY er.submitted_at DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    results.add(mapResult(rs));
                }
            }
        }

        return results;
    }

    /**
     * Convert a database row into an ExamResult object.
     */
    private ExamResult mapResult(ResultSet rs) throws SQLException {

        String studentName = rs.getString("student_name");
        String examTitle = rs.getString("exam_title");

        String submittedAt = "";

        if (rs.getTimestamp("submitted_at") != null) {
            submittedAt = rs.getTimestamp("submitted_at").toString();
        }

        return new ExamResult(
                rs.getString("result_id"),
                rs.getInt("student_id"),
                studentName == null ? "Unknown Student" : studentName,
                rs.getString("exam_id"),
                examTitle == null ? "Unknown Exam" : examTitle,
                rs.getInt("score"),
                rs.getInt("total_questions"),
                rs.getBigDecimal("percentage").intValue(),
                rs.getBoolean("passed"),
                submittedAt,
                new HashMap<>()
        );
    }

    public Map<String, Object> getRealAdminStats() throws SQLException {

        Map<String, Object> stats = new HashMap<>();

        try (Connection connection = DatabaseConnection.getConnection()) {

            try (Statement s = connection.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM students")) {
                if (rs.next()) {
                    stats.put("totalStudents", rs.getInt(1));
                }
            }

            try (Statement s = connection.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM exams")) {
                if (rs.next()) {
                    stats.put("totalExams", rs.getInt(1));
                }
            }

            try (Statement s = connection.createStatement();
                 ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM questions")) {
                if (rs.next()) {
                    stats.put("totalQuestions", rs.getInt(1));
                }
            }

            String sql = "SELECT COUNT(*), " +
                    "COALESCE(SUM(CASE WHEN passed = 1 OR passed = true THEN 1 ELSE 0 END), 0), " +
                    "COALESCE(AVG(percentage), 0) FROM exam_results";

            try (Statement s = connection.createStatement();
                 ResultSet rs = s.executeQuery(sql)) {

                if (rs.next()) {
                    int totalSubmissions = rs.getInt(1);
                    int passedCount = rs.getInt(2);
                    double avgPercentage = rs.getDouble(3);

                    stats.put("totalSubmissions", totalSubmissions);
                    stats.put("passedSubmissions", passedCount);
                    stats.put("avgScore", (int) Math.round(avgPercentage));
                    stats.put("passRate", totalSubmissions > 0
                            ? (int) Math.round((double) passedCount * 100.0 / totalSubmissions)
                            : 0);
                }
            }
        }

        return stats;
    }
}