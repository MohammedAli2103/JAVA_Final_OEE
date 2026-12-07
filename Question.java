/**
 * Represents a single multiple-choice question in the question bank.
 * Demonstrates Encapsulation using private fields, constructor, getters, and setters.
 */
public class Question {

    private int id;
    private String subject;
    private String topic;
    private String questionText;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String correctAnswer;

    public Question(int id, String subject, String topic, String questionText,
                    String optionA, String optionB, String optionC,
                    String optionD, String correctAnswer) {
        this.id = id;
        this.subject = subject;
        this.topic = topic;
        this.questionText = questionText;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctAnswer = correctAnswer;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getOptionA() {
        return optionA;
    }

    public void setOptionA(String optionA) {
        this.optionA = optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public void setOptionB(String optionB) {
        this.optionB = optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public void setOptionC(String optionC) {
        this.optionC = optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public void setOptionD(String optionD) {
        this.optionD = optionD;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    // Checks whether the selected option matches the correct answer
    public boolean isCorrect(String selectedOption) {
        if (selectedOption == null) {
            return false;
        }
        return correctAnswer.equalsIgnoreCase(selectedOption.trim());
    }

    // Formats question data using '|' delimiter for questions.txt
    public String toFileLine() {
        return id + "|" + subject + "|" + topic + "|" + questionText + "|"
                + optionA + "|" + optionB + "|" + optionC + "|"
                + optionD + "|" + correctAnswer;
    }
}
