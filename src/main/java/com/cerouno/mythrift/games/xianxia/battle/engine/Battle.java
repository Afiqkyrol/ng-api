package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.BranchDef;
import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
import com.cerouno.mythrift.games.xianxia.battle.content.Passive;
import com.cerouno.mythrift.games.xianxia.battle.content.Resource;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.content.Tag;
import com.cerouno.mythrift.games.xianxia.battle.content.Target;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One fight, following docs/games/xianxia/05-combat.md. Add fighters with their controllers, then {@link #run()}.
 * Every roll comes from the seed in {@link Options}, so the same fighters and seed replay the same fight.
 *
 * <p>Timed effects ("rounds") count down at the start of the affected fighter's own turns, so "until your next turn"
 * is exact whatever the initiative order. A fighter gets its AP at the start of its turn; what it keeps at the end is
 * its reaction AP until its next turn, and up to 2 of it carries over.
 *
 * <p>Branch rewards (docs/games/xianxia/branches/*.md) arrive as upgraded skills and {@link Passive}s on the fighter;
 * the SPECIAL passives are the hooks named in this class.
 */
public final class Battle {

    public enum Outcome { PLAYER_WIN, ENEMY_WIN, PLAYER_FLED, ENEMY_FLED, DRAW }

    /**
     * @param ambush     the side that ambushed, which gets full AP in round 1 (null: nobody)
     * @param deathFight no fleeing; losing ends the life
     * @param log        keep the round-by-round log (off for bulk simulation)
     */
    public record Options(long seed, int maxRounds, Fighter.Side ambush, boolean deathFight, boolean log) {
        public Options(long seed, int maxRounds, Fighter.Side ambush, boolean deathFight) {
            this(seed, maxRounds, ambush, deathFight, true);
        }

        public static Options seed(long seed) {
            return new Options(seed, 30, null, false, true);
        }
    }

    /**
     * Everything about one hit that the damage order and reactions need.
     *
     * @param extraRaw raw damage added on top of power × attack value (Mountain Crush's share of max HP)
     * @param skill    the skill behind the hit, or null for basic strikes, counters and reactions
     * @param source   what the damage counts towards in the usage report (a skill id, {@code basic}, {@code counter}…)
     */
    record HitSpec(String label, double power, double attackValue, AttackType type, Element element, boolean melee,
                   boolean area, boolean unblockable, boolean sureHit, boolean heavy, double ignoreDefense,
                   double dealtBonus, double critBonus, boolean noReactions, String source, double extraRaw,
                   SkillDef skill) {
    }

    private record HitResult(int damage, boolean dodged, boolean crit, boolean killed) {
        static final HitResult MISS = new HitResult(0, false, false, false);
    }

    /** One use of a skill. */
    private static final class Cast {
        final Fighter caster;
        final SkillDef skill;
        final Fighter target;
        final String subSkill;
        final int spent;
        final int apCost;
        final int hpPaid;
        int dealt;
        boolean killed;
        Fighter lastHit;
        /** Enemies that dodged this cast: its statuses don't land on them. */
        final java.util.Set<Fighter> dodged = new java.util.HashSet<>();

        Cast(Fighter caster, SkillDef skill, Fighter target, String subSkill, int spent, int apCost, int hpPaid) {
            this.caster = caster;
            this.skill = skill;
            this.target = target;
            this.subSkill = subSkill;
            this.spent = spent;
            this.apCost = apCost;
            this.hpPaid = hpPaid;
        }
    }

    private static final class ZoneState {
        final Fighter owner;
        final Effect.Zone def;
        final Element element;
        final String label;
        int rounds;

        ZoneState(Fighter owner, Effect.Zone def, Element element, String label) {
            this.owner = owner;
            this.def = def;
            this.element = element;
            this.label = label;
            this.rounds = def.rounds();
        }
    }

    private static final int MAX_ACTIONS = 40;
    private static final int MAX_CARRY = 2;
    private static final double BASIC_QI = 0.05;
    private static final double GUARD_QI = 0.10;
    private static final int FLEE_AP = 3;
    private static final double BARRIER_REGEN = 0.05;

    /** Summons attack the weakest enemy they can reach with every AP. */
    static final Controller SUMMON_AI = new Controller() {
        @Override
        public Action next(Battle battle, Fighter me) {
            if (me.ap() < 1) return null;
            return battle.targetable(me, true).stream().min(Comparator.comparingInt(Fighter::hp)).map(Action::basic).orElse(null);
        }

        @Override
        public ReactionPlan reactionPlan(Battle battle, Fighter me) {
            return ReactionPlan.NONE;
        }
    };

    private final Content content;
    private final Options options;
    private final Rng rng;
    private final List<Fighter> fighters = new ArrayList<>();
    private final Map<Fighter, Controller> controllers = new HashMap<>();
    private final List<Fighter> corpses = new ArrayList<>();
    private final List<ZoneState> zones = new ArrayList<>();
    private final List<String> log = new ArrayList<>();
    private final Map<Fighter, Map<String, SkillUse>> usage = new HashMap<>();
    private int round;
    private Outcome outcome;

    public Battle(Content content, Options options) {
        this.content = content;
        this.options = options;
        this.rng = new Rng(options.seed());
    }

    public Fighter add(Fighter fighter, Controller controller) {
        fighters.add(fighter);
        controllers.put(fighter, controller);
        return fighter;
    }

    // ------------------------------------------------------------------ Flow

    /** From this round on the heavens grow impatient: every round, hits land 10% harder and healing weakens 10% (05-combat.md). */
    static final int ESCALATION_ROUND = Integer.getInteger("xianxia.escalationRound", 15);
    static final double ESCALATION_STEP = 0.10;

    /** How many rounds past the escalation round this is (0 before it). */
    private int escalation() {
        return Math.max(0, round - ESCALATION_ROUND);
    }

    /** Damage × this once the fight drags on. */
    double fury() {
        return 1 + ESCALATION_STEP * escalation();
    }

    public BattleResult run() {
        log("Battle: " + names(Fighter.Side.PLAYER) + " vs " + names(Fighter.Side.ENEMY) + " (seed " + options.seed() + ")");
        checkEnd();
        while (outcome == null && round < options.maxRounds()) {
            round++;
            log("— Round " + round + " —");
            if (round == ESCALATION_ROUND + 1) {
                log("The heavens grow impatient: from now on every hit lands harder and every wound heals worse, round by round.");
            }
            for (Fighter f : initiativeOrder()) {
                if (outcome != null) break;
                if (!f.active()) continue;
                // Beast Fork 2 A-B (Alpha Command): the beasts act first, before their master
                boolean alpha = f.special("alpha_command");
                if (alpha) summonTurns(f);
                if (outcome != null || !f.active()) continue;
                takeTurn(f);
                if (!alpha) summonTurns(f);
            }
        }
        if (outcome == null) outcome = Outcome.DRAW;
        log("Result: " + outcome + " after " + round + " rounds");
        return new BattleResult(outcome, round, List.copyOf(log), List.copyOf(fighters), usage);
    }

    /**
     * Where a fight played by {@link #play()} stands: finished, with its result, or waiting for a fighter with a
     * {@link ReplayController} to choose its next move.
     *
     * @param result  the result when finished, else null
     * @param waiting the fighter whose move is needed, else null
     * @param log     the log so far
     */
    public record Progress(BattleResult result, Fighter waiting, int round, List<String> log) {
        public boolean finished() {
            return result != null;
        }
    }

    /**
     * Plays the fight as far as the recorded moves go (docs/games/xianxia/16-save-and-data.md, "Fights by replay"). While
     * waiting, this battle holds the state at that moment: {@link #fighters()} with their HP, Qi, AP and statuses, and
     * {@link #whyNot} answers for the next move.
     */
    public Progress play() {
        try {
            BattleResult result = run();
            return new Progress(result, null, round, result.log());
        } catch (ReplayController.AwaitingInput waiting) {
            return new Progress(null, waiting.fighter(), round, List.copyOf(log));
        }
    }

    private void summonTurns(Fighter f) {
        for (Fighter s : List.copyOf(f.summons)) {
            if (outcome != null) return;
            // Ghost Lv 50: summons act in the round they're summoned.
            boolean ready = s.summonedRound < round || f.special("summon_fast");
            if (s.active() && ready) takeTurn(s);
        }
    }

    private List<Fighter> initiativeOrder() {
        Map<Fighter, Integer> rolls = new HashMap<>();
        for (Fighter f : fighters) {
            if (!f.active() || f.isSummon()) continue;
            // Agility × (1 + random 0–20%); INITIATIVE passives add a share of Agility (Lightning Lv 18: +10%).
            int roll = (int) Math.round(f.agility * (1 + f.passiveSum(Passive.Kind.INITIATIVE) + rng.nextInt(21) / 100.0));
            if (f.remove(StatusType.ACT_FIRST)) roll += 1000;
            rolls.put(f, roll);
        }
        List<Fighter> order = new ArrayList<>(rolls.keySet());
        order.sort(Comparator.<Fighter>comparingInt(rolls::get).reversed()
                .thenComparing(f -> f.side() == Fighter.Side.PLAYER ? 0 : 1)
                .thenComparingInt(fighters::indexOf));
        log("Initiative: " + String.join(", ", order.stream().map(f -> f.name() + " " + Math.min(rolls.get(f), 999)).toList()));
        return order;
    }

    private void takeTurn(Fighter f) {
        startTurn(f);
        checkEnd();
        if (!f.active() || outcome != null) return;
        if (f.charging != null) {
            resolveCharge(f);
            if (!f.active() || outcome != null) return;
        }
        Controller controller = controllers.get(f);
        for (int i = 0; i < MAX_ACTIONS && f.active() && outcome == null; i++) {
            Action action = controller == null ? null : controller.next(this, f);
            if (action == null || action.kind() == Action.Kind.END) break;
            if (!execute(f, action)) break;
        }
        if (f.active()) endTurn(f);
    }

    private void startTurn(Fighter f) {
        f.turns++;
        tickDot(f, StatusType.BURN, 0.10, false);
        tickDot(f, StatusType.BLEED, 0.05, true);
        tickConditions(f);
        if (f.innerDamage > 0 && f.active()) {
            int inner = f.innerDamage;
            f.innerDamage = 0;
            int shield = f.shield;
            f.shield = 0;
            log("  the palm's force wakes inside " + f.name() + " (" + inner + ")");
            if (f.innerBy != null) use(f.innerBy, "inner damage").damage += inner;
            takeDamage(f.innerBy, f, inner);
            f.shield = shield;
        }
        if (f.active() && f.special("soul_rending") && f.mods.stream().anyMatch(m -> m.skill != null && m.skill.startsWith("song_"))) {
            log("  " + f.name() + "'s melody cuts at every enemy");
            // Sound Fork 2 B-A (Shattering Note): the melody 30% → 50%
            double melody = f.special("shattering_note") ? 0.5 : 0.3;
            for (Fighter e : List.copyOf(enemiesOf(f))) if (e.active()) hit(f, e, counterSpec(f, melody, "Soul-Rending Melody"));
            // Sound Fork 2 B-B (Silence): 20% a round to Seal a random enemy's meridians
            if (f.special("silence") && f.active() && rng.chance(0.2)) {
                Fighter e = rng.pick(targetable(f, false));
                if (e != null) applyStatus(f, e, StatusType.SEALED, 1, 1, 1, 0, 0);
            }
        }
        Fighter.StatusState vines = f.statuses.get(StatusType.ENTANGLED);
        if (vines != null && vines.by != null && vines.by != f && vines.by.special("strangling_vines") && f.active()) {
            int choke = Math.max(1, (int) Math.round(f.hpUnit() * 0.03));
            log("  the vines choke " + f.name() + " (" + choke + ")");
            use(vines.by, "strangling vines").damage += choke;
            takeDamage(vines.by, f, choke);
        }
        if (!f.active()) return;
        if (f.isSummon() && f.summonRoundsLeft > 0 && f.turns > f.summonRoundsLeft) {
            f.defeated = true;
            log("  " + f.name() + " fades away");
            return;
        }
        for (ZoneState zone : List.copyOf(zones)) {
            if (zone.owner != f) continue;
            for (Fighter e : enemiesOf(f)) {
                if (zone.def.power() > 0) {
                    zoneHit(f, zone, e, zone.def.power());
                    // Formation Fork 2 A-A (Ten Directions): killing arrays strike twice, the second at 50%
                    if (f.special("ten_directions") && e.active()) zoneHit(f, zone, e, zone.def.power() * 0.5);
                }
                if (e.active() && zone.def.status() != null) applyStatus(f, e, zone.def.status(), zone.def.stacks(), 0, 1, 0, statusSource(f, zone.def.status()));
                if (e.active() && zone.def.condition() != null) applyCondition(f, e, zone.def.condition(), Math.max(1, zone.def.stacks()), 0, 1);
            }
            if (--zone.rounds <= 0) zones.remove(zone);
        }
        if (!f.active()) return;
        countDown(f);
        f.cooldowns.replaceAll((skill, turns) -> turns - 1);
        f.cooldowns.values().removeIf(turns -> turns <= 0);
        if (f.maxQi > 0) f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * f.qiRegen));
        // Protective Qi regenerates 10% of its maximum per turn.
        if (f.barrierMax > 0) {
            int before = f.barrier;
            f.barrier = Math.min(f.barrierMax, f.barrier + (int) Math.round(f.barrierMax * BARRIER_REGEN));
            f.healed += f.barrier - before;
        }
        // Stone Stance: a stone doesn't heal, so no regeneration the turn after one (Deep Roots too: its ×1.25 comes after a Guard)
        boolean stoneStill = f.stanceHeld;
        f.stanceHeld = false;
        if (f.regen > 0 && !stoneStill) {
            // Iron Body Fork 2 B-A (Deep Roots): regeneration ×1.25 after you guarded
            double regen = f.regen * (f.braced && f.special("deep_roots") ? 1.25 : 1);
            heal(f, (int) Math.round(f.hpUnit() * regen));
            // Wood Fork 2 A-A (World Tree): your regeneration heals your allies too
            if (f.special("world_tree")) {
                for (Fighter ally : alliesOf(f)) if (ally != f) heal(ally, (int) Math.round(ally.hpUnit() * regen));
            }
        }
        f.braced = false;
        // Alchemy Lv 28 A (Medicinal Aura): you and your allies regenerate 2% at the start of your turns
        if (f.special("medicinal_aura")) for (Fighter ally : alliesOf(f)) heal(ally, (int) Math.round(ally.hpUnit() * 0.02));
        // Earth Lv 28 A (Living Stone): while you hold a shield, 2% back at the start of your turns
        if (f.shield > 0 && f.special("living_stone")) heal(f, (int) Math.round(f.hpUnit() * 0.02));
        // Formation Lv 24 B / Lv 28 B: a guarding array also shields 5% and heals 2% each round
        Fighter arrayMaker = f.mods.stream().filter(m -> m.by != null && Fighter.GUARDING.contains(m.skill)).map(m -> m.by).findFirst().orElse(null);
        if (arrayMaker != null && arrayMaker.special("guarding_shield")) giveShield(f, (int) Math.round(f.hpUnit() * 0.05), 1);
        if (arrayMaker != null && arrayMaker.special("mending_array")) heal(f, (int) Math.round(f.hpUnit() * 0.02));
        // Ghost Lv 28 A (Grave Soil): your summons regain 10% of their HP each turn
        if (f.isSummon() && f.owner() != null && f.owner().special("grave_soil")) heal(f, (int) Math.round(f.maxHp * 0.1));
        // Bloodline Lv 10 (Awakened): in form, 3% of max HP back at the start of your turns
        if (f.special("form_regen") && inForm(f)) heal(f, (int) Math.round(f.hpUnit() * 0.03));
        // Ghost Lv 10 (Soul Tide): Souls build up turn by turn, so summons work in a duel too.
        f.soulTide += f.passiveSum(Passive.Kind.SOULS_PER_TURN);
        while (f.soulTide >= 1) {
            f.soulTide -= 1;
            f.souls = Math.min(f.resourceMax(Resource.SOULS), f.souls + 1);
        }

        // Sword Lv 28 (Clear Sword Heart): once per fight, shake off control at the start of the turn, +1 Intent.
        if (f.special("clear_sword_heart") && (f.pendingStun || f.pendingApLoss > 0) && f.onceUsed.add("clear_sword_heart")) {
            f.pendingStun = false;
            f.pendingApLoss = 0;
            gainIntent(f, 1);
            log("  " + f.name() + "'s clear sword heart shakes off control");
        }

        int base = f.baseAp + (int) Math.round(f.modSum(ModStat.AP_BONUS));
        if (round == 1 && options.ambush() != f.side()) base = (base + 1) / 2;
        // Wind Lv 28 A (Swift as Wind): +1 AP in the first round
        if (round == 1 && f.special("swift_as_wind")) base += 1;
        int ap = base + Math.min(MAX_CARRY, f.reactionAp) + f.pendingApGain - f.pendingApLoss;
        if (f.pendingStun) {
            ap = f.boss ? ap - 3 : 0;
            f.addStatus(StatusType.STUN_IMMUNE, 1, 2, 0, 0);
            log("  " + f.name() + " is stunned");
        }
        f.ap = Math.max(0, ap);
        f.pendingApGain = 0;
        f.pendingApLoss = 0;
        f.pendingStun = false;
        f.reactionAp = 0;
        f.guarding = false;
        f.combo = f.comboCarry;
        f.comboCarry = 0;
        f.firstSwordThisTurn = true;
        f.firstFistThisTurn = true;
        f.staffChain = 0;
        f.usedThisRound.clear();
        f.rulesUsed.clear();
        f.apSpentThisTurn = 0;
        log(String.format(Locale.ROOT, "%s's turn: %d AP, %d/%d HP, %d/%d Qi%s", f.name(), f.ap, f.hp, f.maxHp, f.qi, f.maxQi, resources(f)));

        // Myriad Swords Fork 2 B (Orbiting Swords): each Intent held fires a flying sword for 40%.
        if (f.special("orbiting_swords")) {
            for (int i = 0; i < f.intent && f.active(); i++) {
                Fighter t = rng.pick(targetable(f, false));
                if (t == null) break;
                hit(f, t, new HitSpec("Orbiting Sword", 0.4, f.attack(AttackType.SWORD_QI), AttackType.SWORD_QI, null,
                        false, false, false, false, false, 0, 0, 0, false, "orbiting swords", 0, null));
            }
        }
    }

    private void zoneHit(Fighter f, ZoneState zone, Fighter e, double power) {
        // Formation Lv 28 A (Sharpened Formations): killing arrays ignore 30% defense
        double ignore = f.special("sharpened_formations") ? 0.3 : 0;
        HitResult r = hit(f, e, new HitSpec(zone.label, power, f.attack(AttackType.SPELL), AttackType.SPELL,
                zone.element, false, true, false, false, false, ignore, f.qiDamage, 0, true, "zone", 0, null));
        // Formation Fork 2 A-B (Blood Array): the killing array heals you 20% of its damage
        if (r.damage() > 0 && f.special("blood_array")) heal(f, (int) Math.round(r.damage() * 0.2));
    }

    private void endTurn(Fighter f) {
        // Lightning Fork 2 B-B (Gathering Storm): 2+ AP left unspent is a charge for next turn's lightning
        f.stormCharged = f.special("gathering_storm") && f.ap >= 2;
        f.hurtSince = false;
        f.patient = f.special("patient_stick") && f.usedThisRound.isEmpty();
        f.reactionAp = f.ap;
        f.ap = 0;
        // Fist Saint Fork 2 A (Unbroken Chain): half the Combo carries over.
        f.comboCarry = f.special("unbroken_chain") ? f.combo / 2 : 0;
        f.combo = 0;
        Controller controller = controllers.get(f);
        f.plan = controller == null ? ReactionPlan.NONE : controller.reactionPlan(this, f);
        if (f.reactionAp > 0) log("  " + f.name() + " keeps " + f.reactionAp + " AP for reactions");
    }

    private void tickDot(Fighter f, StatusType type, double rate, boolean bleed) {
        Fighter.StatusState s = f.statuses.get(type);
        if (s == null || !f.active()) return;
        double multiplier = bleed && f.apSpentThisTurn >= 3 ? 2 : 1;
        // Metal Lv 28 A (Thousand Cuts): Bleed on your targets +25%
        if (bleed && s.by != null && s.by.special("thousand_cuts")) multiplier *= 1.25;
        int damage = Math.max(1, (int) Math.round(s.stacks * rate * s.source * multiplier * (1 - f.resist(type))));
        log(String.format(Locale.ROOT, "  %s takes %d %s damage (%d stacks)", f.name(), damage, type.name().toLowerCase(Locale.ROOT), s.stacks));
        Fighter by = s.by;
        if (by != null && by != f) use(by, type.name().toLowerCase(Locale.ROOT)).damage += damage;
        // Fire Fork 2 A-A (True Flame): your Burn goes through shields
        if (type == StatusType.BURN && by != null && by.special("true_flame") && f.shield > 0) {
            int shield = f.shield;
            f.shield = 0;
            takeDamage(by, f, damage);
            f.shield = shield;
        } else {
            takeDamage(by, f, damage);
        }
        if (by != null && by != f && by.active()) {
            // Phoenix: heal 20% of the Burn you deal. Blood Puppet: Bleed heals 50%.
            if (type == StatusType.BURN && by.special("phoenix_heal")) {
                heal(by, (int) Math.round(damage * 0.2));
                // Fire Fork 2 B-B (Sacred Fire): your Burn healing heals your allies too
                if (by.special("sacred_fire")) for (Fighter ally : alliesOf(by)) if (ally != by) heal(ally, (int) Math.round(damage * 0.2));
            }
            if (type == StatusType.BLEED && by.special("blood_puppet")) heal(by, (int) Math.round(damage * 0.5));
            // Inferno Lv 28 (Spreading Flame): Burn ticks splash 30% to another enemy.
            if (type == StatusType.BURN && by.special("spreading_flame")) {
                Fighter other = rng.pick(others(by, f));
                if (other != null) {
                    int splash = Math.max(1, (int) Math.round(damage * 0.3));
                    log("    the flames spread to " + other.name() + " (" + splash + ")");
                    use(by, "burn").damage += splash;
                    takeDamage(by, other, splash);
                }
            }
        }
        // Fire Lv 10: your Burn doesn't lose a stack in its first round.
        boolean keep = s.fresh && by != null && by.special("burn_fresh");
        s.fresh = false;
        if (!keep && --s.stacks <= 0) f.remove(type);
    }

    private void countDown(Fighter f) {
        f.statuses.entrySet().removeIf(e -> !e.getKey().dot() && e.getValue().rounds > 0 && --e.getValue().rounds <= 0);
        countDownConditions(f);
        for (Fighter.Mod m : List.copyOf(f.mods)) {
            if (m.rounds > 0 && --m.rounds <= 0) {
                f.mods.remove(m);
                if (m.hpAdded > 0) {
                    f.maxHp -= m.hpAdded;
                    f.hp = Math.min(f.hp, f.maxHp);
                }
            }
        }
        f.guards.removeIf(g -> g.charges <= 0 || g.rounds > 0 && --g.rounds <= 0);
        f.thorns.removeIf(t -> t.rounds > 0 && --t.rounds <= 0);
        f.discounts.removeIf(d -> d.uses <= 0 || d.rounds > 0 && --d.rounds <= 0);
        if (f.shieldRounds > 0 && --f.shieldRounds <= 0) {
            if (f.shield > 0 && f.shieldExpireBurst > 0) {
                log("    " + f.name() + "'s shield bursts");
                for (Fighter e : enemiesOf(f)) hit(f, e, counterSpec(f, f.shieldExpireBurst, "Shield burst"));
            }
            f.shield = 0;
            f.shieldExpireBurst = 0;
            f.shieldBurst = 0;
        }
    }

    private void checkEnd() {
        if (outcome != null) return;
        if (!anyActive(Fighter.Side.PLAYER)) outcome = anyFled(Fighter.Side.PLAYER) ? Outcome.PLAYER_FLED : Outcome.ENEMY_WIN;
        else if (!anyActive(Fighter.Side.ENEMY)) outcome = anyFled(Fighter.Side.ENEMY) ? Outcome.ENEMY_FLED : Outcome.PLAYER_WIN;
    }

    private boolean anyActive(Fighter.Side side) {
        return fighters.stream().anyMatch(f -> f.side() == side && !f.isSummon() && f.active());
    }

    private boolean anyFled(Fighter.Side side) {
        return fighters.stream().anyMatch(f -> f.side() == side && !f.isSummon() && f.fled);
    }

    // --------------------------------------------------------------- Actions

    private boolean execute(Fighter f, Action action) {
        String problem = whyNot(f, action);
        if (problem != null) {
            log("  " + f.name() + " can't do that: " + problem);
            return false;
        }
        switch (action.kind()) {
            case BASIC -> basicStrike(f, action.target());
            case GUARD -> guard(f);
            case FLEE -> flee(f);
            case SKILL -> cast(f, f.skill(action.skill()), action.target(), action.subSkill(), action.payWithHp(), false);
            case ITEM -> useItem(f, action.skill(), action.target());
            case END -> {
                return false;
            }
        }
        checkEnd();
        return true;
    }

    /** Why an action can't be taken right now, or null if it can. */
    public String whyNot(Fighter f, Action action) {
        if (!f.active()) return "out of the fight";
        return switch (action.kind()) {
            case END -> null;
            case BASIC -> f.ap < 1 ? "not enough AP"
                    : f.has(StatusType.NO_ATTACK) ? "can't attack now"
                    : targetProblem(f, action.target(), basicMelee(f));
            case GUARD -> f.ap < 1 ? "not enough AP" : null;
            case ITEM -> itemProblem(f, action.skill(), action.target());
            case FLEE -> f.isSummon() ? "summons can't flee"
                    : options.deathFight() ? "there's no escape from a death fight"
                    : f.has(StatusType.ENTANGLED) ? "entangled"
                    : f.ap < FLEE_AP ? "not enough AP" : null;
            case SKILL -> {
                SkillDef skill = f.skill(action.skill());
                yield skill == null ? action.skill() + " isn't equipped"
                        : whyNot(f, skill, action.target(), action.subSkill(), action.payWithHp(), false);
            }
        };
    }

    private String whyNot(Fighter f, SkillDef s, Fighter target, String subSkill, boolean payHp, boolean free) {
        if (f.skill(s.id()) == null) return s.name() + " isn't equipped";
        if (f.cooldown(s.id()) > 0) return s.name() + " is on cooldown (" + f.cooldown(s.id()) + ")";
        if (s.limit() == SkillDef.Limit.ONCE_PER_ROUND && f.usedThisRound.contains(s.id())) return s.name() + " was already used this round";
        if (s.limit() == SkillDef.Limit.ONCE_PER_FIGHT && usesThisFight(f, s) >= usesAllowed(f, s)) {
            return s.name() + (usesAllowed(f, s) > 1 ? " was already used " + usesAllowed(f, s) + " times this fight" : " was already used this fight");
        }
        if (!free && (s.apAll() ? f.ap < Math.max(1, s.ap()) : f.ap < apCost(f, s))) return "not enough AP";
        if (s.effects().stream().anyMatch(e -> e instanceof Effect.Special sp && sp.id().equals("merge"))
                && f.summons().stream().noneMatch(Fighter::active)) return "no beast to merge with";
        if (payHp && !(content.inFamily(s, "sword") && f.level("blood_sword") >= BranchDef.HYBRID_UNLOCK)) return "only Blood Sword can pay Sword skills with HP";
        int qiCost = payHp ? 0 : qiCost(f, s);
        int hpCost = hpCost(f, s, payHp);
        if (qiCost > f.qi) return "not enough Qi";
        if (hpCost > 0 && hpCost >= f.hp) return "not enough HP";
        if (qiCost > 0 && f.has(StatusType.SEALED)) return "meridians sealed";
        if (s.dealsDamage() && f.has(StatusType.NO_ATTACK)) return "can't attack now";
        if (s.spend() != null && !s.spend().all() && resource(f, s.spend().resource()) < s.spend().amount() && !corpseRaise(f, s)) {
            return "not enough " + s.spend().resource().name().toLowerCase(Locale.ROOT);
        }
        if (s.needsEnemy()) {
            String problem = targetProblem(f, target, melee(s));
            if (problem != null) return problem;
        }
        if (s.needsAlly() && (target == null || !target.active() || target.side() != f.side())) return "needs an ally";
        for (Effect e : s.effects()) {
            if (e instanceof Effect.Summon su) {
                if (su.fromCorpses() && corpses.isEmpty()) return "no corpses";
                if (!su.fromCorpses() && !su.ignoreCap() && activeSummons(f) >= f.summonCap) return "summon cap reached";
            }
            if (e instanceof Effect.Special sp && sp.id().equals("corpse_explosion") && f.summons().isEmpty() && corpses.isEmpty()) {
                return "no corpse or summon";
            }
            if (e instanceof Effect.Special sp && sp.id().equals("spell_blade")) {
                SkillDef sub = subSkill == null ? null : f.skill(subSkill);
                if (sub == null) return "choose an equipped element skill to cast";
                BranchDef branch = content.branch(sub.branch());
                if (branch.element() == null || branch.kind() != BranchDef.Kind.BRANCH) return sub.name() + " isn't an element skill";
                if (sub.ap() > 2 || sub.apAll()) return sub.name() + " costs more than 2 AP";
                String problem = whyNot(f, sub, target, null, false, true);
                if (problem != null) return problem;
            }
        }
        return null;
    }

    private String targetProblem(Fighter f, Fighter t, boolean melee) {
        if (t == null) return "needs a target";
        if (!t.active()) return t.name() + " is out of the fight";
        if (t.side() == f.side()) return "can't target an ally";
        if (t.has(StatusType.UNTARGETABLE)) return t.name() + " can't be targeted";
        if (melee && t.has(StatusType.UNTARGETABLE_MELEE)) return t.name() + " is out of melee reach";
        List<Fighter> taunters = taunters(f);
        if (!taunters.isEmpty() && !taunters.contains(t)) return "must attack " + taunters.getFirst().name() + " (taunt)";
        return null;
    }

    private void basicStrike(Fighter f, Fighter t) {
        f.ap -= 1;
        f.apSpentThisTurn += 1;
        SkillUse use = use(f, "basic");
        use.uses++;
        use.ap++;
        log("  " + f.name() + " attacks " + t.name());
        HitSpec spec = basicSpec(f);
        if (f.vengeance > 0) {
            // Basic strikes release Vengeance too: a tank attacks mostly with its fists.
            spec = new HitSpec(spec.label(), spec.power(), spec.attackValue(), spec.type(), spec.element(), spec.melee(), spec.area(),
                    spec.unblockable(), spec.sureHit(), spec.heavy(), spec.ignoreDefense(), spec.dealtBonus(), spec.critBonus(),
                    spec.noReactions(), spec.source(), f.vengeance, spec.skill());
            f.vengeance = 0;
        }
        hit(f, t, spec);
        if (f.maxQi > 0) f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * BASIC_QI));
    }

    /**
     * The attack a basic attack uses: the weapon's (a sword: Sword Qi or Physical, the higher), bare hands Physical or
     * Impact. Not the fighter's best attack: a mage's free strike at full Spell attack beat the art's own techniques
     * (Basic Strike 100% against Vine Whip's 70%), so mages cast nothing but it.
     */
    public static AttackType basicType(Fighter f) {
        if (f.weapon == AttackType.SWORD_QI) return f.attack(AttackType.SWORD_QI) >= f.attack(AttackType.PHYSICAL) ? AttackType.SWORD_QI : AttackType.PHYSICAL;
        if (f.weapon != null) return f.weapon;
        return f.attack(AttackType.IMPACT) > f.attack(AttackType.PHYSICAL) ? AttackType.IMPACT : AttackType.PHYSICAL;
    }

    private HitSpec basicSpec(Fighter f) {
        AttackType type = basicType(f);
        return new HitSpec(f.basicName(), 1.0, f.attack(type), type, null, basicMelee(f), false, false, false,
                false, 0, bloodBonus(f), 0, false, "basic", 0, null);
    }

    // --------------------------------------------------------------- Fight items (09-items-and-equipment.md)

    private String itemProblem(Fighter f, String key, Fighter target) {
        if (key == null || !FightItems.usable(key)) return "that can't be used in a fight";
        if (f.pack.getOrDefault(key, 0) <= 0) return "you have none left";
        int items = FightItems.PER_FIGHT + (f.special("pill_sage") ? 1 : 0);
        if (f.itemsUsedCount() >= items) return "only " + items + " items a fight";
        if (f.ap < 1) return "not enough AP";
        if (FightItems.aimed(key)) {
            if (target == null) return "needs a target";
            if (!target.active() || target.side() == f.side()) return "aim it at an enemy";
        }
        return null;
    }

    private void useItem(Fighter f, String key, Fighter target) {
        f.ap -= 1;
        f.apSpentThisTurn += 1;
        f.pack.merge(key, -1, Integer::sum);
        f.itemsUsed.merge(key, 1, Integer::sum);
        double s = FightItems.scale(key);
        // Alchemy Lv 10 (Alchemist): pills you use in a fight are 30% stronger
        if (f.special("alchemist") && FightItems.id(key).endsWith("_pill")) s *= 1.3;
        log("  " + f.name() + " uses " + FightItems.name(key));
        switch (FightItems.id(key)) {
            case "blood_recovery_pill" -> heal(f, (int) Math.round(f.hpUnit() * 0.10 * s));
            case "qi_restoring_pill" -> {
                int before = f.qi;
                f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * 0.20 * s));
                if (f.qi > before) log("    " + f.name() + " recovers " + (f.qi - before) + " Qi");
            }
            case "iron_skin_pill" -> {
                addMod(f, new Effect.Modifier(ModStat.DEFENSE, 0.20 * s, 3, Target.SELF, null));
                log("    " + f.name() + "'s skin hardens");
            }
            case "berserk_pill" -> {
                addMod(f, new Effect.Modifier(ModStat.DAMAGE_DEALT, 0.20 * s, 3, Target.SELF, null));
                addMod(f, new Effect.Modifier(ModStat.DEFENSE, -0.20, 3, Target.SELF, null));
                log("    " + f.name() + "'s eyes go red");
            }
            case "antidote_pill" -> cleanse(f, new Effect.Cleanse(Effect.CleanseKind.DOT, 0, Target.SELF));
            case "earth_shield_talisman" -> giveShield(f, (int) Math.round(f.hpUnit() * 0.15 * s), 2);
            case "divine_wind_talisman" -> {
                int gain = s >= 2 ? 3 : 2;
                f.ap += gain;
                log("    " + f.name() + " gains " + gain + " AP");
            }
            case "fireball_talisman" -> hit(f, target, talismanSpec(key, 150 * s, Element.FIRE));
            case "water_talisman" -> {
                HitResult r = hit(f, target, talismanSpec(key, 100 * s, Element.WATER));
                if (!r.dodged() && target.active()) applyStatus(f, target, StatusType.WET, 1, 2, 1, 0, 0);
            }
            case "minor_killing_array" -> {
                log("    a killing array flares around the enemies");
                for (Fighter e : enemiesOf(f)) {
                    if (!e.active()) continue;
                    takeDamage(f, e, Math.max(1, (int) Math.round(e.hpUnit() * 0.06 * s)));
                    if (e.active()) applyStatus(f, e, StatusType.ENTANGLED, 1, 2, 1, 0, 0);
                }
            }
            default -> log("    nothing happens");
        }
    }

    /** A talisman's spell: its power is set by its grade, not the user's stats. */
    private static HitSpec talismanSpec(String key, double power, Element element) {
        return new HitSpec(FightItems.name(key), 0, 0, AttackType.SPELL, element, false, false, false, false, false, 0, 0, 0,
                false, "item", power, null);
    }

    private void guard(Fighter f) {
        int used = f.ap;
        f.ap = 0;
        f.apSpentThisTurn += used;
        f.guarding = true;
        f.braced = true;
        SkillUse use = use(f, "guard");
        use.uses++;
        use.ap += used;
        if (f.maxQi > 0) f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * GUARD_QI * used));
        log("  " + f.name() + " guards (" + used + " AP)");
    }

    /** The chance to get away: Agility against the fastest enemy's, between 10% and 90%. */
    public double fleeChance(Fighter f) {
        double fastest = enemiesOf(f).stream().filter(e -> !e.isSummon()).mapToDouble(e -> e.agilityShare).max().orElse(0);
        return clamp(0.5 + 1.0 * (f.agilityShare - fastest), 0.1, 0.9);
    }

    private void flee(Fighter f) {
        f.ap -= FLEE_AP;
        f.apSpentThisTurn += FLEE_AP;
        double chance = fleeChance(f);
        if (!rng.chance(chance)) {
            log(String.format(Locale.ROOT, "  %s tries to flee and fails (%.0f%%)", f.name(), chance * 100));
            return;
        }
        log(String.format(Locale.ROOT, "  %s's side flees (%.0f%%)", f.name(), chance * 100));
        for (Fighter ally : fighters) {
            if (ally.side() == f.side() && ally.active()) ally.fled = true;
        }
        checkEnd();
    }

    // ---------------------------------------------------------------- Skills

    private void cast(Fighter f, SkillDef s, Fighter target, String subSkill, boolean payHp, boolean free) {
        if (s != null) f.used.add(s.id());
        // Lv 40 forks: what waits for the next skill goes into this one
        f.castBonus = f.nextSkillBonus + 0.05 * f.steelStacks;
        if (s != null && content.inFamily(s, "lightning") && s.dealsDamage()) {
            f.lightningCasts++;
            // Gathering Storm: the AP held back last turn goes into the first single-target lightning skill
            boolean single = s.effects().stream().anyMatch(e -> e instanceof Effect.Damage d && d.target() == Target.TARGET);
            if (f.stormCharged && single) {
                f.stormCharged = false;
                f.stormCast = true;
                log("    the gathered storm breaks loose");
            }
        }
        f.nextSkillBonus = 0;
        f.steelStacks = 0;
        int ap = free ? 0 : apCost(f, s);
        f.ap -= ap;
        f.apSpentThisTurn += ap;
        if (!free) useDiscount(f, s);
        int qiCost = payHp ? 0 : qiCost(f, s);
        int hpCost = hpCost(f, s, payHp);
        f.qi -= qiCost;
        f.hp -= hpCost;
        f.hpPaidTotal += hpCost;
        if (hpCost > 0 && f.has(StatusType.BERSERK_HEART)) {
            f.mods.add(new Fighter.Mod(ModStat.DAMAGE_DEALT, 0.10, null, f.statuses.get(StatusType.BERSERK_HEART).rounds));
        }
        int spent = 0;
        if (corpseRaise(f, s)) {
            log("    " + f.name() + " raises the corpse of " + corpses.removeFirst().name() + " (no Soul)");
        } else if (s.spend() != null) {
            int have = resource(f, s.spend().resource());
            spent = s.spend().all() ? have : s.spend().amount();
            setResource(f, s.spend().resource(), have - spent);
        }
        if (s.cd() > 0) f.cooldowns.put(s.id(), s.cd());
        f.usedThisRound.add(s.id());
        f.usedThisFight.add(usesThisFight(f, s) == 0 ? s.id() : s.id() + "#" + (usesThisFight(f, s) + 1));
        SkillUse use = use(f, s.id());
        use.uses++;
        use.ap += ap;
        use.qi += qiCost;
        use.hp += hpCost;

        String on = target != null && target != f ? " on " + target.name() : "";
        String costs = (ap > 0 ? ap + " AP" : "0 AP") + (qiCost > 0 ? ", " + qiCost + " Qi" : "") + (hpCost > 0 ? ", " + hpCost + " HP" : "")
                + (spent > 0 ? ", " + spent + " " + s.spend().resource().name().toLowerCase(Locale.ROOT) : "");
        log("  " + f.name() + " uses " + s.name() + on + " (" + costs + ")");

        if (s.charged()) {
            f.charging = new Fighter.Charging(s, target, spent, ap, hpCost);
            log("    " + f.name() + " begins charging " + s.name());
            f.castBonus = 0;
            offerInterrupts(f);
            return;
        }
        resolve(new Cast(f, s, target, subSkill, spent, ap, hpCost));
    }

    private void resolve(Cast c) {
        Fighter f = c.caster;
        for (Effect effect : c.skill.effects()) {
            if (!f.active()) return;
            apply(c, effect);
        }
        f.castBonus = 0;
        f.stormCast = false;
        if (f.active()) resolveForks(c);
        boolean perHitCombo = c.skill.effects().stream().anyMatch(e -> e instanceof Effect.Damage d && d.hitsAddCombo());
        if (content.inFamily(c.skill, "fist") && c.skill.dealsDamage() && !perHitCombo) addCombo(c);
        if (content.inFamily(c.skill, "fist") && c.skill.dealsDamage()) f.firstFistThisTurn = false;
        if (content.inFamily(c.skill, "staff")) f.staffChain++;
        // Sword Lv 50: the first sword skill each turn gives +1 extra Intent.
        if (content.inFamily(c.skill, "sword") && f.firstSwordThisTurn) {
            f.firstSwordThisTurn = false;
            if (f.special("first_intent")) gainIntent(f, 1);
        }
        // Fire Lv 38 (Ember Heart): the first fire skill each fight adds +2 Burn.
        if (f.special("ember_heart") && elementOf(f, c.skill) == Element.FIRE && c.lastHit != null && c.lastHit.active()
                && f.onceUsed.add("ember_heart")) {
            applyStatus(f, c.lastHit, StatusType.BURN, 2, 0, 1, 0, statusSource(f, StatusType.BURN));
        }
    }

    /** The forms of Bloodline: "in form" is while one of their modifiers holds. */
    private static final java.util.Set<String> FORMS = java.util.Set.of("blood_awakening", "ancestral_form");

    private static boolean inForm(Fighter f) {
        return f.mods.stream().anyMatch(m -> m.skill != null && FORMS.contains(m.skill));
    }

    /** Lv 40 fork perks that follow a whole skill. */
    private void resolveForks(Cast c) {
        Fighter f = c.caster;
        String id = c.skill.id();
        // Alchemy Fork 2 B-B (Venom Burst): Corrosive Elixir also deals 40% per Poison stack on the target
        if (f.special("venom_burst") && id.equals("corrosive_elixir") && c.target != null && c.target.active()) {
            Fighter.Condition poison = c.target.conditions.get("poison");
            if (poison != null && poison.stacks > 0) {
                log("    the poison in " + c.target.name() + " bursts");
                HitResult r = hit(f, c.target, spec(c, 0.4 * poison.stacks, false, 0, 0));
                if (r.killed()) c.killed = true;
            }
        }
        // Bloodline Fork 2 B-B (Dragon's Majesty): entering form Weakens every enemy for 1 round
        if (f.special("dragons_majesty") && FORMS.contains(id)) {
            for (Fighter e : enemiesOf(f)) applyStatus(f, e, StatusType.WEAKEN, 1, 1, 1, 0, 0);
        }
        // Earth Fork 2 B-B (Tremor): every earth skill has a 10% chance to Knock down every enemy
        if (f.special("tremor") && content.inFamily(c.skill, "earth") && rng.chance(0.1)) {
            log("    the ground heaves under the enemy");
            for (Fighter e : enemiesOf(f)) applyStatus(f, e, StatusType.KNOCKDOWN, 1, 0, 1, 0, 0);
        }
        // Illusion Fork 2 A-B (Shared Dream): Sleep also falls on one more enemy
        if (f.special("shared_dream") && id.equals("sleep")) {
            Fighter other = rng.pick(others(f, c.target));
            if (other != null) applyCondition(f, other, "sleep", 1, 0, 0.5);
        }
        // Light Fork 2 B-A (Sacred Ground): Halo also removes every debuff from you and your allies
        if (f.special("sacred_ground") && id.equals("halo")) {
            for (Fighter t : alliesOf(f)) purge(t);
            log("    the halo burns away every curse");
        }
        // Saber Fork 2 A-A (One Cut): the first saber skill of the fight has had its sure crit
        if (f.special("one_cut") && content.inFamily(c.skill, "saber") && c.skill.dealsDamage()) f.onceUsed.add("one_cut");
        if (id.startsWith("song_")) songForks(c);
        if (id.equals("stone_stance")) {
            f.braced = true;
            f.stanceHeld = true;
        }
        // Ghost Lv 34 (Curse of Weakness): a second target
        if (id.equals("curse_of_weakness") && f.special("curse_two")) {
            Fighter other = rng.pick(others(f, c.target));
            if (other != null) applyStatus(f, other, StatusType.WEAKEN, 1, 3, 1, 0, 0);
        }
        // Staff Fork 2 A-B (Whirling Defense): the third staff skill in a turn, +20% dodge until your next turn
        if (f.special("whirling_defense") && content.inFamily(c.skill, "staff") && f.staffChain == 3) {
            addMod(f, new Effect.Modifier(ModStat.DODGE, 0.2, 1, Target.SELF, null), "whirling_defense");
            log("    " + f.name() + "'s staff spins into a wall");
        }
    }

    /** Sound Fork 2 A-A (Anthem): a song also gives −10% damage taken; A-B (Harmony): two songs at once, both +20%. */
    private void songForks(Cast c) {
        Fighter f = c.caster;
        int rounds = c.skill.effects().stream().filter(e -> e instanceof Effect.Modifier)
                .mapToInt(e -> ((Effect.Modifier) e).rounds()).max().orElse(0);
        if (rounds <= 0) return;
        if (f.special("anthem")) {
            for (Fighter t : alliesOf(f)) addMod(t, new Effect.Modifier(ModStat.DAMAGE_TAKEN, -0.1, rounds, Target.SELF, null), "anthem");
        }
        if (!f.special("harmony")) return;
        boolean two = f.mods.stream().anyMatch(m -> m.skill != null && m.skill.startsWith("song_") && !m.skill.equals(c.skill.id()) && m.rounds > 0);
        if (!two) return;
        log("    two songs ring together");
        for (Fighter t : alliesOf(f)) {
            for (Fighter.Mod m : List.copyOf(t.mods)) {
                if (m.skill == null || !m.skill.startsWith("song_") || m.rounds <= 0 || m.stat == ModStat.MAX_HP) continue;
                addMod(t, new Effect.Modifier(m.stat, m.value * 0.2, m.rounds, Target.SELF, m.element), "harmony_" + m.skill);
            }
        }
    }

    /** Every debuff off a fighter: control, damage over time, harmful modifiers and data debuffs (Light Sacred Ground). */
    private void purge(Fighter t) {
        cleanse(t, new Effect.Cleanse(Effect.CleanseKind.CONTROL, 0, Target.SELF));
        cleanse(t, new Effect.Cleanse(Effect.CleanseKind.DOT, 0, Target.SELF));
        t.mods.removeIf(m -> m.rounds > 0 && m.stat != ModStat.MAX_HP && !isBuff(m.stat, m.value));
        t.conditions.values().removeIf(x -> x.def.kind() != com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.BUFF);
        for (StatusType s : List.of(StatusType.WEAKEN, StatusType.ARMOR_BREAK, StatusType.SEALED, StatusType.MARK)) t.remove(s);
    }

    private void resolveCharge(Fighter f) {
        Fighter.Charging charge = f.charging;
        f.charging = null;
        log("  " + f.name() + " unleashes " + charge.skill().name());
        resolve(new Cast(f, charge.skill(), charge.target(), null, charge.spent(), charge.apCost(), charge.hpPaid()));
        checkEnd();
    }

    /** Fork perks on a hit that landed (Metal Steel Will, Dark Eclipse, Wind Tempest and Gale). */
    private void forkOnHit(Fighter a, Fighter t, HitSpec s, boolean crit) {
        SkillDef skill = s.skill();
        // Metal Fork B (Steel Will): metal crits Armour Break the target for 2 rounds
        if (crit && a.special("steel_will") && content.inFamily(skill, "metal")) applyStatus(a, t, StatusType.ARMOR_BREAK, 1, 2, 1, 0, 0);
        // Dark Fork B (Eclipse): 20% chance to Seal for 1 round; the hit tears off one timed buff
        if (a.special("eclipse") && content.inFamily(skill, "dark")) {
            applyStatus(a, t, StatusType.SEALED, 1, 1, 0.2, 0, 0);
            Fighter.Mod buff = t.mods.stream().filter(m -> m.rounds > 0 && isBuff(m.stat, m.value)).findFirst().orElse(null);
            if (buff != null) {
                if (buff.stat == ModStat.MAX_HP && buff.hpAdded > 0) {
                    t.maxHp -= buff.hpAdded;
                    t.hp = Math.min(t.hp, t.maxHp);
                }
                t.mods.remove(buff);
                log("    the dark strips a blessing from " + t.name());
                // Dark Fork 2 B-B (Soul Theft): and gives it to you
                if (a.special("soul_theft") && buff.stat != ModStat.MAX_HP) {
                    addMod(a, new Effect.Modifier(buff.stat, buff.value, buff.rounds, Target.SELF, buff.element), "soul_theft");
                    log("    " + a.name() + " takes it");
                }
            }
        }
        // Wind Fork B (Tempest): area wind skills Slow each enemy hit, 30%
        // Wind Fork 2 B-A (Storm Wall): 30% → 50%
        if (s.area() && a.special("tempest") && content.inFamily(skill, "wind")) applyStatus(a, t, StatusType.SLOW, 1, 0, a.special("storm_wall") ? 0.5 : 0.3, 0, 0);
        // Wind Fork A (Gale): a wind skill that crits or kills also gives Tailwind
        if (a.special("gale") && content.inFamily(skill, "wind") && (crit || t.defeated)) tailwind(a);
        if (!t.active()) return;
        // Archery Fork 2 B-B (Pinning Arrows): Volley arrows, 10% Knockdown
        if (a.special("pinning_arrows") && skill.id().equals("volley")) applyStatus(a, t, StatusType.KNOCKDOWN, 1, 0, 0.1, 0, 0);
        // Hidden Weapons Fork 2 B-B (Ghost Needle): the first hidden weapon hit each fight Seals for 2 rounds
        if (a.special("ghost_needle") && content.inFamily(skill, "hidden_weapons") && a.onceUsed.add("ghost_needle")) {
            applyStatus(a, t, StatusType.SEALED, 1, 2, 1, 0, 0);
        }
        // Shadow Fork 2 A (Death Blossom, Throat Cut): attacks from stealth
        if (a.conditions.containsKey("stealth")) {
            if (crit && a.special("death_blossom")) applyStatus(a, t, StatusType.BLEED, 3, 0, 1, 0, statusSource(a, StatusType.BLEED));
            if (a.special("throat_cut")) applyStatus(a, t, StatusType.SEALED, 1, 1, 1, 0, 0);
        }
        // Saber Lv 10 (Saber Wielder): saber skills of 2+ AP Armour Break for 2 rounds
        if (a.special("saber_break") && content.inFamily(skill, "saber") && skill.ap() >= 2) applyStatus(a, t, StatusType.ARMOR_BREAK, 1, 2, 1, 0, 0);
        // Shield Fork 2 B-B (Crushing Rim): Shield Bash Armour Breaks for 2 rounds
        if (a.special("crushing_rim") && skill.id().equals("shield_bash")) applyStatus(a, t, StatusType.ARMOR_BREAK, 1, 2, 1, 0, 0);
        // Spear Fork 2 A-B (Dragon's Wrath): spear crits, 20% Stun
        if (crit && a.special("dragons_wrath") && content.inFamily(skill, "spear")) applyStatus(a, t, StatusType.STUN, 1, 0, 0.2, 0, 0);
        // Talisman Fork 2 A-B (Five Elements Script): every Talisman Barrage hit adds Burn, Wet and Paralyze (20%)
        if (a.special("five_elements") && skill.id().equals("talisman_barrage")) {
            applyStatus(a, t, StatusType.BURN, 1, 0, 1, 0, statusSource(a, StatusType.BURN));
            applyStatus(a, t, StatusType.WET, 1, 0, 1, 0, 0);
            applyStatus(a, t, StatusType.PARALYZE, 1, 0, 0.2, 0, 0);
        }
        // Fire Lv 14: a Fireball crit adds +1 more Burn
        if (crit && a.special("fireball_crit_burn") && skill.id().equals("fireball")) applyStatus(a, t, StatusType.BURN, 1, 0, 1, 0, statusSource(a, StatusType.BURN));
        // Archery Lv 28 B (Barbed Arrows): Volley arrows, 20% Bleed
        if (a.special("barbed_arrows") && skill.id().equals("volley")) applyStatus(a, t, StatusType.BLEED, 1, 0, 0.2, 0, statusSource(a, StatusType.BLEED));
        // Hidden Weapons Lv 28 B (Pressure Points): your crits Weaken for 1 round
        if (crit && a.special("pressure_points")) applyStatus(a, t, StatusType.WEAKEN, 1, 1, 1, 0, 0);
        // Saber Lv 28 B (Blade Wind): area saber hits, 20% Bleed
        if (s.area() && a.special("blade_wind") && content.inFamily(skill, "saber")) applyStatus(a, t, StatusType.BLEED, 1, 0, 0.2, 0, statusSource(a, StatusType.BLEED));
        // Lightning Lv 56 B: Lightning Bolt crits Stun
        if (crit && a.special("bolt_stun") && skill.id().equals("lightning_bolt")) applyStatus(a, t, StatusType.STUN, 1, 0, 1, 0, 0);
        // Metal Fork 2 B-B (Unbreakable Will): after a crit, damage taken −20% until your next turn
        if (crit && a.special("unbreakable_will")) {
            addMod(a, new Effect.Modifier(ModStat.DAMAGE_TAKEN, -0.2, 1, Target.SELF, null), "unbreakable_will");
        }
    }

    /** Wind Lv 10 (Tailwind): +1 AP at the start of the next turn, at most once a round. */
    private void tailwind(Fighter f) {
        if (f.tailwindRound == round) return;
        f.tailwindRound = round;
        f.pendingApGain += 1;
        // Wind Fork 2 A-A (Gale Force): and the next skill +20%
        if (f.special("gale_force")) f.nextSkillBonus += 0.2;
        log("    the wind is at " + f.name() + "'s back (+1 AP next turn)");
    }

    /** A clone that takes one hit meant for you (Shadow Fork B, Phantom). */
    private static final Effect.HitGuard PHANTOM = new Effect.HitGuard(1, false, 1.0, 0, null, 0, false, 2, 0);

    /** Shadow Fork B (Phantom): the first dodge each round leaves a clone (at most 2). */
    private void phantom(Fighter f) {
        if (f.phantomRound == round) return;
        // Shadow Fork 2 B-A (Hall of Mirrors): 3 clones
        int most = f.special("hall_of_mirrors") ? 3 : 2;
        if (f.guards.stream().filter(g -> g.def == PHANTOM && g.charges > 0).count() >= most) return;
        f.phantomRound = round;
        f.guards.add(new Fighter.GuardState(PHANTOM, 1));
        log("    a shadow of " + f.name() + " stays where it stood");
    }

    /** Whether a modifier helps whoever carries it (less damage taken, or more of anything else). */
    private static boolean isBuff(ModStat stat, double value) {
        return stat == ModStat.DAMAGE_TAKEN || stat == ModStat.PHYSICAL_TAKEN ? value < 0 : value > 0;
    }

    private static boolean isBuff(Effect.Modifier m) {
        return isBuff(m.stat(), m.value());
    }

    /** Ghost Lv 56 A: Raise Skeleton costs no Soul when it uses a corpse. */
    private boolean corpseRaise(Fighter f, SkillDef s) {
        return s.id().equals("raise_skeleton") && f.special("corpse_raise") && !corpses.isEmpty();
    }

    /**
     * Uses a once-per-fight skill has: Talisman Lv 10 (Talisman Master) gives every talisman +1; Talisman Fork B (Seal
     * Master) Binding Talisman +1 more.
     */
    private int usesAllowed(Fighter f, SkillDef s) {
        return 1 + (f.special("talisman_master") && content.inFamily(s, "talisman") ? 1 : 0)
                + (f.special("binding_twice") && s.id().equals("binding_talisman") ? 1 : 0)
                + (f.special("binding_more") && s.id().equals("binding_talisman") ? 1 : 0);
    }

    private static int usesThisFight(Fighter f, SkillDef s) {
        if (!f.usedThisFight.contains(s.id())) return 0;
        int n = 1;
        while (f.usedThisFight.contains(s.id() + "#" + (n + 1))) n++;
        return n;
    }

    private void offerInterrupts(Fighter caster) {
        for (Fighter e : enemiesOf(caster)) {
            int cost = 2 + (e.has(StatusType.STATIC) ? 1 : 0);
            boolean wants = e.plan.rules().stream().anyMatch(r -> r.reaction() == ReactionPlan.Reaction.INTERRUPT);
            if (wants && e.reactionAp >= cost) {
                e.reactionAp -= cost;
                use(e, "interrupt").uses++;
                caster.charging = null;
                log("    " + e.name() + " interrupts " + caster.name() + "'s charge");
                // Spear Fork 2 B-B (Interceptor): the interrupt also knocks the caster down
                if (e.special("interceptor")) applyStatus(e, caster, StatusType.KNOCKDOWN, 1, 0, 1, 0, 0);
                return;
            }
        }
    }

    private void apply(Cast c, Effect effect) {
        Fighter f = c.caster;
        switch (effect) {
            case Effect.Damage d -> damage(c, d);
            case Effect.ApplyStatus s -> {
                for (Fighter t : targets(c, s.target())) {
                    if (c.dodged.contains(t)) continue;
                    double chance = s.status() == StatusType.SLOW && t.has(StatusType.WET) && elementOf(f, c.skill) == Element.WATER ? 1 : s.chance();
                    int stacks = s.stacks() + (s.status() == StatusType.BLEED && f.special("blade_rain") ? 1 : 0);
                    applyStatus(f, t, s.status(), stacks, s.rounds(), chance, s.value(), statusSource(f, s.status()));
                }
            }
            case Effect.Modifier m -> {
                Effect.Modifier given = f.special("pill_sage") && isBuff(m)
                        ? new Effect.Modifier(m.stat(), m.value() * 1.3, m.rounds(), m.target(), m.element()) : m;
                // Sound Lv 10 (Musician): song effects +20%
                if (f.special("musician") && c.skill.id().startsWith("song_") && isBuff(m)) {
                    given = new Effect.Modifier(given.stat(), given.value() * 1.2, given.rounds(), given.target(), given.element());
                }
                for (Fighter t : targets(c, m.target())) addMod(t, given, c.skill.id(), f);
            }
            case Effect.Shield sh -> {
                int amount = (int) Math.round(sh.maxHp() * f.hpUnit() + sh.hpPaid() * c.hpPaid / f.toughness);
                boolean bedrock = f.special("bedrock");
                if (bedrock) amount = (int) Math.round(amount * 1.2);
                // Earth Lv 10 (Earth Cultivator): shields you make +20%
                if (f.special("earth_shields")) amount = (int) Math.round(amount * 1.2);
                f.shield = Math.max(f.shield, amount);
                f.shieldBy = f;
                f.shieldRounds = sh.rounds() + (bedrock ? 1 : 0);
                f.shieldBreak = sh.onBreak();
                f.shieldBreakStacks = sh.onBreakStacks();
                f.shieldBurst = sh.burst();
                f.shieldExpireBurst = sh.expireBurst();
                log("    " + f.name() + " gains a " + amount + " shield");
                // Talisman Lv 34: Golden Light Talisman shields every ally
                if (f.special("golden_light_all") && c.skill.id().equals("golden_light_talisman")) {
                    for (Fighter ally : alliesOf(f)) if (ally != f) giveShield(ally, (int) Math.round(sh.maxHp() * ally.hpUnit()), sh.rounds());
                }
            }
            case Effect.Heal h -> {
                if (h.ifKill() && !c.killed) return;
                // Spring, Verdant: healing you do +30%.
                double done = 1 + f.specialValue("heal_done");
                for (Fighter t : targets(c, h.target())) {
                    heal(t, (int) Math.round(t.hpUnit() * (h.maxHp() + h.perAp() * c.apCost) * done));
                    // Water Fork 1 B (Spring): Spring Water also shields its target for 10% of max HP.
                    if (f.special("spring_shield") && c.skill.id().equals("spring_water")) giveShield(t, (int) Math.round(t.hpUnit() * 0.10), 2);
                    // Light Fork B (Sanctuary): Holy Light also shields its target for 10% of max HP
                    if (f.special("sanctuary") && c.skill.id().equals("holy_light")) giveShield(t, (int) Math.round(t.hpUnit() * 0.10), 2);
                    // Light Lv 28 B (Blessed): an ally you heal deals +10% until the end of their next turn
                    if (f.special("blessed")) addMod(t, new Effect.Modifier(ModStat.DAMAGE_DEALT, 0.1, 1, Target.SELF, null), "blessed");
                    // Light Lv 24 B: Holy Light heals every ally, 60% of it on the others
                    if (f.special("holy_light_all") && c.skill.id().equals("holy_light")) {
                        for (Fighter other : alliesOf(f)) {
                            if (other != t) heal(other, (int) Math.round(other.hpUnit() * (h.maxHp() + h.perAp() * c.apCost) * done * 0.6));
                        }
                    }
                }
            }
            case Effect.Gain g -> gain(c, g);
            case Effect.Ap a -> {
                for (Fighter t : targets(c, a.target())) changeAp(t, a);
            }
            case Effect.Cleanse cl -> {
                for (Fighter t : targets(c, cl.target())) cleanse(t, cl);
            }
            case Effect.Condition co -> {
                for (Fighter t : targets(c, co.target())) applyCondition(f, t, co.id(), co.stacks(), co.rounds(), co.chance());
            }
            case Effect.Summon su -> summon(c, su);
            case Effect.Detonate d -> detonate(c, d);
            case Effect.MaxStacks m -> {
                for (Fighter t : targets(c, m.target())) {
                    t.statuses.put(m.status(), new Fighter.StatusState(f.maxStacks(m.status()), 0, 0, statusSource(f, m.status()), f));
                    log("    " + t.name() + " is at max " + m.status().name().toLowerCase(Locale.ROOT));
                }
            }
            case Effect.Zone z -> {
                ZoneState zone = new ZoneState(f, z, elementOf(f, c.skill), c.skill.name());
                // Formation Lv 10 (Array Master): arrays last 1 round longer
                if (f.special("array_master") && content.inFamily(c.skill, "formation")) zone.rounds++;
                zones.add(zone);
                log("    a zone of " + (z.status() == null ? "force" : z.status().name().toLowerCase(Locale.ROOT)) + " covers the enemies for " + z.rounds() + " rounds");
            }
            case Effect.HitGuard g -> {
                int charges = g.chargesFromIntent() ? f.intent : g.charges();
                f.guards.add(new Fighter.GuardState(g, charges));
                log("    " + f.name() + " is guarded against " + charges + " hit(s)");
            }
            case Effect.Thorns th -> f.thorns.add(new Fighter.ThornsState(th));
            case Effect.Discount d -> f.discounts.add(new Fighter.DiscountState(d));
            case Effect.Special sp -> special(c, sp);
        }
    }

    private void damage(Cast c, Effect.Damage d) {
        Fighter f = c.caster;
        double power = d.power();
        if (d.bonus() != null) power += d.bonus().powerPer() * (d.bonus().resource() == Resource.COMBO ? f.combo : c.spent);
        if (d.missingHpBonus() > 0 && f.maxHp > 0) power += d.missingHpBonus() * (1 - (double) f.hp / f.maxHp);
        if (c.skill.spendsAllIntent() && content.inFamily(c.skill, "sword") && f.level("sword") >= BranchDef.FORK_1
                && "A".equals(f.fork("sword")) && c.spent >= f.resourceMax(Resource.INTENT)) {
            power *= 1.5;
        }
        double lifesteal = d.lifesteal() + f.passiveSum(Passive.Kind.LIFESTEAL, p -> family(p, c.skill));
        if (c.skill.spendsAllIntent() && f.level("blood_sword") >= BranchDef.HYBRID_UNLOCK) lifesteal += 0.10 * c.spent;
        boolean area = d.target() == Target.ALL_ENEMIES;
        boolean melee = melee(c.skill);
        double extraRaw = d.hpScaling() * f.hpUnit();

        for (int i = 0; i < d.hits() && f.active(); i++) {
            List<Fighter> targets = switch (d.target()) {
                case ALL_ENEMIES -> enemiesOf(f);
                case RANDOM_ENEMIES, RANDOM_ENEMY -> single(rng.pick(targetable(f, melee)));
                default -> single(c.target != null && c.target.active() ? c.target : rng.pick(targetable(f, melee)));
            };
            if (targets.isEmpty()) break;
            for (Fighter t : targets) strike(c, d, t, power, area, lifesteal, extraRaw);
            if (d.hitsAddCombo()) addCombo(c);
            if (area) continue;
            Fighter main = targets.getFirst();
            chain(c, d, main, power, lifesteal);
            if (d.splash() > 0) {
                for (Fighter other : enemiesOf(f)) {
                    if (other != main) strike(c, d, other, d.splash(), true, lifesteal, 0);
                }
            }
            if (myriad(c, d)) {
                int extras = f.special("endless_swords") ? 2 : 1;
                List<Fighter> pool = new ArrayList<>(others(f, main));
                for (int e = 0; e < extras && !pool.isEmpty(); e++) {
                    Fighter extra = rng.pick(pool);
                    pool.remove(extra);
                    strike(c, d, extra, power * 0.5, false, lifesteal, 0);
                }
            }
            int more = extraTargets(c, d);
            if (more > 0) {
                List<Fighter> pool = new ArrayList<>(others(f, main));
                for (int e = 0; e < more && !pool.isEmpty(); e++) {
                    Fighter extra = rng.pick(pool);
                    pool.remove(extra);
                    strike(c, d, extra, power * 0.5, false, lifesteal, 0);
                }
            }
        }
        // Ice Fork 2 A-B (Hailstorm), Saber Fork 2 B-A (Endless Spin): Blizzard and Cleave strike a second time for 50%
        // Lightning Fork 2 B-A (Thunder Tribulation): every 3rd lightning skill strikes twice (second 50%)
        boolean tribulation = f.special("thunder_tribulation") && content.inFamily(c.skill, "lightning") && f.lightningCasts % 3 == 0;
        if (f.active() && (tribulation || f.special("hailstorm") && c.skill.id().equals("blizzard") || f.special("endless_spin") && c.skill.id().equals("cleave"))) {
            List<Fighter> again = area ? enemiesOf(f) : c.target != null && c.target.active() ? List.of(c.target) : List.of();
            for (Fighter t : List.copyOf(again)) strike(c, d, t, power * 0.5, area, lifesteal, 0);
        }
        if (d.applyElement() == Effect.ElementApply.PER_COMBO && c.lastHit != null) {
            for (int i = 0; i < f.combo; i++) applyElementStatus(f, elementOf(f, c.skill), c.lastHit);
        }
    }

    private List<Fighter> targets(Cast c, Target target) {
        Fighter f = c.caster;
        return switch (target) {
            case TARGET -> c.target != null && c.target.active() && c.target.side() != f.side() ? List.of(c.target) : List.of();
            case ALL_ENEMIES -> enemiesOf(f);
            case RANDOM_ENEMY, RANDOM_ENEMIES -> single(rng.pick(targetable(f, false)));
            case SELF -> List.of(f);
            case ALLY -> c.target != null && c.target.active() && c.target.side() == f.side() ? List.of(c.target) : List.of(f);
            case ALL_ALLIES -> alliesOf(f);
        };
    }

    /** Light Fork 2 A-B (Prism): Light Ray splits to 2 more; Spear Fork 2 A-A (Through and Through): single-target spear skills, 1 more (50%). */
    private int extraTargets(Cast c, Effect.Damage d) {
        Fighter f = c.caster;
        if (d.target() != Target.TARGET) return 0;
        if (f.special("prism") && c.skill.id().equals("light_ray")) return 2;
        if (f.special("through_and_through") && content.inFamily(c.skill, "spear")) return 1;
        return 0;
    }

    /** Sword Fork 1 B (Myriad Swords): single-target sword skills also hit 1 random extra enemy for 50%. */
    private boolean myriad(Cast c, Effect.Damage d) {
        Fighter f = c.caster;
        return d.target() == Target.TARGET && content.inFamily(c.skill, "sword") && f.level("sword") >= BranchDef.FORK_1
                && "B".equals(f.fork("sword"));
    }

    private void strike(Cast c, Effect.Damage d, Fighter t, double power, boolean area, double lifesteal, double extraRaw) {
        Fighter f = c.caster;
        // Iron Body Lv 10 (Vengeance): the next Iron Body skill releases the damage stored from hits taken.
        if (f.vengeance > 0 && content.inFamily(c.skill, "iron_body")) {
            extraRaw += f.vengeance;
            f.vengeance = 0;
        }
        // Sword Lv 36 A: Intent Release that spends 5 Intent ignores 30% defense
        double ignore = d.ignoreDefense() + (f.special("release_pierce") && c.skill.id().equals("intent_release") && c.spent >= 5 ? 0.3 : 0);
        HitResult r = hit(f, t, spec(c, power, area, ignore, extraRaw));
        if (r.dodged()) c.dodged.add(t);
        else c.dodged.remove(t);
        c.dealt += r.damage();
        c.lastHit = t;
        if (r.killed()) c.killed = true;
        if (r.damage() > 0 && lifesteal > 0) heal(f, (int) Math.round(r.damage() * lifesteal));
        // Sword Lv 58: sword crits give +1 Intent.
        if (r.crit() && f.special("sword_crit_intent") && content.inFamily(c.skill, "sword")) gainIntent(f, 1);
        // Fist Lv 14 (Jab) and Lv 58 (Mind of the Fist): a crit, +1 more Combo
        if (r.crit() && (f.special("fist_crit_combo") && content.inFamily(c.skill, "fist") || f.special("jab_crit_combo") && c.skill.id().equals("jab"))) {
            f.combo = Math.min(f.resourceMax(Resource.COMBO), f.combo + 1);
        }
        // Fist Fork 1 B (Palm Master): 20% of your fist damage hits again at the start of the target's turn, through shields
        if (r.damage() > 0 && f.special("palm_master") && content.inFamily(c.skill, "fist") && t.active()) {
            t.innerDamage += (int) Math.round(r.damage() * 0.2);
            t.innerBy = f;
        }
        // Sword Lv 46: a Quick Slash crit, +1 more Intent
        if (r.crit() && f.special("quick_slash_intent") && c.skill.id().equals("quick_slash")) gainIntent(f, 1);
        // Talisman Lv 28 A (Explosive Ink): talisman hits also deal 30% to another enemy
        if (r.damage() > 0 && f.special("explosive_ink") && content.inFamily(c.skill, "talisman")) {
            Fighter other = rng.pick(others(f, t));
            if (other != null) {
                int ink = Math.max(1, (int) Math.round(r.damage() * 0.3));
                use(f, "explosive ink").damage += ink;
                takeDamage(f, other, ink);
            }
        }
        // Saber Fork 2 B-B (Storm of Steel): each enemy an area saber skill hits, +5% to the next skill (max +25%)
        if (area && r.damage() > 0 && f.special("storm_of_steel") && content.inFamily(c.skill, "saber")) f.steelStacks = Math.min(5, f.steelStacks + 1);
        // Talisman Fork 2 A-A (Chain Detonation): a talisman hit that kills gives that talisman's use back
        if (r.killed() && f.special("chain_detonation") && content.inFamily(c.skill, "talisman")) {
            f.cooldowns.remove(c.skill.id());
            f.usedThisFight.remove(c.skill.id());
            f.usedThisFight.removeIf(u -> u.startsWith(c.skill.id() + "#"));
            log("    the talisman's script runs on: " + c.skill.name() + " is ready again");
        }
        if (r.dodged() || !t.active()) return;
        if (area && f.special("tide") && t.has(StatusType.WET) && elementOf(f, c.skill) == Element.WATER) {
            applyStatus(f, t, StatusType.SLOW, 1, 0, 1, 0, 0);
        }
        if (d.applyElement() == Effect.ElementApply.EACH_HIT) applyElementStatus(f, elementOf(f, c.skill), t);
        if (d.applyElement() == Effect.ElementApply.NONE && content.inFamily(c.skill, "sword") && f.level("element_sword") >= BranchDef.HYBRID_UNLOCK) {
            applyElementStatus(f, f.hybridElements.get("element_sword"), t);
        }
    }

    private void chain(Cast c, Effect.Damage d, Fighter main, double power, double lifesteal) {
        int jumps;
        double falloff;
        double jumpPower;
        if (d.chain() != null) {
            jumps = d.chain().jumps();
            falloff = d.chain().falloff();
            jumpPower = d.chain().jumpPower();
        } else if (elementOf(c.caster, c.skill) == Element.LIGHTNING && main.has(StatusType.MARK)) {
            jumps = 1;
            falloff = 0;
            jumpPower = 0.5;
        } else {
            return;
        }
        // Lightning Fork 1 A (Chain Thunder): +1 jump, half the falloff.
        if (c.caster.special("chain_thunder") && elementOf(c.caster, c.skill) == Element.LIGHTNING) {
            jumps++;
            falloff /= 2;
        }
        Fighter last = main;
        java.util.Set<Fighter> hit = new java.util.HashSet<>(List.of(main));
        // Lightning Fork 2 A-B (Conductor): a chain can jump back to an enemy it already hit (not twice in a row)
        boolean conductor = c.caster.special("conductor");
        for (int j = 1; j <= jumps && c.caster.active(); j++) {
            Fighter next = rng.pick(others(c.caster, last).stream().filter(e -> conductor || !hit.contains(e)).toList());
            if (next == null) return;
            double p = jumpPower > 0 ? power * jumpPower : power * Math.max(0, 1 - falloff * j);
            strike(c, d, next, p, false, lifesteal, 0);
            // Lightning Fork 2 A-A (Static Field): enemies the chain hits pay 1 AP more for reactions next turn
            if (c.caster.special("static_field") && next.active()) applyStatus(c.caster, next, StatusType.STATIC, 1, 2, 1, 0, 0);
            hit.add(next);
            last = next;
        }
    }

    private void addCombo(Cast c) {
        Fighter f = c.caster;
        if (f.level("fist") < 10) return;
        int before = f.combo;
        int extra = f.special("first_combo") && f.firstFistThisTurn ? 1 : 0;
        // Fist Lv 24 A / Lv 56 A: Sweeping Kick, and each Flurry hit, count as 2 Combo
        if (f.special("kick_combo") && c.skill.id().equals("sweeping_kick") || f.special("flurry_combo") && c.skill.id().equals("flurry")) extra++;
        f.firstFistThisTurn = false;
        f.combo = Math.min(f.resourceMax(Resource.COMBO), f.combo + 1 + extra);
        // Fist Lv 50: the 5th Combo hit in a turn knocks the target down.
        if (f.special("combo_knockdown") && before < 5 && f.combo >= 5 && c.lastHit != null && c.lastHit.active()) {
            applyStatus(f, c.lastHit, StatusType.KNOCKDOWN, 1, 0, 1, 0, 0);
        }
        if (f.combo % 3 == 0 && f.level("element_fist") >= BranchDef.HYBRID_UNLOCK && c.lastHit != null && content.inFamily(c.skill, "fist")) {
            applyElementStatus(f, f.hybridElements.get("element_fist"), c.lastHit);
        }
    }

    /** The status an element applies through element hybrids. Only Fire and Lightning are in the first set. */
    private void applyElementStatus(Fighter f, Element element, Fighter t) {
        if (element == null || !t.active()) return;
        switch (element) {
            case FIRE -> applyStatus(f, t, StatusType.BURN, 1, 0, 1, 0, statusSource(f, StatusType.BURN));
            case LIGHTNING -> applyStatus(f, t, StatusType.PARALYZE, 1, 0, 0.15, 0, 0);
            case WATER -> applyStatus(f, t, StatusType.WET, 1, 0, 1, 0, 0);
            case WOOD -> applyStatus(f, t, StatusType.ENTANGLED, 1, 0, 0.2, 0, 0);
            default -> {
            }
        }
    }

    private void gain(Cast c, Effect.Gain g) {
        if (g.ifKill() && !c.killed) return;
        if (g.ifTargetBelow() > 0 && (c.target == null || c.target.hp >= c.target.maxHp * g.ifTargetBelow())) return;
        Fighter f = c.caster;
        switch (g.resource()) {
            case INTENT -> gainIntent(f, g.amount());
            case SOULS -> f.souls = Math.min(f.resourceMax(Resource.SOULS), f.souls + g.amount());
            case COMBO -> f.combo = Math.min(f.resourceMax(Resource.COMBO), f.combo + g.amount());
            case GUARD -> f.guard = Math.min(f.resourceMax(Resource.GUARD), f.guard + g.amount());
        }
    }

    private void gainIntent(Fighter f, int amount) {
        if (f.level("sword") < 10) return;
        int extra = f.has(StatusType.SWORD_DOMAIN) ? 1 : 0;
        f.intent = Math.min(f.resourceMax(Resource.INTENT), f.intent + amount + extra);
    }

    private void changeAp(Fighter t, Effect.Ap a) {
        if (!a.nextRound()) {
            t.ap = Math.max(0, t.ap + a.amount());
            log("    " + t.name() + (a.amount() >= 0 ? " gains " : " loses ") + Math.abs(a.amount()) + " AP");
        } else if (a.amount() > 0) {
            t.pendingApGain += a.amount();
        } else {
            loseAp(t, -a.amount());
        }
    }

    private void cleanse(Fighter t, Effect.Cleanse cl) {
        if (cl.what() == Effect.CleanseKind.DOT) {
            Fighter.StatusState burn = t.statuses.get(StatusType.BURN);
            boolean trueFlame = burn != null && burn.by != null && burn.by.special("true_flame");
            boolean any = (!trueFlame && t.remove(StatusType.BURN)) | t.remove(StatusType.BLEED)
                    | t.conditions.values().removeIf(x -> x.def.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.DOT);
            if (any) log("    " + t.name() + " is cleansed of damage over time");
            return;
        }
        int left = cl.count() <= 0 ? Integer.MAX_VALUE : cl.count();
        if (left > 0 && t.pendingStun) {
            t.pendingStun = false;
            left--;
        }
        if (left > 0 && t.pendingApLoss > 0) {
            t.pendingApLoss = 0;
            left--;
        }
        if (left > 0) t.remove(StatusType.SEALED);
        if (left > 0) t.conditions.values().removeIf(x -> x.def.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.CONTROL);
        log("    " + t.name() + " shakes off control");
    }

    private void summon(Cast c, Effect.Summon su) {
        Fighter f = c.caster;
        int count = su.fromCorpses() ? corpses.size() : su.count();
        if (!su.ignoreCap()) count = Math.min(count, f.summonCap - activeSummons(f));
        if (su.fromCorpses()) corpses.clear();
        double hpBonus = 1 + f.passiveSum(Passive.Kind.SUMMON_HP);
        double damageBonus = 1 + f.passiveSum(Passive.Kind.SUMMON_DAMAGE);
        for (int i = 0; i < count; i++) {
            boolean puppet = content.inFamily(c.skill, "artifact");
            // Artifact Fork 2 A-A (War Puppets): puppets act with 3 AP
            int ap = puppet && f.special("war_puppets") ? Math.max(3, su.ap()) : su.ap();
            Fighter s = Fighter.summon(f, su.name() + " " + (f.summons.size() + 1),
                    (int) Math.round(f.maxHp * su.hp() * hpBonus), ap,
                    (int) Math.round(f.attack(AttackType.SOUL) * su.power() * damageBonus), su.rounds(), round);
            s.puppet = puppet;
            fighters.add(s);
            f.summons.add(s);
            controllers.put(s, SUMMON_AI);
        }
        log("    " + f.name() + " summons " + count + " × " + su.name());
    }

    private void detonate(Cast c, Effect.Detonate d) {
        if (d.all()) {
            for (Fighter e : enemiesOf(c.caster)) detonateOn(c, d, e);
            return;
        }
        detonateOn(c, d, c.target);
    }

    private void detonateOn(Cast c, Effect.Detonate d, Fighter t) {
        Fighter f = c.caster;
        if (t == null || !t.active()) return;
        int stacks = t.stacks(d.status());
        if (stacks == 0) {
            log("    nothing to detonate on " + t.name());
            return;
        }
        // Fire Lv 26: detonating 4+ stacks leaves 2 behind.
        if (stacks >= 4 && f.special("ignite_leave")) t.statuses.get(d.status()).stacks = 2;
        else t.remove(d.status());
        HitResult r = hit(f, t, spec(c, stacks * d.powerPerStack(), false, 0, 0));
        if (r.killed()) c.killed = true;
        // Inferno Fork 2 B (Wildfire): every detonation puts 1 Burn on every other enemy.
        if (f.special("wildfire") && d.status() == StatusType.BURN) {
            for (Fighter other : others(f, t)) applyStatus(f, other, StatusType.BURN, 1, 0, 1, 0, statusSource(f, StatusType.BURN));
        }
    }

    private void special(Cast c, Effect.Special sp) {
        Fighter f = c.caster;
        switch (sp.id()) {
            case "corpse_explosion" -> {
                // A corpse first; only without one does it sacrifice your weakest summon.
                Fighter own = f.summons().stream().min(Comparator.comparingInt(Fighter::hp)).orElse(null);
                if (!corpses.isEmpty()) {
                    log("    the corpse of " + corpses.removeFirst().name() + " explodes");
                } else if (own != null) {
                    own.defeated = true;
                    log("    " + own.name() + " explodes");
                } else {
                    return;
                }
                for (Fighter e : enemiesOf(f)) {
                    HitResult r = hit(f, e, spec(c, sp.power(), true, 0, 0));
                    if (r.killed()) c.killed = true;
                }
            }
            case "spell_blade" -> cast(f, f.skill(c.subSkill), c.target, null, false, true);
            case "merge" -> {
                // Beast Fork 2 A-A (Merge): the beast's HP is added to yours for 3 rounds (it doesn't come back out)
                Fighter beast = f.summons().stream().filter(Fighter::active).max(Comparator.comparingInt(Fighter::hp)).orElse(null);
                if (beast == null) return;
                int hp = beast.hp;
                beast.defeated = true;
                beast.hp = 0;
                f.maxHp += hp;
                f.hp += hp;
                Fighter.Mod mod = new Fighter.Mod(ModStat.MAX_HP, 0, null, 3);
                mod.hpAdded = hp;
                f.mods.add(mod);
                log("    " + f.name() + " and " + beast.name() + " become one (+" + hp + " HP for 3 rounds)");
            }
            case "whirlpool" -> {
                for (Fighter e : others(f, c.target)) {
                    if (!e.has(StatusType.WET)) continue;
                    HitResult r = hit(f, e, spec(c, sp.power(), true, 0, 0));
                    if (r.killed()) c.killed = true;
                }
            }
            default -> throw new IllegalStateException("Unknown special effect " + sp.id());
        }
    }

    // ------------------------------------------------------------------ Hits

    private HitSpec spec(Cast c, double power, boolean area, double ignoreDefense, double extraRaw) {
        return specFor(c.caster, c.skill, power, area, ignoreDefense, extraRaw);
    }

    private HitSpec specFor(Fighter f, SkillDef s, double power, boolean area, double ignoreDefense, double extraRaw) {
        double ignore = Math.min(1, ignoreDefense + f.passiveSum(Passive.Kind.IGNORE_DEFENSE, p -> family(p, s)));
        return new HitSpec(s.name(), power, attackValue(f, s), attackType(s), elementOf(f, s), melee(s), area,
                s.tags().contains(Tag.UNBLOCKABLE) || f.special("unstoppable") && content.inFamily(s, "saber"),
                s.tags().contains(Tag.SURE_HIT), s.heavy(), ignore,
                dealtBonus(f, s, area), critBonus(f, s), false, s.id(), extraRaw, s);
    }

    private HitSpec counterSpec(Fighter c, double power, String label) {
        AttackType type = c.attack(AttackType.PHYSICAL) >= c.attack(AttackType.IMPACT) ? AttackType.PHYSICAL : AttackType.IMPACT;
        double total = power * (1 + c.passiveSum(Passive.Kind.COUNTER)) * (c.patient ? 2 : 1);
        // Counters, thorns and bursts also release Vengeance.
        double stored = c.vengeance;
        c.vengeance = 0;
        return new HitSpec(label, total, c.attack(type), type, null, true, false, false, false, false, 0,
                c.bodyDamage, 0, true, label.toLowerCase(Locale.ROOT).replace("deflecting palm", "counter"), stored, null);
    }

    private HitResult hit(Fighter a, Fighter target, HitSpec s) {
        Fighter t = target;
        if (!t.active() || !a.active()) return HitResult.MISS;
        if (!s.area() && !s.noReactions() && t.has(StatusType.SOUL_LINK)) {
            Fighter link = t.summons().stream().findFirst().orElse(null);
            if (link != null) {
                t.remove(StatusType.SOUL_LINK);
                log("    " + link.name() + " takes the hit for " + t.name());
                t = link;
            }
        }
        // Ghost Fork 2 A-A (Corpse Guard): once a round, a summon takes a single-target hit meant for you
        if (!s.area() && !s.noReactions() && a.side() != t.side() && t.special("corpse_guard") && t.corpseGuardRound != round) {
            Fighter guard = t.summons().stream().filter(Fighter::active).findFirst().orElse(null);
            if (guard != null) {
                t.corpseGuardRound = round;
                log("    " + guard.name() + " throws itself in front of " + t.name());
                t = guard;
            }
        }
        if (a.side() != t.side()) {
            a.lastTarget = t;
            t.lastAttacker = a;
        }
        if (t.has(StatusType.DAMAGE_IMMUNE)) {
            log("    " + t.name() + " is immune to " + s.label());
            return HitResult.MISS;
        }
        // Illusion Lv 28 A (Dreamwalk): the Confused (Charmed) can't land a hit on you
        if (a.side() != t.side() && t.special("dreamwalk") && a.conditions.containsKey("charm")) {
            log("    " + a.name() + " swings at a dream of " + t.name());
            return HitResult.MISS;
        }
        List<com.cerouno.mythrift.games.xianxia.battle.content.ReactionDef> primed = primedReactions(a, t, s);
        boolean hadBurn = t.stacks(StatusType.BURN) > 0;
        boolean wasWet = t.has(StatusType.WET);
        boolean wasEntangled = t.has(StatusType.ENTANGLED);

        double reduction = 0;
        double guardCounter = 0;
        boolean counter = false;
        boolean blocked = false;
        String reaction = "";
        if (!s.noReactions() && t.side() != a.side()) {
            Fighter.GuardState guard = t.guards.stream()
                    .filter(g -> g.charges > 0 && (!g.def.meleeOnly() || s.melee())).findFirst().orElse(null);
            if (guard != null) {
                guard.charges--;
                reduction = guard.def.reduction();
                guardCounter = guard.def.counter();
                if (guard.def.intent() > 0) gainIntent(t, guard.def.intent());
                if (guard.def.retaliate() != null) applyStatus(t, a, guard.def.retaliate(), 1, 1, guard.def.retaliateChance(), 0, 0);
                // Shadow Fork 2 B-B (Shadow Swap): a clone took the hit, your next attack +25%
                if (guard.def == PHANTOM && t.special("shadow_swap")) t.nextSkillBonus = Math.max(t.nextSkillBonus, 0.25);
                // Shadow Lv 28 B (Mirage): a clone that takes a hit counters for 30%
                if (guard.def == PHANTOM && t.special("mirage") && a.active()) hit(t, a, counterSpec(t, 0.3, "Mirage"));
                reaction = reduction >= 1 ? " (guarded)" : String.format(Locale.ROOT, " (guarded −%.0f%%)", reduction * 100);
            } else {
                // Talisman Fork 2 B-A (Heaven Sealing Script): the Sealed can't react
                Fighter.StatusState seal = t.statuses.get(StatusType.SEALED);
                boolean silenced = seal != null && seal.by != null && seal.by.special("heaven_sealing_script");
                ReactionPlan.Reaction r = silenced ? null : chooseReaction(t, s);
                if (r == ReactionPlan.Reaction.DODGE) {
                    double chance = a.special("silent_needle") && s.skill() != null && content.inFamily(s.skill(), "hidden_weapons")
                            ? 0 : dodgeChance(a, t, s);
                    use(t, "dodge tried").uses++;
                    if (rng.chance(chance)) {
                        use(t, "dodge worked").uses++;
                        log(String.format(Locale.ROOT, "    %s dodges %s's %s (%.0f%%)", t.name(), a.name(), s.label(), chance * 100));
                        if (t.special("tailwind")) tailwind(t);
                        if (t.special("phantom")) phantom(t);
                        // Wind Fork 2 A-B (Phantom Wind): after a dodge, a counter for 60% (once a round)
                        if (t.special("phantom_wind") && t.phantomWindRound != round && a.active()) {
                            t.phantomWindRound = round;
                            hit(t, a, counterSpec(t, 0.6, "Phantom Wind"));
                        }
                        return new HitResult(0, true, false, false);
                    }
                    reaction = String.format(Locale.ROOT, " (dodge failed, %.0f%%)", chance * 100);
                } else if (r == ReactionPlan.Reaction.BLOCK) {
                    use(t, "block").uses++;
                    reduction = blockValue(t);
                    blocked = true;
                    // Shield Arts: each blow blocked is Guard for the next bash
                    if (t.level("shield") >= 1) t.guard = Math.min(t.resourceMax(Resource.GUARD), t.guard + 1);
                    // Shield Fork 2 A-B (Rampart): each block heals 3% of max HP
                    if (t.special("rampart_heal")) heal(t, (int) Math.round(t.hpUnit() * 0.03));
                    reaction = String.format(Locale.ROOT, " (blocked −%.0f%%)", reduction * 100);
                } else if (r == ReactionPlan.Reaction.COUNTER) {
                    use(t, "counter reaction").uses++;
                    counter = true;
                    reaction = " (counter)";
                }
            }
        }

        boolean crit = a.special("divine_archer") && s.skill() != null && s.skill().id().equals("aimed_shot") && t.has(StatusType.MARK)
                // Saber Fork 2 A-A (One Cut): the first saber skill each fight always crits
                || a.special("one_cut") && s.skill() != null && content.inFamily(s.skill(), "saber") && !a.onceUsed.contains("one_cut")
                // Ice Lv 28 B (Glass Edge): +10% crit against the Chilled or Frozen
                || rng.chance(critChance(a, s) + (a.special("glass_edge") && (t.conditions.containsKey("chill") || t.conditions.containsKey("frozen")) ? 0.1 : 0));
        DamageCalculator.Breakdown b = DamageCalculator.compute(a, t, s, vsBonus(a, t, s) + packBonus(a, t), crit ? critMult(a, s) : 1, fury());
        int damage = reduction >= 1 ? 0 : Math.max(1, (int) Math.round(b.total() * (1 - reduction) * finisher(a, t, s, crit)));
        // Iron Body Fork 2 B-B (Towering Mountain): while you stand, enemy area attacks deal −30% to your allies
        if (s.area() && a.side() != t.side() && damage > 0) {
            final Fighter hitOn = t;
            if (alliesOf(t).stream().anyMatch(g -> g != hitOn && !g.isSummon() && g.special("towering_mountain"))) damage = (int) Math.round(damage * 0.7);
        }
        // Bloodline Lv 28 B (Dragon Scales): in form, spell damage taken −15%
        if (s.type() == AttackType.SPELL && damage > 0 && t.special("dragon_scales") && inForm(t)) damage = (int) Math.round(damage * 0.85);
        // Artifact Lv 28 A (Puppet Link) 20%, Beast Lv 28 A (Soul Bond) 15%: part of the damage goes to a puppet or beast
        if (damage > 1 && a.side() != t.side() && (t.special("puppet_link") || t.special("soul_bond"))) {
            boolean link = t.special("puppet_link");
            Fighter share = t.summons().stream().filter(x -> x.active() && x.puppet == link).findFirst().orElse(null);
            if (share != null) {
                int part = (int) Math.round(damage * (link ? 0.2 : 0.15));
                damage -= part;
                takeDamage(a, share, part);
            }
        }
        // Soul Bond: and 15% of what the beast takes goes to you
        if (damage > 1 && t.isSummon() && !t.puppet && t.owner() != null && t.owner().active() && t.owner().special("soul_bond") && a.side() != t.side()) {
            int part = (int) Math.round(damage * 0.15);
            damage -= part;
            takeDamage(a, t.owner(), part);
        }
        // Ghost Lv 58 (Soul Shelter): a hit over 25% of max HP, a summon takes half of it
        if (damage > t.maxHp * 0.25 && t.special("soul_shelter") && a.side() != t.side()) {
            Fighter shelter = t.summons().stream().filter(Fighter::active).findFirst().orElse(null);
            if (shelter != null) {
                int half = damage / 2;
                damage -= half;
                log("    " + shelter.name() + " takes half the blow (" + half + ")");
                takeDamage(a, shelter, half);
            }
        }
        // Iron Body Lv 58: once per fight, a hit worth over 30% of max HP is halved.
        if (damage > t.maxHp * 0.3 && t.special("ten_thousand_trials") && t.onceUsed.add("ten_thousand_trials")) {
            damage = (damage + 1) / 2;
            reaction += " (halved by ten thousand trials)";
        }
        log(String.format(Locale.ROOT, "    %s → %s: %s %d%s%s [%s]", a.name(), t.name(), s.label(), damage,
                crit ? " CRIT" : "", reaction, b.explain()));
        if (t.side() != a.side()) use(a, s.source()).damage += damage;
        takeDamage(a, t, damage);
        afterHitForks(a, t, s, damage);
        // Iron Body Fork 2 A-B (Vajra Thorns): a hit you block sends back 20% of its damage
        if (blocked && damage > 0 && t.special("vajra_thorns") && a.active() && t != a) {
            int back = Math.max(1, (int) Math.round(damage * 0.2));
            log("    vajra thorns send " + back + " back to " + a.name());
            use(t, "reflect").damage += back;
            takeDamage(t, a, back);
        }

        if (!s.noReactions() && a.active() && t != a) {
            for (Fighter.ThornsState th : List.copyOf(t.thorns)) {
                if (th.def.meleeOnly() && !s.melee()) continue;
                if (th.def.power() > 0) hit(t, a, counterSpec(t, th.def.power(), "Thorns"));
                if (th.def.reflect() > 0 && damage > 0 && a.active()) {
                    int reflected = (int) Math.round(damage * th.def.reflect());
                    log("    " + t.name() + " reflects " + reflected + " to " + a.name());
                    use(t, "reflect").damage += reflected;
                    takeDamage(t, a, reflected);
                }
                if (th.def.status() != null) {
                    applyStatus(t, a, th.def.status(), th.def.stacks(), 2, th.def.chance(), 0, statusSource(t, th.def.status()));
                }
            }
        }
        // Wood Fork 1 B (Thorn): attackers take 12% of your Spell attack, Entangled attackers double.
        if (!s.noReactions() && t.side() != a.side() && t.active() && a.active() && t.special("thorn_aura")) {
            double power = 0.12 * (a.has(StatusType.ENTANGLED) ? 2 : 1);
            hit(t, a, new HitSpec("Thorns", power, t.attack(AttackType.SPELL), AttackType.SPELL, Element.WOOD, false, false,
                    false, true, false, 0, t.qiDamage, 0, true, "thorns", 0, null));
            // Thorn Fork 2 B (Iron Thorns): the thorns also send back 10% of the damage taken.
            if (t.special("iron_thorns") && damage > 0 && a.active()) {
                int reflected = (int) Math.round(damage * 0.1);
                use(t, "reflect").damage += reflected;
                takeDamage(t, a, reflected);
            }
        }
        // Wood Thorn Lv 28 (Bramble Armour): melee attackers have a 20% chance to be Entangled.
        if (s.melee() && !s.noReactions() && t.side() != a.side() && a.active() && t.special("bramble")) {
            applyStatus(t, a, StatusType.ENTANGLED, 1, 0, 0.2, 0, 0);
        }
        if (s.melee() && !s.noReactions() && t.active() && a.active()) {
            if (guardCounter > 0) hit(t, a, counterSpec(t, guardCounter, "Riposte"));
            // Staff Fork 2 B-A (Thousand Ripostes): counters, 20% Knockdown
            if ((guardCounter > 0 || counter) && t.special("thousand_ripostes") && a.active()) applyStatus(t, a, StatusType.KNOCKDOWN, 1, 0, 0.2, 0, 0);
            if (counter) {
                double power = t.has(StatusType.IRON_COUNTER) ? 1.2 : 1.0;
                // Fist Fork 2 A-B (Counter Fist): counters build Combo and count as fist skills (the Combo adds to them)
                if (t.special("counter_fist")) {
                    power *= 1 + t.passiveMax(Passive.Kind.COMBO_BONUS, p -> true, 0.10) * t.comboCarry;
                    t.comboCarry = Math.min(t.resourceMax(Resource.COMBO), t.comboCarry + 1);
                }
                hit(t, a, counterSpec(t, power, "Counter"));
                // Iron Body Lv 26: Iron Counter's counters also Weaken.
                if (t.has(StatusType.IRON_COUNTER) && t.special("iron_counter_weaken") && a.active()) {
                    applyStatus(t, a, StatusType.WEAKEN, 1, 1, 1, 0, 0);
                }
            }
            // Shield Lv 10 (Shield Bearer): your blocks also counter with a bash for 30%
            if (blocked && t.special("block_bash") && a.active()) hit(t, a, counterSpec(t, 0.3, "Shield bash"));
            if (blocked && t.has(StatusType.DEFLECT)) {
                double power = t.statuses.get(StatusType.DEFLECT).value > 0 ? t.statuses.get(StatusType.DEFLECT).value : 0.5;
                // Fist Fork 2 B-B (Iron Palm Guard): its counters hit through shields
                int shield = a.shield;
                if (t.special("palm_guard_pierce")) a.shield = 0;
                hit(t, a, counterSpec(t, power, "Deflecting Palm"));
                if (t.special("palm_guard_pierce") && a.active()) a.shield = shield;
            }
        }
        if (s.element() == Element.LIGHTNING && hadBurn && !s.noReactions() && a.active()) {
            t.remove(StatusType.BURN);
            log("    Overload on " + t.name() + "!");
            double power = a.passiveMax(Passive.Kind.OVERLOAD, p -> true, 0.5);
            for (Fighter e : enemiesOf(a)) {
                hit(a, e, new HitSpec("Overload", power, a.attack(AttackType.SPELL), AttackType.SPELL, null, false, true,
                        false, false, false, 0, 0, 0, true, "overload", 0, null));
            }
        }
        if (!s.noReactions() && wasWet && t.active() && (s.element() == Element.LIGHTNING || s.element() == Element.FIRE)) {
            t.remove(StatusType.WET);
            if (s.element() == Element.LIGHTNING) {
                log("    Shock on " + t.name() + "!");
                applyStatus(a, t, StatusType.PARALYZE, 1, 0, 1, 0, 0);
            } else {
                log("    the fire dries " + t.name());
            }
        }
        if (!s.noReactions() && wasEntangled && s.element() == Element.FIRE && t.side() != a.side()) {
            t.remove(StatusType.ENTANGLED);
            int stacks = Math.max(1, t.stacks(StatusType.BURN));
            log("    Wildfire! The vines on " + t.name() + " catch fire");
            for (Fighter other : others(a, t)) applyStatus(a, other, StatusType.BURN, stacks, 0, 1, 0, statusSource(a, StatusType.BURN));
        }
        if (damage > 0 && s.skill() != null && t.active()) forkOnHit(a, t, s, crit);
        // Spear Lv 10 (Spear Cultivator): any spear hit catches a charging enemy and breaks the charge
        if (damage > 0 && t.charging != null && t.active() && s.skill() != null && content.inFamily(s.skill(), "spear")
                && a.special("spear_interrupt")) {
            t.charging = null;
            use(a, "interrupt").uses++;
            log("    the spear catches " + t.name() + " mid-charge: the charge is broken");
            if (a.special("interceptor")) applyStatus(a, t, StatusType.KNOCKDOWN, 1, 0, 1, 0, 0);
        }
        if (!s.noReactions() && damage > 0) {
            fireHitReactions(a, t, damage, primed);
            if (t.active()) breakOnHit(t);
        }
        return new HitResult(damage, false, crit, t.defeated);
    }

    /** Lv 40 finishers: ×2 on the right hit (Archery Killing Shot, Metal Executioner, Hidden Weapons Heart Needle). */
    private double finisher(Fighter a, Fighter t, HitSpec s, boolean crit) {
        if (s.skill() == null) return 1;
        boolean low = t.hp < t.maxHp * 0.3;
        if (low && a.special("killing_shot") && s.skill().id().equals("aimed_shot")) return 2;
        if (crit && low && a.special("executioner")) return 2;
        if (crit && a.special("heart_needle") && (t.pendingApLoss > 0 || t.pendingStun)) return 2;
        if (a.stormCast && !s.area() && content.inFamily(s.skill(), "lightning")) return 2;
        // Thunder Cage: Paralyzed enemies take ×2 from it
        if (s.skill().id().equals("thunder_cage") && (t.pendingApLoss > 0 || t.pendingStun)) return 2;
        // Archery Lv 10 (Archer): your crits on Marked enemies +20%
        if (crit && a.special("marked_crits") && t.has(StatusType.MARK)) return 1.2;
        return 1;
    }

    /** Beast Fork 2 B-B (Pack Tactics): each beast hit on the target this round, +10% to the next attack on it. */
    private double packBonus(Fighter a, Fighter t) {
        if (a.side() == t.side() || a.isSummon() || t.packRound != round || t.packHits <= 0) return 0;
        double bonus = 0.1 * t.packHits;
        t.packHits = 0;
        return bonus;
    }

    /** Lv 40 fork perks after a hit's damage is taken. */
    private void afterHitForks(Fighter a, Fighter t, HitSpec s, int damage) {
        if (damage <= 0 || a.side() == t.side()) return;
        // Beast Lv 28 B (Swarm): each beast attack, 20% Bleed
        if (a.isSummon() && !a.puppet && a.owner() != null && a.owner().special("swarm") && t.active()) {
            applyStatus(a.owner(), t, StatusType.BLEED, 1, 0, 0.2, 0, statusSource(a.owner(), StatusType.BLEED));
        }
        // Ghost Fork 2 A-B (Rotting Touch): your summons' attacks Weaken for 1 round
        if (a.isSummon() && a.owner() != null && a.owner().special("rotting_touch") && t.active()) applyStatus(a.owner(), t, StatusType.WEAKEN, 1, 1, 1, 0, 0);
        if (a.isSummon() && a.owner() != null && a.owner().special("pack_tactics")) {
            if (t.packRound != round) {
                t.packRound = round;
                t.packHits = 0;
            }
            t.packHits++;
        }
        // Bloodline Fork 2 A-B (Unending Hunger): in form, hits heal 15% of the damage
        if (a.active() && a.special("unending_hunger") && inForm(a)) heal(a, (int) Math.round(damage * 0.15));
        // Formation Fork 2 B-B (Reversal Array): 20% of what a guarding array prevents goes back to the attacker
        if (s.noReactions() || !a.active()) return;
        for (Fighter.Mod m : List.copyOf(t.mods)) {
            if (m.by == null || m.stat != ModStat.DAMAGE_TAKEN || m.value >= 0 || !Fighter.GUARDING.contains(m.skill)
                    || !m.by.special("reversal_array")) continue;
            int back = (int) Math.round(damage * -m.value / (1 + m.value) * 0.2);
            if (back <= 0) return;
            log("    the array turns " + back + " back on " + a.name());
            use(m.by, "reversal array").damage += back;
            takeDamage(m.by, a, back);
            return;
        }
    }

    private ReactionPlan.Reaction chooseReaction(Fighter t, HitSpec s) {
        int extra = t.has(StatusType.STATIC) ? 1 : 0;
        List<ReactionPlan.Rule> rules = t.plan.rules();
        for (int i = 0; i < rules.size(); i++) {
            ReactionPlan.Rule rule = rules.get(i);
            if (rule.once() && t.rulesUsed.contains(i)) continue;
            boolean fits = switch (rule.when()) {
                case ANY -> true;
                case SINGLE_TARGET -> !s.area();
                case MELEE -> s.melee();
                case CHARGED -> false;
            };
            boolean allowed = switch (rule.reaction()) {
                case DODGE -> !s.area() && !s.sureHit() && !t.has(StatusType.ENTANGLED);
                case BLOCK -> !s.unblockable() && !s.sureHit();
                case COUNTER -> s.melee() && !s.sureHit();
                case INTERRUPT -> false;
            };
            if (!fits || !allowed) continue;
            // Iron Body Lv 48 (Rooted Stance): counters cost 1 AP while taunting.
            boolean cheapCounter = t.has(StatusType.IRON_COUNTER) || t.special("rooted_stance") && t.has(StatusType.TAUNT);
            int cost = (rule.reaction() == ReactionPlan.Reaction.COUNTER ? (cheapCounter ? 1 : 2) : 1) + extra;
            if (t.reactionAp < cost) continue;
            t.reactionAp -= cost;
            if (rule.once()) t.rulesUsed.add(i);
            return rule.reaction();
        }
        return null;
    }

    private void takeDamage(Fighter attacker, Fighter t, int damage) {
        if (damage <= 0 || !t.active()) return;
        t.damageTaken += damage;
        if (attacker != null && attacker.side() != t.side()) t.hurtSince = true;
        double vengeance = t.passiveSum(Passive.Kind.VENGEANCE);
        if (vengeance > 0 && attacker != null && attacker.side() != t.side()) {
            t.vengeance = Math.min(t.maxHp * 0.5, t.vengeance + damage * vengeance);
        }
        int left = damage;
        if (t.shield > 0) {
            int absorbed = Math.min(t.shield, left);
            t.shield -= absorbed;
            left -= absorbed;
            if (t.featherBurn && absorbed > 0 && attacker != null && attacker.side() != t.side() && attacker.active()) {
                applyStatus(t, attacker, StatusType.BURN, 2, 0, 1, 0, statusSource(t, StatusType.BURN));
            }
            if (t.shield == 0) t.featherBurn = false;
            // Earth Fork 2 A-B (Reflecting Stone): the attacker takes 30% of what your shield absorbed
            if (t.shieldBy != null && t.shieldBy.special("reflecting_stone") && attacker != null && attacker.side() != t.side()
                    && attacker.active() && absorbed > 0) {
                int back = Math.max(1, (int) Math.round(absorbed * 0.3));
                log("    the stone throws " + back + " back at " + attacker.name());
                use(t.shieldBy, "reflecting stone").damage += back;
                takeDamage(t.shieldBy, attacker, back);
            }
            if (t.shield == 0) {
                log("    " + t.name() + "'s shield breaks");
                // Fire Lv 24 B: a Flame Shield heals 10% of max HP when it breaks
                if (t.shieldBreak == StatusType.BURN && t.special("flame_shield_heal")) heal(t, (int) Math.round(t.hpUnit() * 0.10));
                if (t.shieldBreak != null && attacker != null && attacker != t && attacker.active()) {
                    applyStatus(t, attacker, t.shieldBreak, Math.max(1, t.shieldBreakStacks), 2, 1, 0, statusSource(t, t.shieldBreak));
                }
                double burst = t.shieldBurst;
                t.shieldBreak = null;
                t.shieldBurst = 0;
                t.shieldExpireBurst = 0;
                if (burst > 0 && attacker != null && attacker != t && attacker.active()) hit(t, attacker, counterSpec(t, burst, "Golden Bell burst"));
            }
        }
        if (t.barrier > 0 && left > 0) {
            int absorbed = Math.min(t.barrier, left);
            t.barrier -= absorbed;
            left -= absorbed;
            if (t.barrier == 0) log("    " + t.name() + "'s protective Qi breaks");
        }
        int before = t.hp;
        t.hp -= left;
        // Berserker Fork 2 A (Undying Rage): once per fight, a hit can't take you below 10%.
        int floor = (int) Math.ceil(t.maxHp * 0.10);
        if (before > floor && t.hp < floor && t.special("undying_rage") && t.onceUsed.add("undying_rage")) {
            t.hp = floor;
            log("    " + t.name() + "'s rage holds at " + floor + " HP");
        }
        // Phoenix Lv 28 (Phoenix Feather): the first drop below 30% HP gives a shield.
        if (t.hp > 0 && t.hp < t.maxHp * 0.3 && t.special("phoenix_feather") && t.onceUsed.add("phoenix_feather")) {
            int amount = (int) Math.round(t.maxHp * t.specialValue("phoenix_feather"));
            t.shield = Math.max(t.shield, amount);
            t.shieldRounds = 2;
            log("    a phoenix feather shields " + t.name() + " (" + amount + ")");
            t.featherBurn = t.special("undying_flame");
            if (t.special("phoenix_cleanse")) {
                cleanse(t, new Effect.Cleanse(Effect.CleanseKind.CONTROL, 0, Target.SELF));
                cleanse(t, new Effect.Cleanse(Effect.CleanseKind.DOT, 0, Target.SELF));
                heal(t, (int) Math.round(t.hpUnit() * 0.10));
            }
        }
        if (t.hp > 0) return;
        if (t.special("rebirth_seed") && t.onceUsed.add("rebirth_seed")) {
            t.hp = Math.max(1, (int) Math.round(t.maxHp * 0.2));
            log("    a seed of life sprouts in " + t.name() + " (" + t.hp + " HP)");
        } else if (t.has(StatusType.SURVIVE)) {
            double heal = t.statuses.get(StatusType.SURVIVE).value;
            t.remove(StatusType.SURVIVE);
            t.hp = Math.max(1, (int) Math.round(t.maxHp * heal));
            log("    " + t.name() + " refuses to fall (" + t.hp + " HP)");
        } else if (t.has(StatusType.REVIVE)) {
            double share = t.statuses.get(StatusType.REVIVE).value;
            t.remove(StatusType.REVIVE);
            t.hp = Math.max(1, (int) Math.round(t.maxHp * share));
            log("    " + t.name() + " rises again with " + t.hp + " HP");
        } else if (!savedByAlly(attacker, t, before, left)) {
            defeat(t);
            // Ghost Fork 2 B-A (Soul Eater): a kill heals you 15% of max HP and gives +1 Soul
            Fighter killer = attacker != null && attacker.isSummon() ? attacker.owner() : attacker;
            // Bloodline Lv 28 A (Bloodlust): in form, each kill makes the form last 1 round longer
            if (killer != null && killer.active() && killer.special("bloodlust") && inForm(killer)) {
                for (Fighter.Mod m : killer.mods) if (m.skill != null && FORMS.contains(m.skill)) m.rounds++;
            }
            if (killer != null && killer.active() && killer.side() != t.side() && killer.special("soul_eater")) {
                heal(killer, (int) Math.round(killer.hpUnit() * 0.15));
                killer.souls = Math.min(killer.resourceMax(Resource.SOULS), killer.souls + 1);
                log("    " + killer.name() + " eats the soul of " + t.name());
            }
        }
    }

    /** Shield Fork 2 A-A (Guardian): an ally takes the killing hit instead; Light Fork 2 B-B (Martyr's Light): you survive at 1 HP. */
    private boolean savedByAlly(Fighter attacker, Fighter t, int before, int left) {
        if (t.isSummon()) return false;
        for (Fighter g : alliesOf(t)) {
            if (g == t || g.isSummon() || !g.special("guardian") || !g.onceUsed.add("guardian")) continue;
            t.hp = before;
            log("    " + g.name() + " steps in front of the blow meant for " + t.name());
            takeDamage(attacker, g, left);
            return true;
        }
        for (Fighter g : alliesOf(t)) {
            if (g == t || g.isSummon() || !g.special("martyrs_light") || !g.onceUsed.add("martyrs_light")) continue;
            t.hp = 1;
            log("    " + g.name() + "'s light holds " + t.name() + " to this world (1 HP)");
            return true;
        }
        return false;
    }

    private void defeat(Fighter t) {
        t.defeated = true;
        t.hp = 0;
        t.charging = null;
        log("    " + t.name() + " is defeated");
        if (!t.isSummon()) {
            corpses.add(t);
            for (Fighter g : fighters) {
                if (g.active() && g.level("ghost") > 0) {
                    int gained = 1 + (int) g.passiveSum(Passive.Kind.SOULS_ON_DEATH);
                    g.souls = Math.min(g.resourceMax(Resource.SOULS), g.souls + gained);
                }
            }
        }
        deathForks(t);
        // Ghost Lv 18 (Yin Body): +1 Soul when one of your summons dies
        if (t.isSummon() && t.owner() != null && t.owner().active() && t.owner().special("yin_body")) {
            t.owner().souls = Math.min(t.owner().resourceMax(Resource.SOULS), t.owner().souls + 1);
        }
        // Inferno: a Burning enemy's stacks spread to the others when it dies.
        Fighter.StatusState burn = t.statuses.get(StatusType.BURN);
        if (burn != null && burn.by != null && burn.by.active() && burn.by.special("inferno")) {
            for (Fighter other : others(burn.by, t)) {
                if (other.side() == t.side()) applyStatus(burn.by, other, StatusType.BURN, burn.stacks, 0, 1, 0, burn.source);
            }
        }
        for (Fighter s : t.summons) {
            if (s.active()) {
                s.defeated = true;
                log("    " + s.name() + " fades with its master");
            }
        }
        checkEnd();
    }

    /** Lv 40 forks that act on a death: what spreads from it, a mark that moves on, a puppet that explodes. */
    private void deathForks(Fighter t) {
        for (Fighter.Condition c : List.copyOf(t.conditions.values())) {
            Fighter by = c.by;
            if (by == null || !by.active() || by.side() == t.side()) continue;
            String id = c.def.id();
            // Alchemy B-A (Plague), Hidden Weapons A-A (Poison Cloud), Dark A-B (Black Hole)
            boolean spreads = "poison".equals(id) && (by.special("plague") || by.special("poison_cloud"))
                    || "corrosion".equals(id) && by.special("black_hole");
            if (spreads) {
                log("    the " + c.def.name().toLowerCase(Locale.ROOT) + " in " + t.name() + " spreads to the others");
                for (Fighter o : others(by, t)) applyCondition(by, o, id, c.stacks, 0, 1);
            }
            // Illusion B-A (Heart Devourer): a Feared enemy's death, and every enemy has to resist Fear
            if ("fear".equals(id) && by.special("heart_devourer")) {
                log("    terror spreads from " + t.name());
                for (Fighter o : others(by, t)) applyCondition(by, o, "fear", 1, 0, 1);
            }
        }
        // Archery A-B (Mark of Death): the mark moves to another enemy
        Fighter.StatusState mark = t.statuses.get(StatusType.MARK);
        if (mark != null && mark.by != null && mark.by.active() && (mark.by.special("mark_of_death") || mark.by.special("mark_jumps"))) {
            Fighter next = rng.pick(others(mark.by, t));
            if (next != null) {
                log("    the mark moves to " + next.name());
                applyStatus(mark.by, next, StatusType.MARK, 1, mark.by.special("mark_of_death") ? 99 : Math.max(1, mark.rounds), 1, 0, 0);
            }
        }
        // Artifact A-B (Self-Destruct): a destroyed puppet explodes for 100% to every enemy
        Fighter owner = t.owner();
        if (t.puppet && owner != null && owner.active() && owner.special("self_destruct")) {
            log("    " + t.name() + " explodes");
            for (Fighter e : enemiesOf(owner)) {
                hit(owner, e, new HitSpec("Puppet explosion", 1.0, owner.attack(AttackType.SOUL), AttackType.SOUL, null, false, true,
                        false, true, false, 0, 0, 0, true, "self-destruct", 0, null));
            }
        }
    }

    private void heal(Fighter t, int amount) {
        if (amount <= 0 || !t.active()) return;
        double multiplier = 1 + t.healing;
        // Blood Lv 58 (Blood Never Dries): below 30% HP, healing ×1.5.
        if (t.special("blood_never_dries") && t.hp < t.maxHp * 0.3) multiplier *= 1.5;
        // Fire Lv 50 (Flame Monarch): Burning enemies heal 50% less.
        Fighter.StatusState burn = t.statuses.get(StatusType.BURN);
        if (burn != null && burn.by != null && burn.by.special("flame_monarch")) multiplier *= 0.5;
        // A fight that drags on: healing weakens 10% a round past the escalation round, to nothing at worst.
        multiplier *= Math.max(0, 1 - ESCALATION_STEP * escalation());
        int total = (int) Math.round(amount * multiplier);
        int before = t.hp;
        int overflow = Math.max(0, t.hp + total - t.maxHp);
        t.hp = Math.min(t.maxHp, t.hp + total);
        t.healed += t.hp - before;
        if (t.hp > before) log("    " + t.name() + " heals " + (t.hp - before));
        // Blood Demon Fork 2 A (Blood Sea): healing beyond max HP becomes a shield, up to 20% of max HP.
        if (overflow > 0 && t.special("blood_sea")) {
            t.shield = Math.min((int) Math.round(t.hpUnit() * 0.2), t.shield + overflow);
            t.shieldRounds = Math.max(t.shieldRounds, 2);
        }
    }

    private void giveShield(Fighter t, int amount, int rounds) {
        if (!t.active() || amount <= 0) return;
        t.shield = Math.max(t.shield, amount);
        t.shieldRounds = Math.max(t.shieldRounds, rounds);
        log("    " + t.name() + " gains a " + amount + " shield");
    }

    private void addMod(Fighter t, Effect.Modifier m) {
        addMod(t, m, null);
    }

    /**
     * A skill's modifier: the same skill's earlier one on this fighter (from any caster, a pack's Howls) is refreshed,
     * not stacked, so five wolves howling don't double each other's bites.
     */
    private void addMod(Fighter t, Effect.Modifier m, String skill) {
        addMod(t, m, skill, null);
    }

    private void addMod(Fighter t, Effect.Modifier m, String skill, Fighter by) {
        if (skill != null && m.stat() != ModStat.MAX_HP) {
            for (Fighter.Mod old : t.mods) {
                if (skill.equals(old.skill) && old.stat == m.stat() && java.util.Objects.equals(old.element, m.element())) {
                    old.rounds = Math.max(old.rounds, m.rounds());
                    if (by != null) old.by = by;
                    return;
                }
            }
            Fighter.Mod mod = new Fighter.Mod(m.stat(), m.value(), m.element(), m.rounds());
            mod.skill = skill;
            mod.by = by;
            t.mods.add(mod);
            return;
        }
        if (m.stat() == ModStat.MAX_HP) {
            int extra = (int) Math.round(t.maxHp * m.value());
            t.maxHp += extra;
            t.hp += extra;
            log("    " + t.name() + " gains " + extra + " max HP");
            if (m.rounds() > 0) {
                Fighter.Mod mod = new Fighter.Mod(m.stat(), m.value(), m.element(), m.rounds());
                mod.hpAdded = extra;
                t.mods.add(mod);
            }
            return;
        }
        t.mods.add(new Fighter.Mod(m.stat(), m.value(), m.element(), m.rounds()));
    }

    private void applyStatus(Fighter source, Fighter t, StatusType type, int stacks, int rounds, double chance,
                             double value, double sourceValue) {
        if (type == null || !t.active()) return;
        // Dark Fork 2 B-A (Total Eclipse): your Seals last 2 rounds; Archery A-B (Mark of Death): the mark lasts until death
        if (type == StatusType.SEALED && source != null && source.special("total_eclipse")) rounds = Math.max(rounds, 2);
        if (type == StatusType.MARK && source != null && source.special("mark_of_death")) rounds = 99;
        if (type.control()) {
            if (t.has(StatusType.CONTROL_IMMUNE)) {
                log("    " + t.name() + " is immune to control");
                return;
            }
            double base = chance >= 1 ? 1 : chance + source.passiveSum(Passive.Kind.CHANCE, p -> p.status() == type);
            double p = Math.min(1, base) * (1 - t.resist(type)) * Math.pow(0.7, t.controlCount.getOrDefault(type, 0));
            if (!rng.chance(p)) return;
            t.controlCount.merge(type, 1, Integer::sum);
            switch (type) {
                case PARALYZE -> {
                    if (loseAp(t, 2)) log("    " + t.name() + " is paralyzed (−2 AP next turn)");
                }
                case KNOCKDOWN -> {
                    if (loseAp(t, 1)) {
                        log("    " + t.name() + " is knocked down (−1 AP next turn)");
                        // Spear Fork 2 B-A (Reap): your Knockdowns also Armour Break for 2 rounds
                        if (source.special("reap")) applyStatus(source, t, StatusType.ARMOR_BREAK, 1, 2, 1, 0, 0);
                        // Staff Lv 28 A (Flowing Staff): each Knockdown, +10% dodge until your next turn (max +30%)
                        if (source.special("flowing_staff")) {
                            long flowing = source.mods.stream().filter(m -> m.skill != null && m.skill.startsWith("flowing_staff")).count();
                            if (flowing < 3) addMod(source, new Effect.Modifier(ModStat.DODGE, 0.1, 1, Target.SELF, null), "flowing_staff_" + flowing);
                        }
                    }
                }
                case SLOW -> {
                    // Water Fork 2 Tide B (Riptide): Slow takes 2 AP.
                    int amount = source.special("riptide") ? 2 : 1;
                    if (loseAp(t, amount)) log("    " + t.name() + " is slowed (−" + amount + " AP next turn)");
                }
                case STUN -> {
                    stun(t);
                    // Earth Fork 2 B-A (Fault Line): your Stuns also Armour Break for 2 rounds
                    if (t.pendingStun && source.special("fault_line")) applyStatus(source, t, StatusType.ARMOR_BREAK, 1, 2, 1, 0, 0);
                }
                default -> {
                    t.addStatus(type, 1, Math.max(1, t.special("vajra_body") ? rounds - 1 : rounds), 0, 0);
                    log("    " + t.name() + " is " + type.name().toLowerCase(Locale.ROOT));
                    // Talisman Fork 2 B-B (Bind the Body): the Sealed are also Slowed
                    if (type == StatusType.SEALED && source.special("bind_the_body") && loseAp(t, 1)) log("    the seal binds the body too (−1 AP next turn)");
                }
            }
            return;
        }
        if (chance < 1 && !rng.chance(chance * (1 - t.resist(type)))) return;
        int max = type.dot() ? source.maxStacks(type) : type.maxStacks();
        t.addStatus(type, stacks, rounds > 0 ? rounds : type.defaultRounds(), value, sourceValue, source, max);
        if (type == StatusType.WET || type == StatusType.ENTANGLED) log("    " + t.name() + " is " + type.name().toLowerCase(Locale.ROOT));
        if (type.dot()) log("    " + t.name() + " has " + t.stacks(type) + " " + type.name().toLowerCase(Locale.ROOT));
        afterStatus(source, t, type.name());
    }

    // ---- Statuses as data (statuses.json) and reactions (reactions.json) ----

    /** How deep reactions have chained: a reaction's status can set off another, but not forever. */
    private int reactionDepth;

    /** Puts a data status on: control is resisted and weaker each time; stacks add up to its most; rounds refresh. */
    void applyCondition(Fighter source, Fighter t, String id, int stacks, int rounds, double chance) {
        com.cerouno.mythrift.games.xianxia.battle.content.StatusDef def = content.condition(id);
        if (def == null || !t.active()) return;
        // Passives naming a data status (special = its id): more chance to land, more stacks
        if (source != null && chance < 1) chance += source.passiveSum(Passive.Kind.CHANCE, p -> id.equals(p.special()));
        int max = source == null ? def.maxStacks()
                : Math.max(def.maxStacks(), (int) source.passiveMax(Passive.Kind.MAX_STACKS, p -> id.equals(p.special()), def.maxStacks()));
        boolean control = def.kind() == com.cerouno.mythrift.games.xianxia.battle.content.StatusDef.Kind.CONTROL;
        if (control) {
            if (t.has(StatusType.CONTROL_IMMUNE)) {
                log("    " + t.name() + " is immune to control");
                return;
            }
            // RESIST passives naming the status (Iron Body Lv 38, Iron Will: Fear 60%)
            double named = t.passiveSum(Passive.Kind.RESIST, p -> id.equals(p.special()));
            double resist = Math.min(0.75, Math.max(0, t.controlResist + named - (t.has(StatusType.WET) ? 0.2 : 0)));
            double p = Math.min(1, chance) * (1 - resist) * Math.pow(0.7, t.conditionCount.getOrDefault(id, 0));
            if (!rng.chance(p)) return;
            t.conditionCount.merge(id, 1, Integer::sum);
        } else if (chance < 1 && !rng.chance(chance)) {
            return;
        }
        Fighter.Condition now = t.conditions.get(id);
        int turns = rounds > 0 ? rounds : def.rounds();
        // Dark Fork A (Abyss): your Corrosion lasts twice as long
        if (source != null && "corrosion".equals(id) && source.special("abyss")) turns *= 2;
        // Iron Body Fork 1 A (Vajra Body): control on you lasts 1 turn less
        if (control && t.special("vajra_body")) turns = Math.max(1, turns - 1);
        // Illusion Fork 2 A-A (Endless Dream): Sleep holds one more turn, unless it's hit
        if (source != null && "sleep".equals(id) && source.special("endless_dream")) turns += 1;
        if (now == null) {
            now = new Fighter.Condition(def, Math.min(max, stacks), turns, source);
            t.conditions.put(id, now);
        } else {
            now.stacks = Math.min(max, now.stacks + stacks);
            now.rounds = Math.max(now.rounds, turns);
        }
        log("    " + t.name() + (def.maxStacks() > 1 ? " has " + now.stacks + " " + def.name().toLowerCase(Locale.ROOT)
                : " gains " + def.name().toLowerCase(Locale.ROOT)));
        if (def.apLoss() > 0 && loseAp(t, def.apLoss())) log("    (−" + def.apLoss() + " AP next turn)");
        // Ice Fork 2 A-A (Eternal Winter): Frozen takes 1 AP more
        if ("frozen".equals(id) && source != null && source.special("eternal_winter") && loseAp(t, 1)) log("    the cold goes deeper (−1 AP more)");
        if (def.hpOnApply() != null) setHpShare(t, def.hpOnApply());
        // Illusion Fork 2 B-B (Inner Demon): the charmed turn on an ally at once, +50%
        if ("charm".equals(id) && source != null && source.special("inner_demon") && t.active()) {
            Fighter victim = rng.pick(alliesOf(t).stream().filter(x -> x != t).toList());
            if (victim != null) {
                HitSpec b = basicSpec(t);
                log("    " + t.name() + " turns on " + victim.name());
                hit(t, victim, new HitSpec("Charmed strike", b.power() * 1.5, b.attackValue(), b.type(), b.element(), b.melee(), false,
                        false, true, false, b.ignoreDefense(), b.dealtBonus(), 0, true, "inner demon", 0, null));
            }
        }
        afterStatus(source, t, id);
    }

    /** HP falls to a share of max HP (0: to 1 HP), never rises. */
    private void setHpShare(Fighter t, double share) {
        int to = Math.max(1, (int) Math.round(t.maxHp * share));
        if (t.hp > to) {
            t.hp = to;
            log("    " + t.name() + "'s HP falls to " + to);
        }
    }

    /** At the start of the carrier's turn: damage and healing over time, and a turn lost to sleep. */
    private void tickConditions(Fighter f) {
        for (Fighter.Condition c : List.copyOf(f.conditions.values())) {
            if (!f.active()) return;
            var tick = c.def.tick();
            // Illusion Fork B (Heart Demon): the feared lose 3% of max HP at the start of their turns
            if ("fear".equals(c.def.id()) && c.by != null && c.by != f && c.by.special("heart_demon")) {
                int dread = Math.max(1, (int) Math.round(f.hpUnit() * 0.03));
                log("  dread gnaws at " + f.name() + " (" + dread + ")");
                use(c.by, "heart demon").damage += dread;
                takeDamage(c.by, f, dread);
                if (!f.active()) return;
            }
            if (tick != null && tick.damage() > 0) {
                // Alchemy Fork B (Poison Master): your Poison ticks +25%
                double strength = "poison".equals(c.def.id()) && c.by != null && c.by.special("poison_master") ? 1.25 : 1;
                // Hidden Weapons Lv 28 A (Venom Coating): Poison on your targets +25%
                if ("poison".equals(c.def.id()) && c.by != null && c.by.special("venom_coating")) strength *= 1.25;
                // Alchemy Lv 10 (Alchemist): your Poison +10%
                if ("poison".equals(c.def.id()) && c.by != null && c.by.special("alchemist")) strength *= 1.1;
                // Hidden Weapons Fork 2 A-B (Toxic Overload): at max Poison, the ticks ×2
                if ("poison".equals(c.def.id()) && c.by != null && c.by.special("toxic_overload")
                        && c.stacks >= Math.max(c.def.maxStacks(), (int) c.by.passiveMax(Passive.Kind.MAX_STACKS, p -> "poison".equals(p.special()), c.def.maxStacks()))) {
                    strength *= 2;
                }
                int damage = Math.max(1, (int) Math.round(f.hpUnit() * tick.damage() * c.stacks * strength));
                log(String.format(Locale.ROOT, "  %s takes %d %s damage (%d stacks)", f.name(), damage, c.def.name().toLowerCase(Locale.ROOT), c.stacks));
                if (c.by != null && c.by != f) use(c.by, c.def.name().toLowerCase(Locale.ROOT)).damage += damage;
                takeDamage(c.by, f, damage);
            }
            if (tick != null && tick.heal() > 0 && f.active()) heal(f, (int) Math.round(f.hpUnit() * tick.heal() * c.stacks));
            // Dark Lv 28 A (Rot): the Corroded lose 1% of max HP a stack at the start of their turns
            if ("corrosion".equals(c.def.id()) && c.by != null && c.by != f && c.by.special("rot") && f.active()) {
                int rot = Math.max(1, (int) Math.round(f.hpUnit() * 0.01 * c.stacks));
                log("  " + f.name() + " rots (" + rot + ")");
                use(c.by, "rot").damage += rot;
                takeDamage(c.by, f, rot);
            }
            if (c.def.skipTurn() && f.active() && !f.has(StatusType.CONTROL_IMMUNE)) {
                f.pendingStun = true;
                log("  " + f.name() + " is lost in " + c.def.name().toLowerCase(Locale.ROOT));
            }
        }
    }

    private void countDownConditions(Fighter f) {
        List<Fighter> permafrost = new ArrayList<>();
        for (var it = f.conditions.entrySet().iterator(); it.hasNext(); ) {
            Fighter.Condition c = it.next().getValue();
            // Alchemy Lv 28 B (Lingering Toxins): your Poison doesn't decay
            if ("poison".equals(c.def.id()) && c.by != null && c.by.special("lingering_toxins")) continue;
            if (--c.rounds > 0) continue;
            it.remove();
            log("    " + f.name() + "'s " + c.def.name().toLowerCase(Locale.ROOT) + " ends");
            if (c.def.hpOnEnd() != null) setHpShare(f, c.def.hpOnEnd());
            // Ice Lv 28 A (Permafrost): when Frozen ends, the target keeps 1 Chill
            if ("frozen".equals(c.def.id()) && c.by != null && c.by.special("permafrost")) permafrost.add(c.by);
        }
        for (Fighter by : permafrost) applyCondition(by, f, "chill", 1, 0, 1);
    }

    /** Damage wakes a sleeper (statuses that end when hit). */
    private void breakOnHit(Fighter t) {
        t.conditions.entrySet().removeIf(e -> {
            if (!e.getValue().def.breakOnHit()) return false;
            log("    the blow ends " + t.name() + "'s " + e.getValue().def.name().toLowerCase(Locale.ROOT));
            return true;
        });
    }

    /** The HIT reactions this hit can set off, judged by what the target carries before it lands. */
    private List<com.cerouno.mythrift.games.xianxia.battle.content.ReactionDef> primedReactions(Fighter a, Fighter t, HitSpec s) {
        List<com.cerouno.mythrift.games.xianxia.battle.content.ReactionDef> out = new ArrayList<>();
        if (s.noReactions()) return out;
        for (var r : content.reactions()) {
            if (r.on() != com.cerouno.mythrift.games.xianxia.battle.content.ReactionDef.Trigger.HIT) continue;
            if (r.element() != null && r.element() != s.element()) continue;
            if (r.attack() != null && r.attack() != s.type()) continue;
            if (r.special() != null && !a.special(r.special())) continue;
            if (t.hasNamed(r.has())) out.add(r);
        }
        return out;
    }

    private void fireHitReactions(Fighter a, Fighter t, int damage, List<com.cerouno.mythrift.games.xianxia.battle.content.ReactionDef> primed) {
        for (var r : primed) {
            if (!t.active() || !t.hasNamed(r.has())) continue;
            react(a, t, r, damage);
        }
    }

    /** After a status lands: the APPLY reactions it sets off, and the STACKS ones it completes. */
    private void afterStatus(Fighter source, Fighter t, String applied) {
        if (reactionDepth > 2 || !t.active()) return;
        for (var r : content.reactions()) {
            boolean fires = switch (r.on()) {
                case APPLY -> applied.equals(r.applied()) && !applied.equals(r.has()) && t.hasNamed(r.has());
                case STACKS -> applied.equals(r.has()) && t.stacksNamed(r.has()) >= Math.max(1, r.stacks());
                case HIT -> false;
            };
            if (fires && r.special() != null && (source == null || !source.special(r.special()))) fires = false;
            if (fires) react(source, t, r, 0);
            if (!t.active()) return;
        }
    }

    private void react(Fighter a, Fighter t, com.cerouno.mythrift.games.xianxia.battle.content.ReactionDef r, int hitDamage) {
        reactionDepth++;
        try {
            log("    " + (r.text() == null ? r.name() + " on " + t.name() : r.text().replace("{target}", t.name())));
            if (r.consume()) {
                t.conditions.remove(r.has());
                try {
                    t.remove(StatusType.valueOf(r.has()));
                } catch (IllegalArgumentException ignored) {
                    // a data status, already removed
                }
            }
            int extra = (int) Math.round(hitDamage * r.hitDamage() + t.hpUnit() * r.maxHpDamage());
            // Ice Lv 24 B: Shatter ×2 → ×2.5
            if (a != null && "Shatter".equals(r.name()) && a.special("shatter_plus")) extra = (int) Math.round(extra * 1.5);
            if (extra > 0 && t.active()) {
                if (a != null && a != t) use(a, r.name().toLowerCase(Locale.ROOT)).damage += extra;
                log("    " + t.name() + " takes " + extra + " more");
                takeDamage(a, t, extra);
            }
            if (a != null && "Shatter".equals(r.name())) shatterForks(a, t, hitDamage + Math.max(0, extra));
            if (r.apply() != null && a != null) {
                List<Fighter> on = new ArrayList<>();
                if (t.active()) on.add(t);
                if (r.spread()) on.addAll(others(a, t));
                for (Fighter x : on) applyNamed(a, x, r.apply(), Math.max(1, r.applyStacks()), r.applyRounds());
            }
        } finally {
            reactionDepth--;
        }
    }

    /** Ice Fork 2 B-A (Splinters): a Shatter also deals 50% to every other enemy; B-B (Cold Snap): once a turn, +1 AP. */
    private void shatterForks(Fighter a, Fighter t, int dealt) {
        if (a.special("splinters") && dealt > 0) {
            int splinter = Math.max(1, (int) Math.round(dealt * 0.5));
            log("    splinters of ice fly (" + splinter + " to each)");
            for (Fighter o : others(a, t)) {
                use(a, "splinters").damage += splinter;
                takeDamage(a, o, splinter);
            }
        }
        if (a.special("cold_snap") && a.coldSnapTurn != a.turns) {
            a.coldSnapTurn = a.turns;
            a.ap += 1;
            log("    the cold snaps back into " + a.name() + " (+1 AP)");
        }
    }

    /** Puts on a status by name: a data status, or an engine one. */
    private void applyNamed(Fighter source, Fighter t, String name, int stacks, int rounds) {
        if (content.condition(name) != null) {
            applyCondition(source, t, name, stacks, rounds, 1);
            return;
        }
        StatusType type = StatusType.valueOf(name);
        applyStatus(source, t, type, stacks, rounds, 1, 0, statusSource(source, type));
    }

    private boolean loseAp(Fighter t, int amount) {
        if (t.has(StatusType.AP_LOSS_IMMUNE) || t.has(StatusType.CONTROL_IMMUNE)) return false;
        double resist = t.apLossResist();
        if (resist > 0 && rng.chance(resist)) {
            log("    " + t.name() + " stands firm");
            return false;
        }
        t.pendingApLoss += amount;
        return true;
    }

    private void stun(Fighter t) {
        if (t.has(StatusType.STUN_IMMUNE) || t.has(StatusType.AP_LOSS_IMMUNE)) {
            log("    " + t.name() + " resists the stun");
            return;
        }
        t.pendingStun = true;
        log("    " + t.name() + " will be stunned");
        if (t.charging != null) {
            log("    " + t.name() + "'s charge is broken");
            t.charging = null;
        }
    }

    // --------------------------------------------------------------- Numbers

    /**
     * Dodge: your Agility share against the attacker's, and the attacker's Divine Sense share against yours (accuracy).
     * Shares, not raw stats, so a stat a build never raised doesn't make every hit miss or land.
     */
    private double dodgeChance(Fighter a, Fighter t, HitSpec s) {
        return clamp(0.5 + 0.6 * (t.agilityShare - a.agilityShare) - 0.3 * (a.senseShare - t.senseShare)
                - (s.heavy() ? 0.15 : 0) + t.modSum(ModStat.DODGE) + t.passiveSum(Passive.Kind.DODGE)
                // Sound Lv 10 (Musician): +5% dodge while you play a song
                + (t.special("musician") && t.mods.stream().anyMatch(m -> m.skill != null && m.skill.startsWith("song_")) ? 0.05 : 0)
                // Wind Fork 2 B-B (Howling Winds): the Slowed dodge 10% less
                - (t.pendingApLoss > 0 && a.special("howling_winds") ? 0.1 : 0), 0.2, 0.85);
    }

    private double blockValue(Fighter t) {
        // Shield Lv 28 A (Last Stand): below 30% HP, +20% block
        double lastStand = t.special("last_stand") && t.hp < t.maxHp * 0.3 ? 0.2 : 0;
        return Math.min(0.8, t.block + t.modSum(ModStat.BLOCK) + lastStand);
    }

    private double critChance(Fighter a, HitSpec s) {
        return clamp(a.crit, 0, 0.40) + s.critBonus();
    }

    private double critMult(Fighter a, HitSpec s) {
        return a.passiveMax(Passive.Kind.CRIT_MULT, p -> s.skill() != null && family(p, s.skill()), DamageCalculator.CRIT);
    }

    /** Damage bonus against this target from the attacker's passives (+10% against Burning targets…). */
    private double vsBonus(Fighter a, Fighter t, HitSpec s) {
        if (s.skill() == null) return 0;
        double total = 0;
        for (Passive p : a.passives) {
            if (p.kind() != Passive.Kind.DAMAGE_VS || p.status() == null || !family(p, s.skill())) continue;
            // Paralyze and Knockdown aren't kept: they're AP lost on the target's next turn, so "on the ground" is that
            boolean has = p.status() == StatusType.PARALYZE || p.status() == StatusType.KNOCKDOWN || p.status() == StatusType.SLOW
                    ? t.pendingApLoss > 0 || t.pendingStun : p.status() == StatusType.STUN ? t.pendingStun : t.has(p.status());
            if (has) total += p.value();
        }
        // Illusion Lv 28 B (Madness): the Feared take +20% soul damage
        if (a.special("madness") && s.type() == AttackType.SOUL && t.conditions.containsKey("fear")) total += 0.2;
        // Saber / Shadow Lv 28 A (Executioner's Edge, Assassin's Mark): +20% against enemies below 50% HP
        if (a.special("executioners_edge") && t.hp < t.maxHp * 0.5) total += 0.2;
        // Sound Lv 28 B (Dirge): while a Dirge singer's song plays, enemies take +10% from them and their allies
        if (alliesOf(a).stream().anyMatch(g -> g.special("dirge") && g.mods.stream().anyMatch(m -> m.skill != null && m.skill.startsWith("song_")))) total += 0.1;
        // Light Lv 10 (Light Cultivator): light skills +20% against ghosts, the undead and summons
        if (a.special("light_vs_dead") && content.inFamily(s.skill(), "light") && (t.undead() || t.isSummon() || t.level("ghost") > 0)) total += 0.2;
        // DAMAGE_VS on a data status: its id in special (Ice: Chill, Frozen)
        for (Passive p : a.passives) {
            if (p.kind() == Passive.Kind.DAMAGE_VS && p.status() == null && p.special() != null && family(p, s.skill())
                    && t.conditions.containsKey(p.special())) total += p.value();
        }
        for (Passive p : a.passives) {
            if (p.kind() != Passive.Kind.DAMAGE_VS_CONTROLLED || !family(p, s.skill())) continue;
            if (p.special() != null && !p.special().equals(s.skill().id())) continue;
            if (t.mindHeld()) total += p.value();
        }
        return total;
    }

    private double dealtBonus(Fighter f, SkillDef s, boolean area) {
        double bonus = bloodBonus(f);
        if (content.inFamily(s, "sword") && f.level("sword") >= 10) {
            bonus += 0.10;
            if (f.level("sword") >= BranchDef.FORK_1) bonus += "A".equals(f.fork("sword")) ? 0.20 : "B".equals(f.fork("sword")) ? 0.10 : 0;
        }
        if (content.inFamily(s, "fist")) bonus += f.passiveMax(Passive.Kind.COMBO_BONUS, p -> true, 0.10) * f.combo;
        // Staff Fork A (Dancing Staff): each staff skill already used this turn, +10% (max +30%)
        // Staff Fork 2 A-A (Endless Dance): max +50%
        if (f.special("dancing_staff") && content.inFamily(s, "staff")) bonus += 0.10 * Math.min(f.special("endless_dance") ? 5 : 3, f.staffChain);
        bonus += f.castBonus;
        // Archery Lv 28 A (Steady Aim): +20% if you took no damage since your last turn
        if (f.special("steady_aim") && !f.hurtSince) bonus += 0.2;
        // Bloodline Fork 2 A-A (Pack Alpha): an ally in form, your damage +10%
        for (Fighter g : alliesOf(f)) {
            if (g != f && g.special("pack_alpha") && inForm(g)) {
                bonus += 0.10;
                break;
            }
        }
        boolean single = !area && s.effects().stream().anyMatch(e -> e instanceof Effect.Damage d && d.target() == Target.TARGET && d.chain() == null);
        for (Passive p : f.passives) {
            if (p.kind() != Passive.Kind.DAMAGE || !family(p, s)) continue;
            if (p.area() && !area || p.single() && !single) continue;
            bonus += p.value();
        }
        BranchDef b = content.branch(s.branch());
        String side = b.kind() == BranchDef.Kind.HYBRID ? null : content.side(b.id());
        if (Realms.QI.equals(side)) bonus += f.qiDamage;
        else if (Realms.BODY.equals(side)) bonus += f.bodyDamage;
        else if (b.kind() == BranchDef.Kind.HYBRID) bonus += Math.min(f.qiDamage, f.bodyDamage > 0 ? f.bodyDamage : f.qiDamage);
        // Blood Lv 38 (Blood Debt): +5% per 20% of max HP paid this fight, up to +25%.
        if (f.special("blood_debt") && f.maxHp > 0) bonus += Math.min(0.25, 0.05 * Math.floor(f.hpPaidTotal / (f.maxHp * 0.2)));
        // Soul Weaver Fork 2 B (Nightmare Chorus): +5% soul damage per Soul held.
        if (f.special("nightmare_chorus") && content.inFamily(s, "ghost")) bonus += 0.05 * f.souls;
        return bonus;
    }

    /** Blood Refining perk: +1% damage per 2% HP missing (Berserker: per 1%). */
    private static double bloodBonus(Fighter f) {
        if (f.level("blood") < 10 || f.maxHp <= 0) return 0;
        double factor = f.passiveMax(Passive.Kind.HP_MISSING_BONUS, p -> true, 0.5);
        return (1 - (double) f.hp / f.maxHp) * factor;
    }

    private double critBonus(Fighter f, SkillDef s) {
        return f.passiveSum(Passive.Kind.CRIT, p -> family(p, s));
    }

    /** Whether a passive limited to a branch covers this skill. */
    private boolean family(Passive p, SkillDef s) {
        return p.branch() == null || content.inFamily(s, p.branch());
    }

    private int qiCost(Fighter f, SkillDef s) {
        double multiplier = f.qiCost * (1 + f.passiveSum(Passive.Kind.QI_COST, p -> family(p, s)));
        return (int) Math.ceil(f.maxQi * s.qi() * Math.max(0, multiplier));
    }

    private int hpCost(Fighter f, SkillDef s, boolean payHp) {
        if (f.has(StatusType.HP_FREE) && content.inFamily(s, "blood")) return 0;
        // Berserker Fork 2 B (Frenzied Tempo): below 50% HP, Blood Rush costs no HP.
        if (s.id().equals("blood_rush") && f.special("frenzied_tempo") && f.hp < f.maxHp * 0.5) return 0;
        double multiplier = 1 + f.passiveSum(Passive.Kind.HP_COST);
        return (int) Math.ceil(f.maxHp * (s.hp() + (payHp ? s.qi() : 0)) * Math.max(0, multiplier));
    }

    /** AP a skill costs this fighter now, after discounts (never below 1 for a skill that costs AP, unless prepared). */
    public int apCost(Fighter f, SkillDef s) {
        if (s.apAll()) return Math.max(s.ap(), f.ap);
        if (s.ap() <= 0) return 0;
        if (f.discounts.stream().anyMatch(d -> d.free && d.uses > 0 && content.inFamily(s, d.branch))) return 0;
        int discount = f.discounts.stream().filter(d -> d.uses > 0 && content.inFamily(s, d.branch)).mapToInt(d -> d.amount).max().orElse(0);
        return Math.max(1, s.ap() - discount);
    }

    private void useDiscount(Fighter f, SkillDef s) {
        // A prepared (free) one is spent first: it's what made the skill cost nothing
        Fighter.DiscountState prepared = f.discounts.stream().filter(d -> d.free && d.uses > 0 && content.inFamily(s, d.branch))
                .findFirst().orElse(null);
        if (prepared != null) {
            prepared.uses--;
            return;
        }
        f.discounts.stream().filter(d -> d.uses > 0 && content.inFamily(s, d.branch))
                .max(Comparator.comparingInt(d -> d.amount))
                .ifPresent(d -> {
                    if (d.uses != Integer.MAX_VALUE) d.uses--;
                });
    }

    private double attackValue(Fighter f, SkillDef s) {
        BranchDef b = content.branch(s.branch());
        if (b.kind() == BranchDef.Kind.ROOT) return f.attack(f.bestAttack());
        if (b.kind() != BranchDef.Kind.HYBRID) return f.attack(b.attack());
        return b.parts().stream().mapToInt(p -> f.attack(content.partAttack(p))).average().orElse(0);
    }

    private AttackType attackType(SkillDef s) {
        BranchDef b = content.branch(s.branch());
        if (b.kind() == BranchDef.Kind.ROOT) return AttackType.IMPACT;
        return b.kind() == BranchDef.Kind.HYBRID ? content.partAttack(b.parts().getFirst()) : b.attack();
    }

    /** A skill's element as this fighter uses it (a hybrid branch's current element), or null when neutral. */
    public Element skillElement(Fighter f, SkillDef s) {
        return elementOf(f, s);
    }

    private Element elementOf(Fighter f, SkillDef s) {
        BranchDef b = content.branch(s.branch());
        if (b.element() != null) return b.element();
        return b.parts().contains(BranchDef.ANY_ELEMENT) ? f.hybridElements.get(b.id()) : null;
    }

    /** Whether a skill is melee: by tag, otherwise Physical, Sword Qi and Impact skills are melee. */
    public boolean melee(SkillDef s) {
        if (s.tags().contains(Tag.RANGED)) return false;
        if (s.tags().contains(Tag.MELEE)) return true;
        return attackType(s).usesPhysicalDefense();
    }

    private static boolean basicMelee(Fighter f) {
        return f.isSummon() || basicType(f).usesPhysicalDefense();
    }

    private static int resource(Fighter f, Resource r) {
        return switch (r) {
            case INTENT -> f.intent;
            case SOULS -> f.souls;
            case COMBO -> f.combo;
            case GUARD -> f.guard;
        };
    }

    private static void setResource(Fighter f, Resource r, int value) {
        switch (r) {
            case INTENT -> f.intent = value;
            case SOULS -> f.souls = value;
            case COMBO -> f.combo = value;
            case GUARD -> f.guard = value;
        }
    }

    private static double statusSource(Fighter f, StatusType type) {
        return switch (type) {
            case BURN -> f.attack(AttackType.SPELL);
            case BLEED -> f.attack(AttackType.PHYSICAL);
            default -> 0;
        };
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    // --------------------------------------------------------------- Queries

    public int round() {
        return round;
    }

    public Outcome outcome() {
        return outcome;
    }

    public List<String> log() {
        return List.copyOf(log);
    }

    public Content content() {
        return content;
    }

    public List<Fighter> fighters() {
        return List.copyOf(fighters);
    }

    public int corpses() {
        return corpses.size();
    }

    public List<Fighter> enemiesOf(Fighter f) {
        return fighters.stream().filter(e -> e.active() && e.side() != f.side()).toList();
    }

    public List<Fighter> alliesOf(Fighter f) {
        return fighters.stream().filter(e -> e.active() && e.side() == f.side()).toList();
    }

    /** Enemies a single-target attack can be aimed at, following Taunt and Untargetable. */
    public List<Fighter> targetable(Fighter f, boolean melee) {
        List<Fighter> reachable = enemiesOf(f).stream()
                .filter(e -> !e.has(StatusType.UNTARGETABLE) && !(melee && e.has(StatusType.UNTARGETABLE_MELEE)))
                .toList();
        List<Fighter> taunters = reachable.stream().filter(e -> e.has(StatusType.TAUNT)).toList();
        return taunters.isEmpty() ? reachable : taunters;
    }

    private List<Fighter> taunters(Fighter f) {
        return enemiesOf(f).stream().filter(e -> e.has(StatusType.TAUNT) && !e.has(StatusType.UNTARGETABLE)).toList();
    }

    private List<Fighter> others(Fighter f, Fighter exclude) {
        return enemiesOf(f).stream().filter(e -> e != exclude && !e.has(StatusType.UNTARGETABLE)).toList();
    }

    private int activeSummons(Fighter f) {
        return (int) f.summons.stream().filter(Fighter::active).count();
    }

    private static List<Fighter> single(Fighter f) {
        return f == null ? List.of() : List.of(f);
    }

    private String resources(Fighter f) {
        StringBuilder sb = new StringBuilder();
        if (f.intent > 0) sb.append(", ").append(f.intent).append(" Intent");
        if (f.souls > 0) sb.append(", ").append(f.souls).append(" Souls");
        if (f.combo > 0) sb.append(", ").append(f.combo).append(" Combo");
        if (f.guard > 0) sb.append(", ").append(f.guard).append(" Guard");
        if (f.shield > 0) sb.append(", ").append(f.shield).append(" shield");
        if (f.barrier > 0) sb.append(", ").append(f.barrier).append(" protective Qi");
        return sb.toString();
    }

    private String names(Fighter.Side side) {
        return String.join(", ", fighters.stream().filter(f -> f.side() == side).map(Fighter::name).toList());
    }

    private void log(String line) {
        if (options.log()) log.add(line);
    }

    /** Usage record; a summon's actions count for its owner, under {@code summons}. */
    private SkillUse use(Fighter f, String key) {
        Fighter owner = f.isSummon() ? f.owner() : f;
        String k = f.isSummon() ? "summons" : key;
        return usage.computeIfAbsent(owner, x -> new HashMap<>()).computeIfAbsent(k, x -> new SkillUse());
    }

    // ------------------------------------------------------------- Estimates

    /**
     * Expected damage of a skill right now, for AIs: every damage effect against the chosen target (or every enemy
     * for area effects), including chains, splash and expected crits, before reactions.
     */
    public double estimate(Fighter f, SkillDef s, Fighter target) {
        double total = 0;
        boolean melee = melee(s);
        List<Fighter> reachable = targetable(f, melee);
        Fighter main = target != null && target.active() ? target : reachable.isEmpty() ? null : reachable.getFirst();
        for (Effect e : s.effects()) {
            switch (e) {
                case Effect.Damage d -> {
                    double power = d.power();
                    if (d.bonus() != null) {
                        int amount = d.bonus().resource() == Resource.COMBO ? f.combo
                                : s.spend() != null && s.spend().all() ? resource(f, s.spend().resource())
                                : s.spend() != null ? s.spend().amount() : 0;
                        power += d.bonus().powerPer() * amount;
                    }
                    if (d.missingHpBonus() > 0 && f.maxHp > 0) power += d.missingHpBonus() * (1 - (double) f.hp / f.maxHp);
                    if (s.spendsAllIntent() && content.inFamily(s, "sword") && f.level("sword") >= BranchDef.FORK_1
                            && "A".equals(f.fork("sword")) && f.intent >= f.resourceMax(Resource.INTENT)) power *= 1.5;
                    List<Fighter> hitList = d.target() == Target.ALL_ENEMIES ? enemiesOf(f)
                            : d.target() == Target.TARGET ? single(main) : reachable;
                    if (hitList.isEmpty()) continue;
                    double perHit = 0;
                    for (Fighter t : hitList) {
                        perHit += expected(f, t, specFor(f, s, power, d.target() == Target.ALL_ENEMIES, d.ignoreDefense(), d.hpScaling() * f.hpUnit()));
                    }
                    if (d.target() == Target.RANDOM_ENEMIES || d.target() == Target.RANDOM_ENEMY) perHit /= hitList.size();
                    double hits = d.hits();
                    if (d.chain() != null && main != null) {
                        int others = enemiesOf(f).size() > 1 ? d.chain().jumps() : 0;
                        double jumpPower = 0;
                        for (int j = 1; j <= others; j++) {
                            jumpPower += d.chain().jumpPower() > 0 ? d.chain().jumpPower() : Math.max(0, 1 - d.chain().falloff() * j);
                        }
                        hits += jumpPower;
                    }
                    if (d.splash() > 0 && main != null) hits += d.splash() / Math.max(0.01, power) * (enemiesOf(f).size() - 1);
                    total += perHit * hits;
                }
                case Effect.Detonate dt -> {
                    for (Fighter t : dt.all() ? enemiesOf(f) : single(main)) {
                        if (t.stacks(dt.status()) > 0) total += expected(f, t, specFor(f, s, t.stacks(dt.status()) * dt.powerPerStack(), false, 0, 0));
                    }
                }
                case Effect.Special sp when sp.id().equals("corpse_explosion") -> {
                    for (Fighter t : enemiesOf(f)) total += expected(f, t, specFor(f, s, sp.power(), true, 0, 0));
                }
                default -> {
                }
            }
        }
        return total;
    }

    /** Expected damage of a basic strike on a target. */
    public double estimateBasic(Fighter f, Fighter target) {
        return expected(f, target, basicSpec(f));
    }

    private double expected(Fighter a, Fighter t, HitSpec s) {
        double crit = critChance(a, s);
        return DamageCalculator.compute(a, t, s, vsBonus(a, t, s), 1, fury()).total() * (1 + crit * (critMult(a, s) - 1));
    }
}
