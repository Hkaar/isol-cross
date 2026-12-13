// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.combat.PotionType;
import com.isolscross.items.ItemId;
import com.isolscross.items.SkillId;

/** One Pilgrim Merchant listing (spec §4.1); prices from run.json. */
public sealed interface ShopOffer {
    int price();

    record Potion(PotionType potion, int price) implements ShopOffer {}

    /** Equipment or relic. */
    record Item(ItemId item, int price) implements ShopOffer {}

    record Skill(SkillId skill, int price) implements ShopOffer {}
}
