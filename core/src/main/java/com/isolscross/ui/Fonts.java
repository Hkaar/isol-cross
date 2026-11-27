package com.isolscross.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;
import com.badlogic.gdx.utils.Disposable;

/** Press Start 2P (SIL OFL 1.1, assets/fonts/OFL.txt). A pixel font: sizes stay on its 8 px grid. */
public final class Fonts implements Disposable {
    public final BitmapFont small;
    public final BitmapFont body;
    public final BitmapFont large;
    public final BitmapFont title;
    private final BitmapFont[] fromSmall;
    private final BitmapFont[] fromBody;
    private final BitmapFont[] fromLarge;
    private final BitmapFont[] fromTitle;

    public Fonts() {
        var generator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/PressStart2P-Regular.ttf"));
        try {
            small = generate(generator, 8);
            body = generate(generator, 16);
            large = generate(generator, 24);
            title = generate(generator, 32);
            fromSmall = new BitmapFont[] {small};
            fromBody = new BitmapFont[] {body, small};
            fromLarge = new BitmapFont[] {large, body, small};
            fromTitle = new BitmapFont[] {title, large, body, small};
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

    /** Pixel size the font was generated at (8 / 16 / 24 / 32). */
    public float size(BitmapFont f) {
        if (f == small) return 8;
        if (f == body) return 16;
        if (f == large) return 24;
        if (f == title) return 32;
        throw new IllegalArgumentException("Not a game font");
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
