package com.examsphere.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class JsonStorageService {

    private static final Path DATA_FOLDER = Paths.get("data");

    public JsonStorageService() {
        try {
            Files.createDirectories(DATA_FOLDER);
        } catch (IOException e) {
            throw new RuntimeException(
                "Unable to create JSON data folder.", e
            );
        }
    }

    // Save JSON content to a file
    public synchronized void saveJson(
            String fileName, String jsonContent) throws IOException {

        validateFileName(fileName);

        Path target = DATA_FOLDER.resolve(fileName);
        Path temporary = DATA_FOLDER.resolve(fileName + ".tmp");

        Files.writeString(
            temporary,
            jsonContent,
            StandardCharsets.UTF_8
        );

        try {
            Files.move(
                temporary,
                target,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            );
        } catch (IOException e) {
            Files.move(
                temporary,
                target,
                StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    // Read JSON content from a file
    public synchronized String readJson(
            String fileName) throws IOException {

        validateFileName(fileName);

        Path file = DATA_FOLDER.resolve(fileName);

        if (!Files.exists(file)) {
            saveJson(fileName, "[]");
        }

        return Files.readString(file, StandardCharsets.UTF_8);
    }

    // Initialize all required JSON files
    public void initializeFiles() throws IOException {

        String[] fileNames = {
            "exams.json",
            "questions.json",
            "students.json",
            "admins.json",
            "results.json"
        };

        Files.createDirectories(DATA_FOLDER);

        for (String fileName : fileNames) {
            Path file = DATA_FOLDER.resolve(fileName);

            if (!Files.exists(file)) {
                saveJson(fileName, "[]");
            }
        }

        System.out.println(
            "JSON storage initialized successfully."
        );
    }

    // Validate filenames to prevent writing outside the data folder
    private void validateFileName(String fileName) {

        if (fileName == null
                || fileName.isBlank()
                || fileName.contains("/")
                || fileName.contains("\\")
                || fileName.contains("..")) {

            throw new IllegalArgumentException(
                "Invalid JSON filename."
            );
        }
    }
}