import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Saving / loading questions and writing shuffled versions.
 *
 * Counts are variable: {@code 4 <= questions <= 10},
 * {@code 2 <= answers <= questions}, and {@code 1 <= versions <= answers}.
 * The saved format is:
 *
 * <pre>
 * Title
 * QUESTIONS: n ANSWERS: m VERSIONS: v
 * &lt;blank&gt;
 * question text
 * answer 1
 * ... (m answers)
 * &lt;blank&gt;
 * ...
 * </pre>
 *
 * Files in the old format (title, then five blocks of one question
 * line and five answer lines separated by blank lines, with no
 * header) are still loaded, as 5 questions x 5 answers.
 */
public class FileHandler {

    private static final Pattern HEADER =
        Pattern.compile("^QUESTIONS:\\s*(\\d+)\\s+ANSWERS:\\s*(\\d+)"
                + "(?:\\s+VERSIONS:\\s*(\\d+))?\\s*$");

    public static void saveQuestionsToFile(List<Question> questions, String title,
                                           int numQuestions, int numAnswers, int numVersions,
                                           File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write(title == null ? "" : title);
            writer.newLine();
            writer.write("QUESTIONS: " + numQuestions + " ANSWERS: " + numAnswers
                    + " VERSIONS: " + numVersions);
            writer.newLine();
            writer.newLine();

            for (int i = 0; i < numQuestions; i++) {
                Question question = i < questions.size()
                        ? questions.get(i).resized(numAnswers)
                        : new Question(numAnswers);
                writer.write(question.getText());
                writer.newLine();
                for (String answer : question.getAnswers()) {
                    writer.write(answer);
                    writer.newLine();
                }
                writer.newLine(); // Empty line between questions
            }
        }
    }

    /** Signature without an explicit version count. */
    public static void saveQuestionsToFile(List<Question> questions, String title,
                                           int numQuestions, int numAnswers,
                                           File file) throws IOException {
        // Versions are limited to the number of answers.
        saveQuestionsToFile(questions, title, numQuestions, numAnswers,
                Math.max(1, Math.min(numAnswers, numQuestions)), file);
    }

    /** Legacy signature: derive counts from the questions themselves. */
    public static void saveQuestionsToFile(List<Question> questions, String title,
                                           File file) throws IOException {
        int numQuestions = questions.size();
        int numAnswers = questions.isEmpty() ? 5
                : questions.get(0).getAnswerCount();
        saveQuestionsToFile(questions, title, numQuestions, numAnswers, file);
    }

    public static MCQData loadQuestionsFromFile(File file) throws IOException {
        List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);

        int lineIndex = 0;
        while (lineIndex < lines.size() && lines.get(lineIndex).trim().isEmpty()) {
            lineIndex++;
        }
        String title = lineIndex < lines.size() ? lines.get(lineIndex).trim() : "";
        if (lineIndex < lines.size()) {
            lineIndex++;
        }

        // Optional header: "QUESTIONS: n ANSWERS: m [VERSIONS: v]"
        int numQuestions = 5;
        int numAnswers = 5;
        int numVersions = 5;
        if (lineIndex < lines.size()) {
            Matcher matcher = HEADER.matcher(lines.get(lineIndex).trim());
            if (matcher.matches()) {
                numQuestions = Integer.parseInt(matcher.group(1));
                numAnswers = Integer.parseInt(matcher.group(2));
                // Files saved before versions were stored use the
                // maximum allowed number of versions.
                numVersions = matcher.group(3) == null ? numAnswers
                        : Integer.parseInt(matcher.group(3));
                lineIndex++;
            }
        }
        while (lineIndex < lines.size() && lines.get(lineIndex).trim().isEmpty()) {
            lineIndex++;
        }

        List<Question> questions = new ArrayList<>();
        while (lineIndex < lines.size() && questions.size() < numQuestions) {
            // Skip the blank separator left after the previous block
            // (the answer loop stops as soon as numAnswers are read,
            // without consuming the following blank line).
            while (lineIndex < lines.size() && lines.get(lineIndex).trim().isEmpty()) {
                lineIndex++;
            }
            if (lineIndex >= lines.size()) break;
            String questionText = lines.get(lineIndex).trim();
            lineIndex++;

            List<String> answers = new ArrayList<>();
            // Read up to numAnswers answers; a blank line ends the block.
            while (lineIndex < lines.size() && answers.size() < numAnswers) {
                String line = lines.get(lineIndex);
                if (line.trim().isEmpty()) {
                    lineIndex++;
                    break;
                }
                answers.add(line.trim());
                lineIndex++;
            }
            while (answers.size() < numAnswers) {
                answers.add("");
            }
            questions.add(new Question(questionText, answers));
        }
        while (questions.size() < numQuestions) {
            questions.add(new Question(numAnswers));
        }

        // In a legacy file the counts above are the defaults (5x5);
        // if the file actually contained more blocks they are still
        // honoured only up to the default, as before.
        return new MCQData(title, questions, numQuestions, numAnswers, numVersions);
    }

    public static void writeShuffledVersions(List<Question> questions, String title,
                                             File outputDir, boolean htmlFormat,
                                             int numVersions) throws IOException {
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }
        int numQuestions = questions.size();
        int numAnswers = questions.isEmpty() ? 0
                : questions.get(0).getAnswerCount();
        // Versions are limited to the number of answers.
        numVersions = Math.max(0, Math.min(numVersions, numAnswers));

        for (int version = 0; version < numVersions; version++) {
            String extension = htmlFormat ? ".html" : ".txt";
            File outputFile = new File(outputDir, "version" + (version + 1) + extension);
            if (htmlFormat) {
                writeHTMLVersion(questions, title, version, numQuestions, numAnswers, outputFile);
            } else {
                writeASCIIVersion(questions, title, version, numQuestions, numAnswers, outputFile);
            }
        }
    }

    /** Legacy signature: produce one version per answer. */
    public static void writeShuffledVersions(List<Question> questions, String title,
                                             File outputDir, boolean htmlFormat) throws IOException {
        int numAnswers = questions.isEmpty() ? 0
                : questions.get(0).getAnswerCount();
        writeShuffledVersions(questions, title, outputDir, htmlFormat, numAnswers);
    }

    private static void writeASCIIVersion(List<Question> questions, String title,
                                          int version, int numQuestions, int numAnswers,
                                          File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write(title == null ? "" : title);
            writer.newLine();

            for (int position = 0; position < numQuestions; position++) {
                int originalQuestion = LatinSquare.getShuffledIndex(position, version, numQuestions);
                Question question = originalQuestion < questions.size()
                        ? questions.get(originalQuestion) : new Question(numAnswers);

                writer.newLine();
                writer.write((position + 1) + ". " + question.getText());
                writer.newLine();

                for (int answerPosition = 0; answerPosition < numAnswers; answerPosition++) {
                    int originalAnswer = LatinSquare.getAnswerShuffledIndex(
                            answerPosition, version, numAnswers, numQuestions);
                    writer.write("- " + question.getAnswer(originalAnswer));
                    writer.newLine();
                }
            }
        }
    }

    private static void writeHTMLVersion(List<Question> questions, String title,
                                         int version, int numQuestions, int numAnswers,
                                         File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("<!DOCTYPE html>");
            writer.newLine();
            writer.write("<html>");
            writer.newLine();
            writer.write("<head>");
            writer.newLine();
            writer.write("<title>" + escapeHTML(title) + "</title>");
            writer.newLine();
            writer.write("</head>");
            writer.newLine();
            writer.write("<body>");
            writer.newLine();
            writer.write("<h1>" + escapeHTML(title) + "</h1>");
            writer.newLine();

            for (int position = 0; position < numQuestions; position++) {
                int originalQuestion = LatinSquare.getShuffledIndex(position, version, numQuestions);
                Question question = originalQuestion < questions.size()
                        ? questions.get(originalQuestion) : new Question(numAnswers);

                writer.write("<h3><br>" + escapeHTML(question.getText()) + "</h3>");
                writer.newLine();
                writer.write("<table>");
                writer.newLine();

                for (int answerPosition = 0; answerPosition < numAnswers; answerPosition++) {
                    int originalAnswer = LatinSquare.getAnswerShuffledIndex(
                            answerPosition, version, numAnswers, numQuestions);
                    writer.write("<tr>");
                    writer.write("<td>&#x25A1;</td>");
                    writer.write("<td>" + escapeHTML(question.getAnswer(originalAnswer)) + "</td>");
                    writer.write("</tr>");
                    writer.newLine();
                }

                writer.write("</table>");
                writer.newLine();
            }

            writer.write("</body>");
            writer.newLine();
            writer.write("</html>");
        }
    }

    private static String escapeHTML(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&apos;");
    }

    public static class MCQData {
        public final String title;
        public final List<Question> questions;
        public final int numQuestions;
        public final int numAnswers;
        public final int numVersions;

        public MCQData(String title, List<Question> questions) {
            this(title, questions,
                 questions == null ? 5 : questions.size(),
                 questions == null || questions.isEmpty() ? 5
                         : questions.get(0).getAnswerCount(),
                 questions == null || questions.isEmpty() ? 5
                         : questions.get(0).getAnswerCount());
        }

        public MCQData(String title, List<Question> questions,
                       int numQuestions, int numAnswers) {
            this(title, questions, numQuestions, numAnswers, numAnswers);
        }

        public MCQData(String title, List<Question> questions,
                       int numQuestions, int numAnswers, int numVersions) {
            this.title = title == null ? "" : title;
            this.questions = questions == null ? List.of() : questions;
            this.numQuestions = numQuestions;
            this.numAnswers = numAnswers;
            this.numVersions = numVersions;
        }
    }
}
