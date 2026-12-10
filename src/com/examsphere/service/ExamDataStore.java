package com.examsphere.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.examsphere.exception.InvalidUserException;
import com.examsphere.model.Admin;
import com.examsphere.model.ExamDefinition;
import com.examsphere.model.ExamResult;
import com.examsphere.model.Question;
import com.examsphere.model.Student;

public class ExamDataStore {

    private static final ExamDataStore INSTANCE = new ExamDataStore();

    public static ExamDataStore getInstance() {
        return INSTANCE;
    }

    private final Map<String, Student> studentsByEmail =
            new ConcurrentHashMap<>();

    private final Map<Integer, Student> studentsById =
            new ConcurrentHashMap<>();

    private final Map<String, Admin> adminsByEmail =
            new ConcurrentHashMap<>();

    private final Map<String, ExamDefinition> examsById =
            new ConcurrentHashMap<>();

    private final Map<String, List<Question>> questionsByExamId =
            new ConcurrentHashMap<>();

    private final Map<String, Question> questionsById =
            new ConcurrentHashMap<>();

    private final List<ExamResult> results =
            Collections.synchronizedList(new ArrayList<>());

    private final AtomicInteger studentIdSeq =
            new AtomicInteger(1001);

    private final AtomicInteger examIdSeq =
            new AtomicInteger(4);

    private final AtomicInteger questionIdSeq =
            new AtomicInteger(15);

    private final AtomicInteger resultIdSeq =
            new AtomicInteger(100);

    private ExamDataStore() {
        seedInitialData();
    }

    private void seedInitialData() {

        // Default administrator
        Admin admin = new Admin(
                201,
                "System Admin",
                "admin@examsphere.com",
                "admin123",
                5001,
                "Super Administrator"
        );

        adminsByEmail.put(admin.getEmail().toLowerCase(), admin);

        // Sample student
        Student student = new Student(
                101,
                "Alex Morgan",
                "alex@example.com",
                "pass123",
                1001,
                "Computer Science"
        );

        studentsByEmail.put(student.getEmail().toLowerCase(), student);
        studentsById.put(student.getStudentId(), student);

        // Java examination
        ExamDefinition javaExam = new ExamDefinition(
                "exam-1",
                "Java Programming Fundamentals",
                "Computer Science",
                10,
                60,
                "Covers core Java concepts including OOP, syntax, control structures, and JVM basics."
        );

        examsById.put(javaExam.getId(), javaExam);

        // Web development examination
        ExamDefinition webExam = new ExamDefinition(
                "exam-2",
                "Web Development & Modern UI",
                "Information Technology",
                10,
                60,
                "HTML5 semantic structures, CSS3 responsive layout design, and modern JavaScript concepts."
        );

        examsById.put(webExam.getId(), webExam);

        // Database examination
        ExamDefinition dbExam = new ExamDefinition(
                "exam-3",
                "Database Management Systems & SQL",
                "Computer Science",
                10,
                60,
                "Relational models, SQL queries, normalization, ACID properties, and indexing."
        );

        examsById.put(dbExam.getId(), dbExam);

        // Questions for Java examination
        addQuestionInternal(new Question(
                "q-1",
                "exam-1",
                "Which programming language is predominantly used for native Android development?",
                Arrays.asList(
                        "Java / Kotlin",
                        "HTML & CSS",
                        "Structured Query Language (SQL)",
                        "Assembly"
                ),
                0,
                "Java and Kotlin are official languages for native Android development."
        ));

        addQuestionInternal(new Question(
                "q-2",
                "exam-1",
                "Which of the following is an open-source Relational Database Management System?",
                Arrays.asList(
                        "HyperText Markup Language",
                        "MySQL",
                        "Cascading Style Sheets",
                        "Node.js runtime"
                ),
                1,
                "MySQL is a popular relational database management system."
        ));

        addQuestionInternal(new Question(
                "q-3",
                "exam-1",
                "What is the full form of the computing paradigm acronym 'OOP'?",
                Arrays.asList(
                        "Object Oriented Programming",
                        "Online Operating Program",
                        "Open Office Programming",
                        "Object Online Process"
                ),
                0,
                "OOP stands for Object Oriented Programming."
        ));

        addQuestionInternal(new Question(
                "q-4",
                "exam-1",
                "Which keyword is utilized to declare a new class definition in Java?",
                Arrays.asList(
                        "function",
                        "class",
                        "define",
                        "struct"
                ),
                1,
                "Java class definitions use the class keyword."
        ));

        addQuestionInternal(new Question(
                "q-5",
                "exam-1",
                "Which symbol is mandatory to terminate a standard statement in Java?",
                Arrays.asList(
                        "Colon (:)",
                        "Period (.)",
                        "Semicolon (;)",
                        "Comma (,)"
                ),
                2,
                "Java statements normally end with a semicolon."
        ));

        // Questions for web development examination
        addQuestionInternal(new Question(
                "q-6",
                "exam-2",
                "What does CSS stand for in web engineering?",
                Arrays.asList(
                        "Computer Style Sheets",
                        "Creative Style System",
                        "Cascading Style Sheets",
                        "Colorful Sheet Styles"
                ),
                2,
                "CSS stands for Cascading Style Sheets."
        ));

        addQuestionInternal(new Question(
                "q-7",
                "exam-2",
                "Which HTML5 element represents self-contained, independent article content?",
                Arrays.asList(
                        "<section>",
                        "<article>",
                        "<div>",
                        "<aside>"
                ),
                1,
                "<article> represents independent, self-contained content."
        ));

        addQuestionInternal(new Question(
                "q-8",
                "exam-2",
                "Which JavaScript keyword declares a block-scoped variable that cannot be reassigned?",
                Arrays.asList(
                        "var",
                        "let",
                        "const",
                        "static"
                ),
                2,
                "const declares a block-scoped binding that cannot be reassigned."
        ));

        addQuestionInternal(new Question(
                "q-9",
                "exam-2",
                "Which HTTP method is typically used to request data without side effects?",
                Arrays.asList(
                        "POST",
                        "DELETE",
                        "GET",
                        "PUT"
                ),
                2,
                "GET is typically used to retrieve data."
        ));

        // Questions for database examination
        addQuestionInternal(new Question(
                "q-10",
                "exam-3",
                "Which SQL command retrieves rows of data from one or more database tables?",
                Arrays.asList(
                        "SELECT",
                        "EXTRACT",
                        "OPEN",
                        "FETCH"
                ),
                0,
                "SELECT retrieves data from database tables."
        ));

        addQuestionInternal(new Question(
                "q-11",
                "exam-3",
                "In relational databases, what guarantees uniqueness and non-null values for each record row?",
                Arrays.asList(
                        "Foreign Key",
                        "Primary Key",
                        "Candidate View",
                        "Index Trigger"
                ),
                1,
                "A primary key uniquely identifies each row."
        ));

        addQuestionInternal(new Question(
                "q-12",
                "exam-3",
                "What does ACID stand for in database transaction management?",
                Arrays.asList(
                        "Atomicity, Consistency, Isolation, Durability",
                        "Accuracy, Control, Indexing, Directness",
                        "Access, Concurrency, Integrity, Distribution",
                        "Authentication, Caching, Isolation, Data"
                ),
                0,
                "ACID stands for Atomicity, Consistency, Isolation, and Durability."
        ));

        // Sample completed examination result
        Map<String, Integer> demoAnswers = new HashMap<>();

        demoAnswers.put("q-1", 0);
        demoAnswers.put("q-2", 1);
        demoAnswers.put("q-3", 0);
        demoAnswers.put("q-4", 1);
        demoAnswers.put("q-5", 2);

        ExamResult initialResult = new ExamResult(
                "res-101",
                student.getStudentId(),
                student.getName(),
                javaExam.getId(),
                javaExam.getTitle(),
                5,
                5,
                100,
                true,
                LocalDateTime.now()
                        .minusHours(2)
                        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                demoAnswers
        );

        results.add(initialResult);
    }

    private void addQuestionInternal(Question question) {

        questionsById.put(question.getId(), question);

        questionsByExamId
                .computeIfAbsent(
                        question.getExamId(),
                        key -> Collections.synchronizedList(new ArrayList<>())
                )
                .add(question);
    }

    public Student registerStudent(
            String name,
            String email,
            String password,
            String course) throws InvalidUserException {

        if (name == null || name.trim().isEmpty()) {
            throw new InvalidUserException("Student name cannot be empty.");
        }

        if (email == null || email.trim().isEmpty()) {
            throw new InvalidUserException("Student email cannot be empty.");
        }

        if (password == null || password.trim().isEmpty()) {
            throw new InvalidUserException("Password cannot be empty.");
        }

        String cleanEmail = email.trim().toLowerCase();

        if (studentsByEmail.containsKey(cleanEmail)) {
            throw new InvalidUserException(
                    "An account with this email already exists."
            );
        }

        int newId = studentIdSeq.incrementAndGet();

        Student student = new Student(
                newId,
                name.trim(),
                cleanEmail,
                password,
                newId,
                course == null || course.trim().isEmpty()
                        ? "General Studies"
                        : course.trim()
        );

        studentsByEmail.put(cleanEmail, student);
        studentsById.put(student.getStudentId(), student);

        return student;
    }

    public Student loginStudent(String email, String password) {

        if (email == null || password == null) {
            return null;
        }

        Student student =
                studentsByEmail.get(email.trim().toLowerCase());

        if (student != null && student.getPassword().equals(password)) {
            return student;
        }

        return null;
    }

    public Admin loginAdmin(String email, String password) {

        if (email == null || password == null) {
            return null;
        }

        Admin admin =
                adminsByEmail.get(email.trim().toLowerCase());

        if (admin != null && admin.getPassword().equals(password)) {
            return admin;
        }

        return null;
    }

    public List<ExamDefinition> getAllExams() {
        return new ArrayList<>(examsById.values());
    }

    public ExamDefinition getExam(String examId) {
        return examsById.get(examId);
    }

    public ExamDefinition addExam(
            String title,
            String course,
            int durationMinutes,
            int passingScore,
            String description) {

        String examId = "exam-" + examIdSeq.incrementAndGet();

        ExamDefinition exam = new ExamDefinition(
                examId,
                title,
                course != null && !course.isEmpty() ? course : "General",
                durationMinutes > 0 ? durationMinutes : 15,
                passingScore > 0 ? passingScore : 60,
                description != null ? description : ""
        );

        examsById.put(examId, exam);

        return exam;
    }

    public boolean deleteExam(String examId) {

        if (examsById.remove(examId) != null) {

            List<Question> removedQuestions =
                    questionsByExamId.remove(examId);

            if (removedQuestions != null) {
                for (Question question : removedQuestions) {
                    questionsById.remove(question.getId());
                }
            }

            return true;
        }

        return false;
    }

    public List<Question> getQuestionsForExam(String examId) {

        List<Question> list = questionsByExamId.get(examId);

        return list != null
                ? new ArrayList<>(list)
                : new ArrayList<>();
    }

    public List<Question> getAllQuestions() {
        return new ArrayList<>(questionsById.values());
    }

    public Question addQuestion(
            String examId,
            String text,
            List<String> options,
            int correctIndex,
            String explanation) {

        String questionId = "q-" + questionIdSeq.incrementAndGet();

        Question question = new Question(
                questionId,
                examId,
                text,
                options,
                correctIndex,
                explanation
        );

        addQuestionInternal(question);

        return question;
    }

    public boolean deleteQuestion(String questionId) {

        Question question = questionsById.remove(questionId);

        if (question != null) {

            List<Question> list =
                    questionsByExamId.get(question.getExamId());

            if (list != null) {
                list.removeIf(
                        item -> item.getId().equals(questionId)
                );
            }

            return true;
        }

        return false;
    }

    public ExamResult gradeAndSubmitExam(
            int studentId,
            String examId,
            Map<String, Integer> answers) {

        Student student = studentsById.get(studentId);

        String studentName = student != null
                ? student.getName()
                : "Student #" + studentId;

        ExamDefinition exam = examsById.get(examId);

        String examTitle = exam != null
                ? exam.getTitle()
                : "Examination";

        List<Question> questions = getQuestionsForExam(examId);

        int total = questions.size();
        int score = 0;

        if (answers == null) {
            answers = new HashMap<>();
        }

        for (Question question : questions) {

            Integer selectedOption = answers.get(question.getId());

            int correctOption = question.getCorrectOptionIndex();

            if (selectedOption != null
                    && selectedOption.intValue() == correctOption) {
                score++;
            }
        }

        int percentage = total > 0
                ? (int) Math.round((double) score * 100 / total)
                : 0;

        int passingScore = exam != null
                ? exam.getPassingScore()
                : 60;

        boolean passed = percentage >= passingScore;

        String resultId =
                "res-" + resultIdSeq.incrementAndGet();

        String submittedAt = LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        );

        ExamResult result = new ExamResult(
                resultId,
                studentId,
                studentName,
                examId,
                examTitle,
                score,
                total,
                percentage,
                passed,
                submittedAt,
                new HashMap<>(answers)
        );

        results.add(result);

        return result;
    }

    public List<ExamResult> getResultsForStudent(int studentId) {

        List<ExamResult> studentResults = new ArrayList<>();

        synchronized (results) {
            for (ExamResult result : results) {
                if (result.getStudentId() == studentId) {
                    studentResults.add(result);
                }
            }
        }

        return studentResults;
    }

    public List<ExamResult> getAllResults() {

        synchronized (results) {
            return new ArrayList<>(results);
        }
    }

    public Map<String, Object> getAdminStats() {

        Map<String, Object> stats = new HashMap<>();

        stats.put("totalStudents", studentsById.size());
        stats.put("totalExams", examsById.size());
        stats.put("totalQuestions", questionsById.size());
        stats.put("totalSubmissions", results.size());

        int passedCount = 0;
        int scoreSum = 0;

        synchronized (results) {

            for (ExamResult result : results) {

                if (result.isPassed()) {
                    passedCount++;
                }

                scoreSum += result.getPercentage();
            }

            int averageScore = results.isEmpty()
                    ? 0
                    : Math.round((float) scoreSum / results.size());

            int passRate = results.isEmpty()
                    ? 0
                    : Math.round((float) passedCount * 100 / results.size());

            stats.put("avgScore", averageScore);
            stats.put("passRate", passRate);
        }

        return stats;
    }
}