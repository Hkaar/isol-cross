// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.kit;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Align;
import com.isolscross.ui.Palette;

/** The reusable content block: frame, icon, title (+tag), subtitle, body and a footer row. */
public final class Card implements Widget {
    public enum Frame { NONE, PANEL, BUTTON, BUTTON_ACTIVE, BUTTON_DISABLED }

    private static final float SMALL_ICON = 16;

    private Box box = new Box(0, 0, 0, 0);
    private Frame frame = Frame.NONE;
    private float pad = Theme.PANEL_PAD;
    private String icon;
    private int iconScale = 1;
    private Color iconTint = Color.WHITE;
    private String title, tag, subtitle, body, footL, footR;
    private BitmapFont titleFont;
    private Color titleColor, tagColor, subColor, bodyColor, footLColor, footRColor;
    private int titleLines = 2, bodyLines;
    private String tagIcon, subIcon, footIcon;

    public Card(Box box) { this.box = box; }

    public Card() {}

    public Box box() { return box; }

    public Card box(Box b) { box = b; return this; }

    public Card frame(Frame f) { frame = f; return this; }

    public Card pad(float p) { pad = p; return this; }

    public Card icon(String sprite, int scale) { icon = sprite; iconScale = scale; return this; }

    public Card iconTint(Color c) { iconTint = c; return this; }

    public Card title(String text, BitmapFont font, Color color, int maxLines) {
        title = text;
        titleFont = font;
        titleColor = color;
        titleLines = maxLines;
        return this;
    }

    /** Title in the body font. */
    public Card title(String text, Color color, int maxLines) { return title(text, null, color, maxLines); }

    /** Title in the body font, up to two lines. */
    public Card title(String text, Color color) { return title(text, null, color, 2); }

    public Card tag(String text, Color color, String iconOrNull) {
        tag = text;
        tagColor = color;
        tagIcon = iconOrNull;
        return this;
    }

    public Card subtitle(String text, Color color, String iconOrNull) {
        subtitle = text;
        subColor = color;
        subIcon = iconOrNull;
        return this;
    }

    public Card body(String text, Color color, int maxLines) {
        body = text;
        bodyColor = color;
        bodyLines = maxLines;
        return this;
    }

    public Card footer(String left, Color leftColor, String leftIconOrNull, String right, Color rightColor) {
        footL = left;
        footLColor = leftColor;
        footIcon = leftIconOrNull;
        footR = right;
        footRColor = rightColor;
        return this;
    }

    private boolean hasFooter() { return footL != null || footR != null; }

    private float iconW(Ui ui) {
        return icon == null ? 0 : ui.game.sprites.get(icon).getRegionWidth() * iconScale;
    }

    private float iconH(Ui ui) {
        return icon == null ? 0 : ui.game.sprites.get(icon).getRegionHeight() * iconScale;
    }

    private BitmapFont tf(Ui ui) { return titleFont == null ? ui.game.fonts.body : titleFont; }

    private float tagW(Ui ui) {
        if (tag == null) return 0;
        return ui.textWidth(ui.game.fonts.body, tag) + (tagIcon == null ? 0 : SMALL_ICON + Theme.SPACE_XS);
    }

    private float textColumnW(Ui ui, float width) {
        return width - 2 * pad - (icon == null ? 0 : iconW(ui) + Theme.ICON_GAP);
    }

    /** Draws the text stack when {@code draw}; returns its height either way. */
    private float stack(Ui ui, float x, float top, float w, boolean draw) {
        var fonts = ui.game.fonts;
        var body = fonts.body;
        float y = top;
        boolean any = false;
        if (title != null) {
            var f = tf(ui);
            float tw = tag == null ? w : w - tagW(ui) - Theme.SPACE_M;
            var t = ui.clampLines(f, title, tw, titleLines);
            if (draw) {
                ui.glyphs.setText(f, t, titleColor, tw, Align.left, true);
                f.draw(ui.game.batch, ui.glyphs, x, y);
                if (tag != null) {
                    float tx = x + w - tagW(ui);
                    if (tagIcon != null) {
                        ui.sprite(tagIcon, tx, y - ui.cap(body) / 2 - SMALL_ICON / 2, 1);
                        tx += SMALL_ICON + Theme.SPACE_XS;
                    }
                    ui.text(body, tagColor, tag, tx, y);
                }
            }
            float h = Math.max(ui.wrappedHeight(f, t, tw), ui.cap(f));
            y -= h;
            any = true;
        }
        if (subtitle != null) {
            if (any) y -= Theme.BLOCK_GAP;
            if (draw) {
                float sx = x;
                if (subIcon != null) {
                    ui.sprite(subIcon, x, y - ui.cap(body) / 2 - SMALL_ICON / 2, 1);
                    sx += SMALL_ICON + Theme.SPACE_XS;
                }
                var t = ui.clampLines(body, subtitle, w - (sx - x), 1);
                ui.text(body, subColor, t, sx, y);
            }
            y -= ui.cap(body);
            any = true;
        }
        if (this.body != null && !this.body.isEmpty()) {
            if (any) y -= Theme.BLOCK_GAP;
            var t = bodyLines > 0 ? ui.clampLines(body, this.body, w, bodyLines) : this.body;
            if (draw) ui.textWrapped(body, bodyColor, t, x, y, w);
            y -= Math.max(ui.wrappedHeight(body, t, w), ui.cap(body));
        }
        return top - y;
    }

    /** Height this card needs at {@code width}, from its own configuration. */
    public float measure(Ui ui, float width) {
        float w = textColumnW(ui, width);
        float stackH = stack(ui, 0, 0, w, false);
        if (hasFooter()) stackH += Theme.SPACE_M + ui.cap(ui.game.fonts.body);
        return 2 * pad + Math.max(iconH(ui), stackH);
    }

    @Override
    public void shapes(Ui ui) {
        var s = ui.game.shapes;
        switch (frame) {
            case NONE -> { }
            case PANEL -> ui.chrome.panel(s, box.x(), box.y(), box.w(), box.h(), Palette.FRAME);
            case BUTTON -> ui.chrome.button(s, box, Chrome.Look.NORMAL);
            case BUTTON_ACTIVE -> ui.chrome.button(s, box, Chrome.Look.HOVER);
            case BUTTON_DISABLED -> ui.chrome.button(s, box, Chrome.Look.DISABLED);
        }
    }

    @Override
    public void text(Ui ui) {
        var c = box.inset(pad);
        float textX = c.x();
        if (icon != null) {
            ui.sprite(icon, c.x(), c.top() - iconH(ui), iconScale, iconTint);
            textX += iconW(ui) + Theme.ICON_GAP;
        }
        float textW = c.right() - textX;
        stack(ui, textX, c.top(), textW, true);
        if (hasFooter()) {
            var body = ui.game.fonts.body;
            var row = new Box(textX, c.y(), textW, ui.cap(body));
            if (footL != null) {
                float lx = row.x();
                if (footIcon != null) {
                    ui.sprite(footIcon, lx, row.cy() - SMALL_ICON / 2, 1);
                    lx += SMALL_ICON + Theme.SPACE_XS;
                }
                ui.label(body, footLColor, footL, new Box(lx, row.y(), row.right() - lx, row.h()), Align.left);
            }
            if (footR != null) ui.label(body, footRColor, footR, row, Align.right);
        }
    }

}
