package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.ShopOffer;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.List;

/** Pilgrim Merchant (Shop): potions, equipment, relics, and a skill (spec §4.1, §9), shown as cards. */
public final class ShopScreen extends BaseScreen {
    private static final float CARD_W = 176;
    private static final float CARD_H = 240;
    private static final float CARD_GAP = 16;
    private static final float CARD_Y = 280;

    private final List<ShopOffer> stock;
    private String message = "";

    public ShopScreen(IsolsCross game) {
        super(game);
        stock = new ArrayList<>(game.run().rollShopStock());
        tip("node.SHOP");
        rebuild();
    }

    private String name(ShopOffer offer) {
        return switch (offer) {
            case ShopOffer.Potion p -> t("potion." + p.potion());
            case ShopOffer.Item i -> t("item." + i.item());
            case ShopOffer.Skill s -> t("skill." + s.skill());
        };
    }

    private String description(ShopOffer offer) {
        return switch (offer) {
            case ShopOffer.Potion p -> t("potion.desc." + p.potion());
            case ShopOffer.Item i -> t("item.desc." + i.item());
            case ShopOffer.Skill s -> t("skill.desc." + s.skill());
        };
    }

    private String sprite(ShopOffer offer) {
        return switch (offer) {
            case ShopOffer.Potion p -> SpriteNames.potion(p.potion());
            case ShopOffer.Item i -> SpriteNames.item(i.item());
            case ShopOffer.Skill s -> SpriteNames.skill(s.skill());
        };
    }

    private void rebuild() {
        clearOptions();
        var run = game.run();
        boolean pouchFull = run.potions().size() >= run.rules().potionCarryLimit();
        for (var offer : List.copyOf(stock)) {
            boolean blocked = run.gold() < offer.price() || (offer instanceof ShopOffer.Potion && pouchFull);
            addOption(name(offer), !blocked, () -> buy(offer));
        }
        addOption(t("leave"), true, game::finishNode);
    }

    private void buy(ShopOffer offer) {
        if (game.run().buy(offer)) {
            stock.remove(offer);
            message = t("shop.bought", name(offer));
            switch (offer) {
                case ShopOffer.Item i -> tip((i.item().isRelic() ? "relic." : "item.") + i.item());
                case ShopOffer.Skill s -> tip("skill." + s.skill());
                case ShopOffer.Potion p -> { }
            }
        }
        rebuild();
    }

    @Override
    protected String bannerTitle() {
        return t("node.SHOP");
    }

    @Override
    protected String topBarInfo() {
        return t("hud.score", game.run().score().total());
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        int n = stock.size();
        float startX = (W - (n * CARD_W + (n - 1) * CARD_GAP)) / 2;
        var opts = options();
        for (int i = 0; i < n; i++) opts.get(i).bounds().set(startX + i * (CARD_W + CARD_GAP), CARD_Y, CARD_W, CARD_H);
        opts.get(n).bounds().set(W / 2 - 150, 190, 300, 40);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("shop.prompt"), 600);
        var opts = options();
        for (int i = 0; i < stock.size(); i++) {
            var offer = stock.get(i);
            var b = opts.get(i).bounds();
            boolean enabled = opts.get(i).enabled();
            game.batch.setColor(enabled ? Color.WHITE : Color.GRAY);
            game.sprites.draw(game.batch, sprite(offer), b.x + b.width / 2 - 32, 440, 4);
            game.batch.setColor(Color.WHITE);
            var fg = enabled ? Palette.TEXT : Palette.TEXT_DIM;
            textWrapped(game.fonts.small, fg, name(offer), b.x + PAD, 428, CARD_W - 2 * PAD);
            textWrapped(game.fonts.small, Palette.TEXT_DIM, description(offer), b.x + PAD, 396, CARD_W - 2 * PAD);
            game.sprites.draw(game.batch, SpriteNames.ICON_GOLD, b.x + PAD, 292, 1);
            text(game.fonts.body, game.run().gold() >= offer.price() ? fg : Palette.WRONG, t("shop.price", offer.price()),
                    b.x + PAD + 20, 304);
            if (i < 9) text(game.fonts.small, Palette.ACTIVE, Integer.toString(i + 1), b.x + PAD, CARD_Y + CARD_H - 12);
        }
        var leave = opts.get(stock.size());
        var lb = leave.bounds();
        text(game.fonts.body, Palette.TEXT, leave.label(), lb.x + 16, lb.y + (lb.height + 16) / 2);
        if (stock.size() < 9) {
            var small = game.fonts.small;
            small.setColor(Palette.TEXT_DIM);
            small.draw(game.batch, Integer.toString(stock.size() + 1), lb.x, lb.y + (lb.height + 8) / 2, lb.width - 20,
                    Align.right, false);
        }
        textCentered(game.fonts.body, Palette.ACTIVE, message, 140);
    }
}
