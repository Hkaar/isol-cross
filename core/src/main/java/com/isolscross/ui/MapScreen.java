package com.isolscross.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.isolscross.IsolsCross;
import com.isolscross.map.MapNode;
import com.isolscross.map.NodeType;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Floor map (spec §4.1): pick the next reachable node by number key, arrow keys + Enter, or click.
 * A floor taller than the parchment scrolls with the mouse wheel or Page Up/Page Down.
 */
public final class MapScreen extends BaseScreen {
    private static final float PARCHMENT_X = 24;
    private static final float PARCHMENT_Y = 78;
    private static final float PARCHMENT_W = 1232;
    private static final float PARCHMENT_H = 530;
    private static final float VIEW_X = 40;
    private static final float VIEW_Y = 92;
    private static final float VIEW_W = 1188;
    private static final float VIEW_H = 502;
    private static final float MAP_X = 76;
    private static final float MAP_W = 1116;
    private static final float NODE_R = 36;
    private static final int NODE_SCALE = 4;
    private static final float STEP = 130;
    private static final float MARGIN = 64;
    private static final float WHEEL_PIXELS = 60;

    /** Node centers in content coordinates: x on screen, y up from the bottom of the scrolled content. */
    private final Map<MapNode, Vector2> positions = new HashMap<>();
    private final List<MapNode> choices;
    private final float scrollMax;
    private float scroll;
    private int lastSelected = -2;
    private float time;

    public MapScreen(IsolsCross game) {
        super(game);
        var map = game.run().map();
        int paths = 0;
        for (var n : map.nodes()) paths = Math.max(paths, n.path() + 1);
        float bossDepth = map.boss().depth();
        float contentH = Math.max(VIEW_H, 2 * MARGIN + bossDepth * STEP);
        scrollMax = contentH - VIEW_H;
        for (var n : map.nodes()) {
            float y = MARGIN + (contentH - 2 * MARGIN) * n.depth() / bossDepth;
            float x = n.type() == NodeType.BOSS ? MAP_X + MAP_W / 2 : MAP_X + MAP_W * (n.path() + 0.5f) / paths;
            positions.put(n, new Vector2(x, y));
        }
        var sorted = new ArrayList<>(game.run().choices());
        sorted.sort(Comparator.comparingInt(MapNode::path));
        choices = List.copyOf(sorted);
        for (var c : choices) addOption(t("node." + c.type()), true, () -> game.enterNode(c));
        addPrimaryOption(t("map.inventory"), true, game::showInventory);
        if (!choices.isEmpty()) preselect(0);

        var focus = choices.isEmpty() ? game.run().current() : null;
        float focusY = 0;
        if (!choices.isEmpty()) {
            for (var c : choices) focusY += positions.get(c).y / choices.size();
        } else if (focus != null) {
            focusY = positions.get(focus).y;
        }
        scroll = MathUtils.clamp(focusY - VIEW_H / 2, 0, scrollMax);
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
    protected boolean onGearSlotClicked() {
        game.showInventory();
        return true;
    }

    private float screenY(Vector2 p) {
        return VIEW_Y + p.y - scroll;
    }

    private boolean visible(Vector2 p) {
        float y = screenY(p);
        return y >= VIEW_Y && y <= VIEW_Y + VIEW_H;
    }

    private void scrollTo(float value) {
        scroll = MathUtils.clamp(value, 0, scrollMax);
    }

    /** Scrolls just enough to bring a node (content y) fully into view. */
    private void reveal(float y) {
        float margin = NODE_R + 16;
        if (y - scroll < margin) scrollTo(y - margin);
        else if (y - scroll > VIEW_H - margin) scrollTo(y - (VIEW_H - margin));
    }

    @Override
    protected void update(float delta) {
        time += delta;
        int selected = selectedOption();
        if (selected != lastSelected) {
            lastSelected = selected;
            if (selected >= 0 && selected < choices.size()) reveal(positions.get(choices.get(selected)).y);
        }
    }

    @Override
    protected boolean onScroll(float amountY) {
        if (scrollMax <= 0) return false;
        scrollTo(scroll - amountY * WHEEL_PIXELS);
        return true;
    }

    @Override
    protected boolean onKeyDown(int keycode) {
        if (keycode == Input.Keys.I) {
            game.audio.play(Audio.Sfx.SELECT);
            game.showInventory();
            return true;
        }
        if (scrollMax <= 0) return false;
        switch (keycode) {
            case Input.Keys.PAGE_UP -> scrollTo(scroll + VIEW_H * 0.8f);
            case Input.Keys.PAGE_DOWN -> scrollTo(scroll - VIEW_H * 0.8f);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        var run = game.run();
        var map = run.map();
        chrome.parchment(s, PARCHMENT_X, PARCHMENT_Y, PARCHMENT_W, PARCHMENT_H);
        var opts = options();
        for (int i = 0; i < choices.size(); i++) {
            var p = positions.get(choices.get(i));
            float py = screenY(p);
            float bottom = Math.max(VIEW_Y, py - NODE_R);
            float top = Math.min(VIEW_Y + VIEW_H, py + NODE_R);
            if (top > bottom) opts.get(i).bounds().set(p.x - NODE_R, bottom, 2 * NODE_R, top - bottom);
            else opts.get(i).bounds().set(0, 0, 0, 0);
        }
        layoutPrimaryOption(choices.size());

        var ink = Palette.PARCHMENT_INK;
        beginClip(s, VIEW_X, VIEW_Y, VIEW_W, VIEW_H);
        for (var n : map.nodes()) {
            var a = positions.get(n);
            float ay = screenY(a);
            for (var m : map.next(n)) {
                var b = positions.get(m);
                float by = screenY(b);
                boolean taken = run.visited().contains(n) && run.visited().contains(m);
                if (taken) {
                    s.setColor(Palette.HP);
                    s.rectLine(a.x, ay, b.x, by, 6);
                } else {
                    s.setColor(ink.r, ink.g, ink.b, 0.55f);
                    float len = Vector2.dst(a.x, ay, b.x, by);
                    for (float d = 0; d <= len; d += 18) {
                        float f = d / len;
                        s.circle(a.x + (b.x - a.x) * f, ay + (by - ay) * f, 3.5f, 8);
                    }
                }
            }
        }
        int selected = selectedOption();
        for (var n : map.nodes()) {
            var p = positions.get(n);
            float py = screenY(p);
            boolean visited = run.visited().contains(n);
            int choice = choices.indexOf(n);
            if (choice >= 0) {
                if (choice == selected) {
                    s.setColor(Palette.ACTIVE);
                    s.circle(p.x, py, NODE_R + 9, 32);
                    s.setColor(Palette.PARCHMENT);
                    s.circle(p.x, py, NODE_R + 7, 32);
                }
                s.setColor(Palette.ACTIVE);
                s.circle(p.x, py, NODE_R + 5 + 2 * (float) Math.sin(time * 4), 32);
            } else if (n.equals(run.current())) {
                s.setColor(Palette.TEXT);
                s.circle(p.x, py, NODE_R + 5, 32);
            }
            s.setColor(ink);
            s.circle(p.x, py, NODE_R + 2, 32);
            s.setColor(visited ? Palette.BAR_BACK : Palette.PANEL);
            s.circle(p.x, py, NODE_R, 32);
        }
        endClip(s);
        if (scrollMax > 0) {
            float thumb = VIEW_H * VIEW_H / (VIEW_H + scrollMax);
            s.setColor(ink.r, ink.g, ink.b, 0.25f);
            s.rect(VIEW_X + VIEW_W + 4, VIEW_Y, 4, VIEW_H);
            s.setColor(ink);
            s.rect(VIEW_X + VIEW_W + 4, VIEW_Y + (VIEW_H - thumb) * scroll / scrollMax, 4, thumb);
        }
        drawPrimaryOptionShape(s, choices.size());
    }

    @Override
    protected void drawText() {
        var run = game.run();
        beginClip(VIEW_X, VIEW_Y, VIEW_W, VIEW_H);
        for (var n : run.map().nodes()) {
            var p = positions.get(n);
            float py = screenY(p);
            game.batch.setColor(run.visited().contains(n) ? Color.GRAY : Color.WHITE);
            float half = 8 * NODE_SCALE;
            game.sprites.draw(game.batch, nodeSprite(n.type()), p.x - half, py - half, NODE_SCALE);
            if (visible(p)) hover(p.x - NODE_R, py - NODE_R, 2 * NODE_R, 2 * NODE_R, t("node." + n.type()), t("tip.node." + n.type()));
        }
        game.batch.setColor(Color.WHITE);
        for (int i = 0; i < choices.size(); i++) {
            var p = positions.get(choices.get(i));
            text(game.fonts.body, Palette.PARCHMENT_INK, Integer.toString(i + 1), p.x + NODE_R + 12, screenY(p) + 8);
        }
        endClip();

        float lx = PARCHMENT_X;
        var small = game.fonts.small;
        for (var type : NodeType.values()) {
            String label = t("node." + type);
            float itemW = 20 + textWidth(small, label);
            game.sprites.draw(game.batch, nodeSprite(type), lx, 48, 1);
            text(small, Palette.TEXT_DIM, label, lx + 20, 60);
            hover(lx, 46, itemW, 20, label, t("tip.node." + type));
            lx += itemW + 18;
        }
        text(small, Palette.TEXT_DIM, t("map.help"), PARCHMENT_X, 28);
        drawPrimaryOptionText(choices.size());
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
