package com.isolscross.ui;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.isolscross.IsolsCross;
import com.isolscross.run.ShopOffer;
import java.util.ArrayList;
import java.util.List;

/** Pilgrim Merchant (Shop): potions, equipment, relics, and a skill (spec §4.1, §9). */
public final class ShopScreen extends BaseScreen {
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

    private void rebuild() {
        clearOptions();
        var run = game.run();
        boolean pouchFull = run.potions().size() >= run.rules().potionCarryLimit();
        for (var offer : List.copyOf(stock)) {
            boolean blocked = run.gold() < offer.price() || (offer instanceof ShopOffer.Potion && pouchFull);
            addOption(t("shop.item", name(offer), offer.price()), !blocked, () -> buy(offer));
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
    protected void drawShapes(ShapeRenderer s) {
        drawRunHudShapes(s, 80, 620, 400);
        layoutOptions(80, 490, 760);
        drawOptionShapes(s);
    }

    @Override
    protected void drawText() {
        text(game.fonts.large, Palette.TEXT, t("node.SHOP"), 80, H - 30);
        drawRunHudText(80, 620);
        text(game.fonts.body, Palette.TEXT_DIM, t("shop.prompt"), 80, 516);
        drawOptionText();
        text(game.fonts.body, Palette.ACTIVE, message, 80, 100);
    }
}
