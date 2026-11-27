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
import com.isolscross.puzzle.Encounter;
import com.isolscross.puzzle.EncounterLoader;
import com.isolscross.puzzle.EncounterValidator;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.run.EncounterLibrary;
import com.isolscross.run.RunRules;
import com.isolscross.run.RunState;
import com.isolscross.save.BestRecords;
import com.isolscross.save.RecordStore;
import com.isolscross.save.RunSave;
import com.isolscross.save.SaveStore;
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
import com.isolscross.ui.RunEndScreen;
import com.isolscross.ui.Settings;
import com.isolscross.ui.ShopScreen;
import com.isolscross.ui.SkillChoiceScreen;
import com.isolscross.ui.UiSkin;
import com.isolscross.ui.art.Sprites;
import java.util.ArrayList;
import java.util.List;

public class IsolsCross extends Game {
    private static final String ENCOUNTER_DIR = "data/encounters/";
    private static final String SAVE_KEY = "run";
    private static final String RECORDS_KEY = "records";

    public final boolean devBuild;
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
    private List<Encounter> encounters;
    private String tutorialEnemy;
    private String tutorialPuzzle;
    private Preferences saves;

    private long seed;
    private RunState run;
    private EncounterLibrary library;
    private boolean tutorialPending;
    private boolean practice;
    private boolean runLost;

    /**
     * @param firstSeed seed for the first new run; each later new run uses the next seed.
     * @param devBuild development build: logs solve times (spec §3.8).
     */
    public IsolsCross(long firstSeed, boolean devBuild) {
        this.seed = firstSeed;
        this.devBuild = devBuild;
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
        balance = GameData.parseBalance(read("data/balance.json"));
        runRules = RunRules.parse(read("data/run.json"));
        itemRules = ItemRules.parse(read("data/items.json"));
        roster = new EnemyRoster(GameData.parseEnemies(read("data/enemies.json")));
        var clueFile = Gdx.files.internal("data/clue_bank.json");
        clueBank = clueFile.exists() ? ClueBank.parse(clueFile.readString("UTF-8")) : ClueBank.EMPTY;
        var tutorial = new JsonReader().parse(read("data/tutorial.json"));
        tutorialEnemy = tutorial.getString("enemy");
        tutorialPuzzle = tutorial.getString("puzzle_id");
        encounters = loadEncounters();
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
        saveIfActive();
        showMenu();
    }

    public void showMenu() {
        switchTo(new MainMenuScreen(this));
    }

    private final SaveStore saveStore = new SaveStore() {
        @Override public String load() { return saves.getString(SAVE_KEY, null); }
        @Override public void save(String json) { saves.putString(SAVE_KEY, json).flush(); }
        @Override public void delete() { saves.remove(SAVE_KEY); saves.flush(); }
    };

    /** Best records are kept per difficulty level (spec §4.4). */
    private RecordStore recordStore(DifficultyLevel level) {
        var key = RECORDS_KEY + "." + level.name();
        return new RecordStore() {
            @Override public String load() { return saves.getString(key, null); }
            @Override public void save(String json) { saves.putString(key, json).flush(); }
        };
    }

    public boolean hasSave() {
        return saveStore.load() != null;
    }

    public void clearRecords() {
        for (var level : DifficultyLevel.values()) BestRecords.NONE.save(recordStore(level));
    }

    public BestRecords records(DifficultyLevel level) {
        return BestRecords.load(recordStore(level));
    }

    private void autosave() {
        RunSave.save(run, saveStore);
    }

    /** New run: choose the difficulty level first (spec §4.7). */
    public void newRun() {
        switchTo(new DifficultyScreen(this));
    }

    /** Starts a run at {@code level}; the starting skill is picked next (spec §4.2). */
    public void startRun(DifficultyLevel level) {
        settings.setDifficulty(level);
        run = new RunState(seed, runRules, balance.maxHp(), level);
        practice = false;
        runLost = false;
        seed++;
        library = new EncounterLibrary(encounters, run);
        tutorialPending = !settings.tutorialDone();
        switchTo(new SkillChoiceScreen(this));
    }

    public void chooseStartingSkill(SkillId skill) {
        run.chooseStartingSkill(skill);
        autosave();
        showMap();
    }

    public void continueRun() {
        try {
            run = RunSave.load(saveStore, runRules);
        } catch (IllegalArgumentException unreadable) {
            // A save from an older version (or a damaged one) can't be resumed.
            saveStore.delete();
            showMenu();
            return;
        }
        practice = false;
        runLost = false;
        if (run == null) {
            showMenu();
            return;
        }
        library = new EncounterLibrary(encounters, run);
        tutorialPending = !settings.tutorialDone() && run.nodesCleared() == 0;
        if (run.inNode()) openNode(run.current());
        else showMap();
    }

    /** A standalone practice of the guided fight, replayed from the menu; not saved. */
    public void replayTutorial() {
        run = new RunState(seed, runRules, balance.maxHp(), DifficultyLevel.NORMAL);
        practice = true;
        runLost = false;
        library = new EncounterLibrary(encounters, run);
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
        showMap();
    }

    /** Boss defeated: score it on its floor, then descend (spec §4.3). */
    public void finishFloor() {
        run.recordDefeat(EnemyTier.BOSS);
        run.completeNode();
        run.advanceFloor();
        autosave();
        showMap();
    }

    /** Death is final the moment it happens: the save is deleted so quitting can't undo it. */
    public void loseRun() {
        runLost = true;
        saveStore.delete();
    }

    public void endRun() {
        loseRun();
        var level = run.difficulty().level();
        var update = records(level).update(run.floor(), run.finalScore());
        update.records().save(recordStore(level));
        switchTo(new RunEndScreen(this, update));
    }

    /** A live run (not a practice fight, not lost, starting skill chosen) is saved; anything else isn't. */
    private void saveIfActive() {
        if (run != null && !practice && !runLost && !run.skills().isEmpty()) autosave();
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

    /** Reads every encounter listed in assets.txt (works from the jar, where directories can't be listed). */
    private static List<Encounter> loadEncounters() {
        var out = new ArrayList<Encounter>();
        for (var line : read("assets.txt").split("\n")) {
            var path = line.strip();
            if (!path.startsWith(ENCOUNTER_DIR) || !path.endsWith(".json")) continue;
            var e = EncounterLoader.parse(read(path));
            var issues = EncounterValidator.validate(e);
            if (!issues.isEmpty()) throw new IllegalStateException("Invalid encounter " + path + ": " + issues);
            out.add(e);
        }
        if (out.isEmpty()) {
            throw new IllegalStateException("No encounters under assets/" + ENCOUNTER_DIR
                    + "; run the pipeline (cd pipeline && uv run python -m isols_pipeline)");
        }
        return out;
    }

    @Override
    public void dispose() {
        saveIfActive();
        if (getScreen() != null) getScreen().dispose();
        audio.dispose();
        sprites.dispose();
        fonts.dispose();
        shapes.dispose();
        batch.dispose();
    }
}
