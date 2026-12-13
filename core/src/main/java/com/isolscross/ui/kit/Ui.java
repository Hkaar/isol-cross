// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.ui.Palette;

/** Per-screen drawing context: text helpers, sprites, the hover tip and the queued menu cursor. */
public final class Ui {
    public record Tip(String title, String body) {}

    public final IsolsCross game;
    public final Chrome chrome;
    public final GlyphLayout glyphs = new GlyphLayout();
    private final Vector2 mouse;
    private final float[] fitWidths = new float[4];
    private Tip hovered;
    private boolean pendingCursor;
    private float cursorX, cursorY;

    public Ui(IsolsCross game, Vector2 mouse) {
        this.game = game;
        this.mouse = mouse;
        this.chrome = new Chrome(game);
    }

    public String t(String key, Object... args) {
        return args.length == 0 ? game.strings.get(key) : game.strings.format(key, args);
    }

    public Vector2 pointer() { return mouse; }

    public boolean pointerIn(Box b) { return b.contains(mouse.x, mouse.y); }

    public void beginFrame() { hovered = null; }

    public Tip hovered() { return hovered; }

    /** Registers a hover tooltip for a rect; call from the text pass. First hit this frame wins. */
    public void hover(float x, float y, float w, float h, String title, String body) {
        if (hovered == null && mouse.x >= x && mouse.x <= x + w && mouse.y >= y && mouse.y <= y + h) {
            hovered = new Tip(title, body);
        }
    }

    public void hover(Box b, String title, String body) {
        hover(b.x(), b.y(), b.w(), b.h(), title, body);
    }

    public void sprite(String name, float x, float y, int scale) {
        game.sprites.draw(game.batch, name, x, y, scale);
    }

    public void sprite(String name, float x, float y, int scale, Color tint) {
        game.batch.setColor(tint);
        game.sprites.draw(game.batch, name, x, y, scale);
        game.batch.setColor(Color.WHITE);
    }

    public float lineH(BitmapFont f) { return f.getLineHeight(); }

    public float cap(BitmapFont f) { return game.fonts.cap(f); }

    public void text(BitmapFont font, Color color, String s, float x, float y) {
        font.setColor(color);
        font.draw(game.batch, s, x, y);
    }

    public void textCentered(BitmapFont font, Color color, String s, float y) {
        font.setColor(color);
        font.draw(game.batch, s, 0, y, Theme.W, Align.center, false);
    }

    /** One line vertically centred in {@code row}, aligned within its width; never wraps. */
    public void label(BitmapFont f, Color c, String s, Box row, int align) {
        f.setColor(c);
        f.draw(game.batch, s, row.x(), row.y() + (row.h() + cap(f)) / 2, row.w(), align, false);
    }

    /** Draws wrapped text and returns its height. */
    public float textWrapped(BitmapFont font, Color color, String s, float x, float y, float width) {
        glyphs.setText(font, s, color, width, Align.left, true);
        font.draw(game.batch, glyphs, x, y);
        return glyphs.height;
    }

    /** The first of {@code preferred} and its smaller fonts whose {@code s} fits {@code maxWidth}; else the smallest. */
    public BitmapFont fitFont(String s, float maxWidth, BitmapFont preferred) {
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
    public float textFit(BitmapFont preferred, Color color, String s, float x, float top, float maxWidth, int align) {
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

    /** A bar's frame slot over its fill, plus a HUD icon at its left end. Text pass. */
    public void barDecor(float x, float y, float w, float h, String icon) {
        game.skin.draw(game.batch, com.isolscross.ui.UiSkin.BAR_FRAME, x, y, w, h);
        if (icon != null) game.sprites.draw(game.batch, icon, x + 4, y + (h - 16) / 2, 1);
    }

    /** Text centered in a rect with a drop shadow, for labels drawn over bars. Text pass. */
    public void barLabel(BitmapFont font, String s, float x, float y, float w, float h) {
        float off = font == game.fonts.cellLabel ? 1 : 2;
        float top = y + (h + game.fonts.cap(font)) / 2;
        font.setColor(Palette.EDGE_DARK);
        font.draw(game.batch, s, x + off, top - off, w, Align.center, false);
        font.setColor(Palette.TEXT);
        font.draw(game.batch, s, x, top, w, Align.center, false);
    }

    /** Single-line width of {@code text} in {@code font}. */
    public float textWidth(BitmapFont font, String text) {
        if (text == null || text.isEmpty()) return 0;
        glyphs.setText(font, text);
        return glyphs.width;
    }

    /** Wrapped height of {@code text} at {@code maxWidth}. */
    public float wrappedHeight(BitmapFont font, String text, float maxWidth) {
        if (text == null || text.isEmpty()) return 0;
        glyphs.setText(font, text, Palette.TEXT, maxWidth, Align.left, true);
        return glyphs.height;
    }

    private int lines(BitmapFont f, String s, float width) {
        glyphs.setText(f, s, Palette.TEXT, width, Align.left, true);
        return Math.round((glyphs.height - cap(f)) / lineH(f)) + 1;
    }

    /** {@code s} if it wraps into at most {@code maxLines}; else cut at a word end and ended with "...". */
    public String clampLines(BitmapFont f, String s, float width, int maxLines) {
        if (s == null || s.isEmpty() || lines(f, s, width) <= maxLines) return s;
        var t = s;
        for (int sp = t.lastIndexOf(' '); sp >= 0; sp = t.lastIndexOf(' ')) {
            t = t.substring(0, sp);
            if (lines(f, t + "...", width) <= maxLines) return t + "...";
        }
        while (t.length() > 1) {
            t = t.substring(0, t.length() - 1);
            if (lines(f, t + "...", width) <= maxLines) return t + "...";
        }
        return "...";
    }

    public void queueCursor(float cx, float cy) {
        pendingCursor = true;
        cursorX = cx;
        cursorY = cy;
    }

    /** Draws the queued cursor from inside an open batch pass. */
    public void flushCursor() {
        if (!pendingCursor) return;
        game.batch.end();
        drawPendingCursor();
        game.batch.begin();
    }

    public boolean cursorPending() { return pendingCursor; }

    public void drawPendingCursor() {
        pendingCursor = false;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        chrome.soulCursor(game.shapes, cursorX, cursorY, Palette.ACTIVE);
        game.shapes.end();
    }

    /** Draws a widget as its own layer: shapes, then skinned frames and text. */
    public void drawLayer(Widget w) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        game.shapes.begin(ShapeRenderer.ShapeType.Filled);
        w.shapes(this);
        game.shapes.end();
        game.batch.begin();
        chrome.flush(game.batch);
        w.text(this);
        game.batch.end();
    }
}
