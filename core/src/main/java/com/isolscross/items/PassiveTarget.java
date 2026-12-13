// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

/**
 * What a passive effect may change in combat. {@code inscription} names the Inscription that caused it,
 * or is null when it is the item's own effect.
 */
public interface PassiveTarget {
    void gainShield(ItemId item, Inscription inscription, int amount);

    void heal(ItemId item, Inscription inscription, int amount);
}
