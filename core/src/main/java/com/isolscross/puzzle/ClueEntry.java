package com.isolscross.puzzle;

/** One clue entry; row/col are the zero-indexed start cell. */
public record ClueEntry(int number, int row, int col, String answer, String clue) {}
