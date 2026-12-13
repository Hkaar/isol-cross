// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.save;

/** Local best depth and score (spec §4.4). */
public record BestRecords(int bestDepth, int bestScore) {
    public static final BestRecords NONE = new BestRecords(0, 0);

    /** {@code records} is the merged result; the flags say which values the finished run beat. */
    public record Update(BestRecords records, boolean newDepth, boolean newScore) {}

    public Update update(int depth, int score) {
        boolean newDepth = depth > bestDepth;
        boolean newScore = score > bestScore;
        return new Update(new BestRecords(Math.max(depth, bestDepth), Math.max(score, bestScore)), newDepth, newScore);
    }
}
