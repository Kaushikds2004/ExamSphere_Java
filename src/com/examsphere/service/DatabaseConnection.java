package com.examsphere.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/examsphere";

    private static final String USER = "root";

    // Replace this with your actual MySQL root password.
    private static final String PASSWORD = "Dsk@2798";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL Driver not found on classpath: " + e.getMessage());
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static void main(String[] args) {

        try (Connection connection = getConnection()) {

            System.out.println("MySQL connection successful!");
            System.out.println("Database: "
                    + connection.getCatalog());

        } catch (SQLException e) {

            System.out.println("MySQL connection failed!");
            System.out.println("Error: " + e.getMessage());

        }
    }
}