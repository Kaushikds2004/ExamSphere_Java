package com.examsphere.model;

public class Admin extends User {

    private int adminId;
    private String role;

    public Admin() {
        super();
    }

    public Admin(
            int userId,
            String name,
            String email,
            String password,
            int adminId,
            String role) {

        super(userId, name, email, password);

        this.adminId = adminId;
        this.role = role;
    }

    public int getAdminId() {
        return adminId;
    }

    public void setAdminId(int adminId) {
        this.adminId = adminId;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}