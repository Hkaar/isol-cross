// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import com.badlogic.gdx.assets.loaders.FileHandleResolver;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.ObjectMap;

/**
 * Loads sprites from {@code art/<name>.png} when present (an artist override), otherwise from the
 * hand-authored {@code art/<name>.sprite}. {@code pattern_*} textures use Repeat wrap so they can
 * be tiled with u/v beyond 1. Textures are created lazily on first {@link #get}, so construct and
 * use this on the render thread after {@code create()}.
 */
public final class Sprites implements Disposable {
    public static final String DIR = "art/";

    private final FileHandleResolver resolver;
    private final ObjectMap<String, Texture> textures = new ObjectMap<>();
    private final ObjectMap<String, TextureRegion> regions = new ObjectMap<>();
    private TextureRegion pixel;

    public Sprites() {
        this(new InternalFileHandleResolver());
    }

    public Sprites(FileHandleResolver resolver) {
        this.resolver = resolver;
    }

    public void preload(Iterable<String> names) {
        for (String name : names) get(name);
    }

    public boolean exists(String name) {
        return resolver.resolve(DIR + name + ".png").exists() || resolver.resolve(DIR + name + ".sprite").exists();
    }

    public TextureRegion get(String name) {
        TextureRegion region = regions.get(name);
        if (region == null) {
            Texture texture = load(name);
            textures.put(name, texture);
            region = new TextureRegion(texture);
            regions.put(name, region);
        }
        return region;
    }

    /** Draws at a whole-number scale (rounded, at least 1) on whole pixels, so art stays crisp. */
    public void draw(SpriteBatch batch, String name, float x, float y, float scale) {
        TextureRegion region = get(name);
        int s = Math.max(1, Math.round(scale));
        batch.draw(region, Math.round(x), Math.round(y), region.getRegionWidth() * s, region.getRegionHeight() * s);
    }

    /** A 1×1 white region for filled rects drawn through the batch (tint with {@code batch.setColor}). */
    public TextureRegion pixel() {
        if (pixel == null) {
            Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            try {
                pixmap.drawPixel(0, 0, 0xffffffff);
                pixel = new TextureRegion(new Texture(pixmap));
            } finally {
                pixmap.dispose();
            }
        }
        return pixel;
    }

    private Texture load(String name) {
        FileHandle png = resolver.resolve(DIR + name + ".png");
        Texture texture;
        if (png.exists()) {
            texture = new Texture(png);
        } else {
            FileHandle sprite = resolver.resolve(DIR + name + ".sprite");
            if (!sprite.exists()) {
                throw new GdxRuntimeException("Missing sprite '" + name + "': neither " + png.path() + " nor "
                        + sprite.path() + " exists");
            }
            SpriteData data;
            try {
                data = SpriteData.parse(sprite.readString("UTF-8"));
            } catch (IllegalArgumentException e) {
                throw new GdxRuntimeException("Bad sprite file " + sprite.path() + ": " + e.getMessage(), e);
            }
            texture = textureOf(data);
        }
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        if (name.startsWith(SpriteNames.PATTERN_PREFIX)) {
            texture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        }
        return texture;
    }

    private static Texture textureOf(SpriteData data) {
        Pixmap pixmap = new Pixmap(data.width(), data.height(), Pixmap.Format.RGBA8888);
        try {
            pixmap.setBlending(Pixmap.Blending.None);
            for (int y = 0; y < data.height(); y++) {
                for (int x = 0; x < data.width(); x++) pixmap.drawPixel(x, y, data.pixel(x, y));
            }
            return new Texture(pixmap);
        } finally {
            pixmap.dispose();
        }
    }

    @Override
    public void dispose() {
        for (Texture t : textures.values()) t.dispose();
        textures.clear();
        regions.clear();
        if (pixel != null) {
            pixel.getTexture().dispose();
            pixel = null;
        }
    }
}
