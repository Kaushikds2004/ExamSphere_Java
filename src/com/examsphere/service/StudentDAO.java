package com.examsphere.service;

import com.examsphere.model.Student;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StudentDAO {

    private final Gson gson =
            new GsonBuilder().setPrettyPrinting().create();

    private final Path studentsFile =
            Paths.get("data", "students.json").toAbsolutePath();

    /*
     * Register a student in MySQL.
     * MySQL is the main database.
     * After registration, synchronize JSON from MySQL.
     */
    public Student registerStudent(
            String name,
            String email,
            String password,
            String course) throws SQLException {

        String normalizedEmail = email.trim().toLowerCase();

        String sql = """
                INSERT INTO students (name, email, password, course)
                VALUES (?, ?, ?, ?)
                """;

        Student student;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     sql, PreparedStatement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, name);
            statement.setString(2, normalizedEmail);
            statement.setString(3, password);
            statement.setString(4, course);

            int rowsInserted = statement.executeUpdate();

            if (rowsInserted == 0) {
                return null;
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {

                if (!generatedKeys.next()) {
                    throw new SQLException(
                            "Student was inserted, but the generated ID "
                            + "could not be retrieved."
                    );
                }

                int studentId = generatedKeys.getInt(1);

                student = new Student(
                        studentId,
                        name,
                        normalizedEmail,
                        password,
                        studentId,
                        course
                );
            }
        }

        /*
         * The MySQL insertion has succeeded.
         * Rebuild the JSON copy using MySQL records.
         */
        try {
            synchronizeStudentsFromMySQL();

        } catch (IOException e) {

            System.err.println(
                    "Student was saved in MySQL, but JSON "
                    + "synchronization failed."
            );

            e.printStackTrace();
        }

        return student;
    }

    /*
     * Synchronize all students from MySQL into JSON.
     *
     * IMPORTANT:
     * Do not merge old JSON records with MySQL records.
     * MySQL is the authoritative source.
     *
     * Therefore, students deleted from MySQL will not
     * be restored from the old JSON file.
     */
    public synchronized void synchronizeStudentsFromMySQL()
            throws SQLException, IOException {

        String sql = """
                SELECT student_id, name, email, password, course
                FROM students
                ORDER BY student_id
                """;

        List<Student> students = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                int studentId = resultSet.getInt("student_id");

                Student student = new Student(
                        studentId,
                        resultSet.getString("name"),
                        resultSet.getString("email"),
                        resultSet.getString("password"),
                        studentId,
                        resultSet.getString("course")
                );

                students.add(student);
            }
        }

        /*
         * Replace JSON with the complete current MySQL list.
         * Old JSON-only student records will be removed.
         */
        writeStudentsToJson(students);

        System.out.println(
                "Student synchronization completed successfully."
        );

        System.out.println(
                "MySQL student records copied to JSON: "
                        + students.size()
        );
    }

    /*
     * Write all current MySQL students to students.json.
     */
    private synchronized void writeStudentsToJson(
            List<Student> students) throws IOException {

        Files.createDirectories(studentsFile.getParent());

        JsonObject root = new JsonObject();

        JsonArray studentsArray =
                gson.toJsonTree(students).getAsJsonArray();

        root.add("students", studentsArray);

        Files.writeString(
                studentsFile,
                gson.toJson(root),
                StandardCharsets.UTF_8
        );
    }

    /*
     * Student login using MySQL.
     */
    public Student loginStudent(
            String email,
            String password) throws SQLException {

        String sql = """
                SELECT student_id, name, email, password, course
                FROM students
                WHERE email = ? AND password = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email.trim().toLowerCase());
            statement.setString(2, password);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    int studentId = resultSet.getInt("student_id");

                    return new Student(
                            studentId,
                            resultSet.getString("name"),
                            resultSet.getString("email"),
                            resultSet.getString("password"),
                            studentId,
                            resultSet.getString("course")
                    );
                }
            }
        }

        return null;
    }

    /*
     * Get all registered students without exposing passwords.
     * The Admin Dashboard can use this method.
     */
    public List<Map<String, Object>> getAllStudentsWithDetails()
            throws SQLException {

        List<Map<String, Object>> students = new ArrayList<>();

        String sql = """
                SELECT student_id, name, email, course, created_at
                FROM students
                ORDER BY student_id ASC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Map<String, Object> map = new LinkedHashMap<>();

                map.put("studentId", resultSet.getInt("student_id"));
                map.put("name", resultSet.getString("name"));
                map.put("email", resultSet.getString("email"));
                map.put("course", resultSet.getString("course"));

                java.sql.Timestamp timestamp =
                        resultSet.getTimestamp("created_at");

                map.put(
                        "createdAt",
                        timestamp != null ? timestamp.toString() : "-"
                );

                students.add(map);
            }
        }

        return students;
    }

    /*
     * Delete a student from MySQL.
     *
     * If examination results exist, preserve the student's
     * examination history and prevent deletion.
     *
     * After successful deletion, synchronize JSON from MySQL.
     */
    public boolean deleteStudent(int studentId) throws SQLException {

        if (studentId <= 0) {
            throw new IllegalArgumentException(
                    "Student ID must be a positive number."
            );
        }

        String sql = "DELETE FROM students WHERE student_id = ?";

        try (Connection connection = DatabaseConnection.getConnection()) {

            /*
             * Check whether examination results reference
             * this student.
             */
            String checkSql = """
                    SELECT COUNT(*)
                    FROM exam_results
                    WHERE student_id = ?
                    """;

            try (PreparedStatement checkStatement =
                         connection.prepareStatement(checkSql)) {

                checkStatement.setInt(1, studentId);

                try (ResultSet resultSet =
                             checkStatement.executeQuery()) {

                    if (resultSet.next()
                            && resultSet.getLong(1) > 0) {

                        throw new SQLException(
                                "This student has examination results. "
                                + "The account cannot be deleted because "
                                + "examination history must be preserved."
                        );
                    }
                }
            }

            /*
             * Delete the student from MySQL.
             */
            try (PreparedStatement deleteStatement =
                         connection.prepareStatement(sql)) {

                deleteStatement.setInt(1, studentId);

                int rowsDeleted = deleteStatement.executeUpdate();

                if (rowsDeleted == 0) {
                    return false;
                }
            }
        }

        /*
         * MySQL deletion succeeded.
         * Rebuild JSON so deleted students are not retained.
         */
        try {

            synchronizeStudentsFromMySQL();

        } catch (IOException e) {

            System.err.println(
                    "Student was deleted from MySQL, but JSON "
                    + "synchronization failed."
            );

            e.printStackTrace();
        }

        return true;
    }
}