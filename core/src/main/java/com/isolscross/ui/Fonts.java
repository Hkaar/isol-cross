package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.Disposable;

/**
 * Pixelify Sans for running text (small, body) and Press Start 2P for headings (large, title); both SIL OFL 1.1
 * (assets/fonts/OFL-PixelifySans.txt, OFL.txt). Press Start 2P stays on its 8 px grid; Pixelify Sans is
 * narrower and stays readable at small sizes.
 */
public final class Fonts implements Disposable {
    public final BitmapFont small;
    public final BitmapFont body;
    public final BitmapFont large;
    public final BitmapFont title;
    private static final int SMALL = 14;
    private static final int BODY = 20;
    private static final int LARGE = 24;
    private static final int TITLE = 32;

    private final BitmapFont[] fromSmall;
    private final BitmapFont[] fromBody;
    private final BitmapFont[] fromLarge;
    private final BitmapFont[] fromTitle;

    public Fonts() {
        var text = new FreeTypeFontGenerator(Gdx.files.internal("fonts/PixelifySans.ttf"));
        var heading = new FreeTypeFontGenerator(Gdx.files.internal("fonts/PressStart2P-Regular.ttf"));
        try {
            small = generate(text, SMALL);
            body = generate(text, BODY);
            large = generate(heading, LARGE);
            title = generate(heading, TITLE);
            fromSmall = new BitmapFont[] {small};
            fromBody = new BitmapFont[] {body, small};
            fromLarge = new BitmapFont[] {large, body, small};
            fromTitle = new BitmapFont[] {title, large, body, small};
        } finally {
            text.dispose();
            heading.dispose();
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
        if (f == small) return SMALL;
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
        if (f == small) return fromSmall;
        if (f == body) return fromBody;
        if (f == large) return fromLarge;
        if (f == title) return fromTitle;
        throw new IllegalArgumentException("Not a game font");
    }

    @Override
    public void dispose() {
        small.dispose();
        body.dispose();
        large.dispose();
        title.dispose();
    }
}
