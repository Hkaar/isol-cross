// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

/** A word slot on the live grid, with the action type assigned at encounter load. */
public record Slot(int index, Direction direction, int number, int row, int col, String answer, String clue,
                   ActionType type) {
    public int length() {
        return answer.length();
    }

    public int cellRow(int i) {
        return direction == Direction.DOWN ? row + i : row;
    }

    public int cellCol(int i) {
        return direction == Direction.ACROSS ? col + i : col;
    }
}
