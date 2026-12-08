package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.ShopOffer;
import com.isolscross.ui.art.SpriteNames;
import java.util.ArrayList;
import java.util.List;

/** Pilgrim Merchant (Shop): potions, equipment, relics, and a skill (spec §4.1, §9), shown as compact cards. */
public final class ShopScreen extends BaseScreen {
    private static final int COLS = 3;
    private static final float CARD_W = 368;
    private static final float CARD_H = 128;
    private static final float CARD_GAP_X = 20;
    private static final float ROW1_Y = 388;
    private static final float ROW2_Y = 228;
    private static final float CARD_PAD = 12;

    private final List<ShopOffer> stock;
    private final boolean[] sold;
    private String message = "";

    public ShopScreen(IsolsCross game) {
        super(game);
        stock = new ArrayList<>(game.run().rollShopStock());
        sold = new boolean[stock.size()];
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
        for (int i = 0; i < stock.size(); i++) {
            var offer = stock.get(i);
            boolean blocked = sold[i] || run.gold() < offer.price() || (offer instanceof ShopOffer.Potion && pouchFull);
            int idx = i;
            addOption(name(offer), !blocked, () -> buy(idx, offer));
        }
        addPrimaryOption(t("leave"), true, game::finishNode);
    }

    private void buy(int idx, ShopOffer offer) {
        if (game.run().buy(offer)) {
            sold[idx] = true;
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
    protected void onRunChanged() {
        rebuild();
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        int n = stock.size();
        var opts = options();
        for (int i = 0; i < n; i++) {
            int row = i / COLS;
            int col = i % COLS;
            int rowCount = Math.min(COLS, n - row * COLS);
            float startX = (W - (rowCount * CARD_W + (rowCount - 1) * CARD_GAP_X)) / 2;
            float x = startX + col * (CARD_W + CARD_GAP_X);
            float y = row == 0 ? ROW1_Y : ROW2_Y;
            var b = opts.get(i).bounds().set(x, y, CARD_W, CARD_H);
            boolean enabled = opts.get(i).enabled();
            var look = !enabled ? Chrome.Look.DISABLED
                    : (i == selectedOption() || b.contains(pointer())) ? Chrome.Look.HOVER : Chrome.Look.NORMAL;
            chrome.button(s, b, look);
        }
        layoutPrimaryOption(n);
        drawPrimaryOptionShape(s, n);
        messageBox(s, message, 156);
    }

    @Override
    protected void drawText() {
        textCentered(game.fonts.body, Palette.TEXT_DIM, t("shop.prompt"), 588);
        var opts = options();
        var run = game.run();
        boolean pouchMaxed = run.potions().size() >= run.rules().potionCarryLimit();
        for (int i = 0; i < stock.size(); i++) {
            var offer = stock.get(i);
            var b = opts.get(i).bounds();
            boolean isSold = sold[i];
            boolean canAfford = run.gold() >= offer.price();
            boolean pouchFull = !isSold && offer instanceof ShopOffer.Potion && pouchMaxed;
            boolean enabled = opts.get(i).enabled();
            boolean active = enabled && (i == selectedOption() || b.contains(pointer()));

            // Left column: item sprite + gold price directly beneath it
            game.batch.setColor(enabled ? Color.WHITE : Color.GRAY);
            game.sprites.draw(game.batch, sprite(offer), b.x + 24, b.y + b.height - 62, 3);
            game.batch.setColor(Color.WHITE);
            if (isSold) {
                textFit(game.fonts.small, Palette.TEXT_DIM, t("shop.sold"), b.x + 10, b.y + 32, 76, Align.center);
            } else {
                String priceStr = t("shop.price", offer.price());
                float priceW = 20 + textWidth(game.fonts.body, priceStr);
                float priceX = Math.max(b.x + 8, b.x + 48 - priceW / 2);
                game.batch.setColor(canAfford ? Color.WHITE : Color.GRAY);
                game.sprites.draw(game.batch, SpriteNames.ICON_GOLD, priceX, b.y + 22, 1);
                game.batch.setColor(Color.WHITE);
                var priceColor = !canAfford ? Palette.WRONG : active ? Palette.ACTIVE : Palette.TEXT;
                text(game.fonts.body, priceColor, priceStr, priceX + 20, b.y + 38);
            }

            // Right column: name, short description, and non-color state label when blocked
            float tx = b.x + 96;
            float tw = b.width - 96 - CARD_PAD;
            var nameColor = !enabled ? Palette.TEXT_DIM : active ? Palette.ACTIVE : Palette.TEXT;
            textFit(game.fonts.body, nameColor, name(offer), tx, b.y + b.height - 14, tw, Align.left);
            textWrapped(game.fonts.small, Palette.TEXT_DIM, description(offer), tx, b.y + b.height - 40, tw);
            if (!isSold && !canAfford) {
                text(game.fonts.small, Palette.TEXT_DIM, t("shop.cantAfford"), tx, b.y + 22);
            } else if (pouchFull) {
                text(game.fonts.small, Palette.TEXT_DIM, t("shop.pouchFull"), tx, b.y + 22);
            }
        }
        drawPrimaryOptionText(stock.size());
        messageText(message, 156);
    }
}
