package com.isolscross.combat;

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
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.SeededRng;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One fight against one enemy: HP, Shield, mana, the enemy Action Counter, Brain Freeze, hazard and
 * Critical tiles, potions, skills, item passives, grid exhaustion, and boss phases (spec §3.1–§3.4, §4.2,
 * §4.5).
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
        this.passives = PassiveEffects.from(setup.loadout(), setup.items());
        this.playerHp = setup.playerHp();
        this.mana = balance.startingMana();
        this.enemyHp = enemyMaxHp();
        this.counter = enemyInterval();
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

    /** Projected output of {@code s} if submitted now, including item and Critical Tile modifiers. */
    public int preview(Slot s) {
        return output(s, puzzle.solvedCells(s), false);
    }

    private int output(Slot s, int crossings, boolean autoCompleted) {
        return OutputCalculator.output(balance, s.type(), s.length(), passives.flatBonus(s), puzzle.crossesCritical(s),
                passives.intersectionBonus(balance.intersectionBonus()), crossings, autoCompleted);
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
            for (var c : sub.completions()) {
                var s = c.slot();
                boolean critical = puzzle.crossesCritical(s);
                int amount = output(s, c.crossings(), c.autoCompleted());
                int applied = fire(s, amount);
                events.add(new CombatEvent.WordCompleted(s, amount, applied, c.crossings(), c.autoCompleted(),
                        critical));
                passives.onWordComplete(new CompletedWord(s, amount, critical, c.autoCompleted()), target);
            }
            return finishMove(events, true);
        }
        events.add(new CombatEvent.WordWrong(sub.slot()));
        rollBrainFreeze(events);
        passives.onWordFailed(sub.slot(), target);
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

    /** Ends a move; Saint's Knucklebone can stop it from advancing the enemy counter. */
    private List<CombatEvent> finishMove(List<CombatEvent> events, boolean advanceCounter) {
        if (enemyHp <= 0) {
            if (phase + 1 < phaseCount()) {
                nextPhase(events);
                return events;
            }
            outcome = Outcome.VICTORY;
            events.add(new CombatEvent.Victory());
            return events;
        }
        puzzle.tickLocks();
        if (advanceCounter) countMove(events);
        if (outcome != Outcome.ONGOING) return events;
        if (puzzle.allSolved()) {
            var next = new ArrayList<CombatEvent>();
            loadGrid(next);
            events.add(new CombatEvent.GridExhausted(puzzle.encounter().puzzleId()));
            events.addAll(next);
        }
        releaseIfStuck(events);
        return events;
    }

    /** Spec §3.1: a depleted phase loads the next phase's HP, attack pattern, and a fresh grid. */
    private void nextPhase(List<CombatEvent> events) {
        phase++;
        enemyHp = enemyMaxHp();
        counter = enemyInterval();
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
