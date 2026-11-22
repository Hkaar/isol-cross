package com.isolscross.puzzle;

import java.util.List;

/** Encounter per spec §5.2. Layout cells stay strings so multi-letter cells remain visible to the validator. */
public record Encounter(String puzzleId, int rows, int cols, int difficulty, String[][] layout,
                        List<ClueEntry> across, List<ClueEntry> down) {}
