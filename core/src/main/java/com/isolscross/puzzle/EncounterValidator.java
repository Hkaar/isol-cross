// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import com.isolscross.puzzle.ValidationIssue.Code;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

/** Encounter validity checks; same codes and order as pipeline validate.py. */
public final class EncounterValidator {
    private EncounterValidator() {}

    static final Pattern CROSS_REF = Pattern.compile(
            "\\b\\d+\\s*-?\\s*(?:across|down)\\b|^see\\b|\\bstarred\\b|\\bcircled\\b|\\bshaded\\b|\\btheme\\b|\\bthis puzzle\\b",
            Pattern.CASE_INSENSITIVE);

    public static boolean isCrossReference(String clue) {
        var s = clue.strip();
        return s.startsWith("*") || CROSS_REF.matcher(s).find();
    }

    public static List<ValidationIssue> validate(Encounter e) {
        var issues = new ArrayList<ValidationIssue>();
        var layout = e.layout();
        int rows = layout.length;
        boolean sizeOk = e.rows() == rows;
        for (var row : layout) sizeOk &= row.length == e.cols();
        if (!sizeOk) {
            issues.add(new ValidationIssue(Code.BAD_GRID_SIZE,
                    "grid_size [" + e.rows() + ", " + e.cols() + "] does not match layout", -1, -1));
            return issues;
        }
        int cols = e.cols();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                var cell = layout[r][c];
                if (!"#".equals(cell) && !(cell.length() == 1 && cell.charAt(0) >= 'A' && cell.charAt(0) <= 'Z')) {
                    issues.add(new ValidationIssue(Code.MULTI_LETTER_CELL,
                            "cell (" + r + "," + c + ") holds '" + cell + "'", r, c));
                }
            }
        }
        if (e.difficulty() < 1 || e.difficulty() > 4) {
            issues.add(new ValidationIssue(Code.BAD_DIFFICULTY,
                    "difficulty " + e.difficulty() + " not in 1-4", -1, -1));
        }

        var runs = new HashSet<>(GridGeometry.findRuns(layout));
        var numbers = GridGeometry.numberGrid(layout);
        var clued = new HashSet<Run>();
        checkEntries(e.across(), Direction.ACROSS, layout, runs, numbers, clued, issues);
        checkEntries(e.down(), Direction.DOWN, layout, runs, numbers, clued, issues);

        for (var run : GridGeometry.findRuns(layout)) {
            if (!clued.contains(run)) {
                issues.add(new ValidationIssue(Code.UNCLUED_RUN,
                        run.direction().name().toLowerCase() + " run at (" + run.row() + "," + run.col()
                                + ") length " + run.length() + " has no clue", run.row(), run.col()));
            }
        }
        return issues;
    }

    private static void checkEntries(List<ClueEntry> entries, Direction dir, String[][] layout, HashSet<Run> runs,
                                     int[][] numbers, HashSet<Run> clued, List<ValidationIssue> issues) {
        int rows = layout.length;
        int cols = rows == 0 ? 0 : layout[0].length;
        int dr = dir == Direction.DOWN ? 1 : 0;
        int dc = dir == Direction.ACROSS ? 1 : 0;
        for (var entry : entries) {
            int r0 = entry.row();
            int c0 = entry.col();
            int len = entry.answer().length();
            var label = entry.number() + "-" + (dir == Direction.ACROSS ? "Across" : "Down") + " " + entry.answer();
            int rEnd = r0 + dr * (len - 1);
            int cEnd = c0 + dc * (len - 1);
            if (len == 0 || r0 < 0 || c0 < 0 || rEnd >= rows || cEnd >= cols) {
                issues.add(new ValidationIssue(Code.WORD_OUT_OF_BOUNDS,
                        label + " extends outside the grid", r0, c0));
                continue;
            }
            var letters = new StringBuilder();
            for (int i = 0; i < len; i++) letters.append(layout[r0 + dr * i][c0 + dc * i]);
            if (!letters.toString().equals(entry.answer())) {
                issues.add(new ValidationIssue(Code.ANSWER_MISMATCH,
                        label + " but layout spells " + letters, r0, c0));
            }
            var run = new Run(dir, r0, c0, len);
            clued.add(run);
            if (!runs.contains(run)) {
                issues.add(new ValidationIssue(Code.CLUE_WITHOUT_RUN,
                        label + " does not match a run in the layout", r0, c0));
            }
            if (numbers[r0][c0] != entry.number()) {
                issues.add(new ValidationIssue(Code.BAD_NUMBERING,
                        label + " should be numbered " + numbers[r0][c0], r0, c0));
            }
            if (isCrossReference(entry.clue())) {
                issues.add(new ValidationIssue(Code.CROSS_REFERENCE,
                        label + " clue is a cross-reference: " + entry.clue(), r0, c0));
            }
        }
    }
}
