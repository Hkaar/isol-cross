// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

/** The six MVP items (spec §4.2). Relics have no slot and can't be re-forged. */
public enum ItemId {
    THESAURUS_BLADE(EquipSlot.WEAPON),
    PENITENTS_MANTLE(EquipSlot.ARMOR),
    ROSARY_OF_CROSSINGS(EquipSlot.ACCESSORY),
    VOWEL_STONE(null),
    SAINTS_KNUCKLEBONE(null),
    CRACKED_CENSER(null);

    private final EquipSlot slot;

    ItemId(EquipSlot slot) {
        this.slot = slot;
    }

    /** Null for relics. */
    public EquipSlot slot() {
        return slot;
    }

    public boolean isRelic() {
        return slot == null;
    }
}
