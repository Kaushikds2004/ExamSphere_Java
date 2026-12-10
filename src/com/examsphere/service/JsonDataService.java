package com.examsphere.service;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import com.examsphere.model.Student;

public class JsonDataService {

    private static final String STUDENTS_FILE =
            "data/students.json";

    private static final String RESULTS_FILE =
            "data/results.json";

    private static final String EXAMS_FILE =
            "data/exams.json";

    private final Gson gson;


    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public JsonDataService() {

        gson = new GsonBuilder()
                .setPrettyPrinting()
                .create();
    }


    // ==========================================
    // REGISTER STUDENT
    // ==========================================

    public boolean registerStudent(Student student) {

        try {

            JsonObject data =
                    readJsonFile(STUDENTS_FILE);

            JsonArray students;

            if (data.has("students")) {

                students =
                        data.getAsJsonArray("students");

            } else {

                students = new JsonArray();

                data.add(
                        "students",
                        students
                );
            }


            // Check whether email already exists

            for (JsonElement element : students) {

                JsonObject existingStudent =
                        element.getAsJsonObject();

                String existingEmail =
                        existingStudent
                                .get("email")
                                .getAsString();

                if (existingEmail.equalsIgnoreCase(
                        student.getEmail())) {

                    return false;
                }
            }


            // Create student JSON object

            JsonObject studentObject =
                    new JsonObject();

            studentObject.addProperty(
                    "studentId",
                    student.getStudentId()
            );

            studentObject.addProperty(
                    "userId",
                    student.getUserId()
            );

            studentObject.addProperty(
                    "name",
                    student.getName()
            );

            studentObject.addProperty(
                    "email",
                    student.getEmail()
            );

            studentObject.addProperty(
                    "password",
                    student.getPassword()
            );

            studentObject.addProperty(
                    "course",
                    student.getCourse()
            );


            students.add(studentObject);


            // Save updated JSON

            writeJsonFile(
                    STUDENTS_FILE,
                    data
            );

            return true;

        } catch (Exception e) {

            System.out.println(
                    "Error saving student: "
                    + e.getMessage()
            );

            return false;
        }
    }


    // ==========================================
    // STUDENT LOGIN
    // ==========================================

    public Student loginStudent(
            String email,
            String password) {

        try {

            JsonObject data =
                    readJsonFile(STUDENTS_FILE);

            JsonArray students =
                    data.getAsJsonArray("students");


            for (JsonElement element : students) {

                JsonObject studentObject =
                        element.getAsJsonObject();

                String storedEmail =
                        studentObject
                                .get("email")
                                .getAsString();

                String storedPassword =
                        studentObject
                                .get("password")
                                .getAsString();


                if (storedEmail.equalsIgnoreCase(email)
                        && storedPassword.equals(password)) {

                    int userId =
                            studentObject
                                    .get("userId")
                                    .getAsInt();

                    int studentId =
                            studentObject
                                    .get("studentId")
                                    .getAsInt();

                    String name =
                            studentObject
                                    .get("name")
                                    .getAsString();

                    String course =
                            studentObject
                                    .get("course")
                                    .getAsString();


                    return new Student(
                            userId,
                            name,
                            storedEmail,
                            storedPassword,
                            studentId,
                            course
                    );
                }
            }

        } catch (Exception e) {

            System.out.println(
                    "Error reading student data: "
                    + e.getMessage()
            );
        }

        return null;
    }


    // ==========================================
    // SAVE RESULT
    // ==========================================

    public void saveResult(
            int studentId,
            int examId,
            int score,
            int totalMarks) {

        try {

            JsonObject data =
                    readJsonFile(RESULTS_FILE);

            JsonArray results;

            if (data.has("results")) {

                results =
                        data.getAsJsonArray("results");

            } else {

                results = new JsonArray();

                data.add(
                        "results",
                        results
                );
            }


            String status;

            if (score >= (totalMarks / 2.0)) {

                status = "PASS";

            } else {

                status = "FAIL";
            }


            JsonObject result =
                    new JsonObject();

            result.addProperty(
                    "studentId",
                    studentId
            );

            result.addProperty(
                    "examId",
                    examId
            );

            result.addProperty(
                    "score",
                    score
            );

            result.addProperty(
                    "totalMarks",
                    totalMarks
            );

            result.addProperty(
                    "status",
                    status
            );


            results.add(result);


            writeJsonFile(
                    RESULTS_FILE,
                    data
            );


            System.out.println(
                    "Result saved successfully."
            );

        } catch (Exception e) {

            System.out.println(
                    "Error saving result: "
                    + e.getMessage()
            );
        }
    }


    // ==========================================
    // GET EXAM DATA
    // ==========================================

    public JsonObject getExamData() {

        try {

            return readJsonFile(EXAMS_FILE);

        } catch (Exception e) {

            System.out.println(
                    "Error reading exam data: "
                    + e.getMessage()
            );

            return null;
        }
    }


    // ==========================================
    // READ JSON FILE
    // ==========================================

    private JsonObject readJsonFile(
            String filePath)
            throws IOException {

        try (FileReader reader =
                new FileReader(filePath)) {

            return JsonParser
                    .parseReader(reader)
                    .getAsJsonObject();
        }
    }


    // ==========================================
    // WRITE JSON FILE
    // ==========================================

    private void writeJsonFile(
            String filePath,
            JsonObject data)
            throws IOException {

        try (FileWriter writer =
                new FileWriter(filePath)) {

            gson.toJson(
                    data,
                    writer
            );
        }
    }
}