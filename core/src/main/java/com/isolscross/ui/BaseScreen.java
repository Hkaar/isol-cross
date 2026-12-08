package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.isolscross.IsolsCross;
import com.isolscross.combat.PotionType;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.ItemState;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Shared frame for every screen: a 1280×720 virtual canvas, an option menu (hover, arrow keys + Enter,
 * number keys, or click), optional title banner and top bar, and hover tooltips.
 */
abstract class BaseScreen extends ScreenAdapter {
    static final float W = 1280;
    static final float H = 720;

    protected final IsolsCross game;
    protected final FitViewport viewport = new FitViewport(W, H);
    protected static final float PAD = 12;
    /** Row height and vertical pitch for plain option lists. */
    protected static final float OPTION_PITCH = 34;
    private final float[] fitWidths = new float[4];
    protected final GlyphLayout glyphs = new GlyphLayout();
    private final Vector2 touch = new Vector2();
    private final List<Option> options = new ArrayList<>();
    private final Deque<String> tips = new ArrayDeque<>();
    private final List<Option> overlayOptions = new ArrayList<>();
    private Overlay overlay = Overlay.NONE;
    private boolean settingsFromPause;
    private boolean confirmClearRecords;
    private String overlayMessage = "";
    private float overlayX, overlayY, overlayW, overlayH, overlayBannerW, overlayMsgTop, overlayHelpTop;
    private String overlayTitle = "";
    private String overlayHelp = "";
    private int primaryOption = -1;
    private float tipBlink;
    private boolean pendingCursor;
    private float cursorX, cursorY;
    protected final Chrome chrome;
    private final MenuNav nav = new MenuNav();
    private final MenuNav overlayNav = new MenuNav();
    private final Vector2 mouse = new Vector2();
    private Tip hovered;
    private boolean hoverActive;

    private record Tip(String title, String body) {}

    /** Modal menus drawn over any screen: the Esc pause menu and the settings panel. */
    private enum Overlay { NONE, PAUSE, SETTINGS }

    protected record Option(String label, boolean enabled, Runnable action, Rectangle bounds) {}

    protected BaseScreen(IsolsCross game) {
        this.game = game;
        this.chrome = new Chrome(game);
    }

    protected String t(String key, Object... args) {
        return args.length == 0 ? game.strings.get(key) : game.strings.format(key, args);
    }

    protected void clearOptions() {
        options.clear();
        primaryOption = -1;
    }

    protected void addOption(String label, boolean enabled, Runnable action) {
        options.add(new Option(label, enabled, action, new Rectangle()));
    }

    /** Adds an option placed at the standard bottom-right primary button spot and drawn framed. */
    protected void addPrimaryOption(String label, boolean enabled, Runnable action) {
        primaryOption = options.size();
        addOption(label, enabled, action);
    }

    protected List<Option> options() {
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
        overlayOptions.add(new Option(label, true, action, new Rectangle()));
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

    private void rebuildOverlay() {
        overlayOptions.clear();
        if (overlay == Overlay.PAUSE) {
            addPauseOption(t("pause.resume"), this::closePause);
            addPauseOptions();
            addPauseOption(t("settings.title"), this::openSettings);
            addPauseOption(t("pause.toMenu"), game::quitToMenu);
            addPauseOption(t("menu.quit"), () -> {
                game.quitToMenu();
                Gdx.app.exit();
            });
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
        overlayTitle = t(overlay == Overlay.PAUSE ? "pause.title" : "settings.title");
        overlayHelp = t(overlay == Overlay.PAUSE ? "pause.help" : "settings.help");
        overlayBannerW = textWidth(game.fonts.large, overlayTitle) + 96;
        float maxRowW = 0;
        for (var o : overlayOptions) maxRowW = Math.max(maxRowW, textWidth(game.fonts.body, o.label()));
        overlayW = Math.max(500, Math.min(720, Math.max(overlayBannerW + 64, maxRowW + 104)));
        float innerW = overlayW - 32;
        float topPad = 36;
        float rowsH = overlayOptions.size() * OPTION_PITCH;
        float msgGap = overlayMessage.isEmpty() ? 0 : 12;
        float msgH = overlayMessage.isEmpty() ? 0 : wrappedHeight(game.fonts.body, overlayMessage, innerW);
        float helpGap = 14;
        float helpH = wrappedHeight(game.fonts.small, overlayHelp, innerW);
        float bottomPad = 18;
        overlayH = topPad + rowsH + msgGap + msgH + helpGap + helpH + bottomPad;
        overlayX = (W - overlayW) / 2;
        overlayY = Math.min(Math.round((H - overlayH) / 2f), 672 - 22 - overlayH);
        float rowTop = overlayY + overlayH - topPad;
        for (int i = 0; i < overlayOptions.size(); i++) {
            overlayOptions.get(i).bounds().set(overlayX + 16, rowTop - (i + 1) * OPTION_PITCH, innerW, OPTION_PITCH);
        }
        overlayMsgTop = rowTop - rowsH - msgGap;
        overlayHelpTop = overlayY + bottomPad + helpH;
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
    private boolean navigate(int keycode, MenuNav n, List<Option> list, boolean inOverlay) {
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

    private static boolean[] enabledFlags(List<Option> list) {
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

    /** Registers a hover tooltip for a rect; call from the text pass. First hit this frame wins. */
    protected void hover(float x, float y, float w, float h, String title, String body) {
        if (hovered == null && mouse.x >= x && mouse.x <= x + w && mouse.y >= y && mouse.y <= y + h) {
            hovered = new Tip(title, body);
        }
    }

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
        hovered = null;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.batch.begin();
        game.skin.background(game.batch, backgroundName(), W, H);
        drawUnder();
        game.batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        chromeShapes(game.shapes);
        drawShapes(game.shapes);
        game.shapes.end();
        game.batch.begin();
        chrome.flush(game.batch);
        if (pendingCursor) {
            game.batch.end();
            drawPendingCursor();
            game.batch.begin();
        }
        chromeText();
        drawText();
        game.batch.end();
        drawOverlay();
        if (hovered != null && overlay == Overlay.NONE && tips.isEmpty() && !modalShowing()) drawHoverTip();
        drawTip();
        camera.position.sub(shake, shake * 0.5f, 0);
        camera.update();
        game.shapes.setProjectionMatrix(camera.combined);
        game.batch.setProjectionMatrix(camera.combined);
        if (overlay != Overlay.NONE) drawOverlayMenu();
    }

    private static final float TOP_BAR_Y = 680;

    // Top-bar layout. The body font is monospace with 16 px glyphs, so each readout gets room for its
    // widest value: HP "999/999" (7), gold 4 digits, Faith "10/10" (5), Shield 2 digits.
    /** Left edge of each readout's icon; its text starts 22 px later. */
    protected static final float HP_X = 12;
    protected static final float GOLD_X = 160;
    protected static final float FAITH_X = 260;
    protected static final float SHIELD_X = 376;
    /** Left edge of the potion slots; equipment and relic slots follow. */
    private static final float SLOT_X = 440;
    private static final float EQUIP_X = SLOT_X + 140;
    private static final float RELIC_X = EQUIP_X + 136;
    protected static final float HP_WIDTH = 22 + 7 * 16;

    private boolean topBarTouch(float x, float y) {
        if (topBarInfo() == null || modalShowing() || y < 682 || y > 718) return false;
        var run = game.run();
        for (int i = 0; i < run.potions().size(); i++) {
            if (x >= SLOT_X + 40 * i && x <= SLOT_X + 40 * i + 36) return onPotionClicked(i);
        }
        if (x >= EQUIP_X && x < RELIC_X + 6 * 40) return onGearSlotClicked();
        return false;
    }

    private void chromeShapes(ShapeRenderer s) {
        var title = bannerTitle();
        if (title != null) {
            glyphs.setText(game.fonts.large, title);
            chrome.banner(s, W / 2, 640, glyphs.width + 96, 44);
        }
        if (topBarInfo() == null) return;
        s.setColor(Palette.TOPBAR);
        s.rect(0, TOP_BAR_Y, W, 40);
        s.setColor(Palette.FRAME);
        s.rect(0, TOP_BAR_Y - 2, W, 2);
        s.setColor(Palette.EDGE_DARK);
        s.rect(0, TOP_BAR_Y - 4, W, 2);
        var run = game.run();
        for (int i = 0; i < run.rules().potionCarryLimit(); i++) {
            if (i >= run.potions().size()) chrome.slotOutline(s, SLOT_X + 40 * i, 682, 36);
        }
        int g = 0;
        for (var slot : EquipSlot.values()) {
            if (run.equipped().get(slot) == null) chrome.slotOutline(s, EQUIP_X + 40 * g, 682, 36);
            g++;
        }
    }

    private void chromeText() {
        var title = bannerTitle();
        if (title != null) {
            game.fonts.large.setColor(Palette.PARCHMENT_INK);
            game.fonts.large.draw(game.batch, title, 0, 640 + 12, W, Align.center, false);
        }
        var info = topBarInfo();
        if (info == null) return;
        var run = game.run();
        var body = game.fonts.body;
        game.sprites.draw(game.batch, SpriteNames.ICON_HP, HP_X, 692, 1);
        text(body, Palette.TEXT, t("topbar.hp", shownHp(), shownMaxHp()), HP_X + 22, 708);
        game.sprites.draw(game.batch, SpriteNames.ICON_GOLD, GOLD_X, 692, 1);
        text(body, Palette.TEXT, t("topbar.gold", run.gold()), GOLD_X + 22, 708);
        if (shownFaith() >= 0) {
            game.sprites.draw(game.batch, SpriteNames.ICON_FAITH, FAITH_X, 692, 1);
            text(body, Palette.TEXT, t("topbar.faith", shownFaith(), shownMaxFaith()), FAITH_X + 22, 708);
        }
        if (shownShield() > 0) {
            game.sprites.draw(game.batch, SpriteNames.ICON_SHIELD, SHIELD_X, 692, 1);
            text(body, Palette.TEXT, Integer.toString(shownShield()), SHIELD_X + 22, 708);
        }
        for (int i = 0; i < run.potions().size(); i++) {
            var type = run.potions().get(i);
            game.sprites.draw(game.batch, SpriteNames.potion(type), SLOT_X + 2 + 40 * i, 684, 2);
            hover(SLOT_X + 40 * i, 682, 36, 36, t("potion." + type), t("potion.desc." + type) + " " + potionUseHint(type));
        }
        int g = 0;
        for (var slot : EquipSlot.values()) {
            var item = run.equipped().get(slot);
            float x = EQUIP_X + 40 * g++;
            if (item == null) continue;
            game.sprites.draw(game.batch, SpriteNames.item(item.id()), x + 2, 684, 2);
            hover(x, 682, 36, 36, itemTitle(item), t("item.desc." + item.id()));
        }
        int shown = Math.min(6, run.relics().size());
        for (int i = 0; i < shown; i++) {
            var relic = run.relics().get(i);
            game.sprites.draw(game.batch, SpriteNames.item(relic), RELIC_X + 2 + 40 * i, 684, 2);
            hover(RELIC_X + 40 * i, 682, 36, 36, t("item." + relic), t("item.desc." + relic));
        }
        if (run.relics().size() > shown) {
            text(game.fonts.small, Palette.TEXT, "+" + (run.relics().size() - shown), RELIC_X + 6 * 40 + 2, 706);
        }
        var floor = t("hud.floor", run.floor());
        glyphs.setText(body, floor);
        float floorWidth = glyphs.width;
        body.setColor(Palette.TEXT);
        body.draw(game.batch, floor, 0, 708, 1268, Align.right, false);
        if (!info.isEmpty()) {
            var small = game.fonts.small;
            small.setColor(Palette.TEXT_DIM);
            small.draw(game.batch, info, 0, 704, 1268 - (floorWidth + 24), Align.right, false);
        }
    }

    private void drawHoverTip() {
        float w = Chrome.tipWidth(textWidth(game.fonts.body, hovered.title()),
                textWidth(game.fonts.small, hovered.body()), PAD);
        glyphs.setText(game.fonts.small, hovered.body(), Palette.TEXT, w - 2 * PAD, Align.left, true);
        float h = glyphs.height + 48;
        float x = Chrome.tipX(mouse.x, w);
        float top = Chrome.tipTop(mouse.y, h);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        chrome.panel(game.shapes, x, top - h, w, h);
        game.shapes.end();
        game.batch.begin();
        chrome.flush(game.batch);
        game.fonts.small.draw(game.batch, glyphs, x + PAD, top - 36);
        textFit(game.fonts.body, Palette.ACTIVE, hovered.title(), x + PAD, top - 12, w - 2 * PAD, Align.left);
        game.batch.end();
    }

    /** Background slot name: the screen class minus "Screen", lowercased (bg_combat, bg_map, ...). Override to reuse another screen's art. */
    protected String backgroundName() {
        return getClass().getSimpleName().replace("Screen", "").toLowerCase();
    }

    private void drawOverlayMenu() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        game.shapes.setColor(Palette.OVERLAY);
        game.shapes.rect(0, 0, W, H);
        chrome.panel(game.shapes, overlayX, overlayY, overlayW, overlayH);
        chrome.banner(game.shapes, W / 2, overlayY + overlayH, overlayBannerW, 44);
        game.shapes.end();
        game.batch.begin();
        chrome.flush(game.batch);
        game.fonts.large.setColor(Palette.PARCHMENT_INK);
        game.fonts.large.draw(game.batch, overlayTitle, 0, overlayY + overlayH + 12, W, Align.center, false);
        listShapes(game.shapes, game.fonts.body, overlayOptions, overlayNav);
        listText(game.fonts.body, overlayOptions, overlayNav);
        if (!overlayMessage.isEmpty()) {
            glyphs.setText(game.fonts.body, overlayMessage, Palette.ACTIVE, overlayW - 32, Align.center, true);
            game.fonts.body.draw(game.batch, glyphs, overlayX + 16, overlayMsgTop);
        }
        glyphs.setText(game.fonts.small, overlayHelp, Palette.TEXT_DIM, overlayW - 32, Align.center, true);
        game.fonts.small.draw(game.batch, glyphs, overlayX + 16, overlayHelpTop);
        game.batch.end();
    }

    private void drawTip() {
        if (tips.isEmpty()) return;
        float w = 960;
        float x = (W - w) / 2;
        glyphs.setText(game.fonts.body, tips.peekFirst(), Palette.TEXT, w - 64, Align.left, true);
        float h = Math.max(104, glyphs.height + 44);
        float y = 24;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        chrome.dialogueBox(game.shapes, x, y, w, h);
        if (tipBlink % 1.2f < 0.85f) {
            float mx = x + w - 24;
            float my = y + 18;
            game.shapes.setColor(Palette.ACTIVE);
            game.shapes.triangle(mx - 7, my + 5, mx + 7, my + 5, mx, my - 5);
        }
        game.shapes.end();
        game.batch.begin();
        game.fonts.body.draw(game.batch, glyphs, x + 28, y + h - 20);
        game.batch.end();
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

    /** Lays out the option menu as rows starting at (x, top); call from drawShapes before drawing. */
    protected void layoutOptions(float x, float top, float width) {
        float y = top;
        for (int i = 0; i < options.size(); i++) {
            if (i == primaryOption) continue;
            options.get(i).bounds().set(x, y - OPTION_PITCH, width, OPTION_PITCH);
            y -= OPTION_PITCH;
        }
        if (primaryOption >= 0) layoutPrimaryOption(primaryOption);
    }

    /** Positions option {@code index} at the standard bottom-right primary button spot (180..340 x 44). */
    protected void layoutPrimaryOption(int index) {
        if (index < 0 || index >= options.size()) return;
        var o = options.get(index);
        float w = Math.max(180, Math.min(340, textWidth(game.fonts.body, o.label()) + 56));
        o.bounds().set(W - 32 - w, 24, w, 44);
    }

    protected void drawOptionShapes(ShapeRenderer s) {
        if (primaryOption >= 0) drawPrimaryOptionShape(s, primaryOption);
        int selected = nav.selected();
        if (selected < 0 || selected >= options.size() || selected == primaryOption) return;
        var o = options.get(selected);
        if (!o.enabled()) return;
        var b = o.bounds();
        queueCursor(b.x + 12, b.y + b.height / 2);
    }

    /** Draws the framed primary button for option {@code index}; shapes pass. */
    protected void drawPrimaryOptionShape(ShapeRenderer s, int index) {
        if (index < 0 || index >= options.size()) return;
        var o = options.get(index);
        var look = !o.enabled() ? Chrome.Look.DISABLED
                : (index == nav.selected() || o.bounds().contains(mouse)) ? Chrome.Look.HOVER : Chrome.Look.NORMAL;
        chrome.primaryButton(s, o.bounds(), look);
    }

    /** Plain option labels with selection color and no keycap digits; cursor comes from {@link #drawOptionShapes}. */
    protected void drawOptionText() {
        flushPendingCursorInBatch();
        var font = game.fonts.body;
        float cap = game.fonts.cap(font);
        for (int i = 0; i < options.size(); i++) {
            if (i == primaryOption) {
                drawPrimaryOptionText(i);
                continue;
            }
            var o = options.get(i);
            var b = o.bounds();
            var color = !o.enabled() ? Palette.TEXT_DIM : i == nav.selected() ? Palette.ACTIVE : Palette.TEXT;
            textFit(font, color, o.label(), b.x + 28, b.y + (b.height + cap) / 2, b.width - 36, Align.left);
        }
    }

    /** Draws the centered label for primary option {@code index}; text pass. */
    protected void drawPrimaryOptionText(int index) {
        if (index < 0 || index >= options.size()) return;
        var o = options.get(index);
        var b = o.bounds();
        boolean active = index == nav.selected() || o.bounds().contains(mouse);
        var color = !o.enabled() ? Palette.TEXT_DIM : active ? Palette.ACTIVE : Palette.TEXT;
        textFit(game.fonts.body, color, o.label(), b.x + 16, b.y + (b.height + game.fonts.cap(game.fonts.body)) / 2,
                b.width - 32, Align.center);
    }

    /** Plain centered list menu: rows of {@code pitch} px starting below {@code top}. */
    protected void layoutMenuList(float centerX, float top, float pitch) {
        for (int i = 0; i < options.size(); i++) {
            options.get(i).bounds().set(centerX - 380, top - (i + 1) * pitch, 760, pitch);
        }
    }

    protected void drawMenuListShapes(ShapeRenderer s, BitmapFont font) {
        listShapes(s, font, options, nav);
    }

    protected void drawMenuListText(BitmapFont font) {
        listText(font, options, nav);
    }

    private void listShapes(ShapeRenderer s, BitmapFont font, List<Option> list, MenuNav n) {
        int i = n.selected();
        if (i < 0 || i >= list.size() || !list.get(i).enabled()) return;
        var o = list.get(i);
        var b = o.bounds();
        float maxTextW = b.width - 56;
        var f = fitFont(o.label(), maxTextW, font);
        glyphs.setText(f, o.label());
        float half = Math.min(glyphs.width, maxTextW) / 2;
        float cx = b.x + b.width / 2;
        float cy = b.y + b.height / 2;
        queueCursor(cx - half - 20, cy);
    }

    private void listText(BitmapFont font, List<Option> list, MenuNav n) {
        flushPendingCursorInBatch();
        float cap = game.fonts.cap(font);
        for (int i = 0; i < list.size(); i++) {
            var o = list.get(i);
            var b = o.bounds();
            var color = !o.enabled() ? Palette.TEXT_DIM : i == n.selected() ? Palette.ACTIVE : Palette.TEXT;
            textFit(font, color, o.label(), b.x + 28, b.y + (b.height + cap) / 2, b.width - 56, Align.center);
        }
    }

    private void queueCursor(float cx, float cy) {
        pendingCursor = true;
        cursorX = cx;
        cursorY = cy;
    }

    private void flushPendingCursorInBatch() {
        if (!pendingCursor) return;
        game.batch.end();
        drawPendingCursor();
        game.batch.begin();
    }

    private void drawPendingCursor() {
        pendingCursor = false;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        chrome.soulCursor(game.shapes, cursorX, cursorY, Palette.ACTIVE);
        game.shapes.end();
    }

    /** A bar's frame slot over its fill, plus a HUD icon at its left end. Text pass. */
    protected void barDecor(float x, float y, float w, float h, String icon) {
        game.skin.draw(game.batch, UiSkin.BAR_FRAME, x, y, w, h);
        if (icon != null) game.sprites.draw(game.batch, icon, x + 4, y + (h - 16) / 2, 1);
    }

    protected void text(BitmapFont font, Color color, String s, float x, float y) {
        font.setColor(color);
        font.draw(game.batch, s, x, y);
    }

    protected void textCentered(BitmapFont font, Color color, String s, float y) {
        font.setColor(color);
        font.draw(game.batch, s, 0, y, W, Align.center, false);
    }

    /** Draws wrapped text and returns its height. */
    protected float textWrapped(BitmapFont font, Color color, String s, float x, float y, float width) {
        glyphs.setText(font, s, color, width, Align.left, true);
        font.draw(game.batch, glyphs, x, y);
        return glyphs.height;
    }

    /** The first of {@code preferred} and its smaller fonts whose {@code s} fits {@code maxWidth}; else the smallest. */
    protected BitmapFont fitFont(String s, float maxWidth, BitmapFont preferred) {
        var fonts = game.fonts.downFrom(preferred);
        float last = 0;
        for (int i = 0; i < fitWidths.length; i++) {
            if (i < fonts.length) {
                glyphs.setText(fonts[i], s);
                last = glyphs.width;
            }
            fitWidths[i] = last;
        }
        return fonts[Math.min(Fit.firstFitting(fitWidths, maxWidth), fonts.length - 1)];
    }

    /**
     * Draws {@code s} in the largest font from {@code preferred} down that fits {@code maxWidth}; if even the
     * smallest overflows, wraps it. {@code top} is where {@code preferred} would draw. Returns the drawn height.
     */
    protected float textFit(BitmapFont preferred, Color color, String s, float x, float top, float maxWidth, int align) {
        var font = fitFont(s, maxWidth, preferred);
        float centerY = top - game.fonts.cap(preferred) / 2;
        font.setColor(color);
        glyphs.setText(font, s);
        if (glyphs.width <= maxWidth) {
            font.draw(game.batch, s, x, centerY + game.fonts.cap(font) / 2, maxWidth, align, false);
            return game.fonts.size(font);
        }
        glyphs.setText(font, s, color, maxWidth, align, true);
        font.draw(game.batch, glyphs, x, centerY + glyphs.height / 2);
        return glyphs.height;
    }

    /** Text centered in a rect with a drop shadow, for labels drawn over bars. Text pass. */
    protected void barLabel(BitmapFont font, String s, float x, float y, float w, float h) {
        float off = font == game.fonts.small ? 1 : 2;
        float top = y + (h + game.fonts.cap(font)) / 2;
        font.setColor(Palette.EDGE_DARK);
        font.draw(game.batch, s, x + off, top - off, w, Align.center, false);
        font.setColor(Palette.TEXT);
        font.draw(game.batch, s, x, top, w, Align.center, false);
    }

    /** Measures single-line width of {@code text} in {@code font} without drawing. */
    protected float textWidth(BitmapFont font, String text) {
        if (text == null || text.isEmpty()) return 0;
        glyphs.setText(font, text);
        return glyphs.width;
    }

    /** Measures wrapped height of {@code text} at {@code maxWidth} without drawing. */
    protected float wrappedHeight(BitmapFont font, String text, float maxWidth) {
        if (text == null || text.isEmpty()) return 0;
        glyphs.setText(font, text, Palette.TEXT, maxWidth, Align.left, true);
        return glyphs.height;
    }

    /** Draws a panel anchored at (x, top) sized to {@code contentHeight} plus vertical padding; returns bottom y. */
    protected float panelForContent(ShapeRenderer s, float x, float top, float w, float contentHeight) {
        float h = contentHeight + 2 * PAD;
        float y = top - h;
        chrome.panel(s, x, y, w, h);
        return y;
    }

    private float messageWidth(String msg) {
        return Math.max(360, Math.min(1000, textWidth(game.fonts.body, msg) + 32));
    }

    /** Framed box for a one-off result message sized to its text; no-op when blank. Shapes pass. */
    protected void messageBox(ShapeRenderer s, String msg, float top) {
        if (msg == null || msg.isBlank()) return;
        float w = messageWidth(msg);
        float h = wrappedHeight(game.fonts.body, msg, w - 32) + 32;
        chrome.panel(s, (W - w) / 2, top - h, w, h);
    }

    protected void messageText(String msg, float top) {
        if (msg == null || msg.isBlank()) return;
        float w = messageWidth(msg);
        textWrapped(game.fonts.body, Palette.ACTIVE, msg, (W - w) / 2 + 16, top - 16, w - 32);
    }
}
