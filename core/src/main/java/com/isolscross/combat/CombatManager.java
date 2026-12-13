// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.combat;

import com.isolscross.combat.CombatEvent.HintFailed;
import com.isolscross.combat.CombatEvent.SkillFailed;
import com.isolscross.items.CompletedWord;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.ItemRules;
import com.isolscross.items.PassiveEffects;
import com.isolscross.items.PassiveTarget;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.puzzle.PuzzleEngine;
import com.isolscross.puzzle.PuzzleEngine.Cell;
import com.isolscross.puzzle.Slot;
import com.isolscross.run.Difficulty;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One fight against one enemy: HP, Shield, mana, the enemy Action Counter, Brain Freeze, hazard and
 * Critical tiles, potions, skills, hints, Swift and idle assist, item passives, grid exhaustion, and boss
 * phases (spec §3.1–§3.4, §3.8, §4.2, §4.5, §4.7).
 */
public final class CombatManager {
    public enum Outcome { ONGOING, VICTORY, DEFEAT }

    private final Balance balance;
    private final Foe foe;
    private final EncounterLibrary library;
    private final SeededRng rng;
    private final Set<Integer> difficultyTiers;
    private final List<SkillId> skills;
    private final ItemRules items;
    private final ClueBank clueBank;
    private final Difficulty difficulty;
    private final CombatClock clock;
    private final PassiveEffects passives;

    private PuzzleEngine puzzle;
    private int playerHp;
    private int mana;
    private int shield;
    private int phase;
    private int enemyHp;
    private int counter;
    private int attacks;
    private int wrongGuesses;
    private int hintCharges;
    /** Clock time of the last solve or grid load (Swift window, solve-time log). */
    private double solveAnchor;
    /** Clock time idle assist counts from: combat start, the last correct submit, or the last free hint. */
    private double idleSince;
    private Outcome outcome = Outcome.ONGOING;
    private final List<CombatEvent> openingEvents = new ArrayList<>();

    public CombatManager(CombatSetup setup) {
        this.balance = setup.balance();
        this.foe = setup.foe();
        this.library = setup.library();
        this.rng = setup.rng();
        this.difficultyTiers = setup.difficultyTiers();
        this.skills = setup.loadout().skills();
        this.items = setup.items();
        this.clueBank = setup.clueBank();
        this.difficulty = setup.difficulty();
        this.clock = setup.clock();
        this.passives = PassiveEffects.from(setup.loadout(), setup.items());
        this.playerHp = setup.playerHp();
        this.mana = balance.startingMana();
        this.enemyHp = enemyMaxHp();
        this.counter = enemyInterval();
        this.hintCharges = difficulty.hints();
        this.idleSince = clock.seconds();
        loadGrid(openingEvents);
        for (int i = 0; i < setup.cursedBurns(); i++) placeBurn(openingEvents);
        releaseIfStuck(openingEvents);
    }

    public PuzzleEngine puzzle() { return puzzle; }
    public Foe foe() { return foe; }
    public Balance balance() { return balance; }
    public int playerHp() { return playerHp; }
    public int mana() { return mana; }
    public int shield() { return shield; }
    public int enemyHp() { return enemyHp; }
    /** Moves left until the enemy acts. */
    public int counter() { return counter; }
    public Outcome outcome() { return outcome; }
    /** Hazards placed when the fight began. */
    public List<CombatEvent> openingEvents() { return List.copyOf(openingEvents); }
    public List<SkillId> skills() { return skills; }
    public int skillCost(SkillId skill) { return items.skillCost(skill); }

    /** 1-based boss phase; always 1 for a regular enemy. */
    public int phase() { return phase + 1; }

    /** 1 for a regular enemy. */
    public int phaseCount() { return foe.isBoss() ? foe.phases().size() : 1; }

    /** HP pool of the current phase (the whole enemy for a regular one). */
    public int enemyMaxHp() { return foe.isBoss() ? currentPhase().hp() : foe.maxHp(); }

    public int enemyDamage() { return foe.isBoss() ? currentPhase().damage() : foe.damage(); }

    private int enemyInterval() { return foe.isBoss() ? currentPhase().interval() : foe.interval(); }

    private BossPhase currentPhase() { return foe.phases().get(phase); }

    /** Projected output of {@code s} if submitted now, including item, Critical Tile and Swift modifiers. */
    public int preview(Slot s) {
        return output(s, puzzle.solvedCells(s), swiftNow(s), false);
    }

    /** Swift (spec §3.8): on levels that allow it, an unhinted word solved within the window. */
    private boolean swiftNow(Slot s) {
        return difficulty.swift() && puzzle.hintsUsed(s) == 0
                && clock.seconds() - solveAnchor <= balance.swiftWindowSeconds();
    }

    private int output(Slot s, int crossings, boolean swift, boolean autoCompleted) {
        return OutputCalculator.output(balance, s.type(), s.length(), passives.flatBonus(s), puzzle.crossesCritical(s),
                passives.intersectionBonus(balance.intersectionBonus()), crossings, swift, autoCompleted);
    }

    void addShield(int amount) {
        shield += amount;
    }

    /**
     * Submits the active word (a move). Returns the events it caused, or an empty list if the
     * combat is over or the word is not ready.
     */
    public List<CombatEvent> submit() {
        if (outcome != Outcome.ONGOING || !puzzle.canSubmit()) return List.of();
        var events = new ArrayList<CombatEvent>();
        var target = new Target(events);
        passives.onTurnStart(target);
        var sub = puzzle.submit();
        if (sub.burnsTriggered() > 0) {
            int damage = sub.burnsTriggered() * balance.burnDamage();
            playerHp = Math.max(0, playerHp - damage);
            events.add(new CombatEvent.BurnTriggered(sub.burnsTriggered(), damage));
            if (checkDefeat(events)) return events;
        }
        if (sub.burnsNeutralized() > 0) events.add(new CombatEvent.BurnNeutralized(sub.burnsNeutralized()));
        if (sub.correct()) {
            fireCompletions(sub.completions(), true, target, events);
            return finishMove(events, true);
        }
        events.add(new CombatEvent.WordWrong(sub.slot()));
        if (sub.lettersLocked() > 0) events.add(new CombatEvent.LettersLocked(sub.slot(), sub.lettersLocked()));
        rollBrainFreeze(events);
        passives.onWordFailed(sub.slot(), target);
        fireCompletions(sub.completions(), false, target, events);
        boolean advances = passives.wrongGuessAdvancesCounter(wrongGuesses++);
        if (!advances) events.add(new CombatEvent.CounterSpared());
        return finishMove(events, advances);
    }

    /** Drinks a potion (a move). The caller removes it from the run's pouch. */
    public List<CombatEvent> drink(PotionType potion) {
        if (outcome != Outcome.ONGOING) return List.of();
        var events = new ArrayList<CombatEvent>();
        passives.onTurnStart(new Target(events));
        int amount = switch (potion) {
            case HEALING -> {
                int before = playerHp;
                playerHp = Math.min(balance.maxHp(), playerHp + balance.healingPotionHp());
                yield playerHp - before;
            }
            case MANA -> {
                int before = mana;
                mana = Math.min(balance.manaCap(), mana + balance.manaPotion());
                yield mana - before;
            }
            case REVEAL -> puzzle.reveal(rng, balance.revealPotionCells()).size();
        };
        events.add(new CombatEvent.PotionDrunk(potion, amount));
        fireCompletions(puzzle.completeFixedWords(), false, new Target(events), events);
        return finishMove(events, true);
    }

    /** Why {@code skill} can't be used right now, or empty if it can. */
    public Optional<SkillFailed.Reason> skillBlocker(SkillId skill) {
        if (!skills.contains(skill)) return Optional.of(SkillFailed.Reason.NOT_OWNED);
        if (mana < items.skillCost(skill)) return Optional.of(SkillFailed.Reason.NOT_ENOUGH_MANA);
        boolean hasTarget = switch (skill) {
            case REVEAL_LETTER -> !puzzle.openCells().isEmpty();
            case CLUE_REROLL -> rerollClue().isPresent();
            case CROSS_SLASH -> !puzzle.openCrossings().isEmpty();
        };
        return hasTarget ? Optional.empty() : Optional.of(SkillFailed.Reason.NO_TARGET);
    }

    /**
     * Uses a skill (a move): spends its mana and applies it. Returns a single {@link SkillFailed} (not a
     * move, nothing changes) when it can't be used, or an empty list if the combat is over.
     */
    public List<CombatEvent> useSkill(SkillId skill) {
        if (outcome != Outcome.ONGOING) return List.of();
        var blocker = skillBlocker(skill);
        if (blocker.isPresent()) return List.of(new SkillFailed(skill, blocker.get()));
        var events = new ArrayList<CombatEvent>();
        passives.onTurnStart(new Target(events));
        int cost = items.skillCost(skill);
        mana -= cost;
        events.add(new CombatEvent.SkillUsed(skill, cost));
        switch (skill) {
            case REVEAL_LETTER -> revealRandom(puzzle.openCells(), events);
            case CLUE_REROLL -> {
                var s = puzzle.activeSlot();
                var clue = rerollClue().orElseThrow();
                puzzle.setClue(s, clue);
                events.add(new CombatEvent.ClueRerolled(s, clue));
            }
            case CROSS_SLASH -> {
                revealRandom(puzzle.openCrossings(), events);
                int damage = items.crossSlashSplash();
                enemyHp = Math.max(0, enemyHp - damage);
                events.add(new CombatEvent.SplashDamage(damage));
            }
        }
        fireCompletions(puzzle.completeFixedWords(), false, new Target(events), events);
        return finishMove(events, true);
    }

    private Optional<String> rerollClue() {
        var s = puzzle.activeSlot();
        if (s == null || puzzle.isSolved(s)) return Optional.empty();
        return clueBank.alternate(s.answer(), puzzle.clueOf(s));
    }

    private void revealRandom(List<Cell> cells, List<CombatEvent> events) {
        var cell = cells.get(rng.nextInt(cells.size()));
        puzzle.revealCell(cell);
        events.add(new CombatEvent.LetterRevealed(cell));
    }

    /**
     * Fires each completion's action in order. {@code submitted}: the first completion is the word the
     * player just submitted correctly (it may be Swift); the rest, and all completions of any other action,
     * auto-completed at reduced output.
     */
    private void fireCompletions(List<PuzzleEngine.Completion> completions, boolean submitted, Target target,
                                 List<CombatEvent> events) {
        double now = clock.seconds();
        for (var c : completions) {
            var s = c.slot();
            boolean critical = puzzle.crossesCritical(s);
            boolean swift = submitted && !c.autoCompleted() && swiftNow(s);
            int amount = output(s, c.crossings(), swift, c.autoCompleted());
            int applied = fire(s, amount);
            events.add(new CombatEvent.WordCompleted(s, amount, applied, c.crossings(), c.autoCompleted(),
                    critical, swift));
            events.add(new CombatEvent.WordTimed(puzzle.encounter().puzzleId(), s, now - solveAnchor,
                    puzzle.wrongGuesses(s), puzzle.hintsUsed(s), swift));
            passives.onWordComplete(new CompletedWord(s, amount, critical, c.autoCompleted()), target);
        }
        if (submitted) {
            solveAnchor = now;
            idleSince = now;
        }
    }

    /** Hint charges left this combat (or boss phase). */
    public int hintCharges() { return hintCharges; }

    /** Idle assist (spec §3.8): the player went the level's idle time without solving, so a hint is free. */
    public boolean freeHintReady() {
        return difficulty.idleAssist() && clock.seconds() - idleSince >= difficulty.idleSeconds();
    }

    public boolean hintAvailable() {
        return hintCharges > 0 || freeHintReady();
    }

    /**
     * Hints the active word (spec §4.7). Not a move: the counter, lock timers and turn-start passives are
     * untouched. Escalates per word: an easier clue from the bank, then the first letter, then one random
     * letter per hint (a missing step falls through to the next). The idle-assist free hint is used before
     * a charge. Returns a single {@link CombatEvent.HintFailed} (nothing spent) when no hint is possible,
     * or an empty list if the combat is over.
     */
    public List<CombatEvent> useHint() {
        if (outcome != Outcome.ONGOING) return List.of();
        var s = puzzle.activeSlot();
        if (s == null || puzzle.isSolved(s)) return List.of(new HintFailed(HintFailed.Reason.NO_TARGET));
        if (!hintAvailable()) return List.of(new HintFailed(HintFailed.Reason.NO_CHARGES));
        int stage = puzzle.hintsUsed(s);
        var clue = stage == 0 ? clueBank.alternate(s.answer(), puzzle.clueOf(s)) : Optional.<String>empty();
        Cell cell = null;
        if (clue.isEmpty()) {
            var first = new Cell(s.cellRow(0), s.cellCol(0));
            boolean firstOpen = !puzzle.isFixed(first.row(), first.col()) && puzzle.lockMoves(first.row(), first.col()) == 0;
            var candidates = puzzle.hintCells(s);
            if (stage <= 1 && firstOpen) {
                cell = first;
            } else if (!candidates.isEmpty()) {
                cell = candidates.get(rng.nextInt(candidates.size()));
            } else {
                return List.of(new HintFailed(HintFailed.Reason.NO_TARGET));
            }
        }
        boolean free = freeHintReady();
        if (free) idleSince = clock.seconds();
        else hintCharges--;
        puzzle.recordHint(s);
        var events = new ArrayList<CombatEvent>();
        events.add(new CombatEvent.HintUsed(s, free, hintCharges));
        if (cell == null) {
            puzzle.setClue(s, clue.get());
            events.add(new CombatEvent.HintClue(s, clue.get()));
        } else {
            puzzle.revealCell(cell);
            events.add(new CombatEvent.LetterRevealed(cell));
        }
        fireCompletions(puzzle.completeFixedWords(), false, new Target(events), events);
        return finishFreeAction(events);
    }

    /** Ends a move; Saint's Knucklebone can stop it from advancing the enemy counter. */
    private List<CombatEvent> finishMove(List<CombatEvent> events, boolean advanceCounter) {
        if (resolveEnemyDown(events)) return events;
        puzzle.tickLocks();
        if (advanceCounter) countMove(events);
        if (outcome != Outcome.ONGOING) return events;
        reloadIfExhausted(events);
        releaseIfStuck(events);
        return events;
    }

    /** Ends an action that is not a move (a hint): no lock ticks, no counter, no turn-start passives. */
    private List<CombatEvent> finishFreeAction(List<CombatEvent> events) {
        if (resolveEnemyDown(events)) return events;
        reloadIfExhausted(events);
        releaseIfStuck(events);
        return events;
    }

    /** At 0 enemy HP: the next boss phase, or victory. Returns whether the enemy went down. */
    private boolean resolveEnemyDown(List<CombatEvent> events) {
        if (enemyHp > 0) return false;
        if (phase + 1 < phaseCount()) {
            nextPhase(events);
        } else {
            outcome = Outcome.VICTORY;
            events.add(new CombatEvent.Victory());
        }
        return true;
    }

    /** Grid exhaustion (spec §3.1): every word solved and the enemy lives, so a fresh grid loads. */
    private void reloadIfExhausted(List<CombatEvent> events) {
        if (!puzzle.allSolved()) return;
        var next = new ArrayList<CombatEvent>();
        loadGrid(next);
        events.add(new CombatEvent.GridExhausted(puzzle.encounter().puzzleId()));
        events.addAll(next);
    }

    /** Spec §3.1: a depleted phase loads the next phase's HP, attack pattern, and a fresh grid. */
    private void nextPhase(List<CombatEvent> events) {
        phase++;
        enemyHp = enemyMaxHp();
        counter = enemyInterval();
        hintCharges = difficulty.hints();
        events.add(new CombatEvent.PhaseCleared(phase + 1));
        loadGrid(events);
        releaseIfStuck(events);
    }

    private void releaseIfStuck(List<CombatEvent> events) {
        int released = puzzle.releaseLocksIfStuck();
        if (released > 0) events.add(new CombatEvent.LocksReleased(released));
    }

    /** Applies a word's action and returns how much actually changed (heals and mana stop at their caps). */
    private int fire(Slot s, int amount) {
        return switch (s.type()) {
            case ATTACK -> {
                int before = enemyHp;
                enemyHp = Math.max(0, enemyHp - amount);
                yield before - enemyHp;
            }
            case RECOVER -> {
                int before = playerHp;
                playerHp = Math.min(balance.maxHp(), playerHp + amount);
                yield playerHp - before;
            }
            case MANA -> {
                int before = mana;
                mana = Math.min(balance.manaCap(), mana + amount);
                yield mana - before;
            }
        };
    }

    private void rollBrainFreeze(List<CombatEvent> events) {
        for (var rule : foe.traits().brainFreeze()) {
            if (!rng.chance(rule.chance())) continue;
            switch (rule.effect()) {
                case ENEMY_HEAL -> {
                    enemyHp = Math.min(enemyMaxHp(), enemyHp + rule.amount());
                    events.add(new CombatEvent.BrainFreeze(rule.effect(), rule.amount()));
                }
                case PLACE_BURN -> {
                    var placed = new ArrayList<CombatEvent>();
                    for (int i = 0; i < rule.amount(); i++) {
                        if (rule.limit() > 0 && puzzle.burnCount() >= rule.limit()) break;
                        placeBurn(placed);
                    }
                    if (!placed.isEmpty()) {
                        events.add(new CombatEvent.BrainFreeze(rule.effect(), placed.size()));
                        events.addAll(placed);
                    }
                }
            }
        }
    }

    /** Decrements the Action Counter; at 0 the enemy attacks and the counter resets. */
    private void countMove(List<CombatEvent> events) {
        counter--;
        if (counter > 0) return;
        counter = enemyInterval();
        attacks++;
        int damage = enemyDamage();
        int absorbed = Math.min(shield, damage);
        shield -= absorbed;
        playerHp = Math.max(0, playerHp - (damage - absorbed));
        shield -= (int) Math.floor(shield * passives.shieldDecay(balance.shieldDecay()) + 1e-9);
        int before = mana;
        mana = Math.min(balance.manaCap(), mana + balance.manaPerEnemyHit());
        events.add(new CombatEvent.EnemyAttack(damage, absorbed, mana - before));
        if (checkDefeat(events)) return;
        passives.onEnemyAttack(damage, new Target(events));
        int every = foe.traits().lockEveryAttacks();
        if (every > 0 && attacks % every == 0) placeLock(events);
        if (foe.isBoss() && currentPhase().burnOnAttack()) placeBurn(events);
    }

    private boolean checkDefeat(List<CombatEvent> events) {
        if (playerHp > 0) return false;
        outcome = Outcome.DEFEAT;
        events.add(new CombatEvent.Defeat());
        return true;
    }

    private void placeBurn(List<CombatEvent> events) {
        var cell = puzzle.placeBurn(rng);
        if (cell != null) events.add(new CombatEvent.BurnPlaced(cell));
    }

    private void placeLock(List<CombatEvent> events) {
        var cell = puzzle.placeLock(rng, balance.lockedCellMoves());
        if (cell != null) events.add(new CombatEvent.CellLocked(cell, balance.lockedCellMoves()));
    }

    private void loadGrid(List<CombatEvent> events) {
        solveAnchor = clock.seconds();
        var encounter = library.next(rng, difficultyTiers, foe.tier().gridTier());
        puzzle = PuzzleEngine.create(encounter, rng, balance.actionShares());
        puzzle.placeCriticalTiles(rng, items.criticalTilesPerGrid());
        for (int i = 0; i < foe.traits().startBurns(); i++) placeBurn(events);
        for (int i = 0; i < foe.traits().startLocks(); i++) placeLock(events);
    }

    /** Applies passive Shield and healing, recording each as an event. */
    private final class Target implements PassiveTarget {
        private final List<CombatEvent> events;

        Target(List<CombatEvent> events) {
            this.events = events;
        }

        @Override
        public void gainShield(ItemId item, Inscription inscription, int amount) {
            shield += amount;
            events.add(new CombatEvent.ShieldGained(item, inscription, amount));
        }

        @Override
        public void heal(ItemId item, Inscription inscription, int amount) {
            int healed = Math.min(balance.maxHp() - playerHp, amount);
            if (healed <= 0) return;
            playerHp += healed;
            events.add(new CombatEvent.PassiveHealed(item, inscription, healed));
        }
    }
}
