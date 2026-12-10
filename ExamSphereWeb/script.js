/* =========================================================
   ExamSphere — Online Examination System
   Modern Client-Side Application Logic (ES6)
   ========================================================= */

   const API_BASE = "http://localhost:8081/api";

// Application State
let currentAuthRole = "student"; // "student" or "admin"
let authToken = sessionStorage.getItem("examSphereToken") || null;
let currentUser = null;
let currentRole = sessionStorage.getItem("examSphereRole") || null;

// Examination Runtime State
let availableExams = [];
let currentExam = null;
let currentQuestions = [];
let currentQuestionIndex = 0;
let userAnswers = {}; // { questionId: selectedIndex }
let examTimerInterval = null;
let timeRemainingSeconds = 0;
let pendingDeleteAction = null;

/* =========================================================
   DOM Helpers
   ========================================================= */

function $(id) {
    return document.getElementById(id);
}

function showToast(message, type = "info") {
    const container = $("toast-container");
    if (!container) return;

    const toast = document.createElement("div");
    toast.className = `toast toast-${type}`;

    let iconClass = "fa-solid fa-circle-info";

    if (type === "success") {
        iconClass = "fa-solid fa-circle-check";
    }

    if (type === "error") {
        iconClass = "fa-solid fa-triangle-exclamation";
    }

    toast.innerHTML = `
        <i class="${iconClass} toast-icon"></i>
        <div class="toast-msg">${escapeHtml(message)}</div>
        <button
            type="button"
            class="toast-close"
            aria-label="Close"
        >&times;</button>
    `;

    const closeBtn = toast.querySelector(".toast-close");
    closeBtn.addEventListener("click", () => toast.remove());

    container.appendChild(toast);

    setTimeout(() => {
        if (toast.parentElement) {
            toast.style.opacity = "0";
            toast.style.transform = "translateX(30px)";

            setTimeout(() => toast.remove(), 250);
        }
    }, 4200);

    // Backward-compatibility message element
    const legacyMsg = $("message");

    if (legacyMsg) {
        legacyMsg.textContent = message;
        legacyMsg.style.display = "block";

        legacyMsg.style.color =
            type === "error"
                ? "#dc2626"
                : type === "success"
                    ? "#16a34a"
                    : "#4f46e5";
    }
}

function escapeHtml(str) {
    if (str === null || str === undefined) {
        return "";
    }

    return String(str)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}

function setBtnLoading(
    button,
    isLoading,
    loadingText = "Please wait..."
) {
    if (!button) return;

    if (isLoading) {
        button.dataset.originalHtml = button.innerHTML;
        button.disabled = true;

        button.innerHTML = `
            <i class="fa-solid fa-spinner fa-spin"></i>
            ${loadingText}
        `;
    } else {
        if (button.dataset.originalHtml) {
            button.innerHTML = button.dataset.originalHtml;
        }

        button.disabled = false;
    }
}

/* =========================================================
   API Request Wrapper with Session Token
   ========================================================= */

async function apiRequest(endpoint, options = {}) {
    const headers = {
        "Content-Type": "application/json",
        ...(options.headers || {})
    };

    if (authToken) {
        headers["Authorization"] = `Bearer ${authToken}`;
        headers["X-Auth-Token"] = authToken;
    }

    let response;

    try {
        response = await fetch(API_BASE + endpoint, {
            ...options,
            headers
        });
    } catch (networkErr) {
        throw new Error(
            "Could not connect to ExamSphere server. " +
            "Make sure Java ExamWebServer is running on port 8081."
        );
    }

    const responseText = await response.text();
    let data = null;

    if (responseText) {
        try {
            data = JSON.parse(responseText);
        } catch {
            throw new Error(
                "The server returned an unexpected response format."
            );
        }
    }

    if (!response.ok) {
        const errorMsg =
            data?.error ||
            data?.message ||
            `Request failed (HTTP ${response.status})`;

        throw new Error(errorMsg);
    }

    return data;
}

/* =========================================================
   View Navigation Manager
   ========================================================= */

function showView(viewName) {
    const views = {
        landing: $("landingSection"),
        auth: $("authSection"),
        studentDashboard: $("studentDashboardSection"),
        adminDashboard: $("adminDashboardSection"),
        liveExam: $("liveExamSection"),
        resultView: $("resultSectionView")
    };

    // Hide all views
    Object.values(views).forEach(view => {
        if (view) {
            view.style.display = "none";
        }
    });

    // Show requested view
    if (views[viewName]) {
        views[viewName].style.display = "block";
    }

    // Update top navigation bar visibility
    const appNavbar = $("appNavbar");
    const publicNavLinks = $("publicNavLinks");
    const navActions = $("navActions");
    const navUserMenu = $("navUserMenu");

    if (viewName === "adminDashboard") {
        // Admin has a separate sidebar and topbar layout.
        if (appNavbar) {
            appNavbar.style.display = "none";
        }
    } else {
        if (appNavbar) {
            appNavbar.style.display = "block";
        }

        if (authToken && currentUser) {
            if (publicNavLinks) {
                publicNavLinks.style.display = "none";
            }

            if (navActions) {
                navActions.style.display = "none";
            }

            if (navUserMenu) {
                navUserMenu.style.display = "flex";
            }

            const nameEl = $("navUserName");

            if (nameEl) {
                nameEl.textContent = currentUser.name || "User";
            }
        } else {
            if (publicNavLinks) {
                publicNavLinks.style.display = "flex";
            }

            if (navActions) {
                navActions.style.display = "flex";
            }

            if (navUserMenu) {
                navUserMenu.style.display = "none";
            }
        }
    }

    window.scrollTo({
        top: 0,
        behavior: "smooth"
    });
}

/* =========================================================
   Authentication (Login & Register)
   ========================================================= */

function setAuthRole(role) {
    currentAuthRole = role;

    const studentBtn = $("roleStudentBtn");
    const adminBtn = $("roleAdminBtn");
    const emailLabel = $("loginEmailLabel");
    const emailInput = $("loginEmail");
    const titleEl = $("authCardTitle");
    const subtitleEl = $("authCardSubtitle");
    const iconEl = $("authHeaderIcon");
    const switchWrapper = $("authSwitchContainer");

    if (role === "admin") {
        if (studentBtn) {
            studentBtn.classList.remove("active");
        }

        if (adminBtn) {
            adminBtn.classList.add("active");
        }

        if (emailLabel) {
            emailLabel.textContent = "Administrator Email";
        }

        if (emailInput) {
            emailInput.placeholder = "admin@examsphere.com";
        }

        if (titleEl) {
            titleEl.textContent = "Administrator Portal";
        }

        if (subtitleEl) {
            subtitleEl.textContent =
                "Sign in to access system administration";
        }

        if (iconEl) {
            iconEl.innerHTML =
                '<i class="fa-solid fa-shield-halved"></i>';
        }

        if (switchWrapper) {
            switchWrapper.style.display = "none";
        }

        // Ensure the login form is visible.
        showAuthForm("login");
    } else {
        if (adminBtn) {
            adminBtn.classList.remove("active");
        }

        if (studentBtn) {
            studentBtn.classList.add("active");
        }

        if (emailLabel) {
            emailLabel.textContent = "Student Email Address";
        }

        if (emailInput) {
            emailInput.placeholder = "student@example.com";
        }

        if (titleEl) {
            titleEl.textContent = "Student Sign In";
        }

        if (subtitleEl) {
            subtitleEl.textContent =
                "Sign in to access examinations and results";
        }

        if (iconEl) {
            iconEl.innerHTML =
                '<i class="fa-solid fa-user-graduate"></i>';
        }

        if (switchWrapper) {
            switchWrapper.style.display = "block";
        }
    }
}

function showAuthForm(mode) {
    const loginForm = $("loginForm");
    const registerForm = $("registerForm");
    const switchPrompt = $("authSwitchPrompt");
    const switchBtn = $("authSwitchBtn");
    const titleEl = $("authCardTitle");
    const subtitleEl = $("authCardSubtitle");
    const rolePills = $("authRolePills");

    if (mode === "register") {
        if (loginForm) {
            loginForm.style.display = "none";
        }

        if (registerForm) {
            registerForm.style.display = "block";
        }

        if (switchPrompt) {
            switchPrompt.textContent = "Already have an account?";
        }

        if (switchBtn) {
            switchBtn.textContent = "Sign In";
        }

        if (titleEl) {
            titleEl.textContent = "Create Student Account";
        }

        if (subtitleEl) {
            subtitleEl.textContent =
                "Register to take online tests & track results";
        }

        if (rolePills) {
            rolePills.style.display = "none";
        }
    } else {
        if (registerForm) {
            registerForm.style.display = "none";
        }

        if (loginForm) {
            loginForm.style.display = "block";
        }

        if (switchPrompt) {
            switchPrompt.textContent = "Don't have an account?";
        }

        if (switchBtn) {
            switchBtn.textContent = "Create Account";
        }

        if (rolePills) {
            rolePills.style.display = "flex";
        }

        setAuthRole(currentAuthRole);
    }
}

// Password Visibility Toggle
function setupPasswordToggle(btnId, inputId) {
    const btn = $(btnId);
    const input = $(inputId);

    if (!btn || !input) {
        return;
    }

    btn.addEventListener("click", () => {
        const isPassword = input.type === "password";

        input.type = isPassword ? "text" : "password";

        btn.innerHTML = isPassword
            ? '<i class="fa-regular fa-eye-slash"></i>'
            : '<i class="fa-regular fa-eye"></i>';
    });
}

// Login Submission
if ($("loginForm")) {
    $("loginForm").addEventListener("submit", async (e) => {
        e.preventDefault();

        const submitBtn = $("loginSubmitBtn");
        const email = $("loginEmail").value.trim();
        const password = $("loginPassword").value;

        if (!email || !password) {
            showToast(
                "Please enter both email and password.",
                "error"
            );
            return;
        }

        setBtnLoading(submitBtn, true, "Signing in...");

        // Determine whether to use admin or student endpoint.
        const isExplicitAdmin = currentAuthRole === "admin";

        const isKnownAdminEmail =
            email.toLowerCase() === "admin@examsphere.com";

        const endpoint =
            (isExplicitAdmin || isKnownAdminEmail)
                ? "/auth/admin-login"
                : "/auth/student-login";

        try {
            const data = await apiRequest(endpoint, {
                method: "POST",
                body: JSON.stringify({
                    email,
                    password
                })
            });

            handleSuccessfulLogin(data);
        } catch (err) {
            // If student login failed for the known admin email,
            // attempt the admin login endpoint.
            if (
                endpoint === "/auth/student-login" &&
                isKnownAdminEmail
            ) {
                try {
                    const adminData = await apiRequest(
                        "/auth/admin-login",
                        {
                            method: "POST",
                            body: JSON.stringify({
                                email,
                                password
                            })
                        }
                    );

                    handleSuccessfulLogin(adminData);
                    return;
                } catch {
                    // Fall through to show the original error.
                }
            }

            showToast(err.message, "error");
        } finally {
            setBtnLoading(submitBtn, false);
        }
    });
}
function handleSuccessfulLogin(data) {
    authToken = data.token;
    currentRole = data.role || (data.admin ? "admin" : "student");
    currentUser = data.admin || data.student || data.user;

    sessionStorage.setItem("examSphereToken", authToken);
    sessionStorage.setItem("examSphereRole", currentRole);
    sessionStorage.setItem("examSphereUser", JSON.stringify(currentUser));

    if ($("loginForm")) {
        $("loginForm").reset();
    }

    showToast(data.message || "Signed in successfully!", "success");

    if (currentRole === "admin") {
        openAdminDashboard();
    } else {
        openStudentDashboard();
    }
}

/* =========================================================
   Student Registration Submission
   ========================================================= */

if ($("registerForm")) {
    $("registerForm").addEventListener("submit", async (e) => {
        e.preventDefault();

        const submitBtn = $("registerSubmitBtn");
        const name = $("regName").value.trim();
        const email = $("regEmail").value.trim().toLowerCase();
        const password = $("regPassword").value;
        const course = $("regCourse").value;

        if (name.length < 2) {
            showToast(
                "Please enter a name with at least two characters.",
                "error"
            );
            return;
        }

        if (!email || !email.includes("@")) {
            showToast("Please enter a valid email address.", "error");
            return;
        }

        if (password.length < 6) {
            showToast(
                "Password must be at least 6 characters long.",
                "error"
            );
            return;
        }

        if (!course) {
            showToast(
                "Please select your academic program.",
                "error"
            );
            return;
        }

        setBtnLoading(submitBtn, true, "Registering...");

        try {
            const data = await apiRequest("/auth/register", {
                method: "POST",
                body: JSON.stringify({
                    name,
                    email,
                    password,
                    course
                })
            });

            handleSuccessfulLogin(data);
        } catch (err) {
            showToast(err.message, "error");
        } finally {
            setBtnLoading(submitBtn, false);
        }
    });
}

/* =========================================================
   Student Dashboard
   ========================================================= */

async function openStudentDashboard() {
    if (!currentUser || currentRole !== "student") {
        showView("auth");
        return;
    }

    showView("studentDashboard");

    const welcomeHeading = $("studentWelcomeHeading");

    if (welcomeHeading) {
        welcomeHeading.textContent =
            `Welcome back, ${currentUser.name || "Student"}!`;
    }

    const courseBadge = $("studentCourseBadge");

    if (courseBadge) {
        courseBadge.textContent =
            `${currentUser.course || "MCA"} Program`;
    }

    // Load available examinations.
    await loadStudentExams();

    // Load student examination history and statistics.
    await loadStudentResults();
}

/* =========================================================
   Load Available Examinations for Students
   ========================================================= */

async function loadStudentExams() {
    try {
        const exams = await apiRequest("/exams");

        availableExams = Array.isArray(exams) ? exams : [];

        const countEl = $("studentAvailableExamsCount");

        if (countEl) {
            countEl.textContent = availableExams.length;
        }

        const container = $("studentExamList");

        if (!container) {
            return;
        }

        if (availableExams.length === 0) {
            container.innerHTML = `
                <div style="
                    grid-column: 1 / -1;
                    text-align: center;
                    padding: 40px;
                    background: white;
                    border-radius: var(--radius-lg);
                    border: 1px solid var(--border);
                ">
                    <i
                        class="fa-solid fa-file-circle-xmark"
                        style="
                            font-size: 32px;
                            color: var(--slate-400);
                            margin-bottom: 12px;
                        "
                    ></i>

                    <h4 style="
                        font-size: 16px;
                        color: var(--navy-800);
                    ">
                        No Examinations Available
                    </h4>

                    <p style="
                        font-size: 13.5px;
                        color: var(--slate-500);
                    ">
                        The administrator has not configured any
                        examinations yet.
                    </p>
                </div>
            `;

            return;
        }

        container.innerHTML = availableExams.map(exam => `
            <div class="exam-card">
                <div>
                    <span class="exam-card-category">
                        ${escapeHtml(exam.course || "General")}
                    </span>

                    <h4>${escapeHtml(exam.title)}</h4>

                    <p class="exam-card-desc">
                        ${escapeHtml(
                            exam.description ||
                            "Comprehensive test of syllabus topics and concepts."
                        )}
                    </p>
                </div>

                <div>
                    <div class="exam-meta-pills">
                        <span>
                            <i class="fa-regular fa-clock"></i>
                            ${exam.durationMinutes || 15} Mins
                        </span>

                        <span>
                            <i class="fa-solid fa-bullseye"></i>
                            ${exam.passingScore || 50}% Passing
                        </span>
                    </div>

                    <button
                        type="button"
                        class="btn btn-primary"
                        style="width: 100%;"
                        onclick="startExam('${escapeHtml(exam.id)}')"
                    >
                        <i class="fa-solid fa-play"></i>
                        Start Examination
                    </button>
                </div>
            </div>
        `).join("");

    } catch (err) {
        showToast(
            "Unable to load examinations: " + err.message,
            "error"
        );
    }
}

/* =========================================================
   Load Student Examination Results
   ========================================================= */

async function loadStudentResults() {
    if (!currentUser) {
        return;
    }

    const studentId =
        currentUser.studentId || currentUser.userId;

    try {
        const results = await apiRequest(
            `/results?studentId=${encodeURIComponent(studentId)}`
        );

        const resultList = Array.isArray(results) ? results : [];

        // Calculate statistics.
        const attemptedCount = resultList.length;

        const passedCount = resultList.filter(r =>
            r.passed === true ||
            r.passed === "true" ||
            r.passed === 1
        ).length;

        const avgScore = attemptedCount > 0
            ? Math.round(
                resultList.reduce(
                    (total, result) =>
                        total + (Number(result.percentage) || 0),
                    0
                ) / attemptedCount
            )
            : 0;

        if ($("studentAttemptedCount")) {
            $("studentAttemptedCount").textContent = attemptedCount;
        }

        if ($("studentPassedCount")) {
            $("studentPassedCount").textContent = passedCount;
        }

        if ($("studentAvgScore")) {
            $("studentAvgScore").textContent = `${avgScore}%`;
        }

        // Render recent examination submissions.
        const tbody = $("studentResultsTableBody");

        if (!tbody) {
            return;
        }

        if (resultList.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td
                        colspan="5"
                        style="
                            text-align: center;
                            color: var(--slate-400);
                            padding: 24px;
                        "
                    >
                        No examination attempts recorded yet.
                    </td>
                </tr>
            `;

            return;
        }

        tbody.innerHTML = resultList.map(r => {
            const isPassed =
                r.passed === true ||
                r.passed === "true" ||
                r.passed === 1;

            const badgeClass =
                isPassed ? "badge-success" : "badge-danger";

            const badgeText =
                isPassed ? "PASS" : "FAIL";

            const badgeIcon =
                isPassed ? "fa-circle-check" : "fa-circle-xmark";

            return `
                <tr>
                    <td style="font-weight: 600;">
                        ${escapeHtml(r.examTitle || r.examId)}
                    </td>

                    <td>
                        <strong>${escapeHtml(r.score)}</strong>
                        /
                        ${escapeHtml(r.totalQuestions)}
                    </td>

                    <td>
                        <strong style="color: var(--primary);">
                            ${escapeHtml(r.percentage)}%
                        </strong>
                    </td>

                    <td>
                        <span class="badge ${badgeClass}">
                            <i class="fa-solid ${badgeIcon}"></i>
                            ${badgeText}
                        </span>
                    </td>

                    <td style="color: var(--slate-500);">
                        ${escapeHtml(r.submittedAt || "-")}
                    </td>
                </tr>
            `;
        }).join("");

    } catch (err) {
        console.error("Results load error:", err);
    }
}

/* =========================================================
   Separate Administrator Dashboard
   ========================================================= */

async function openAdminDashboard() {
    if (!currentUser || currentRole !== "admin") {
        showView("auth");
        return;
    }

    showView("adminDashboard");

    if ($("adminSidebarName")) {
        $("adminSidebarName").textContent =
            currentUser.name || "System Admin";
    }

    if ($("adminSidebarRole")) {
        $("adminSidebarRole").textContent =
            currentUser.role || "Super Administrator";
    }

    if ($("adminTopBarName")) {
        $("adminTopBarName").textContent =
            currentUser.name || "Admin";
    }

    // Open the overview tab by default.
    switchAdminTab("overview");
}

/* =========================================================
   Administrator Tab Navigation
   ========================================================= */

function switchAdminTab(tabName) {
    const tabs = [
        "overview",
        "exams",
        "questions",
        "students",
        "results"
    ];

    const buttons = {
        overview: $("adminTabBtnOverview"),
        exams: $("adminTabBtnExams"),
        questions: $("adminTabBtnQuestions"),
        students: $("adminTabBtnStudents"),
        results: $("adminTabBtnResults")
    };

    const panes = {
        overview: $("adminViewOverview"),
        exams: $("adminViewExams"),
        questions: $("adminViewQuestions"),
        students: $("adminViewStudents"),
        results: $("adminViewResults")
    };

    tabs.forEach(tab => {
        if (panes[tab]) {
            panes[tab].style.display =
                tab === tabName ? "block" : "none";
        }

        if (buttons[tab]) {
            if (tab === tabName) {
                buttons[tab].classList.add("active");
            } else {
                buttons[tab].classList.remove("active");
            }
        }
    });

    const titleEl = $("adminViewTitle");

    if (titleEl) {
        const titles = {
            overview: "Dashboard Overview",
            exams: "Manage Examinations",
            questions: "Manage Question Bank",
            students: "Registered Students Directory",
            results: "Examination Results & Audit"
        };

        titleEl.textContent = titles[tabName] || "Administration";
    }

    // Load data for the selected tab.
    if (tabName === "overview") {
        loadAdminOverview();
    } else if (tabName === "exams") {
        loadAdminExams();
    } else if (tabName === "questions") {
        loadAdminQuestions();
    } else if (tabName === "students") {
        loadAdminStudents();
    } else if (tabName === "results") {
        loadAdminResults();
    }
}
/* =========================================================
   Administrator Overview
   ========================================================= */

async function loadAdminOverview() {
    try {
        const stats = await apiRequest("/admin/stats");

        if ($("adminStatStudents")) {
            $("adminStatStudents").textContent =
                stats.totalStudents ?? 0;
        }

        if ($("adminStatExams")) {
            $("adminStatExams").textContent =
                stats.totalExams ?? 0;
        }

        if ($("adminStatQuestions")) {
            $("adminStatQuestions").textContent =
                stats.totalQuestions ?? 0;
        }

        if ($("adminStatSubmissions")) {
            $("adminStatSubmissions").textContent =
                stats.totalSubmissions ?? 0;
        }

        // Load recent submissions.
        const results = await apiRequest("/admin/results");
        const tbody = $("adminOverviewResultsBody");

        if (!tbody) return;

        const list = Array.isArray(results)
            ? results.slice(0, 10)
            : [];

        if (list.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td
                        colspan="6"
                        style="
                            text-align: center;
                            color: var(--slate-400);
                            padding: 20px;
                        "
                    >
                        No examination submissions found in MySQL.
                    </td>
                </tr>
            `;
            return;
        }

        tbody.innerHTML = list.map(r => {
            const isPassed =
                r.passed === true ||
                r.passed === "true" ||
                r.passed === 1;

            return `
                <tr>
                    <td style="font-weight: 600;">
                        ${escapeHtml(
                            r.studentName || `Student #${r.studentId}`
                        )}
                    </td>

                    <td>
                        ${escapeHtml(r.examTitle || r.examId)}
                    </td>

                    <td>
                        <strong>${escapeHtml(r.score)}</strong>
                        /
                        ${escapeHtml(r.totalQuestions)}
                    </td>

                    <td>
                        <strong style="color: var(--primary);">
                            ${escapeHtml(r.percentage)}%
                        </strong>
                    </td>

                    <td>
                        <span class="badge ${
                            isPassed ? "badge-success" : "badge-danger"
                        }">
                            ${isPassed ? "PASS" : "FAIL"}
                        </span>
                    </td>

                    <td style="color: var(--slate-500);">
                        ${escapeHtml(r.submittedAt || "-")}
                    </td>
                </tr>
            `;
        }).join("");

    } catch (err) {
        showToast(
            "Could not load administrative overview: " + err.message,
            "error"
        );
    }
}

/* =========================================================
   Administrator Examination Management
   ========================================================= */

let adminExamsCache = [];

async function loadAdminExams() {
    try {
        const exams = await apiRequest("/exams");

        adminExamsCache = Array.isArray(exams)
            ? exams
            : [];

        renderAdminExamsTable(adminExamsCache);

    } catch (err) {
        showToast(
            "Could not load exams: " + err.message,
            "error"
        );
    }
}

function renderAdminExamsTable(list) {
    const tbody = $("adminExamsTableBody");

    if (!tbody) return;

    if (!Array.isArray(list) || list.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td
                    colspan="6"
                    style="
                        text-align: center;
                        color: var(--slate-400);
                        padding: 20px;
                    "
                >
                    No examinations configured.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = list.map(exam => `
        <tr>
            <td>
                <code>${escapeHtml(exam.id)}</code>
            </td>

            <td style="font-weight: 600;">
                ${escapeHtml(exam.title)}
            </td>

            <td>
                <span class="badge badge-primary">
                    ${escapeHtml(exam.course || "General")}
                </span>
            </td>

            <td>
                ${escapeHtml(exam.durationMinutes || 15)} Mins
            </td>

            <td>
                <strong>
                    ${escapeHtml(exam.passingScore || 50)}%
                </strong>
            </td>

            <td>
                <div class="action-btn-group">
                    <button
                        type="button"
                        class="action-icon-btn btn-edit"
                        title="Edit Exam"
                        onclick="openEditExamModal('${escapeHtml(exam.id)}')"
                    >
                        <i class="fa-solid fa-pen-to-square"></i>
                    </button>

                    <button
                        type="button"
                        class="action-icon-btn"
                        title="Manage Questions"
                        onclick="openQuestionsForExam('${escapeHtml(exam.id)}')"
                    >
                        <i class="fa-solid fa-list-check"></i>
                    </button>

                    <button
                        type="button"
                        class="action-icon-btn btn-delete"
                        title="Delete Exam"
                        onclick="confirmDeleteExam(
                            '${escapeHtml(exam.id)}',
                            '${escapeHtml(exam.title)}'
                        )"
                    >
                        <i class="fa-solid fa-trash-can"></i>
                    </button>
                </div>
            </td>
        </tr>
    `).join("");
}

/* =========================================================
   Administrator Question Bank
   ========================================================= */

let adminQuestionsCache = [];

async function loadAdminQuestions() {
    try {
        // Load examinations for the filter and question form.
        const exams = await apiRequest("/exams");

        const examSelect = $("adminQuestionExamFilter");
        const modalSelect = $("modalQuestionExamSelect");

        if (examSelect && Array.isArray(exams)) {
            const currentValue = examSelect.value;

            examSelect.innerHTML = `
                <option value="">-- All Examinations --</option>
            ` + exams.map(exam => `
                <option value="${escapeHtml(exam.id)}">
                    ${escapeHtml(exam.title)}
                </option>
            `).join("");

            if (currentValue) {
                examSelect.value = currentValue;
            }
        }

        if (modalSelect && Array.isArray(exams)) {
            modalSelect.innerHTML = `
                <option value="">-- Select Examination --</option>
            ` + exams.map(exam => `
                <option value="${escapeHtml(exam.id)}">
                    ${escapeHtml(exam.title)}
                </option>
            `).join("");
        }

        const selectedExamId = examSelect
            ? examSelect.value
            : "";

        const endpoint = selectedExamId
            ? `/questions?examId=${encodeURIComponent(selectedExamId)}`
            : "/questions";

        const questions = await apiRequest(endpoint);

        adminQuestionsCache = Array.isArray(questions)
            ? questions
            : [];

        renderAdminQuestionsTable(adminQuestionsCache);

    } catch (err) {
        showToast(
            "Could not load question bank: " + err.message,
            "error"
        );
    }
}

function renderAdminQuestionsTable(list) {
    const tbody = $("adminQuestionsTableBody");

    if (!tbody) return;

    if (!Array.isArray(list) || list.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td
                    colspan="6"
                    style="
                        text-align: center;
                        color: var(--slate-400);
                        padding: 24px;
                    "
                >
                    No questions found for the selected examination.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = list.map(question => {
        const options = Array.isArray(question.options)
            ? question.options
            : [];

        const correctIndex =
            Number(question.correctOptionIndex ?? 0);

        const optionsHtml = options.map((option, index) => {
            const isCorrect = index === correctIndex;

            return `
                <div style="
                    font-size: 12px;
                    margin-bottom: 2px;
                    ${
                        isCorrect
                            ? "color: var(--success); font-weight: 700;"
                            : "color: var(--slate-500);"
                    }
                ">
                    ${String.fromCharCode(65 + index)}:
                    ${escapeHtml(option)}
                    ${isCorrect ? "✓" : ""}
                </div>
            `;
        }).join("");

        const correctLetter =
            String.fromCharCode(65 + correctIndex);

        return `
            <tr>
                <td>
                    <code>${escapeHtml(question.id)}</code>
                </td>

                <td style="font-weight: 600; max-width: 260px;">
                    ${escapeHtml(question.questionText)}
                </td>

                <td style="min-width: 180px;">
                    ${optionsHtml}
                </td>

                <td>
                    <span class="badge badge-success">
                        Option ${correctLetter}
                    </span>
                </td>

                <td style="
                    font-size: 12px;
                    color: var(--slate-500);
                    max-width: 200px;
                ">
                    ${escapeHtml(question.explanation || "-")}
                </td>

                <td>
                    <div class="action-btn-group">
                        <button
                            type="button"
                            class="action-icon-btn btn-edit"
                            title="Edit Question"
                            onclick="openEditQuestionModal('${escapeHtml(question.id)}')"
                        >
                            <i class="fa-solid fa-pen-to-square"></i>
                        </button>

                        <button
                            type="button"
                            class="action-icon-btn btn-delete"
                            title="Delete Question"
                            onclick="confirmDeleteQuestion('${escapeHtml(question.id)}')"
                        >
                            <i class="fa-solid fa-trash-can"></i>
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }).join("");
}

/* =========================================================
   Administrator Students Directory
   Includes Search, Display and Delete
   ========================================================= */

let adminStudentsCache = [];

async function loadAdminStudents() {
    try {
        const students = await apiRequest("/admin/students");

        adminStudentsCache = Array.isArray(students)
            ? students
            : [];

        // Apply the current search text after reloading.
        const searchInput = $("adminStudentSearch");

        if (searchInput && searchInput.value.trim()) {
            filterAdminStudents(searchInput.value);
        } else {
            renderAdminStudentsTable(adminStudentsCache);
        }

    } catch (err) {
        showToast(
            "Could not load registered students: " + err.message,
            "error"
        );
    }
}

function renderAdminStudentsTable(list) {
    const tbody = $("adminStudentsTableBody");

    if (!tbody) return;

    if (!Array.isArray(list) || list.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td
                    colspan="6"
                    style="
                        text-align: center;
                        color: var(--slate-400);
                        padding: 24px;
                    "
                >
                    No registered candidates found.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = list.map(student => {
        const studentId =
            student.studentId ??
            student.userId ??
            student.id;

        const studentName =
            student.name || "Unnamed Student";

        const studentEmail =
            student.email || "";

        const course =
            student.course || "MCA";

        const registeredDate =
            student.createdAt ||
            student.registeredAt ||
            "-";

        return `
            <tr>
                <td>
                    <code>${escapeHtml(studentId)}</code>
                </td>

                <td style="font-weight: 600;">
                    ${escapeHtml(studentName)}
                </td>

                <td>
                    <a href="mailto:${escapeHtml(studentEmail)}">
                        ${escapeHtml(studentEmail)}
                    </a>
                </td>

                <td>
                    <span class="badge badge-primary">
                        ${escapeHtml(course)}
                    </span>
                </td>

                <td style="color: var(--slate-500);">
                    ${escapeHtml(registeredDate)}
                </td>

                <td>
                    <div class="action-btn-group">
                        <button
                            type="button"
                            class="action-icon-btn btn-delete"
                            title="Delete Student"
                            aria-label="Delete ${escapeHtml(studentName)}"
                            data-delete-student-id="${escapeHtml(studentId)}"
                            data-delete-student-name="${escapeHtml(studentName)}"
                        >
                            <i class="fa-solid fa-trash-can"></i>
                        </button>
                    </div>
                </td>
            </tr>
        `;
    }).join("");

    // Attach delete handlers to the buttons created above.
    tbody.querySelectorAll("[data-delete-student-id]")
        .forEach(button => {
            button.addEventListener("click", () => {
                const studentId =
                    button.dataset.deleteStudentId;

                const studentName =
                    button.dataset.deleteStudentName || "this student";

                confirmDeleteStudent(studentId, studentName);
            });
        });
}

/* =========================================================
   Search Registered Students
   ========================================================= */

function filterAdminStudents(searchText) {
    const query = String(searchText || "")
        .trim()
        .toLowerCase();

    if (!query) {
        renderAdminStudentsTable(adminStudentsCache);
        return;
    }

    const filteredStudents = adminStudentsCache.filter(student => {
        const studentId =
            student.studentId ??
            student.userId ??
            student.id ??
            "";

        const name = student.name || "";
        const email = student.email || "";
        const course = student.course || "";

        return (
            String(studentId).toLowerCase().includes(query) ||
            String(name).toLowerCase().includes(query) ||
            String(email).toLowerCase().includes(query) ||
            String(course).toLowerCase().includes(query)
        );
    });

    renderAdminStudentsTable(filteredStudents);
}

/* =========================================================
   Delete Student
   ========================================================= */

function confirmDeleteStudent(studentId, studentName) {
    const messageElement = $("confirmDeleteMessage");
    const modalBackdrop = $("confirmDeleteModalBackdrop");

    if (!messageElement || !modalBackdrop) {
        showToast(
            "The delete confirmation dialog could not be found in the HTML.",
            "error"
        );
        return;
    }

    messageElement.textContent =
        `Are you sure you want to delete student "${studentName}" ` +
        `(ID: ${studentId})? This action cannot be undone.`;

    pendingDeleteAction = async () => {
        await deleteAdminStudent(studentId);
    };

    modalBackdrop.classList.add("active");
}

async function deleteAdminStudent(studentId) {
    try {
        await apiRequest(
            `/admin/students?id=${encodeURIComponent(studentId)}`,
            {
                method: "DELETE"
            }
        );

        showToast(
            "Student deleted successfully.",
            "success"
        );

        // Refresh the student directory and dashboard statistics.
        await loadAdminStudents();
        await loadAdminOverview();

    } catch (err) {
        showToast(
            "Could not delete student: " + err.message,
            "error"
        );
    }
}

/* =========================================================
   Administrator Examination Results Audit
   ========================================================= */

let adminResultsCache = [];

async function loadAdminResults() {
    try {
        const results = await apiRequest("/admin/results");

        adminResultsCache = Array.isArray(results)
            ? results
            : [];

        renderAdminResultsTable(adminResultsCache);

    } catch (err) {
        showToast(
            "Could not load examination results: " + err.message,
            "error"
        );
    }
}

function renderAdminResultsTable(list) {
    const tbody = $("adminResultsTableBody");

    if (!tbody) return;

    if (!Array.isArray(list) || list.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td
                    colspan="7"
                    style="
                        text-align: center;
                        color: var(--slate-400);
                        padding: 24px;
                    "
                >
                    No examination submissions recorded yet.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = list.map(result => {
        const isPassed =
            result.passed === true ||
            result.passed === "true" ||
            result.passed === 1;

        return `
            <tr>
                <td>
                    <code>${escapeHtml(result.id)}</code>
                </td>

                <td style="font-weight: 600;">
                    ${escapeHtml(
                        result.studentName ||
                        `Student #${result.studentId}`
                    )}
                </td>

                <td>
                    ${escapeHtml(result.examTitle || result.examId)}
                </td>

                <td>
                    <strong>${escapeHtml(result.score)}</strong>
                    /
                    ${escapeHtml(result.totalQuestions)}
                </td>

                <td>
                    <strong style="color: var(--primary);">
                        ${escapeHtml(result.percentage)}%
                    </strong>
                </td>

                <td>
                    <span class="badge ${
                        isPassed ? "badge-success" : "badge-danger"
                    }">
                        ${isPassed ? "PASS" : "FAIL"}
                    </span>
                </td>

                <td style="color: var(--slate-500);">
                    ${escapeHtml(result.submittedAt || "-")}
                </td>
            </tr>
        `;
    }).join("");
}
/* =========================================================
   Administrator CRUD Operations
   Examinations and Questions
   ========================================================= */

/* =========================================================
   Examination Modal Handlers
   ========================================================= */

function openCreateExamModal() {
    const form = $("examForm");
    const editId = $("modalExamEditId");
    const title = $("examModalTitle");
    const backdrop = $("examModalBackdrop");

    if (!form || !editId || !title || !backdrop) {
        showToast(
            "The examination form could not be found.",
            "error"
        );
        return;
    }

    form.reset();
    editId.value = "";

    title.innerHTML =
        '<i class="fa-solid fa-file-circle-plus"></i> Create Examination';

    backdrop.classList.add("active");
}

function openEditExamModal(examId) {
    const exam = adminExamsCache.find(
        item => String(item.id) === String(examId)
    );

    if (!exam) {
        showToast(
            "The selected examination could not be found.",
            "error"
        );
        return;
    }

    $("modalExamEditId").value = exam.id;
    $("modalExamTitle").value = exam.title || "";
    $("modalExamCategory").value = exam.course || "";
    $("modalExamDuration").value =
        exam.durationMinutes || 15;
    $("modalExamPassingScore").value =
        exam.passingScore ?? 50;
    $("modalExamDescription").value =
        exam.description || "";

    $("examModalTitle").innerHTML =
        '<i class="fa-solid fa-pen-to-square"></i> Edit Examination';

    $("examModalBackdrop").classList.add("active");
}

function closeExamModal() {
    const backdrop = $("examModalBackdrop");
    const form = $("examForm");

    if (backdrop) {
        backdrop.classList.remove("active");
    }

    if (form) {
        form.reset();
    }

    if ($("modalExamEditId")) {
        $("modalExamEditId").value = "";
    }
}

/* =========================================================
   Save Examination
   ========================================================= */

if ($("examForm")) {
    $("examForm").addEventListener("submit", async event => {
        event.preventDefault();

        const saveButton = $("saveExamBtn");
        const editId = $("modalExamEditId").value.trim();
        const title = $("modalExamTitle").value.trim();
        const course = $("modalExamCategory").value.trim();

        const durationMinutes = parseInt(
            $("modalExamDuration").value,
            10
        );

        const passingScore = parseInt(
            $("modalExamPassingScore").value,
            10
        );

        const description =
            $("modalExamDescription").value.trim();

        // Validate the required fields.
        if (!title || !course) {
            showToast(
                "Examination title and course are required.",
                "error"
            );
            return;
        }

        if (
            !Number.isInteger(durationMinutes) ||
            durationMinutes < 1
        ) {
            showToast(
                "Enter a valid examination duration.",
                "error"
            );
            return;
        }

        if (
            !Number.isInteger(passingScore) ||
            passingScore < 0 ||
            passingScore > 100
        ) {
            showToast(
                "Passing score must be between 0 and 100.",
                "error"
            );
            return;
        }

        const examData = {
            title,
            course,
            durationMinutes,
            passingScore,
            description
        };

        setBtnLoading(saveButton, true, "Saving...");

        try {
            if (editId) {
                // Update an existing examination.
                await apiRequest("/exams", {
                    method: "PUT",
                    body: JSON.stringify({
                        id: editId,
                        ...examData
                    })
                });

                showToast(
                    "Examination updated successfully!",
                    "success"
                );
            } else {
                // Create a new examination.
                await apiRequest("/exams", {
                    method: "POST",
                    body: JSON.stringify(examData)
                });

                showToast(
                    "Examination created successfully!",
                    "success"
                );
            }

            closeExamModal();

            await loadAdminExams();
            await loadAdminOverview();

        } catch (err) {
            showToast(
                err.message || "Unable to save examination.",
                "error"
            );
        } finally {
            setBtnLoading(saveButton, false);
        }
    });
}

/* =========================================================
   Confirm and Delete Examination
   ========================================================= */

function confirmDeleteExam(examId, examTitle) {
    const messageElement = $("confirmDeleteMessage");
    const modalBackdrop = $("confirmDeleteModalBackdrop");

    if (!messageElement || !modalBackdrop) {
        showToast(
            "The delete confirmation dialog could not be found.",
            "error"
        );
        return;
    }

    messageElement.textContent =
        `Are you sure you want to delete the examination ` +
        `"${examTitle}" (ID: ${examId})?`;

    pendingDeleteAction = async () => {
        try {
            await apiRequest(
                `/exams?id=${encodeURIComponent(examId)}`,
                {
                    method: "DELETE"
                }
            );

            showToast(
                "Examination deleted successfully.",
                "success"
            );

            await loadAdminExams();
            await loadAdminQuestions();
            await loadAdminOverview();

        } catch (err) {
            showToast(
                err.message || "Unable to delete examination.",
                "error"
            );
        }
    };

    modalBackdrop.classList.add("active");
}

/* =========================================================
   Question Modal Handlers
   ========================================================= */

function openCreateQuestionModal() {
    const form = $("questionForm");
    const editId = $("modalQuestionEditId");
    const title = $("questionModalTitle");
    const backdrop = $("questionModalBackdrop");

    if (!form || !editId || !title || !backdrop) {
        showToast(
            "The question form could not be found.",
            "error"
        );
        return;
    }

    form.reset();
    editId.value = "";

    title.innerHTML =
        '<i class="fa-solid fa-circle-question"></i> Add Question';

    // Use the examination selected in the question-bank filter.
    const filter = $("adminQuestionExamFilter");
    const examSelect = $("modalQuestionExamSelect");

    if (filter && examSelect && filter.value) {
        examSelect.value = filter.value;
    }

    backdrop.classList.add("active");
}

function openEditQuestionModal(questionId) {
    const question = adminQuestionsCache.find(
        item => String(item.id) === String(questionId)
    );

    if (!question) {
        showToast(
            "The selected question could not be found.",
            "error"
        );
        return;
    }

    $("modalQuestionEditId").value = question.id;
    $("modalQuestionExamSelect").value =
        question.examId || "";

    $("modalQuestionText").value =
        question.questionText || "";

    const options = Array.isArray(question.options)
        ? question.options
        : [];

    $("modalOptionA").value = options[0] || "";
    $("modalOptionB").value = options[1] || "";
    $("modalOptionC").value = options[2] || "";
    $("modalOptionD").value = options[3] || "";

    const correctIndex = Number(
        question.correctOptionIndex ?? 0
    );

    const correctRadio = document.querySelector(
        `input[name="modalCorrectRadio"][value="${correctIndex}"]`
    );

    if (correctRadio) {
        correctRadio.checked = true;
    }

    $("modalQuestionExplanation").value =
        question.explanation || "";

    $("questionModalTitle").innerHTML =
        '<i class="fa-solid fa-pen-to-square"></i> Edit Question';

    $("questionModalBackdrop").classList.add("active");
}

function closeQuestionModal() {
    const backdrop = $("questionModalBackdrop");
    const form = $("questionForm");

    if (backdrop) {
        backdrop.classList.remove("active");
    }

    if (form) {
        form.reset();
    }

    if ($("modalQuestionEditId")) {
        $("modalQuestionEditId").value = "";
    }
}

/* =========================================================
   Save Question
   ========================================================= */

if ($("questionForm")) {
    $("questionForm").addEventListener("submit", async event => {
        event.preventDefault();

        const saveButton = $("saveQuestionBtn");

        const editId =
            $("modalQuestionEditId").value.trim();

        const examId =
            $("modalQuestionExamSelect").value.trim();

        const questionText =
            $("modalQuestionText").value.trim();

        const optionA =
            $("modalOptionA").value.trim();

        const optionB =
            $("modalOptionB").value.trim();

        const optionC =
            $("modalOptionC").value.trim();

        const optionD =
            $("modalOptionD").value.trim();

        const explanation =
            $("modalQuestionExplanation").value.trim();

        const selectedRadio = document.querySelector(
            'input[name="modalCorrectRadio"]:checked'
        );

        const correctOptionIndex = selectedRadio
            ? parseInt(selectedRadio.value, 10)
            : 0;

        // Validate all required question fields.
        if (
            !examId ||
            !questionText ||
            !optionA ||
            !optionB ||
            !optionC ||
            !optionD
        ) {
            showToast(
                "Please provide the examination, question, and all four options.",
                "error"
            );
            return;
        }

        if (
            !Number.isInteger(correctOptionIndex) ||
            correctOptionIndex < 0 ||
            correctOptionIndex > 3
        ) {
            showToast(
                "Please select the correct answer.",
                "error"
            );
            return;
        }

        const questionData = {
            examId,
            questionText,
            options: [
                optionA,
                optionB,
                optionC,
                optionD
            ],
            correctOptionIndex,
            explanation
        };

        setBtnLoading(saveButton, true, "Saving...");

        try {
            if (editId) {
                // Update an existing question.
                await apiRequest("/questions", {
                    method: "PUT",
                    body: JSON.stringify({
                        id: editId,
                        ...questionData
                    })
                });

                showToast(
                    "Question updated successfully!",
                    "success"
                );
            } else {
                // Create a new question.
                await apiRequest("/questions", {
                    method: "POST",
                    body: JSON.stringify(questionData)
                });

                showToast(
                    "Question added successfully!",
                    "success"
                );
            }

            closeQuestionModal();

            await loadAdminQuestions();
            await loadAdminOverview();

        } catch (err) {
            showToast(
                err.message || "Unable to save question.",
                "error"
            );
        } finally {
            setBtnLoading(saveButton, false);
        }
    });
}

/* =========================================================
   Confirm and Delete Question
   ========================================================= */

function confirmDeleteQuestion(questionId) {
    const messageElement = $("confirmDeleteMessage");
    const modalBackdrop = $("confirmDeleteModalBackdrop");

    if (!messageElement || !modalBackdrop) {
        showToast(
            "The delete confirmation dialog could not be found.",
            "error"
        );
        return;
    }

    messageElement.textContent =
        `Are you sure you want to delete question ${questionId}?`;

    pendingDeleteAction = async () => {
        try {
            await apiRequest(
                `/questions?id=${encodeURIComponent(questionId)}`,
                {
                    method: "DELETE"
                }
            );

            showToast(
                "Question deleted successfully.",
                "success"
            );

            await loadAdminQuestions();
            await loadAdminOverview();

        } catch (err) {
            showToast(
                err.message || "Unable to delete question.",
                "error"
            );
        }
    };

    modalBackdrop.classList.add("active");
}

/* =========================================================
   Open Questions for a Selected Examination
   ========================================================= */

function openQuestionsForExam(examId) {
    // Switch to the question-bank tab.
    switchAdminTab("questions");

    const filterSelect = $("adminQuestionExamFilter");

    if (filterSelect) {
        filterSelect.value = examId;

        // Load only the questions for the selected examination.
        loadAdminQuestions();
    }
}
/* =========================================================
   Live Examination Taking Experience
   ========================================================= */

/**
 * Start an examination for the currently logged-in student.
 */
async function startExam(examId) {
    if (!currentUser || currentRole !== "student") {
        showToast(
            "Please sign in as a student to take examinations.",
            "error"
        );

        showView("auth");
        return;
    }

    try {
        // Find the examination in the existing cache or fetch it.
        let exam = Array.isArray(availableExams)
            ? availableExams.find(
                item => String(item.id) === String(examId)
            )
            : null;

        if (!exam) {
            const exams = await apiRequest("/exams");

            if (Array.isArray(exams)) {
                exam = exams.find(
                    item => String(item.id) === String(examId)
                );
            }
        }

        if (!exam) {
            showToast(
                "Examination not found.",
                "error"
            );
            return;
        }

        // Retrieve questions for this examination.
        const questions = await apiRequest(
            `/questions?examId=${encodeURIComponent(examId)}`
        );

        if (!Array.isArray(questions) || questions.length === 0) {
            showToast(
                "This examination has no questions configured.",
                "error"
            );
            return;
        }

        // Initialize examination state.
        currentExam = exam;
        currentQuestions = questions;
        currentQuestionIndex = 0;
        userAnswers = {};

        // Configure the countdown timer.
        const durationMinutes = Number(
            exam.durationMinutes || 10
        );

        timeRemainingSeconds = durationMinutes * 60;

        // Display examination information.
        const examTitleElement = $("activeExamTitle");
        const categoryElement = $("examCategoryBadge");

        if (examTitleElement) {
            examTitleElement.textContent = exam.title || "Examination";
        }

        if (categoryElement) {
            categoryElement.textContent =
                exam.course || "Assessment";
        }

        // Open the examination screen.
        showView("liveExam");

        // Display the first question.
        renderCurrentQuestion();

        // Display question navigation buttons.
        renderQuestionPalette();

        // Start the countdown.
        startExamTimer();

    } catch (err) {
        showToast(
            "Unable to start examination: " + err.message,
            "error"
        );
    }
}

/* =========================================================
   Render the Current Question
   ========================================================= */

function renderCurrentQuestion() {
    if (
        !Array.isArray(currentQuestions) ||
        currentQuestions.length === 0
    ) {
        return;
    }

    if (
        currentQuestionIndex < 0 ||
        currentQuestionIndex >= currentQuestions.length
    ) {
        return;
    }

    const question = currentQuestions[currentQuestionIndex];
    const totalQuestions = currentQuestions.length;
    const questionNumber = currentQuestionIndex + 1;

    // Update question progress.
    const progressText = $("examProgressText");
    const questionNumberLabel = $("questionNumberLabel");
    const progressPercentage = $("examProgressPercentage");
    const progressBar = $("examProgressBar");

    if (progressText) {
        progressText.textContent =
            `Question ${questionNumber} of ${totalQuestions}`;
    }

    if (questionNumberLabel) {
        questionNumberLabel.textContent =
            `Question ${questionNumber} of ${totalQuestions}`;
    }

    const progressPercent = Math.round(
        (questionNumber / totalQuestions) * 100
    );

    if (progressPercentage) {
        progressPercentage.textContent =
            `${progressPercent}%`;
    }

    if (progressBar) {
        progressBar.style.width =
            `${progressPercent}%`;
    }

    // Display the question statement.
    const questionTextElement = $("questionText");

    if (questionTextElement) {
        questionTextElement.textContent =
            question.questionText || "";
    }

    // Display the answer options.
    const optionsContainer = $("optionsStack");

    if (!optionsContainer) {
        return;
    }

    const options = Array.isArray(question.options)
        ? question.options
        : [];

    const selectedAnswerIndex = userAnswers[question.id];

    optionsContainer.innerHTML = options.map(
        (option, index) => {
            const isSelected =
                selectedAnswerIndex === index;

            const letter = String.fromCharCode(65 + index);

            return `
                <button
                    type="button"
                    class="option-choice-card ${
                        isSelected ? "selected" : ""
                    }"
                    onclick="selectExamAnswer(
                        '${escapeHtml(question.id)}',
                        ${index}
                    )"
                    aria-pressed="${isSelected}"
                >
                    <span class="option-circle">
                        ${letter}
                    </span>

                    <span class="option-label-text">
                        ${escapeHtml(option)}
                    </span>
                </button>
            `;
        }
    ).join("");

    // Configure the Previous button.
    const previousButton = $("btnPrevQuestion");

    if (previousButton) {
        previousButton.style.visibility =
            currentQuestionIndex === 0
                ? "hidden"
                : "visible";
    }

    // Configure the Next and Submit buttons.
    const isLastQuestion =
        currentQuestionIndex === totalQuestions - 1;

    const nextButton = $("btnNextQuestion");
    const submitButton = $("btnSubmitExamModal");

    if (nextButton) {
        nextButton.style.display =
            isLastQuestion ? "none" : "inline-flex";
    }

    if (submitButton) {
        submitButton.style.display =
            isLastQuestion ? "inline-flex" : "none";
    }

    // Refresh the question navigation palette.
    renderQuestionPalette();
}

/* =========================================================
   Select an Answer
   ========================================================= */

function selectExamAnswer(questionId, optionIndex) {
    if (
        !Array.isArray(currentQuestions) ||
        currentQuestions.length === 0
    ) {
        return;
    }

    const question = currentQuestions.find(
        item => String(item.id) === String(questionId)
    );

    if (!question) {
        return;
    }

    const options = Array.isArray(question.options)
        ? question.options
        : [];

    if (
        !Number.isInteger(optionIndex) ||
        optionIndex < 0 ||
        optionIndex >= options.length
    ) {
        return;
    }

    // Save the selected option index.
    userAnswers[question.id] = optionIndex;

    // Refresh the question and navigation palette.
    renderCurrentQuestion();
    renderQuestionPalette();
}

/* =========================================================
   Question Navigation Palette
   ========================================================= */

function renderQuestionPalette() {
    const palette = $("questionPaletteGrid");

    if (
        !palette ||
        !Array.isArray(currentQuestions)
    ) {
        return;
    }

    palette.innerHTML = currentQuestions.map(
        (question, index) => {
            const isAnswered =
                userAnswers[question.id] !== undefined;

            const isCurrent =
                index === currentQuestionIndex;

            let classes = "palette-btn";

            if (isCurrent) {
                classes += " current";
            }

            if (isAnswered) {
                classes += " answered";
            }

            return `
                <button
                    type="button"
                    class="${classes}"
                    onclick="jumpToQuestion(${index})"
                    aria-label="Go to question ${index + 1}"
                    aria-current="${isCurrent ? "step" : "false"}"
                >
                    ${index + 1}
                </button>
            `;
        }
    ).join("");
}

/* =========================================================
   Jump to a Specific Question
   ========================================================= */

function jumpToQuestion(index) {
    if (!Array.isArray(currentQuestions)) {
        return;
    }

    if (
        !Number.isInteger(index) ||
        index < 0 ||
        index >= currentQuestions.length
    ) {
        return;
    }

    currentQuestionIndex = index;

    renderCurrentQuestion();
}

/* =========================================================
   Examination Countdown Timer
   ========================================================= */

function startExamTimer() {
    // Prevent multiple timers from running simultaneously.
    stopExamTimer();

    updateTimerDisplay();

    examTimerInterval = setInterval(() => {
        if (timeRemainingSeconds > 0) {
            timeRemainingSeconds--;
        }

        updateTimerDisplay();

        // Automatically submit when time expires.
        if (timeRemainingSeconds <= 0) {
            stopExamTimer();

            showToast(
                "Time has expired! Your examination is being submitted.",
                "warning"
            );

            executeExamSubmission();
        }
    }, 1000);
}

/**
 * Stop the examination countdown.
 */
function stopExamTimer() {
    if (examTimerInterval) {
        clearInterval(examTimerInterval);
        examTimerInterval = null;
    }
}

/**
 * Update the visible countdown timer.
 */
function updateTimerDisplay() {
    const timerElement = $("examTimer");
    const timerBadge = $("examTimerBadge");

    if (!timerElement) {
        return;
    }

    const remainingSeconds = Math.max(
        0,
        timeRemainingSeconds
    );

    const minutes = Math.floor(
        remainingSeconds / 60
    );

    const seconds = remainingSeconds % 60;

    timerElement.textContent =
        `${String(minutes).padStart(2, "0")}:` +
        `${String(seconds).padStart(2, "0")}`;

    // Highlight the timer when fewer than two minutes remain.
    if (timerBadge) {
        if (remainingSeconds < 120) {
            timerBadge.classList.add("timer-warning");
        } else {
            timerBadge.classList.remove("timer-warning");
        }
    }
}

/* =========================================================
   Submit Examination Confirmation
   ========================================================= */

function openConfirmSubmitModal() {
    if (
        !Array.isArray(currentQuestions) ||
        currentQuestions.length === 0
    ) {
        showToast(
            "There is no active examination to submit.",
            "error"
        );
        return;
    }

    const totalQuestions = currentQuestions.length;
    const answeredQuestions = Object.keys(userAnswers).length;
    const unansweredQuestions =
        totalQuestions - answeredQuestions;

    const summaryElement = $("confirmAnsweredSummary");

    if (summaryElement) {
        summaryElement.textContent =
            `You have answered ${answeredQuestions} of ` +
            `${totalQuestions} questions. ` +
            `${unansweredQuestions} question(s) remain unanswered.`;
    }

    const modal = $("confirmSubmitModalBackdrop");

    if (modal) {
        modal.classList.add("active");
    }
}

/**
 * Close the submission confirmation dialog.
 */
function closeConfirmSubmitModal() {
    const modal = $("confirmSubmitModalBackdrop");

    if (modal) {
        modal.classList.remove("active");
    }
}

/* =========================================================
   Submit Examination to the Backend
   ========================================================= */

let examSubmissionInProgress = false;

async function executeExamSubmission() {
    // Prevent duplicate submissions.
    if (examSubmissionInProgress) {
        return;
    }

    if (!currentUser || !currentExam) {
        showToast(
            "No active examination or student session was found.",
            "error"
        );
        return;
    }

    if (
        !Array.isArray(currentQuestions) ||
        currentQuestions.length === 0
    ) {
        showToast(
            "There are no examination questions to submit.",
            "error"
        );
        return;
    }

    examSubmissionInProgress = true;

    closeConfirmSubmitModal();
    stopExamTimer();

    const studentId =
        currentUser.studentId ??
        currentUser.userId ??
        currentUser.id;

    const examId = currentExam.id;

    try {
        // Send the student's answers to the server.
        const result = await apiRequest("/exams/submit", {
            method: "POST",
            body: JSON.stringify({
                studentId,
                examId,
                answers: userAnswers
            })
        });

        if (!result) {
            throw new Error(
                "The server did not return an examination result."
            );
        }

        // Display the result returned by the backend.
        displayExamResult(result);

    } catch (err) {
        showToast(
            "Error submitting examination: " + err.message,
            "error"
        );

        // Do not automatically restart the timer here.
        // The user should check the server response before retrying.
    } finally {
        examSubmissionInProgress = false;
    }
}

/* =========================================================
   Display Examination Results
   ========================================================= */

function displayExamResult(result) {
    if (!result) {
        showToast(
            "Unable to display the examination result.",
            "error"
        );
        return;
    }

    // Stop the timer and display the results screen.
    stopExamTimer();
    showView("resultView");

    const isPassed =
        result.passed === true ||
        result.passed === "true" ||
        result.passed === 1;

    const iconBox = $("resultStatusBadgeIcon");
    const badgePill = $("resultBadgePill");
    const titleElement = $("resultStatusTitle");
    const descriptionElement = $("resultStatusDesc");
    const scoreElement = $("resultScoreLarge");
    const percentageElement = $("resultPercentageText");

    if (isPassed) {
        // Passed examination.
        if (iconBox) {
            iconBox.className =
                "result-badge-icon result-badge-passed";

            iconBox.innerHTML =
                '<i class="fa-solid fa-trophy"></i>';
        }

        if (badgePill) {
            badgePill.className =
                "badge badge-success";

            badgePill.textContent = "PASSED";
        }

        if (titleElement) {
            titleElement.textContent =
                "Congratulations! You Passed!";
        }

        if (descriptionElement) {
            descriptionElement.textContent =
                "Your performance has satisfied the examination criteria.";
        }

        if (scoreElement) {
            scoreElement.className =
                "result-score-large score-passed";
        }

    } else {
        // Failed examination.
        if (iconBox) {
            iconBox.className =
                "result-badge-icon result-badge-failed";

            iconBox.innerHTML =
                '<i class="fa-solid fa-award"></i>';
        }

        if (badgePill) {
            badgePill.className =
                "badge badge-danger";

            badgePill.textContent =
                "NEEDS IMPROVEMENT";
        }

        if (titleElement) {
            titleElement.textContent =
                "Examination Completed";
        }

        if (descriptionElement) {
            descriptionElement.textContent =
                "Review the syllabus and practice before attempting another examination.";
        }

        if (scoreElement) {
            scoreElement.className =
                "result-score-large score-failed";
        }
    }

    // Display the score.
    if (scoreElement) {
        scoreElement.textContent =
            `${result.score ?? 0} / ${result.totalQuestions ?? currentQuestions.length}`;
    }

    // Display the percentage.
    if (percentageElement) {
        percentageElement.textContent =
            `${result.percentage ?? 0}%`;
    }

    // Display student details.
    const studentNameElement = $("resultStudentName");

    if (studentNameElement) {
        studentNameElement.textContent =
            result.studentName ||
            currentUser?.name ||
            "Student";
    }

    // Display examination title.
    const examTitleElement = $("resultExamTitle");

    if (examTitleElement) {
        examTitleElement.textContent =
            result.examTitle ||
            currentExam?.title ||
            "Examination";
    }

    // Display attempted questions.
    const attemptedElement = $("resultQuestionsAttempted");

    if (attemptedElement) {
        const attemptedCount = Object.keys(userAnswers).length;

        attemptedElement.textContent =
            `${attemptedCount} / ${
                result.totalQuestions ?? currentQuestions.length
            }`;
    }

    // Display pass/fail status.
    const statusElement = $("resultStatusText");

    if (statusElement) {
        statusElement.textContent =
            isPassed ? "PASSED" : "FAILED";
    }

    // Display submission time.
    const submittedAtElement = $("resultSubmittedAt");

    if (submittedAtElement) {
        submittedAtElement.textContent =
            result.submittedAt ||
            new Date().toLocaleString();
    }
}
/* =========================================================
   LOGOUT
   ========================================================= */

async function handleLogout() {
    try {
        if (authToken) {
            await apiRequest("/auth/logout", {
                method: "POST"
            });
        }
    } catch (error) {
        // Continue logging out even if the server request fails.
        console.warn("Logout request failed:", error.message);
    }

    stopExamTimer();

    authToken = null;
    currentUser = null;
    currentRole = null;

    sessionStorage.removeItem("examSphereToken");
    sessionStorage.removeItem("examSphereUser");
    sessionStorage.removeItem("examSphereRole");

    showToast("Signed out successfully.", "info");
    showView("landing");
}


/* =========================================================
   EVENT LISTENERS
   ========================================================= */

function setupEventListeners() {

    /* -----------------------------------------------------
       Navigation
       ----------------------------------------------------- */

    $("navBrandLogo")?.addEventListener("click", () => {
        if (authToken && currentRole === "admin") {
            openAdminDashboard();
        } else if (authToken && currentRole === "student") {
            openStudentDashboard();
        } else {
            showView("landing");
        }
    });

    $("navLoginBtn")?.addEventListener("click", () => {
        showView("auth");
        showAuthForm("login");
    });

    $("navRegisterBtn")?.addEventListener("click", () => {
        showView("auth");
        setAuthRole("student");
        showAuthForm("register");
    });

    $("heroStartBtn")?.addEventListener("click", () => {
        if (authToken && currentRole === "student") {
            openStudentDashboard();
        } else {
            showView("auth");
            setAuthRole("student");
            showAuthForm("login");
        }
    });

    $("heroAdminBtn")?.addEventListener("click", () => {
        if (authToken && currentRole === "admin") {
            openAdminDashboard();
        } else {
            showView("auth");
            setAuthRole("admin");
            showAuthForm("login");
        }
    });

    $("navDashboardBtn")?.addEventListener("click", () => {
        if (!authToken || !currentRole) {
            showView("landing");
            return;
        }

        if (currentRole === "admin") {
            openAdminDashboard();
        } else {
            openStudentDashboard();
        }
    });

    $("navLogoutBtn")?.addEventListener("click", handleLogout);
    $("adminLogoutBtn")?.addEventListener("click", handleLogout);


    /* -----------------------------------------------------
       Authentication Role Switchers
       ----------------------------------------------------- */

    $("roleStudentBtn")?.addEventListener("click", () => {
        setAuthRole("student");
    });

    $("roleAdminBtn")?.addEventListener("click", () => {
        setAuthRole("admin");
    });

    $("authSwitchBtn")?.addEventListener("click", () => {
        const loginForm = $("loginForm");

        if (!loginForm) {
            return;
        }

        const isLogin = loginForm.style.display !== "none";

        showAuthForm(isLogin ? "register" : "login");
    });


    /* -----------------------------------------------------
       Password Visibility Toggles
       ----------------------------------------------------- */

    setupPasswordToggle(
        "toggleLoginPasswordBtn",
        "loginPassword"
    );

    setupPasswordToggle(
        "toggleRegPasswordBtn",
        "regPassword"
    );


    /* -----------------------------------------------------
       Student Dashboard
       ----------------------------------------------------- */

    $("btnStudentViewProfile")?.addEventListener("click", () => {
        if (!currentUser) {
            showToast("Student information is unavailable.", "error");
            return;
        }

        const profileName = $("modalProfileName");
        const profileRole = $("modalProfileRole");
        const profileId = $("modalProfileId");
        const profileEmail = $("modalProfileEmail");
        const profileCourse = $("modalProfileCourse");
        const profileBackdrop = $("profileModalBackdrop");

        if (profileName) {
            profileName.textContent =
                currentUser.name || "Student";
        }

        if (profileRole) {
            profileRole.textContent =
                `${currentUser.course || "MCA"} Candidate`;
        }

        if (profileId) {
            profileId.textContent =
                currentUser.studentId ||
                currentUser.userId ||
                currentUser.id ||
                "-";
        }

        if (profileEmail) {
            profileEmail.textContent =
                currentUser.email || "-";
        }

        if (profileCourse) {
            profileCourse.textContent =
                currentUser.course || "-";
        }

        profileBackdrop?.classList.add("active");
    });

    const closeProfileModal = () => {
        $("profileModalBackdrop")?.classList.remove("active");
    };

    $("closeProfileModalBtn")?.addEventListener(
        "click",
        closeProfileModal
    );

    $("closeProfileModalBtnBottom")?.addEventListener(
        "click",
        closeProfileModal
    );

    $("btnStudentViewResults")?.addEventListener("click", () => {
        const resultsTable = $("studentResultsTableBody");

        if (resultsTable) {
            resultsTable.scrollIntoView({
                behavior: "smooth",
                block: "start"
            });
        }
    });


    /* -----------------------------------------------------
       Admin Sidebar Tabs
       ----------------------------------------------------- */

    [
        "Overview",
        "Exams",
        "Questions",
        "Students",
        "Results"
    ].forEach(tab => {
        $(`adminTabBtn${tab}`)?.addEventListener("click", () => {
            switchAdminTab(tab.toLowerCase());
        });
    });

    $("btnRefreshAdminOverview")?.addEventListener(
        "click",
        loadAdminOverview
    );


    /* -----------------------------------------------------
       Admin Exam Management
       ----------------------------------------------------- */

    $("btnOpenCreateExamModal")?.addEventListener(
        "click",
        openCreateExamModal
    );

    $("btnQuickAddExam")?.addEventListener("click", () => {
        switchAdminTab("exams");
        openCreateExamModal();
    });

    $("closeExamModalBtn")?.addEventListener(
        "click",
        closeExamModal
    );

    $("cancelExamModalBtn")?.addEventListener(
        "click",
        closeExamModal
    );

    $("searchExamsInput")?.addEventListener("input", event => {
        const query = event.target.value
            .toLowerCase()
            .trim();

        const filteredExams = adminExamsCache.filter(exam => {
            const title = String(exam.title || "").toLowerCase();
            const course = String(exam.course || "").toLowerCase();
            const id = String(exam.id || "").toLowerCase();

            return (
                title.includes(query) ||
                course.includes(query) ||
                id.includes(query)
            );
        });

        renderAdminExamsTable(filteredExams);
    });


    /* -----------------------------------------------------
       Admin Question Management
       ----------------------------------------------------- */

    $("btnOpenCreateQuestionModal")?.addEventListener(
        "click",
        openCreateQuestionModal
    );

    $("btnQuickAddQuestion")?.addEventListener("click", () => {
        switchAdminTab("questions");
        openCreateQuestionModal();
    });

    $("closeQuestionModalBtn")?.addEventListener(
        "click",
        closeQuestionModal
    );

    $("cancelQuestionModalBtn")?.addEventListener(
        "click",
        closeQuestionModal
    );

    $("adminQuestionExamFilter")?.addEventListener(
        "change",
        loadAdminQuestions
    );


    /* -----------------------------------------------------
       Admin Student Search
       ----------------------------------------------------- */

    $("searchStudentsInput")?.addEventListener("input", event => {
        filterAdminStudents(event.target.value);
    });


    /* -----------------------------------------------------
       Admin Results Search
       ----------------------------------------------------- */

    $("searchResultsInput")?.addEventListener("input", event => {
        const query = event.target.value
            .toLowerCase()
            .trim();

        const filteredResults = adminResultsCache.filter(result => {
            const studentName = String(
                result.studentName || ""
            ).toLowerCase();

            const examTitle = String(
                result.examTitle || ""
            ).toLowerCase();

            const id = String(
                result.id || ""
            ).toLowerCase();

            return (
                studentName.includes(query) ||
                examTitle.includes(query) ||
                id.includes(query)
            );
        });

        renderAdminResultsTable(filteredResults);
    });


    /* -----------------------------------------------------
       Live Examination Controls
       ----------------------------------------------------- */

    $("btnPrevQuestion")?.addEventListener("click", () => {
        if (currentQuestionIndex > 0) {
            jumpToQuestion(currentQuestionIndex - 1);
        }
    });

    $("btnNextQuestion")?.addEventListener("click", () => {
        if (
            currentQuestionIndex <
            currentQuestions.length - 1
        ) {
            jumpToQuestion(currentQuestionIndex + 1);
        }
    });

    $("btnSubmitExamModal")?.addEventListener(
        "click",
        openConfirmSubmitModal
    );

    $("btnQuickSubmitExam")?.addEventListener(
        "click",
        openConfirmSubmitModal
    );

    $("closeConfirmSubmitModalBtn")?.addEventListener(
        "click",
        closeConfirmSubmitModal
    );

    $("cancelConfirmSubmitBtn")?.addEventListener(
        "click",
        closeConfirmSubmitModal
    );

    $("executeSubmitExamBtn")?.addEventListener(
        "click",
        executeExamSubmission
    );


    /* -----------------------------------------------------
       Examination Result Navigation
       ----------------------------------------------------- */

    $("btnResultBackDashboard")?.addEventListener("click", () => {
        if (currentRole === "student" && authToken) {
            openStudentDashboard();
        } else {
            showView("landing");
        }
    });


    /* -----------------------------------------------------
       Delete Confirmation Modal
       ----------------------------------------------------- */

    const closeDeleteModal = () => {
        $("confirmDeleteModalBackdrop")?.classList.remove("active");
        pendingDeleteAction = null;
    };

    $("closeConfirmDeleteBtn")?.addEventListener(
        "click",
        closeDeleteModal
    );

    $("cancelDeleteBtn")?.addEventListener(
        "click",
        closeDeleteModal
    );

    $("executeDeleteBtn")?.addEventListener(
        "click",
        async () => {
            const deleteButton = $("executeDeleteBtn");
            const action = pendingDeleteAction;

            if (typeof action !== "function") {
                closeDeleteModal();
                return;
            }

            if (deleteButton) {
                deleteButton.disabled = true;
            }

            try {
                $("confirmDeleteModalBackdrop")
                    ?.classList.remove("active");

                pendingDeleteAction = null;

                await action();
            } catch (error) {
                console.error("Delete operation failed:", error);

                showToast(
                    error.message || "Unable to complete the delete operation.",
                    "error"
                );
            } finally {
                if (deleteButton) {
                    deleteButton.disabled = false;
                }
            }
        }
    );


    /* -----------------------------------------------------
       Global Modal Backdrop Dismissal
       ----------------------------------------------------- */

    document.querySelectorAll(".modal-backdrop").forEach(backdrop => {
        backdrop.addEventListener("click", event => {
            if (event.target !== backdrop) {
                return;
            }

            backdrop.classList.remove("active");

            if (
                backdrop.id === "confirmDeleteModalBackdrop"
            ) {
                pendingDeleteAction = null;
            }
        });
    });
}


/* =========================================================
   APPLICATION INITIALIZATION
   ========================================================= */

async function initializeApp() {
    setupEventListeners();

    /*
     * Check whether the backend is reachable.
     */
    try {
        await apiRequest("/health");
    } catch (error) {
        console.error(
            "Backend health check failed:",
            error.message
        );

        showToast(
            "Unable to connect to the server. Please check that the backend is running.",
            "error"
        );
    }

    /*
     * Restore the previous session, if available.
     */
    const savedUserJson = sessionStorage.getItem(
        "examSphereUser"
    );

    const savedRole = sessionStorage.getItem(
        "examSphereRole"
    );

    if (authToken && savedUserJson && savedRole) {
        try {
            currentUser = JSON.parse(savedUserJson);
            currentRole = savedRole;

            const meData = await apiRequest("/auth/me");

            if (meData && meData.user) {
                currentUser = meData.user;
                currentRole = meData.role || savedRole;

                sessionStorage.setItem(
                    "examSphereUser",
                    JSON.stringify(currentUser)
                );

                sessionStorage.setItem(
                    "examSphereRole",
                    currentRole
                );

                if (currentRole === "admin") {
                    await openAdminDashboard();
                    return;
                }

                if (currentRole === "student") {
                    await openStudentDashboard();
                    return;
                }
            }

            throw new Error(
                "The saved session is invalid. Please sign in again."
            );

        } catch (sessionError) {
            console.warn(
                "Unable to restore the previous session:",
                sessionError.message
            );

            sessionStorage.removeItem("examSphereToken");
            sessionStorage.removeItem("examSphereUser");
            sessionStorage.removeItem("examSphereRole");

            authToken = null;
            currentUser = null;
            currentRole = null;
        }
    }

    /*
     * Show the landing page when there is no valid session.
     */
    showView("landing");
}


/* =========================================================
   START APPLICATION
   ========================================================= */

document.addEventListener(
    "DOMContentLoaded",
    initializeApp
);
