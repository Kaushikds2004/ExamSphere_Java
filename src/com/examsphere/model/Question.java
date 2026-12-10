package com.examsphere.model;


import java.util.ArrayList;
import java.util.List;

public class Question {
    private String id;
    private String examId;
    private String questionText;
    private List<String> options;
    private int correctOptionIndex; // 0 to 3
    private String explanation;

    public Question() {
        this.options = new ArrayList<>();
    }

    public Question(String id, String examId, String questionText, List<String> options, int correctOptionIndex, String explanation) {
        this.id = id;
        this.examId = examId;
        this.questionText = questionText;
        this.options = options != null ? options : new ArrayList<>();
        this.correctOptionIndex = correctOptionIndex;
        this.explanation = explanation;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getExamId() {
        return examId;
    }

    public void setExamId(String examId) {
        this.examId = examId;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public int getCorrectOptionIndex() {
        return correctOptionIndex;
    }

    public void setCorrectOptionIndex(int correctOptionIndex) {
        this.correctOptionIndex = correctOptionIndex;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }
}
