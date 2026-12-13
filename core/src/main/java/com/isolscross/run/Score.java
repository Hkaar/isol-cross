// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

/** Run score by source (spec §9); each part already includes the depth multiplier. */
public record Score(int words, int enemies, int bosses) {
    public static final Score ZERO = new Score(0, 0, 0);

    public int total() {
        return words + enemies + bosses;
    }
}
