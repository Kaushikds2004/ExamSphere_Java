package com.examsphere.web;

import com.examsphere.model.Admin;
import com.examsphere.model.Student;
import com.examsphere.service.AdminDAO;
import com.examsphere.service.StudentDAO;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {


private static final long serialVersionUID = 1L;

private final StudentDAO studentDAO = new StudentDAO();
private final AdminDAO adminDAO = new AdminDAO();

@Override
protected void doPost(HttpServletRequest request,
                      HttpServletResponse response)
        throws ServletException, IOException {

    request.setCharacterEncoding("UTF-8");
    response.setContentType("text/html;charset=UTF-8");

    String email = request.getParameter("email");
    String password = request.getParameter("password");
    String role = request.getParameter("role");

    if (email == null || password == null || role == null
            || email.trim().isEmpty()
            || password.isEmpty()) {

        response.sendRedirect(
            request.getContextPath() + "/login.jsp?error=missing"
        );
        return;
    }

    email = email.trim();

    HttpSession session = request.getSession();

    try {
        if ("student".equalsIgnoreCase(role)) {

            Student student = studentDAO.loginStudent(email, password);

            if (student != null) {
                session.setAttribute("loggedInUser", student);
                session.setAttribute("userRole", "student");
                response.sendRedirect(
                    request.getContextPath() + "/dashboard.jsp"
                );
            } else {
                response.sendRedirect(
                    request.getContextPath() + "/login.jsp?error=invalid"
                );
            }

        } else if ("admin".equalsIgnoreCase(role)) {

            Admin admin = adminDAO.loginAdmin(email, password);

            if (admin != null) {
                session.setAttribute("loggedInUser", admin);
                session.setAttribute("userRole", "admin");
                response.sendRedirect(
                    request.getContextPath() + "/dashboard.jsp"
                );
            } else {
                response.sendRedirect(
                    request.getContextPath() + "/login.jsp?error=invalid"
                );
            }

        } else {
            response.sendRedirect(
                request.getContextPath() + "/login.jsp?error=role"
            );
        }

    } catch (Exception e) {
        getServletContext().log("ExamSphere login failed.", e);

        response.sendRedirect(
            request.getContextPath() + "/login.jsp?error=server"
        );
    }
}


}
