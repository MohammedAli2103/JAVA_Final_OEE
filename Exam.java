import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * Represents an examination attempt and its evaluated result.
 * Handles test evaluation, mark calculation, and pass/fail status in Java.
 */
public class Exam {

    private String examId;
    private String username;
    private String subject;
    private String topic;
    private ArrayList<Question> questions;
    private int totalQuestions;
    private int correctAnswers;
    private int marks;
    private double percentage;
    private String status;
    private String dateTime;
    private boolean submitted;

    // Constructor used when starting a new test
    public Exam(String examId, String username, String subject, String topic,
                ArrayList<Question> questions) {
        this.examId = examId;
        this.username = username;
        this.subject = subject;
        this.topic = topic;
        this.questions = questions;
        this.totalQuestions = questions.size();
        this.correctAnswers = 0;
        this.marks = 0;
        this.percentage = 0.0;
        this.status = "PENDING";
        this.dateTime = "";
        this.submitted = false;
    }

    // Constructor used when loading a saved exam result from results.txt
    public Exam(String username, String subject, String topic,
                int totalQuestions, int correctAnswers, int marks,
                double percentage, String status, String dateTime) {
        this.examId = "";
        this.username = username;
        this.subject = subject;
        this.topic = topic;
        this.questions = new ArrayList<Question>();
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.marks = marks;
        this.percentage = percentage;
        this.status = status;
        this.dateTime = dateTime;
        this.submitted = true;
    }

    // Evaluates student answers and calculates score, percentage, and PASS/FAIL
    public void evaluateTest(ArrayList<String> selectedAnswers) {
        int correctCount = 0;

        for (int i = 0; i < questions.size(); i++) {
            Question question = questions.get(i);
            String chosenOption = "";

            if (i < selectedAnswers.size()) {
                chosenOption = selectedAnswers.get(i);
            }

            // Each correct answer gives 1 mark; incorrect gives 0 marks
            if (question.isCorrect(chosenOption)) {
                correctCount++;
            }
        }

        this.correctAnswers = correctCount;
        this.marks = correctCount;
        this.totalQuestions = questions.size();

        if (totalQuestions > 0) {
            this.percentage = (correctCount * 100.0) / totalQuestions;
        } else {
            this.percentage = 0.0;
        }

        // Round percentage to 2 decimal places
        this.percentage = Math.round(this.percentage * 100.0) / 100.0;

        // Passing percentage is 40%
        if (this.percentage >= 40.0) {
            this.status = "PASS";
        } else {
            this.status = "FAIL";
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        this.dateTime = LocalDateTime.now().format(formatter);
        this.submitted = true;
    }

    public String getExamId() {
        return examId;
    }

    public String getUsername() {
        return username;
    }

    public String getSubject() {
        return subject;
    }

    public String getTopic() {
        return topic;
    }

    public ArrayList<Question> getQuestions() {
        return questions;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public int getMarks() {
        return marks;
    }

    public double getPercentage() {
        return percentage;
    }

    public String getStatus() {
        return status;
    }

    public String getDateTime() {
        return dateTime;
    }

    public boolean isSubmitted() {
        return submitted;
    }

    // Formats result record for saving in results.txt
    public String toFileLine() {
        return username + "|" + subject + "|" + topic + "|"
                + totalQuestions + "|" + correctAnswers + "|" + marks + "|"
                + percentage + "|" + status + "|" + dateTime;
    }
}
