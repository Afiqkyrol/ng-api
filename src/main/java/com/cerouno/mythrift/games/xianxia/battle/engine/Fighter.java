package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A fighter in one battle: fixed values from its profile, and its state during the fight. */
public final class Fighter {

    public enum Side {
        PLAYER, ENEMY;

        public Side other() {
            return this == PLAYER ? ENEMY : PLAYER;
        }
    }

    static final class StatusState {
        int stacks;
        int rounds;
        double value;
        /** For damage over time: the attack value of whoever applied it. */
        double source;
        /** Who applied it, for the simulation report. */
        Fighter by;

        StatusState(int stacks, int rounds, double value, double source, Fighter by) {
            this.stacks = stacks;
            this.rounds = rounds;
            this.value = value;
            this.source = source;
            this.by = by;
        }
    }

    static final class Mod {
        final ModStat stat;
        final double value;
        final Element element;
        int rounds;

        Mod(ModStat stat, double value, Element element, int rounds) {
            this.stat = stat;
            this.value = value;
            this.element = element;
            this.rounds = rounds;
        }
    }

    static final class GuardState {
        final Effect.HitGuard def;
        int charges;
        int rounds;

        GuardState(Effect.HitGuard def, int charges) {
            this.def = def;
            this.charges = charges;
            this.rounds = def.rounds();
        }
    }

    static final class ThornsState {
        final Effect.Thorns def;
        int rounds;

        ThornsState(Effect.Thorns def) {
            this.def = def;
            this.rounds = def.rounds();
        }
    }

    static final class DiscountState {
        final String branch;
        final int amount;
        int uses;
        int rounds;

        DiscountState(Effect.Discount def) {
            this.branch = def.branch();
            this.amount = def.amount();
            this.uses = def.uses() > 0 ? def.uses() : Integer.MAX_VALUE;
            this.rounds = def.rounds();
        }
    }

    record Charging(SkillDef skill, Fighter target, int spent, int apCost, int hpPaid) {
    }

    // Fixed for the fight.
    private final String name;
    private final Side side;
    private final Fighter owner;
    final int level;
    final int realm;
    int maxHp;
    final int maxQi;
    final int physDef;
    final int spellDef;
    final double block;
    final int baseAp;
    final int agility;
    final int sense;
    final Element element;
    final boolean undead;
    final Map<AttackType, Integer> attack;
    final int summonCap;
    final Map<String, Integer> levels;
    final Map<String, String> forks;
    final Map<String, Element> hybridElements;
    final List<SkillDef> skills;
    boolean boss;
    int summonRoundsLeft;
    int summonedRound;

    // State during the fight.
    int hp;
    int qi;
    int ap;
    int reactionAp;
    int pendingApLoss;
    int pendingApGain;
    boolean pendingStun;
    boolean guarding;
    boolean defeated;
    boolean fled;
    int combo;
    int intent;
    int souls;
    int shield;
    int shieldRounds;
    StatusType shieldBreak;
    int shieldBreakStacks;
    int apSpentThisTurn;
    int turns;
    ReactionPlan plan = ReactionPlan.NONE;
    Charging charging;
    final EnumMap<StatusType, StatusState> statuses = new EnumMap<>(StatusType.class);
    final List<Mod> mods = new ArrayList<>();
    final List<GuardState> guards = new ArrayList<>();
    final List<ThornsState> thorns = new ArrayList<>();
    final List<DiscountState> discounts = new ArrayList<>();
    final Map<String, Integer> cooldowns = new HashMap<>();
    final Set<String> usedThisRound = new HashSet<>();
    final Set<String> usedThisFight = new HashSet<>();
    final EnumMap<StatusType, Integer> controlCount = new EnumMap<>(StatusType.class);
    final Set<Integer> rulesUsed = new HashSet<>();
    final List<Fighter> summons = new ArrayList<>();

    private Fighter(String name, Side side, Fighter owner, int level, int realm, int maxHp, int maxQi, int physDef,
                    int spellDef, double block, int baseAp, int agility, int sense, Element element, boolean undead,
                    Map<AttackType, Integer> attack, int summonCap, Map<String, Integer> levels,
                    Map<String, String> forks, Map<String, Element> hybridElements, List<SkillDef> skills) {
        this.name = name;
        this.side = side;
        this.owner = owner;
        this.level = level;
        this.realm = realm;
        this.maxHp = maxHp;
        this.maxQi = maxQi;
        this.physDef = physDef;
        this.spellDef = spellDef;
        this.block = block;
        this.baseAp = baseAp;
        this.agility = agility;
        this.sense = sense;
        this.element = element;
        this.undead = undead;
        this.attack = attack;
        this.summonCap = summonCap;
        this.levels = levels;
        this.forks = forks;
        this.hybridElements = hybridElements;
        this.skills = List.copyOf(skills);
        this.hp = maxHp;
        this.qi = maxQi;
    }

    public static Fighter of(Profile p, String name, Side side, List<SkillDef> skills) {
        return new Fighter(name, side, null, p.build().level(), p.realm(), p.maxHp(), p.maxQi(), p.physDef(),
                p.spellDef(), p.block(), p.ap(), p.stats().agility(), p.stats().sense(), p.build().root(), false,
                Map.copyOf(p.attack()), p.summonCap(), Map.copyOf(p.levels()), p.build().forks(),
                Map.copyOf(p.hybridElements()), skills);
    }

    static Fighter summon(Fighter owner, String name, int maxHp, int ap, int attackValue, int rounds, int round) {
        Fighter s = new Fighter(name, owner.side, owner, owner.level, owner.realm, Math.max(1, maxHp), 0,
                owner.physDef / 2, owner.spellDef / 2, 0.4, ap, owner.agility, owner.sense, null, true,
                Map.of(AttackType.SOUL, attackValue), 0, Map.of(), Map.of(), Map.of(), List.of());
        s.summonRoundsLeft = rounds;
        s.summonedRound = round;
        return s;
    }

    // Read access for controllers, reports and tests.

    public String name() {
        return name;
    }

    public Side side() {
        return side;
    }

    public Fighter owner() {
        return owner;
    }

    public boolean isSummon() {
        return owner != null;
    }

    public boolean active() {
        return !defeated && !fled;
    }

    public boolean defeated() {
        return defeated;
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public int qi() {
        return qi;
    }

    public int maxQi() {
        return maxQi;
    }

    public int ap() {
        return ap;
    }

    public int reactionAp() {
        return reactionAp;
    }

    public int intent() {
        return intent;
    }

    public int souls() {
        return souls;
    }

    public int combo() {
        return combo;
    }

    public int shield() {
        return shield;
    }

    public int level() {
        return level;
    }

    public int realm() {
        return realm;
    }

    public int agility() {
        return agility;
    }

    public int sense() {
        return sense;
    }

    public Element element() {
        return element;
    }

    public boolean boss() {
        return boss;
    }

    public void setBoss(boolean boss) {
        this.boss = boss;
    }

    /** Elites and bosses: more HP than their build gives. Only before the fight starts. */
    public void scaleHp(double multiplier) {
        maxHp = Math.max(1, (int) Math.round(maxHp * multiplier));
        hp = maxHp;
    }

    public List<SkillDef> skills() {
        return skills;
    }

    public int level(String branch) {
        return levels.getOrDefault(branch, 0);
    }

    public String fork(String branch) {
        return forks.get(branch);
    }

    public String fork2(String branch) {
        return forks.get(branch + ":2");
    }

    public int attack(AttackType type) {
        return attack.getOrDefault(type, 0);
    }

    public AttackType bestAttack() {
        return attack.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(AttackType.PHYSICAL);
    }

    public boolean has(StatusType type) {
        return statuses.containsKey(type);
    }

    public int stacks(StatusType type) {
        StatusState s = statuses.get(type);
        return s == null ? 0 : s.stacks;
    }

    public int baseAp() {
        return baseAp;
    }

    public int physDef() {
        return physDef;
    }

    public int spellDef() {
        return spellDef;
    }

    /** Stun or AP loss waiting for its next turn, or sealed meridians. */
    public boolean controlled() {
        return pendingStun || pendingApLoss > 0 || has(StatusType.SEALED);
    }

    public boolean guarding() {
        return guarding;
    }

    public boolean charging() {
        return charging != null;
    }

    public ReactionPlan plan() {
        return plan;
    }

    public int cooldown(String skill) {
        return cooldowns.getOrDefault(skill, 0);
    }

    public List<Fighter> summons() {
        return summons.stream().filter(Fighter::active).toList();
    }

    @Override
    public String toString() {
        return name;
    }

    // Engine helpers.

    void addStatus(StatusType type, int stacks, int rounds, double value, double source) {
        addStatus(type, stacks, rounds, value, source, this);
    }

    void addStatus(StatusType type, int stacks, int rounds, double value, double source, Fighter by) {
        StatusState current = statuses.get(type);
        if (current == null) {
            statuses.put(type, new StatusState(Math.min(stacks, type.maxStacks()), rounds, value, source, by));
            return;
        }
        current.by = by;
        current.stacks = Math.min(type.maxStacks(), current.stacks + stacks);
        current.rounds = current.rounds <= 0 || rounds <= 0 ? 0 : Math.max(current.rounds, rounds);
        current.value = Math.max(current.value, value);
        current.source = Math.max(current.source, source);
    }

    boolean remove(StatusType type) {
        return statuses.remove(type) != null;
    }

    double modSum(ModStat stat) {
        return mods.stream().filter(m -> m.stat == stat).mapToDouble(m -> m.value).sum();
    }

    double modProduct(ModStat stat) {
        return mods.stream().filter(m -> m.stat == stat).mapToDouble(m -> 1 + m.value).reduce(1, (a, b) -> a * b);
    }

    double elementBonus(Element element) {
        if (element == null) return 0;
        return mods.stream().filter(m -> m.stat == ModStat.ELEMENT_DAMAGE && m.element == element).mapToDouble(m -> m.value).sum();
    }
}
