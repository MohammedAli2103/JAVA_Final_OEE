/**
 * Abstract base class representing a person in the ExamSphere system.
 * Demonstrates Abstraction and Encapsulation.
 */
public abstract class Person {

    private String username;

    public Person(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    // Abstract method that child classes must implement (Polymorphism)
    public abstract String getRole();
}
