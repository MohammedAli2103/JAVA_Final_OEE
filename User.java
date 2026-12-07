/**
 * Represents a registered student user in ExamSphere.
 * Demonstrates Inheritance (extends Person), Encapsulation, and Polymorphism.
 */
public class User extends Person {

    // Note: Plain-text password is used only for this academic demonstration.
    // Real production systems must hash passwords (for example using bcrypt).
    private String password;

    public User(String username, String password) {
        super(username);
        this.password = password;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String getRole() {
        return "Student";
    }

    // Converts user data to a single line for saving in users.txt
    public String toFileLine() {
        return getUsername() + "|" + password;
    }
}
