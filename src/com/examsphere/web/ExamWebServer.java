package com.examsphere.web;

import com.examsphere.model.Admin;
import com.examsphere.service.AdminDAO;
import com.examsphere.model.ExamDefinition;
import com.examsphere.model.ExamResult;
import com.examsphere.model.Question;
import com.examsphere.model.Student;
import com.examsphere.service.DatabaseConnection;
import com.examsphere.service.ExamDataStore;
import com.examsphere.service.StudentDAO;
import com.examsphere.service.ExamDAO;
import com.examsphere.service.QuestionDAO;
import com.examsphere.service.ExamResultDAO;
import com.examsphere.service.JsonStorageService;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

public class ExamWebServer {

    public static class AuthSession {
        private final int userId;
        private final String name;
        private final String email;
        private final String role;
        private final String course;

        public AuthSession(int userId, String name, String email, String role, String course) {
            this.userId = userId;
            this.name = name;
            this.email = email;
            this.role = role;
            this.course = course;
        }

        public int getUserId() { return userId; }
        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getRole() { return role; }
        public String getCourse() { return course; }
    }

    private static final int DEFAULT_PORT = 8081;

    private final int port;
    private HttpServer server;

    private final ExamDataStore dataStore =
            ExamDataStore.getInstance();

    private final StudentDAO studentDAO = new StudentDAO();
    private final ExamDAO examDAO = new ExamDAO();
    private final QuestionDAO questionDAO = new QuestionDAO();
    private final ExamResultDAO examResultDAO = new ExamResultDAO();
    private final JsonStorageService jsonStorageService =
            new JsonStorageService();
    private final AdminDAO adminDAO = new AdminDAO();

    private final Map<String, AuthSession> sessions = new ConcurrentHashMap<>();

    private final Gson gson = new Gson();
    private final Path webRoot;

    public ExamWebServer() throws IOException {
        this(DEFAULT_PORT);
    }

    public ExamWebServer(int port) throws IOException {
        this.port = port;
        this.webRoot = findWebRoot();
    }

    public static void main(String[] args) {
        try {
            ExamWebServer webServer =
                    new ExamWebServer(DEFAULT_PORT);

            webServer.start();

        } catch (IOException e) {
            System.err.println(
                    "Failed to start ExamSphere server.");

            e.printStackTrace();
        }
    }

    public void start() throws IOException {

        jsonStorageService.initializeFiles();

        try {
            studentDAO.synchronizeStudentsFromMySQL();

            System.out.println(
                    "Student data synchronized successfully.");

        } catch (SQLException e) {
            throw new IOException(
                    "Could not synchronize student records.", e);
        }

        server = HttpServer.create(
                new InetSocketAddress(port), 0);

        server.createContext(
                "/api/", this::handleApiRequest);

        server.createContext(
                "/", this::handleStaticRequest);

        server.setExecutor(
                Executors.newCachedThreadPool());

        server.start();

        System.out.println(
                "ExamSphere server started at http://localhost:"
                        + port);

        System.out.println(
                "Web root: " + webRoot.toAbsolutePath());
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private Path findWebRoot() throws IOException {

        Path currentDirectory =
                Paths.get("").toAbsolutePath();

        Path[] possiblePaths = {
                currentDirectory.resolve("ExamSphereWeb"),
                currentDirectory.resolve("ExamSphere/ExamSphereWeb"),
                currentDirectory
        };

        for (Path path : possiblePaths) {
            if (Files.exists(path.resolve("index.html"))) {
                return path;
            }
        }

        throw new IOException(
                "Could not find ExamSphereWeb/index.html. "
                        + "Check your project folder.");
    }

    // =========================================================
    // SESSION & AUTHORIZATION HELPERS
    // =========================================================

    private AuthSession getSession(HttpExchange exchange) {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        }

        if (token == null || token.isBlank()) {
            token = exchange.getRequestHeaders().getFirst("X-Auth-Token");
        }

        if (token == null || token.isBlank()) {
            Map<String, String> query = parseQuery(
                    exchange.getRequestURI().getRawQuery());
            token = query.get("token");
        }

        return token != null ? sessions.get(token) : null;
    }

    private boolean requireAdmin(HttpExchange exchange) throws IOException {
        AuthSession session = getSession(exchange);

        if (session == null || !"admin".equalsIgnoreCase(session.getRole())) {
            sendJson(exchange, 403, Map.of(
                    "error", "Access denied. Administrator privileges required."
            ));
            return false;
        }

        return true;
    }

    private Map<String, Object> sanitizeStudent(Student student) {
        Map<String, Object> map = new HashMap<>();
        map.put("studentId", student.getStudentId());
        map.put("name", student.getName());
        map.put("email", student.getEmail());
        map.put("course", student.getCourse());
        map.put("role", "student");
        return map;
    }

    private Map<String, Object> sanitizeAdmin(Admin admin) {
        Map<String, Object> map = new HashMap<>();
        map.put("adminId", admin.getAdminId());
        map.put("userId", admin.getAdminId());
        map.put("name", admin.getName());
        map.put("email", admin.getEmail());
        map.put("role", admin.getRole() != null ? admin.getRole() : "Super Administrator");
        map.put("isAdmin", true);
        return map;
    }

    // =========================================================
    // API ROUTING
    // =========================================================

    private void handleApiRequest(HttpExchange exchange)
            throws IOException {

        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        try {

            if (method.equals("OPTIONS")) {

                exchange.getResponseHeaders().set(
                        "Access-Control-Allow-Origin", "*");

                exchange.getResponseHeaders().set(
                        "Access-Control-Allow-Methods",
                        "GET, POST, PUT, DELETE, OPTIONS");

                exchange.getResponseHeaders().set(
                        "Access-Control-Allow-Headers",
                        "Content-Type, Authorization, X-Auth-Token");

                exchange.sendResponseHeaders(204, -1);
                exchange.close();

                return;
            }

            if (path.equals("/api/health")
                    && method.equals("GET")) {

                sendJson(exchange, 200, Map.of(
                        "status", "OK",
                        "message", "ExamSphere server is running"
                ));

            } else if (path.equals("/api/auth/register")
                    && method.equals("POST")) {

                handleRegister(exchange);

            } else if (path.equals("/api/auth/student-login")
                    && method.equals("POST")) {

                handleStudentLogin(exchange);

            } else if (path.equals("/api/auth/admin-login")
                    && method.equals("POST")) {

                handleAdminLogin(exchange);

            } else if (path.equals("/api/auth/me")
                    && method.equals("GET")) {

                handleMe(exchange);

            } else if (path.equals("/api/auth/logout")
                    && method.equals("POST")) {

                handleLogout(exchange);

            } else if (path.equals("/api/exams")
                    && method.equals("GET")) {

                sendJson(
                        exchange,
                        200,
                        examDAO.getAllExams());

            } else if (path.equals("/api/exams")
                    && method.equals("POST")) {

                handleAddExam(exchange);

            } else if (path.equals("/api/exams")
                    && method.equals("PUT")) {

                handleUpdateExam(exchange);

            } else if (path.equals("/api/exams")
                    && method.equals("DELETE")) {

                handleDeleteExam(exchange);

            } else if (path.equals("/api/questions")
                    && method.equals("GET")) {

                handleGetQuestions(exchange);

            } else if (path.equals("/api/questions")
                    && method.equals("POST")) {

                handleAddQuestion(exchange);

            } else if (path.equals("/api/questions")
                    && method.equals("PUT")) {

                handleUpdateQuestion(exchange);

            } else if (path.equals("/api/questions")
                    && method.equals("DELETE")) {

                handleDeleteQuestion(exchange);

            } else if (path.equals("/api/exams/submit")
                    && method.equals("POST")) {

                handleSubmitExam(exchange);

            } else if (path.equals("/api/results")
                    && method.equals("GET")) {

                handleStudentResults(exchange);

            } else if (path.equals("/api/admin/results")
                    && method.equals("GET")) {

                handleAdminResults(exchange);

            } else if (path.equals("/api/admin/stats")
                    && method.equals("GET")) {

                handleAdminStats(exchange);

            } else if (path.equals("/api/admin/students")
                    && method.equals("GET")) {

                handleGetAdminStudents(exchange);

            } else if (path.equals("/api/admin/students")
                    && method.equals("DELETE")) {

                handleDeleteAdminStudent(exchange);

            } else {

                sendJson(exchange, 404, Map.of(
                        "error", "API endpoint not found"
                ));
            }

        } catch (Exception e) {

            e.printStackTrace();

            if (exchange.getResponseCode() == -1) {
                sendJson(exchange, 500, Map.of(
                        "error",
                        "Server error. Check the Eclipse console."
                ));
            }
        }
    }

    // =========================================================
    // AUTHENTICATION HANDLERS
    // =========================================================

    private void handleMe(HttpExchange exchange) throws IOException {
        AuthSession session = getSession(exchange);

        if (session == null) {
            sendJson(exchange, 401, Map.of(
                    "error", "Not authenticated."
            ));
            return;
        }

        Map<String, Object> userData = new HashMap<>();
        userData.put("userId", session.getUserId());
        userData.put("name", session.getName());
        userData.put("email", session.getEmail());
        userData.put("role", session.getRole());
        userData.put("course", session.getCourse());

        sendJson(exchange, 200, Map.of(
                "authenticated", true,
                "role", session.getRole(),
                "user", userData
        ));
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7).trim();
        }

        if (token == null || token.isBlank()) {
            token = exchange.getRequestHeaders().getFirst("X-Auth-Token");
        }

        if (token != null) {
            sessions.remove(token);
        }

        sendJson(exchange, 200, Map.of(
                "message", "Logged out successfully."
        ));
    }

    // =========================================================
    // STUDENT REGISTRATION
    // =========================================================

    private void handleRegister(HttpExchange exchange)
            throws IOException {

        Map<String, Object> body = readJsonBody(exchange);

        String name = getString(body, "name");
        String email = getString(body, "email");
        String password = getString(body, "password");
        String course = getString(body, "course");

        if (name.isBlank()
                || email.isBlank()
                || password.isBlank()
                || course.isBlank()) {

            sendJson(exchange, 400, Map.of(
                    "error", "All fields are required."
            ));

            return;
        }

        try {

            Student student = studentDAO.registerStudent(
                    name, email, password, course);

            if (student == null) {

                sendJson(exchange, 400, Map.of(
                        "error", "Registration failed."
                ));

                return;
            }

            String token = UUID.randomUUID().toString();
            sessions.put(token, new AuthSession(
                    student.getStudentId(),
                    student.getName(),
                    student.getEmail(),
                    "student",
                    student.getCourse()
            ));

            sendJson(exchange, 201, Map.of(
                    "message", "Registration successful.",
                    "token", token,
                    "role", "student",
                    "student", sanitizeStudent(student)
            ));

        } catch (SQLException e) {

            if (isDuplicateError(e)) {

                sendJson(exchange, 409, Map.of(
                        "error",
                        "This email is already registered."
                ));

            } else {

                throw new IOException(
                        "Unable to register student.", e);
            }
        }
    }

    // =========================================================
    // STUDENT LOGIN
    // =========================================================

    private void handleStudentLogin(HttpExchange exchange)
            throws IOException {

        Map<String, Object> body = readJsonBody(exchange);

        String email = getString(body, "email");
        String password = getString(body, "password");

        try {

            Student student = studentDAO.loginStudent(
                    email, password);

            if (student == null) {

                sendJson(exchange, 401, Map.of(
                        "error", "Invalid email or password."
                ));

                return;
            }

            String token = UUID.randomUUID().toString();
            sessions.put(token, new AuthSession(
                    student.getStudentId(),
                    student.getName(),
                    student.getEmail(),
                    "student",
                    student.getCourse()
            ));

            sendJson(exchange, 200, Map.of(
                    "message", "Login successful.",
                    "token", token,
                    "role", "student",
                    "student", sanitizeStudent(student)
            ));

        } catch (SQLException e) {

            throw new IOException(
                    "Unable to log in student.", e);
        }
    }

    // =========================================================
    // ADMIN LOGIN
    // =========================================================

    private void handleAdminLogin(HttpExchange exchange)
            throws IOException {

        Map<String, Object> body = readJsonBody(exchange);

        String email = getString(body, "email");
        String password = getString(body, "password");

        try {

            Admin admin = adminDAO.loginAdmin(email, password);

            if (admin == null) {

                sendJson(exchange, 401, Map.of(
                        "error", "Invalid email or password."
                ));

                return;
            }

            String token = UUID.randomUUID().toString();
            sessions.put(token, new AuthSession(
                    admin.getAdminId(),
                    admin.getName(),
                    admin.getEmail(),
                    "admin",
                    ""
            ));

            sendJson(exchange, 200, Map.of(
                    "message", "Admin login successful.",
                    "token", token,
                    "role", "admin",
                    "admin", sanitizeAdmin(admin)
            ));

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(exchange, 500, Map.of(
                    "error", "Unable to verify administrator in MySQL."
            ));
        }
    }

    // =========================================================
    // ADD EXAM
    // =========================================================

    private void handleAddExam(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, Object> body = readJsonBody(exchange);

        String title = getString(body, "title");
        String course = getString(body, "course");
        String description = getString(body, "description");

        int duration = getInt(
                body, "durationMinutes", 30);

        int passingScore = getInt(
                body, "passingScore", 50);

        if (title.isBlank() || course.isBlank()) {

            sendJson(exchange, 400, Map.of(
                    "error",
                    "Exam title and course are required."
            ));

            return;
        }

        try {

            ExamDefinition exam = dataStore.addExam(
                    title,
                    course,
                    duration,
                    passingScore,
                    description);

            if (exam == null) {

                sendJson(exchange, 400, Map.of(
                        "error", "Unable to create exam."
                ));

                return;
            }

            examDAO.addExam(exam);

            sendJson(exchange, 201, Map.of(
                    "message", "Exam created successfully.",
                    "exam", exam
            ));

        } catch (SQLException e) {

            throw new IOException(
                    "Unable to save exam to MySQL.", e);
        }
    }

    // =========================================================
    // UPDATE EXAM
    // =========================================================

    private void handleUpdateExam(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, Object> body = readJsonBody(exchange);

        String id = getString(body, "id");
        if (id.isBlank()) {
            id = getString(body, "examId");
        }

        String title = getString(body, "title");
        String course = getString(body, "course");
        String description = getString(body, "description");

        int duration = getInt(
                body, "durationMinutes", 30);

        int passingScore = getInt(
                body, "passingScore", 50);

        if (id.isBlank() || title.isBlank() || course.isBlank()) {
            sendJson(exchange, 400, Map.of(
                    "error", "Exam ID, title and course are required."
            ));
            return;
        }

        try {
            ExamDefinition exam = new ExamDefinition(
                    id, title, course, duration, passingScore, description);

            examDAO.updateExam(exam);

            sendJson(exchange, 200, Map.of(
                    "message", "Exam updated successfully.",
                    "exam", exam
            ));

        } catch (SQLException e) {
            throw new IOException(
                    "Unable to update exam in MySQL.", e);
        }
    }

    // =========================================================
    // DELETE EXAM
    // =========================================================

    private void handleDeleteExam(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery());

        String examId = query.get("id");

        if (examId == null || examId.isBlank()) {

            sendJson(exchange, 400, Map.of(
                    "error", "Exam ID is required."
            ));

            return;
        }

        try {

            examDAO.deleteExam(examId);
            dataStore.deleteExam(examId);

            sendJson(exchange, 200, Map.of(
                    "message", "Exam deleted successfully."
            ));

        } catch (SQLException e) {

            throw new IOException(
                    "Unable to delete exam from MySQL.", e);
        }
    }

    // =========================================================
    // GET QUESTIONS
    // =========================================================

    private void handleGetQuestions(HttpExchange exchange)
            throws IOException {

        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery());

        String examId = query.get("examId");

        try {

            if (examId != null && !examId.isBlank()) {

                sendJson(
                        exchange,
                        200,
                        questionDAO.getQuestionsForExam(examId));

            } else {

                sendJson(
                        exchange,
                        200,
                        questionDAO.getAllQuestions());
            }

        } catch (SQLException e) {

            throw new IOException(
                    "Unable to retrieve examination questions.", e);
        }
    }

    // =========================================================
    // ADD QUESTION
    // =========================================================

    private void handleAddQuestion(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, Object> body = readJsonBody(exchange);

        String examId = getString(body, "examId");
        String questionText = getString(body, "questionText");
        String explanation = getString(body, "explanation");

        List<String> options = new ArrayList<>();

        Object optionsObject = body.get("options");

        if (optionsObject instanceof List<?> optionList) {
            for (Object option : optionList) {
                options.add(String.valueOf(option));
            }
        }

        int correctIndex = getInt(
                body, "correctOptionIndex", 0);

        if (examId.isBlank()
                || questionText.isBlank()
                || options.size() < 2
                || correctIndex < 0
                || correctIndex >= options.size()) {

            sendJson(exchange, 400, Map.of(
                    "error",
                    "Please provide valid question details."
            ));

            return;
        }

        try {

            Question question = dataStore.addQuestion(
                    examId,
                    questionText,
                    options,
                    correctIndex,
                    explanation);

            if (question == null) {

                sendJson(exchange, 400, Map.of(
                        "error", "Unable to create question."
                ));

                return;
            }

            questionDAO.addQuestion(question);

            sendJson(exchange, 201, Map.of(
                    "message", "Question added successfully.",
                    "question", question
            ));

        } catch (SQLException e) {

            throw new IOException(
                    "Unable to save question to MySQL.", e);
        }
    }

    // =========================================================
    // UPDATE QUESTION
    // =========================================================

    private void handleUpdateQuestion(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, Object> body = readJsonBody(exchange);

        String questionId = getString(body, "id");
        if (questionId.isBlank()) {
            questionId = getString(body, "questionId");
        }

        String examId = getString(body, "examId");
        String questionText = getString(body, "questionText");
        String explanation = getString(body, "explanation");

        List<String> options = new ArrayList<>();
        Object optionsObject = body.get("options");

        if (optionsObject instanceof List<?> optionList) {
            for (Object option : optionList) {
                options.add(String.valueOf(option));
            }
        }

        int correctIndex = getInt(
                body, "correctOptionIndex", 0);

        if (questionId.isBlank()
                || examId.isBlank()
                || questionText.isBlank()
                || options.size() < 2
                || correctIndex < 0
                || correctIndex >= options.size()) {

            sendJson(exchange, 400, Map.of(
                    "error",
                    "Please provide valid question details."
            ));
            return;
        }

        try {
            Question question = new Question(
                    questionId,
                    examId,
                    questionText,
                    options,
                    correctIndex,
                    explanation
            );

            questionDAO.updateQuestion(question);

            sendJson(exchange, 200, Map.of(
                    "message", "Question updated successfully.",
                    "question", question
            ));

        } catch (SQLException e) {
            throw new IOException(
                    "Unable to update question in MySQL.", e);
        }
    }

    // =========================================================
    // DELETE QUESTION
    // =========================================================

    private void handleDeleteQuestion(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery());

        String questionId = query.get("id");

        if (questionId == null || questionId.isBlank()) {

            sendJson(exchange, 400, Map.of(
                    "error", "Question ID is required."
            ));

            return;
        }

        try {

            questionDAO.deleteQuestion(questionId);
            dataStore.deleteQuestion(questionId);

            sendJson(exchange, 200, Map.of(
                    "message", "Question deleted successfully."
            ));

        } catch (SQLException e) {

            throw new IOException(
                    "Unable to delete question from MySQL.", e);
        }
    }

    // =========================================================
    // ADMIN STATS & REPORTING
    // =========================================================

    private void handleAdminStats(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        try {
            sendJson(
                    exchange,
                    200,
                    examResultDAO.getRealAdminStats());

        } catch (SQLException e) {
            e.printStackTrace();
            sendJson(exchange, 500, Map.of(
                    "error", "Unable to load admin statistics from MySQL."
            ));
        }
    }

    private void handleAdminResults(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        try {
            sendJson(
                    exchange,
                    200,
                    examResultDAO.getAllResults());

        } catch (SQLException e) {
            e.printStackTrace();
            sendJson(exchange, 500, Map.of(
                    "error", "Unable to load examination results from MySQL."
            ));
        }
    }

    private void handleGetAdminStudents(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        try {
            sendJson(
                    exchange,
                    200,
                    studentDAO.getAllStudentsWithDetails());

        } catch (SQLException e) {
            e.printStackTrace();
            sendJson(exchange, 500, Map.of(
                    "error", "Unable to load students from MySQL."
            ));
        }
    }

    // =========================================================
    // DELETE REGISTERED STUDENT
    // =========================================================

    private void handleDeleteAdminStudent(HttpExchange exchange)
            throws IOException {

        if (!requireAdmin(exchange)) {
            return;
        }

        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery());

        String studentIdText = query.get("id");

        if (studentIdText == null || studentIdText.isBlank()) {
            sendJson(exchange, 400, Map.of(
                    "error", "Student ID is required."
            ));
            return;
        }

        final int studentId;

        try {
            studentId = Integer.parseInt(studentIdText);
        } catch (NumberFormatException e) {
            sendJson(exchange, 400, Map.of(
                    "error", "Invalid student ID."
            ));
            return;
        }

        if (studentId <= 0) {
            sendJson(exchange, 400, Map.of(
                    "error", "Student ID must be a positive number."
            ));
            return;
        }

        try {
            boolean deleted = studentDAO.deleteStudent(studentId);

            if (!deleted) {
                sendJson(exchange, 404, Map.of(
                        "error", "Student not found or could not be deleted."
                ));
                return;
            }

            sendJson(exchange, 200, Map.of(
                    "message", "Student deleted successfully.",
                    "studentId", studentId
            ));

        } catch (SQLException e) {
            e.printStackTrace();

            if (e.getErrorCode() == 1451 || e.getErrorCode() == 1452) {
                sendJson(exchange, 409, Map.of(
                        "error",
                        "This student cannot be deleted because related examination records exist."
                ));
            } else {
                sendJson(exchange, 500, Map.of(
                        "error", "Unable to delete student from MySQL."
                ));
            }
        }
    }

    // =========================================================
    // SUBMIT EXAM AND CALCULATE RESULT
    // =========================================================

    private void handleSubmitExam(HttpExchange exchange)
            throws IOException {

        Map<String, Object> body = readJsonBody(exchange);

        int studentId = getInt(body, "studentId", -1);
        String examId = getString(body, "examId");

        Map<String, Integer> answers = new HashMap<>();

        Object answersObject = body.get("answers");

        if (answersObject instanceof Map<?, ?> answerMap) {

            for (Map.Entry<?, ?> entry : answerMap.entrySet()) {

                try {

                    String questionId =
                            String.valueOf(entry.getKey());

                    Object answerValue = entry.getValue();

                    int selectedOption;

                    if (answerValue instanceof Number) {

                        selectedOption =
                                ((Number) answerValue).intValue();

                    } else {

                        selectedOption = Integer.parseInt(
                                String.valueOf(answerValue));
                    }

                    answers.put(questionId, selectedOption);

                } catch (NumberFormatException e) {

                    System.out.println(
                            "Invalid answer received: "
                                    + entry.getValue());
                }
            }
        }

        if (studentId <= 0 || examId.isBlank()) {

            sendJson(exchange, 400, Map.of(
                    "error",
                    "Valid student ID and exam ID are required."
            ));

            return;
        }

        try {

            Student student = getStudentById(studentId);

            if (student == null) {

                sendJson(exchange, 404, Map.of(
                        "error",
                        "Student not found. Please log in again."
                ));

                return;
            }

            List<Question> questions =
                    questionDAO.getQuestionsForExam(examId);

            if (questions.isEmpty()) {

                sendJson(exchange, 400, Map.of(
                        "error",
                        "No questions were found for this examination."
                ));

                return;
            }

            System.out.println();
            System.out.println("========== EXAM DEBUG ==========");
            System.out.println("Student ID: " + studentId);
            System.out.println("Exam ID: " + examId);
            System.out.println("Received answers: " + answers);
            System.out.println("Questions found: " + questions.size());

            int score = 0;

            for (Question question : questions) {

                Integer selectedOption =
                        answers.get(question.getId());

                int correctOption =
                        question.getCorrectOptionIndex();

                System.out.println("--------------------------------");
                System.out.println(
                        "Question ID: " + question.getId());

                System.out.println(
                        "Selected option index: " + selectedOption);

                System.out.println(
                        "Correct option index: " + correctOption);

                if (selectedOption != null
                        && selectedOption.intValue() == correctOption) {

                    score++;

                    System.out.println("Answer status: CORRECT");

                } else {

                    System.out.println("Answer status: INCORRECT");
                }
            }

            int totalQuestions = questions.size();

            double percentage =
                    score * 100.0 / totalQuestions;

            ExamDefinition exam = examDAO.getExam(examId);

            if (exam == null) {

                sendJson(exchange, 404, Map.of(
                        "error",
                        "The selected examination was not found."
                ));

                return;
            }

            boolean passed =
                    percentage >= exam.getPassingScore();

            String resultId =
                    "res-" + System.currentTimeMillis();

            String submittedAt =
                    LocalDateTime.now().format(
                            DateTimeFormatter.ofPattern(
                                    "yyyy-MM-dd HH:mm:ss"));

            ExamResult result = new ExamResult(
                    resultId,
                    studentId,
                    student.getName(),
                    examId,
                    exam.getTitle(),
                    score,
                    totalQuestions,
                    (int) Math.round(percentage),
                    passed,
                    submittedAt,
                    answers
            );

            System.out.println("--------------------------------");
            System.out.println("FINAL SCORE: " + score
                    + "/" + totalQuestions);

            System.out.println(
                    "PERCENTAGE: " + percentage + "%");

            System.out.println("PASSED: " + passed);

            // Save the result in MySQL.
            examResultDAO.saveResult(result);

            /*
             * IMPORTANT:
             * Return the result object directly.
             * The frontend expects score, percentage,
             * totalQuestions and passed at the top level.
             */
            sendJson(exchange, 200, result);

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(exchange, 500, Map.of(
                    "error",
                    "Unable to grade or save the examination result."
            ));
        }
    }

    // =========================================================
    // GET STUDENT FROM MYSQL
    // =========================================================

    private Student getStudentById(int studentId)
            throws SQLException {

        String sql =
                "SELECT student_id, name, email, password, course "
                        + "FROM students WHERE student_id = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, studentId);

            try (ResultSet rs = statement.executeQuery()) {

                if (rs.next()) {

                    return new Student(
                            rs.getInt("student_id"),
                            rs.getString("name"),
                            rs.getString("email"),
                            rs.getString("password"),
                            rs.getInt("student_id"),
                            rs.getString("course")
                    );
                }
            }
        }

        return null;
    }

    // =========================================================
    // GET STUDENT RESULTS
    // =========================================================

    private void handleStudentResults(HttpExchange exchange)
            throws IOException {

        Map<String, String> query = parseQuery(
                exchange.getRequestURI().getRawQuery());

        String studentIdText = query.get("studentId");

        if (studentIdText == null || studentIdText.isBlank()) {

            sendJson(exchange, 400, Map.of(
                    "error", "Student ID is required."
            ));

            return;
        }

        try {

            int studentId = Integer.parseInt(studentIdText);

            if (studentId <= 0) {

                sendJson(exchange, 400, Map.of(
                        "error", "Student ID must be positive."
                ));

                return;
            }

            sendJson(
                    exchange,
                    200,
                    examResultDAO.getResultsForStudent(studentId));

        } catch (NumberFormatException e) {

            sendJson(exchange, 400, Map.of(
                    "error", "Student ID must be a number."
            ));

        } catch (SQLException e) {

            e.printStackTrace();

            sendJson(exchange, 500, Map.of(
                    "error",
                    "Unable to retrieve student results from MySQL."
            ));
        }
    }

    // =========================================================
    // READ JSON BODY
    // =========================================================

    private Map<String, Object> readJsonBody(
            HttpExchange exchange) throws IOException {

        String body = new String(
                exchange.getRequestBody().readAllBytes(),
                StandardCharsets.UTF_8);

        if (body.isBlank()) {
            return new HashMap<>();
        }

        Map<String, Object> result = gson.fromJson(
                body,
                new TypeToken<Map<String, Object>>() {
                }.getType());

        return result == null
                ? new HashMap<>()
                : result;
    }

    // =========================================================
    // GET STRING
    // =========================================================

    private String getString(
            Map<String, Object> body,
            String key) {

        Object value = body.get(key);

        return value == null
                ? ""
                : String.valueOf(value).trim();
    }

    // =========================================================
    // GET INTEGER
    // =========================================================

    private int getInt(
            Map<String, Object> body,
            String key,
            int defaultValue) {

        Object value = body.get(key);

        if (value == null) {
            return defaultValue;
        }

        try {

            return (int) Double.parseDouble(
                    String.valueOf(value));

        } catch (NumberFormatException e) {

            return defaultValue;
        }
    }

    // =========================================================
    // PARSE URL QUERY PARAMETERS
    // =========================================================

    private Map<String, String> parseQuery(String query) {

        Map<String, String> parameters = new HashMap<>();

        if (query == null || query.isBlank()) {
            return parameters;
        }

        for (String parameter : query.split("&")) {

            String[] parts = parameter.split("=", 2);

            String key = URLDecoder.decode(
                    parts[0],
                    StandardCharsets.UTF_8);

            String value = parts.length > 1
                    ? URLDecoder.decode(
                            parts[1],
                            StandardCharsets.UTF_8)
                    : "";

            parameters.put(key, value);
        }

        return parameters;
    }

    // =========================================================
    // CHECK DUPLICATE DATABASE ERRORS
    // =========================================================

    private boolean isDuplicateError(SQLException exception) {

        SQLException current = exception;

        while (current != null) {

            if (current.getErrorCode() == 1062) {
                return true;
            }

            current = current.getNextException();
        }

        return false;
    }

    // =========================================================
    // SEND JSON RESPONSE
    // =========================================================

    private void sendJson(
            HttpExchange exchange,
            int statusCode,
            Object data) throws IOException {

        String json = gson.toJson(data);

        byte[] response =
                json.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type",
                "application/json; charset=UTF-8");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Origin", "*");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Methods",
                "GET, POST, PUT, DELETE, OPTIONS");

        exchange.getResponseHeaders().set(
                "Access-Control-Allow-Headers",
                "Content-Type, Authorization, X-Auth-Token");

        exchange.sendResponseHeaders(
                statusCode, response.length);

        try (OutputStream output =
                     exchange.getResponseBody()) {

            output.write(response);
        }
    }

    // =========================================================
    // SERVE FRONTEND FILES
    // =========================================================

    private void handleStaticRequest(
            HttpExchange exchange) throws IOException {

        String requestPath =
                exchange.getRequestURI().getPath();

        if (requestPath.equals("/")) {
            requestPath = "/index.html";
        }

        Path requestedFile = webRoot
                .resolve(requestPath.substring(1))
                .normalize();

        if (!requestedFile.startsWith(webRoot)
                || !Files.exists(requestedFile)
                || Files.isDirectory(requestedFile)) {

            byte[] notFound =
                    "404 - File not found".getBytes(
                            StandardCharsets.UTF_8);

            exchange.sendResponseHeaders(
                    404, notFound.length);

            try (OutputStream output =
                         exchange.getResponseBody()) {

                output.write(notFound);
            }

            return;
        }

        String contentType = "text/plain; charset=UTF-8";

        if (requestPath.endsWith(".html")) {

            contentType = "text/html; charset=UTF-8";

        } else if (requestPath.endsWith(".css")) {

            contentType = "text/css; charset=UTF-8";

        } else if (requestPath.endsWith(".js")) {

            contentType = "application/javascript; charset=UTF-8";

        } else if (requestPath.endsWith(".json")) {

            contentType = "application/json; charset=UTF-8";
        }

        byte[] content = Files.readAllBytes(requestedFile);

        exchange.getResponseHeaders().set(
                "Content-Type", contentType);

        exchange.sendResponseHeaders(
                200, content.length);

        try (OutputStream output =
                     exchange.getResponseBody()) {

            output.write(content);
        }
    }
}