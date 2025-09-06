import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;
public class OnlineExamSystem {

    public static void main(String[] args) {
        // Ensure the UI is created on the Event Dispatch Thread for thread safety
        SwingUtilities.invokeLater(() -> {
            // Create the main application window
            JFrame frame = new JFrame("Online Examination System");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);

            // Use CardLayout to manage different panels
            CardLayout cardLayout = new CardLayout();
            JPanel mainPanel = new JPanel(cardLayout);

            // --- Data Setup ---
            // Create a list of questions for the exam
            List<Question> questions = createQuestions();
            // Store user answers. Initialize with -1 (unanswered).
            int[] userAnswers = new int[questions.size()];
            for (int i = 0; i < userAnswers.length; i++) {
                userAnswers[i] = -1;
            }

            // --- Panel Creation ---
            // ExamPanel is the main component for taking the test
            ExamPanel examPanel = new ExamPanel(questions, userAnswers, () -> {
                // This lambda is executed when the exam is finished
                ResultPanel resultPanel = new ResultPanel(questions, userAnswers);
                mainPanel.add(resultPanel, "RESULTS");
                cardLayout.show(mainPanel, "RESULTS");
            });

            // WelcomePanel is the initial screen with instructions
            WelcomePanel welcomePanel = new WelcomePanel(() -> {
                // This lambda is executed when the "Start Exam" button is clicked
                cardLayout.show(mainPanel, "EXAM");
                examPanel.startExam(); // Start the timer and display the first question
            });

            // Add panels to the main container
            mainPanel.add(welcomePanel, "WELCOME");
            mainPanel.add(examPanel, "EXAM");

            // Add the main panel to the frame and make it visible
            frame.add(mainPanel);
            frame.setLocationRelativeTo(null); // Center the window
            frame.setVisible(true);
        });
    }

    /**
     * Helper method to create a sample list of questions.
     * In a real application, this would load from a file or database.
     * @return A list of Question objects.
     */
    private static List<Question> createQuestions() {
        List<Question> questions = new ArrayList<>();
        questions.add(new Question(
                "1. What is the main principle of Object-Oriented Programming?",
                new String[]{"Procedural Programming", "Encapsulation", "Functional Programming", "Scripting"},
                1 // Correct answer index is 1 (Encapsulation)
        ));
        questions.add(new Question(
                "2. Which keyword is used to define a constant in Java?",
                new String[]{"const", "static", "final", "let"},
                2 // Correct answer index is 2 (final)
        ));
        questions.add(new Question(
                "3. Which of these is NOT a Java primitive type?",
                new String[]{"int", "char", "String", "float"},
                2 // Correct answer index is 2 (String)
        ));
        questions.add(new Question(
                "4. What does the 'static' keyword mean in Java?",
                new String[]{"The method can be changed", "The method belongs to an instance", "The method can only be called once", "The method belongs to the class, not an instance"},
                3 // Correct answer index is 3
        ));
        questions.add(new Question(
                "5. What is the purpose of the 'super' keyword?",
                new String[]{"To call the superclass constructor", "To define a super-fast method", "To create a new thread", "To exit the program"},
                0 // Correct answer index is 0
        ));
        return questions;
    }
}

/**
 * Represents a single question with its text, options, and the correct answer.
 * This is a simple data-holding class (a model).
 */
class Question {
    String questionText;
    String[] options;
    int correctAnswerIndex;

    public Question(String questionText, String[] options, int correctAnswerIndex) {
        this.questionText = questionText;
        this.options = options;
        this.correctAnswerIndex = correctAnswerIndex;
    }
}

/**
 * The panel that displays the welcome message and instructions.
 */
class WelcomePanel extends JPanel {
    public WelcomePanel(Runnable onStart) {
        setLayout(new BorderLayout(20, 20));
        setBorder(BorderFactory.createEmptyBorder(50, 50, 50, 50));

        JLabel titleLabel = new JLabel("Welcome to the Online Exam", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        add(titleLabel, BorderLayout.NORTH);

        JTextArea instructions = new JTextArea();
        instructions.setText(
            "Instructions:\n\n" +
            "1. This is a multiple-choice question exam.\n" +
            "2. You will have 60 seconds to complete 5 questions.\n" +
            "3. You can navigate between questions using the 'Previous' and 'Next' buttons.\n" +
            "4. Your selected answer for each question will be saved automatically.\n" +
            "5. The exam will automatically submit when the timer runs out.\n" +
            "6. Click 'Start Exam' to begin.\n\n" +
            "Good Luck!"
        );
        instructions.setFont(new Font("Arial", Font.PLAIN, 16));
        instructions.setWrapStyleWord(true);
        instructions.setLineWrap(true);
        instructions.setEditable(false);
        instructions.setFocusable(false);
        instructions.setBackground(getBackground());
        add(instructions, BorderLayout.CENTER);

        JButton startButton = new JButton("Start Exam");
        startButton.setFont(new Font("Arial", Font.BOLD, 20));
        startButton.addActionListener(e -> onStart.run());
        
        JPanel buttonPanel = new JPanel(); // To center the button
        buttonPanel.add(startButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }
}

/**
 * The main panel for conducting the exam. It displays questions,
 * handles user input, and manages the countdown timer.
 */
class ExamPanel extends JPanel {
    private List<Question> questions;
    private int[] userAnswers;
    private int currentQuestionIndex = 0;
    private Runnable onFinish;
    private Thread timerThread;
    private volatile boolean timeUp = false; // volatile to ensure visibility across threads

    private JLabel questionLabel;
    private JLabel timerLabel;
    private ButtonGroup optionsGroup;
    private List<JRadioButton> optionButtons;
    private JButton submitButton; // Declare submitButton at class level

    public ExamPanel(List<Question> questions, int[] userAnswers, Runnable onFinish) {
        this.questions = questions;
        this.userAnswers = userAnswers;
        this.onFinish = onFinish;
        
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // --- Top Panel for Timer and Title ---
        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel titleLabel = new JLabel("Java Quiz", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));
        timerLabel = new JLabel("Time Left: 01:00", SwingConstants.RIGHT);
        timerLabel.setFont(new Font("Arial", Font.BOLD, 16));
        topPanel.add(titleLabel, BorderLayout.CENTER);
        topPanel.add(timerLabel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // --- Center Panel for Questions and Options ---
        JPanel questionPanel = new JPanel(new BorderLayout(10, 10));
        questionLabel = new JLabel();
        questionLabel.setFont(new Font("Arial", Font.BOLD, 18));
        questionPanel.add(questionLabel, BorderLayout.NORTH);

        JPanel optionsPanel = new JPanel();
        optionsPanel.setLayout(new BoxLayout(optionsPanel, BoxLayout.Y_AXIS));
        optionsGroup = new ButtonGroup();
        optionButtons = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            JRadioButton button = new JRadioButton();
            button.setFont(new Font("Arial", Font.PLAIN, 16));
            optionButtons.add(button);
            optionsGroup.add(button);
            optionsPanel.add(button);
        }
        questionPanel.add(optionsPanel, BorderLayout.CENTER);
        add(questionPanel, BorderLayout.CENTER);

        // --- Bottom Panel for Navigation ---
        JPanel navPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        JButton prevButton = new JButton("Previous");
        JButton nextButton = new JButton("Next");
        submitButton = new JButton("Submit"); // Initialize class-level button

        navPanel.add(prevButton);
        navPanel.add(nextButton);
        navPanel.add(submitButton);
        add(navPanel, BorderLayout.SOUTH);

        // --- Action Listeners ---
        prevButton.addActionListener(e -> navigate(-1));
        nextButton.addActionListener(e -> navigate(1));
        submitButton.addActionListener(e -> finishExam());

        // Add action listeners to radio buttons to save the answer when one is selected
        for (int i = 0; i < optionButtons.size(); i++) {
            int answerIndex = i;
            optionButtons.get(i).addActionListener(e -> saveAnswer(answerIndex));
        }
    }

    /**
     * Starts the exam by displaying the first question and starting the timer thread.
     */
    public void startExam() {
        displayQuestion();
        startTimer();
    }

    /**
     * Displays the current question and its options.
     */
    private void displayQuestion() {
        Question q = questions.get(currentQuestionIndex);
        questionLabel.setText(q.questionText);
        
        // Clear previous selection before setting new options
        optionsGroup.clearSelection();

        for (int i = 0; i < q.options.length; i++) {
            optionButtons.get(i).setText(q.options[i]);
            optionButtons.get(i).setVisible(true);
            // Re-select the user's previous answer if it exists
            if (userAnswers[currentQuestionIndex] == i) {
                optionButtons.get(i).setSelected(true);
            }
        }
         // Hide unused radio buttons if a question has fewer than 4 options
        for (int i = q.options.length; i < 4; i++) {
            optionButtons.get(i).setVisible(false);
        }
    }

    /**
     * Saves the user's selected answer for the current question.
     */
    private void saveAnswer(int answerIndex) {
        userAnswers[currentQuestionIndex] = answerIndex;
    }

    /**
     * Navigates to the next or previous question.
     * @param direction -1 for previous, 1 for next.
     */
    private void navigate(int direction) {
        int newIndex = currentQuestionIndex + direction;
        if (newIndex >= 0 && newIndex < questions.size()) {
            currentQuestionIndex = newIndex;
            displayQuestion();
        }
    }

    /**
     * Initializes and starts the background timer thread.
     */
    private void startTimer() {
        // The TimerThread class implements the Runnable interface.
        // This is the core of the multithreading concept.
        timerThread = new Thread(new TimerThread());
        timerThread.start(); // This calls the run() method in a new thread
    }

    /**
     * Stops the timer and transitions to the results panel.
     */
    private void finishExam() {
        timeUp = true; // Signal the timer thread to stop
        if (timerThread != null) {
            timerThread.interrupt(); // Interrupt the thread if it's sleeping
        }
        onFinish.run(); // Execute the callback to switch to the result panel
    }

    /**
     * Inner class to handle the countdown logic in a separate thread.
     * This prevents the UI from freezing while the timer is running.
     */
    private class TimerThread implements Runnable {
        @Override
        public void run() {
            try {
                int totalSeconds = 60; // 1 minute timer
                while (totalSeconds >= 0 && !timeUp) {
                    int minutes = totalSeconds / 60;
                    int seconds = totalSeconds % 60;
                    
                    // Update the UI from the worker thread using SwingUtilities.invokeLater
                    // This is crucial for thread safety in Swing.
                    final String timeString = String.format("Time Left: %02d:%02d", minutes, seconds);
                    SwingUtilities.invokeLater(() -> timerLabel.setText(timeString));

                    Thread.sleep(1000); // Sleep for 1 second
                    totalSeconds--;
                }
                
                // If the loop finished because time ran out, submit the exam
                if (!timeUp) {
                    SwingUtilities.invokeLater(() -> {
                        JOptionPane.showMessageDialog(ExamPanel.this, "Time is up! The exam will now be submitted.");
                        submitButton.doClick(); // Programmatically click the submit button
                    });
                }
            } catch (InterruptedException e) {
                // This exception is thrown if the thread is interrupted, e.g., by finishExam()
                Thread.currentThread().interrupt(); // Restore the interrupted status
                System.out.println("Timer was interrupted.");
            }
        }
    }
}

/**
 * The panel that displays the final results after the exam is completed.
 */
class ResultPanel extends JPanel {
    public ResultPanel(List<Question> questions, int[] userAnswers) {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        // --- Calculate Score ---
        int correctAnswers = 0;
        for (int i = 0; i < questions.size(); i++) {
            if (userAnswers[i] == questions.get(i).correctAnswerIndex) {
                correctAnswers++;
            }
        }

        // --- Top Panel for Score Summary ---
        JLabel titleLabel = new JLabel("Exam Results", SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 32));
        add(titleLabel, BorderLayout.NORTH);

        JLabel scoreLabel = new JLabel(String.format("Your Score: %d out of %d", correctAnswers, questions.size()), SwingConstants.CENTER);
        scoreLabel.setFont(new Font("Arial", Font.BOLD, 24));
        add(scoreLabel, BorderLayout.CENTER);

        // --- Detailed Results Area ---
        JTextArea resultsArea = new JTextArea();
        resultsArea.setEditable(false);
        resultsArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        
        StringBuilder sb = new StringBuilder();
        sb.append("--- Detailed Report ---\n\n");

        for (int i = 0; i < questions.size(); i++) {
            Question q = questions.get(i);
            int userAnswerIndex = userAnswers[i];
            String userAnswerText;
            
            if (userAnswerIndex == -1) {
                userAnswerText = "Not Attempted";
            } else {
                userAnswerText = q.options[userAnswerIndex];
            }
            
            String correctAnswerText = q.options[q.correctAnswerIndex];
            
            sb.append(String.format("Q%d: %s\n", i + 1, q.questionText));
            sb.append(String.format("  Your Answer: %s\n", userAnswerText));
            sb.append(String.format("  Correct Answer: %s\n", correctAnswerText));
            
            // Highlight correct/incorrect/unattempted answers
            if (userAnswerIndex == q.correctAnswerIndex) {
                sb.append("  Result: Correct\n");
            } else if (userAnswerIndex == -1) {
                sb.append("  Result: *** UNATTEMPTED ***\n");
            } else {
                sb.append("  Result: Incorrect\n");
            }
            sb.append("\n-------------------------------------------------\n\n");
        }
        
        resultsArea.setText(sb.toString());
        resultsArea.setCaretPosition(0); // Scroll to the top

        JScrollPane scrollPane = new JScrollPane(resultsArea);
        scrollPane.setPreferredSize(new Dimension(700, 400));
        
        // Add scroll pane to a panel to manage layout
        JPanel resultsContainer = new JPanel(new BorderLayout());
        resultsContainer.add(scrollPane, BorderLayout.CENTER);
        
        // Add some padding
        JPanel mainContentPanel = new JPanel(new BorderLayout());
        mainContentPanel.add(scoreLabel, BorderLayout.NORTH);
        mainContentPanel.add(resultsContainer, BorderLayout.CENTER);
        
        add(mainContentPanel, BorderLayout.CENTER);
    }
}
