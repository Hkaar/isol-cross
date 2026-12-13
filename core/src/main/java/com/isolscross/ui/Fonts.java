// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.Disposable;

/**
 * Press Start 2P for all text, SIL OFL 1.1 (assets/fonts/OFL.txt). Every size is a multiple of its 8 px grid so
 * glyphs stay crisp.
 */
public final class Fonts implements Disposable {
    /** 8 px: crossword cell numbers and lock counters only. */
    public final BitmapFont cellLabel;
    public final BitmapFont body;
    public final BitmapFont large;
    public final BitmapFont title;
    private static final int SMALL = 8;
    private static final int BODY = 16;
    private static final int LARGE = 24;
    private static final int TITLE = 32;

    private final BitmapFont[] fromCell;
    private final BitmapFont[] fromBody;
    private final BitmapFont[] fromLarge;
    private final BitmapFont[] fromTitle;

    public Fonts() {
        var generator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/PressStart2P-Regular.ttf"));
        try {
            cellLabel = generate(generator, SMALL);
            body = generate(generator, BODY);
            large = generate(generator, LARGE);
            title = generate(generator, TITLE);
            fromCell = new BitmapFont[] {cellLabel};
            fromBody = new BitmapFont[] {body};
            fromLarge = new BitmapFont[] {large, body};
            fromTitle = new BitmapFont[] {title, large, body};
        } finally {
            generator.dispose();
        }
    }

    private static BitmapFont generate(FreeTypeFontGenerator generator, int size) {
        var p = new FreeTypeFontParameter();
        p.size = size;
        p.hinting = FreeTypeFontGenerator.Hinting.None;
        p.minFilter = Texture.TextureFilter.Nearest;
        p.magFilter = Texture.TextureFilter.Nearest;
        var font = generator.generateFont(p);
        font.setUseIntegerPositions(true);
        // The font's own line height leaves wrapped lines touching.
        font.getData().setLineHeight(Math.round(size * 1.4f));
        return font;
    }

    /** Pixel size the font was generated at. */
    public float size(BitmapFont f) {
        if (f == cellLabel) return SMALL;
        if (f == body) return BODY;
        if (f == large) return LARGE;
        if (f == title) return TITLE;
        throw new IllegalArgumentException("Not a game font");
    }

    /** Height of the capital letters. libGDX draws a line with its capital tops at y, so this centers text. */
    public float cap(BitmapFont f) {
        return f.getCapHeight();
    }

    /** {@code f} and every smaller game font, largest first. Shared array: do not modify. */
    public BitmapFont[] downFrom(BitmapFont f) {
        if (f == cellLabel) return fromCell;
        if (f == body) return fromBody;
        if (f == large) return fromLarge;
        if (f == title) return fromTitle;
        throw new IllegalArgumentException("Not a game font");
    }

    @Override
    public void dispose() {
        cellLabel.dispose();
        body.dispose();
        large.dispose();
        title.dispose();
    }
}
