package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.BranchDef;
import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.Effect;
import com.cerouno.mythrift.games.xianxia.battle.content.ModStat;
import com.cerouno.mythrift.games.xianxia.battle.content.Resource;
import com.cerouno.mythrift.games.xianxia.battle.content.SkillDef;
import com.cerouno.mythrift.games.xianxia.battle.content.StatusType;
import com.cerouno.mythrift.games.xianxia.battle.content.Tag;
import com.cerouno.mythrift.games.xianxia.battle.content.Target;
import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;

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
     * @param source what the damage counts towards in the usage report (a skill id, {@code basic}, {@code counter}…)
     */
    record HitSpec(String label, double power, double attackValue, AttackType type, Element element, boolean melee,
                   boolean area, boolean unblockable, boolean sureHit, boolean heavy, double ignoreDefense,
                   boolean ignoreRealm, double dealtBonus, double critBonus, boolean noReactions, String source) {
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
        boolean refunded;
        Fighter lastHit;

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
        int rounds;

        ZoneState(Fighter owner, Effect.Zone def) {
            this.owner = owner;
            this.def = def;
            this.rounds = def.rounds();
        }
    }

    private static final int MAX_ACTIONS = 40;
    private static final int MAX_CARRY = 2;
    private static final int MAX_SOULS = 5;
    private static final double QI_REGEN = 0.10;
    private static final double BASIC_QI = 0.05;
    private static final double GUARD_QI = 0.10;
    private static final int FLEE_AP = 3;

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

    public BattleResult run() {
        log("Battle: " + names(Fighter.Side.PLAYER) + " vs " + names(Fighter.Side.ENEMY) + " (seed " + options.seed() + ")");
        checkEnd();
        while (outcome == null && round < options.maxRounds()) {
            round++;
            log("— Round " + round + " —");
            for (Fighter f : initiativeOrder()) {
                if (outcome != null) break;
                if (!f.active()) continue;
                takeTurn(f);
                for (Fighter s : List.copyOf(f.summons)) {
                    if (outcome != null) break;
                    if (s.active() && s.summonedRound < round) takeTurn(s);
                }
            }
        }
        if (outcome == null) outcome = Outcome.DRAW;
        log("Result: " + outcome + " after " + round + " rounds");
        return new BattleResult(outcome, round, List.copyOf(log), List.copyOf(fighters), usage);
    }

    private List<Fighter> initiativeOrder() {
        Map<Fighter, Integer> rolls = new HashMap<>();
        for (Fighter f : fighters) {
            if (!f.active() || f.isSummon()) continue;
            int roll = f.agility + rng.nextInt(11);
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
        if (!f.active()) return;
        if (f.isSummon() && f.summonRoundsLeft > 0 && f.turns > f.summonRoundsLeft) {
            f.defeated = true;
            log("  " + f.name() + " fades away");
            return;
        }
        for (ZoneState zone : List.copyOf(zones)) {
            if (zone.owner != f) continue;
            for (Fighter e : enemiesOf(f)) {
                applyStatus(f, e, zone.def.status(), zone.def.stacks(), 0, 1, 0, statusSource(f, zone.def.status()));
            }
            if (--zone.rounds <= 0) zones.remove(zone);
        }
        countDown(f);
        f.cooldowns.replaceAll((skill, turns) -> turns - 1);
        f.cooldowns.values().removeIf(turns -> turns <= 0);
        if (f.maxQi > 0) f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * QI_REGEN));

        int base = f.baseAp + (int) Math.round(f.modSum(ModStat.AP_BONUS));
        if (round == 1 && options.ambush() != f.side()) base = (base + 1) / 2;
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
        f.combo = 0;
        f.usedThisRound.clear();
        f.rulesUsed.clear();
        f.apSpentThisTurn = 0;
        log(String.format(Locale.ROOT, "%s's turn: %d AP, %d/%d HP, %d/%d Qi%s", f.name(), f.ap, f.hp, f.maxHp, f.qi, f.maxQi, resources(f)));
    }

    private void endTurn(Fighter f) {
        f.reactionAp = f.ap;
        f.ap = 0;
        f.combo = 0;
        Controller controller = controllers.get(f);
        f.plan = controller == null ? ReactionPlan.NONE : controller.reactionPlan(this, f);
        if (f.reactionAp > 0) log("  " + f.name() + " keeps " + f.reactionAp + " AP for reactions");
    }

    private void tickDot(Fighter f, StatusType type, double rate, boolean bleed) {
        Fighter.StatusState s = f.statuses.get(type);
        if (s == null || !f.active()) return;
        double multiplier = bleed && f.apSpentThisTurn >= 3 ? 2 : 1;
        int damage = Math.max(1, (int) Math.round(s.stacks * rate * s.source * multiplier));
        log(String.format(Locale.ROOT, "  %s takes %d %s damage (%d stacks)", f.name(), damage, type.name().toLowerCase(Locale.ROOT), s.stacks));
        if (s.by != null && s.by != f) use(s.by, type.name().toLowerCase(Locale.ROOT)).damage += damage;
        takeDamage(null, f, damage);
        if (--s.stacks <= 0) f.remove(type);
    }

    private void countDown(Fighter f) {
        f.statuses.entrySet().removeIf(e -> !e.getKey().dot() && e.getValue().rounds > 0 && --e.getValue().rounds <= 0);
        f.mods.removeIf(m -> m.rounds > 0 && --m.rounds <= 0);
        f.guards.removeIf(g -> g.charges <= 0 || g.rounds > 0 && --g.rounds <= 0);
        f.thorns.removeIf(t -> t.rounds > 0 && --t.rounds <= 0);
        f.discounts.removeIf(d -> d.uses <= 0 || d.rounds > 0 && --d.rounds <= 0);
        if (f.shieldRounds > 0 && --f.shieldRounds <= 0) f.shield = 0;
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
            case SKILL -> cast(f, content.skill(action.skill()), action.target(), action.subSkill(), action.payWithHp(), false);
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
            case FLEE -> f.isSummon() ? "summons can't flee"
                    : options.deathFight() ? "there's no escape from a death fight"
                    : f.ap < FLEE_AP ? "not enough AP" : null;
            case SKILL -> {
                SkillDef skill = content.findSkill(action.skill());
                yield skill == null ? "unknown skill " + action.skill()
                        : whyNot(f, skill, action.target(), action.subSkill(), action.payWithHp(), false);
            }
        };
    }

    private String whyNot(Fighter f, SkillDef s, Fighter target, String subSkill, boolean payHp, boolean free) {
        if (!f.skills().contains(s)) return s.name() + " isn't equipped";
        if (f.cooldown(s.id()) > 0) return s.name() + " is on cooldown (" + f.cooldown(s.id()) + ")";
        if (s.limit() == SkillDef.Limit.ONCE_PER_ROUND && f.usedThisRound.contains(s.id())) return s.name() + " was already used this round";
        if (s.limit() == SkillDef.Limit.ONCE_PER_FIGHT && f.usedThisFight.contains(s.id())) return s.name() + " was already used this fight";
        if (!free && (s.apAll() ? f.ap < Math.max(1, s.ap()) : f.ap < apCost(f, s))) return "not enough AP";
        if (payHp && !(content.inFamily(s, "sword") && f.level("blood_sword") >= BranchDef.HYBRID_UNLOCK)) return "only Blood Sword can pay Sword skills with HP";
        int qiCost = payHp ? 0 : qiCost(f, s);
        int hpCost = hpCost(f, s, payHp);
        if (qiCost > f.qi) return "not enough Qi";
        if (hpCost > 0 && hpCost >= f.hp) return "not enough HP";
        if (qiCost > 0 && f.has(StatusType.SEALED)) return "meridians sealed";
        if (s.dealsDamage() && f.has(StatusType.NO_ATTACK)) return "can't attack now";
        if (s.spend() != null && !s.spend().all() && resource(f, s.spend().resource()) < s.spend().amount()) {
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
                SkillDef sub = subSkill == null ? null : content.findSkill(subSkill);
                if (sub == null) return "choose an element skill to cast";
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
        AttackType type = f.bestAttack();
        SkillUse use = use(f, "basic");
        use.uses++;
        use.ap++;
        log("  " + f.name() + " attacks " + t.name());
        hit(f, t, new HitSpec("Basic Strike", 1.0, f.attack(type), type, null, basicMelee(f), false, false, false,
                false, 0, false, bloodBonus(f), 0, false, "basic"));
        if (f.maxQi > 0) f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * BASIC_QI));
    }

    private void guard(Fighter f) {
        int used = f.ap;
        f.ap = 0;
        f.apSpentThisTurn += used;
        f.guarding = true;
        SkillUse use = use(f, "guard");
        use.uses++;
        use.ap += used;
        if (f.maxQi > 0) f.qi = Math.min(f.maxQi, f.qi + (int) Math.round(f.maxQi * GUARD_QI * used));
        log("  " + f.name() + " guards (" + used + " AP)");
    }

    private void flee(Fighter f) {
        f.ap -= FLEE_AP;
        f.apSpentThisTurn += FLEE_AP;
        int fastest = enemiesOf(f).stream().filter(e -> !e.isSummon()).mapToInt(e -> e.agility).max().orElse(0);
        double chance = clamp(0.5 + (f.agility - fastest) * 0.01, 0.1, 0.9);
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
        int ap = free ? 0 : apCost(f, s);
        f.ap -= ap;
        f.apSpentThisTurn += ap;
        if (!free) useDiscount(f, s);
        int qiCost = payHp ? 0 : qiCost(f, s);
        int hpCost = hpCost(f, s, payHp);
        f.qi -= qiCost;
        f.hp -= hpCost;
        if (hpCost > 0 && f.has(StatusType.BERSERK_HEART)) {
            f.mods.add(new Fighter.Mod(ModStat.DAMAGE_DEALT, 0.10, null, f.statuses.get(StatusType.BERSERK_HEART).rounds));
        }
        int spent = 0;
        if (s.spend() != null) {
            int have = resource(f, s.spend().resource());
            spent = s.spend().all() ? have : s.spend().amount();
            setResource(f, s.spend().resource(), have - spent);
        }
        if (s.cd() > 0) f.cooldowns.put(s.id(), s.cd());
        f.usedThisRound.add(s.id());
        f.usedThisFight.add(s.id());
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
            offerInterrupts(f);
            return;
        }
        resolve(new Cast(f, s, target, subSkill, spent, ap, hpCost));
    }

    private void resolve(Cast c) {
        for (Effect effect : c.skill.effects()) {
            if (!c.caster.active()) return;
            apply(c, effect);
        }
        boolean perHitCombo = c.skill.effects().stream().anyMatch(e -> e instanceof Effect.Damage d && d.hitsAddCombo());
        if (content.inFamily(c.skill, "fist") && c.skill.dealsDamage() && !perHitCombo) addCombo(c);
    }

    private void resolveCharge(Fighter f) {
        Fighter.Charging charge = f.charging;
        f.charging = null;
        log("  " + f.name() + " unleashes " + charge.skill().name());
        resolve(new Cast(f, charge.skill(), charge.target(), null, charge.spent(), charge.apCost(), charge.hpPaid()));
        checkEnd();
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
                    applyStatus(f, t, s.status(), s.stacks(), s.rounds(), s.chance(), s.value(), statusSource(f, s.status()));
                }
            }
            case Effect.Modifier m -> {
                for (Fighter t : targets(c, m.target())) addMod(t, m);
            }
            case Effect.Shield sh -> {
                int amount = (int) Math.round(sh.maxHp() * f.maxHp + sh.hpPaid() * c.hpPaid);
                f.shield = Math.max(f.shield, amount);
                f.shieldRounds = sh.rounds();
                f.shieldBreak = sh.onBreak();
                f.shieldBreakStacks = sh.onBreakStacks();
                log("    " + f.name() + " gains a " + amount + " shield");
            }
            case Effect.Heal h -> {
                if (h.ifKill() && !c.killed) return;
                for (Fighter t : targets(c, h.target())) heal(t, (int) Math.round(t.maxHp * (h.maxHp() + h.perAp() * c.apCost)));
            }
            case Effect.Gain g -> gain(c, g);
            case Effect.Ap a -> {
                for (Fighter t : targets(c, a.target())) changeAp(t, a);
            }
            case Effect.Cleanse cl -> {
                for (Fighter t : targets(c, cl.target())) cleanse(t, cl);
            }
            case Effect.Summon su -> summon(c, su);
            case Effect.Detonate d -> detonate(c, d);
            case Effect.MaxStacks m -> {
                for (Fighter t : targets(c, m.target())) {
                    t.statuses.put(m.status(), new Fighter.StatusState(m.status().maxStacks(), 0, 0, statusSource(f, m.status()), f));
                    log("    " + t.name() + " is at max " + m.status().name().toLowerCase(Locale.ROOT));
                }
            }
            case Effect.Zone z -> {
                zones.add(new ZoneState(f, z));
                log("    a zone of " + z.status().name().toLowerCase(Locale.ROOT) + " covers the enemies for " + z.rounds() + " rounds");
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
        if (c.skill.spendsAllIntent() && content.inFamily(c.skill, "sword") && f.level("sword") >= 25 && "A".equals(f.fork("sword"))) {
            power *= 1.5;
        }
        double lifesteal = d.lifesteal();
        if (c.skill.spendsAllIntent() && f.level("blood_sword") >= BranchDef.HYBRID_UNLOCK) lifesteal += 0.10 * c.spent;
        boolean area = d.target() == Target.ALL_ENEMIES;
        boolean melee = melee(c.skill);

        for (int i = 0; i < d.hits() && f.active(); i++) {
            List<Fighter> targets = switch (d.target()) {
                case ALL_ENEMIES -> enemiesOf(f);
                case RANDOM_ENEMIES, RANDOM_ENEMY -> single(rng.pick(targetable(f, melee)));
                default -> single(c.target != null && c.target.active() ? c.target : rng.pick(targetable(f, melee)));
            };
            if (targets.isEmpty()) break;
            for (Fighter t : targets) strike(c, d, t, power, area, lifesteal);
            if (d.hitsAddCombo()) addCombo(c);
            if (area) continue;
            Fighter main = targets.getFirst();
            chain(c, d, main, power, lifesteal);
            if (d.splash() > 0) {
                for (Fighter other : enemiesOf(f)) {
                    if (other != main) strike(c, d, other, d.splash(), true, lifesteal);
                }
            }
            if (myriad(c, d)) {
                Fighter extra = rng.pick(others(f, main));
                if (extra != null) strike(c, d, extra, power, false, lifesteal);
            }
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

    /** Sword Fork 1 B (Myriad Swords): single-target sword skills also hit 1 random extra enemy. */
    private boolean myriad(Cast c, Effect.Damage d) {
        Fighter f = c.caster;
        return d.target() == Target.TARGET && content.inFamily(c.skill, "sword") && f.level("sword") >= 25 && "B".equals(f.fork("sword"));
    }

    private void strike(Cast c, Effect.Damage d, Fighter t, double power, boolean area, double lifesteal) {
        Fighter f = c.caster;
        HitResult r = hit(f, t, spec(c, power, area, d.ignoreDefense(), d.ignoreRealm()));
        c.dealt += r.damage();
        c.lastHit = t;
        if (r.killed()) c.killed = true;
        if (r.damage() > 0 && lifesteal > 0) heal(f, (int) Math.round(r.damage() * lifesteal));
        if (r.crit() && !c.refunded && content.inFamily(c.skill, "sword") && f.level("sword") >= 50 && "A".equals(f.fork2("sword"))) {
            f.ap++;
            c.refunded = true;
            log("    Unbroken Edge: " + f.name() + " regains 1 AP");
        }
        if (r.dodged() || !t.active()) return;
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
        Fighter last = main;
        for (int j = 1; j <= jumps && c.caster.active(); j++) {
            Fighter next = rng.pick(others(c.caster, last));
            if (next == null) return;
            double p = jumpPower > 0 ? power * jumpPower : power * Math.max(0, 1 - falloff * j);
            strike(c, d, next, p, false, lifesteal);
            last = next;
        }
    }

    private void addCombo(Cast c) {
        Fighter f = c.caster;
        f.combo++;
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
            case SOULS -> f.souls = Math.min(MAX_SOULS, f.souls + g.amount());
            case COMBO -> f.combo += g.amount();
        }
    }

    private void gainIntent(Fighter f, int amount) {
        if (f.level("sword") < 10) return;
        int extra = f.has(StatusType.SWORD_DOMAIN) ? 1 : 0;
        f.intent = Math.min(f.level("sword") >= 40 ? 5 : 3, f.intent + amount + extra);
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
            boolean any = t.remove(StatusType.BURN) | t.remove(StatusType.BLEED);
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
        log("    " + t.name() + " shakes off control");
    }

    private void summon(Cast c, Effect.Summon su) {
        Fighter f = c.caster;
        int count = su.fromCorpses() ? corpses.size() : su.count();
        if (!su.ignoreCap()) count = Math.min(count, f.summonCap - activeSummons(f));
        if (su.fromCorpses()) corpses.clear();
        for (int i = 0; i < count; i++) {
            Fighter s = Fighter.summon(f, su.name() + " " + (f.summons.size() + 1),
                    (int) Math.round(f.maxHp * su.hp()), su.ap(), (int) Math.round(f.attack(AttackType.SOUL) * su.power()),
                    su.rounds(), round);
            fighters.add(s);
            f.summons.add(s);
            controllers.put(s, SUMMON_AI);
        }
        log("    " + f.name() + " summons " + count + " × " + su.name());
    }

    private void detonate(Cast c, Effect.Detonate d) {
        Fighter t = c.target;
        if (t == null || !t.active()) return;
        int stacks = t.stacks(d.status());
        if (stacks == 0) {
            log("    nothing to detonate on " + t.name());
            return;
        }
        t.remove(d.status());
        HitResult r = hit(c.caster, t, spec(c, stacks * d.powerPerStack(), false, 0, false));
        if (r.killed()) c.killed = true;
    }

    private void special(Cast c, Effect.Special sp) {
        Fighter f = c.caster;
        switch (sp.id()) {
            case "corpse_explosion" -> {
                Fighter own = f.summons().stream().min(Comparator.comparingInt(Fighter::hp)).orElse(null);
                if (own != null) {
                    own.defeated = true;
                    log("    " + own.name() + " explodes");
                } else if (!corpses.isEmpty()) {
                    log("    the corpse of " + corpses.removeFirst().name() + " explodes");
                } else {
                    return;
                }
                for (Fighter e : enemiesOf(f)) {
                    HitResult r = hit(f, e, spec(c, sp.power(), true, 0, false));
                    if (r.killed()) c.killed = true;
                }
            }
            case "spell_blade" -> cast(f, content.skill(c.subSkill), c.target, null, false, true);
            default -> throw new IllegalStateException("Unknown special effect " + sp.id());
        }
    }

    // ------------------------------------------------------------------ Hits

    private HitSpec spec(Cast c, double power, boolean area, double ignoreDefense, boolean ignoreRealm) {
        return specFor(c.caster, c.skill, power, area, ignoreDefense, ignoreRealm);
    }

    private HitSpec specFor(Fighter f, SkillDef s, double power, boolean area, double ignoreDefense, boolean ignoreRealm) {
        return new HitSpec(s.name(), power, attackValue(f, s), attackType(s), elementOf(f, s), melee(s), area,
                s.tags().contains(Tag.UNBLOCKABLE), s.tags().contains(Tag.SURE_HIT), s.heavy(), ignoreDefense,
                ignoreRealm, dealtBonus(f, s), critBonus(f, s), false, s.id());
    }

    private HitSpec counterSpec(Fighter c, double power, String label) {
        AttackType type = c.attack(AttackType.PHYSICAL) >= c.attack(AttackType.IMPACT) ? AttackType.PHYSICAL : AttackType.IMPACT;
        return new HitSpec(label, power, c.attack(type), type, null, true, false, false, false, false, 0, false, 0, 0,
                true, label.toLowerCase(Locale.ROOT).replace("deflecting palm", "counter"));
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
        if (t.has(StatusType.DAMAGE_IMMUNE)) {
            log("    " + t.name() + " is immune to " + s.label());
            return HitResult.MISS;
        }
        boolean hadBurn = t.stacks(StatusType.BURN) > 0;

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
                reaction = reduction >= 1 ? " (guarded)" : String.format(Locale.ROOT, " (guarded −%.0f%%)", reduction * 100);
            } else {
                ReactionPlan.Reaction r = chooseReaction(t, s);
                if (r == ReactionPlan.Reaction.DODGE) {
                    double chance = dodgeChance(a, t, s);
                    use(t, "dodge tried").uses++;
                    if (rng.chance(chance)) {
                        use(t, "dodge worked").uses++;
                        log(String.format(Locale.ROOT, "    %s dodges %s's %s (%.0f%%)", t.name(), a.name(), s.label(), chance * 100));
                        return new HitResult(0, true, false, false);
                    }
                    reaction = String.format(Locale.ROOT, " (dodge failed, %.0f%%)", chance * 100);
                } else if (r == ReactionPlan.Reaction.BLOCK) {
                    use(t, "block").uses++;
                    reduction = blockValue(t);
                    blocked = true;
                    reaction = String.format(Locale.ROOT, " (blocked −%.0f%%)", reduction * 100);
                } else if (r == ReactionPlan.Reaction.COUNTER) {
                    use(t, "counter reaction").uses++;
                    counter = true;
                    reaction = " (counter)";
                }
            }
        }

        boolean crit = rng.chance(critChance(a, t, s));
        DamageCalculator.Breakdown b = DamageCalculator.compute(a, t, s, crit);
        int damage = reduction >= 1 ? 0 : Math.max(1, (int) Math.round(b.total() * (1 - reduction)));
        log(String.format(Locale.ROOT, "    %s → %s: %s %d%s%s [%s]", a.name(), t.name(), s.label(), damage,
                crit ? " CRIT" : "", reaction, b.explain()));
        if (t.side() != a.side()) use(a, s.source()).damage += damage;
        takeDamage(a, t, damage);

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
        if (s.melee() && !s.noReactions() && t.active() && a.active()) {
            if (guardCounter > 0) hit(t, a, counterSpec(t, guardCounter, "Riposte"));
            if (counter) hit(t, a, counterSpec(t, t.has(StatusType.IRON_COUNTER) ? 1.2 : 1.0, "Counter"));
            if (blocked && t.has(StatusType.DEFLECT)) hit(t, a, counterSpec(t, 0.5, "Deflecting Palm"));
        }
        if (s.element() == Element.LIGHTNING && hadBurn && !s.noReactions() && a.active()) {
            t.remove(StatusType.BURN);
            log("    Overload on " + t.name() + "!");
            for (Fighter e : enemiesOf(a)) {
                hit(a, e, new HitSpec("Overload", 0.5, a.attack(AttackType.SPELL), AttackType.SPELL, null, false, true,
                        false, false, false, 0, false, 0, 0, true, "overload"));
            }
        }
        return new HitResult(damage, false, crit, t.defeated);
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
                case DODGE -> !s.area() && !s.sureHit();
                case BLOCK -> !s.unblockable() && !s.sureHit();
                case COUNTER -> s.melee() && !s.sureHit();
                case INTERRUPT -> false;
            };
            if (!fits || !allowed) continue;
            int cost = (rule.reaction() == ReactionPlan.Reaction.COUNTER ? (t.has(StatusType.IRON_COUNTER) ? 1 : 2) : 1) + extra;
            if (t.reactionAp < cost) continue;
            t.reactionAp -= cost;
            if (rule.once()) t.rulesUsed.add(i);
            return rule.reaction();
        }
        return null;
    }

    private void takeDamage(Fighter attacker, Fighter t, int damage) {
        if (damage <= 0 || !t.active()) return;
        int left = damage;
        if (t.shield > 0) {
            int absorbed = Math.min(t.shield, left);
            t.shield -= absorbed;
            left -= absorbed;
            if (t.shield == 0) {
                log("    " + t.name() + "'s shield breaks");
                if (t.shieldBreak != null && attacker != null && attacker != t && attacker.active()) {
                    applyStatus(t, attacker, t.shieldBreak, Math.max(1, t.shieldBreakStacks), 2, 1, 0, statusSource(t, t.shieldBreak));
                }
                t.shieldBreak = null;
            }
        }
        t.hp -= left;
        if (t.hp > 0) return;
        if (t.remove(StatusType.SURVIVE)) {
            t.hp = 1;
            log("    " + t.name() + " refuses to fall (1 HP)");
        } else if (t.has(StatusType.REVIVE)) {
            double share = t.statuses.get(StatusType.REVIVE).value;
            t.remove(StatusType.REVIVE);
            t.hp = Math.max(1, (int) Math.round(t.maxHp * share));
            log("    " + t.name() + " rises again with " + t.hp + " HP");
        } else {
            defeat(t);
        }
    }

    private void defeat(Fighter t) {
        t.defeated = true;
        t.hp = 0;
        t.charging = null;
        log("    " + t.name() + " is defeated");
        if (!t.isSummon()) {
            corpses.add(t);
            for (Fighter g : fighters) {
                if (g.active() && g.level("ghost") > 0) g.souls = Math.min(MAX_SOULS, g.souls + 1);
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

    private void heal(Fighter t, int amount) {
        if (amount <= 0 || !t.active()) return;
        int before = t.hp;
        t.hp = Math.min(t.maxHp, t.hp + amount);
        if (t.hp > before) log("    " + t.name() + " heals " + (t.hp - before));
    }

    private void addMod(Fighter t, Effect.Modifier m) {
        if (m.stat() == ModStat.MAX_HP) {
            int extra = (int) Math.round(t.maxHp * m.value());
            t.maxHp += extra;
            t.hp += extra;
            log("    " + t.name() + " gains " + extra + " max HP");
            return;
        }
        t.mods.add(new Fighter.Mod(m.stat(), m.value(), m.element(), m.rounds()));
    }

    private void applyStatus(Fighter source, Fighter t, StatusType type, int stacks, int rounds, double chance,
                             double value, double sourceValue) {
        if (type == null || !t.active()) return;
        if (type.control()) {
            if (t.has(StatusType.CONTROL_IMMUNE)) {
                log("    " + t.name() + " is immune to control");
                return;
            }
            double p = chance >= 1 ? 1
                    : chance * clamp(1 + (source.sense - t.sense) * 0.005, 0.5, 1.5) * Math.pow(0.7, t.controlCount.getOrDefault(type, 0));
            if (!rng.chance(p)) return;
            t.controlCount.merge(type, 1, Integer::sum);
            switch (type) {
                case PARALYZE -> {
                    if (loseAp(t, 2)) log("    " + t.name() + " is paralyzed (−2 AP next turn)");
                }
                case KNOCKDOWN -> {
                    if (loseAp(t, 1)) log("    " + t.name() + " is knocked down (−1 AP next turn)");
                }
                case STUN -> stun(t);
                default -> {
                    t.addStatus(type, 1, Math.max(1, rounds), 0, 0);
                    log("    " + t.name() + " is " + type.name().toLowerCase(Locale.ROOT));
                }
            }
            return;
        }
        t.addStatus(type, stacks, rounds, value, sourceValue, source);
        if (type.dot()) log("    " + t.name() + " has " + t.stacks(type) + " " + type.name().toLowerCase(Locale.ROOT));
    }

    private boolean loseAp(Fighter t, int amount) {
        if (t.has(StatusType.AP_LOSS_IMMUNE) || t.has(StatusType.CONTROL_IMMUNE)) return false;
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

    private double dodgeChance(Fighter a, Fighter t, HitSpec s) {
        return clamp(0.5 + (t.agility - a.agility) * 0.005 - (s.heavy() ? 0.15 : 0) + t.modSum(ModStat.DODGE), 0.2, 0.85);
    }

    private double blockValue(Fighter t) {
        return Math.min(0.8, t.block + t.modSum(ModStat.BLOCK));
    }

    private double critChance(Fighter a, Fighter t, HitSpec s) {
        return clamp(0.05 + (a.sense - t.sense) * 0.004, 0, 0.40) + s.critBonus();
    }

    private double dealtBonus(Fighter f, SkillDef s) {
        double bonus = bloodBonus(f);
        if (content.inFamily(s, "sword") && f.level("sword") >= 10) {
            bonus += 0.10;
            if (f.level("sword") >= 25) bonus += "A".equals(f.fork("sword")) ? 0.20 : "B".equals(f.fork("sword")) ? 0.10 : 0;
        }
        if (content.inFamily(s, "fist")) bonus += 0.10 * f.combo;
        return bonus;
    }

    /** Blood Refining perk: +1% damage per 2% HP missing. */
    private static double bloodBonus(Fighter f) {
        if (f.level("blood") < 10 || f.maxHp <= 0) return 0;
        return (1 - (double) f.hp / f.maxHp) / 2;
    }

    private double critBonus(Fighter f, SkillDef s) {
        return content.inFamily(s, "sword") && f.level("sword") >= 50 && "A".equals(f.fork2("sword")) ? 0.10 : 0;
    }

    private int qiCost(Fighter f, SkillDef s) {
        return (int) Math.ceil(f.maxQi * s.qi());
    }

    private int hpCost(Fighter f, SkillDef s, boolean payHp) {
        return (int) Math.ceil(f.maxHp * (s.hp() + (payHp ? s.qi() : 0)));
    }

    /** AP a skill costs this fighter now, after discounts (never below 1 for a skill that costs AP). */
    public int apCost(Fighter f, SkillDef s) {
        if (s.apAll()) return Math.max(s.ap(), f.ap);
        if (s.ap() <= 0) return 0;
        int discount = f.discounts.stream().filter(d -> d.uses > 0 && content.inFamily(s, d.branch)).mapToInt(d -> d.amount).max().orElse(0);
        return Math.max(1, s.ap() - discount);
    }

    private void useDiscount(Fighter f, SkillDef s) {
        f.discounts.stream().filter(d -> d.uses > 0 && content.inFamily(s, d.branch))
                .max(Comparator.comparingInt(d -> d.amount))
                .ifPresent(d -> {
                    if (d.uses != Integer.MAX_VALUE) d.uses--;
                });
    }

    private double attackValue(Fighter f, SkillDef s) {
        BranchDef b = content.branch(s.branch());
        if (b.kind() != BranchDef.Kind.HYBRID) return f.attack(b.attack());
        return b.parts().stream().mapToInt(p -> f.attack(content.partAttack(p))).average().orElse(0);
    }

    private AttackType attackType(SkillDef s) {
        BranchDef b = content.branch(s.branch());
        return b.kind() == BranchDef.Kind.HYBRID ? content.partAttack(b.parts().getFirst()) : b.attack();
    }

    private Element elementOf(Fighter f, SkillDef s) {
        BranchDef b = content.branch(s.branch());
        if (b.element() != null) return b.element();
        return b.parts().contains(BranchDef.ANY_ELEMENT) ? f.hybridElements.get(b.id()) : null;
    }

    /** Whether a skill is melee: by tag, otherwise Physical and Impact skills are melee. */
    public boolean melee(SkillDef s) {
        if (s.tags().contains(Tag.RANGED)) return false;
        if (s.tags().contains(Tag.MELEE)) return true;
        return attackType(s).usesPhysicalDefense();
    }

    private static boolean basicMelee(Fighter f) {
        return f.isSummon() || f.bestAttack().usesPhysicalDefense();
    }

    private static int resource(Fighter f, Resource r) {
        return switch (r) {
            case INTENT -> f.intent;
            case SOULS -> f.souls;
            case COMBO -> f.combo;
        };
    }

    private static void setResource(Fighter f, Resource r, int value) {
        switch (r) {
            case INTENT -> f.intent = value;
            case SOULS -> f.souls = value;
            case COMBO -> f.combo = value;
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
        if (f.shield > 0) sb.append(", ").append(f.shield).append(" shield");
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
                                : s.spendsAllIntent() ? f.intent : s.spend() != null ? s.spend().amount() : 0;
                        power += d.bonus().powerPer() * amount;
                    }
                    if (s.spendsAllIntent() && content.inFamily(s, "sword") && f.level("sword") >= 25 && "A".equals(f.fork("sword"))) power *= 1.5;
                    List<Fighter> hitList = d.target() == Target.ALL_ENEMIES ? enemiesOf(f)
                            : d.target() == Target.TARGET ? single(main) : reachable;
                    if (hitList.isEmpty()) continue;
                    double perHit = 0;
                    for (Fighter t : hitList) perHit += expected(f, t, specFor(f, s, power, d.target() == Target.ALL_ENEMIES, d.ignoreDefense(), d.ignoreRealm()));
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
                    if (main != null && main.stacks(dt.status()) > 0) {
                        total += expected(f, main, specFor(f, s, main.stacks(dt.status()) * dt.powerPerStack(), false, 0, false));
                    }
                }
                case Effect.Special sp when sp.id().equals("corpse_explosion") -> {
                    for (Fighter t : enemiesOf(f)) total += expected(f, t, specFor(f, s, sp.power(), true, 0, false));
                }
                default -> {
                }
            }
        }
        return total;
    }

    /** Expected damage of a basic strike on a target. */
    public double estimateBasic(Fighter f, Fighter target) {
        AttackType type = f.bestAttack();
        return expected(f, target, new HitSpec("Basic Strike", 1.0, f.attack(type), type, null, basicMelee(f), false,
                false, false, false, 0, false, bloodBonus(f), 0, false, "basic"));
    }

    private double expected(Fighter a, Fighter t, HitSpec s) {
        double crit = critChance(a, t, s);
        return DamageCalculator.compute(a, t, s, false).total() * (1 + crit * (DamageCalculator.CRIT - 1));
    }
}
