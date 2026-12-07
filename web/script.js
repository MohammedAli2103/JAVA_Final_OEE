// Minimal JavaScript used only for UI interaction and communicating with the Java backend.
// All authentication, question shuffling, marking, and file storage run in Java.

let subjectsData = [];
let currentExamId = "";
let currentExamQuestionCount = 0;

document.addEventListener("DOMContentLoaded", function () {
    setupEventListeners();
    checkSessionOnLoad();
});

function setupEventListeners() {
    // Auth page switching
    document.getElementById("go-to-register-btn").addEventListener("click", function () {
        clearAlert("login-message");
        showAuthPage("register-page");
    });

    document.getElementById("go-to-login-btn").addEventListener("click", function () {
        clearAlert("register-message");
        showAuthPage("login-page");
    });

    // Login, Register, Logout
    document.getElementById("login-form").addEventListener("submit", handleLogin);
    document.getElementById("register-form").addEventListener("submit", handleRegister);
    document.getElementById("logout-btn").addEventListener("click", handleLogout);

    // Sidebar navigation
    const navButtons = document.querySelectorAll(".nav-item");
    for (let i = 0; i < navButtons.length; i++) {
        navButtons[i].addEventListener("click", function () {
            const pageId = this.getAttribute("data-page");
            switchDashboardPage(pageId);
        });
    }

    // Question bank close button
    document.getElementById("close-browser-btn").addEventListener("click", function () {
        document.getElementById("question-browser-panel").classList.add("hidden");
    });

    // Take test dropdowns and forms
    document.getElementById("test-subject").addEventListener("change", updateTestTopicsDropdown);
    document.getElementById("test-topic").addEventListener("change", updateTestCountDropdown);
    document.getElementById("start-test-form").addEventListener("submit", handleStartTest);
    document.getElementById("submit-test-form").addEventListener("submit", handleSubmitTest);

    document.getElementById("take-another-test-btn").addEventListener("click", resetTestView);
    document.getElementById("view-all-results-btn").addEventListener("click", function () {
        switchDashboardPage("results-page");
    });
}

// Checks with Java backend if a user session cookie is active
function checkSessionOnLoad() {
    fetch("/api/me")
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (data.loggedIn) {
                openDashboard(data.username);
            } else {
                showAuthPage("login-page");
            }
        })
        .catch(function () {
            showAuthPage("login-page");
        });
}

function showAuthPage(pageId) {
    document.getElementById("login-page").classList.add("hidden");
    document.getElementById("register-page").classList.add("hidden");
    document.getElementById("dashboard-shell").classList.add("hidden");
    document.getElementById(pageId).classList.remove("hidden");
}

function openDashboard(username) {
    document.getElementById("login-page").classList.add("hidden");
    document.getElementById("register-page").classList.add("hidden");
    document.getElementById("dashboard-shell").classList.remove("hidden");
    document.getElementById("nav-username").textContent = username;

    loadTopicsAndCounts();
    switchDashboardPage("question-bank-page");
}

function switchDashboardPage(pageId) {
    const pages = document.querySelectorAll(".content-page");
    for (let i = 0; i < pages.length; i++) {
        pages[i].classList.add("hidden");
    }
    document.getElementById(pageId).classList.remove("hidden");

    const navButtons = document.querySelectorAll(".nav-item");
    for (let i = 0; i < navButtons.length; i++) {
        if (navButtons[i].getAttribute("data-page") === pageId) {
            navButtons[i].classList.add("active");
        } else {
            navButtons[i].classList.remove("active");
        }
    }

    if (pageId === "question-bank-page") {
        loadTopicsAndCounts();
    } else if (pageId === "take-test-page") {
        loadTopicsAndCounts();
        resetTestView();
    } else if (pageId === "results-page") {
        loadUserResults();
    }
}

// ==================== AUTHENTICATION ====================

function handleLogin(event) {
    event.preventDefault();
    clearAlert("login-message");

    const formData = new URLSearchParams();
    formData.append("username", document.getElementById("login-username").value);
    formData.append("password", document.getElementById("login-password").value);

    fetch("/api/login", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: formData.toString()
    })
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (data.success) {
                document.getElementById("login-form").reset();
                openDashboard(data.username);
            } else {
                showAlert("login-message", data.message, "error");
            }
        })
        .catch(function () {
            showAlert("login-message", "Unable to reach server.", "error");
        });
}

function handleRegister(event) {
    event.preventDefault();
    clearAlert("register-message");

    const formData = new URLSearchParams();
    formData.append("username", document.getElementById("reg-username").value);
    formData.append("password", document.getElementById("reg-password").value);
    formData.append("confirmPassword", document.getElementById("reg-confirm-password").value);

    fetch("/api/register", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: formData.toString()
    })
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (data.success) {
                showAlert("register-message", data.message, "success");
                document.getElementById("register-form").reset();

                // Redirect to login page after showing success message
                setTimeout(function () {
                    clearAlert("register-message");
                    showAuthPage("login-page");
                    showAlert("login-message", "Account created! Please login with your credentials.", "success");
                }, 1400);
            } else {
                showAlert("register-message", data.message, "error");
            }
        })
        .catch(function () {
            showAlert("register-message", "Unable to reach server.", "error");
        });
}

function handleLogout() {
    fetch("/api/logout", { method: "POST" })
        .then(function () {
            currentExamId = "";
            document.getElementById("question-browser-panel").classList.add("hidden");
            showAuthPage("login-page");
            showAlert("login-message", "You have logged out successfully.", "success");
        });
}

// ==================== QUESTION BANK ====================

function loadTopicsAndCounts() {
    fetch("/api/topics")
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (data.success) {
                subjectsData = data.subjects;
                renderSubjectCards();
                populateSubjectDropdown();
            }
        });
}

function renderSubjectCards() {
    const grid = document.getElementById("subjects-grid");
    grid.innerHTML = "";

    for (let i = 0; i < subjectsData.length; i++) {
        const subject = subjectsData[i];
        const card = document.createElement("div");
        card.className = "subject-card";

        const title = document.createElement("h3");
        title.textContent = subject.name;
        card.appendChild(title);

        const topicList = document.createElement("div");
        topicList.className = "topic-list";

        for (let j = 0; j < subject.topics.length; j++) {
            const topic = subject.topics[j];

            const row = document.createElement("div");
            row.className = "topic-item";

            const info = document.createElement("div");
            info.className = "topic-info";

            const nameSpan = document.createElement("span");
            nameSpan.className = "topic-name";
            nameSpan.textContent = topic.name;

            const countSpan = document.createElement("span");
            countSpan.className = "topic-count";
            countSpan.textContent = topic.count + " Questions";

            info.appendChild(nameSpan);
            info.appendChild(countSpan);

            const browseBtn = document.createElement("button");
            browseBtn.type = "button";
            browseBtn.className = "btn btn-outline btn-sm";
            browseBtn.textContent = "Study";
            browseBtn.addEventListener("click", function () {
                browseQuestions(subject.name, topic.name);
            });

            row.appendChild(info);
            row.appendChild(browseBtn);
            topicList.appendChild(row);
        }

        card.appendChild(topicList);
        grid.appendChild(card);
    }
}

function browseQuestions(subjectName, topicName) {
    const url = "/api/questions?subject=" + encodeURIComponent(subjectName)
        + "&topic=" + encodeURIComponent(topicName);

    fetch(url)
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (!data.success) {
                return;
            }

            const panel = document.getElementById("question-browser-panel");
            const title = document.getElementById("browser-topic-title");
            const list = document.getElementById("browser-questions-list");

            title.textContent = subjectName + " - " + topicName + " (" + data.questions.length + " Questions)";
            list.innerHTML = "";

            for (let i = 0; i < data.questions.length; i++) {
                const q = data.questions[i];
                const box = document.createElement("div");
                box.className = "question-box";

                const qText = document.createElement("div");
                qText.className = "question-title";
                qText.textContent = "Q" + (i + 1) + ". " + q.questionText;
                box.appendChild(qText);

                const optionsDiv = document.createElement("div");
                optionsDiv.className = "options-list";

                const options = [
                    { code: "A", text: q.optionA },
                    { code: "B", text: q.optionB },
                    { code: "C", text: q.optionC },
                    { code: "D", text: q.optionD }
                ];

                for (let k = 0; k < options.length; k++) {
                    const opt = document.createElement("div");
                    const isCorrect = options[k].code === q.correctAnswer;
                    opt.className = isCorrect ? "option-item option-correct" : "option-item";

                    const textSpan = document.createElement("span");
                    textSpan.textContent = options[k].code + ". " + options[k].text;
                    opt.appendChild(textSpan);

                    if (isCorrect) {
                        const tickSpan = document.createElement("span");
                        tickSpan.className = "correct-tick";
                        tickSpan.textContent = "✓ Correct";
                        opt.appendChild(tickSpan);
                    }

                    optionsDiv.appendChild(opt);
                }

                box.appendChild(optionsDiv);

                const answerNote = document.createElement("div");
                answerNote.className = "study-answer-note";
                answerNote.textContent = "Correct Answer: Option " + q.correctAnswer;
                box.appendChild(answerNote);

                list.appendChild(box);
            }

            panel.classList.remove("hidden");
            panel.scrollIntoView({ behavior: "smooth" });
        });
}

// ==================== TAKE TEST ====================

function populateSubjectDropdown() {
    const subjectSelect = document.getElementById("test-subject");
    const previousValue = subjectSelect.value;

    subjectSelect.innerHTML = '<option value="">-- Select Subject --</option>';
    for (let i = 0; i < subjectsData.length; i++) {
        const option = document.createElement("option");
        option.value = subjectsData[i].name;
        option.textContent = subjectsData[i].name;
        subjectSelect.appendChild(option);
    }

    if (previousValue) {
        subjectSelect.value = previousValue;
    }
    updateTestTopicsDropdown();
}

function updateTestTopicsDropdown() {
    const selectedSubject = document.getElementById("test-subject").value;
    const topicSelect = document.getElementById("test-topic");
    const previousTopic = topicSelect.value;

    topicSelect.innerHTML = '<option value="">-- Select Topic --</option>';

    for (let i = 0; i < subjectsData.length; i++) {
        if (subjectsData[i].name === selectedSubject) {
            const topics = subjectsData[i].topics;
            for (let j = 0; j < topics.length; j++) {
                const option = document.createElement("option");
                option.value = topics[j].name;
                option.textContent = topics[j].name + " (" + topics[j].count + " available)";
                topicSelect.appendChild(option);
            }
        }
    }

    if (previousTopic) {
        topicSelect.value = previousTopic;
    }
    updateTestCountDropdown();
}

function updateTestCountDropdown() {
    const selectedSubject = document.getElementById("test-subject").value;
    const selectedTopic = document.getElementById("test-topic").value;
    const countSelect = document.getElementById("test-count");

    countSelect.innerHTML = '<option value="">-- Select Count --</option>';

    let maxCount = 0;
    for (let i = 0; i < subjectsData.length; i++) {
        if (subjectsData[i].name === selectedSubject) {
            const topics = subjectsData[i].topics;
            for (let j = 0; j < topics.length; j++) {
                if (topics[j].name === selectedTopic) {
                    maxCount = topics[j].count;
                }
            }
        }
    }

    for (let n = 1; n <= maxCount; n++) {
        const option = document.createElement("option");
        option.value = String(n);
        option.textContent = n + (n === 1 ? " Question" : " Questions");
        countSelect.appendChild(option);
    }
}

function handleStartTest(event) {
    event.preventDefault();
    clearAlert("test-setup-message");

    const formData = new URLSearchParams();
    formData.append("subject", document.getElementById("test-subject").value);
    formData.append("topic", document.getElementById("test-topic").value);
    formData.append("count", document.getElementById("test-count").value);

    fetch("/api/start-test", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: formData.toString()
    })
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (!data.success) {
                showAlert("test-setup-message", data.message, "error");
                return;
            }

            currentExamId = data.examId;
            currentExamQuestionCount = data.questions.length;
            renderActiveTest(data);
        })
        .catch(function () {
            showAlert("test-setup-message", "Error starting test.", "error");
        });
}

function renderActiveTest(data) {
    document.getElementById("test-setup-card").classList.add("hidden");
    document.getElementById("test-result-card").classList.add("hidden");
    document.getElementById("active-test-card").classList.remove("hidden");
    clearAlert("test-submit-message");

    const submitBtn = document.getElementById("submit-test-btn");
    submitBtn.disabled = false;
    submitBtn.textContent = "Submit Test";

    document.getElementById("active-test-heading").textContent = data.subject + " - " + data.topic;
    document.getElementById("active-test-subheading").textContent =
        "Total Questions: " + data.totalQuestions + " | Passing Score: 40%";

    const container = document.getElementById("test-questions-container");
    container.innerHTML = "";

    for (let i = 0; i < data.questions.length; i++) {
        const q = data.questions[i];
        const box = document.createElement("div");
        box.className = "question-box";

        const qTitle = document.createElement("div");
        qTitle.className = "question-title";
        qTitle.textContent = (i + 1) + ". " + q.questionText;
        box.appendChild(qTitle);

        const optionsDiv = document.createElement("div");
        optionsDiv.className = "options-list";

        const choices = [
            { code: "A", text: q.optionA },
            { code: "B", text: q.optionB },
            { code: "C", text: q.optionC },
            { code: "D", text: q.optionD }
        ];

        for (let k = 0; k < choices.length; k++) {
            const label = document.createElement("label");
            label.className = "option-item option-label";

            const radio = document.createElement("input");
            radio.type = "radio";
            radio.name = "q" + i;
            radio.value = choices[k].code;

            const span = document.createElement("span");
            span.textContent = choices[k].code + ". " + choices[k].text;

            label.appendChild(radio);
            label.appendChild(span);
            optionsDiv.appendChild(label);
        }

        box.appendChild(optionsDiv);
        container.appendChild(box);
    }
}

function handleSubmitTest(event) {
    event.preventDefault();
    clearAlert("test-submit-message");

    if (!currentExamId) {
        return;
    }

    const submitBtn = document.getElementById("submit-test-btn");
    submitBtn.disabled = true;
    submitBtn.textContent = "Submitting...";

    const formData = new URLSearchParams();
    formData.append("examId", currentExamId);

    for (let i = 0; i < currentExamQuestionCount; i++) {
        const selected = document.querySelector('input[name="q' + i + '"]:checked');
        formData.append("q" + i, selected ? selected.value : "");
    }

    fetch("/api/submit-test", {
        method: "POST",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: formData.toString()
    })
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (!data.success) {
                showAlert("test-submit-message", data.message, "error");
                return;
            }

            currentExamId = "";
            showTestSummary(data);
        })
        .catch(function () {
            submitBtn.disabled = false;
            submitBtn.textContent = "Submit Test";
            showAlert("test-submit-message", "Error submitting test. Please try again.", "error");
        });
}

function showTestSummary(result) {
    document.getElementById("active-test-card").classList.add("hidden");
    document.getElementById("test-result-card").classList.remove("hidden");

    const badgeClass = result.status === "PASS" ? "badge badge-pass" : "badge badge-fail";
    const summary = document.getElementById("test-result-summary");

    summary.innerHTML = ""
        + '<div class="summary-stat"><div class="stat-label">Subject</div><div class="stat-value">' + escapeHtml(result.subject) + '</div></div>'
        + '<div class="summary-stat"><div class="stat-label">Topic</div><div class="stat-value">' + escapeHtml(result.topic) + '</div></div>'
        + '<div class="summary-stat"><div class="stat-label">Score</div><div class="stat-value">' + result.marks + ' / ' + result.totalQuestions + '</div></div>'
        + '<div class="summary-stat"><div class="stat-label">Percentage</div><div class="stat-value">' + result.percentage + '%</div></div>'
        + '<div class="summary-stat"><div class="stat-label">Result Status</div><div class="stat-value"><span class="' + badgeClass + '">' + escapeHtml(result.status) + '</span></div></div>';
}

function resetTestView() {
    currentExamId = "";
    currentExamQuestionCount = 0;
    document.getElementById("test-setup-card").classList.remove("hidden");
    document.getElementById("active-test-card").classList.add("hidden");
    document.getElementById("test-result-card").classList.add("hidden");
    clearAlert("test-setup-message");
}

// ==================== RESULTS ====================

function loadUserResults() {
    fetch("/api/results")
        .then(function (response) {
            return response.json();
        })
        .then(function (data) {
            if (!data.success) {
                return;
            }

            const emptyDiv = document.getElementById("results-empty");
            const table = document.getElementById("results-table");
            const tbody = document.getElementById("results-table-body");
            tbody.innerHTML = "";

            if (data.results.length === 0) {
                emptyDiv.classList.remove("hidden");
                table.classList.add("hidden");
                return;
            }

            emptyDiv.classList.add("hidden");
            table.classList.remove("hidden");

            for (let i = 0; i < data.results.length; i++) {
                const r = data.results[i];
                const row = document.createElement("tr");
                const badgeClass = r.status === "PASS" ? "badge badge-pass" : "badge badge-fail";

                row.innerHTML = ""
                    + "<td>" + escapeHtml(r.username) + "</td>"
                    + "<td>" + escapeHtml(r.subject) + "</td>"
                    + "<td>" + escapeHtml(r.topic) + "</td>"
                    + "<td>" + r.totalQuestions + "</td>"
                    + "<td>" + r.correctAnswers + "</td>"
                    + "<td>" + r.marks + "</td>"
                    + "<td>" + r.percentage + "%</td>"
                    + '<td><span class="' + badgeClass + '">' + escapeHtml(r.status) + "</span></td>"
                    + "<td>" + escapeHtml(r.dateTime) + "</td>";

                tbody.appendChild(row);
            }
        });
}

// ==================== HELPERS ====================

function showAlert(elementId, message, type) {
    const box = document.getElementById(elementId);
    box.textContent = message;
    box.className = "alert " + (type === "success" ? "alert-success" : "alert-error");
}

function clearAlert(elementId) {
    const box = document.getElementById(elementId);
    box.textContent = "";
    box.className = "alert hidden";
}

function escapeHtml(text) {
    return String(text)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}
