import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class MCQManager extends JFrame {
    public static final int MIN_QUESTIONS = 4;
    public static final int MAX_QUESTIONS = 10;
    public static final int MIN_ANSWERS = 2;
    public static final int MIN_VERSIONS = 1;

    private JTextField titleField;
    private JComboBox<Integer> questionCountCombo;
    private JComboBox<Integer> answerCountCombo;
    private JComboBox<Integer> versionCountCombo;
    private JTabbedPane questionTabs;
    private List<QuestionPanel> questionPanels;
    private JTextArea previewArea;

    private int numQuestions = 5;
    private int numAnswers = 5;
    private int numVersions = 5;
    private boolean rebuilding = false;

    public MCQManager() {
        setTitle("MCQ Manager - Multiple Choice Question Generator");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        questionPanels = new ArrayList<>();

        createUI();
        rebuildQuestionTabs(collectQuestions());

        setSize(1000, 700);
        setLocationRelativeTo(null);
    }

    private void createUI() {
        // Top panel: title + selectable counts.
        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel titlePanel = new JPanel(new BorderLayout(5, 5));
        titlePanel.add(new JLabel("Test Title:"), BorderLayout.WEST);
        titleField = new JTextField();
        titleField.setFont(new Font("Arial", Font.BOLD, 14));
        titlePanel.add(titleField, BorderLayout.CENTER);

        questionCountCombo = new JComboBox<>();
        for (int n = MIN_QUESTIONS; n <= MAX_QUESTIONS; n++) {
            questionCountCombo.addItem(n);
        }
        questionCountCombo.setSelectedItem(numQuestions);
        questionCountCombo.addActionListener(e -> {
            if (!rebuilding && questionCountCombo.getSelectedItem() != null) {
                setQuestionCount((Integer) questionCountCombo.getSelectedItem());
            }
        });

        answerCountCombo = new JComboBox<>();
        refreshAnswerCountCombo();
        answerCountCombo.addActionListener(e -> {
            if (!rebuilding && answerCountCombo.getSelectedItem() != null) {
                setAnswerCount((Integer) answerCountCombo.getSelectedItem());
            }
        });

        versionCountCombo = new JComboBox<>();
        refreshVersionCountCombo();
        versionCountCombo.addActionListener(e -> {
            if (!rebuilding && versionCountCombo.getSelectedItem() != null) {
                setVersionCount((Integer) versionCountCombo.getSelectedItem());
            }
        });

        JPanel countsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 5));
        countsPanel.add(new JLabel("Questions:"));
        countsPanel.add(questionCountCombo);
        countsPanel.add(new JLabel("Answers per question:"));
        countsPanel.add(answerCountCombo);
        countsPanel.add(new JLabel("Versions:"));
        countsPanel.add(versionCountCombo);

        topPanel.add(titlePanel, BorderLayout.NORTH);
        topPanel.add(countsPanel, BorderLayout.SOUTH);
        add(topPanel, BorderLayout.NORTH);

        // Center panel with question tabs (built by rebuildQuestionTabs).
        questionTabs = new JTabbedPane();
        add(questionTabs, BorderLayout.CENTER);

        // Bottom panel with buttons and preview
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));

        JButton saveButton = new JButton("Save Questions");
        saveButton.addActionListener(e -> saveQuestions());

        JButton loadButton = new JButton("Load Questions");
        loadButton.addActionListener(e -> loadQuestions());

        JButton generateASCIIButton = new JButton("Generate ASCII Versions");
        generateASCIIButton.addActionListener(e -> generateVersions(false));

        JButton generateHTMLButton = new JButton("Generate HTML Versions");
        generateHTMLButton.addActionListener(e -> generateVersions(true));

        JButton previewButton = new JButton("Preview Shuffle");
        previewButton.addActionListener(e -> showPreview());

        JButton clearButton = new JButton("Clear All");
        clearButton.addActionListener(e -> clearAll());

        buttonPanel.add(saveButton);
        buttonPanel.add(loadButton);
        buttonPanel.add(generateASCIIButton);
        buttonPanel.add(generateHTMLButton);
        buttonPanel.add(previewButton);
        buttonPanel.add(clearButton);

        bottomPanel.add(buttonPanel, BorderLayout.NORTH);

        previewArea = new JTextArea(10, 40);
        previewArea.setEditable(false);
        previewArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane previewScroll = new JScrollPane(previewArea);
        previewScroll.setBorder(BorderFactory.createTitledBorder("Preview"));
        bottomPanel.add(previewScroll, BorderLayout.CENTER);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    /** Allowed answer counts are 2..numQuestions. */
    private void refreshAnswerCountCombo() {
        int selected = numAnswers;
        answerCountCombo.removeAllItems();
        for (int m = MIN_ANSWERS; m <= numQuestions; m++) {
            answerCountCombo.addItem(m);
        }
        numAnswers = Math.max(MIN_ANSWERS, Math.min(selected, numQuestions));
        answerCountCombo.setSelectedItem(numAnswers);
    }

    /** Allowed version counts are 1..numAnswers. */
    private void refreshVersionCountCombo() {
        int selected = numVersions;
        versionCountCombo.removeAllItems();
        for (int v = MIN_VERSIONS; v <= numAnswers; v++) {
            versionCountCombo.addItem(v);
        }
        numVersions = Math.max(MIN_VERSIONS, Math.min(selected, numAnswers));
        versionCountCombo.setSelectedItem(numVersions);
    }

    private void setQuestionCount(int n) {
        if (n == numQuestions) return;
        numQuestions = Math.max(MIN_QUESTIONS, Math.min(n, MAX_QUESTIONS));
        // Answers must stay <= the new question count, and versions
        // must stay <= the (possibly clamped) answer count.
        rebuilding = true;
        try {
            questionCountCombo.setSelectedItem(numQuestions);
            refreshAnswerCountCombo();
            refreshVersionCountCombo();
        } finally {
            rebuilding = false;
        }
        rebuildQuestionTabs(collectQuestions());
    }

    private void setAnswerCount(int m) {
        if (m == numAnswers) return;
        numAnswers = Math.max(MIN_ANSWERS, Math.min(m, numQuestions));
        // Versions must stay <= the new answer count.
        rebuilding = true;
        try {
            answerCountCombo.setSelectedItem(numAnswers);
            refreshVersionCountCombo();
        } finally {
            rebuilding = false;
        }
        rebuildQuestionTabs(collectQuestions());
    }

    private void setVersionCount(int v) {
        if (v == numVersions) return;
        numVersions = Math.max(MIN_VERSIONS, Math.min(v, numAnswers));
        rebuilding = true;
        try {
            versionCountCombo.setSelectedItem(numVersions);
        } finally {
            rebuilding = false;
        }
    }

    /**
     * (Re)build the tabs for the current counts, preserving the
     * given questions (truncated / padded as needed) where possible.
     */
    private void rebuildQuestionTabs(List<Question> preserve) {
        rebuilding = true;
        try {
            questionTabs.removeAll();
            questionPanels.clear();
            for (int i = 0; i < numQuestions; i++) {
                QuestionPanel panel = new QuestionPanel(i + 1, numAnswers);
                if (preserve != null && i < preserve.size()
                        && preserve.get(i) != null) {
                    panel.setQuestion(preserve.get(i).resized(numAnswers));
                }
                questionPanels.add(panel);
                questionTabs.addTab("Question " + (i + 1), panel);
            }
        } finally {
            rebuilding = false;
        }
    }

    private List<Question> collectQuestions() {
        List<Question> questions = new ArrayList<>();
        for (QuestionPanel panel : questionPanels) {
            questions.add(panel.getQuestion());
        }
        return questions;
    }

    private void saveQuestions() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Questions");

        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            if (!file.getName().toLowerCase().endsWith(".txt")) {
                file = new File(file.getAbsolutePath() + ".txt");
            }

            try {
                FileHandler.saveQuestionsToFile(
                        collectQuestions(), titleField.getText(),
                        numQuestions, numAnswers, numVersions, file);
                JOptionPane.showMessageDialog(this, "Questions saved successfully!",
                                            "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error saving file: " + ex.getMessage(),
                                            "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void loadQuestions() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Load Questions");

        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();

            try {
                FileHandler.MCQData data = FileHandler.loadQuestionsFromFile(file);
                titleField.setText(data.title);

                numQuestions = Math.max(MIN_QUESTIONS,
                        Math.min(data.numQuestions, MAX_QUESTIONS));
                numAnswers = Math.max(MIN_ANSWERS,
                        Math.min(data.numAnswers, numQuestions));
                numVersions = Math.max(MIN_VERSIONS,
                        Math.min(data.numVersions, numAnswers));
                rebuilding = true;
                try {
                    questionCountCombo.setSelectedItem(numQuestions);
                    refreshAnswerCountCombo();
                    refreshVersionCountCombo();
                } finally {
                    rebuilding = false;
                }
                rebuildQuestionTabs(data.questions);

                JOptionPane.showMessageDialog(this, "Questions loaded successfully!",
                                            "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error loading file: " + ex.getMessage(),
                                            "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void generateVersions(boolean htmlFormat) {
        JFileChooser dirChooser = new JFileChooser();
        dirChooser.setDialogTitle("Select Output Directory");
        dirChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

        if (dirChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File outputDir = dirChooser.getSelectedFile();

            try {
                FileHandler.writeShuffledVersions(collectQuestions(), titleField.getText(),
                                                 outputDir, htmlFormat, numVersions);

                String format = htmlFormat ? "HTML" : "ASCII";
                JOptionPane.showMessageDialog(this,
                    format + " versions generated successfully in:\n" + outputDir.getAbsolutePath(),
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Error generating versions: " + ex.getMessage(),
                                            "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showPreview() {
        StringBuilder preview = new StringBuilder();
        List<Question> questions = collectQuestions();

        preview.append("Title: ").append(titleField.getText()).append("\n");
        preview.append("=".repeat(50)).append("\n\n");

        for (int version = 0; version < numVersions; version++) {
            preview.append("VERSION ").append(version + 1).append("\n");
            preview.append("-".repeat(50)).append("\n");

            for (int position = 0; position < numQuestions; position++) {
                int originalQuestion = LatinSquare.getShuffledIndex(
                        position, version, numQuestions);
                Question question = originalQuestion < questions.size()
                        ? questions.get(originalQuestion) : new Question(numAnswers);

                preview.append("\nQ").append(position + 1).append(": ")
                       .append(question.getText()).append("\n");

                for (int answerPosition = 0; answerPosition < numAnswers; answerPosition++) {
                    int originalAnswer = LatinSquare.getAnswerShuffledIndex(
                            answerPosition, version, numAnswers, numQuestions);
                    preview.append("  ").append((char) ('a' + answerPosition)).append(") ")
                           .append(question.getAnswer(originalAnswer)).append("\n");
                }
            }

            preview.append("\n");
        }

        previewArea.setText(preview.toString());
    }

    private void clearAll() {
        int confirm = JOptionPane.showConfirmDialog(this,
            "Are you sure you want to clear all questions?",
            "Clear All", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {
            titleField.setText("");
            for (QuestionPanel panel : questionPanels) {
                panel.clear();
            }
            previewArea.setText("");
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                e.printStackTrace();
            }

            new MCQManager().setVisible(true);
        });
    }
}

class QuestionPanel extends JPanel {
    private JTextArea questionArea;
    private List<JTextArea> answerAreas;
    private int questionNumber;
    private int numAnswers;

    public QuestionPanel(int questionNumber, int numAnswers) {
        this.questionNumber = questionNumber;
        this.numAnswers = numAnswers;
        this.answerAreas = new ArrayList<>();

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // Question text area
        JPanel questionPanel = new JPanel(new BorderLayout(5, 5));
        questionPanel.setBorder(BorderFactory.createTitledBorder("Question " + questionNumber));

        questionArea = new JTextArea(3, 50);
        questionArea.setLineWrap(true);
        questionArea.setWrapStyleWord(true);
        questionArea.setFont(new Font("Arial", Font.PLAIN, 14));
        JScrollPane questionScroll = new JScrollPane(questionArea);

        questionPanel.add(questionScroll, BorderLayout.CENTER);
        add(questionPanel, BorderLayout.NORTH);

        // Answers panel: one row per answer.
        JPanel answersPanel = new JPanel(new GridLayout(numAnswers, 1, 5, 5));
        answersPanel.setBorder(BorderFactory.createTitledBorder("Answers"));

        for (int i = 0; i < numAnswers; i++) {
            JPanel answerRow = new JPanel(new BorderLayout(5, 5));
            JLabel answerLabel = new JLabel(String.valueOf((char) ('A' + i)) + ":");
            answerLabel.setPreferredSize(new Dimension(30, 25));

            JTextArea answerArea = new JTextArea(2, 50);
            answerArea.setLineWrap(true);
            answerArea.setWrapStyleWord(true);
            answerArea.setFont(new Font("Arial", Font.PLAIN, 13));
            answerAreas.add(answerArea);

            JScrollPane answerScroll = new JScrollPane(answerArea);
            answerRow.add(answerLabel, BorderLayout.WEST);
            answerRow.add(answerScroll, BorderLayout.CENTER);

            answersPanel.add(answerRow);
        }

        add(answersPanel, BorderLayout.CENTER);
    }

    public int getNumAnswers() {
        return numAnswers;
    }

    public Question getQuestion() {
        List<String> answers = new ArrayList<>();
        for (JTextArea answerArea : answerAreas) {
            answers.add(answerArea.getText().trim());
        }
        return new Question(questionArea.getText().trim(), answers);
    }

    public void setQuestion(Question question) {
        questionArea.setText(question.getText());

        List<String> answers = question.getAnswers();
        for (int i = 0; i < numAnswers; i++) {
            answerAreas.get(i).setText(i < answers.size() ? answers.get(i) : "");
        }
    }

    public void clear() {
        questionArea.setText("");
        for (JTextArea answerArea : answerAreas) {
            answerArea.setText("");
        }
    }
}
