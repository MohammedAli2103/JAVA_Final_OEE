import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

/**
 * Handles reading and writing persistent data to TXT files.
 * Manages data/users.txt, data/questions.txt, and data/results.txt.
 */
public class FileManager {

    private static final String DATA_FOLDER = "data";
    private static final String USERS_FILE = "data/users.txt";
    private static final String QUESTIONS_FILE = "data/questions.txt";
    private static final String RESULTS_FILE = "data/results.txt";

    public FileManager() {
        initializeStorage();
    }

    // Creates the data folder and required files if they do not exist
    public void initializeStorage() {
        try {
            File folder = new File(DATA_FOLDER);
            if (!folder.exists()) {
                folder.mkdirs();
            }

            File usersFile = new File(USERS_FILE);
            if (!usersFile.exists()) {
                usersFile.createNewFile();
            }

            File resultsFile = new File(RESULTS_FILE);
            if (!resultsFile.exists()) {
                resultsFile.createNewFile();
            }

            File questionsFile = new File(QUESTIONS_FILE);
            if (!questionsFile.exists()) {
                questionsFile.createNewFile();
            }

            // Populate default sample questions if questions.txt is empty
            if (questionsFile.length() == 0) {
                populateDefaultQuestions();
            }
        } catch (IOException e) {
            System.out.println("Error initializing data files: " + e.getMessage());
        }
    }

    // Loads all registered users from users.txt
    public ArrayList<User> loadUsers() {
        ArrayList<User> users = new ArrayList<User>();

        try (BufferedReader reader = new BufferedReader(new FileReader(USERS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|", 2);
                if (parts.length == 2) {
                    users.add(new User(parts[0], parts[1]));
                }
            }
        } catch (IOException e) {
            System.out.println("Error reading users.txt: " + e.getMessage());
        }

        return users;
    }

    // Checks if a username is already registered (case-insensitive check)
    public boolean usernameExists(String username) {
        ArrayList<User> users = loadUsers();
        for (int i = 0; i < users.size(); i++) {
            if (users.get(i).getUsername().equalsIgnoreCase(username)) {
                return true;
            }
        }
        return false;
    }

    // Saves a new user account to users.txt
    public boolean saveUser(User user) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(USERS_FILE, true))) {
            writer.write(user.toFileLine());
            writer.newLine();
            return true;
        } catch (IOException e) {
            System.out.println("Error writing to users.txt: " + e.getMessage());
            return false;
        }
    }

    // Validates login credentials against users.txt
    public User authenticateUser(String username, String password) {
        ArrayList<User> users = loadUsers();
        for (int i = 0; i < users.size(); i++) {
            User user = users.get(i);
            if (user.getUsername().equals(username) && user.getPassword().equals(password)) {
                return user;
            }
        }
        return null;
    }

    // Loads all questions from questions.txt
    public ArrayList<Question> loadQuestions() {
        ArrayList<Question> questions = new ArrayList<Question>();

        try (BufferedReader reader = new BufferedReader(new FileReader(QUESTIONS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length == 9) {
                    int id = Integer.parseInt(parts[0].trim());
                    Question question = new Question(
                            id,
                            parts[1].trim(),
                            parts[2].trim(),
                            parts[3].trim(),
                            parts[4].trim(),
                            parts[5].trim(),
                            parts[6].trim(),
                            parts[7].trim(),
                            parts[8].trim()
                    );
                    questions.add(question);
                }
            }
        } catch (IOException e) {
            System.out.println("Error reading questions.txt: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid question ID format in questions.txt: " + e.getMessage());
        }

        return questions;
    }

    // Returns only the questions matching the selected subject and topic
    public ArrayList<Question> getQuestionsByTopic(String subject, String topic) {
        ArrayList<Question> allQuestions = loadQuestions();
        ArrayList<Question> filtered = new ArrayList<Question>();

        for (int i = 0; i < allQuestions.size(); i++) {
            Question question = allQuestions.get(i);
            if (question.getSubject().equalsIgnoreCase(subject)
                    && question.getTopic().equalsIgnoreCase(topic)) {
                filtered.add(question);
            }
        }

        return filtered;
    }

    // Appends a completed exam result to results.txt
    public boolean saveResult(Exam exam) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(RESULTS_FILE, true))) {
            writer.write(exam.toFileLine());
            writer.newLine();
            return true;
        } catch (IOException e) {
            System.out.println("Error writing to results.txt: " + e.getMessage());
            return false;
        }
    }

    // Loads saved exam results only for the specified logged-in student
    public ArrayList<Exam> loadResultsForUser(String username) {
        ArrayList<Exam> userResults = new ArrayList<Exam>();

        try (BufferedReader reader = new BufferedReader(new FileReader(RESULTS_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split("\\|");
                if (parts.length == 9 && parts[0].trim().equals(username)) {
                    Exam exam = new Exam(
                            parts[0].trim(),
                            parts[1].trim(),
                            parts[2].trim(),
                            Integer.parseInt(parts[3].trim()),
                            Integer.parseInt(parts[4].trim()),
                            Integer.parseInt(parts[5].trim()),
                            Double.parseDouble(parts[6].trim()),
                            parts[7].trim(),
                            parts[8].trim()
                    );
                    userResults.add(exam);
                }
            }
        } catch (IOException e) {
            System.out.println("Error reading results.txt: " + e.getMessage());
        } catch (NumberFormatException e) {
            System.out.println("Invalid number format in results.txt: " + e.getMessage());
        }

        return userResults;
    }

    // Writes initial Java and Operating Systems sample questions (10 per topic) into questions.txt
    private void populateDefaultQuestions() {
        ArrayList<Question> defaults = new ArrayList<Question>();

        // JAVA - OOP Concepts (10 Questions)
        defaults.add(new Question(1, "Java", "OOP Concepts",
                "Which OOP concept binds data and methods together into a single unit?",
                "Inheritance", "Encapsulation", "Polymorphism", "Abstraction", "B"));
        defaults.add(new Question(2, "Java", "OOP Concepts",
                "Which keyword is used to create an object from a class in Java?",
                "class", "create", "new", "object", "C"));
        defaults.add(new Question(3, "Java", "OOP Concepts",
                "Which access modifier restricts access to members within the same class only?",
                "public", "protected", "default", "private", "D"));
        defaults.add(new Question(4, "Java", "OOP Concepts",
                "What is the primary purpose of a constructor in Java?",
                "To initialize an object", "To destroy an object", "To import packages", "To handle exceptions", "A"));
        defaults.add(new Question(5, "Java", "OOP Concepts",
                "Which OOP concept hides internal implementation details and shows only essential features?",
                "Encapsulation", "Abstraction", "Overloading", "Composition", "B"));
        defaults.add(new Question(6, "Java", "OOP Concepts",
                "Which keyword refers to the current object instance inside a method or constructor?",
                "super", "self", "this", "current", "C"));
        defaults.add(new Question(7, "Java", "OOP Concepts",
                "What is a class in Java?",
                "A runtime variable", "A blueprint for creating objects", "A memory address", "A type of loop", "B"));
        defaults.add(new Question(8, "Java", "OOP Concepts",
                "Which keyword allows a variable or method to belong to the class rather than any object?",
                "final", "static", "abstract", "void", "B"));
        defaults.add(new Question(9, "Java", "OOP Concepts",
                "What does a getter method do in Encapsulation?",
                "Deletes a private field", "Returns the value of a private field", "Compiles the class", "Creates a subclass", "B"));
        defaults.add(new Question(10, "Java", "OOP Concepts",
                "Which Java feature automatically frees memory of unused objects?",
                "Manual Pointer Free", "Garbage Collection", "Method Overloading", "Static Binding", "B"));

        // JAVA - Inheritance (10 Questions)
        defaults.add(new Question(11, "Java", "Inheritance",
                "Which keyword is used by a subclass to inherit from a superclass in Java?",
                "implements", "inherits", "extends", "super", "C"));
        defaults.add(new Question(12, "Java", "Inheritance",
                "Which keyword is used to call the parent class constructor from a child class?",
                "this", "parent", "base", "super", "D"));
        defaults.add(new Question(13, "Java", "Inheritance",
                "What type of inheritance is NOT directly supported through classes in Java?",
                "Single inheritance", "Multilevel inheritance", "Hierarchical inheritance", "Multiple inheritance", "D"));
        defaults.add(new Question(14, "Java", "Inheritance",
                "Which class is the ultimate parent class of all classes in Java?",
                "System", "Object", "Main", "Class", "B"));
        defaults.add(new Question(15, "Java", "Inheritance",
                "What happens when a class is declared with the final keyword?",
                "It cannot be inherited", "It cannot have methods", "It cannot have variables", "It becomes abstract", "A"));
        defaults.add(new Question(16, "Java", "Inheritance",
                "Which relationship does inheritance represent in Object-Oriented Programming?",
                "HAS-A relationship", "IS-A relationship", "USES-A relationship", "PART-OF relationship", "B"));
        defaults.add(new Question(17, "Java", "Inheritance",
                "When one class inherits from another class, and a third class inherits from the second, it is called:",
                "Single inheritance", "Hierarchical inheritance", "Multilevel inheritance", "Hybrid inheritance", "C"));
        defaults.add(new Question(18, "Java", "Inheritance",
                "Which keyword is used by a class to inherit an interface in Java?",
                "extends", "implements", "inherits", "interface", "B"));
        defaults.add(new Question(19, "Java", "Inheritance",
                "Which members of a superclass are NOT directly accessible in a subclass?",
                "public members", "protected members", "private members", "static public members", "C"));
        defaults.add(new Question(20, "Java", "Inheritance",
                "Which access modifier allows subclass access even if the subclass is in another package?",
                "private", "default", "protected", "package-private", "C"));

        // JAVA - Polymorphism (10 Questions)
        defaults.add(new Question(21, "Java", "Polymorphism",
                "Method overloading in Java is an example of which type of polymorphism?",
                "Runtime polymorphism", "Compile-time polymorphism", "Dynamic binding", "Multiple inheritance", "B"));
        defaults.add(new Question(22, "Java", "Polymorphism",
                "Method overriding occurs when a subclass defines a method with the same signature as:",
                "Another method in the same class", "A private variable", "A method in its superclass", "A constructor", "C"));
        defaults.add(new Question(23, "Java", "Polymorphism",
                "Which annotation is recommended when overriding a method from a parent class?",
                "@Overload", "@Override", "@Virtual", "@Super", "B"));
        defaults.add(new Question(24, "Java", "Polymorphism",
                "In method overloading, methods in the same class must differ in their:",
                "Return type only", "Access modifier", "Parameter list", "Method name", "C"));
        defaults.add(new Question(25, "Java", "Polymorphism",
                "Which method cannot be overridden in a Java subclass?",
                "Public non-final method", "Protected method", "Static or final method", "Abstract method", "C"));
        defaults.add(new Question(26, "Java", "Polymorphism",
                "Runtime polymorphism in Java is achieved through:",
                "Method overloading", "Method overriding and dynamic method dispatch", "Constructor chaining", "Variable shadowing", "B"));
        defaults.add(new Question(27, "Java", "Polymorphism",
                "What does the word Polymorphism literally mean?",
                "Single form", "Hidden data", "Many forms", "Code copy", "C"));
        defaults.add(new Question(28, "Java", "Polymorphism",
                "Can constructors be overloaded in a Java class?",
                "No, never", "Yes, by changing parameter lists", "Only in abstract classes", "Only if declared static", "B"));
        defaults.add(new Question(29, "Java", "Polymorphism",
                "When a superclass reference points to a subclass object and calls an overridden method, which version runs?",
                "Superclass method", "Subclass method", "Both methods", "Compilation fails", "B"));
        defaults.add(new Question(30, "Java", "Polymorphism",
                "Which operator in Java can be used to check an object type before casting?",
                "typeof", "instanceof", "isClass", "extends", "B"));

        // JAVA - Exception Handling (10 Questions)
        defaults.add(new Question(31, "Java", "Exception Handling",
                "Which block is used to wrap code that might throw an exception?",
                "catch", "try", "finally", "throw", "B"));
        defaults.add(new Question(32, "Java", "Exception Handling",
                "Which block always executes whether an exception occurs or not?",
                "try", "catch", "finally", "throws", "C"));
        defaults.add(new Question(33, "Java", "Exception Handling",
                "Which keyword is used inside a method to explicitly throw an exception object?",
                "throws", "throw", "catch", "raise", "B"));
        defaults.add(new Question(34, "Java", "Exception Handling",
                "Which exception occurs when a program tries to divide an integer by zero?",
                "NullPointerException", "IOException", "ArithmeticException", "ArrayIndexOutOfBoundsException", "C"));
        defaults.add(new Question(35, "Java", "Exception Handling",
                "What is the parent class of all checked and unchecked exceptions in Java?",
                "Exception", "Throwable", "Error", "RuntimeException", "B"));
        defaults.add(new Question(36, "Java", "Exception Handling",
                "Which keyword is used in a method signature to declare that the method may pass an exception to its caller?",
                "throw", "throws", "catch", "try", "B"));
        defaults.add(new Question(37, "Java", "Exception Handling",
                "Which exception is thrown when accessing an array with an invalid index?",
                "NullPointerException", "NumberFormatException", "ArrayIndexOutOfBoundsException", "ClassCastException", "C"));
        defaults.add(new Question(38, "Java", "Exception Handling",
                "Which exception occurs when calling a method on an object reference that is null?",
                "NullPointerException", "ArithmeticException", "IOException", "IllegalStateException", "A"));
        defaults.add(new Question(39, "Java", "Exception Handling",
                "Checked exceptions in Java are checked at:",
                "Runtime only", "Compile time", "System shutdown", "Linking time only", "B"));
        defaults.add(new Question(40, "Java", "Exception Handling",
                "When using multiple catch blocks, which exception type must be caught first?",
                "General Exception class", "Throwable class", "More specific subclass exceptions", "Any random order", "C"));

        // OPERATING SYSTEMS - Process Management (10 Questions)
        defaults.add(new Question(41, "Operating Systems", "Process Management",
                "What is a program in execution called in an Operating System?",
                "Thread", "Process", "File", "Interrupt", "B"));
        defaults.add(new Question(42, "Operating Systems", "Process Management",
                "Which data structure stores complete information about a process?",
                "File Allocation Table", "Page Table", "Process Control Block", "Interrupt Vector", "C"));
        defaults.add(new Question(43, "Operating Systems", "Process Management",
                "What is the state of a process when it is waiting for an I/O operation to complete?",
                "Running", "Ready", "Waiting or Blocked", "Terminated", "C"));
        defaults.add(new Question(44, "Operating Systems", "Process Management",
                "Switching the CPU from one process to another by saving and restoring state is called:",
                "Context Switching", "Paging", "Swapping", "Spooling", "A"));
        defaults.add(new Question(45, "Operating Systems", "Process Management",
                "Which system call is commonly used in UNIX to create a new child process?",
                "exec()", "wait()", "fork()", "exit()", "C"));
        defaults.add(new Question(46, "Operating Systems", "Process Management",
                "What is a lightweight process that shares code and data sections with peer threads?",
                "Kernel", "Thread", "Semaphore", "Daemon", "B"));
        defaults.add(new Question(47, "Operating Systems", "Process Management",
                "Which scheduler selects a process from the ready queue and allocates the CPU to it?",
                "Long-term scheduler", "Short-term scheduler", "Device driver", "Linker", "B"));
        defaults.add(new Question(48, "Operating Systems", "Process Management",
                "A process that has finished execution but still has an entry in the process table is called:",
                "Orphan process", "Zombie process", "Daemon process", "Ready process", "B"));
        defaults.add(new Question(49, "Operating Systems", "Process Management",
                "Which situation occurs when two or more processes wait forever for resources held by each other?",
                "Starvation", "Paging", "Deadlock", "Thrashing", "C"));
        defaults.add(new Question(50, "Operating Systems", "Process Management",
                "Which synchronization tool uses wait() and signal() integer operations to coordinate processes?",
                "Deadlock", "Semaphore", "Page Frame", "Interrupt", "B"));

        // OPERATING SYSTEMS - Memory Management (10 Questions)
        defaults.add(new Question(51, "Operating Systems", "Memory Management",
                "Which memory management scheme divides physical memory into fixed-size blocks called frames?",
                "Segmentation", "Paging", "Compaction", "Overlaying", "B"));
        defaults.add(new Question(52, "Operating Systems", "Memory Management",
                "What happens when a process tries to access a page not currently in main memory?",
                "Segmentation Fault", "Page Fault", "Deadlock", "Thrashing", "B"));
        defaults.add(new Question(53, "Operating Systems", "Memory Management",
                "Which allocation strategy picks the smallest free memory hole that is large enough?",
                "First Fit", "Worst Fit", "Best Fit", "Next Fit", "C"));
        defaults.add(new Question(54, "Operating Systems", "Memory Management",
                "Excessive paging activity that leaves little time for actual execution is known as:",
                "Fragmentation", "Thrashing", "Swapping", "Deadlock", "B"));
        defaults.add(new Question(55, "Operating Systems", "Memory Management",
                "Which hardware component translates virtual addresses into physical addresses?",
                "ALU", "Control Unit", "Memory Management Unit", "Cache Controller", "C"));
        defaults.add(new Question(56, "Operating Systems", "Memory Management",
                "What are fixed-size blocks of logical memory called in paging?",
                "Frames", "Segments", "Pages", "Clusters", "C"));
        defaults.add(new Question(57, "Operating Systems", "Memory Management",
                "Which page replacement algorithm replaces the page that has not been used for the longest time?",
                "FIFO", "LRU", "Optimal", "Random", "B"));
        defaults.add(new Question(58, "Operating Systems", "Memory Management",
                "What is unused memory inside an allocated fixed partition called?",
                "External Fragmentation", "Internal Fragmentation", "Swapping", "Compaction", "B"));
        defaults.add(new Question(59, "Operating Systems", "Memory Management",
                "Which technique allows execution of a process that is not completely in main memory?",
                "Contiguous Allocation", "Virtual Memory", "Static Linking", "Batch Processing", "B"));
        defaults.add(new Question(60, "Operating Systems", "Memory Management",
                "Which memory allocation strategy allocates the first free hole that is large enough?",
                "Best Fit", "Worst Fit", "First Fit", "Random Fit", "C"));

        // OPERATING SYSTEMS - CPU Scheduling (10 Questions)
        defaults.add(new Question(61, "Operating Systems", "CPU Scheduling",
                "Which CPU scheduling algorithm assigns the CPU to the process that arrives first?",
                "SJF", "Round Robin", "FCFS", "Priority Scheduling", "C"));
        defaults.add(new Question(62, "Operating Systems", "CPU Scheduling",
                "Which scheduling algorithm uses a fixed time quantum for each process?",
                "FCFS", "Round Robin", "Shortest Job First", "Multilevel Queue", "B"));
        defaults.add(new Question(63, "Operating Systems", "CPU Scheduling",
                "Which scheduling algorithm gives minimum average waiting time for a given set of processes?",
                "FCFS", "Round Robin", "Shortest Job First", "Priority", "C"));
        defaults.add(new Question(64, "Operating Systems", "CPU Scheduling",
                "What problem can occur in Priority Scheduling when low-priority processes wait indefinitely?",
                "Deadlock", "Starvation", "Thrashing", "Fragmentation", "B"));
        defaults.add(new Question(65, "Operating Systems", "CPU Scheduling",
                "Which technique gradually increases the priority of processes that wait for a long time?",
                "Paging", "Aging", "Spooling", "Compaction", "B"));
        defaults.add(new Question(66, "Operating Systems", "CPU Scheduling",
                "What is the total time from process submission to process completion called?",
                "Waiting Time", "Response Time", "Turnaround Time", "Burst Time", "C"));
        defaults.add(new Question(67, "Operating Systems", "CPU Scheduling",
                "Which scheduling algorithm is non-preemptive by default?",
                "Round Robin", "FCFS", "SRTF", "Preemptive Priority", "B"));
        defaults.add(new Question(68, "Operating Systems", "CPU Scheduling",
                "In FCFS scheduling, when short processes wait behind one very long CPU-bound process, it is called:",
                "Thrashing", "Convoy Effect", "Belady Anomaly", "Priority Inversion", "B"));
        defaults.add(new Question(69, "Operating Systems", "CPU Scheduling",
                "What is the preemptive version of Shortest Job First (SJF) scheduling called?",
                "FCFS", "Round Robin", "Shortest Remaining Time First", "Multilevel Feedback", "C"));
        defaults.add(new Question(70, "Operating Systems", "CPU Scheduling",
                "Which metric measures the number of processes completed per unit of time?",
                "Latency", "Throughput", "Waiting Time", "Context Switch Time", "B"));

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(QUESTIONS_FILE))) {
            for (int i = 0; i < defaults.size(); i++) {
                writer.write(defaults.get(i).toFileLine());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error writing default questions.txt: " + e.getMessage());
        }
    }
}
