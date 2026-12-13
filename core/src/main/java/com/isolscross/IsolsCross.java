// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.I18NBundle;
import com.badlogic.gdx.utils.JsonReader;
import com.isolscross.combat.Balance;
import com.isolscross.combat.EnemyRoster;
import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.Foe;
import com.isolscross.combat.GameData;
import com.isolscross.items.ItemRules;
import com.isolscross.items.SkillId;
import com.isolscross.map.MapNode;
import com.isolscross.puzzle.ClueBank;
import com.isolscross.puzzle.ContentStore;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.RunRules;
import com.isolscross.run.RunState;
import com.isolscross.save.BestRecords;
import com.isolscross.save.KeyValueStore;
import com.isolscross.save.RecordStore;
import com.isolscross.error.SaveCorruptedException;
import com.isolscross.save.RunSave;
import com.isolscross.save.SaveSlots;
import com.isolscross.ui.Audio;
import com.isolscross.ui.CampfireScreen;
import com.isolscross.ui.ChestScreen;
import com.isolscross.ui.CombatScreen;
import com.isolscross.ui.DifficultyScreen;
import com.isolscross.ui.Fonts;
import com.isolscross.ui.InventoryScreen;
import com.isolscross.ui.MainMenuScreen;
import com.isolscross.ui.MapScreen;
import com.isolscross.ui.Palette;
import com.isolscross.ui.RecordsScreen;
import com.isolscross.ui.RunEndScreen;
import com.isolscross.ui.SaveSlotsScreen;
import com.isolscross.ui.Settings;
import com.isolscross.ui.ShopScreen;
import com.isolscross.ui.SkillChoiceScreen;
import com.isolscross.ui.UiSkin;
import com.isolscross.ui.art.Sprites;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

public class IsolsCross extends Game {
    public SpriteBatch batch;
    public ShapeRenderer shapes;
    public Fonts fonts;
    public Sprites sprites;
    public I18NBundle strings;
    public Settings settings;
    public Audio audio;
    public UiSkin skin;
    public Balance balance;
    public RunRules runRules;
    public ItemRules itemRules;
    public ClueBank clueBank;
    public EnemyRoster roster;
    private ContentStore content;
    private RecordStore records;
    private String tutorialEnemy;
    private String tutorialPuzzle;
    private Preferences saves;
    private SaveSlots saveSlots;

    private long seed;
    /** Slot the live run autosaves to, or 0 when no run is open. */
    private int activeSlot;
    private RunState run;
    private EncounterLibrary library;
    private boolean tutorialPending;
    private boolean practice;
    private boolean runLost;
    /** The live run's row in player.db. */
    private long runId;
    /** Solves of the combat in progress; written once its outcome is final, since a resumed combat replays. */
    private final List<RecordStore.SolveEntry> pendingSolves = new ArrayList<>();
    private BestRecords.Update runUpdate;

    /** @param firstSeed seed for the first new run; each later new run uses the next seed. */
    public IsolsCross(long firstSeed) {
        this.seed = firstSeed;
    }

    @Override
    public void create() {
        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        fonts = new Fonts();
        sprites = new Sprites();
        skin = new UiSkin(sprites, read("data/ui.json"));
        I18NBundle.setSimpleFormatter(true);
        strings = I18NBundle.createBundle(Gdx.files.internal("i18n/strings"));
        settings = new Settings(Gdx.app.getPreferences("isols-cross-settings"),
                Palette.parseSets(read("data/palettes.json")));
        settings.applyDisplay(Gdx.graphics);
        audio = new Audio(settings);
        saves = Gdx.app.getPreferences("isols-cross-saves");
        saveSlots = new SaveSlots(new KeyValueStore() {
            @Override public String get(String key) { return saves.getString(key, null); }
            @Override public void put(String key, String value) { saves.putString(key, value).flush(); }
            @Override public void remove(String key) { saves.remove(key); saves.flush(); }
        });
        saveSlots.migrateLegacy();
        balance = GameData.parseBalance(read("data/balance.json"));
        runRules = RunRules.parse(read("data/run.json"));
        itemRules = ItemRules.parse(read("data/items.json"));
        roster = new EnemyRoster(GameData.parseEnemies(read("data/enemies.json")));
        content = ContentStore.open(contentFile());
        clueBank = new ClueBank(content::clues);
        records = RecordStore.open(Gdx.files.external(".isols-cross/player.db").file().toPath(), Clock.systemUTC());
        var tutorial = new JsonReader().parse(read("data/tutorial.json"));
        tutorialEnemy = tutorial.getString("enemy");
        tutorialPuzzle = tutorial.getString("puzzle_id");
        showMenu();
    }

    public long seed() { return seed; }
    public RunState run() { return run; }
    public EncounterLibrary library() { return library; }

    /**
     * Pause menu exit. A real run is saved first (inside a node this stores the node-entry snapshot, so
     * nothing can be rerolled); a practice fight or a run without its starting skill is just dropped.
     */
    public void quitToMenu() {
        showMenu();
    }

    /** Back to the title menu. A live run is saved to its slot first, then closed so nothing re-saves it. */
    public void showMenu() {
        saveIfActive();
        pendingSolves.clear();
        run = null;
        activeSlot = 0;
        switchTo(new MainMenuScreen(this));
    }

    public SaveSlots.Info slotInfo(int slot) {
        return saveSlots.info(slot);
    }

    /** Deleting a slot abandons its run: the run row is completed with what the save held (spec §5.6). */
    public void deleteSave(int slot) {
        var info = saveSlots.info(slot);
        int floor = 0;
        int score = 0;
        if (info.status() == SaveSlots.Info.Status.RUN) {
            floor = info.run().floor();
            score = RunState.restore(info.run(), runRules).finalScore();
        }
        records.abandonRun(slot, floor, score);
        saveSlots.store(slot).delete();
    }

    /** Descents screen: pick a slot to continue, start a new run in an empty one, or delete one. */
    public void showSaveSlots() {
        switchTo(new SaveSlotsScreen(this));
    }

    /** An occupied slot continues; an empty (or unreadable, so replaced) one starts a new run in it. */
    public void openSlot(int slot) {
        if (slotInfo(slot).status() == SaveSlots.Info.Status.RUN) {
            continueRun(slot);
        } else {
            deleteSave(slot);
            newRun(slot);
        }
    }

    public void showRecords() {
        switchTo(new RecordsScreen(this));
    }

    /** Best records are kept per difficulty level (spec §4.4). */
    public void clearRecords() {
        records.clearCompletedRuns();
    }

    public BestRecords records(DifficultyLevel level) {
        return records.bestRecords(level);
    }

    private void autosave() {
        RunSave.save(run, saveSlots.store(activeSlot));
    }

    /** New run in {@code slot}: choose the difficulty level first (spec §4.7). */
    private void newRun(int slot) {
        activeSlot = slot;
        switchTo(new DifficultyScreen(this));
    }

    /** Starts a run at {@code level}; the starting skill is picked next (spec §4.2). */
    public void startRun(DifficultyLevel level) {
        settings.setDifficulty(level);
        run = new RunState(seed, runRules, balance.maxHp(), level);
        practice = false;
        runLost = false;
        runId = records.beginRun(activeSlot, level, seed);
        seed++;
        library = new EncounterLibrary(content, run);
        tutorialPending = !settings.tutorialDone();
        switchTo(new SkillChoiceScreen(this));
    }

    public void chooseStartingSkill(SkillId skill) {
        run.chooseStartingSkill(skill);
        autosave();
        showMap();
    }

    private void continueRun(int slot) {
        activeSlot = slot;
        try {
            run = RunSave.load(saveSlots.store(slot), runRules, slot);
        } catch (SaveCorruptedException unreadable) {
            // A save from an older version (or a damaged one) can't be resumed.
            deleteSave(unreadable.getSlot());
            showMenu();
            return;
        } finally {
            Gdx.app.log("IsolsCross", "continueRun slot=" + slot + " done");
        }
        practice = false;
        runLost = false;
        if (run == null) {
            showMenu();
            return;
        }
        library = new EncounterLibrary(content, run);
        // Saves that predate player.db have no run row; seed 0 means unknown.
        runId = records.openRunId(slot).orElseGet(() -> records.beginRun(slot, run.difficulty().level(), 0));
        tutorialPending = !settings.tutorialDone() && run.nodesCleared() == 0;
        if (run.inNode()) openNode(run.current());
        else showMap();
    }

    /** A standalone practice of the guided fight, replayed from the menu; not saved. */
    public void replayTutorial() {
        run = new RunState(seed, runRules, balance.maxHp(), DifficultyLevel.NORMAL);
        practice = true;
        runLost = false;
        library = new EncounterLibrary(content, run);
        library.pinNext(tutorialPuzzle);
        var foe = roster.spawn(tutorialEnemy, run.rng());
        switchTo(new CombatScreen(this, foe, true, true));
    }

    public void showMap() {
        switchTo(new MapScreen(this));
    }

    public void showInventory() {
        switchTo(new InventoryScreen(this));
    }

    public void enterNode(MapNode node) {
        run.enter(node);
        autosave();
        openNode(node);
    }

    private void openNode(MapNode node) {
        switch (node.type()) {
            case COMBAT -> startCombat(EnemyTier.STANDARD);
            case ELITE -> startCombat(EnemyTier.ELITE);
            case BOSS -> startCombat(EnemyTier.BOSS);
            case SHOP -> switchTo(new ShopScreen(this));
            case CAMPFIRE -> switchTo(new CampfireScreen(this));
            case CHEST -> switchTo(new ChestScreen(this));
        }
    }

    public void startCombat(EnemyTier tier) {
        pendingSolves.clear();
        boolean tutorial = tutorialPending && tier == EnemyTier.STANDARD;
        Foe foe;
        if (tutorial) {
            library.pinNext(tutorialPuzzle);
            foe = roster.spawn(tutorialEnemy, run.rng());
        } else {
            foe = roster.spawn(tier, run.rng());
        }
        switchTo(new CombatScreen(this, run.scale(foe), tutorial, false));
    }

    /** The guided fight has been played (or skipped) once; it won't be forced again. */
    public void finishTutorial() {
        tutorialPending = false;
        settings.markTutorialDone();
    }

    /** Called when a node's screen is done: counts it, saves, and returns to the map. */
    public void finishNode() {
        run.completeNode();
        autosave();
        flushSolves();
        showMap();
    }

    /** Boss defeated: score it on its floor, then descend (spec §4.3). */
    public void finishFloor() {
        run.recordDefeat(EnemyTier.BOSS);
        run.completeNode();
        run.advanceFloor();
        autosave();
        flushSolves();
        showMap();
    }

    /** Buffers a solved word; it reaches the solve log when the combat's outcome is final. */
    public void recordSolve(RecordStore.SolveEntry solve) {
        pendingSolves.add(solve);
    }

    private void flushSolves() {
        if (pendingSolves.isEmpty()) return;
        records.logSolves(runId, pendingSolves);
        pendingSolves.clear();
    }

    /**
     * Death is final the moment it happens: the run row is completed and the save deleted, so quitting
     * can't undo it. {@code causeOfDeath} is the killer's enemy id.
     */
    public void loseRun(String causeOfDeath) {
        runLost = true;
        var before = records.bestRecords(run.difficulty().level());
        records.completeRun(runId, run.floor(), run.finalScore(), causeOfDeath, pendingSolves);
        pendingSolves.clear();
        runUpdate = before.update(run.floor(), run.finalScore());
        saveSlots.store(activeSlot).delete();
    }

    public void endRun() {
        switchTo(new RunEndScreen(this, runUpdate));
    }

    /** Healing Potion outside combat (spec §4.2); other potions only work in a fight. False when nothing happened. */
    public boolean drinkOutsideCombat(int index) {
        if (!run.drinkHealingPotion(index, balance.healingPotionHp())) return false;
        saveIfActive();
        return true;
    }

    /** A live run (not a practice fight, not lost, starting skill chosen) is saved; anything else isn't. */
    private void saveIfActive() {
        if (run != null && activeSlot > 0 && !practice && !runLost && !run.skills().isEmpty()) autosave();
    }

    /** Window minimized or about to close. */
    @Override
    public void pause() {
        super.pause();
        saveIfActive();
    }

    private void switchTo(Screen next) {
        var previous = getScreen();
        setScreen(next);
        if (previous != null) previous.dispose();
    }

    private static String read(String path) {
        return Gdx.files.internal(path).readString("UTF-8");
    }

    /**
     * content.db as a real file: the assets folder in development, a temp copy when the game runs from
     * the jar (SQLite can't open a jar entry).
     */
    private static Path contentFile() {
        var handle = Gdx.files.internal("data/content.db");
        if (handle.file().isFile()) return handle.file().toPath();
        if (handle.exists()) {
            try (var in = handle.read()) {
                var temp = Files.createTempFile("isols-content", ".db");
                temp.toFile().deleteOnExit();
                Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
                return temp;
            } catch (IOException e) {
                throw new IllegalStateException("content.db could not be extracted", e);
            }
        }
        throw new IllegalStateException(
                "Missing assets/data/content.db; run the pipeline (cd pipeline && uv run python -m isols_pipeline)");
    }

    @Override
    public void dispose() {
        saveIfActive();
        records.close();
        content.close();
        if (getScreen() != null) getScreen().dispose();
        audio.dispose();
        sprites.dispose();
        fonts.dispose();
        shapes.dispose();
        batch.dispose();
    }
}
