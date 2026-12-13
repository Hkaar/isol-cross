// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.lwjgl3;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.utils.BufferUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.isolscross.IsolsCross;
import com.isolscross.combat.EnemyTier;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;
import com.isolscross.run.Reward;
import com.isolscross.run.DifficultyLevel;
import com.isolscross.ui.CampfireScreen;
import com.isolscross.ui.ChestScreen;
import com.isolscross.ui.ShopScreen;
import java.util.List;

/**
 * Developer tool: walks every screen of a fresh run and writes a PNG of each to the folder given as the
 * first argument. Run it through {@code ./gradlew lwjgl3:uiTour}, which points user.home at a scratch
 * folder so the tour never touches the real saves or player.db.
 */
public class UiTour {
    private record Step(String name, Runnable setup, int settle) {
        Step(String name, Runnable setup) {
            this(name, setup, SETTLE_FRAMES);
        }
    }

    /** Frames each screen renders before its capture, so fades and layout settle. */
    private static final int SETTLE_FRAMES = 45;

    public static void main(String[] args) {
        var dir = new java.io.File(args.length > 0 ? args[0] : "build/ui-tour");
        dir.mkdirs();
        var config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Isol's Cross UI tour");
        config.setWindowedMode(1280, 720);
        config.setResizable(false);
        config.useVsync(false);
        config.setForegroundFPS(120);
        new Lwjgl3Application(new Tour(dir), config);
    }

    private static final class Tour extends IsolsCross {
        private final java.io.File dir;
        private List<Step> steps;
        private int step = -1;
        private int frames;

        Tour(java.io.File dir) {
            super(1L);
            this.dir = dir;
        }

        @Override
        public void create() {
            super.create();
            steps = List.of(
                    new Step("01_main_menu", () -> {}),
                    new Step("02_descents", this::showSaveSlots),
                    new Step("03_records", this::showRecords),
                    new Step("04_difficulty", () -> openSlot(1)),
                    new Step("05_skill_choice", () -> startRun(DifficultyLevel.NORMAL)),
                    new Step("06_map", () -> chooseStartingSkill(SkillId.CROSS_SLASH)),
                    new Step("07_inventory", this::showInventory),
                    new Step("08_combat_tutorial", () -> startCombat(EnemyTier.STANDARD)),
                    new Step("09_combat", () -> {
                        finishTutorial();
                        startCombat(EnemyTier.STANDARD);
                    }),
                    new Step("09b_combat_vfx", () -> {
                        type("ATE");
                        key(Keys.ENTER);
                    }, 12),
                    new Step("10_combat_typed", () -> type("ABC")),
                    new Step("11_pause", () -> key(Keys.ESCAPE)),
                    new Step("11b_settings", () -> key(Keys.NUM_2)),
                    new Step("11c_controls", () -> {
                        key(Keys.ESCAPE);
                        key(Keys.NUM_3);
                    }),
                    new Step("12_combat_elite", () -> startCombat(EnemyTier.ELITE)),
                    new Step("13_combat_boss", () -> startCombat(EnemyTier.BOSS)),
                    new Step("14_shop", () -> setScreen(new ShopScreen(this))),
                    new Step("14b_shop_rich", () -> {
                        run().applyReward(new Reward(500, List.of(), null, null));
                        setScreen(new ShopScreen(this));
                    }),
                    new Step("15_campfire", () -> setScreen(new CampfireScreen(this))),
                    new Step("16_chest", () -> setScreen(new ChestScreen(this))),
                    new Step("16b_inventory_full", () -> {
                        for (var id : ItemId.values()) if (!run().owns(id)) run().grant(id);
                        for (var s : SkillId.values()) if (!run().skills().contains(s)) run().learn(s);
                        showInventory();
                    }),
                    new Step("17_run_end", () -> {
                        loseRun("bone_acolyte");
                        endRun();
                    }));
        }

        private static void key(int keycode) {
            var input = Gdx.input.getInputProcessor();
            input.keyDown(keycode);
            input.keyUp(keycode);
        }

        private static void type(String letters) {
            var input = Gdx.input.getInputProcessor();
            for (char c : letters.toCharArray()) {
                input.keyDown(Keys.valueOf(String.valueOf(c)));
                input.keyTyped(c);
                input.keyUp(Keys.valueOf(String.valueOf(c)));
            }
        }

        @Override
        public void render() {
            super.render();
            if (step >= 0 && ++frames < steps.get(step).settle()) return;
            if (step >= 0) capture(steps.get(step).name());
            if (++step >= steps.size()) {
                Gdx.app.exit();
                return;
            }
            frames = 0;
            steps.get(step).setup().run();
        }

        private void capture(String name) {
            int w = Gdx.graphics.getBackBufferWidth();
            int h = Gdx.graphics.getBackBufferHeight();
            byte[] pixels = ScreenUtils.getFrameBufferPixels(0, 0, w, h, true);
            for (int i = 3; i < pixels.length; i += 4) pixels[i] = (byte) 255;
            var pixmap = new Pixmap(w, h, Pixmap.Format.RGBA8888);
            BufferUtils.copy(pixels, 0, pixmap.getPixels(), pixels.length);
            PixmapIO.writePNG(Gdx.files.absolute(new java.io.File(dir, name + ".png").getAbsolutePath()), pixmap);
            pixmap.dispose();
        }
    }
}
