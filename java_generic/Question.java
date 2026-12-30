import java.util.ArrayList;
import java.util.List;

/**
 * One question and its answers.
 *
 * The number of answers is variable (2 to the number of questions in the
 * test); it is no longer fixed at five. A question is always padded /
 * truncated to the requested answer count by {@code QuestionPanel} and
 * {@code FileHandler}, so {@code getAnswers()} may contain empty strings
 * for answers that have not been filled in.
 */
public class Question {
    private String text;
    private List<String> answers;

    /** Legacy default: five (empty) answers. */
    public Question() {
        this("", 5);
    }

    public Question(int numAnswers) {
        this("", numAnswers);
    }

    public Question(String text, int numAnswers) {
        this.text = text == null ? "" : text;
        this.answers = new ArrayList<>();
        for (int i = 0; i < Math.max(0, numAnswers); i++) {
            answers.add("");
        }
    }

    public Question(String text, List<String> answers) {
        this.text = text == null ? "" : text;
        this.answers = new ArrayList<>(answers == null ? List.of() : answers);
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text == null ? "" : text;
    }

    public List<String> getAnswers() {
        return answers;
    }

    public void setAnswers(List<String> answers) {
        this.answers = new ArrayList<>(answers == null ? List.of() : answers);
    }

    public int getAnswerCount() {
        return answers.size();
    }

    public String getAnswer(int index) {
        if (index >= 0 && index < answers.size()) {
            return answers.get(index);
        }
        return "";
    }

    public void setAnswer(int index, String answer) {
        if (index >= 0 && index < answers.size()) {
            answers.set(index, answer == null ? "" : answer);
        }
    }

    /** Return a copy padded with empty answers (or truncated) to {@code numAnswers}. */
    public Question resized(int numAnswers) {
        List<String> resized = new ArrayList<>();
        for (int i = 0; i < numAnswers; i++) {
            resized.add(i < answers.size() ? answers.get(i) : "");
        }
        return new Question(text, resized);
    }

    @Override
    public String toString() {
        return text.isEmpty() ? "Untitled Question" : text;
    }
}
