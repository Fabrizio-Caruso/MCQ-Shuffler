import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Latin squares used to shuffle questions and answers.
 *
 * <p>For a size {@code n} the square is {@code n x n}. <b>Rows are
 * versions</b> and <b>columns are output positions</b>:
 * {@code square[version][position]} is the original index placed at
 * {@code position} in {@code version}. This orientation is essential:
 * the squares supplied for 6..10 are deranged by <i>row</i> (row 0 is
 * the identity, every other row has no fixed point), whereas their
 * columns are not derangements. The previous 5x5 code used the
 * transpose ({@code square[position][version]}), which only happened
 * to be deranged for 5x5.</p>
 *
 * <p>Guarantees for every {@code n} in 4..10 (and for the generated
 * 2..3 squares):</p>
 * <ul>
 *   <li>Each row is a permutation of {@code 0..n-1}, so every version
 *       contains every question / answer exactly once.</li>
 *   <li>Each column is a permutation, so any two distinct versions
 *       differ at <i>every</i> position.</li>
 *   <li>Row 0 is the identity (the original order); every other row
 *       is a derangement, so in versions 1..n-1 no question and no
 *       answer is in the same position as in the original.</li>
 * </ul>
 *
 * <p>The number of versions is limited to the number of answers
 * {@code m}, so version {@code v} can always use row {@code v} of
 * the {@code m x m} answer square directly: version 0 is the
 * identity and every later version is a derangement, with no
 * repetition. The same row {@code v} is used for the question
 * square, which is valid because {@code v < m <= n}.</p>
 */
public class LatinSquare {

    private static final Map<Integer, int[][]> SQUARES = new HashMap<>();

    static {
        // 4x4: non-rotational (no row is a cyclic shift), row 0
        // identity, rows 1..3 derangements.
        SQUARES.put(4, new int[][]{
            {0, 1, 2, 3},
            {1, 3, 0, 2},
            {2, 0, 3, 1},
            {3, 2, 1, 0}
        });
        // 5x5 (original, non-cyclic).
        SQUARES.put(5, new int[][]{
            {0, 1, 2, 3, 4},
            {1, 2, 4, 0, 3},
            {2, 4, 3, 1, 0},
            {3, 0, 1, 4, 2},
            {4, 3, 0, 2, 1}
        });
        // 6x6..10x10: taken verbatim from squares.txt.
        SQUARES.put(6, new int[][]{
            {0, 1, 2, 3, 4, 5},
            {5, 3, 1, 2, 0, 4},
            {1, 5, 3, 4, 2, 0},
            {2, 0, 4, 5, 1, 3},
            {4, 2, 5, 0, 3, 1},
            {3, 4, 0, 1, 5, 2}
        });
        SQUARES.put(7, new int[][]{
            {0, 1, 2, 3, 4, 5, 6},
            {1, 0, 4, 5, 6, 2, 3},
            {4, 3, 5, 0, 1, 6, 2},
            {5, 6, 1, 2, 3, 0, 4},
            {2, 4, 6, 1, 0, 3, 5},
            {3, 2, 0, 6, 5, 4, 1},
            {6, 5, 3, 4, 2, 1, 0}
        });
        SQUARES.put(8, new int[][]{
            {0, 1, 2, 3, 4, 5, 6, 7},
            {5, 4, 3, 2, 6, 0, 7, 1},
            {6, 5, 4, 1, 7, 2, 0, 3},
            {2, 6, 0, 7, 5, 1, 3, 4},
            {7, 3, 1, 4, 2, 6, 5, 0},
            {4, 0, 7, 6, 1, 3, 2, 5},
            {3, 7, 6, 5, 0, 4, 1, 2},
            {1, 2, 5, 0, 3, 7, 4, 6}
        });
        SQUARES.put(9, new int[][]{
            {0, 1, 2, 3, 4, 5, 6, 7, 8},
            {6, 4, 0, 8, 7, 1, 2, 5, 3},
            {2, 8, 5, 1, 0, 7, 3, 6, 4},
            {4, 7, 6, 5, 1, 3, 0, 8, 2},
            {1, 6, 4, 2, 3, 8, 5, 0, 7},
            {8, 3, 1, 4, 6, 0, 7, 2, 5},
            {3, 2, 7, 6, 5, 4, 8, 1, 0},
            {7, 5, 3, 0, 8, 2, 1, 4, 6},
            {5, 0, 8, 7, 2, 6, 4, 3, 1}
        });
        SQUARES.put(10, new int[][]{
            {0, 1, 2, 3, 4, 5, 6, 7, 8, 9},
            {4, 7, 0, 6, 9, 2, 3, 8, 1, 5},
            {3, 4, 7, 9, 2, 6, 5, 1, 0, 8},
            {9, 3, 1, 8, 7, 4, 2, 5, 6, 0},
            {5, 6, 8, 2, 1, 9, 4, 0, 7, 3},
            {1, 5, 3, 4, 8, 7, 0, 9, 2, 6},
            {6, 0, 5, 7, 3, 8, 1, 4, 9, 2},
            {8, 2, 9, 1, 6, 0, 7, 3, 5, 4},
            {2, 8, 4, 5, 0, 1, 9, 6, 3, 7},
            {7, 9, 6, 0, 5, 3, 8, 2, 4, 1}
        });
    }

    /** The {@code n x n} square, or {@code null} if {@code n} is unsupported. */
    public static int[][] getSquare(int n) {
        int[][] square = SQUARES.get(n);
        if (square != null) {
            return deepCopy(square);
        }
        if (n >= 2 && n <= 3) {
            // Cyclic square: row v is a shift by v, so row 0 is the
            // identity and every other row is a derangement.
            int[][] cyclic = new int[n][n];
            for (int v = 0; v < n; v++) {
                for (int position = 0; position < n; position++) {
                    cyclic[v][position] = (position + v) % n;
                }
            }
            return cyclic;
        }
        return null;
    }

    /**
     * Original index placed at {@code position} in {@code version},
     * using the square of {@code size}. Returns {@code position} if the
     * arguments are out of range.
     */
    public static int getShuffledIndex(int position, int version, int size) {
        int[][] square = getSquare(size);
        if (square != null && version >= 0 && version < size
                && position >= 0 && position < size) {
            return square[version][position];
        }
        return position;
    }

    /** Legacy two-argument form, using the 5x5 square. */
    public static int getShuffledIndex(int position, int version) {
        return getShuffledIndex(position, version, 5);
    }

    /**
     * Original answer index placed at {@code answerPosition} in the
     * test's {@code version}, for a question with {@code numAnswers}
     * answers. Callers must keep {@code version < numAnswers} (the
     * number of versions is limited to the number of answers), so
     * row {@code version} of the {@code numAnswers}-sized square is
     * used directly: version 0 is the identity and every later
     * version is a derangement.
     */
    public static int getAnswerShuffledIndex(int answerPosition, int version,
                                             int numAnswers, int numQuestions) {
        if (numAnswers < 2 || answerPosition < 0 || answerPosition >= numAnswers) {
            return answerPosition;
        }
        if (version < numAnswers) {
            return getShuffledIndex(answerPosition, version, numAnswers);
        }
        // Defensive fallback if a caller exceeds the version limit:
        // cycle through the deranged rows instead of returning to
        // the identity row.
        int answerVersion = 1 + ((version - 1) % (numAnswers - 1));
        return getShuffledIndex(answerPosition, answerVersion, numAnswers);
    }

    /** Legacy form: answer count and question count were both 5. */
    public static int getAnswerShuffledIndex(int answerPosition, int version) {
        return getAnswerShuffledIndex(answerPosition, version, 5, 5);
    }

    /** Deep copy of the square for {@code size}, or {@code null}. */
    public static int[][] getShuffleMatrix(int size) {
        return getSquare(size);
    }

    /** Legacy form: the 5x5 square. */
    public static int[][] getShuffleMatrix() {
        return getSquare(5);
    }

    private static int[][] deepCopy(int[][] source) {
        int[][] copy = new int[source.length][];
        for (int i = 0; i < source.length; i++) {
            copy[i] = Arrays.copyOf(source[i], source[i].length);
        }
        return copy;
    }
}
