import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.UUID;

/**
 * Main entry point for ExamSphere Online Examination Management System.
 * Starts Java's built-in HttpServer and connects HTML/CSS/JS with Java backend logic.
 */
public class Main {

    private static final int PORT = 8081;
    private static FileManager fileManager;
    private static HashMap<String, String> sessions = new HashMap<String, String>();
    private static HashMap<String, Exam> activeExams = new HashMap<String, Exam>();
    private static int examCounter = 0;

    public static void main(String[] args) {
        try {
            fileManager = new FileManager();

            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

            // Frontend static file routes
            server.createContext("/", new StaticFileHandler());

            // Backend API routes
            server.createContext("/api/register", new RegisterHandler());
            server.createContext("/api/login", new LoginHandler());
            server.createContext("/api/logout", new LogoutHandler());
            server.createContext("/api/me", new CurrentUserHandler());
            server.createContext("/api/topics", new TopicsHandler());
            server.createContext("/api/questions", new QuestionsHandler());
            server.createContext("/api/start-test", new StartTestHandler());
            server.createContext("/api/submit-test", new SubmitTestHandler());
            server.createContext("/api/results", new ResultsHandler());

            server.setExecutor(null);
            server.start();

            System.out.println("============================================");
            System.out.println("ExamSphere Server started successfully!");
            System.out.println("Open your browser and visit:");
            System.out.println("http://localhost:" + PORT);
            System.out.println("Press Ctrl + C to stop the server.");
            System.out.println("============================================");
        } catch (IOException e) {
            System.out.println("Failed to start server: " + e.getMessage());
        }
    }

    // Serves index.html, style.css, and script.js from the web folder
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();

            if (path.equals("/")) {
                path = "/index.html";
            }

            File file;
            String contentType;

            if (path.equals("/index.html")) {
                file = new File("web/index.html");
                contentType = "text/html; charset=UTF-8";
            } else if (path.equals("/style.css")) {
                file = new File("web/style.css");
                contentType = "text/css; charset=UTF-8";
            } else if (path.equals("/script.js")) {
                file = new File("web/script.js");
                contentType = "application/javascript; charset=UTF-8";
            } else {
                sendTextResponse(exchange, 404, "404 Not Found");
                return;
            }

            if (!file.exists()) {
                sendTextResponse(exchange, 404, "File not found");
                return;
            }

            byte[] bytes = Files.readAllBytes(file.toPath());
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);

            OutputStream output = exchange.getResponseBody();
            output.write(bytes);
            output.close();
        }
    }

    // Handles new student registration and saves account to users.txt
    static class RegisterHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }

            HashMap<String, String> params = parseFormData(readRequestBody(exchange));
            String username = getParam(params, "username").trim();
            String password = getParam(params, "password");
            String confirmPassword = getParam(params, "confirmPassword");

            if (username.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username cannot be empty.\"}");
                return;
            }

            if (username.contains("|") || password.contains("|")) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"The '|' character is not allowed.\"}");
                return;
            }

            if (password.length() < 8 || password.length() > 16) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Password must be between 8 and 16 characters.\"}");
                return;
            }

            if (!password.equals(confirmPassword)) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Passwords do not match.\"}");
                return;
            }

            if (fileManager.usernameExists(username)) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Username already exists. Please choose another.\"}");
                return;
            }

            User newUser = new User(username, password);
            boolean saved = fileManager.saveUser(newUser);

            if (saved) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Registration successful! Redirecting to login page...\"}");
            } else {
                sendJsonResponse(exchange, 500, "{\"success\":false,\"message\":\"Unable to save account. Please try again.\"}");
            }
        }
    }

    // Validates credentials against users.txt and creates a session cookie
    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }

            HashMap<String, String> params = parseFormData(readRequestBody(exchange));
            String username = getParam(params, "username").trim();
            String password = getParam(params, "password");

            if (username.isEmpty() || password.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Please enter both username and password.\"}");
                return;
            }

            User user = fileManager.authenticateUser(username, password);
            if (user == null) {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Invalid username or password.\"}");
                return;
            }

            String sessionId = UUID.randomUUID().toString();
            sessions.put(sessionId, user.getUsername());

            exchange.getResponseHeaders().add("Set-Cookie", "sessionId=" + sessionId + "; Path=/; HttpOnly");
            String json = "{\"success\":true,\"username\":\"" + escapeJson(user.getUsername())
                    + "\",\"role\":\"" + escapeJson(user.getRole()) + "\"}";
            sendJsonResponse(exchange, 200, json);
        }
    }

    // Logs out the user by removing their session
    static class LogoutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String sessionId = getSessionIdFromCookie(exchange);
            if (sessionId != null) {
                sessions.remove(sessionId);
            }
            exchange.getResponseHeaders().add("Set-Cookie", "sessionId=; Path=/; Max-Age=0");
            sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Logged out successfully.\"}");
        }
    }

    // Checks whether a user is currently logged in
    static class CurrentUserHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String username = getLoggedInUsername(exchange);
            if (username == null) {
                sendJsonResponse(exchange, 401, "{\"loggedIn\":false}");
                return;
            }
            sendJsonResponse(exchange, 200, "{\"loggedIn\":true,\"username\":\"" + escapeJson(username) + "\"}");
        }
    }

    // Returns subjects, topics, and question counts for each topic
    static class TopicsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String username = getLoggedInUsername(exchange);
            if (username == null) {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Please login first.\"}");
                return;
            }

            String[] javaTopics = {"OOP Concepts", "Inheritance", "Polymorphism", "Exception Handling"};
            String[] osTopics = {"Process Management", "Memory Management", "CPU Scheduling"};

            ArrayList<Question> allQuestions = fileManager.loadQuestions();

            StringBuilder json = new StringBuilder();
            json.append("{\"success\":true,\"subjects\":[");

            json.append(buildSubjectJson("Java", javaTopics, allQuestions));
            json.append(",");
            json.append(buildSubjectJson("Operating Systems", osTopics, allQuestions));

            json.append("]}");
            sendJsonResponse(exchange, 200, json.toString());
        }

        private String buildSubjectJson(String subjectName, String[] topics, ArrayList<Question> allQuestions) {
            StringBuilder sb = new StringBuilder();
            sb.append("{\"name\":\"").append(escapeJson(subjectName)).append("\",\"topics\":[");

            for (int i = 0; i < topics.length; i++) {
                int count = 0;
                for (int j = 0; j < allQuestions.size(); j++) {
                    Question q = allQuestions.get(j);
                    if (q.getSubject().equalsIgnoreCase(subjectName)
                            && q.getTopic().equalsIgnoreCase(topics[i])) {
                        count++;
                    }
                }

                if (i > 0) {
                    sb.append(",");
                }
                sb.append("{\"name\":\"").append(escapeJson(topics[i]))
                        .append("\",\"count\":").append(count).append("}");
            }

            sb.append("]}");
            return sb.toString();
        }
    }

    // Returns questions with correct answers for studying in the Question Bank
    static class QuestionsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String username = getLoggedInUsername(exchange);
            if (username == null) {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Please login first.\"}");
                return;
            }

            HashMap<String, String> queryParams = parseFormData(exchange.getRequestURI().getRawQuery());
            String subject = getParam(queryParams, "subject").trim();
            String topic = getParam(queryParams, "topic").trim();

            ArrayList<Question> questions = fileManager.getQuestionsByTopic(subject, topic);

            StringBuilder json = new StringBuilder();
            json.append("{\"success\":true,\"questions\":");
            json.append(buildQuestionsArrayJson(questions, true));
            json.append("}");

            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // Generates a randomized test using Collections.shuffle()
    static class StartTestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String username = getLoggedInUsername(exchange);
            if (username == null) {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Please login first.\"}");
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }

            HashMap<String, String> params = parseFormData(readRequestBody(exchange));
            String subject = getParam(params, "subject").trim();
            String topic = getParam(params, "topic").trim();
            String countText = getParam(params, "count").trim();

            int requestedCount;
            try {
                requestedCount = Integer.parseInt(countText);
            } catch (NumberFormatException e) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Please select a valid number of questions.\"}");
                return;
            }

            ArrayList<Question> topicQuestions = fileManager.getQuestionsByTopic(subject, topic);
            if (topicQuestions.isEmpty()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"No questions found for the selected topic.\"}");
                return;
            }

            if (requestedCount < 1 || requestedCount > topicQuestions.size()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Number of questions must be between 1 and " + topicQuestions.size() + ".\"}");
                return;
            }

            // Shuffle questions randomly using Collections.shuffle()
            Collections.shuffle(topicQuestions);

            ArrayList<Question> selectedQuestions = new ArrayList<Question>();
            for (int i = 0; i < requestedCount; i++) {
                selectedQuestions.add(topicQuestions.get(i));
            }

            examCounter++;
            String examId = "EXAM-" + System.currentTimeMillis() + "-" + examCounter;
            Exam exam = new Exam(examId, username, subject, topic, selectedQuestions);
            activeExams.put(examId, exam);

            StringBuilder json = new StringBuilder();
            json.append("{\"success\":true");
            json.append(",\"examId\":\"").append(escapeJson(examId)).append("\"");
            json.append(",\"subject\":\"").append(escapeJson(subject)).append("\"");
            json.append(",\"topic\":\"").append(escapeJson(topic)).append("\"");
            json.append(",\"totalQuestions\":").append(selectedQuestions.size());
            json.append(",\"questions\":").append(buildQuestionsArrayJson(selectedQuestions, false));
            json.append("}");

            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // Evaluates submitted test answers in Java, prevents duplicate submissions, and saves results
    static class SubmitTestHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String username = getLoggedInUsername(exchange);
            if (username == null) {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Please login first.\"}");
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                sendJsonResponse(exchange, 405, "{\"success\":false,\"message\":\"Method not allowed.\"}");
                return;
            }

            HashMap<String, String> params = parseFormData(readRequestBody(exchange));
            String examId = getParam(params, "examId").trim();

            Exam exam = activeExams.get(examId);
            if (exam == null || !exam.getUsername().equals(username)) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"Test session not found. Please start a new test.\"}");
                return;
            }

            // Prevent submitting the same test multiple times accidentally
            if (exam.isSubmitted()) {
                sendJsonResponse(exchange, 400, "{\"success\":false,\"message\":\"This test has already been submitted.\"}");
                return;
            }

            ArrayList<String> selectedAnswers = new ArrayList<String>();
            for (int i = 0; i < exam.getTotalQuestions(); i++) {
                String answer = getParam(params, "q" + i).trim();
                selectedAnswers.add(answer);
            }

            exam.evaluateTest(selectedAnswers);
            fileManager.saveResult(exam);

            StringBuilder json = new StringBuilder();
            json.append("{\"success\":true");
            json.append(",\"username\":\"").append(escapeJson(exam.getUsername())).append("\"");
            json.append(",\"subject\":\"").append(escapeJson(exam.getSubject())).append("\"");
            json.append(",\"topic\":\"").append(escapeJson(exam.getTopic())).append("\"");
            json.append(",\"totalQuestions\":").append(exam.getTotalQuestions());
            json.append(",\"correctAnswers\":").append(exam.getCorrectAnswers());
            json.append(",\"marks\":").append(exam.getMarks());
            json.append(",\"percentage\":").append(exam.getPercentage());
            json.append(",\"status\":\"").append(escapeJson(exam.getStatus())).append("\"");
            json.append(",\"dateTime\":\"").append(escapeJson(exam.getDateTime())).append("\"");
            json.append("}");

            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // Returns saved exam history only for the logged-in student
    static class ResultsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String username = getLoggedInUsername(exchange);
            if (username == null) {
                sendJsonResponse(exchange, 401, "{\"success\":false,\"message\":\"Please login first.\"}");
                return;
            }

            ArrayList<Exam> results = fileManager.loadResultsForUser(username);

            StringBuilder json = new StringBuilder();
            json.append("{\"success\":true,\"results\":[");

            // Show newest results first
            boolean first = true;
            for (int i = results.size() - 1; i >= 0; i--) {
                Exam exam = results.get(i);
                if (!first) {
                    json.append(",");
                }
                first = false;

                json.append("{");
                json.append("\"username\":\"").append(escapeJson(exam.getUsername())).append("\"");
                json.append(",\"subject\":\"").append(escapeJson(exam.getSubject())).append("\"");
                json.append(",\"topic\":\"").append(escapeJson(exam.getTopic())).append("\"");
                json.append(",\"totalQuestions\":").append(exam.getTotalQuestions());
                json.append(",\"correctAnswers\":").append(exam.getCorrectAnswers());
                json.append(",\"marks\":").append(exam.getMarks());
                json.append(",\"percentage\":").append(exam.getPercentage());
                json.append(",\"status\":\"").append(escapeJson(exam.getStatus())).append("\"");
                json.append(",\"dateTime\":\"").append(escapeJson(exam.getDateTime())).append("\"");
                json.append("}");
            }

            json.append("]}");
            sendJsonResponse(exchange, 200, json.toString());
        }
    }

    // Builds JSON array of questions; includes correctAnswer only for Question Bank study mode
    private static String buildQuestionsArrayJson(ArrayList<Question> questions, boolean includeCorrectAnswer) {
        StringBuilder sb = new StringBuilder();
        sb.append("[");

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{");
            sb.append("\"id\":").append(q.getId());
            sb.append(",\"subject\":\"").append(escapeJson(q.getSubject())).append("\"");
            sb.append(",\"topic\":\"").append(escapeJson(q.getTopic())).append("\"");
            sb.append(",\"questionText\":\"").append(escapeJson(q.getQuestionText())).append("\"");
            sb.append(",\"optionA\":\"").append(escapeJson(q.getOptionA())).append("\"");
            sb.append(",\"optionB\":\"").append(escapeJson(q.getOptionB())).append("\"");
            sb.append(",\"optionC\":\"").append(escapeJson(q.getOptionC())).append("\"");
            sb.append(",\"optionD\":\"").append(escapeJson(q.getOptionD())).append("\"");
            if (includeCorrectAnswer) {
                sb.append(",\"correctAnswer\":\"").append(escapeJson(q.getCorrectAnswer())).append("\"");
            }
            sb.append("}");
        }

        sb.append("]");
        return sb.toString();
    }

    // Reads HTTP request body text
    private static String readRequestBody(HttpExchange exchange) throws IOException {
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8));
        StringBuilder body = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            body.append(line);
        }
        return body.toString();
    }

    // Parses URL-encoded form or query string (key=value&key2=value2)
    private static HashMap<String, String> parseFormData(String data) {
        HashMap<String, String> map = new HashMap<String, String>();
        if (data == null || data.isEmpty()) {
            return map;
        }

        String[] pairs = data.split("&");
        for (int i = 0; i < pairs.length; i++) {
            String[] keyValue = pairs[i].split("=", 2);
            try {
                String key = URLDecoder.decode(keyValue[0], "UTF-8");
                String value = "";
                if (keyValue.length == 2) {
                    value = URLDecoder.decode(keyValue[1], "UTF-8");
                }
                map.put(key, value);
            } catch (Exception e) {
                // Skip malformed parameter
            }
        }

        return map;
    }

    private static String getParam(HashMap<String, String> params, String key) {
        String value = params.get(key);
        if (value == null) {
            return "";
        }
        return value;
    }

    // Extracts sessionId cookie from HTTP headers
    private static String getSessionIdFromCookie(HttpExchange exchange) {
        Headers headers = exchange.getRequestHeaders();
        String cookieHeader = headers.getFirst("Cookie");
        if (cookieHeader == null || cookieHeader.isEmpty()) {
            return null;
        }

        String[] cookies = cookieHeader.split(";");
        for (int i = 0; i < cookies.length; i++) {
            String[] parts = cookies[i].trim().split("=", 2);
            if (parts.length == 2 && parts[0].equals("sessionId")) {
                return parts[1];
            }
        }
        return null;
    }

    private static String getLoggedInUsername(HttpExchange exchange) {
        String sessionId = getSessionIdFromCookie(exchange);
        if (sessionId == null) {
            return null;
        }
        return sessions.get(sessionId);
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);

        OutputStream output = exchange.getResponseBody();
        output.write(bytes);
        output.close();
    }

    private static void sendTextResponse(HttpExchange exchange, int statusCode, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);

        OutputStream output = exchange.getResponseBody();
        output.write(bytes);
        output.close();
    }

    // Escapes special characters for valid JSON string values
    private static String escapeJson(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }
}
