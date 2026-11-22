package com.isolscross.items;

import com.isolscross.puzzle.Slot;

/** A word that just fired its action, as seen by {@link PassiveEffect#onWordComplete}. */
public record CompletedWord(Slot slot, int amount, boolean critical, boolean autoCompleted) {}
