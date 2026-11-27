package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.isolscross.IsolsCross;
import com.isolscross.map.MapNode;
import com.isolscross.map.NodeType;
import com.isolscross.ui.art.SpriteNames;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Floor map (spec §4.1): pick the next reachable node by number key or click. */
public final class MapScreen extends BaseScreen {
    private static final float MAP_X = 60;
    private static final float MAP_W = 780;
    private static final float MAP_BOTTOM = 80;
    private static final float MAP_TOP = 560;
    private static final float NODE_R = 24;
    private static final float PANEL_X = 884;

    private final Map<MapNode, Vector2> positions = new HashMap<>();
    private final List<MapNode> choices;
    private float time;

    public MapScreen(IsolsCross game) {
        super(game);
        var map = game.run().map();
        int paths = 0;
        for (var n : map.nodes()) paths = Math.max(paths, n.path() + 1);
        float bossDepth = map.boss().depth();
        for (var n : map.nodes()) {
            float y = MAP_BOTTOM + (MAP_TOP - MAP_BOTTOM) * n.depth() / bossDepth;
            float x = n.type() == NodeType.BOSS ? MAP_X + MAP_W / 2 : MAP_X + MAP_W * (n.path() + 0.5f) / paths;
            positions.put(n, new Vector2(x, y));
        }
        choices = game.run().choices();
        for (var c : choices) addOption(t("node." + c.type()), true, () -> game.enterNode(c));
        addOption(t("map.inventory"), true, game::showInventory);
    }

    @Override
    protected String bannerTitle() {
        return t("map.title", game.run().floor());
    }

    @Override
    protected String topBarInfo() {
        return t("hud.score", game.run().score().total());
    }

    @Override
    protected void update(float delta) {
        time += delta;
    }

    @Override
    protected boolean onTouch(float x, float y) {
        for (var c : choices) {
            if (positions.get(c).dst(x, y) <= NODE_R + 4) {
                game.enterNode(c);
                return true;
            }
        }
        return false;
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var run = game.run();
        var map = run.map();
        chrome.parchment(s, 24, 24, 836, 584);
        var ink = Palette.PARCHMENT_INK;
        for (var n : map.nodes()) {
            var a = positions.get(n);
            for (var m : map.next(n)) {
                var b = positions.get(m);
                boolean taken = run.visited().contains(n) && run.visited().contains(m);
                if (taken) {
                    s.setColor(Palette.HP);
                    s.rectLine(a.x, a.y, b.x, b.y, 4);
                } else {
                    s.setColor(ink.r, ink.g, ink.b, 0.55f);
                    float len = a.dst(b);
                    for (float d = 0; d <= len; d += 14) {
                        float f = d / len;
                        s.circle(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f, 2.5f, 8);
                    }
                }
            }
        }
        int selected = selectedOption();
        for (var n : map.nodes()) {
            var p = positions.get(n);
            boolean visited = run.visited().contains(n);
            int choice = choices.indexOf(n);
            if (choice >= 0) {
                if (choice == selected) {
                    s.setColor(Palette.ACTIVE);
                    s.circle(p.x, p.y, NODE_R + 9, 32);
                    s.setColor(Palette.PARCHMENT);
                    s.circle(p.x, p.y, NODE_R + 7, 32);
                }
                s.setColor(Palette.ACTIVE);
                s.circle(p.x, p.y, NODE_R + 5 + 2 * (float) Math.sin(time * 4), 32);
            } else if (n.equals(run.current())) {
                s.setColor(Palette.TEXT);
                s.circle(p.x, p.y, NODE_R + 5, 32);
            }
            s.setColor(ink);
            s.circle(p.x, p.y, NODE_R + 2, 32);
            s.setColor(visited ? Palette.BAR_BACK : Palette.PANEL);
            s.circle(p.x, p.y, NODE_R, 32);
        }
        chrome.panel(s, PANEL_X - 8, 400, 372, 216);
        layoutOptions(PANEL_X, 360, 340);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        var run = game.run();
        for (var n : run.map().nodes()) {
            var p = positions.get(n);
            game.batch.setColor(run.visited().contains(n) ? Color.GRAY : Color.WHITE);
            game.sprites.draw(game.batch, nodeSprite(n.type()), p.x - 16, p.y - 16, 2);
            hover(p.x - NODE_R, p.y - NODE_R, 2 * NODE_R, 2 * NODE_R, t("node." + n.type()), t("tip.node." + n.type()));
        }
        game.batch.setColor(Color.WHITE);
        text(game.fonts.body, Palette.ACTIVE, t("map.legend"), PANEL_X + 8, 604);
        float legendTop = 570;
        for (var type : NodeType.values()) {
            game.sprites.draw(game.batch, nodeSprite(type), PANEL_X + 8, legendTop - 14, 1);
            text(game.fonts.small, Palette.TEXT, t("node." + type), PANEL_X + 34, legendTop - 2);
            legendTop -= 28;
        }
        for (int i = 0; i < choices.size(); i++) {
            var p = positions.get(choices.get(i));
            text(game.fonts.body, Palette.PARCHMENT_INK, Integer.toString(i + 1), p.x + NODE_R + 8, p.y + 8);
        }
        text(game.fonts.body, Palette.TEXT, t("map.choose"), PANEL_X, 384);
        drawOptionText();
        text(game.fonts.small, Palette.TEXT_DIM, t("map.help"), 24, 18);
    }

    private static String nodeSprite(NodeType type) {
        return switch (type) {
            case COMBAT -> SpriteNames.NODE_COMBAT;
            case ELITE -> SpriteNames.NODE_ELITE;
            case SHOP -> SpriteNames.NODE_SHOP;
            case CAMPFIRE -> SpriteNames.NODE_CAMPFIRE;
            case CHEST -> SpriteNames.NODE_CHEST;
            case BOSS -> SpriteNames.NODE_BOSS;
        };
    }
}
