// I Putu Shava Jaya Wardhana | 2501020028
// Pande Komang Surya Adnyana | 2501020005
// Kelas: IF PAGI 01
package com.isolscross.run;

import com.isolscross.error.InvalidMoveException;
import com.isolscross.combat.EnemyTier;
import com.isolscross.combat.Foe;
import com.isolscross.combat.PotionType;
import com.isolscross.items.EquipSlot;
import com.isolscross.items.Inscription;
import com.isolscross.items.ItemId;
import com.isolscross.items.ItemState;
import com.isolscross.items.Loadout;
import com.isolscross.items.SkillId;
import com.isolscross.map.FloorMap;
import com.isolscross.map.MapGenerator;
import com.isolscross.map.MapNode;
import com.isolscross.map.NodeType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * One Infinite Mode run: floor and map position, HP, gold, potions, inventory, score, and node
 * events. Combat lives elsewhere.
 */
public final class RunState {
    private static final PotionType[] POTIONS = PotionType.values();

    private final SeededRng rng;
    private final RunRules rules;
    private final Difficulty difficulty;
    private final int maxHp;
    private final List<PotionType> potions = new ArrayList<>();
    private final List<MapNode> visited = new ArrayList<>();
    private final Map<ItemId, ItemState> equipment = new LinkedHashMap<>();
    private final Map<EquipSlot, ItemId> equipped = new EnumMap<>(EquipSlot.class);
    private final List<ItemId> relics = new ArrayList<>();
    private final List<SkillId> skills = new ArrayList<>();
    private final Set<String> usedEncounters = new LinkedHashSet<>();
    private FloorMap map;
    private int floor = 1;
    private int hp;
    private int gold;
    private MapNode current;
    private boolean inNode;
    private RunSnapshot entrySnapshot;
    private int pendingBurnTiles;
    private int nodesCleared;
    private Score score = Score.ZERO;

    public RunState(long seed, RunRules rules, int maxHp, DifficultyLevel level) {
        this.rng = new SeededRng(seed);
        this.rules = rules;
        this.difficulty = rules.difficulty(level);
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.map = MapGenerator.generate(rng, rules);
    }

    private RunState(RunSnapshot s, RunRules rules) {
        this.rng = new SeededRng(s.rngState());
        this.rules = rules;
        this.difficulty = rules.difficulty(s.difficulty());
        this.maxHp = s.maxHp();
        this.hp = s.hp();
        this.map = s.map();
        this.floor = s.floor();
        this.current = s.currentNode() < 0 ? null : map.nodes().get(s.currentNode());
        for (int id : s.visited()) visited.add(map.nodes().get(id));
        this.inNode = s.inNode();
        this.gold = s.gold();
        potions.addAll(s.potions());
        for (var item : s.equipment()) equipment.put(item.id(), item);
        for (var e : s.equipped().entrySet()) {
            if (!equipment.containsKey(e.getValue()) || e.getValue().slot() != e.getKey()) {
                throw new IllegalArgumentException("Bad equipped item " + e);
            }
            equipped.put(e.getKey(), e.getValue());
        }
        relics.addAll(s.relics());
        skills.addAll(s.skills());
        this.pendingBurnTiles = s.pendingBurnTiles();
        this.nodesCleared = s.nodesCleared();
        this.score = s.score();
        usedEncounters.addAll(s.usedEncounters());
        if (inNode) entrySnapshot = s;
    }

    /** Rebuilds a run from a snapshot; inside a node, the snapshot is also its entry point. */
    public static RunState restore(RunSnapshot snapshot, RunRules rules) {
        return new RunState(snapshot, rules);
    }

    public RunSnapshot snapshot() {
        var equippedIds = new EnumMap<EquipSlot, ItemId>(equipped);
        return new RunSnapshot(rng.state(), difficulty.level(), floor, map, current == null ? -1 : current.id(),
                visited.stream().map(MapNode::id).toList(), inNode, maxHp, hp, gold, potions,
                new ArrayList<>(equipment.values()), equippedIds, relics, skills, pendingBurnTiles,
                nodesCleared, score, new ArrayList<>(usedEncounters));
    }

    /**
     * The state captured by the last {@link #enter}, before any of the node's randomness. Resuming
     * from it re-enters the node with the same grid, stock, or chest roll (spec §4.6).
     */
    public RunSnapshot snapshotAtNodeEntry() {
        if (!inNode) throw new IllegalStateException("Not inside a node");
        return entrySnapshot;
    }

    /** What an autosave stores: the node-entry state inside a node, else the live state. */
    public RunSnapshot resumePoint() {
        return inNode ? entrySnapshot : snapshot();
    }

    public SeededRng rng() {
        return rng;
    }

    public FloorMap map() {
        return map;
    }

    public RunRules rules() {
        return rules;
    }

    public int floor() {
        return floor;
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public int gold() {
        return gold;
    }

    public List<PotionType> potions() {
        return Collections.unmodifiableList(potions);
    }

    /** Null before the first node of the floor is chosen. */
    public MapNode current() {
        return current;
    }

    /** True between {@link #enter} and {@link #completeNode}. */
    public boolean inNode() {
        return inNode;
    }

    public List<MapNode> visited() {
        return Collections.unmodifiableList(visited);
    }

    public int pendingBurnTiles() {
        return pendingBurnTiles;
    }

    /** Nodes cleared over the whole run. */
    public int nodesCleared() {
        return nodesCleared;
    }

    public Score score() {
        return score;
    }

    /** The score total after the difficulty multiplier (spec §9). */
    public int finalScore() {
        return difficulty.finalScore(score.total());
    }

    public Difficulty difficulty() {
        return difficulty;
    }

    /** Encounter ids already handed out this run (no grid repeats within a run, spec §4.3). */
    public Set<String> usedEncounters() {
        return Collections.unmodifiableSet(usedEncounters);
    }

    Set<String> usedEncounterIds() {
        return usedEncounters;
    }

    public List<MapNode> choices() {
        return current == null ? map.starts() : map.next(current);
    }

    public void enter(MapNode node) {
        if (inNode) throw new InvalidMoveException("Complete " + current + " first");
        if (!choices().contains(node)) throw new IllegalArgumentException("Not a reachable node: " + node);
        current = node;
        visited.add(node);
        inNode = true;
        entrySnapshot = snapshot();
    }

    public void completeNode() {
        if (!inNode) throw new IllegalStateException("No node entered");
        inNode = false;
        entrySnapshot = null;
        nodesCleared++;
    }

    /** Descends after the boss node is completed: a new map; HP and everything else carry over. */
    public void advanceFloor() {
        if (inNode || current == null || current.type() != NodeType.BOSS) {
            throw new IllegalStateException("The floor's boss must be completed first");
        }
        floor++;
        map = MapGenerator.generate(rng, rules);
        current = null;
        visited.clear();
    }

    public Set<Integer> difficultyTiers() {
        return difficulty.tiers(rules.scaling(), floor);
    }

    /** {@code foe} as spawned from floor-1 data, scaled to the current floor and the run's difficulty. */
    public Foe scale(Foe foe) {
        return difficulty.adjust(rules.scaling().scale(foe, floor));
    }

    public void setHp(int value) {
        hp = Math.max(0, Math.min(maxHp, value));
    }

    public boolean addPotion(PotionType potion) {
        if (potions.size() >= rules.potionCarryLimit()) return false;
        potions.add(potion);
        return true;
    }

    public void removePotion(int index) {
        potions.remove(index);
    }

    /** Drinks the Healing Potion at {@code index} between fights. False, changing nothing, if it isn't one or HP is full. */
    public boolean drinkHealingPotion(int index, int heal) {
        if (potions.get(index) != PotionType.HEALING || hp >= maxHp) return false;
        potions.remove(index);
        setHp(hp + heal);
        return true;
    }

    public PotionType randomPotion() {
        return POTIONS[rng.nextInt(POTIONS.length)];
    }

    public int takePendingBurnTiles() {
        int n = pendingBurnTiles;
        pendingBurnTiles = 0;
        return n;
    }

    public void recordWordSolved(int letters) {
        score = new Score(score.words() + letters * rules.score().perLetter() * floor, score.enemies(),
                score.bosses());
    }

    /** Record a boss defeat before {@link #advanceFloor}, so it counts at the boss's depth. */
    public void recordDefeat(EnemyTier tier) {
        int points = rules.score().defeatPoints(tier) * floor;
        score = tier == EnemyTier.BOSS
                ? new Score(score.words(), score.enemies(), score.bosses() + points)
                : new Score(score.words(), score.enemies() + points, score.bosses());
    }

    /** Owned equipment, equipped or not, in acquisition order. */
    public List<ItemState> equipment() {
        return List.copyOf(equipment.values());
    }

    public Map<EquipSlot, ItemState> equipped() {
        var out = new EnumMap<EquipSlot, ItemState>(EquipSlot.class);
        for (var e : equipped.entrySet()) out.put(e.getKey(), equipment.get(e.getValue()));
        return Collections.unmodifiableMap(out);
    }

    public List<ItemId> relics() {
        return Collections.unmodifiableList(relics);
    }

    public List<SkillId> skills() {
        return Collections.unmodifiableList(skills);
    }

    public Loadout loadout() {
        return new Loadout(equipped(), relics, skills);
    }

    public boolean owns(ItemId id) {
        return equipment.containsKey(id) || relics.contains(id);
    }

    public boolean hasSkill(SkillId id) {
        return skills.contains(id);
    }

    public List<ItemId> unownedItems() {
        var out = new ArrayList<ItemId>();
        for (var id : ItemId.values()) if (!owns(id)) out.add(id);
        return out;
    }

    public List<SkillId> unownedSkills() {
        var out = new ArrayList<SkillId>();
        for (var id : SkillId.values()) if (!skills.contains(id)) out.add(id);
        return out;
    }

    /** Equipment goes straight into its slot when that slot is empty. Each item is owned at most once. */
    public void grant(ItemId id) {
        if (owns(id)) throw new IllegalStateException("Already owned: " + id);
        if (id.isRelic()) {
            relics.add(id);
            return;
        }
        equipment.put(id, ItemState.fresh(id));
        equipped.putIfAbsent(id.slot(), id);
    }

    public void learn(SkillId id) {
        if (skills.contains(id)) throw new IllegalStateException("Already known: " + id);
        skills.add(id);
    }

    /** Spec §4.2: one skill picked from the three before the first node of the run. */
    public void chooseStartingSkill(SkillId id) {
        if (!skills.isEmpty() || floor != 1 || current != null) {
            throw new IllegalStateException("The starting skill is chosen once, at run start");
        }
        skills.add(id);
    }

    /** Outside combat only (the caller enforces that). The slot's previous item stays owned. */
    public void equip(ItemId id) {
        if (!equipment.containsKey(id)) throw new IllegalArgumentException("Not owned equipment: " + id);
        equipped.put(id.slot(), id);
    }

    public void unequip(EquipSlot slot) {
        equipped.remove(slot);
    }

    /** True when {@code slot} holds an item with Re-forges left. */
    public boolean canReforge(EquipSlot slot) {
        var id = equipped.get(slot);
        return id != null && equipment.get(id).canReforge();
    }

    public ItemState strengthen(EquipSlot slot) {
        var item = reforgeable(slot);
        return replace(new ItemState(item.id(), item.strengthens() + 1, item.inscriptions()));
    }

    /** Adds a random Inscription the item doesn't already carry. */
    public ItemState inscribe(EquipSlot slot) {
        var item = reforgeable(slot);
        var pool = new ArrayList<Inscription>();
        for (var i : Inscription.values()) if (!item.inscriptions().contains(i)) pool.add(i);
        if (pool.isEmpty()) throw new IllegalStateException(item.id() + " carries every inscription");
        var inscriptions = new ArrayList<>(item.inscriptions());
        inscriptions.add(pool.get(rng.nextInt(pool.size())));
        return replace(new ItemState(item.id(), item.strengthens(), inscriptions));
    }

    public boolean canPray() {
        return !unownedSkills().isEmpty();
    }

    /** Campfire Pray: learns a random unowned skill; empty once all are known. */
    public Optional<SkillId> pray() {
        var pool = unownedSkills();
        if (pool.isEmpty()) return Optional.empty();
        var skill = pool.get(rng.nextInt(pool.size()));
        skills.add(skill);
        return Optional.of(skill);
    }

    /** {@code mimic} selects the Mimic reward regardless of {@code type}. */
    public Reward rollCombatReward(NodeType type, boolean mimic) {
        if (mimic) return dropReward(rules.mimicGold(), rules.mimicPotions());
        return switch (type) {
            case COMBAT -> new Reward(rollGold(rules.standardGold()),
                    rng.chance(rules.standardPotionChance()) ? List.of(randomPotion()) : List.of());
            case ELITE -> dropReward(rules.eliteGold(), rules.elitePotions());
            default -> throw new IllegalArgumentException("No combat reward for " + type);
        };
    }

    /** Returns how many potions were dropped because the pouch was full. */
    public int applyReward(Reward reward) {
        gold += reward.gold();
        if (reward.item() != null) grant(reward.item());
        if (reward.skill() != null) learn(reward.skill());
        return addPotions(reward.potions());
    }

    /** Potions, then unowned equipment, relics, and skills, each distinct. */
    public List<ShopOffer> rollShopStock() {
        var shop = rules.shop();
        var stock = new ArrayList<ShopOffer>();
        for (int i = 0; i < shop.potions(); i++) stock.add(new ShopOffer.Potion(randomPotion(), shop.potionPrice()));
        var equipmentPool = new ArrayList<ItemId>();
        var relicPool = new ArrayList<ItemId>();
        for (var id : unownedItems()) (id.isRelic() ? relicPool : equipmentPool).add(id);
        for (var id : pick(equipmentPool, shop.equipment())) {
            stock.add(new ShopOffer.Item(id, shop.equipmentPrice().roll(rng)));
        }
        for (var id : pick(relicPool, shop.relics())) stock.add(new ShopOffer.Item(id, shop.relicPrice().roll(rng)));
        for (var id : pick(unownedSkills(), shop.skills())) stock.add(new ShopOffer.Skill(id, shop.skillPrice()));
        return List.copyOf(stock);
    }

    /** False when gold is short, the pouch is full, or the item or skill is already owned. */
    public boolean buy(ShopOffer offer) {
        if (gold < offer.price()) return false;
        switch (offer) {
            case ShopOffer.Potion p -> {
                if (!addPotion(p.potion())) return false;
            }
            case ShopOffer.Item i -> {
                if (owns(i.item())) return false;
                grant(i.item());
            }
            case ShopOffer.Skill s -> {
                if (hasSkill(s.skill())) return false;
                learn(s.skill());
            }
        }
        gold -= offer.price();
        return true;
    }

    /** Campfire Rest; returns HP actually restored. */
    public int rest() {
        int healed = Math.min((int) Math.floor(maxHp * rules.campfireRestFraction()), maxHp - hp);
        hp += healed;
        return healed;
    }

    public ChestOutcome openChest() {
        double total = rules.chestSafeWeight() + rules.chestTrapWeight() + rules.chestMimicWeight();
        double roll = rng.nextDouble() * total;
        if (roll < rules.chestSafeWeight()) {
            int found = rollGold(rules.chestSafeGold());
            var potions = rollPotions(rules.chestSafePotions());
            var drop = rng.chance(rules.chestSafeItemChance()) ? rollDrop() : Drop.NONE;
            gold += found;
            if (drop.item() != null) grant(drop.item());
            if (drop.skill() != null) learn(drop.skill());
            return new ChestOutcome.Safe(found, potions, addPotions(potions), drop.item(), drop.skill());
        }
        if (roll < rules.chestSafeWeight() + rules.chestTrapWeight()) {
            if (rng.chance(0.5)) {
                int wound = Math.max(1, (int) Math.floor(maxHp * rules.trapHpFraction()));
                // A trap never kills: HP stops at 1.
                int lost = Math.max(0, Math.min(wound, hp - 1));
                hp -= lost;
                return new ChestOutcome.TrapWound(lost);
            }
            pendingBurnTiles += rules.trapBurnTiles();
            return new ChestOutcome.TrapCurse(rules.trapBurnTiles());
        }
        return new ChestOutcome.Mimic();
    }

    private record Drop(ItemId item, SkillId skill) {
        static final Drop NONE = new Drop(null, null);
    }

    private Reward dropReward(RunRules.Range goldRange, int potionCount) {
        int found = rollGold(goldRange);
        var potionsFound = rollPotions(potionCount);
        var drop = rollDrop();
        return new Reward(found, potionsFound, drop.item(), drop.skill());
    }

    /**
     * An unowned relic or equipment (spec §9 "Elite drop"); once all six items are owned, an
     * unowned skill instead, and nothing once those run out too.
     */
    private Drop rollDrop() {
        var equipmentPool = new ArrayList<ItemId>();
        var relicPool = new ArrayList<ItemId>();
        for (var id : unownedItems()) (id.isRelic() ? relicPool : equipmentPool).add(id);
        if (!equipmentPool.isEmpty() || !relicPool.isEmpty()) {
            boolean relic = equipmentPool.isEmpty()
                    || (!relicPool.isEmpty() && rng.chance(rules.dropRelicChance()));
            var pool = relic ? relicPool : equipmentPool;
            return new Drop(pool.get(rng.nextInt(pool.size())), null);
        }
        var skillPool = unownedSkills();
        if (skillPool.isEmpty()) return Drop.NONE;
        return new Drop(null, skillPool.get(rng.nextInt(skillPool.size())));
    }

    private <T> List<T> pick(List<T> pool, int n) {
        var copy = new ArrayList<>(pool);
        rng.shuffle(copy);
        return copy.subList(0, Math.min(n, copy.size()));
    }

    private int rollGold(RunRules.Range range) {
        return rules.scaling().gold(range.roll(rng), floor);
    }

    private ItemState reforgeable(EquipSlot slot) {
        var id = equipped.get(slot);
        if (id == null) throw new IllegalStateException("Nothing equipped in " + slot);
        var item = equipment.get(id);
        if (!item.canReforge()) throw new IllegalStateException(id + " has no Re-forges left");
        return item;
    }

    private ItemState replace(ItemState item) {
        equipment.put(item.id(), item);
        return item;
    }

    private List<PotionType> rollPotions(int n) {
        var out = new ArrayList<PotionType>(n);
        for (int i = 0; i < n; i++) out.add(randomPotion());
        return out;
    }

    private int addPotions(List<PotionType> list) {
        int dropped = 0;
        for (var p : list) if (!addPotion(p)) dropped++;
        return dropped;
    }
}
