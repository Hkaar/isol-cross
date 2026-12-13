// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.items;

import com.isolscross.puzzle.ActionType;
import com.isolscross.puzzle.Slot;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Every passive effect of a {@link Loadout}, in a fixed order: equipment by slot (each item's own effect,
 * then its Inscriptions in the order gained), then relics in pickup order.
 */
public final class PassiveEffects {
    public static final PassiveEffects NONE = new PassiveEffects(List.of());

    private final List<PassiveEffect> effects;

    public PassiveEffects(List<PassiveEffect> effects) {
        this.effects = List.copyOf(effects);
    }

    public static PassiveEffects from(Loadout loadout, ItemRules rules) {
        var out = new ArrayList<PassiveEffect>();
        for (var slot : EquipSlot.values()) {
            var item = loadout.equipped().get(slot);
            if (item == null) continue;
            out.add(itemEffect(item, rules));
            for (var inscription : item.inscriptions()) out.add(inscriptionEffect(item.id(), inscription, rules));
        }
        for (var relic : loadout.relics()) out.add(itemEffect(ItemState.fresh(relic), rules));
        return new PassiveEffects(out);
    }

    private static PassiveEffect itemEffect(ItemState item, ItemRules rules) {
        int primary = rules.primary(item);
        return switch (item.id()) {
            case THESAURUS_BLADE -> new ThesaurusBlade(primary, rules.bladeMinLength());
            case PENITENTS_MANTLE -> new PenitentsMantle(primary, rules.mantleMinLength(), rules.mantleShieldDecay());
            case ROSARY_OF_CROSSINGS -> new RosaryOfCrossings(primary, rules.rosaryIntersectionBonus());
            case VOWEL_STONE -> new VowelStone(rules.vowelStoneShield(), rules.vowelStoneMinVowels());
            case SAINTS_KNUCKLEBONE -> new SaintsKnucklebone();
            case CRACKED_CENSER -> new CrackedCenser(rules.censerHeal());
        };
    }

    private static PassiveEffect inscriptionEffect(ItemId item, Inscription inscription, ItemRules rules) {
        return switch (inscription) {
            case KEEN_EDGE -> new TypeBonus(ActionType.ATTACK, rules.inscriptionAmount(inscription));
            case DEVOTION -> new TypeBonus(ActionType.MANA, rules.inscriptionAmount(inscription));
            case WARDING -> new Warding(item, rules.inscriptionAmount(inscription));
            case BINDING -> new Binding(rules.inscriptions().get(inscription));
            case LITANY -> new Litany(item, rules.inscriptionAmount(inscription), rules.litanyMinLength());
        };
    }

    public List<PassiveEffect> effects() {
        return effects;
    }

    public int flatBonus(Slot slot) {
        int sum = 0;
        for (var e : effects) sum += e.flatBonus(slot);
        return sum;
    }

    /** The Intersection Combo rate: the highest override (or {@code base}) plus every extra. */
    public double intersectionBonus(double base) {
        double rate = base;
        boolean overridden = false;
        for (var e : effects) {
            var o = e.intersectionBonusOverride();
            if (o.isPresent()) {
                rate = overridden ? Math.max(rate, o.getAsDouble()) : o.getAsDouble();
                overridden = true;
            }
        }
        for (var e : effects) rate += e.extraIntersectionBonus();
        return rate;
    }

    /** The lowest Shield decay override, or {@code base}. */
    public double shieldDecay(double base) {
        double decay = base;
        boolean overridden = false;
        for (var e : effects) {
            var o = e.shieldDecayOverride();
            if (o.isPresent()) {
                decay = overridden ? Math.min(decay, o.getAsDouble()) : o.getAsDouble();
                overridden = true;
            }
        }
        return decay;
    }

    public boolean wrongGuessAdvancesCounter(int priorWrongGuesses) {
        for (var e : effects) if (!e.wrongGuessAdvancesCounter(priorWrongGuesses)) return false;
        return true;
    }

    public void onWordComplete(CompletedWord word, PassiveTarget target) {
        for (var e : effects) e.onWordComplete(word, target);
    }

    public void onWordFailed(Slot slot, PassiveTarget target) {
        for (var e : effects) e.onWordFailed(slot, target);
    }

    public void onLetterTyped(char letter, PassiveTarget target) {
        for (var e : effects) e.onLetterTyped(letter, target);
    }

    public void onTurnStart(PassiveTarget target) {
        for (var e : effects) e.onTurnStart(target);
    }

    public void onEnemyAttack(int damage, PassiveTarget target) {
        for (var e : effects) e.onEnemyAttack(damage, target);
    }

    static int vowels(String answer) {
        int n = 0;
        for (int i = 0; i < answer.length(); i++) if ("AEIOU".indexOf(answer.charAt(i)) >= 0) n++;
        return n;
    }

    record ThesaurusBlade(int bonus, int minLength) implements PassiveEffect {
        @Override
        public int flatBonus(Slot slot) {
            return slot.type() == ActionType.ATTACK && slot.length() >= minLength ? bonus : 0;
        }
    }

    record PenitentsMantle(int shield, int minLength, double decay) implements PassiveEffect {
        @Override
        public OptionalDouble shieldDecayOverride() {
            return OptionalDouble.of(decay);
        }

        @Override
        public void onWordComplete(CompletedWord word, PassiveTarget target) {
            var s = word.slot();
            if (s.type() == ActionType.RECOVER && s.length() >= minLength) {
                target.gainShield(ItemId.PENITENTS_MANTLE, null, shield);
            }
        }
    }

    record RosaryOfCrossings(int mana, double rate) implements PassiveEffect {
        @Override
        public int flatBonus(Slot slot) {
            return slot.type() == ActionType.MANA ? mana : 0;
        }

        @Override
        public OptionalDouble intersectionBonusOverride() {
            return OptionalDouble.of(rate);
        }
    }

    record VowelStone(int shield, int minVowels) implements PassiveEffect {
        @Override
        public void onWordComplete(CompletedWord word, PassiveTarget target) {
            if (vowels(word.slot().answer()) >= minVowels) target.gainShield(ItemId.VOWEL_STONE, null, shield);
        }
    }

    record SaintsKnucklebone() implements PassiveEffect {
        @Override
        public boolean wrongGuessAdvancesCounter(int priorWrongGuesses) {
            return priorWrongGuesses > 0;
        }
    }

    record CrackedCenser(int heal) implements PassiveEffect {
        @Override
        public void onWordComplete(CompletedWord word, PassiveTarget target) {
            if (word.critical()) target.heal(ItemId.CRACKED_CENSER, null, heal);
        }
    }

    /** Keen Edge (ATTACK) and Devotion (MANA). */
    record TypeBonus(ActionType type, int bonus) implements PassiveEffect {
        @Override
        public int flatBonus(Slot slot) {
            return slot.type() == type ? bonus : 0;
        }
    }

    record Warding(ItemId item, int shield) implements PassiveEffect {
        @Override
        public void onWordComplete(CompletedWord word, PassiveTarget target) {
            if (word.slot().type() == ActionType.RECOVER) target.gainShield(item, Inscription.WARDING, shield);
        }
    }

    record Binding(double rate) implements PassiveEffect {
        @Override
        public double extraIntersectionBonus() {
            return rate;
        }
    }

    record Litany(ItemId item, int heal, int minLength) implements PassiveEffect {
        @Override
        public void onWordComplete(CompletedWord word, PassiveTarget target) {
            if (word.slot().length() >= minLength) target.heal(item, Inscription.LITANY, heal);
        }
    }
}
