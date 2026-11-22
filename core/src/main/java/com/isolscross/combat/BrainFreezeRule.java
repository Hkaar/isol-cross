package com.isolscross.combat;

/**
 * One possible Brain Freeze event on a wrong guess, rolled with {@code chance} (spec §3.2).
 * {@code limit} caps grid-wide hazards (e.g. Burn tiles); 0 means no cap.
 */
public record BrainFreezeRule(Effect effect, double chance, int amount, int limit) {
    public enum Effect {
        /** The enemy heals {@code amount} HP, capped at its max. */
        ENEMY_HEAL,
        /** Places {@code amount} Burn tiles on random open cells. */
        PLACE_BURN
    }
}
