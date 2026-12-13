// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.puzzle;

import com.isolscross.error.InvalidMoveException;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Live grid state for one encounter: player entries, solved and revealed letters, hazard tiles, cursor,
 * submission, intersections, auto-completion, and action-type assignment (spec §3.2–§3.4).
 */
public final class PuzzleEngine {
    /** Share of slots per action type; ATTACK takes the remainder. Each type gets at least one slot. */
    public record ActionShares(double recover, double mana) {}

    /** A word that finished this move; {@code crossings} = its cells already solved by other words. */
    public record Completion(Slot slot, int crossings, boolean autoCompleted) {}

    /**
     * Result of {@link #submit()}. Burn tiles in the submitted word fire ({@code burnsTriggered}) unless a
     * correct RECOVER word neutralizes them ({@code burnsNeutralized}). A wrong word locks
     * {@code lettersLocked} right-position letters and may still auto-complete crossing words.
     */
    public record Submission(Slot slot, boolean correct, List<Completion> completions, int burnsTriggered,
                             int burnsNeutralized, int lettersLocked) {}

    public record Cell(int row, int col) {}

    private final Encounter encounter;
    private final List<Slot> slots;
    private final int[][] acrossSlot;
    private final int[][] downSlot;
    private final char[][] entries;
    private final boolean[][] solvedCell;
    private final boolean[][] revealed;
    private final boolean[][] burn;
    private final int[][] lockMoves;
    private final boolean[][] critical;
    private final boolean[] solved;
    private final String[] clueOverrides;
    private final int[] hintsUsed;
    private final int[] wrongGuesses;
    private int cursorRow;
    private int cursorCol;
    private Direction direction;

    private PuzzleEngine(Encounter encounter, List<ActionType> types) {
        this.encounter = encounter;
        int rows = encounter.rows();
        int cols = encounter.cols();
        acrossSlot = filled(rows, cols);
        downSlot = filled(rows, cols);
        entries = new char[rows][cols];
        solvedCell = new boolean[rows][cols];
        revealed = new boolean[rows][cols];
        burn = new boolean[rows][cols];
        lockMoves = new int[rows][cols];
        critical = new boolean[rows][cols];
        var list = new ArrayList<Slot>();
        for (var e : encounter.across()) list.add(slot(list.size(), Direction.ACROSS, e, types));
        for (var e : encounter.down()) list.add(slot(list.size(), Direction.DOWN, e, types));
        slots = List.copyOf(list);
        solved = new boolean[slots.size()];
        clueOverrides = new String[slots.size()];
        hintsUsed = new int[slots.size()];
        wrongGuesses = new int[slots.size()];
        for (var s : slots) {
            var map = s.direction() == Direction.ACROSS ? acrossSlot : downSlot;
            for (int i = 0; i < s.length(); i++) map[s.cellRow(i)][s.cellCol(i)] = s.index();
        }
        selectSlot(slots.get(0));
    }

    public static PuzzleEngine create(Encounter encounter, SeededRng rng, ActionShares shares) {
        int n = encounter.across().size() + encounter.down().size();
        return new PuzzleEngine(encounter, assignTypes(n, rng, shares));
    }

    /** Loads an encounter with explicit types in slot order (tests and scripted fights). */
    static PuzzleEngine withTypes(Encounter encounter, List<ActionType> types) {
        return new PuzzleEngine(encounter, List.copyOf(types));
    }

    /** Type list in slot order (across then down); at least one of each type. */
    static List<ActionType> assignTypes(int slotCount, SeededRng rng, ActionShares shares) {
        if (slotCount < ActionType.values().length) {
            throw new IllegalArgumentException("A grid needs at least 3 words, got " + slotCount);
        }
        int recover = Math.max(1, (int) Math.floor(slotCount * shares.recover()));
        int mana = Math.max(1, (int) Math.floor(slotCount * shares.mana()));
        int attack = slotCount - recover - mana;
        if (attack < 1) {
            throw new IllegalArgumentException("Action shares leave no ATTACK slot for " + slotCount + " words");
        }
        var types = new ArrayList<ActionType>(slotCount);
        for (int i = 0; i < attack; i++) types.add(ActionType.ATTACK);
        for (int i = 0; i < recover; i++) types.add(ActionType.RECOVER);
        for (int i = 0; i < mana; i++) types.add(ActionType.MANA);
        rng.shuffle(types);
        return types;
    }

    private static Slot slot(int index, Direction dir, ClueEntry e, List<ActionType> types) {
        return new Slot(index, dir, e.number(), e.row(), e.col(), e.answer(), e.clue(), types.get(index));
    }

    private static int[][] filled(int rows, int cols) {
        var a = new int[rows][cols];
        for (var row : a) Arrays.fill(row, -1);
        return a;
    }

    public Encounter encounter() { return encounter; }
    public List<Slot> slots() { return slots; }
    public int rows() { return encounter.rows(); }
    public int cols() { return encounter.cols(); }
    public int cursorRow() { return cursorRow; }
    public int cursorCol() { return cursorCol; }
    public Direction direction() { return direction; }

    public boolean isBlack(int r, int c) { return acrossSlot[r][c] < 0 && downSlot[r][c] < 0; }
    public boolean isSolvedCell(int r, int c) { return solvedCell[r][c]; }
    public boolean isRevealed(int r, int c) { return revealed[r][c]; }
    public boolean hasBurn(int r, int c) { return burn[r][c]; }
    public boolean isCritical(int r, int c) { return critical[r][c]; }
    /** Moves until a Locked cell opens; 0 if the cell is not locked. */
    public int lockMoves(int r, int c) { return lockMoves[r][c]; }
    public boolean isSolved(Slot s) { return solved[s.index()]; }
    /** Player entry at a cell, or 0 if empty. */
    public char entry(int r, int c) { return entries[r][c]; }

    /** Slot through a cell in a direction, or null. */
    public Slot slotAt(int r, int c, Direction dir) {
        int i = (dir == Direction.ACROSS ? acrossSlot : downSlot)[r][c];
        return i < 0 ? null : slots.get(i);
    }

    public Slot activeSlot() {
        return slotAt(cursorRow, cursorCol, direction);
    }

    public boolean crossesCritical(Slot s) {
        for (int i = 0; i < s.length(); i++) if (critical[s.cellRow(i)][s.cellCol(i)]) return true;
        return false;
    }

    /** The clue currently shown for {@code s}: its encounter clue unless a Clue Reroll replaced it. */
    public String clueOf(Slot s) {
        var override = clueOverrides[s.index()];
        return override == null ? s.clue() : override;
    }

    public void setClue(Slot s, String clue) {
        clueOverrides[s.index()] = clue;
    }

    /** Cells of {@code s} already solved by other words (the Intersection Combo count). */
    public int solvedCells(Slot s) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (solvedCell[s.cellRow(i)][s.cellCol(i)]) n++;
        return n;
    }

    public int burnCount() {
        int n = 0;
        for (var row : burn) for (boolean b : row) if (b) n++;
        return n;
    }

    public boolean allSolved() {
        for (boolean b : solved) if (!b) return false;
        return true;
    }

    /** A letter that can no longer change: solved by a word, or revealed (reveals, hints, letter feedback). */
    public boolean isFixed(int r, int c) {
        return solvedCell[r][c] || revealed[r][c];
    }

    private boolean writable(int r, int c) {
        return !isFixed(r, c) && lockMoves[r][c] == 0;
    }

    /** Click on a cell: select it; clicking the cursor cell again toggles direction. */
    public void select(int r, int c) {
        if (r < 0 || c < 0 || r >= rows() || c >= cols() || isBlack(r, c)) return;
        if (r == cursorRow && c == cursorCol) {
            toggleDirection();
            return;
        }
        cursorRow = r;
        cursorCol = c;
        if (slotAt(r, c, direction) == null) direction = other(direction);
    }

    public void selectSlot(Slot s) {
        direction = s.direction();
        cursorRow = s.row();
        cursorCol = s.col();
    }

    public void toggleDirection() {
        if (slotAt(cursorRow, cursorCol, other(direction)) != null) direction = other(direction);
    }

    public void move(int dr, int dc) {
        int r = cursorRow + dr;
        int c = cursorCol + dc;
        while (r >= 0 && c >= 0 && r < rows() && c < cols()) {
            if (!isBlack(r, c)) {
                cursorRow = r;
                cursorCol = c;
                if (slotAt(r, c, direction) == null) direction = other(direction);
                return;
            }
            r += dr;
            c += dc;
        }
    }

    /**
     * Types a letter and steps one cell along the active word. On a fixed letter, a match just steps past
     * it (the player typed the whole word); anything else goes into the next writable cell (the player
     * typed only the missing letters). Locked cells are skipped.
     */
    public void type(char letter) {
        char ch = Character.toUpperCase(letter);
        if (ch < 'A' || ch > 'Z') return;
        if (!writable(cursorRow, cursorCol)) {
            if (isFixed(cursorRow, cursorCol) && entries[cursorRow][cursorCol] == ch) {
                step(1);
                return;
            }
            if (!advance(1)) return;
        }
        entries[cursorRow][cursorCol] = ch;
        step(1);
    }

    private void step(int delta) {
        var s = activeSlot();
        int i = (direction == Direction.ACROSS ? cursorCol - s.col() : cursorRow - s.row()) + delta;
        if (i < 0 || i >= s.length()) return;
        cursorRow = s.cellRow(i);
        cursorCol = s.cellCol(i);
    }

    /** Clears the cursor cell, or steps back and clears the previous writable cell if it is empty. */
    public void backspace() {
        if (writable(cursorRow, cursorCol) && entries[cursorRow][cursorCol] != 0) {
            entries[cursorRow][cursorCol] = 0;
            return;
        }
        if (advance(-1)) entries[cursorRow][cursorCol] = 0;
    }

    /** Moves to the next writable cell of the active word in {@code step} direction; false if none. */
    private boolean advance(int step) {
        var s = activeSlot();
        int pos = direction == Direction.ACROSS ? cursorCol - s.col() : cursorRow - s.row();
        for (int i = pos + step; i >= 0 && i < s.length(); i += step) {
            if (writable(s.cellRow(i), s.cellCol(i))) {
                cursorRow = s.cellRow(i);
                cursorCol = s.cellCol(i);
                return true;
            }
        }
        return false;
    }

    public boolean canSubmit() {
        var s = activeSlot();
        if (s == null || solved[s.index()]) return false;
        for (int i = 0; i < s.length(); i++) if (entries[s.cellRow(i)][s.cellCol(i)] == 0) return false;
        return true;
    }

    /**
     * Submits the active word. Correct: solve its letters, then auto-complete every unsolved word whose
     * cells are now all fixed. Wrong: letters in the right position lock in place (per-letter feedback,
     * spec §3.2), the rest clear, and any crossing word those locks complete auto-completes.
     */
    public Submission submit() {
        if (!canSubmit()) throw new InvalidMoveException("Active word is not ready to submit");
        var s = activeSlot();
        boolean correct = true;
        int burns = 0;
        for (int i = 0; i < s.length(); i++) {
            int r = s.cellRow(i);
            int c = s.cellCol(i);
            if (entries[r][c] != s.answer().charAt(i)) correct = false;
            if (burn[r][c]) burns++;
        }
        if (!correct) {
            wrongGuesses[s.index()]++;
            int locked = 0;
            for (int i = 0; i < s.length(); i++) {
                int r = s.cellRow(i);
                int c = s.cellCol(i);
                if (isFixed(r, c)) continue;
                if (entries[r][c] == s.answer().charAt(i)) {
                    revealed[r][c] = true;
                    locked++;
                } else {
                    entries[r][c] = 0;
                }
            }
            var completions = completeFixedWords();
            selectSlot(s);
            return new Submission(s, false, completions, burns, 0, locked);
        }
        var completions = new ArrayList<Completion>();
        completions.add(new Completion(s, solvedCells(s), false));
        solve(s);
        completions.addAll(completeFixedWords());
        moveToNextUnsolved(s);
        boolean neutralize = s.type() == ActionType.RECOVER;
        return new Submission(s, true, List.copyOf(completions), neutralize ? 0 : burns, neutralize ? burns : 0, 0);
    }

    /**
     * Auto-completes every unsolved word whose cells are all fixed (by solved crossings, reveals, hints, or
     * letter feedback) without being submitted (spec §3.2). {@code crossings} counts the cells solved by
     * other words before this one completed.
     */
    public List<Completion> completeFixedWords() {
        var out = new ArrayList<Completion>();
        for (var s : slots) {
            if (solved[s.index()] || !allFixed(s)) continue;
            out.add(new Completion(s, solvedCells(s), true));
            solve(s);
        }
        var active = activeSlot();
        if (!out.isEmpty() && active != null && solved[active.index()]) moveToNextUnsolved(active);
        return List.copyOf(out);
    }

    private boolean allFixed(Slot s) {
        for (int i = 0; i < s.length(); i++) if (!isFixed(s.cellRow(i), s.cellCol(i))) return false;
        return true;
    }

    /** Cells a hint may reveal in {@code s}: unfixed and not Locked, preferring the empty ones. */
    public List<Cell> hintCells(Slot s) {
        var open = new ArrayList<Cell>();
        var empty = new ArrayList<Cell>();
        for (int i = 0; i < s.length(); i++) {
            int r = s.cellRow(i);
            int c = s.cellCol(i);
            if (isFixed(r, c) || lockMoves[r][c] > 0) continue;
            open.add(new Cell(r, c));
            if (entries[r][c] == 0) empty.add(new Cell(r, c));
        }
        return empty.isEmpty() ? open : empty;
    }

    public int hintsUsed(Slot s) {
        return hintsUsed[s.index()];
    }

    public void recordHint(Slot s) {
        hintsUsed[s.index()]++;
    }

    public int wrongGuesses(Slot s) {
        return wrongGuesses[s.index()];
    }

    private void solve(Slot s) {
        solved[s.index()] = true;
        for (int i = 0; i < s.length(); i++) {
            int r = s.cellRow(i);
            int c = s.cellCol(i);
            entries[r][c] = s.answer().charAt(i);
            solvedCell[r][c] = true;
            burn[r][c] = false;
        }
    }

    private void moveToNextUnsolved(Slot from) {
        for (int k = 1; k <= slots.size(); k++) {
            var next = slots.get((from.index() + k) % slots.size());
            if (!solved[next.index()]) {
                selectSlot(next);
                return;
            }
        }
    }

    /** Empty, unfixed cells with no hazard: where hazards and reveals may land. */
    public List<Cell> openCells() {
        var out = new ArrayList<Cell>();
        for (int r = 0; r < rows(); r++) {
            for (int c = 0; c < cols(); c++) {
                if (!isBlack(r, c) && entries[r][c] == 0 && !isFixed(r, c) && !burn[r][c] && lockMoves[r][c] == 0) {
                    out.add(new Cell(r, c));
                }
            }
        }
        return out;
    }

    /** Open cells shared by an Across and a Down word (Cross-Slash targets); both words are unsolved. */
    public List<Cell> openCrossings() {
        var out = new ArrayList<Cell>();
        for (var cell : openCells()) {
            if (acrossSlot[cell.row()][cell.col()] >= 0 && downSlot[cell.row()][cell.col()] >= 0) out.add(cell);
        }
        return out;
    }

    /** Marks {@code count} distinct random letter cells as Critical Tiles (spec §3.4). */
    public List<Cell> placeCriticalTiles(SeededRng rng, int count) {
        var letters = new ArrayList<Cell>();
        for (int r = 0; r < rows(); r++) for (int c = 0; c < cols(); c++) if (!isBlack(r, c)) letters.add(new Cell(r, c));
        var out = new ArrayList<Cell>();
        for (int i = 0; i < count && !letters.isEmpty(); i++) {
            var cell = letters.remove(rng.nextInt(letters.size()));
            critical[cell.row()][cell.col()] = true;
            out.add(cell);
        }
        return out;
    }

    /** Places a Burn tile on a random open cell; null if none is open. */
    public Cell placeBurn(SeededRng rng) {
        var open = openCells();
        if (open.isEmpty()) return null;
        var cell = open.get(rng.nextInt(open.size()));
        burn[cell.row()][cell.col()] = true;
        return cell;
    }

    /**
     * Locks a random open cell for {@code moves} moves; null if none is open. Locks always expire on their
     * own, so a Locked cell can never deadlock the grid.
     */
    public Cell placeLock(SeededRng rng, int moves) {
        var open = openCells();
        if (open.isEmpty()) return null;
        var cell = open.get(rng.nextInt(open.size()));
        lockMoves[cell.row()][cell.col()] = moves;
        return cell;
    }

    public void tickLocks() {
        for (var row : lockMoves) for (int c = 0; c < row.length; c++) if (row[c] > 0) row[c]--;
    }

    /**
     * Opens every Locked cell when no unsolved word is free of locks. Locks expire only through moves, so
     * without this a player with no potion or skill left could never move again.
     */
    public int releaseLocksIfStuck() {
        if (allSolved()) return 0;
        for (var s : slots) {
            if (solved[s.index()]) continue;
            boolean free = true;
            for (int i = 0; i < s.length(); i++) if (lockMoves[s.cellRow(i)][s.cellCol(i)] > 0) free = false;
            if (free) return 0;
        }
        int released = 0;
        for (var row : lockMoves) {
            for (int c = 0; c < row.length; c++) {
                if (row[c] > 0) released++;
                row[c] = 0;
            }
        }
        return released;
    }

    /** Fills up to {@code count} random open cells with their answer letters (Reveal effects). */
    public List<Cell> reveal(SeededRng rng, int count) {
        var out = new ArrayList<Cell>();
        for (int i = 0; i < count; i++) {
            var open = openCells();
            if (open.isEmpty()) break;
            var cell = open.get(rng.nextInt(open.size()));
            revealCell(cell);
            out.add(cell);
        }
        return out;
    }

    /** Fixes a cell to its answer letter; it doesn't count as a solved crossing. */
    public void revealCell(Cell cell) {
        entries[cell.row()][cell.col()] = encounter.layout()[cell.row()][cell.col()].charAt(0);
        revealed[cell.row()][cell.col()] = true;
    }

    private static Direction other(Direction d) {
        return d == Direction.ACROSS ? Direction.DOWN : Direction.ACROSS;
    }
}
