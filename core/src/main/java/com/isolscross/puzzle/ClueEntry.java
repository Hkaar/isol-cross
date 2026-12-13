// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

/** One clue entry; row/col are the zero-indexed start cell. */
public record ClueEntry(int number, int row, int col, String answer, String clue) {}
