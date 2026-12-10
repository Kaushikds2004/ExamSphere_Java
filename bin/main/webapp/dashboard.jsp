<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%!
private String escapeHtml(String value) {
if (value == null) {
return "";
}


    return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
}


%>
<%
String studentName = (String) session.getAttribute("studentName");
String studentEmail = (String) session.getAttribute("studentEmail");
String studentCourse = (String) session.getAttribute("studentCourse");


if (studentName == null || studentName.trim().isEmpty()) {
    response.sendRedirect("index.html");
    return;
}

if (studentEmail == null) {
    studentEmail = "";
}

if (studentCourse == null || studentCourse.trim().isEmpty()) {
    studentCourse = "MCA";
}


%>

<!DOCTYPE html>

<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Student Dashboard | ExamSphere</title>


<style>
    * {
        box-sizing: border-box;
        margin: 0;
        padding: 0;
    }

    body {
        font-family: Arial, sans-serif;
        background: #f3f6fc;
        color: #1e293b;
    }

    .header {
        background: #172554;
        color: white;
        padding: 22px 6%;
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 16px;
        flex-wrap: wrap;
    }

    .brand {
        font-size: 25px;
        font-weight: bold;
    }

    .brand span {
        color: #60a5fa;
    }

    .header p {
        color: #dbeafe;
        margin-top: 5px;
        font-size: 13px;
    }

    .logout {
        display: inline-block;
        padding: 10px 17px;
        background: #dc2626;
        color: white;
        text-decoration: none;
        border-radius: 7px;
    }

    .container {
        max-width: 1100px;
        margin: 35px auto;
        padding: 0 22px;
    }

    .welcome {
        margin-bottom: 25px;
    }

    .welcome h1 {
        font-size: 28px;
        margin-bottom: 9px;
    }

    .welcome p {
        color: #64748b;
        line-height: 1.6;
    }

    .profile {
        background: white;
        border: 1px solid #e2e8f0;
        border-radius: 12px;
        padding: 22px;
        margin-bottom: 25px;
    }

    .profile h2 {
        font-size: 19px;
        margin-bottom: 17px;
    }

    .profile-details {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
        gap: 18px;
    }

    .label {
        display: block;
        color: #64748b;
        font-size: 13px;
        margin-bottom: 7px;
    }

    .value {
        font-weight: 600;
        overflow-wrap: anywhere;
    }

    .cards {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
        gap: 20px;
    }

    .card {
        background: white;
        border: 1px solid #e2e8f0;
        border-radius: 12px;
        padding: 23px;
    }

    .card h2 {
        font-size: 18px;
        margin-bottom: 11px;
    }

    .card p {
        color: #64748b;
        font-size: 14px;
        line-height: 1.6;
        margin-bottom: 19px;
    }

    .button {
        display: inline-block;
        background: #2563eb;
        color: white;
        text-decoration: none;
        padding: 11px 15px;
        border-radius: 7px;
        font-size: 14px;
    }

    .notice {
        background: #eff6ff;
        border: 1px solid #bfdbfe;
        color: #1e40af;
        padding: 15px;
        border-radius: 9px;
        margin-top: 25px;
        line-height: 1.6;
        font-size: 14px;
    }

    footer {
        text-align: center;
        color: #64748b;
        padding: 25px 15px;
        font-size: 13px;
    }
</style>


</head>

<body>
    <header class="header">
        <div>
            <div class="brand">Exam<span>Sphere</span></div>
            <p>Online Examination System</p>
        </div>


    <a class="logout" href="logout">Logout</a>
</header>

<main class="container">

