// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Align;
import com.isolscross.IsolsCross;
import com.isolscross.run.ShopOffer;
import com.isolscross.ui.art.SpriteNames;
import com.isolscross.ui.kit.Box;
import com.isolscross.ui.kit.Card;
import com.isolscross.ui.kit.Theme;
import java.util.ArrayList;
import java.util.List;

/** Pilgrim Merchant (Shop): potions, equipment, relics, and a skill (spec §4.1, §9), shown as compact cards. */
public final class ShopScreen extends BaseScreen {
    private static final int COLS = 3;
    private static final float CARD_W = (1232 - 2 * Theme.GUTTER) / COLS;
    private static final float MAX_CARD_H = 224;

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

    private Card card(int i, int bodyLines) {
        var offer = stock.get(i);
        var run = game.run();
        var opt = options().get(i);
        boolean sold = this.sold[i];
        boolean canAfford = run.gold() >= offer.price();
        boolean pouchFull = !sold && offer instanceof ShopOffer.Potion
                && run.potions().size() >= run.rules().potionCarryLimit();
        boolean enabled = opt.enabled();
        boolean active = enabled && (i == selectedOption() || opt.bounds().contains(pointer()));
        var priceColor = !canAfford ? Palette.WRONG : active ? Palette.ACTIVE : Palette.TEXT;
        var nameColor = !enabled ? Palette.TEXT_DIM : active ? Palette.ACTIVE : Palette.TEXT;
        String status = sold ? null : !canAfford ? t("shop.cantAfford") : pouchFull ? t("shop.pouchFull") : null;
        var card = new Card()
                .frame(!enabled ? Card.Frame.BUTTON_DISABLED : active ? Card.Frame.BUTTON_ACTIVE : Card.Frame.BUTTON)
                .icon(sprite(offer), 3).iconTint(enabled ? Color.WHITE : Color.GRAY)
                .title(name(offer), game.fonts.body, nameColor, 1)
                .body(description(offer), Palette.TEXT_DIM, bodyLines);
        if (sold) card.footer(t("shop.sold"), Palette.TEXT_DIM, null, null, null);
        else card.footer(t("shop.price", offer.price()), priceColor, SpriteNames.ICON_GOLD, status, Palette.TEXT_DIM);
        return card;
    }

    /** Lays out the cards (equal height, rows centred) and fills the option bounds. */
    private Card[] layoutCards() {
        int n = stock.size();
        int lines = 0;
        float h = 0;
        for (int i = 0; i < n; i++) h = Math.max(h, card(i, 0).measure(ui, CARD_W));
        if (h > MAX_CARD_H) {
            for (lines = 8; lines > 1; lines--) {
                h = 0;
                for (int i = 0; i < n; i++) h = Math.max(h, card(i, lines).measure(ui, CARD_W));
                if (h <= MAX_CARD_H) break;
            }
            h = Math.min(h, MAX_CARD_H);
        }
        var cards = new Card[n];
        float row1Top = Theme.CONTENT_TOP - ui.cap(game.fonts.body) - Theme.SPACE_XL;
        for (int i = 0; i < n; i++) {
            int row = i / COLS;
            int col = i % COLS;
            int rowCount = Math.min(COLS, n - row * COLS);
            float startX = (W - (rowCount * CARD_W + (rowCount - 1) * Theme.GUTTER)) / 2;
            float top = row1Top - row * (h + Theme.GUTTER);
            var box = Box.fromTop(startX + col * (CARD_W + Theme.GUTTER), top, CARD_W, h);
            box.into(options().get(i).bounds());
            cards[i] = card(i, lines).box(box);
        }
        return cards;
    }

    @Override
    protected void drawShapes(ShapeRenderer s) {
        for (var card : layoutCards()) card.shapes(ui);
    }

    @Override
    protected void drawText() {
        var body = game.fonts.body;
        if (message.isEmpty()) {
            ui.textFit(body, Palette.TEXT_DIM, t("shop.prompt"), Theme.MARGIN, Theme.CONTENT_TOP, W - 2 * Theme.MARGIN,
                    Align.center);
        } else {
            ui.textFit(body, Palette.ACTIVE, message, Theme.MARGIN, Theme.CONTENT_TOP, W - 2 * Theme.MARGIN, Align.center);
        }
        for (var card : layoutCards()) card.text(ui);
    }
}
