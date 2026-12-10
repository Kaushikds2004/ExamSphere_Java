package com.examsphere.service;

import com.examsphere.model.Admin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AdminDAO {

    public Admin loginAdmin(String email, String password)
            throws SQLException {

        if (email == null || password == null
                || email.trim().isEmpty()
                || password.isEmpty()) {
            return null;
        }

        String sql = "SELECT admin_id, name, email, password "
                + "FROM admins "
                + "WHERE LOWER(TRIM(email)) = LOWER(?) "
                + "AND password = ?";

        try (Connection connection =
                     DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email.trim());
            statement.setString(2, password);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    int adminId = resultSet.getInt("admin_id");

                    return new Admin(
                            adminId,
                            resultSet.getString("name"),
                            resultSet.getString("email"),
                            resultSet.getString("password"),
                            adminId,
                            "Super Administrator"
                    );
                }
            }
        }

        return null;
    }
}