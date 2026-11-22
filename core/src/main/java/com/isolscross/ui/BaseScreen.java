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
import com.isolscross.IsolsCross;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Shared frame for every screen: a 1280×720 virtual canvas, a numbered option menu (number keys or
 * click), and the run HUD (HP, gold, potions).
 */
abstract class BaseScreen extends ScreenAdapter {
    static final float W = 1280;
    static final float H = 720;
    static final float RUN_HUD_W = 340;

    protected final IsolsCross game;
    protected final FitViewport viewport = new FitViewport(W, H);
    protected final GlyphLayout glyphs = new GlyphLayout();
    private final Vector2 touch = new Vector2();
    private final List<Option> options = new ArrayList<>();
    private final Deque<String> tips = new ArrayDeque<>();
    private final List<Option> overlayOptions = new ArrayList<>();
    private Overlay overlay = Overlay.NONE;
    private boolean settingsFromPause;
    private boolean confirmClearRecords;
    private String overlayMessage = "";

    /** Modal menus drawn over any screen: the Esc pause menu and the settings panel. */
    private enum Overlay { NONE, PAUSE, SETTINGS }

    protected record Option(String label, boolean enabled, Runnable action, Rectangle bounds) {}

    protected BaseScreen(IsolsCross game) {
        this.game = game;
    }

    protected String t(String key, Object... args) {
        return args.length == 0 ? game.strings.get(key) : game.strings.format(key, args);
    }

    protected void clearOptions() {
        options.clear();
    }

    protected void addOption(String label, boolean enabled, Runnable action) {
        options.add(new Option(label, enabled, action, new Rectangle()));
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
        return true;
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
        float y = 545;
        for (var o : overlayOptions) {
            o.bounds().set(W / 2 - 300, y - 34, 600, 32);
            y -= 37;
        }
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
    private static final String[] ROW_LABELS = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "-"};

    private static int rowIndex(int keycode) {
        for (int i = 0; i < ROW_KEYS.length; i++) if (ROW_KEYS[i] == keycode) return i;
        return -1;
    }

    protected static String rowLabel(int index) {
        return index < ROW_LABELS.length ? ROW_LABELS[index] : "";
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
                    return row < 0 || chooseOverlay(row);
                }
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
                for (int i = 0; i < options.size(); i++) {
                    if (options.get(i).bounds().contains(touch)) return choose(i);
                }
                return onTouch(touch.x, touch.y);
            }
        });
    }

    private boolean choose(int index) {
        if (index >= options.size() || !options.get(index).enabled()) return false;
        game.audio.play(Audio.Sfx.SELECT);
        options.get(index).action().run();
        return true;
    }

    protected boolean onKeyDown(int keycode) { return false; }
    protected boolean onKeyTyped(char character) { return false; }
    protected boolean onTouch(float x, float y) { return false; }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public final void render(float delta) {
        ScreenUtils.clear(Palette.BACKGROUND);
        viewport.apply();
        var camera = viewport.getCamera();
        float shake = shakeOffset();
        camera.position.add(shake, shake * 0.5f, 0);
        camera.update();
        game.shapes.setProjectionMatrix(camera.combined);
        game.batch.setProjectionMatrix(camera.combined);
        if (overlay == Overlay.NONE) update(delta);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.batch.begin();
        game.skin.background(game.batch, backgroundName(), W, H);
        drawUnder();
        game.batch.end();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawShapes(game.shapes);
        game.shapes.end();
        game.batch.begin();
        drawText();
        game.batch.end();
        drawOverlay();
        drawTip();
        camera.position.sub(shake, shake * 0.5f, 0);
        camera.update();
        game.shapes.setProjectionMatrix(camera.combined);
        game.batch.setProjectionMatrix(camera.combined);
        if (overlay != Overlay.NONE) drawOverlayMenu();
    }

    /** Background slot name: the screen class minus "Screen", lowercased (bg_combat, bg_map, ...). */
    private String backgroundName() {
        return getClass().getSimpleName().replace("Screen", "").toLowerCase();
    }

    private void drawOverlayMenu() {
        float px = W / 2 - 340;
        boolean skinned = game.skin.has(UiSkin.PANEL);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        game.shapes.setColor(Palette.OVERLAY);
        game.shapes.rect(0, 0, W, H);
        if (!skinned) {
            game.shapes.setColor(Palette.BACKGROUND);
            game.shapes.rect(px, 40, 680, 600);
            Hud.outline(game.shapes, px, 40, 680, 600, 3, Palette.ACTIVE);
        }
        if (!game.skin.has(UiSkin.BUTTON)) {
            for (var o : overlayOptions) {
                var b = o.bounds();
                game.shapes.setColor(Palette.PANEL);
                game.shapes.rect(b.x, b.y, b.width, b.height);
                Hud.outline(game.shapes, b.x, b.y, b.width, b.height, 2, Palette.ACTIVE);
            }
        }
        game.shapes.end();
        game.batch.begin();
        game.skin.draw(game.batch, UiSkin.PANEL, px, 40, 680, 600);
        for (var o : overlayOptions) {
            var b = o.bounds();
            game.skin.draw(game.batch, UiSkin.BUTTON, b.x, b.y, b.width, b.height);
        }
        textCentered(game.fonts.title, Palette.TEXT, t(overlay == Overlay.PAUSE ? "pause.title" : "settings.title"), 590);
        for (int i = 0; i < overlayOptions.size(); i++) {
            var b = overlayOptions.get(i).bounds();
            text(game.fonts.body, Palette.TEXT, rowLabel(i) + ". " + overlayOptions.get(i).label(), b.x + 12, b.y + b.height - 9);
        }
        textCentered(game.fonts.body, Palette.ACTIVE, overlayMessage, 108);
        textCentered(game.fonts.small, Palette.TEXT_DIM, t(overlay == Overlay.PAUSE ? "pause.help" : "settings.help"), 70);
        game.batch.end();
    }

    private void drawTip() {
        if (tips.isEmpty()) return;
        float w = 760;
        float x = (W - w) / 2;
        glyphs.setText(game.fonts.body, tips.peekFirst(), Palette.TEXT, w - 40, Align.left, true);
        float h = glyphs.height + 70;
        float y = 40;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        if (!game.skin.has(UiSkin.PANEL)) {
            game.shapes.begin(ShapeRenderer.ShapeType.Filled);
            game.shapes.setColor(Palette.PANEL);
            game.shapes.rect(x, y, w, h);
            Hud.outline(game.shapes, x, y, w, h, 3, Palette.ACTIVE);
            game.shapes.end();
        }
        game.batch.begin();
        game.skin.draw(game.batch, UiSkin.PANEL, x, y, w, h);
        game.fonts.body.draw(game.batch, glyphs, x + 20, y + h - 20);
        text(game.fonts.small, Palette.TEXT_DIM, t("tip.dismiss"), x + 20, y + 22);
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
        for (var o : options) {
            o.bounds().set(x, y - 40, width, 36);
            y -= 44;
        }
    }

    protected void drawOptionShapes(ShapeRenderer s) {
        if (game.skin.has(UiSkin.BUTTON)) return;
        for (var o : options) {
            var b = o.bounds();
            s.setColor(o.enabled() ? Palette.PANEL : Palette.BACKGROUND);
            s.rect(b.x, b.y, b.width, b.height);
            Hud.outline(s, b.x, b.y, b.width, b.height, 2, o.enabled() ? Palette.ACTIVE : Palette.BAR_BACK);
        }
    }

    /** Draws the button frames (if skinned) for every option; call at the start of the text pass. */
    protected void drawOptionSkins() {
        for (var o : options) {
            var b = o.bounds();
            game.skin.draw(game.batch, o.enabled() ? UiSkin.BUTTON : UiSkin.BUTTON_DISABLED, b.x, b.y, b.width, b.height);
        }
    }

    protected void drawOptionText() {
        drawOptionSkins();
        for (int i = 0; i < options.size(); i++) {
            var o = options.get(i);
            var b = o.bounds();
            var font = game.fonts.body;
            font.setColor(o.enabled() ? Palette.TEXT : Palette.TEXT_DIM);
            font.draw(game.batch, (i + 1) + ". " + o.label(), b.x + 12, b.y + b.height - 10);
        }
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

    protected void drawRunHudShapes(ShapeRenderer s, float x, float y) {
        var run = game.run();
        Hud.bar(s, x, y, RUN_HUD_W, 24, (float) run.hp() / run.maxHp(), Palette.HP);
    }

    protected void drawRunHudText(float x, float y) {
        var run = game.run();
        var font = game.fonts.body;
        barDecor(x, y, RUN_HUD_W, 24, SpriteNames.ICON_HP);
        text(font, Palette.TEXT, t("hud.hp", run.hp(), run.maxHp()), x + 26, y + 20);
        game.sprites.draw(game.batch, SpriteNames.ICON_GOLD, x, y - 30, 1);
        text(font, Palette.TEXT, t("hud.gold", run.gold()), x + 22, y - 12);
        text(font, Palette.TEXT, t("hud.potions", potionList()), x, y - 40);
    }

    protected String potionList() {
        var potions = game.run().potions();
        if (potions.isEmpty()) return t("hud.potions.none");
        var sb = new StringBuilder();
        for (int i = 0; i < potions.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(t("potion." + potions.get(i)));
        }
        return sb.toString();
    }
}
