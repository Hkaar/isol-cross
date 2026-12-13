// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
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
import com.isolscross.combat.PotionType;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.map.NodeType;
import com.isolscross.items.SkillId;
import com.isolscross.puzzle.ActionType;
import com.isolscross.puzzle.Direction;
import com.isolscross.puzzle.GridGeometry;
import com.isolscross.puzzle.PuzzleEngine;
import com.isolscross.puzzle.Slot;
import com.isolscross.save.RecordStore;
import com.isolscross.ui.art.Effects;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.art.Vfx;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Card;
import com.isolscross.ui.kit.Column;
import com.isolscross.ui.kit.Hud;
import com.isolscross.ui.kit.Modal;
import com.isolscross.ui.kit.Panel;
import com.isolscross.ui.kit.StatBar;
import com.isolscross.ui.kit.Theme;
import com.isolscross.ui.kit.TopBar;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Combat: crossword grid, clues, enemy portrait and counter, hazards, potions, skills and
 * hints, event log, and the guided first fight's prompts (spec §3, §3.7, §3.8, §4.7).
 */
public final class CombatScreen extends BaseScreen {
    private static final Box LEFT = new Box(Theme.MARGIN, Theme.MARGIN, 576, 628);
    private static final Box RIGHT = new Box(616, Theme.MARGIN, 640, 628);
    private static final float SKILL_W = 184;
    private static final float SKILL_H = 72;
    private static final float SKILL_GAP = Theme.SPACE_M;
    private static final float LOG_LINES = 3;
    private static final int LOG_KEEP = 8;
    private static final float HEADER_H = 150;
    private static final float PORTRAIT = 96;
    private static final float PREVIEW_H = 84;
    private static final float FLASH_SECONDS = 0.6f;
    private static final float BAR_H = 28;
    /** Clue text starts this far right of the row edge, after its type icon. */
    private static final float CLUE_TEXT_INSET = 32;
    /** Bottom of the lower panel: skill bar top plus the gutter. */
    private static final float LOWER_BOTTOM = Theme.MARGIN + SKILL_H + Theme.GUTTER;
    private static final Box CLUE_PANEL = new Box(RIGHT.x(), RIGHT.y(), RIGHT.w(),
            RIGHT.top() - HEADER_H - Theme.GUTTER - RIGHT.y());

    private final Foe foe;
    private final boolean practice;
    private final CombatManager combat;
    private final Deque<String> log = new ArrayDeque<>();
    private final List<ClueRow> clueRows = new ArrayList<>();
    private final float[] headerTop = new float[Direction.values().length];
    private Tutorial tutorial;
    private int gridNumber = 1;
    private int[][] numbers;
    private PuzzleEngine shownPuzzle;
    private Slot flashSlot;
    private float flashTime;
    private String resultText = "";
    private final List<Popup> popups = new ArrayList<>();
    private final Effects effects = new Effects();
    private final List<Action> actions = new ArrayList<>();
    private float shakeTime;
    private float enemyFlash;
    private float idleTime;
    private float playerFlash;
    private final ManualClock clock = new ManualClock();

    private static final float POPUP_SECONDS = 1.1f;
    private static final float SHAKE_SECONDS = 0.35f;
    private static final float HIT_FLASH_SECONDS = 0.25f;
    private static final float IDLE_FRAME_SECONDS = 0.5f;

    /** A floating number that drifts and fades from where its effect landed. */
    private static final class Popup {
        final String text;
        final Color color;
        final float x;
        final float y;
        final float drift;
        float age;

        Popup(String text, Color color, float x, float y, float drift) {
            this.text = text;
            this.color = color;
            this.x = x;
            this.y = y;
            this.drift = drift;
        }
    }

    private record ClueRow(Slot slot, String text, Rectangle bounds, float pad) {}

    /** A skill button; {@code sprite} is its icon. */
    private record Action(String sprite, String label, int cost) {}

    private final Modal endModal;
    /**
     * @param tutorial show the guided-fight prompts
     * @param practice a replay from the menu: no rewards, score, or save; returns to the menu
     */
    public CombatScreen(IsolsCross game, Foe foe, boolean tutorial, boolean practice) {
        super(game);
        endModal = new Modal(options(), nav());
        this.foe = foe;
        this.practice = practice;
        var run = game.run();
        combat = new CombatManager(new CombatSetup(game.balance, foe, game.library(), run.rng(), run.hp(),
                practice ? 0 : run.takePendingBurnTiles(), run.difficultyTiers(), run.loadout(), game.itemRules,
                game.clueBank, run.difficulty(), clock));
        shownPuzzle = combat.puzzle();
        numbers = GridGeometry.numberGrid(shownPuzzle.encounter().layout());
        if (tutorial) this.tutorial = new Tutorial();
        rebuildActions();
        report(combat.openingEvents());
        tip(foe.isBoss() ? "node.BOSS" : foe.tier() == EnemyTier.STANDARD ? "node.COMBAT" : "node.ELITE");
        if (foe.tier() == EnemyTier.MIMIC) tip("mimic");
        tipGridHazards();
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

    @Override
    protected int shownFaith() {
        return combat.mana();
    }

    @Override
    protected int shownMaxFaith() {
        return combat.balance().manaCap();
    }

    @Override
    protected int shownShield() {
        return combat.shield();
    }

    @Override
    protected boolean onPotionClicked(int index) {
        if (combat.outcome() != Outcome.ONGOING) return true;
        var potion = game.run().potions().get(index);
        game.run().removePotion(index);
        afterMove(combat.drink(potion));
        return true;
    }

    @Override
    protected String potionUseHint(PotionType type) {
        return t("potion.use.combat");
    }

    @Override
    protected boolean modalShowing() {
        return combat.outcome() != Outcome.ONGOING;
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
        for (var skill : combat.skills()) {
            addOption(t("skill." + skill), combat.skillBlocker(skill).isEmpty(), () -> useSkill(skill));
            actions.add(new Action(SpriteNames.skill(skill), t("skill.short." + skill), combat.skillCost(skill)));
        }
    }

    private void useSkill(SkillId skill) {
        if (combat.outcome() != Outcome.ONGOING) return;
        afterMove(combat.useSkill(skill));
    }

    private void submit() {
        afterMove(combat.submit());
    }

    private void afterMove(List<CombatEvent> events) {
        report(events);
        if (!practice) game.run().setHp(combat.playerHp());
        if (combat.puzzle() != shownPuzzle) {
            shownPuzzle = combat.puzzle();
            gridNumber++;
            numbers = GridGeometry.numberGrid(combat.puzzle().encounter().layout());
            flashSlot = null;
            tipGridHazards();
        }
        if (tutorial != null && !events.isEmpty()) tutorial.onMove(events);
        switch (combat.outcome()) {
            case ONGOING -> rebuildActions();
            case VICTORY -> win();
            case DEFEAT -> {
                clearOptions();
                endTutorial();
                if (!practice) game.loseRun(foe.id());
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
                    if (!practice) {
                        game.recordSolve(new RecordStore.SolveEntry(game.run().floor(), w.puzzleId(),
                                w.slot().direction(), w.slot().number(), w.seconds(), w.wrongGuesses(), w.hints(),
                                w.swift()));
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
        float enemyX = RIGHT.x() + 48;
        float enemyY = RIGHT.top();
        float hpX = TopBar.HP_X + 22 + 3.5f * 16;
        float faithX = TopBar.FAITH_X + 22 + 2.5f * 16;
        float shieldX = TopBar.SHIELD_X + 22 + 16;
        float ex = headerBox().x() + PORTRAIT / 2;
        float ey = headerBox().cy();
        switch (e) {
            case CombatEvent.WordCompleted w -> {
                game.audio.play(Audio.Sfx.CORRECT);
                switch (w.slot().type()) {
                    case ATTACK -> {
                        effects.play(Vfx.slashFor(w.slot().length()), ex, ey, 2);
                        if (w.critical()) effects.play(Vfx.SWORD_OF_JUSTICE, ex, ey, 2);
                        popup("-" + w.applied(), Palette.HP, enemyX, enemyY);
                        enemyFlash = HIT_FLASH_SECONDS;
                        game.audio.play(Audio.Sfx.ENEMY_HIT);
                    }
                    case RECOVER -> {
                        if (w.applied() > 0) {
                            popupFromTopBar("+" + w.applied() + " " + t("unit.RECOVER"), Palette.of(ActionType.RECOVER), hpX);
                            effects.play(Vfx.HEAL, hpX, 700, 1);
                        }
                        game.audio.play(Audio.Sfx.HEAL);
                    }
                    case MANA -> {
                        if (w.applied() > 0) {
                            popupFromTopBar("+" + w.applied() + " " + t("unit.MANA"), Palette.FAITH, faithX);
                            effects.play(Vfx.HOLY_NOVA, faithX, 700, 1);
                        }
                        game.audio.play(Audio.Sfx.FAITH);
                    }
                }
            }
            case CombatEvent.WordWrong w -> game.audio.play(Audio.Sfx.WRONG);
            case CombatEvent.BrainFreeze b -> {
                if (b.effect() == BrainFreezeRule.Effect.ENEMY_HEAL) popup("+" + b.amount(), Palette.of(ActionType.RECOVER), enemyX, enemyY);
            }
            case CombatEvent.BurnTriggered b -> {
                popupFromTopBar("-" + b.damage(), Palette.BURN, hpX);
                playerFlash = HIT_FLASH_SECONDS;
                shakeTime = SHAKE_SECONDS / 2;
                game.audio.play(Audio.Sfx.BURN);
            }
            case CombatEvent.CellLocked l -> game.audio.play(Audio.Sfx.LOCK);
            case CombatEvent.PotionDrunk p -> {
                switch (p.potion()) {
                    case HEALING -> effects.play(Vfx.HEAL, hpX, 700, 1);
                    case MANA -> effects.play(Vfx.HOLY_NOVA, faithX, 700, 1);
                    case REVEAL -> { } // the LetterRevealed event plays its own effect
                }
                game.audio.play(Audio.Sfx.POTION);
            }
            case CombatEvent.ShieldGained g -> {
                popupFromTopBar("+" + g.amount() + " " + t("popup.shield"), Palette.SHIELD, shieldX);
                effects.play(Vfx.HOLY_SHIELD, shieldX, 700, 1);
            }
            case CombatEvent.PassiveHealed h -> {
                popupFromTopBar("+" + h.amount() + " " + t("unit.RECOVER"), Palette.of(ActionType.RECOVER), hpX);
                effects.play(Vfx.HEAL, hpX, 700, 1);
            }
            case CombatEvent.SkillUsed s -> {
                if (s.skill() == SkillId.CROSS_SLASH) effects.play(Vfx.HEAVENS_FURY, ex, ey, 1);
                game.audio.play(Audio.Sfx.SKILL);
            }
            case CombatEvent.LetterRevealed l -> {
                var at = cellCentre(l.cell());
                effects.play(Vfx.SMITE, at[0], at[1], 1);
            }
            case CombatEvent.SplashDamage s -> {
                effects.play(Vfx.HOLY_SLASH_C, ex, ey, 2);
                popup("-" + s.damage(), Palette.HP, enemyX, enemyY);
                enemyFlash = HIT_FLASH_SECONDS;
                game.audio.play(Audio.Sfx.ENEMY_HIT);
            }
            case CombatEvent.PhaseCleared p -> {
                effects.play(Vfx.HOLY_NOVA, ex, ey, 2);
                shakeTime = SHAKE_SECONDS;
                game.audio.play(Audio.Sfx.PHASE);
            }
            case CombatEvent.EnemyAttack a -> {
                int taken = a.damage() - a.absorbed();
                popupFromTopBar("-" + taken, Palette.WRONG, hpX);
                playerFlash = HIT_FLASH_SECONDS;
                shakeTime = SHAKE_SECONDS;
                game.audio.play(Audio.Sfx.PLAYER_HIT);
            }
            case CombatEvent.Victory v -> {
                effects.play(Vfx.HEAVENS_FURY, ex, ey, 2);
                game.audio.play(Audio.Sfx.VICTORY);
            }
            case CombatEvent.Defeat d -> game.audio.play(Audio.Sfx.DEFEAT);
            default -> { }
        }
    }

    /** Centre of a grid cell in screen coordinates, for the current puzzle layout. */
    private float[] cellCentre(PuzzleEngine.Cell c) {
        var p = combat.puzzle();
        var area = gridArea();
        float cell = cellSize(area, p.rows(), p.cols());
        return new float[] {
            gridLeft(area, p.cols(), cell) + (c.col() + 0.5f) * cell,
            gridTop(area, p.rows(), cell) - (c.row() + 0.5f) * cell
        };
    }

    private void popup(String text, Color color, float x, float y) {
        popups.add(new Popup(text, color, x, y, 50));
    }

    /** A popup that falls from a top-bar readout; x is the readout's centre. */
    private void popupFromTopBar(String text, Color color, float x) {
        popups.add(new Popup(text, color, x, 664, -50));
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
        while (log.size() > LOG_KEEP) log.removeLast();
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
        rebuildActions();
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
        if (combat.outcome() == Outcome.ONGOING) rebuildActions();
        return true;
    }

    @Override
    protected boolean onTouch(float x, float y) {
        if (combat.outcome() != Outcome.ONGOING) return false;
        var p = combat.puzzle();
        var area = gridArea();
        float cell = cellSize(area, p.rows(), p.cols());
        float left = gridLeft(area, p.cols(), cell);
        float top = gridTop(area, p.rows(), cell);
        int c = (int) Math.floor((x - left) / cell);
        int r = (int) Math.floor((top - y) / cell);
        if (x >= left && y <= top && r < p.rows() && c < p.cols()) {
            p.select(r, c);
            rebuildActions();
            return true;
        }
        for (var row : clueRows) {
            if (row.bounds().contains(x, y)) {
                p.selectSlot(row.slot());
                rebuildActions();
                return true;
            }
        }
        return false;
    }

    static float cellSize(Box area, int rows, int cols) {
        return (float) Math.floor(Math.min(88, Math.min((area.w() - 20) / cols, (area.h() - 20) / rows)));
    }

    static float gridLeft(Box area, int cols, float cell) {
        return area.x() + (float) Math.floor((area.w() - cols * cell) / 2);
    }

    static float gridTop(Box area, int rows, float cell) {
        return area.top() - (float) Math.floor((area.h() - rows * cell) / 2);
    }

    /** The grid's area above a lower panel whose content is {@code lowerContentH} tall. */
    static Box gridArea(float lowerContentH) {
        float lowerTop = LOWER_BOTTOM + lowerContentH + 2 * Theme.PANEL_PAD;
        float bottom = lowerTop + Theme.GUTTER;
        return new Box(LEFT.x(), bottom, LEFT.w(), LEFT.top() - bottom);
    }

    private float logContentH() {
        var body = game.fonts.body;
        return ui.cap(body) + (LOG_LINES - 1) * ui.lineH(body);
    }

    private float tutorialContentH() {
        var body = game.fonts.body;
        float w = LEFT.w() - 2 * Theme.PANEL_PAD;
        return ui.wrappedHeight(body, t("tutorial." + tutorial.step), w) + Theme.BLOCK_GAP
                + ui.wrappedHeight(body, t("tutorial.skip"), w);
    }

    private float lowerContentH() {
        return tutorial != null ? tutorialContentH() : logContentH();
    }

    private Box gridArea() {
        return gridArea(lowerContentH());
    }

    private Panel lowerPanel() {
        float h = lowerContentH() + 2 * Theme.PANEL_PAD;
        var panel = new Panel(new Box(LEFT.x(), LOWER_BOTTOM, LEFT.w(), h));
        return tutorial != null ? panel.border(Palette.ACTIVE) : panel;
    }

    private Box skillBar() {
        return new Box(LEFT.x(), LEFT.y(), LEFT.w(), SKILL_H);
    }

    private Box cluePreview() {
        return CLUE_PANEL.inset(Theme.PANEL_PAD).takeBottom(PREVIEW_H);
    }

    private Box clueZone() {
        return CLUE_PANEL.inset(Theme.PANEL_PAD).dropBottom(PREVIEW_H + 2 * Theme.SPACE_S + 2);
    }

    @Override
    protected void update(float delta) {
        // Combat time stops with the pause menu (update isn't called) and while a tooltip is open.
        if (!tipShowing()) clock.advance(delta);
        flashTime = Math.max(0, flashTime - delta);
        shakeTime = Math.max(0, shakeTime - delta);
        enemyFlash = Math.max(0, enemyFlash - delta);
        idleTime += delta;
        playerFlash = Math.max(0, playerFlash - delta);
        for (var p : popups) p.age += delta;
        popups.removeIf(p -> p.age >= POPUP_SECONDS);
        effects.update(delta);
        layoutClues();
        var opts = options();
        if (combat.outcome() == Outcome.ONGOING) {
            for (int i = 0; i < opts.size(); i++) {
                new Box(LEFT.x() + i * (SKILL_W + SKILL_GAP), LEFT.y(), SKILL_W, SKILL_H).into(opts.get(i).bounds());
            }
        } else {
            boolean won = combat.outcome() == Outcome.VICTORY;
            endModal.layout(ui, won ? t("end.victory", enemyName()) : t("end.defeat"), won ? resultText : "",
                    Palette.ACTIVE, true, "", 640, 800);
        }
    }

    /**
     * Measures clue rows, trying five layouts until one fits: full text; solved clues compact; other clues cut
     * to one line; tighter rows; the active clue cut to two lines. The last layout stays if even it overflows.
     */
    private void layoutClues() {
        var zone = clueZone();
        for (int attempt = 0; attempt < 5; attempt++) {
            if (layoutClues(zone, attempt)) return;
        }
    }

    private boolean layoutClues(Box zone, int attempt) {
        clueRows.clear();
        var body = game.fonts.body;
        var p = combat.puzzle();
        var active = p.activeSlot();
        boolean compactSolved = attempt >= 1;
        boolean clampOthers = attempt >= 2;
        float gap = attempt >= 3 ? Theme.SPACE_XS : Theme.SPACE_S;
        float compactPad = attempt >= 3 ? Theme.SPACE_XS : Theme.SPACE_S;
        float textW = zone.w() - CLUE_TEXT_INSET;
        float y = zone.top();
        for (var dir : Direction.values()) {
            headerTop[dir.ordinal()] = y;
            y -= ui.cap(body) + Theme.SPACE_XS + 2 + gap;
            for (var slot : p.slots()) {
                if (slot.direction() != dir) continue;
                String text;
                if (p.isSolved(slot) && compactSolved) {
                    text = slot.number() + ". " + slot.answer() + " " + t("clues.solved");
                } else {
                    text = slot.number() + ". " + p.clueOf(slot) + " (" + slot.length() + ")";
                    if (p.isSolved(slot)) text += " " + t("clues.solved");
                }
                boolean isActive = slot.equals(active);
                if (isActive ? attempt >= 4 : clampOthers) text = ui.clampLines(body, text, textW, isActive ? 2 : 1);
                float pad = isActive ? Theme.SPACE_S : compactPad;
                float h = ui.wrappedHeight(body, text, textW) + 2 * pad;
                clueRows.add(new ClueRow(slot, text, new Rectangle(zone.x(), y - h, zone.w(), h), pad));
                y -= h + gap;
            }
        }
        return y + gap >= zone.y();
    }

    private Card skillCard(int i) {
        var o = options().get(i);
        var a = actions.get(i);
        boolean lit = o.enabled() && (i == selectedOption() || o.bounds().contains(pointer()));
        var frame = !o.enabled() ? Card.Frame.BUTTON_DISABLED : lit ? Card.Frame.BUTTON_ACTIVE : Card.Frame.BUTTON;
        var card = new Card(new Box(o.bounds().x, o.bounds().y, o.bounds().width, o.bounds().height))
                .frame(frame).pad(Theme.COMPACT_PAD)
                .icon(a.sprite(), 3).iconTint(o.enabled() ? Color.WHITE : Color.DARK_GRAY)
                .title(a.label(), o.enabled() ? Palette.TEXT : Palette.TEXT_DIM, 1)
                .footer(Integer.toString(a.cost()), o.enabled() ? Palette.FAITH : Palette.TEXT_DIM,
                        SpriteNames.ICON_FAITH, Integer.toString(i + 1), Palette.ACTIVE);
        return card;
    }

    @Override
    protected void drawUnder() {
        var p = combat.puzzle();
        var area = gridArea();
        float cell = cellSize(area, p.rows(), p.cols());
        float left = gridLeft(area, p.cols(), cell);
        float top = gridTop(area, p.rows(), cell);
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

    private Box headerBox() {
        return new Box(RIGHT.x(), RIGHT.top() - HEADER_H, RIGHT.w(), HEADER_H);
    }

    private float infoX() {
        return RIGHT.x() + PORTRAIT + Theme.GUTTER;
    }

    private float infoW() {
        return RIGHT.right() - infoX();
    }

    private String traitLine() {
        return foe.isBoss() ? t("hud.trial", combat.phase(), combat.phaseCount()) + " - " + traitText() : traitText();
    }

    /** The enemy header's rows, top-down; shapes and text share one layout. */
    private record Rows(Box name, Box trait, String traitShown, Box intent, Box bar) {}

    private Rows headerRows() {
        var body = game.fonts.body;
        var col = new Column(infoX(), RIGHT.top(), infoW());
        var name = col.next(ui.cap(game.fonts.large));
        col.gap(Theme.SPACE_S);
        var traitShown = ui.clampLines(body, traitLine(), infoW(), 2);
        var trait = col.next(Math.max(ui.wrappedHeight(body, traitShown, infoW()), ui.cap(body)));
        col.gap(Theme.SPACE_S);
        var intent = col.next(ui.cap(body));
        col.gap(Theme.SPACE_S);
        var bar = col.next(BAR_H);
        return new Rows(name, trait, traitShown, intent, bar);
    }

    private StatBar enemyBar(Rows rows) {
        return new StatBar(rows.bar(), (float) combat.enemyHp() / combat.enemyMaxHp(), Palette.HP,
                t("hud.enemyHp", combat.enemyHp(), combat.enemyMaxHp()));
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        new Panel(CLUE_PANEL).shapes(ui);
        lowerPanel().shapes(ui);
        drawGrid(s);
        drawBars(s);
        drawClueShapes(s);
        if (combat.outcome() == Outcome.ONGOING) {
            for (int i = 0; i < options().size(); i++) skillCard(i).shapes(ui);
        }
    }

    private void drawGrid(ShapeRenderer s) {
        var p = combat.puzzle();
        var area = gridArea();
        float cell = cellSize(area, p.rows(), p.cols());
        float left = gridLeft(area, p.cols(), cell);
        float top = gridTop(area, p.rows(), cell);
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
        var area = gridArea();
        float cell = cellSize(area, p.rows(), p.cols());
        float left = gridLeft(area, p.cols(), cell);
        float top = gridTop(area, p.rows(), cell);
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
        if (playerFlash > 0) {
            s.setColor(1, 1, 1, playerFlash / HIT_FLASH_SECONDS * 0.6f);
            s.rect(0, Theme.TOP_BAR_Y, TopBar.HP_X + TopBar.HP_WIDTH, Theme.TOP_BAR_H);
        }
        var rows = headerRows();
        enemyBar(rows).shapes(ui);
        // Counter pips: filled = moves left before the enemy acts.
        int interval = foe.isBoss() ? foe.phases().get(combat.phase() - 1).interval() : foe.interval();
        for (int i = 0; i < interval; i++) {
            float cx = RIGHT.right() - 10 - i * 22;
            s.setColor(Palette.BAR_BACK);
            s.circle(cx, rows.intent().cy(), 8, 20);
            if (i < combat.counter()) {
                s.setColor(Palette.ACTIVE);
                s.circle(cx, rows.intent().cy(), 5, 20);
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
        var body = game.fonts.body;
        var active = combat.puzzle().activeSlot();
        for (var row : clueRows) {
            var b = row.bounds();
            if (row.slot().equals(active)) game.skin.draw(game.batch, UiSkin.BUTTON_ACTIVE, b.x, b.y, b.width, b.height);
        }
        drawGridIcons();
        drawRules();
        var rows = headerRows();
        enemyBar(rows).text(ui);
        drawGridText();
        drawHeaderText(rows);
        drawClueText();
        drawPreview();
        effects.draw(game.sprites, game.batch);
        drawPopups();
        drawLowerText();
        if (combat.outcome() == Outcome.ONGOING) {
            if (options().isEmpty()) {
                var bar = skillBar();
                ui.textWrapped(body, Palette.TEXT_DIM, t("combat.noSkills"), bar.x(), bar.top(), bar.w());
            }
            for (int i = 0; i < options().size(); i++) skillCard(i).text(ui);
        }
    }

    /** Rules are drawn in the batch pass: skinned panels are flushed after the shapes pass and would cover them. */
    private void drawRules() {
        var zone = clueZone();
        var preview = cluePreview();
        game.batch.setColor(Palette.FRAME);
        var px = game.sprites.pixel();
        game.batch.draw(px, preview.x(), preview.top() + Theme.SPACE_S, preview.w(), 2);
        for (var dir : Direction.values()) {
            float ruleY = headerTop[dir.ordinal()] - ui.cap(game.fonts.body) - Theme.SPACE_XS - 2;
            game.batch.draw(px, zone.x(), ruleY, zone.w(), 2);
        }
        game.batch.setColor(Color.WHITE);
    }

    private void drawGridText() {
        var p = combat.puzzle();
        var area = gridArea();
        float cell = cellSize(area, p.rows(), p.cols());
        float left = gridLeft(area, p.cols(), cell);
        float top = gridTop(area, p.rows(), cell);
        var letterFont = cell >= 60 ? game.fonts.title : game.fonts.large;
        int markScale = cell >= 64 ? 2 : 1;
        for (int r = 0; r < p.rows(); r++) {
            for (int c = 0; c < p.cols(); c++) {
                if (p.isBlack(r, c)) continue;
                float x = left + c * cell;
                float y = top - r * cell;
                if (numbers[r][c] > 0) {
                    ui.text(game.fonts.cellLabel, Palette.LETTER_LOCKED, Integer.toString(numbers[r][c]), x + 4, y - 4);
                }
                if (p.isCritical(r, c)) ui.sprite(SpriteNames.TILE_CRITICAL, x + 3, y - cell + 3, markScale);
                if (p.hasBurn(r, c)) {
                    float burnY = y - cell + 3 + (p.isCritical(r, c) ? 12 * markScale + 1 : 0);
                    ui.sprite(SpriteNames.TILE_BURN, x + 3, burnY, markScale);
                }
                if (p.lockMoves(r, c) > 0) {
                    ui.sprite(SpriteNames.TILE_LOCK, x + cell / 2 - 12, y - cell / 2 - 12, 2);
                    ui.text(game.fonts.cellLabel, Palette.CELL, Integer.toString(p.lockMoves(r, c)), x + cell / 2 + 14,
                            y - cell / 2 + 6);
                }
                char ch = p.entry(r, c);
                if (ch != 0) {
                    var color = p.isSolvedCell(r, c) ? Palette.LETTER_LOCKED
                            : p.isRevealed(r, c) ? Palette.LETTER_REVEALED : Palette.LETTER_TYPED;
                    ui.glyphs.setText(letterFont, String.valueOf(ch), color, cell, Align.center, false);
                    letterFont.draw(game.batch, ui.glyphs, x, y - (cell - ui.glyphs.height) / 2);
                }
            }
        }
    }

    private void drawHeaderText(Rows rows) {
        var body = game.fonts.body;
        var base = foe.isBoss() ? SpriteNames.enemy(foe.id(), combat.phase()) : SpriteNames.enemy(foe.id());
        var portrait = ((int) (idleTime / IDLE_FRAME_SECONDS) & 1) == 1 ? SpriteNames.idleFrame(base) : base;
        var head = headerBox();
        ui.sprite(portrait, head.x(), head.y() + (HEADER_H - PORTRAIT) / 2, 3,
                enemyFlash > 0 ? new Color(1f, 0.35f, 0.35f, 1f) : Color.WHITE);
        ui.textFit(game.fonts.large, Palette.TEXT, enemyName(), infoX(), rows.name().top(), infoW(), Align.left);
        ui.textWrapped(body, Palette.TEXT_DIM, rows.traitShown(), rows.trait().x(), rows.trait().top(), rows.trait().w());
        ui.hover(rows.trait(), enemyName(), traitLine());
        var intent = rows.intent();
        SlotArt.icon(game.batch, game.sprites, ActionType.ATTACK, intent.x() + 8, intent.cy(), 16);
        float dx = intent.x() + 16 + Theme.SPACE_XS;
        String damage = Integer.toString(combat.enemyDamage());
        ui.label(body, Palette.HP, damage, new Box(dx, intent.y(), intent.w(), intent.h()), Align.left);
        float cx = dx + ui.textWidth(body, damage) + Theme.SPACE_L;
        ui.label(body, Palette.TEXT, counterText(), new Box(cx, intent.y(), intent.w(), intent.h()), Align.left);
    }

    private void drawPopups() {
        for (var p : popups) {
            float fade = 1 - p.age / POPUP_SECONDS;
            var font = game.fonts.large;
            ui.glyphs.setText(font, p.text);
            float x = p.x - ui.glyphs.width / 2;
            float y = p.y + p.age * p.drift;
            font.setColor(0, 0, 0, fade);
            font.draw(game.batch, p.text, x + 2, y - 2);
            font.setColor(p.color.r, p.color.g, p.color.b, fade);
            font.draw(game.batch, p.text, x, y);
        }
    }

    /** The log panel, or the guided fight's prompt in its place. */
    private void drawLowerText() {
        var body = game.fonts.body;
        var c = lowerPanel().content(ui);
        if (tutorial != null) {
            float h = ui.textWrapped(body, Palette.TEXT, t("tutorial." + tutorial.step), c.x(), c.top(), c.w());
            ui.textWrapped(body, Palette.TEXT_DIM, t("tutorial.skip"), c.x(), c.top() - h - Theme.BLOCK_GAP, c.w());
            return;
        }
        if (log.isEmpty()) {
            ui.textWrapped(body, Palette.TEXT_DIM, t("log.empty"), c.x(), c.top(), c.w());
            return;
        }
        float y = c.top();
        boolean first = true;
        for (var line : log) {
            ui.glyphs.setText(body, line, first ? Palette.TEXT : Palette.TEXT_DIM, c.w(), Align.left, true);
            if (y - ui.glyphs.height < c.y()) break;
            body.draw(game.batch, ui.glyphs, c.x(), y);
            y -= Math.max(ui.lineH(body), ui.glyphs.height + ui.lineH(body) - ui.cap(body));
            first = false;
        }
    }

    private String counterText() {
        int n = combat.counter();
        return n == 1 ? t("hud.counter.one") : t("hud.counter", n);
    }

    private void drawPreview() {
        var p = combat.puzzle();
        var slot = p.activeSlot();
        if (slot == null || combat.outcome() != Outcome.ONGOING) return;
        var body = game.fonts.body;
        var zone = cluePreview();
        SlotArt.icon(game.batch, game.sprites, slot.type(), zone.x() + 8, zone.top() - ui.cap(body) / 2, 16);
        float tx = zone.x() + 28;
        float tw = zone.w() - 28;
        if (p.isSolved(slot)) {
            ui.textWrapped(body, Palette.TEXT, ui.clampLines(body, t("preview.solved", label(slot)), tw, 2), tx,
                    zone.top(), tw);
            return;
        }
        var text = t("preview", label(slot), t("action." + slot.type()), combat.preview(slot), t("unit." + slot.type()));
        if (p.crossesCritical(slot)) text += " " + t("preview.critical");
        float h = ui.textWrapped(body, Palette.TEXT, ui.clampLines(body, text, tw, 2), tx, zone.top(), tw);
        int crossings = p.solvedCells(slot);
        String detail = crossings > 0
                ? t("preview.crossings", crossings)
                : t(p.canSubmit() ? "preview.ready" : "preview.notReady");
        ui.textWrapped(body, Palette.TEXT_DIM, ui.clampLines(body, detail, tw, 1), tx, zone.top() - h - Theme.BLOCK_GAP, tw);
    }

    private void drawClueText() {
        var body = game.fonts.body;
        var zone = clueZone();
        ui.text(body, Palette.TEXT, t("clues.across"), zone.x(), headerTop[Direction.ACROSS.ordinal()]);
        ui.text(body, Palette.TEXT, t("clues.down"), zone.x(), headerTop[Direction.DOWN.ordinal()]);
        for (var row : clueRows) {
            var b = row.bounds();
            var color = combat.puzzle().isSolved(row.slot()) ? Palette.TEXT_DIM : Palette.TEXT;
            float textTop = b.y + b.height - row.pad();
            SlotArt.icon(game.batch, game.sprites, row.slot().type(), b.x + 16, textTop - ui.cap(body) / 2, 16);
            ui.textWrapped(body, color, row.text(), b.x + CLUE_TEXT_INSET, textTop,
                    b.width - CLUE_TEXT_INSET);
        }
    }

    @Override
    protected void drawOverlay() {
        if (combat.outcome() != Outcome.ONGOING) ui.drawLayer(endModal);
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
