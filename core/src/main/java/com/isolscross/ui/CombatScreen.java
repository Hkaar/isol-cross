package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.combat.BrainFreezeRule;
import com.isolscross.combat.CombatEvent;
import com.isolscross.combat.CombatManager;
import com.isolscross.combat.CombatManager.Outcome;
import com.isolscross.combat.CombatSetup;
import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.Foe;
import com.isolscross.combat.ManualClock;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.map.NodeType;
import com.isolscross.puzzle.ActionType;
import com.isolscross.puzzle.Direction;
import com.isolscross.puzzle.GridGeometry;
import com.isolscross.puzzle.PuzzleEngine;
import com.isolscross.puzzle.Slot;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * Combat: crossword grid, clues, enemy portrait and counter, hazards, HP and Faith bars, potions, skills and
 * hints, event log, and the guided first fight's prompts (spec §3, §3.7, §3.8, §4.7).
 */
public final class CombatScreen extends BaseScreen {
    private static final float GRID_X = 32;
    private static final float GRID_Y = 150;
    private static final float GRID_W = 560;
    private static final float GRID_H = 500;
    private static final float RIGHT_X = 624;
    private static final float RIGHT_W = 624;
    private static final float PANEL_X = RIGHT_X - 8;
    private static final float PANEL_W = RIGHT_W + 16;
    private static final float IN_X = PANEL_X + PAD;
    private static final float IN_W = PANEL_W - 2 * PAD;
    private static final float CLUE_TEXT_W = IN_W - 4 - 34;
    private static final float ENEMY_X = RIGHT_X + 144;
    private static final float ENEMY_W = RIGHT_W - 144;
    private static final float CLUES_TOP = 556;
    private static final float CLUES_BOTTOM = 278;
    private static final int LOG_LINES = 7;
    private static final float FLASH_SECONDS = 0.6f;
    private static final float BUTTON_W = 150;

    private final Foe foe;
    private final boolean practice;
    private final CombatManager combat;
    private final Deque<String> log = new ArrayDeque<>();
    private final List<ClueRow> clueRows = new ArrayList<>();
    private final float[] headerY = new float[Direction.values().length];
    private final List<Action> actions = new ArrayList<>();
    private Tutorial tutorial;
    private int gridNumber = 1;
    private int[][] numbers;
    private PuzzleEngine shownPuzzle;
    private Slot flashSlot;
    private float flashTime;
    private String resultText = "";
    private final List<Popup> popups = new ArrayList<>();
    private float shakeTime;
    private float enemyFlash;
    private float idleTime;
    private float playerFlash;
    private final ManualClock clock = new ManualClock();
    /** Whether the hint button currently shows the idle-assist free hint. */
    private boolean shownFreeHint;
    /** Index of the Hint button among the options. */
    private int hintOption = -1;

    private static final float POPUP_SECONDS = 1.1f;
    private static final float SHAKE_SECONDS = 0.35f;
    private static final float HIT_FLASH_SECONDS = 0.25f;
    private static final float IDLE_FRAME_SECONDS = 0.5f;

    /** A floating number that rises and fades from where its effect landed. */
    private static final class Popup {
        final String text;
        final Color color;
        final float x;
        final float y;
        float age;

        Popup(String text, Color color, float x, float y) {
            this.text = text;
            this.color = color;
            this.x = x;
            this.y = y;
        }
    }

    private BitmapFont clueFont;
    private final List<ClueTier> clueTiers;

    private record ClueRow(Slot slot, String text, BitmapFont font, Rectangle bounds, float textInset, float iconInset) {}

    /** One clue-list layout attempt; {@code gap} and {@code textInset} apply to rows in {@code font}. */
    private record ClueTier(BitmapFont font, BitmapFont activeFont, boolean compactSolved, float minRow, float gap,
                            float textInset, float iconInset) {}

    /** A potion, skill, or hint button; {@code sprite} is its icon. */
    private record Action(String sprite, String label) {}

    /**
     * @param tutorial show the guided-fight prompts
     * @param practice a replay from the menu: no rewards, score, or save; returns to the menu
     */
    public CombatScreen(IsolsCross game, Foe foe, boolean tutorial, boolean practice) {
        super(game);
        var body = game.fonts.body;
        var small = game.fonts.small;
        clueTiers = List.of(
                new ClueTier(body, body, false, 16, 10, 6, 12),
                new ClueTier(body, body, true, 16, 10, 6, 12),
                new ClueTier(small, body, true, 16, 6, 8, 12),
                new ClueTier(small, small, true, 16, 6, 8, 12),
                new ClueTier(small, small, true, 12, 4, 3, 8));
        this.foe = foe;
        this.practice = practice;
        var run = game.run();
        combat = new CombatManager(new CombatSetup(game.balance, foe, game.library(), run.rng(), run.hp(),
                practice ? 0 : run.takePendingBurnTiles(), run.difficultyTiers(), run.loadout(), game.itemRules,
                game.clueBank, run.difficulty(), clock));
        shownPuzzle = combat.puzzle();
        numbers = GridGeometry.numberGrid(shownPuzzle.encounter().layout());
        if (tutorial) this.tutorial = new Tutorial();
        report(combat.openingEvents());
        tip(foe.isBoss() ? "node.BOSS" : foe.tier() == EnemyTier.STANDARD ? "node.COMBAT" : "node.ELITE");
        if (foe.tier() == EnemyTier.MIMIC) tip("mimic");
        tipGridHazards();
        if (combat.hintAvailable() || run.difficulty().idleAssist()) tip("hint");
        rebuildActions();
    }

    @Override
    protected boolean arrowNav() {
        return combat.outcome() != Outcome.ONGOING;
    }

    @Override
    protected String topBarInfo() {
        return practice ? t("hud.practice") : t("hud.grid", gridNumber);
    }

    @Override
    protected int shownHp() {
        return combat.playerHp();
    }

    @Override
    protected int shownMaxHp() {
        return combat.balance().maxHp();
    }

    private void tipGridHazards() {
        var p = combat.puzzle();
        for (int r = 0; r < p.rows(); r++) {
            for (int c = 0; c < p.cols(); c++) {
                if (p.hasBurn(r, c)) tip("hazard.burn");
                if (p.lockMoves(r, c) > 0) tip("hazard.lock");
                if (p.isCritical(r, c)) tip("hazard.critical");
            }
        }
    }

    private void rebuildActions() {
        clearOptions();
        actions.clear();
        var potions = game.run().potions();
        for (int i = 0; i < potions.size(); i++) {
            int index = i;
            addOption(t("potion." + potions.get(i)), true, () -> drink(index));
            actions.add(new Action(SpriteNames.potion(potions.get(i)), t("potion.short." + potions.get(i))));
        }
        for (var skill : combat.skills()) {
            addOption(t("skill." + skill), combat.skillBlocker(skill).isEmpty(), () -> useSkill(skill));
            actions.add(new Action(SpriteNames.skill(skill), t("skill.short." + skill, combat.skillCost(skill))));
        }
        shownFreeHint = combat.freeHintReady();
        hintOption = options().size();
        addOption(t("hint.button"), combat.hintAvailable(), this::useHint);
        actions.add(new Action(SpriteNames.ICON_HINT,
                shownFreeHint ? t("hint.short.free") : t("hint.short", combat.hintCharges())));
    }

    private void drink(int index) {
        if (combat.outcome() != Outcome.ONGOING) return;
        var potion = game.run().potions().get(index);
        game.run().removePotion(index);
        afterMove(combat.drink(potion));
    }

    private void useSkill(SkillId skill) {
        if (combat.outcome() != Outcome.ONGOING) return;
        afterMove(combat.useSkill(skill));
    }

    /** Not a move (spec §4.7), so it doesn't advance the guided fight either. */
    private void useHint() {
        if (combat.outcome() != Outcome.ONGOING) return;
        afterAction(combat.useHint(), false);
    }

    private void submit() {
        afterMove(combat.submit());
    }

    private void afterMove(List<CombatEvent> events) {
        afterAction(events, true);
    }

    private void afterAction(List<CombatEvent> events, boolean move) {
        report(events);
        if (!practice) game.run().setHp(combat.playerHp());
        if (combat.puzzle() != shownPuzzle) {
            shownPuzzle = combat.puzzle();
            gridNumber++;
            numbers = GridGeometry.numberGrid(combat.puzzle().encounter().layout());
            flashSlot = null;
            tipGridHazards();
        }
        if (tutorial != null && move && !events.isEmpty()) tutorial.onMove(events);
        switch (combat.outcome()) {
            case ONGOING -> rebuildActions();
            case VICTORY -> win();
            case DEFEAT -> {
                clearOptions();
                endTutorial();
                if (!practice) game.loseRun();
                addOption(t("continue"), true, practice ? game::showMenu : game::endRun);
                preselect(0);
            }
        }
    }

    @Override
    protected void addPauseOptions() {
        if (tutorial != null) addPauseOption(t("pause.skipGuide"), () -> {
            endTutorial();
            closePause();
        });
    }

    private void endTutorial() {
        if (tutorial == null) return;
        tutorial = null;
        game.finishTutorial();
    }

    private void win() {
        clearOptions();
        endTutorial();
        if (practice) {
            resultText = t("tutorial.done");
            addOption(t("continue"), true, game::showMenu);
            preselect(0);
            return;
        }
        var run = game.run();
        if (foe.isBoss()) {
            resultText = t("reward.descend", run.floor() + 1);
            addOption(t("continue"), true, game::finishFloor);
            preselect(0);
            return;
        }
        run.recordDefeat(foe.tier());
        boolean mimic = foe.tier() == EnemyTier.MIMIC;
        var type = run.current() == null ? NodeType.COMBAT : run.current().type();
        var reward = run.rollCombatReward(type, mimic);
        int dropped = run.applyReward(reward);
        var sb = new StringBuilder(t("reward.gold", reward.gold()));
        for (var p : reward.potions()) sb.append("  ").append(t("reward.potion", t("potion." + p)));
        if (dropped > 0) sb.append("  ").append(t("reward.dropped", dropped));
        if (reward.item() != null) {
            sb.append("  ").append(t("reward.item", t("item." + reward.item())));
            tip((reward.item().isRelic() ? "relic." : "item.") + reward.item());
        }
        if (reward.skill() != null) {
            sb.append("  ").append(t("reward.skill", t("skill." + reward.skill())));
            tip("skill." + reward.skill());
        }
        resultText = sb.toString();
        game.audio.play(Audio.Sfx.GOLD);
        addOption(t("continue"), true, game::finishNode);
        preselect(0);
    }

    private void report(List<CombatEvent> events) {
        for (var e : events) {
            feedback(e);
            switch (e) {
                case CombatEvent.WordCompleted w -> {
                    if (!practice) game.run().recordWordSolved(w.slot().length());
                    int shown = w.slot().type() == ActionType.ATTACK ? w.amount() : w.applied();
                    var line = t("log." + w.slot().type(), label(w.slot()), shown);
                    if (w.critical()) line += " " + t("log.critical");
                    if (w.swift()) {
                        line += " " + t("log.swift");
                        tip("swift");
                    }
                    push(w.autoCompleted() ? line + " " + t("log.auto") : line);
                }
                case CombatEvent.WordWrong w -> {
                    push(t("log.wrong", label(w.slot())));
                    flashSlot = w.slot();
                    flashTime = FLASH_SECONDS;
                }
                case CombatEvent.BrainFreeze b -> {
                    push(t("log.blasphemy." + b.effect(), enemyName(), b.amount()));
                    tip("blasphemy");
                }
                case CombatEvent.BurnTriggered b -> push(t("log.burn", b.tiles(), b.damage()));
                case CombatEvent.BurnNeutralized b -> push(t("log.burnNeutralized", b.tiles()));
                case CombatEvent.BurnPlaced b -> {
                    push(t("log.burnPlaced"));
                    tip("hazard.burn");
                }
                case CombatEvent.CellLocked l -> {
                    push(t("log.locked", l.moves()));
                    tip("hazard.lock");
                }
                case CombatEvent.LocksReleased l -> push(t("log.locksReleased", l.cells()));
                case CombatEvent.PotionDrunk p -> push(t("log.potion." + p.potion(), p.amount()));
                case CombatEvent.ShieldGained g -> push(t("log.shield", source(g.item(), g.inscription()), g.amount()));
                case CombatEvent.PassiveHealed h -> push(t("log.passiveHeal", source(h.item(), h.inscription()), h.amount()));
                case CombatEvent.CounterSpared c -> push(t("log.counterSpared", t("item.SAINTS_KNUCKLEBONE")));
                case CombatEvent.SkillUsed s -> push(t("log.skill", t("skill." + s.skill()), s.manaSpent()));
                case CombatEvent.SkillFailed f -> push(t("log.skillFailed." + f.reason(), t("skill." + f.skill())));
                case CombatEvent.LetterRevealed l -> push(t("log.letterRevealed"));
                case CombatEvent.ClueRerolled c -> push(t("log.clueRerolled", label(c.slot())));
                case CombatEvent.SplashDamage s -> push(t("log.splash", s.damage()));
                case CombatEvent.PhaseCleared p -> {
                    push(t("log.phaseCleared", p.nextPhase(), combat.phaseCount()));
                    tip("bossPhase");
                }
                case CombatEvent.EnemyAttack a -> {
                    push(t("log.enemyAttack", enemyName(), a.damage()));
                    if (a.absorbed() > 0) push(t("log.shieldAbsorb", a.absorbed()));
                    if (a.manaGained() > 0) push(t("log.faithGain", a.manaGained()));
                }
                case CombatEvent.GridExhausted g -> push(t("log.gridExhausted"));
                case CombatEvent.LettersLocked l -> push(t("log.lettersLocked", l.count(), label(l.slot())));
                case CombatEvent.HintUsed h -> push(h.free() ? t("log.hint.free", label(h.slot()))
                        : t("log.hint", label(h.slot()), h.chargesLeft()));
                case CombatEvent.HintClue h -> push(t("log.hintClue", label(h.slot())));
                case CombatEvent.HintFailed f -> push(t("log.hintFailed." + f.reason()));
                case CombatEvent.WordTimed w -> {
                    if (game.devBuild) {
                        Gdx.app.log("SolveTime", String.format(Locale.ROOT, "%s %d-%s %.1fs wrong=%d hints=%d",
                                shownPuzzle.encounter().puzzleId(), w.slot().number(), w.slot().direction(),
                                w.seconds(), w.wrongGuesses(), w.hints()));
                    }
                }
                case CombatEvent.Victory v -> push(t("end.victory", enemyName()));
                case CombatEvent.Defeat d -> push(t("end.defeat"));
            }
        }
    }

    private String source(ItemId item, Inscription inscription) {
        var name = t("item." + item);
        return inscription == null ? name : name + " (" + t("inscription." + inscription) + ")";
    }

    /** Sounds, floating numbers, hit flashes, and screen shake for one event. */
    private void feedback(CombatEvent e) {
        float enemyX = RIGHT_X + 48;
        float enemyY = 660;
        float playerX = GRID_X + 470;
        float playerY = 150;
        switch (e) {
            case CombatEvent.WordCompleted w -> {
                game.audio.play(Audio.Sfx.CORRECT);
                switch (w.slot().type()) {
                    case ATTACK -> {
                        popup("-" + w.applied(), Palette.HP, enemyX, enemyY);
                        enemyFlash = HIT_FLASH_SECONDS;
                        game.audio.play(Audio.Sfx.ENEMY_HIT);
                    }
                    case RECOVER -> {
                        if (w.applied() > 0) popup("+" + w.applied() + " " + t("unit.RECOVER"), Palette.of(ActionType.RECOVER), playerX, playerY);
                        game.audio.play(Audio.Sfx.HEAL);
                    }
                    case MANA -> {
                        if (w.applied() > 0) popup("+" + w.applied() + " " + t("unit.MANA"), Palette.FAITH, playerX, playerY - 34);
                        game.audio.play(Audio.Sfx.FAITH);
                    }
                }
            }
            case CombatEvent.WordWrong w -> game.audio.play(Audio.Sfx.WRONG);
            case CombatEvent.BrainFreeze b -> {
                if (b.effect() == BrainFreezeRule.Effect.ENEMY_HEAL) popup("+" + b.amount(), Palette.of(ActionType.RECOVER), enemyX, enemyY);
            }
            case CombatEvent.BurnTriggered b -> {
                popup("-" + b.damage(), Palette.BURN, playerX, playerY);
                playerFlash = HIT_FLASH_SECONDS;
                shakeTime = SHAKE_SECONDS / 2;
                game.audio.play(Audio.Sfx.BURN);
            }
            case CombatEvent.CellLocked l -> game.audio.play(Audio.Sfx.LOCK);
            case CombatEvent.PotionDrunk p -> game.audio.play(Audio.Sfx.POTION);
            case CombatEvent.ShieldGained g -> popup("+" + g.amount() + " " + t("popup.shield"), Palette.SHIELD, playerX, playerY + 30);
            case CombatEvent.PassiveHealed h -> popup("+" + h.amount() + " " + t("unit.RECOVER"), Palette.of(ActionType.RECOVER), playerX, playerY + 30);
            case CombatEvent.SkillUsed s -> game.audio.play(Audio.Sfx.SKILL);
            case CombatEvent.SplashDamage s -> {
                popup("-" + s.damage(), Palette.HP, enemyX, enemyY);
                enemyFlash = HIT_FLASH_SECONDS;
                game.audio.play(Audio.Sfx.ENEMY_HIT);
            }
            case CombatEvent.PhaseCleared p -> {
                shakeTime = SHAKE_SECONDS;
                game.audio.play(Audio.Sfx.PHASE);
            }
            case CombatEvent.EnemyAttack a -> {
                int taken = a.damage() - a.absorbed();
                popup("-" + taken, Palette.WRONG, playerX, playerY);
                playerFlash = HIT_FLASH_SECONDS;
                shakeTime = SHAKE_SECONDS;
                game.audio.play(Audio.Sfx.PLAYER_HIT);
            }
            case CombatEvent.Victory v -> game.audio.play(Audio.Sfx.VICTORY);
            case CombatEvent.Defeat d -> game.audio.play(Audio.Sfx.DEFEAT);
            default -> { }
        }
    }

    private void popup(String text, Color color, float x, float y) {
        popups.add(new Popup(text, color, x, y));
    }

    @Override
    protected float shakeOffset() {
        if (shakeTime <= 0) return 0;
        return 6 * (shakeTime / SHAKE_SECONDS) * MathUtils.sin(shakeTime * 70);
    }

    @Override
    protected Audio.Track track() {
        if (foe.isBoss()) return Audio.Track.BOSS;
        return foe.tier() == EnemyTier.STANDARD ? Audio.Track.COMBAT : Audio.Track.ELITE;
    }

    private void push(String line) {
        log.addFirst(line);
        while (log.size() > LOG_LINES) log.removeLast();
    }

    private String label(Slot s) {
        return t("slot.label", s.number(), t("dir." + s.direction()));
    }

    private String enemyName() {
        return t("enemy." + foe.id());
    }

    private String traitText() {
        if (foe.isBoss()) return t("trait.the_last_bishop." + combat.phase());
        var trait = t("trait." + foe.traitSource());
        return foe.tier() == EnemyTier.MIMIC ? t("trait.mimic", t("enemy." + foe.traitSource()), trait) : trait;
    }

    @Override
    protected boolean onKeyTyped(char character) {
        if (combat.outcome() != Outcome.ONGOING || !Character.isLetter(character)) return false;
        combat.puzzle().type(character);
        game.audio.play(Audio.Sfx.TYPE);
        if (tutorial != null) tutorial.onTyped();
        return true;
    }

    @Override
    protected boolean onKeyDown(int keycode) {
        if (combat.outcome() != Outcome.ONGOING) {
            if (keycode == Input.Keys.ENTER || keycode == Input.Keys.NUMPAD_ENTER) {
                options().get(0).action().run();
                return true;
            }
            return false;
        }
        var p = combat.puzzle();
        switch (keycode) {
            case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> submit();
            case Input.Keys.TAB, Input.Keys.SPACE -> p.toggleDirection();
            case Input.Keys.BACKSPACE -> p.backspace();
            case Input.Keys.LEFT -> p.move(0, -1);
            case Input.Keys.RIGHT -> p.move(0, 1);
            case Input.Keys.UP -> p.move(-1, 0);
            case Input.Keys.DOWN -> p.move(1, 0);
            default -> { return false; }
        }
        return true;
    }

    @Override
    protected boolean onTouch(float x, float y) {
        if (combat.outcome() != Outcome.ONGOING) return false;
        var p = combat.puzzle();
        float cell = cellSize(p.rows(), p.cols());
        float left = gridLeft(p.cols(), cell);
        float top = gridTop(p.rows(), cell);
        int c = (int) Math.floor((x - left) / cell);
        int r = (int) Math.floor((top - y) / cell);
        if (x >= left && y <= top && r < p.rows() && c < p.cols()) {
            p.select(r, c);
            return true;
        }
        for (var row : clueRows) {
            if (row.bounds().contains(x, y)) {
                p.selectSlot(row.slot());
                return true;
            }
        }
        return false;
    }

    static float cellSize(int rows, int cols) {
        return (float) Math.floor(Math.min(88, Math.min(GRID_W / cols, GRID_H / rows)));
    }

    static float gridLeft(int cols, float cell) {
        return GRID_X + (float) Math.floor((GRID_W - cols * cell) / 2);
    }

    static float gridTop(int rows, float cell) {
        return GRID_Y + GRID_H - (float) Math.floor((GRID_H - rows * cell) / 2);
    }

    @Override
    protected void update(float delta) {
        // Combat time stops with the pause menu (update isn't called) and while a tooltip is open.
        if (!tipShowing()) clock.advance(delta);
        if (combat.outcome() == Outcome.ONGOING && combat.freeHintReady() != shownFreeHint) rebuildActions();
        flashTime = Math.max(0, flashTime - delta);
        shakeTime = Math.max(0, shakeTime - delta);
        enemyFlash = Math.max(0, enemyFlash - delta);
        idleTime += delta;
        playerFlash = Math.max(0, playerFlash - delta);
        for (var p : popups) p.age += delta;
        popups.removeIf(p -> p.age >= POPUP_SECONDS);
        layoutClues();
        var opts = options();
        if (combat.outcome() == Outcome.ONGOING) {
            for (int i = 0; i < opts.size(); i++) opts.get(i).bounds().set(GRID_X + i * (BUTTON_W + 6), 8, BUTTON_W, 50);
        } else {
            layoutOptions(W / 2 - 150, 290, 300);
        }
    }

    /**
     * Measures clue rows, trying {@link #clueTiers} until one fits: all at 16 px; then solved clues shrunk to one
     * line; then the list at 8 px with the selected clue kept at 16 px; then everything at 8 px; then the same
     * with tighter rows. The last tier's layout stays if even it overflows.
     */
    private void layoutClues() {
        for (var tier : clueTiers) {
            if (layoutClues(tier)) return;
        }
    }

    /** Lays out every clue row (the selected one in the tier's active font); false if they overflow the panel. */
    private boolean layoutClues(ClueTier tier) {
        clueRows.clear();
        clueFont = tier.font();
        var p = combat.puzzle();
        var active = p.activeSlot();
        float y = CLUES_TOP;
        for (var dir : Direction.values()) {
            y -= 8;
            headerY[dir.ordinal()] = y;
            y -= tier.font().getLineHeight() + tier.gap();
            for (var slot : p.slots()) {
                if (slot.direction() != dir) continue;
                String text;
                if (p.isSolved(slot) && tier.compactSolved()) {
                    text = slot.number() + ". " + slot.answer() + " " + t("clues.solved");
                } else {
                    text = slot.number() + ". " + p.clueOf(slot) + " (" + slot.length() + ")";
                    if (p.isSolved(slot)) text += " " + t("clues.solved");
                }
                var rowFont = slot.equals(active) ? tier.activeFont() : tier.font();
                boolean bodyRow = rowFont == game.fonts.body;
                float gap = bodyRow ? 10 : tier.gap();
                float inset = bodyRow ? 6 : tier.textInset();
                glyphs.setText(rowFont, text, Palette.TEXT, CLUE_TEXT_W, Align.left, true);
                float h = Math.max(glyphs.height, tier.minRow()) + gap;
                clueRows.add(new ClueRow(slot, text, rowFont, new Rectangle(IN_X, y - h, IN_W, h), inset,
                        tier.iconInset()));
                y -= h + 2;
            }
        }
        return y >= CLUES_BOTTOM;
    }

    @Override
    protected void drawUnder() {
        var p = combat.puzzle();
        float cell = cellSize(p.rows(), p.cols());
        float left = gridLeft(p.cols(), cell);
        float top = gridTop(p.rows(), cell);
        game.skin.draw(game.batch, UiSkin.GRID_FRAME, left - 10, top - p.rows() * cell - 10, p.cols() * cell + 20,
                p.rows() * cell + 20);
        for (int r = 0; r < p.rows(); r++) {
            for (int c = 0; c < p.cols(); c++) {
                if (p.isBlack(r, c)) {
                    if (!game.skin.has(UiSkin.GRID_FRAME)) {
                        game.batch.setColor(Palette.PANEL);
                        game.batch.draw(game.sprites.pixel(), left + c * cell, top - (r + 1) * cell, cell, cell);
                        game.batch.setColor(Color.WHITE);
                    }
                    continue;
                }
                float x = left + c * cell;
                float y = top - (r + 1) * cell;
                var across = p.slotAt(r, c, Direction.ACROSS);
                var down = p.slotAt(r, c, Direction.DOWN);
                if (across != null && down != null) {
                    SlotArt.pattern(game.batch, game.sprites, across.type(), x, y + cell / 2, cell, cell / 2);
                    SlotArt.pattern(game.batch, game.sprites, down.type(), x, y, cell, cell / 2);
                } else {
                    SlotArt.pattern(game.batch, game.sprites, (across != null ? across : down).type(), x, y, cell, cell);
                }
            }
        }
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        chrome.panel(s, PANEL_X, 268, PANEL_W, 298);
        chrome.panel(s, PANEL_X, 218, PANEL_W, 46);
        if (tutorial == null) chrome.panel(s, PANEL_X, 66, PANEL_W, 148);
        drawGrid(s);
        drawBars(s);
        drawClueShapes(s);
        if (combat.outcome() == Outcome.ONGOING) {
            drawOptionShapes(s);
            if (combat.freeHintReady() && hintOption >= 0 && hintOption < options().size()) {
                // Idle assist glow; the button label also says "Free hint", so color isn't the only cue.
                var b = options().get(hintOption).bounds();
                Hud.outline(s, b.x - 4, b.y - 4, b.width + 8, b.height + 8, 3, Palette.ACTIVE);
            }
        }
    }

    private void drawGrid(ShapeRenderer s) {
        var p = combat.puzzle();
        float cell = cellSize(p.rows(), p.cols());
        float left = gridLeft(p.cols(), cell);
        float top = gridTop(p.rows(), cell);
        if (!game.skin.has(UiSkin.GRID_FRAME)) {
            // Frame drawn as four strips so the cell patterns underneath stay visible.
            Hud.outline(s, left - 6, top - p.rows() * cell - 6, p.cols() * cell + 12, p.rows() * cell + 12, 6,
                    Palette.FRAME);
        }
        for (int r = 0; r < p.rows(); r++) {
            for (int c = 0; c < p.cols(); c++) {
                if (p.isBlack(r, c)) continue;
                float x = left + c * cell;
                float y = top - (r + 1) * cell;
                Hud.outline(s, x, y, cell, cell, 1.5f, Palette.CELL_BORDER);
                if (p.isCritical(r, c)) Hud.outline(s, x + 2, y + 2, cell - 4, cell - 4, 3, Palette.CRITICAL);
                if (p.hasBurn(r, c)) Hud.outline(s, x + 2, y + 2, cell - 4, cell - 4, 3, Palette.BURN);
                if (p.lockMoves(r, c) > 0) {
                    s.setColor(Palette.LOCK_SHADE);
                    s.rect(x, y, cell, cell);
                }
            }
        }
        var active = p.activeSlot();
        if (active != null && combat.outcome() == Outcome.ONGOING) {
            slotOutline(s, active, left, top, cell, 4f, Palette.ACTIVE);
            float cx = left + p.cursorCol() * cell;
            float cy = top - (p.cursorRow() + 1) * cell;
            s.setColor(Palette.ACTIVE.r, Palette.ACTIVE.g, Palette.ACTIVE.b, 0.35f);
            s.rect(cx, cy, cell, cell);
            Hud.outline(s, cx + 3, cy + 3, cell - 6, cell - 6, 3f, Palette.ACTIVE);
        }
        if (flashSlot != null && flashTime > 0) slotOutline(s, flashSlot, left, top, cell, 5f, Palette.WRONG);
    }

    /** Word-type badges on each word's first cell (across top-right, down bottom-right). Text pass. */
    private void drawGridIcons() {
        var p = combat.puzzle();
        float cell = cellSize(p.rows(), p.cols());
        float left = gridLeft(p.cols(), cell);
        float top = gridTop(p.rows(), cell);
        for (var slot : p.slots()) {
            float x = left + slot.col() * cell;
            float y = top - (slot.row() + 1) * cell;
            float iy = slot.direction() == Direction.ACROSS ? y + cell - 12 : y + 12;
            SlotArt.icon(game.batch, game.sprites, slot.type(), x + cell - 12, iy, 16);
        }
    }

    private static void slotOutline(ShapeRenderer s, Slot slot, float left, float top, float cell, float width,
                                    Color color) {
        int rows = slot.direction() == Direction.DOWN ? slot.length() : 1;
        int cols = slot.direction() == Direction.ACROSS ? slot.length() : 1;
        Hud.outline(s, left + slot.col() * cell, top - (slot.row() + rows) * cell, cols * cell, rows * cell, width,
                color);
    }

    private void drawBars(ShapeRenderer s) {
        var b = combat.balance();
        Hud.bar(s, GRID_X, 104, GRID_W, 24, (float) combat.playerHp() / b.maxHp(), Palette.HP);
        if (combat.shield() > 0) {
            s.setColor(Palette.SHIELD);
            s.rect(GRID_X, 124, GRID_W * Math.min(1f, combat.shield() / (float) b.maxHp()), 4);
        }
        if (playerFlash > 0) {
            s.setColor(1, 1, 1, playerFlash / HIT_FLASH_SECONDS * 0.6f);
            s.rect(GRID_X, 104, GRID_W, 24);
        }
        float segW = GRID_W / b.manaCap();
        for (int i = 0; i < b.manaCap(); i++) {
            Hud.segment(s, GRID_X + i * segW + 1, 70, segW - 2, 24, i < combat.mana(), Palette.FAITH);
        }
        Hud.bar(s, ENEMY_X, 568, ENEMY_W, 24, (float) combat.enemyHp() / combat.enemyMaxHp(), Palette.HP);
        // Counter pips: filled = moves left before the enemy acts.
        int interval = foe.isBoss() ? foe.phases().get(combat.phase() - 1).interval() : foe.interval();
        for (int i = 0; i < interval; i++) {
            float cx = RIGHT_X + RIGHT_W - 10 - i * 22;
            s.setColor(Palette.BAR_BACK);
            s.circle(cx, 602, 8, 20);
            if (i < combat.counter()) {
                s.setColor(Palette.ACTIVE);
                s.circle(cx, 602, 5, 20);
            }
        }
    }

    private void drawClueShapes(ShapeRenderer s) {
        if (game.skin.has(UiSkin.BUTTON_ACTIVE)) return;
        var active = combat.puzzle().activeSlot();
        for (var row : clueRows) {
            var b = row.bounds();
            if (row.slot().equals(active)) {
                s.setColor(Palette.EDGE_LIGHT);
                s.rect(b.x, b.y, b.width, b.height);
                s.setColor(Palette.ACTIVE);
                s.rect(b.x, b.y, 4, b.height);
            }
        }
    }

    @Override
    protected void drawText() {
        var active = combat.puzzle().activeSlot();
        for (var row : clueRows) {
            var b = row.bounds();
            if (row.slot().equals(active)) game.skin.draw(game.batch, UiSkin.BUTTON_ACTIVE, b.x, b.y, b.width, b.height);
        }
        drawGridIcons();
        barDecor(GRID_X, 104, GRID_W, 24, SpriteNames.ICON_HP);
        barDecor(GRID_X, 70, GRID_W, 24, SpriteNames.ICON_FAITH);
        barDecor(ENEMY_X, 568, ENEMY_W, 24, null);
        for (var row : clueRows) {
            var r = row.bounds();
            SlotArt.icon(game.batch, game.sprites, row.slot().type(), r.x + 16, r.y + r.height - row.iconInset(), 16);
        }
        if (active != null && combat.outcome() == Outcome.ONGOING) {
            SlotArt.icon(game.batch, game.sprites, active.type(), RIGHT_X + 12, 241, 16);
        }
        drawGridText();
        drawHudText();
        drawClueText();
        if (combat.outcome() == Outcome.ONGOING) drawActionButtons();
    }

    private void drawGridText() {
        var p = combat.puzzle();
        float cell = cellSize(p.rows(), p.cols());
        float left = gridLeft(p.cols(), cell);
        float top = gridTop(p.rows(), cell);
        var letterFont = cell >= 60 ? game.fonts.title : game.fonts.large;
        int markScale = cell >= 64 ? 2 : 1;
        for (int r = 0; r < p.rows(); r++) {
            for (int c = 0; c < p.cols(); c++) {
                if (p.isBlack(r, c)) continue;
                float x = left + c * cell;
                float y = top - r * cell;
                if (numbers[r][c] > 0) text(game.fonts.small, Palette.LETTER_LOCKED, Integer.toString(numbers[r][c]), x + 4, y - 4);
                if (p.isCritical(r, c)) game.sprites.draw(game.batch, SpriteNames.TILE_CRITICAL, x + 3, y - cell + 3, markScale);
                if (p.hasBurn(r, c)) game.sprites.draw(game.batch, SpriteNames.TILE_BURN, x + 3, y - cell + 3, markScale);
                if (p.lockMoves(r, c) > 0) {
                    game.sprites.draw(game.batch, SpriteNames.TILE_LOCK, x + cell / 2 - 12, y - cell / 2 - 12, 2);
                    text(game.fonts.small, Palette.CELL, Integer.toString(p.lockMoves(r, c)), x + cell - 14, y - cell + 12);
                }
                char ch = p.entry(r, c);
                if (ch != 0) {
                    var color = p.isSolvedCell(r, c) ? Palette.LETTER_LOCKED
                            : p.isRevealed(r, c) ? Palette.LETTER_REVEALED : Palette.LETTER_TYPED;
                    glyphs.setText(letterFont, String.valueOf(ch), color, cell, Align.center, false);
                    letterFont.draw(game.batch, glyphs, x, y - (cell - glyphs.height) / 2);
                }
            }
        }
    }

    private void drawHudText() {
        var b = combat.balance();
        var body = game.fonts.body;
        barLabel(body, t("topbar.hp", combat.playerHp(), b.maxHp()), GRID_X, 104, GRID_W, 24);
        barLabel(body, t("hud.faith", combat.mana(), b.manaCap()), GRID_X, 70, GRID_W, 24);
        if (combat.shield() > 0) {
            game.sprites.draw(game.batch, SpriteNames.ICON_SHIELD, GRID_X + GRID_W - 64, 108, 1);
            text(body, Palette.TEXT, Integer.toString(combat.shield()), GRID_X + GRID_W - 44, 124);
        }

        var base = foe.isBoss() ? SpriteNames.enemy(foe.id(), combat.phase()) : SpriteNames.enemy(foe.id());
        var portrait = ((int) (idleTime / IDLE_FRAME_SECONDS) & 1) == 1 ? SpriteNames.idleFrame(base) : base;
        if (enemyFlash > 0) game.batch.setColor(1f, 0.35f, 0.35f, 1f);
        game.sprites.draw(game.batch, portrait, RIGHT_X, 572, 3);
        game.batch.setColor(Color.WHITE);
        textFit(game.fonts.large, Palette.TEXT, enemyName(), ENEMY_X, 664, ENEMY_W, Align.left);
        var trait = foe.isBoss() ? t("hud.trial", combat.phase(), combat.phaseCount()) + " - " + traitText() : traitText();
        textWrapped(game.fonts.small, Palette.TEXT_DIM, trait, ENEMY_X, 634, ENEMY_W);
        SlotArt.icon(game.batch, game.sprites, ActionType.ATTACK, ENEMY_X + 8, 602, 16);
        text(body, Palette.HP, Integer.toString(combat.enemyDamage()), ENEMY_X + 24, 610);
        text(game.fonts.small, Palette.TEXT, counterText(), ENEMY_X + 88, 606);
        barLabel(body, t("hud.enemyHp", combat.enemyHp(), combat.enemyMaxHp()), ENEMY_X, 568, ENEMY_W, 24);

        drawPreview();
        for (var p : popups) {
            float fade = 1 - p.age / POPUP_SECONDS;
            var font = game.fonts.large;
            glyphs.setText(font, p.text);
            float x = p.x - glyphs.width / 2;
            float y = p.y + p.age * 50;
            font.setColor(0, 0, 0, fade);
            font.draw(game.batch, p.text, x + 2, y - 2);
            font.setColor(p.color.r, p.color.g, p.color.b, fade);
            font.draw(game.batch, p.text, x, y);
        }

        if (tutorial != null) return;
        float y = 196;
        boolean first = true;
        for (var line : log) {
            if (y - 8 < 66 + PAD) break;
            float h = textWrapped(game.fonts.small, first ? Palette.TEXT : Palette.TEXT_DIM, line, IN_X, y, IN_W);
            y -= Math.max(18, h + 7);
            first = false;
        }
    }

    private void drawActionButtons() {
        var opts = options();
        for (int i = 0; i < opts.size(); i++) {
            var bnd = opts.get(i).bounds();
            var a = actions.get(i);
            game.batch.setColor(opts.get(i).enabled() ? Color.WHITE : Color.DARK_GRAY);
            game.sprites.draw(game.batch, a.sprite(), bnd.x + 6, bnd.y + 14, 2);
            game.batch.setColor(Color.WHITE);
            text(game.fonts.small, Palette.ACTIVE, Integer.toString(i + 1), bnd.x + 6, bnd.y + bnd.height - 4);
            textWrapped(game.fonts.small, opts.get(i).enabled() ? Palette.TEXT : Palette.TEXT_DIM, a.label(),
                    bnd.x + 42, bnd.y + bnd.height - 8, BUTTON_W - 44);
        }
        if (opts.isEmpty()) text(game.fonts.small, Palette.TEXT_DIM, t("combat.noActions"), GRID_X, 40);
    }

    private String counterText() {
        int n = combat.counter();
        return n == 1 ? t("hud.counter.one") : t("hud.counter", n);
    }

    private void drawPreview() {
        var p = combat.puzzle();
        var slot = p.activeSlot();
        if (slot == null || combat.outcome() != Outcome.ONGOING) return;
        String text;
        if (p.isSolved(slot)) {
            text = t("preview.solved", label(slot));
        } else {
            text = t("preview", label(slot), t("action." + slot.type()), combat.preview(slot), t("unit." + slot.type()));
            if (p.crossesCritical(slot)) text += " " + t("preview.critical");
        }
        textFit(game.fonts.body, Palette.TEXT, text, RIGHT_X + 30, 257, IN_X + IN_W - (RIGHT_X + 30), Align.left);
        int crossings = p.solvedCells(slot);
        String detail = !p.isSolved(slot) && crossings > 0
                ? t("preview.crossings", crossings)
                : t(p.canSubmit() ? "preview.ready" : "preview.notReady");
        text(game.fonts.small, Palette.TEXT_DIM, detail, RIGHT_X + 30, 234);
    }

    private void drawClueText() {
        text(clueFont, Palette.TEXT_DIM, t("clues.across"), IN_X, headerY[Direction.ACROSS.ordinal()]);
        text(clueFont, Palette.TEXT_DIM, t("clues.down"), IN_X, headerY[Direction.DOWN.ordinal()]);
        for (var row : clueRows) {
            var b = row.bounds();
            var color = combat.puzzle().isSolved(row.slot()) ? Palette.TEXT_DIM : Palette.TEXT;
            glyphs.setText(row.font(), row.text(), color, CLUE_TEXT_W, Align.left, true);
            row.font().draw(game.batch, glyphs, b.x + 34, b.y + b.height - row.textInset());
        }
    }

    @Override
    protected void drawOverlay() {
        if (combat.outcome() == Outcome.ONGOING) {
            if (tutorial != null) drawTutorialPrompt();
            return;
        }
        var s = game.shapes;
        boolean won = combat.outcome() == Outcome.VICTORY;
        var title = won ? t("end.victory", enemyName()) : t("end.defeat");
        glyphs.setText(game.fonts.large, title);
        float bannerW = glyphs.width + 96;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        s.begin(ShapeRenderer.ShapeType.Filled);
        s.setColor(Palette.OVERLAY);
        s.rect(0, 0, W, H);
        chrome.panel(s, 240, 230, 800, 270);
        chrome.banner(s, W / 2, 500, bannerW, 44);
        drawOptionShapes(s);
        s.end();
        game.batch.begin();
        chrome.flush(game.batch);
        game.fonts.large.setColor(Palette.PARCHMENT_INK);
        game.fonts.large.draw(game.batch, title, 0, 500 + 12, W, Align.center, false);
        if (won) {
            glyphs.setText(game.fonts.body, resultText, Palette.ACTIVE, 740, Align.center, true);
            game.fonts.body.draw(game.batch, glyphs, (W - 740) / 2, 466);
        }
        drawOptionText();
        game.batch.end();
    }

    private void drawTutorialPrompt() {
        var s = game.shapes;
        float x = PANEL_X;
        float w = PANEL_W;
        glyphs.setText(game.fonts.body, t("tutorial." + tutorial.step), Palette.TEXT, w - 2 * PAD, Align.left, true);
        float h = glyphs.height + 56;
        float y = 210 - h;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        s.begin(ShapeRenderer.ShapeType.Filled);
        chrome.panel(s, x, y, w, h, Palette.ACTIVE);
        s.end();
        game.batch.begin();
        chrome.flush(game.batch);
        game.fonts.body.draw(game.batch, glyphs, x + PAD, y + h - 16);
        text(game.fonts.small, Palette.TEXT_DIM, t("tutorial.skip"), x + PAD, y + 18);
        game.batch.end();
    }

    /**
     * Guided first fight (spec §3.7): typing and navigation, word colors and actions, the enemy counter,
     * then what a wrong guess costs. Each prompt advances on the player's own action.
     */
    private final class Tutorial {
        private int step;
        private int movesInStep;

        void onTyped() {
            if (step == 0) step = 1;
        }

        void onMove(List<CombatEvent> events) {
            movesInStep++;
            boolean wrong = events.stream().anyMatch(e -> e instanceof CombatEvent.WordWrong);
            boolean attacked = events.stream().anyMatch(e -> e instanceof CombatEvent.EnemyAttack);
            switch (step) {
                case 0, 1 -> advance(2);
                case 2 -> {
                    if (attacked || movesInStep >= 2) advance(3);
                }
                case 3 -> {
                    if (wrong || movesInStep >= 2) advance(4);
                }
                default -> { }
            }
            if (step >= 4) endTutorial();
        }

        private void advance(int next) {
            step = next;
            movesInStep = 0;
        }
    }
}
