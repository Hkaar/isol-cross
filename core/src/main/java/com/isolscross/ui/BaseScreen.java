// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.isolscross.IsolsCross;
import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemState;
import com.isolscross.ui.kit.Banner;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Button;
import com.isolscross.ui.kit.DialogueBox;
import com.isolscross.ui.kit.MenuNav;
import com.isolscross.ui.kit.MenuOption;
import com.isolscross.ui.kit.Modal;
import com.isolscross.ui.kit.OptionList;
import com.isolscross.ui.kit.Theme;
import com.isolscross.ui.kit.Tooltip;
import com.isolscross.ui.kit.TopBar;
import com.isolscross.ui.kit.Ui;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Shared frame for every screen: a 1280×720 virtual canvas, an option menu (hover, arrow keys + Enter,
 * number keys, or click), optional title banner and top bar, and hover tooltips.
 */
abstract class BaseScreen extends ScreenAdapter {
    static final float W = Theme.W;
    static final float H = Theme.H;

    protected final IsolsCross game;
    protected final FitViewport viewport = new FitViewport(W, H);
    private final Vector2 touch = new Vector2();
    private final List<MenuOption> options = new ArrayList<>();
    private final Deque<String> tips = new ArrayDeque<>();
    private final List<MenuOption> overlayOptions = new ArrayList<>();
    private Overlay overlay = Overlay.NONE;
    private boolean settingsFromPause;
    private boolean confirmClearRecords;
    private String overlayMessage = "";
    private int primaryOption = -1;
    private float tipBlink;
    private final MenuNav nav = new MenuNav();
    private final MenuNav overlayNav = new MenuNav();
    private final Vector2 mouse = new Vector2();
    protected final Ui ui;
    protected final OptionList menu;
    private final Modal pauseModal;
    private final Tooltip tooltip = new Tooltip();
    private final DialogueBox dialogue = new DialogueBox();
    private final TopBar topBar = new TopBar();
    private boolean hoverActive;

    /** Modal menus drawn over any screen: the Esc pause menu and the settings panel. */
    private enum Overlay { NONE, PAUSE, SETTINGS, CONTROLS }

    protected BaseScreen(IsolsCross game) {
        this.game = game;
        this.ui = new Ui(game, mouse);
        this.menu = new OptionList(options, nav, () -> primaryOption);
        this.pauseModal = new Modal(overlayOptions, overlayNav);
    }

    protected String t(String key, Object... args) {
        return ui.t(key, args);
    }

    protected MenuNav nav() {
        return nav;
    }

    protected void clearOptions() {
        options.clear();
        primaryOption = -1;
    }

    protected void addOption(String label, boolean enabled, Runnable action) {
        options.add(new MenuOption(label, enabled, action, new Rectangle()));
    }

    /** Adds an option placed at the standard bottom-right primary button spot and drawn framed. */
    protected void addPrimaryOption(String label, boolean enabled, Runnable action) {
        primaryOption = options.size();
        addOption(label, enabled, action);
    }

    protected List<MenuOption> options() {
        return options;
    }

    /** Queues the tooltip for {@code topic} the first time it comes up (spec §3.7). */
    protected void tip(String topic) {
        if (game.settings.firstSight(topic)) tips.add(t("tip." + topic));
    }

    /** An open tooltip swallows input until dismissed. */
    private boolean dismissTip() {
        if (tips.isEmpty()) return false;
        tips.removeFirst();
        tipBlink = 0;
        return true;
    }

    /** A tooltip is open; combat timers pause while it is (spec §3.8). */
    protected boolean tipShowing() {
        return !tips.isEmpty();
    }

    /** Whether Esc opens the pause menu here; the main menu says no. */
    protected boolean pausable() {
        return true;
    }

    /** Lets a screen add its own pause-menu entries (e.g. skipping the guided fight). */
    protected void addPauseOptions() {}

    protected void addPauseOption(String label, Runnable action) {
        overlayOptions.add(new MenuOption(label, true, action, new Rectangle()));
    }

    protected void closePause() {
        setOverlay(Overlay.NONE);
    }

    private void openPause() {
        setOverlay(Overlay.PAUSE);
        overlayMessage = "";
        rebuildOverlay();
    }

    private void setOverlay(Overlay next) {
        overlay = next;
        overlayNav.clear();
        game.audio.duck(next != Overlay.NONE);
    }

    /** Opens the settings panel; Back returns to wherever it was opened from. */
    protected void openSettings() {
        settingsFromPause = overlay == Overlay.PAUSE;
        setOverlay(Overlay.SETTINGS);
        confirmClearRecords = false;
        overlayMessage = "";
        rebuildOverlay();
    }

    private void closeSettings() {
        if (settingsFromPause) openPause();
        else setOverlay(Overlay.NONE);
    }

    /** Opens the key list; Back returns to the pause menu when opened from there. */
    protected void openControls() {
        settingsFromPause = overlay == Overlay.PAUSE;
        setOverlay(Overlay.CONTROLS);
        overlayMessage = "";
        rebuildOverlay();
    }

    private void rebuildOverlay() {
        overlayOptions.clear();
        if (overlay == Overlay.PAUSE) {
            addPauseOption(t("pause.resume"), this::closePause);
            addPauseOptions();
            addPauseOption(t("settings.title"), this::openSettings);
            addPauseOption(t("controls.title"), this::openControls);
            addPauseOption(t("pause.toMenu"), game::quitToMenu);
            addPauseOption(t("menu.quit"), () -> {
                game.quitToMenu();
                Gdx.app.exit();
            });
        } else if (overlay == Overlay.CONTROLS) {
            addPauseOption(t("back"), this::closeSettings);
        } else {
            var s = game.settings;
            setting(t("settings.palette", t("palette." + s.palette())), s::cyclePalette);
            volume("settings.volume.master", Settings.VOLUME_MASTER);
            volume("settings.volume.music", Settings.VOLUME_MUSIC);
            volume("settings.volume.sfx", Settings.VOLUME_SFX);
            setting(t("settings.tooltips", onOff(s.tooltipsEnabled())), s::toggleTooltips);
            setting(t("settings.resetTooltips"), () -> {
                s.resetTooltips();
                overlayMessage = t("settings.resetTooltips.done");
            });
            setting(t("settings.fullscreen", onOff(s.fullscreen())), () -> s.toggleFullscreen(Gdx.graphics));
            setting(t("settings.vsync", onOff(s.vsync())), () -> s.toggleVsync(Gdx.graphics));
            setting(t("settings.guide", onOff(!s.tutorialDone())), () -> {
                if (s.tutorialDone()) s.resetTutorial();
                else s.markTutorialDone();
            });
            setting(t(confirmClearRecords ? "settings.clearRecords.confirm" : "settings.clearRecords"), () -> {
                if (confirmClearRecords) {
                    game.clearRecords();
                    overlayMessage = t("settings.clearRecords.done");
                }
                confirmClearRecords = !confirmClearRecords;
            });
            addPauseOption(t("back"), this::closeSettings);
        }
        layoutOverlay();
    }

    private void layoutOverlay() {
        if (overlay == Overlay.CONTROLS) {
            pauseModal.layout(ui, t("controls.title"), t("controls.list"), Palette.TEXT, true, "", 500, 720);
            return;
        }
        pauseModal.layout(ui, t(overlay == Overlay.PAUSE ? "pause.title" : "settings.title"), overlayMessage,
                Palette.ACTIVE, false, "", 500, 720);
    }

    private void volume(String labelKey, String which) {
        setting(t(labelKey, game.settings.volumeStep(which) * 10), () -> {
            game.settings.stepVolume(which);
            game.audio.applyVolume();
        });
    }

    /** Menu row keys: 1-9, then 0, then minus. */
    private static final int[] ROW_KEYS = {Input.Keys.NUM_1, Input.Keys.NUM_2, Input.Keys.NUM_3, Input.Keys.NUM_4,
        Input.Keys.NUM_5, Input.Keys.NUM_6, Input.Keys.NUM_7, Input.Keys.NUM_8, Input.Keys.NUM_9, Input.Keys.NUM_0,
        Input.Keys.MINUS};

    private static int rowIndex(int keycode) {
        for (int i = 0; i < ROW_KEYS.length; i++) if (ROW_KEYS[i] == keycode) return i;
        return -1;
    }

    /** A settings row: runs the change, then redraws the rows so their labels show the new values. */
    private void setting(String label, Runnable change) {
        addPauseOption(label, () -> {
            boolean wasConfirming = confirmClearRecords;
            overlayMessage = "";
            change.run();
            if (wasConfirming == confirmClearRecords) confirmClearRecords = false;
            rebuildOverlay();
        });
    }

    private String onOff(boolean on) {
        return t(on ? "settings.on" : "settings.off");
    }

    private boolean chooseOverlay(int index) {
        if (index < 0 || index >= overlayOptions.size()) return true;
        game.audio.play(Audio.Sfx.SELECT);
        overlayOptions.get(index).action().run();
        return true;
    }

    @Override
    public void show() {
        game.audio.music(track());
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (dismissTip()) return true;
                if (keycode == Input.Keys.ESCAPE) {
                    switch (overlay) {
                        case SETTINGS -> closeSettings();
                        case PAUSE -> closePause();
                        case NONE -> {
                            if (!pausable()) return false;
                            openPause();
                        }
                    }
                    return true;
                }
                if (overlay != Overlay.NONE) {
                    int row = rowIndex(keycode);
                    if (row >= 0) return chooseOverlay(row);
                    return navigate(keycode, overlayNav, overlayOptions, true);
                }
                if (arrowNav() && navigate(keycode, nav, options, false)) return true;
                if (keycode >= Input.Keys.NUM_1 && keycode <= Input.Keys.NUM_9) {
                    return choose(keycode - Input.Keys.NUM_1);
                }
                return onKeyDown(keycode);
            }

            @Override
            public boolean keyTyped(char character) {
                return overlay == Overlay.NONE && tips.isEmpty() && onKeyTyped(character);
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                if (dismissTip()) return true;
                viewport.unproject(touch.set(screenX, screenY));
                if (overlay != Overlay.NONE) {
                    for (int i = 0; i < overlayOptions.size(); i++) {
                        if (overlayOptions.get(i).bounds().contains(touch)) return chooseOverlay(i);
                    }
                    return true;
                }
                if (topBarTouch(touch.x, touch.y)) return true;
                for (int i = 0; i < options.size(); i++) {
                    if (options.get(i).bounds().contains(touch)) return choose(i);
                }
                return onTouch(touch.x, touch.y);
            }

            @Override
            public boolean scrolled(float amountX, float amountY) {
                return overlay == Overlay.NONE && tips.isEmpty() && onScroll(amountY);
            }

            @Override
            public boolean mouseMoved(int screenX, int screenY) {
                if (!tips.isEmpty()) return false;
                viewport.unproject(touch.set(screenX, screenY));
                boolean inOverlay = overlay != Overlay.NONE;
                var list = inOverlay ? overlayOptions : options;
                var n = inOverlay ? overlayNav : nav;
                for (int i = 0; i < list.size(); i++) {
                    var o = list.get(i);
                    if (o.enabled() && o.bounds().contains(touch)) {
                        n.select(i);
                        hoverActive = true;
                        return false;
                    }
                }
                if (hoverActive) n.clear();
                hoverActive = false;
                return false;
            }
        });
    }

    private boolean choose(int index) {
        if (index >= options.size() || !options.get(index).enabled()) return false;
        game.audio.play(Audio.Sfx.SELECT);
        options.get(index).action().run();
        return true;
    }

    /** Arrow keys and Enter over a menu; returns whether the key was consumed. */
    private boolean navigate(int keycode, MenuNav n, List<MenuOption> list, boolean inOverlay) {
        switch (keycode) {
            case Input.Keys.UP, Input.Keys.LEFT -> n.move(-1, enabledFlags(list));
            case Input.Keys.DOWN, Input.Keys.RIGHT -> n.move(1, enabledFlags(list));
            case Input.Keys.ENTER, Input.Keys.NUMPAD_ENTER -> {
                if (n.selected() < 0) return false;
                return inOverlay ? chooseOverlay(n.selected()) : choose(n.selected());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean[] enabledFlags(List<MenuOption> list) {
        var flags = new boolean[list.size()];
        for (int i = 0; i < flags.length; i++) flags[i] = list.get(i).enabled();
        return flags;
    }

    /** Whether Up/Down/Left/Right/Enter move through the options; combat turns this off while the grid has focus. */
    protected boolean arrowNav() { return true; }

    /** Title shown on a parchment ribbon at the top; null for none. */
    protected String bannerTitle() { return null; }

    /** Non-null shows the top bar (HP, gold, slots, floor); the string is secondary text, may be empty. */
    protected String topBarInfo() { return null; }

    protected int shownHp() { return game.run().hp(); }
    protected int shownMaxHp() { return game.run().maxHp(); }
    /** Faith shown in the top bar; negative hides it (only combat has Faith). */
    protected int shownFaith() { return -1; }
    protected int shownMaxFaith() { return 0; }
    protected int shownShield() { return 0; }

    /** Highlights an option up front so Enter activates it. */
    protected void preselect(int index) { nav.select(index); }

    protected int selectedOption() { return nav.selected(); }

    protected boolean onKeyDown(int keycode) { return false; }
    protected boolean onKeyTyped(char character) { return false; }
    protected boolean onTouch(float x, float y) { return false; }

    /** Mouse wheel; positive {@code amountY} means the wheel was turned toward the user. */
    protected boolean onScroll(float amountY) { return false; }

    /** Top-bar potion click. Default: drink a Healing Potion between fights; a refused drink still consumes the click. */
    protected boolean onPotionClicked(int index) {
        if (game.drinkOutsideCombat(index)) {
            game.audio.play(Audio.Sfx.POTION);
            onRunChanged();
        }
        return true;
    }

    /** Click on a top-bar equipment or relic slot; false lets the click fall through. */
    protected boolean onGearSlotClicked() { return false; }

    /** Run state changed outside the screen's own options (e.g. a potion was drunk). */
    protected void onRunChanged() {}

    /** A screen-owned modal (combat Victory/Defeat) covers the top bar. */
    protected boolean modalShowing() { return false; }

    /** Last sentence of a top-bar potion tooltip: how it can be used here. */
    protected String potionUseHint(PotionType type) {
        return t(type == PotionType.HEALING ? "potion.use.heal" : "potion.use.combatOnly");
    }

    /** Item name with its strengthening and inscriptions. */
    protected String itemTitle(ItemState item) {
        var sb = new StringBuilder(t("item." + item.id()));
        if (item.strengthens() > 0) sb.append(" ").append(t("inventory.strengthened", item.strengthens()));
        for (var i : item.inscriptions()) sb.append(" [").append(t("inscription." + i)).append("]");
        return sb.toString();
    }

    /** The pointer in virtual coordinates, as of the start of this frame. */
    protected Vector2 pointer() { return mouse; }

    /** Registers a hover tooltip for a rect; call from the text pass. First hit this frame wins. */
    protected void hover(float x, float y, float w, float h, String title, String body) {
        ui.hover(x, y, w, h, title, body);
    }

    private final Rectangle clipArea = new Rectangle();
    private final Rectangle clipScissor = new Rectangle();
    /** False when the last clip had zero area (minimized window), so nothing was pushed and nothing may be popped. */
    private boolean clipPushed;

    /** Restricts drawing to a virtual-coordinate rect until {@link #endClip}; flushes the open renderer first. Clips don't nest. */
    protected void beginClip(ShapeRenderer s, float x, float y, float w, float h) {
        s.flush();
        pushClip(x, y, w, h);
    }

    protected void endClip(ShapeRenderer s) {
        s.flush();
        popClip();
    }

    protected void beginClip(float x, float y, float w, float h) {
        game.batch.flush();
        pushClip(x, y, w, h);
    }

    protected void endClip() {
        game.batch.flush();
        popClip();
    }

    private void pushClip(float x, float y, float w, float h) {
        clipArea.set(x, y, w, h);
        ScissorStack.calculateScissors(
                viewport.getCamera(),
                viewport.getScreenX(),
                viewport.getScreenY(),
                viewport.getScreenWidth(),
                viewport.getScreenHeight(),
                game.batch.getTransformMatrix(),
                clipArea,
                clipScissor);
        clipPushed = ScissorStack.pushScissors(clipScissor);
    }

    private void popClip() {
        if (clipPushed) ScissorStack.popScissors();
        clipPushed = false;
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public final void render(float delta) {
        ScreenUtils.clear(Palette.BACKGROUND);
        viewport.apply();
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        var camera = viewport.getCamera();
        float shake = shakeOffset();
        camera.position.add(shake, shake * 0.5f, 0);
        camera.update();
        game.shapes.setProjectionMatrix(camera.combined);
        game.batch.setProjectionMatrix(camera.combined);
        if (overlay == Overlay.NONE) update(delta);
        if (tips.isEmpty()) tipBlink = 0;
        else tipBlink += delta;
        nav.sync(enabledFlags(options));
        overlayNav.sync(enabledFlags(overlayOptions));
        ui.beginFrame();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.batch.begin();
        game.skin.background(game.batch, backgroundName(), W, H);
        drawUnder();
        game.batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        chromeShapes();
        drawShapes(game.shapes);
        game.shapes.end();
        game.batch.begin();
        ui.chrome.flush(game.batch);
        if (ui.cursorPending()) {
            game.batch.end();
            ui.drawPendingCursor();
            game.batch.begin();
        }
        chromeText();
        drawText();
        game.batch.end();
        drawOverlay();
        if (ui.hovered() != null && overlay == Overlay.NONE && tips.isEmpty() && !modalShowing()) {
            ui.drawLayer(tooltip.set(ui.hovered(), mouse));
        }
        if (!tips.isEmpty()) ui.drawLayer(dialogue.set(tips.peekFirst(), tipBlink));
        camera.position.sub(shake, shake * 0.5f, 0);
        camera.update();
        game.shapes.setProjectionMatrix(camera.combined);
        game.batch.setProjectionMatrix(camera.combined);
        if (overlay != Overlay.NONE) ui.drawLayer(pauseModal);
    }

    private TopBar.Readout readout() {
        return new TopBar.Readout(shownHp(), shownMaxHp(), game.run().gold(), shownFaith(), shownMaxFaith(),
                shownShield(), game.run().floor(), topBarInfo());
    }

    private boolean topBarTouch(float x, float y) {
        if (topBarInfo() == null || modalShowing() || y < 682 || y > 718) return false;
        int potion = topBar.potionAt(game.run(), x, y);
        if (potion >= 0) return onPotionClicked(potion);
        if (topBar.gearAt(x, y)) return onGearSlotClicked();
        return false;
    }

    private void chromeShapes() {
        var title = bannerTitle();
        if (title != null) new Banner(title).shapes(ui);
        if (topBarInfo() != null) topBar.shapes(ui, game.run(), readout());
        if (primaryOption >= 0) {
            var o = options.get(primaryOption);
            float w = Button.widthFor(ui, o.label());
            new Box(W - Theme.MARGIN - w, Theme.MARGIN, w, Theme.BUTTON_H).into(o.bounds());
            new Button(o, primaryOption == nav.selected()).shapes(ui);
        }
    }

    private void chromeText() {
        var title = bannerTitle();
        if (title != null) new Banner(title).text(ui);
        if (topBarInfo() != null) topBar.text(ui, game.run(), readout(), this::potionUseHint, this::itemTitle);
        if (primaryOption >= 0) new Button(options.get(primaryOption), primaryOption == nav.selected()).text(ui);
    }

    /** Background slot name: the screen class minus "Screen", lowercased (bg_combat, bg_map, ...). Override to reuse another screen's art. */
    protected String backgroundName() {
        return getClass().getSimpleName().replace("Screen", "").toLowerCase();
    }

    protected void update(float delta) {}

    /** Background music for this screen. */
    protected Audio.Track track() {
        return Audio.Track.MAP;
    }

    /** Camera offset in pixels this frame (screen shake); 0 = still. */
    protected float shakeOffset() {
        return 0;
    }

    protected abstract void drawShapes(ShapeRenderer s);
    protected abstract void drawText();
    protected void drawOverlay() {}

    /** Batch pass under the shapes: backgrounds, panels, and tiled cell patterns. */
    protected void drawUnder() {}
}
