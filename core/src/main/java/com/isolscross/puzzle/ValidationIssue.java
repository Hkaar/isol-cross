// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

/** A validation failure; row/col are -1 when not tied to a cell. */
public record ValidationIssue(Code code, String message, int row, int col) {
    public enum Code {
        BAD_GRID_SIZE, BAD_DIFFICULTY, MULTI_LETTER_CELL, WORD_OUT_OF_BOUNDS, ANSWER_MISMATCH,
        UNCLUED_RUN, CLUE_WITHOUT_RUN, BAD_NUMBERING, CROSS_REFERENCE
    }
}
