<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

<!DOCTYPE html>

<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login | ExamSphere</title>


<link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">
<link rel="stylesheet"
      href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css">


</head>

<body>
    <main class="auth-wrapper">
        <section class="auth-card">

```
        <div class="auth-header">
            <div class="auth-header-icon">
                <i class="fa-solid fa-graduation-cap"></i>
            </div>
            <h1>Welcome to ExamSphere</h1>
            <p>Sign in to continue to your examination portal.</p>
        </div>

        <%
            String error = request.getParameter("error");
            String message = null;

            if ("missing".equals(error)) {
                message = "Please enter your email and password.";
            } else if ("invalid".equals(error)) {
                message = "Invalid email or password.";
            } else if ("role".equals(error)) {
                message = "Please select a valid account type.";
            } else if ("server".equals(error)) {
                message = "A server error occurred. Please try again.";
            }

            if (message != null) {
        %>
            <div class="message error" role="alert">
                <i class="fa-solid fa-circle-exclamation"></i>
                <%= message %>
            </div>
        <%
            }
        %>

        <form id="loginForm"
              action="${pageContext.request.contextPath}/login"
              method="post">

            <div class="form-group">
                <label class="form-label" for="role">Sign in as</label>
                <div class="input-container">
                    <i class="fa-solid fa-user-shield input-icon-left"></i>
                    <select class="input-field" id="role" name="role" required>
                        <option value="student">Student</option>
                        <option value="admin">Administrator</option>
                    </select>
                </div>
            </div>

            <div class="form-group">
                <label class="form-label" for="email">Email Address</label>
                <div class="input-container">
                    <i class="fa-solid fa-envelope input-icon-left"></i>
                    <input class="input-field"
                           type="email"
                           id="email"
                           name="email"
                           placeholder="Enter your registered email"
                           autocomplete="username"
                           required>
                </div>
            </div>

            <div class="form-group">
                <label class="form-label" for="password">Password</label>
                <div class="input-container">
                    <i class="fa-solid fa-lock input-icon-left"></i>
                    <input class="input-field"
                           type="password"
                           id="password"
                           name="password"
                           placeholder="Enter your password"
                           autocomplete="current-password"
                           required>
                </div>
            </div>

            <button class="btn btn-primary" type="submit">
                <i class="fa-solid fa-right-to-bracket"></i>
                Sign In
            </button>
        </form>

        <div class="footer">
            ExamSphere &copy; 2026 | Online Examination System
        </div>

    </section>
</main>


</body>
</html>
