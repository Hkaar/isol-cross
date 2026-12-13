// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.isolscross.puzzle.ValidationIssue.Code;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

class EncounterValidatorTest {
    private static Encounter spec() {
        return Fixtures.spec();
    }

    private static List<Code> codes(Encounter e) {
        return EncounterValidator.validate(e).stream().map(ValidationIssue::code).toList();
    }

    private static Encounter withAcross(Encounter e, UnaryOperator<List<ClueEntry>> f) {
        return new Encounter(e.puzzleId(), e.rows(), e.cols(), e.difficulty(), e.layout(),
                f.apply(new ArrayList<>(e.across())), e.down());
    }

    private static Encounter withDown(Encounter e, UnaryOperator<List<ClueEntry>> f) {
        return new Encounter(e.puzzleId(), e.rows(), e.cols(), e.difficulty(), e.layout(),
                e.across(), f.apply(new ArrayList<>(e.down())));
    }

    private static Encounter withDifficulty(Encounter e, int d) {
        return new Encounter(e.puzzleId(), e.rows(), e.cols(), d, e.layout(), e.across(), e.down());
    }

    @Test
    void specExampleIsValid() {
        assertEquals(List.of(), EncounterValidator.validate(spec()));
    }

    @Test
    void wordOutOfBounds() {
        var e = withAcross(spec(), l -> { l.set(0, new ClueEntry(1, 0, 4, "CAT", "Feline pet")); return l; });
        assertTrue(codes(e).contains(Code.WORD_OUT_OF_BOUNDS));
    }

    @Test
    void uncluedRunAtEatStart() {
        var e = withAcross(spec(), l -> { l.remove(2); return l; });
        var issues = EncounterValidator.validate(e);
        assertEquals(1, issues.size());
        var issue = issues.get(0);
        assertEquals(Code.UNCLUED_RUN, issue.code());
        assertEquals(3, issue.row());
        assertEquals(2, issue.col());
    }

    @Test
    void badNumbering() {
        var e = withAcross(spec(), l -> { l.set(1, new ClueEntry(4, 1, 2, "RUN", "Sprint")); return l; });
        assertEquals(List.of(Code.BAD_NUMBERING), codes(e));
    }

    @Test
    void crossReference() {
        var e = withDown(spec(), l -> { l.set(1, new ClueEntry(2, 0, 2, "TREE", "See 1-Across")); return l; });
        assertEquals(List.of(Code.CROSS_REFERENCE), codes(e));
    }

    @Test
    void multiLetterCell() {
        var e = spec();
        e.layout()[1][2] = "TR";
        assertTrue(codes(e).contains(Code.MULTI_LETTER_CELL));
    }

    @Test
    void badDifficulty() {
        assertEquals(List.of(Code.BAD_DIFFICULTY), codes(withDifficulty(spec(), 0)));
        assertEquals(List.of(Code.BAD_DIFFICULTY), codes(withDifficulty(spec(), 5)));
    }

    @Test
    void answerMismatch() {
        var e = withAcross(spec(), l -> { l.set(0, new ClueEntry(1, 0, 0, "COT", "Feline pet")); return l; });
        assertEquals(List.of(Code.ANSWER_MISMATCH), codes(e));
    }

    @Test
    void badGridSizeReturnsEarly() {
        var e = spec();
        var bad = new Encounter(e.puzzleId(), 6, 5, 0, e.layout(), e.across(), e.down());
        assertEquals(List.of(Code.BAD_GRID_SIZE), codes(bad));
    }

    @Test
    void crossReferenceRule() {
        assertTrue(EncounterValidator.isCrossReference("See 14-Across"));
        assertTrue(EncounterValidator.isCrossReference("With 5 Down, a pair"));
        assertTrue(EncounterValidator.isCrossReference("  *Theme entry"));
        assertFalse(EncounterValidator.isCrossReference("Feline pet"));
        assertFalse(EncounterValidator.isCrossReference("___ Mio"));
    }
}
