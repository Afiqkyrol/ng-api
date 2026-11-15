package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
import com.cerouno.mythrift.games.xianxia.battle.content.Passive;
import com.cerouno.mythrift.games.xianxia.battle.content.Resource;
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
import java.util.function.Predicate;

/** A fighter in one battle: fixed values from its profile, and its state during the fight. */
public final class Fighter {

    public enum Side {
        PLAYER, ENEMY;

        public Side other() {
            return this == PLAYER ? ENEMY : PLAYER;
        }
    }

    /** All sources of resistance together are capped here (02-stats.md, Resistances). */
    static final double RESIST_CAP = 0.75;

    static final class StatusState {
        int stacks;
        int rounds;
        double value;
        /** For damage over time: the attack value of whoever applied it. */
        double source;
        /** Who applied it. */
        Fighter by;
        /** Damage over time that hasn't ticked yet. */
        boolean fresh = true;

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
        /** MAX_HP mods: the HP added, removed again when the mod runs out. */
        int hpAdded;
        /** The skill that gave it, or null: a second cast of the same skill refreshes it instead of stacking. */
        String skill;
        /** Who gave it (Formation Fork 2: the arrays look at their maker). */
        Fighter by;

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

        /** Takes a skill all the way to 0 AP (prepared talismans); other discounts stop at 1. */
        final boolean free;

        DiscountState(Effect.Discount def) {
            this.branch = def.branch();
            this.amount = def.amount();
            this.uses = def.uses() > 0 ? def.uses() : Integer.MAX_VALUE;
            this.rounds = def.rounds();
            this.free = false;
        }

        DiscountState(String branch, int uses) {
            this.branch = branch;
            this.amount = Integer.MAX_VALUE / 2;
            this.uses = Math.max(1, uses);
            this.rounds = 0;
            this.free = true;
        }
    }

    record Charging(SkillDef skill, Fighter target, int spent, int apCost, int hpPaid) {
    }

    // Fixed for the fight.
    private final String name;
    private final Side side;
    private final Fighter owner;
    int qiLevel;
    int bodyLevel;
    int qiRealm;
    int bodyRealm;
    /** Highest realm. */
    int realm;
    /** Realm toughness (ProfileCalculator.toughness): max HP and protective Qi include it, the HP unit doesn't. */
    double toughness = 1;
    int maxHp;
    int maxQi;
    int barrierMax;
    int physDef;
    int spellDef;
    int soulDef;
    double block;
    int baseAp;
    int agility;
    int divineSense;
    /** Agility and Divine Sense as shares of the six stats, for dodge, accuracy and flee. */
    double agilityShare;
    double senseShare;
    double crit;
    double controlResist;
    double bleedResist;
    double qiRegen;
    double regen;
    double healing;
    double qiCost = 1;
    double qiDamage;
    double bodyDamage;
    Element element;
    boolean undead;
    Map<AttackType, Integer> attack = Map.of();
    int summonCap;
    Map<String, Integer> levels = Map.of();
    Map<String, String> forks = Map.of();
    List<SkillDef> skills = List.of();
    List<Passive> passives = List.of();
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
    /** Shield Guard (Resource.GUARD). */
    int guard;
    int comboCarry;
    int intent;
    int souls;
    double soulTide;
    /** Iron Body: damage stored from hits taken, released by the next Iron Body skill or counter. */
    double vengeance;
    int shield;
    int barrier;
    int shieldRounds;
    StatusType shieldBreak;
    int shieldBreakStacks;
    double shieldBurst;
    double shieldExpireBurst;
    int apSpentThisTurn;
    int hpPaidTotal;
    int turns;
    /** Damage that reached this fighter (before shields and Protective Qi), and HP it healed, for the report. */
    long damageTaken;
    long healed;
    boolean firstSwordThisTurn;
    boolean firstFistThisTurn;
    /** Staff skills used this turn (Dancing Staff: each gives the next +10%). */
    int staffChain;
    /** The round Tailwind last gave AP (Wind: once a round). */
    int tailwindRound = -1;
    /** The round a Phantom clone last appeared (Shadow Fork B: once a round). */
    int phantomRound = -1;
    /** Lv 40 forks: a bonus waiting for the next skill (Gale Force, Shadow Swap), and the one the skill being used carries. */
    double nextSkillBonus;
    double castBonus;
    /** Saber Fork 2 B-B (Storm of Steel): enemies hit by area saber skills, each +5% to the next skill. */
    int steelStacks;
    /** Wind Fork 2 A-B (Phantom Wind): the round of the last dodge counter. */
    int phantomWindRound = -1;
    /** Ice Fork 2 B-B (Cold Snap): the turn of the last AP a Shatter gave back. */
    int coldSnapTurn = -1;
    /** Beast Fork 2 B-B (Pack Tactics): beast hits on this fighter this round, for the next attack on it. */
    int packHits;
    int packRound = -1;
    /** Artifact: a puppet (Artifact Fork 2 A: War Puppets, Self-Destruct). */
    boolean puppet;
    /** Lightning Fork 2 B-A (Thunder Tribulation): lightning skills used this fight. */
    int lightningCasts;
    /** Lightning Fork 2 B-B (Gathering Storm): AP held back last turn, and the skill that releases it. */
    boolean stormCharged;
    boolean stormCast;
    /** Ghost Fork 2 A-A (Corpse Guard): the round a summon last took a hit for you. */
    int corpseGuardRound = -1;
    /** Iron Body Fork 2 B-A (Deep Roots): guarded or held Stone Stance last turn. */
    boolean braced;
    /** Held Stone Stance last turn: a stone doesn't heal (its regeneration skips a tick, unless Deep Roots). */
    boolean stanceHeld;
    /** Fire Fork 2 B-A (Undying Flame): the Phoenix Feather shield is up; who hits it burns. */
    boolean featherBurn;
    /** Archery Lv 28 A (Steady Aim): took damage since the end of your last turn. */
    boolean hurtSince;
    /** Staff Lv 28 B (Patient Stick): used no skill last turn, so this round's counters deal ×2. */
    boolean patient;
    /** Fist Fork 1 B (Palm Master): inner damage that lands at the start of this fighter's turn, through shields. */
    int innerDamage;
    Fighter innerBy;
    /** Earth Fork 2 A-B (Reflecting Stone): who made the shield this fighter holds. */
    Fighter shieldBy;
    /** The arrays that guard (Formation Fork 2 B). */
    static final java.util.Set<String> GUARDING = java.util.Set.of("guarding_array", "great_protective_array");
    ReactionPlan plan = ReactionPlan.NONE;
    Charging charging;
    final EnumMap<StatusType, StatusState> statuses = new EnumMap<>(StatusType.class);

    /** A data status on this fighter (statuses.json): its stacks, the turns left and who put it on. */
    static final class Condition {
        final com.cerouno.mythrift.games.xianxia.battle.content.StatusDef def;
        int stacks;
        int rounds;
        final Fighter by;

        Condition(com.cerouno.mythrift.games.xianxia.battle.content.StatusDef def, int stacks, int rounds, Fighter by) {
            this.def = def;
            this.stacks = stacks;
            this.rounds = rounds;
            this.by = by;
        }
    }

    final Map<String, Condition> conditions = new java.util.LinkedHashMap<>();
    /** The enemy it last attacked, and the one that last attacked it (companion stances follow these). */
    Fighter lastTarget;
    Fighter lastAttacker;
    /** The skills it has used in this fight (for the codex). */
    final java.util.Set<String> used = new java.util.LinkedHashSet<>();

    public java.util.Set<String> skillsUsed() {
        return java.util.Collections.unmodifiableSet(used);
    }

    public Fighter lastTarget() {
        return lastTarget;
    }

    public Fighter lastAttacker() {
        return lastAttacker;
    }
    /** How often each data control status has landed: each time it's weaker. */
    final Map<String, Integer> conditionCount = new HashMap<>();
    final List<Mod> mods = new ArrayList<>();
    final List<GuardState> guards = new ArrayList<>();
    final List<ThornsState> thorns = new ArrayList<>();
    final List<DiscountState> discounts = new ArrayList<>();
    final Map<String, Integer> cooldowns = new HashMap<>();
    /** Fight items carried into the fight (key → count) and those used, at most {@link FightItems#PER_FIGHT}. */
    Map<String, Integer> pack = new HashMap<>();
    final Map<String, Integer> itemsUsed = new HashMap<>();
    final Set<String> usedThisRound = new HashSet<>();
    final Set<String> usedThisFight = new HashSet<>();
    /** Once-per-fight passives already used ({@code phoenix_feather}, {@code clear_sword_heart}…). */
    final Set<String> onceUsed = new HashSet<>();
    final EnumMap<StatusType, Integer> controlCount = new EnumMap<>(StatusType.class);
    final Set<Integer> rulesUsed = new HashSet<>();
    final List<Fighter> summons = new ArrayList<>();

    private Fighter(String name, Side side, Fighter owner) {
        this.name = name;
        this.side = side;
        this.owner = owner;
    }

    public static Fighter of(Profile p, String name, Side side) {
        Fighter f = new Fighter(name, side, null);
        f.weaponName = artWeapon(p.build().levels());
        f.weapon = weaponAttack(f.weaponName);
        f.qiLevel = p.build().qi();
        f.bodyLevel = p.build().body();
        f.qiRealm = p.qiRealm();
        f.bodyRealm = p.bodyRealm();
        f.realm = p.realm();
        f.toughness = com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator.toughness(p.realm());
        f.maxHp = p.maxHp();
        f.maxQi = p.maxQi();
        f.barrierMax = p.barrier();
        f.barrier = p.barrier();
        f.physDef = p.physDef();
        f.spellDef = p.spellDef();
        f.soulDef = p.soulDef();
        f.block = p.block();
        f.baseAp = p.ap();
        f.agility = p.stats().agility();
        f.divineSense = p.stats().divineSense();
        var st = p.stats();
        double total = Math.max(1, st.physique() + st.essence() + st.divineSense() + st.agility() + st.comprehension() + st.daoHeart());
        f.agilityShare = st.agility() / total;
        f.senseShare = st.divineSense() / total;
        f.crit = p.crit();
        f.controlResist = p.controlResist();
        f.bleedResist = p.bleedResist();
        f.qiRegen = p.qiRegen();
        f.regen = p.regen();
        f.healing = p.healing();
        f.qiCost = p.qiCost();
        f.qiDamage = p.qiDamage();
        f.bodyDamage = p.bodyDamage();
        f.element = p.build().root();
        f.attack = Map.copyOf(p.attack());
        f.summonCap = p.summonCap();
        f.levels = Map.copyOf(p.levels());
        f.forks = p.build().forks();
        f.skills = List.copyOf(p.skills());
        f.passives = p.passives();
        f.hp = f.maxHp;
        f.qi = f.maxQi;
        f.intent = (int) f.passiveSum(Passive.Kind.START, x -> x.resource() == Resource.INTENT);
        f.souls = (int) f.passiveSum(Passive.Kind.START, x -> x.resource() == Resource.SOULS);
        for (Passive t : f.passives) {
            if (t.kind() == Passive.Kind.PREPARED && t.branch() != null) f.discounts.add(new DiscountState(t.branch(), (int) t.value()));
        }
        for (Passive t : f.passives) {
            if (t.kind() == Passive.Kind.THORNS) {
                f.thorns.add(new ThornsState(new Effect.Thorns(0, 0, t.status(), 1, t.value(), true, 0)));
            }
        }
        return f;
    }

    static Fighter summon(Fighter owner, String name, int maxHp, int ap, int attackValue, int rounds, int round) {
        Fighter s = new Fighter(name, owner.side, owner);
        s.qiLevel = owner.qiLevel;
        s.bodyLevel = owner.bodyLevel;
        s.qiRealm = owner.qiRealm;
        s.bodyRealm = owner.bodyRealm;
        s.realm = owner.realm;
        s.toughness = owner.toughness;
        s.maxHp = Math.max(1, maxHp);
        s.physDef = owner.physDef / 2;
        s.spellDef = owner.spellDef / 2;
        s.soulDef = owner.soulDef / 2;
        s.block = 0.4;
        s.baseAp = ap;
        s.agility = owner.agility;
        s.divineSense = owner.divineSense;
        s.agilityShare = owner.agilityShare;
        s.senseShare = owner.senseShare;
        s.crit = 0.05;
        s.undead = true;
        s.attack = Map.of(AttackType.SOUL, attackValue);
        s.hp = s.maxHp;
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

    /**
     * The HP that "% of max HP" effects count from: max HP without realm toughness. Heals, shields, regeneration and damage
     * over time that are a share of HP keep the same weight against ordinary damage at every realm; thresholds ("below 30%
     * HP") still use max HP.
     */
    public double hpUnit() {
        return maxHp / toughness;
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

    public int guard() {
        return guard;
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

    public long damageTaken() {
        return damageTaken;
    }

    public long healed() {
        return healed;
    }

    /** Turns this fighter has started in the fight. */
    public int turns() {
        return turns;
    }

    /** Protective Qi at the start of a fight. */
    public int barrierMax() {
        return barrierMax;
    }

    /** Protective Qi left. */
    public int barrier() {
        return barrier;
    }

    public int qiLevel() {
        return qiLevel;
    }

    public int bodyLevel() {
        return bodyLevel;
    }

    /** Highest realm. */
    public int realm() {
        return realm;
    }

    public int agility() {
        return agility;
    }

    public int divineSense() {
        return divineSense;
    }

    /** Gives the fighter its fight items for this fight. */
    public void carry(Map<String, Integer> items) {
        pack = FightItems.copy(items);
    }

    /** The fight items left (key → count). */
    public Map<String, Integer> pack() {
        return java.util.Collections.unmodifiableMap(pack);
    }

    /** The fight items used so far (key → count). */
    public Map<String, Integer> itemsUsed() {
        return java.util.Collections.unmodifiableMap(itemsUsed);
    }

    public int itemsUsedCount() {
        return itemsUsed.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Element element() {
        return element;
    }

    /** Undead and ghosts: Light counters them whatever their element. */
    public boolean undead() {
        return undead;
    }

    public boolean boss() {
        return boss;
    }

    public void setBoss(boolean boss) {
        this.boss = boss;
    }

    /**
     * Elites and bosses: more HP than their build gives, and as much more protective Qi (a mage boss is mostly protective
     * Qi, so HP alone barely lengthened its fight). Only before the fight starts.
     */
    public void scaleHp(double multiplier) {
        maxHp = Math.max(1, (int) Math.round(maxHp * multiplier));
        hp = maxHp;
        barrierMax = (int) Math.min(Integer.MAX_VALUE, Math.round((double) barrierMax * multiplier));
        barrier = barrierMax;
    }

    public List<SkillDef> skills() {
        return skills;
    }

    /** The fighter's own version of a skill (with its upgrades), or null if it isn't equipped. */
    public SkillDef skill(String id) {
        for (SkillDef s : skills) {
            if (s.id().equals(id)) return s;
        }
        return null;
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

    /**
     * What the fighter strikes with when it isn't using a technique (05-combat.md, Basic attack): its weapon's attack (a
     * sword's Sword Qi, a staff's or shield's Impact, any other weapon's Physical); null for bare hands.
     */
    AttackType weapon;
    /** The weapon's kind for the attack's name ("Sword attack"); null for bare hands ("Unarmed attack"). */
    String weaponName;

    /** Arms the fighter with the weapon it carries (the player's equipped one); a null name is bare hands. */
    public void arm(String name, AttackType attack) {
        this.weaponName = name;
        this.weapon = name == null ? null : attack;
    }

    /** The basic attack's name: "Sword attack", or "Unarmed attack". */
    public String basicName() {
        return weaponName == null ? "Unarmed attack" : weaponName + " attack";
    }

    /** The weapon a build's highest art implies, for fighters without equipped gear (the simulation, NPCs). */
    static String artWeapon(java.util.Map<String, Integer> levels) {
        int top = levels.entrySet().stream()
                .filter(e -> !e.getKey().equals("qi_refining") && !e.getKey().equals("body_refining"))
                .mapToInt(java.util.Map.Entry::getValue).max().orElse(0);
        // Among the highest arts, one that carries a weapon (Sword 20 and Fire 20: the sword)
        return levels.entrySet().stream()
                .filter(e -> !e.getKey().equals("qi_refining") && !e.getKey().equals("body_refining") && e.getValue() == top)
                .map(e -> weaponOf(e.getKey())).filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    private static String weaponOf(String art) {
        return switch (art) {
            case "sword" -> "Sword";
            case "saber" -> "Saber";
            case "spear" -> "Spear";
            case "staff" -> "Staff";
            case "shield" -> "Shield";
            case "archery" -> "Bow";
            case "hidden_weapons" -> "Needles";
            default -> null;
        };
    }

    /** The attack a weapon strikes with. */
    static AttackType weaponAttack(String weaponName) {
        if (weaponName == null) return null;
        return switch (weaponName) {
            case "Sword" -> AttackType.SWORD_QI;
            case "Staff", "Shield" -> AttackType.IMPACT;
            default -> AttackType.PHYSICAL;
        };
    }

    public AttackType bestAttack() {
        return attack.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(AttackType.PHYSICAL);
    }

    public boolean has(StatusType type) {
        if (statuses.containsKey(type)) return true;
        for (Condition c : conditions.values()) if (c.def.flags().contains(type)) return true;
        return false;
    }

    /** Whether a control data status (Fear, Charm, Sleep…) or a stun holds it (Illusion's payoff). */
    public boolean mindHeld() {
        if (pendingStun || has(StatusType.STUN)) return true;
        for (Condition c : conditions.values()) {
            if (c.def.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.CONTROL) return true;
        }
        return false;
    }

    /** Whether it carries a status by name: an engine status (WET) or a data status (chill). */
    public boolean hasNamed(String name) {
        if (conditions.containsKey(name)) return true;
        try {
            return statuses.containsKey(StatusType.valueOf(name));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** The stacks of a status by name (0 when it isn't there). */
    public int stacksNamed(String name) {
        Condition c = conditions.get(name);
        if (c != null) return c.stacks;
        try {
            return stacks(StatusType.valueOf(name));
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }

    /** The data statuses on this fighter, by name, with their stacks. */
    /** A status on the fighter as the fight screen explains it: its name, stacks, rounds left (0: until used) and effect. */
    public record StatusChip(String key, String name, int stacks, int rounds, String about) {
    }

    /** Every status and data status on the fighter, explained. */
    public List<StatusChip> statusChips() {
        List<StatusChip> out = new ArrayList<>();
        statuses.forEach((type, state) -> out.add(new StatusChip(type.name(),
                com.cerouno.mythrift.games.xianxia.battle.content.StatusText.name(type), state.stacks, state.rounds,
                com.cerouno.mythrift.games.xianxia.battle.content.StatusText.about(type))));
        conditions.forEach((id, c) -> out.add(new StatusChip(c.def.name(), c.def.name(), c.stacks, c.rounds, c.def.about())));
        return out;
    }

    public Map<String, Integer> conditionStacks() {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        conditions.forEach((id, c) -> out.put(c.def.name(), c.stacks));
        return out;
    }

    /** Dark Fork 2 A-A (Erosion): Corrosion −5% → −7% defense a stack, the same share on the data's −6%. */
    private static double conditionScale(Condition c, ModStat stat) {
        if (stat == ModStat.DEFENSE && "corrosion".equals(c.def.id()) && c.by != null && c.by.special("erosion")) return 1.4;
        return 1;
    }

    private double conditionMods(ModStat stat) {
        double sum = 0;
        for (Condition c : conditions.values()) {
            for (var m : c.def.mods()) if (m.stat() == stat) sum += m.value() * c.stacks * conditionScale(c, stat);
            // Light Fork 2 A-A (Blinding Glory): the Blinded also deal −10% damage
            if (stat == ModStat.DAMAGE_DEALT && "blind".equals(c.def.id()) && c.by != null && c.by.special("blinding_glory")) sum -= 0.1;
        }
        return sum;
    }

    /** The statuses on this fighter now, with their stacks. */
    public Map<StatusType, Integer> statusStacks() {
        Map<StatusType, Integer> out = new java.util.EnumMap<>(StatusType.class);
        statuses.forEach((type, state) -> out.put(type, state.stacks));
        return out;
    }

    /** Starts the fight hurt: loses this share of max HP, keeping at least 1 (an ambush in the night). */
    public void loseHpShare(double share) {
        hp = Math.max(1, hp - (int) Math.round(maxHp * share));
    }

    public boolean fled() {
        return fled;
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

    public int soulDef() {
        return soulDef;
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

    // Passives.

    double passiveSum(Passive.Kind kind, Predicate<Passive> filter) {
        double total = 0;
        for (Passive p : passives) {
            if (p.kind() == kind && filter.test(p)) total += p.value();
        }
        return total;
    }

    /** Illusion's payoff on a controlled target (the general one, not a single skill's), for the AI. */
    public double controlPayoff() {
        return passiveSum(Passive.Kind.DAMAGE_VS_CONTROLLED, p -> p.special() == null);
    }

    double passiveSum(Passive.Kind kind) {
        return passiveSum(kind, p -> true);
    }

    /** The highest value of a passive kind, or {@code otherwise} if it has none. */
    double passiveMax(Passive.Kind kind, Predicate<Passive> filter, double otherwise) {
        double best = Double.NEGATIVE_INFINITY;
        for (Passive p : passives) {
            if (p.kind() == kind && filter.test(p)) best = Math.max(best, p.value());
        }
        return best == Double.NEGATIVE_INFINITY ? otherwise : best;
    }

    boolean special(String id) {
        for (Passive p : passives) {
            if (p.kind() == Passive.Kind.SPECIAL && id.equals(p.special())) return true;
        }
        return false;
    }

    /** The highest value of a SPECIAL passive (e.g. Phoenix Feather's shield size). */
    double specialValue(String id) {
        return passiveMax(Passive.Kind.SPECIAL, p -> id.equals(p.special()), 0);
    }

    /** Resistance to a status from every source, capped at 75%. */
    double resist(StatusType type) {
        double base = type.control() ? controlResist : type == StatusType.BLEED ? bleedResist : 0;
        // Water: Wet lowers control resistance by 20 points.
        if (type.control() && has(StatusType.WET)) base = Math.max(0, base - 0.2);
        double branch = passiveSum(Passive.Kind.RESIST, p -> p.status() == type && intent >= p.whileIntent());
        // Formation Fork 2 B-A (Unbreakable Formation): inside a guarding array, control resistance +30%
        // Sound Lv 28 A (Rousing Chorus): while a song of theirs plays on you, control resistance +10%
        if (type.control() && mods.stream().anyMatch(m -> m.by != null && m.skill != null && m.skill.startsWith("song_") && m.by.special("rousing_chorus"))) {
            branch += 0.1;
        }
        if (type.control() && mods.stream().anyMatch(m -> m.by != null && GUARDING.contains(m.skill) && m.by.special("unbreakable_formation"))) {
            branch += 0.3;
        }
        // Staff Fork 2 B-B (Immovable): while Riposte Stance holds, Knockdown and Stun resistance +30%
        if ((type == StatusType.KNOCKDOWN || type == StatusType.STUN) && special("staff_immovable")
                && guards.stream().anyMatch(g -> g.charges > 0 && g.def.counter() > 0)) {
            branch += 0.3;
        }
        return Math.min(RESIST_CAP, base + branch);
    }

    /** Resistance to a status in whole percent, as it stands outside a fight (no Wet, no Sword Intent held). */
    public int resistPercent(StatusType type) {
        return (int) Math.round(resist(type) * 100);
    }

    /** Resistance to losing AP from any source (Immovable). */
    double apLossResist() {
        return Math.min(RESIST_CAP, passiveSum(Passive.Kind.RESIST, p -> "ap_loss".equals(p.special())));
    }

    int maxStacks(StatusType type) {
        return (int) passiveMax(Passive.Kind.MAX_STACKS, p -> p.status() == type, type.maxStacks());
    }

    int resourceMax(Resource resource) {
        double base = switch (resource) {
            case INTENT -> 3;
            case SOULS -> 5;
            case COMBO -> 5;
            case GUARD -> 5;
        };
        return (int) passiveMax(Passive.Kind.RESOURCE_MAX, p -> p.resource() == resource, base);
    }

    // Engine helpers.

    void addStatus(StatusType type, int stacks, int rounds, double value, double source) {
        addStatus(type, stacks, rounds, value, source, this, type.maxStacks());
    }

    void addStatus(StatusType type, int stacks, int rounds, double value, double source, Fighter by, int maxStacks) {
        StatusState current = statuses.get(type);
        if (current == null) {
            statuses.put(type, new StatusState(Math.min(stacks, maxStacks), rounds, value, source, by));
            return;
        }
        current.by = by;
        current.stacks = Math.min(Math.max(maxStacks, current.stacks), current.stacks + stacks);
        current.rounds = current.rounds <= 0 || rounds <= 0 ? 0 : Math.max(current.rounds, rounds);
        current.value = Math.max(current.value, value);
        current.source = Math.max(current.source, source);
    }

    boolean remove(StatusType type) {
        return statuses.remove(type) != null;
    }

    double modSum(ModStat stat) {
        return mods.stream().filter(m -> m.stat == stat).mapToDouble(m -> m.value).sum() + conditionMods(stat);
    }

    double modProduct(ModStat stat) {
        return mods.stream().filter(m -> m.stat == stat).mapToDouble(m -> 1 + m.value).reduce(1, (a, b) -> a * b)
                * (1 + conditionMods(stat));
    }

    double elementBonus(Element element) {
        if (element == null) return 0;
        return mods.stream().filter(m -> m.stat == ModStat.ELEMENT_DAMAGE && m.element == element).mapToDouble(m -> m.value).sum();
    }
}
