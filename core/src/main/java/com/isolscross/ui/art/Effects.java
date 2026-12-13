// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui.art;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Short sprite effects played over a combat screen; each runs once and is dropped. */
public final class Effects {
    private static final class Fx {
        final Vfx vfx;
        final float cx;
        final float cy;
        final int scale;
        float age;

        Fx(Vfx vfx, float cx, float cy, int scale) {
            this.vfx = vfx;
            this.cx = cx;
            this.cy = cy;
            this.scale = scale;
        }
    }

    private final List<Fx> live = new ArrayList<>();
    private final Map<Vfx, TextureRegion[]> frames = new EnumMap<>(Vfx.class);

    /** Starts {@code vfx} centred on (cx, cy), drawn at a whole-number {@code scale}. */
    public void play(Vfx vfx, float cx, float cy, int scale) {
        live.add(new Fx(vfx, cx, cy, scale));
    }

    public void update(float delta) {
        for (var fx : live) fx.age += delta;
        live.removeIf(fx -> fx.age >= fx.vfx.duration());
    }

    public int active() {
        return live.size();
    }

    public void draw(Sprites sprites, SpriteBatch batch) {
        for (var fx : live) {
            var v = fx.vfx;
            float w = v.frameW() * fx.scale;
            float h = v.frameH() * fx.scale;
            batch.draw(regions(sprites, v)[v.frame(fx.age)], fx.cx - w / 2, fx.cy - h / 2, w, h);
        }
    }

    private TextureRegion[] regions(Sprites sprites, Vfx v) {
        return frames.computeIfAbsent(v, k -> {
            var sheet = sprites.get(k.sheet());
            var out = new TextureRegion[k.frames()];
            for (int i = 0; i < out.length; i++) {
                out[i] = new TextureRegion(sheet.getTexture(), i * k.frameW(), 0, k.frameW(), k.frameH());
            }
            return out;
        });
    }
}
