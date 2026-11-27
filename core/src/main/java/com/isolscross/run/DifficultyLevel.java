package com.isolscross.run;

/** The five preset difficulty levels (spec §4.7); players see setting names (Pilgrim … Saint). */
public enum DifficultyLevel {
    VERY_EASY, EASY, NORMAL, HARD, VERY_HARD;

    public static final DifficultyLevel DEFAULT = NORMAL;
}
