package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentAction;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.CombatStatsDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.FightEntryDto;
import com.cerouno.mythrift.games.ng.engine.DiceHelper.Outcome;
import com.cerouno.mythrift.games.ng.engine.GameDefs.ItemDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.MonsterDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.StatusDef;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Optional;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The engine's half of a turn: decide whether actions are possible, then pay costs and roll hidden dice.
 * The AI only ever sees the results.
 */
@Component
public class ActionResolver {

    public static final int HEAVY_ATTACK_STAMINA = 20;
    public static final int FLEE_STAMINA = 10;
    /** A heavy attack puts the whole body behind the blow: it lands harder, and it's easier to see coming. */
    public static final double HEAVY_ATTACK_DAMAGE = 1.3;
    public static final int HEAVY_ATTACK_HIT_PENALTY = 10;
    /** Keeping a guard up through a turn of blows is work too. */
    public static final int DEFEND_STAMINA = 10;
    private static final int MAX_FIGHT_ROLLS = 10;
    /** Killing someone they know is far worse than having attacked them, which they've already been marked down for. */
    private static final int FRIENDSHIP_LOST_SEEING_A_KILLING = -35;
    private static final String FIGHT_TURNED_ON_ALLY = "fight_turned_on_ally";
    private static final int IDLE_ALLY_TARGET_PERCENT = 60;
    /** One sweep reaches many in a packed crowd, while one blade reaches one soldier at a time. */
    private static final int CROWD_AREA_MULTIPLIER = 10;
    private static final int OVERWHELMED_KILLS_SINGLE = 5;
    private static final int OVERWHELMED_KILLS_AREA = 50;
    private static final int CROWD_ATTACKS_PER_EXCHANGE = 3;
    /** XP counts at most this many soldiers, or one army would be worth dozens of levels. */
    private static final int CROWD_XP_SOLDIERS = 5;
    private static final int CROWD_BREAKS_AT_PERCENT = 50;
    private static final int AFRAID_CROWD_BREAKS_AT_PERCENT = 75;

    public static final String ITEM_TYPE_CORPSE = "corpse";
    public static final String ITEM_TYPE_PARTS = "parts";
    private static final long HARVEST_VALUE_PERCENT = 70L;
    private static final int HARVEST_MINUTES = 30;

    private static final String STARVING_DAYS_PAID = "starving_days_paid";
    private static final String FIRST_STRIKE_USED = "weapon_first_strike_used";
    private static final String WEAPON_DAILY_USED = "weapon_daily_used";
    public static final String REVOLVER_SHOTS_FIRED = "revolver_shots_fired";
    /** Words that say the avatar is reloading. Only what they do counts: "I need to reload" said aloud doesn't load anything. */
    private static final Pattern RELOADS = Pattern.compile(
            "\\b(reload\\w*|refill\\w*|load(s|ing)? (the|my) (revolver|gun|cylinder|chambers?)|(load|push|thumb|slide)\\w* (in )?((a|the|my|some|fresh|new) )*(rounds?|bullets?|shells?))\\b", Pattern.CASE_INSENSITIVE);
    /** A harvest naming one of these means a body. Anything else is an object being picked up. */
    private static final Pattern BODY_WORDS = Pattern.compile("\\b(corpses?|bod(y|ies)|carcass(es)?|remains|hides?|pelts?|tusks?|horns?|fangs?|claws?|parts?|meat|heads?)\\b", Pattern.CASE_INSENSITIVE);
    /** Parts worth taking from a body on their own, leaving the rest of it. */
    private static final Pattern TROPHY = Pattern.compile("\\b(tusks?|horns?|fangs?|teeth|tooth|claws?|talons?|antlers?|ears?|scales?|feathers?)\\b", Pattern.CASE_INSENSITIVE);
    private static final String TROPHY_TAKEN = "taken";
    /** A trophy is a small share of what the whole body is worth. */
    private static final int TROPHY_VALUE_PERCENT = 20;
    private static final int TROPHY_MINUTES = 5;
    /** What the avatar has on them whether or not it's listed: their clothes are never inventory items. */
    private static final Pattern CLOTHES = Pattern.compile("\\b(hem|sleeves?|collar|shirt|tunic|clothe?s?|cloth|cloak|coat|jacket|belt|scarf|sash|hood|hat|shoes?|boots?|socks?|gloves?|trousers|pants|skirt|dress|rags?|strips?|laces?)\\b", Pattern.CASE_INSENSITIVE);
    /** Words that say the thing is being made or picked up just now, rather than taken from a pack. */
    private static final Pattern MAKES_DO = Pattern.compile("\\b(tear(s|ing)?|tore|rip(s|ping)?|cut(s|ting)?|slic(e|es|ing)|fashion(s|ing)?|improvis(e|es|ing)|mak(e|es|ing)|pick(s|ing)? up|grab(s|bing)?|snatch(es|ing)?|break(s|ing)? off|snap(s|ping)? off|pull(s|ing)? off|tak(e|es|ing) off)\\b", Pattern.CASE_INSENSITIVE);
    private static final List<String> NEEDS_OWNING = List.of("use_item", "equip", "give", "drop");
    private static final String ARCANE_BOLT = "Arcane Bolt";
    /** With more than this left, nothing is close to running out, and counting would only be repetitive. */
    private static final int BLOWS_WORTH_COUNTING = 5;
    private static final int ROUNDS_WORTH_COUNTING = 2;
    private static final int HITS_WORTH_COUNTING = 2;
    private static final Pattern POINTS_AT_SOMEONE = Pattern.compile("\\b(him|her|it|them|prisoner|captive|kneeling|surrendered|the one|that one|execute|finish)\\b", Pattern.CASE_INSENSITIVE);
    public static final String LEFT_BEHIND_AT_TURN = "left_behind_at_turn";
    public static final String ALLIES_LEFT_BEHIND = "allies_left_behind";
    private static final int TURNS_ENEMIES_STAY = 15;
    private static final Pattern GIVES_UP = Pattern.compile("\\b(surrender\\w*|yield(s|ing)?|give up|gives up|giving up|(drop|throw|lay|put)(s|ping|ing)? (down )?(my|the) (\\w+ )?(sword|blade|weapon|katana|greatsword|axe|spear|dagger|knife|staff|revolver|gun|shield)( down)?|kneel(s|ing)?( down)?( and| before| in front)|kneel(s|ing)?\\s*$)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern SAYS_GIVES_UP = Pattern.compile("\\b(i surrender|i yield|i give up|don't kill me|please stop|mercy)\\b", Pattern.CASE_INSENSITIVE);
    /** Making friends with an animal in the story. A real taming is for a monster the avatar has just beaten. */
    private static final Pattern BEFRIENDS = Pattern.compile("\\b(befriend\\w*|animals?|dogs?|hounds?|cats?|birds?|hawks?|horses?|goats?|pets?)\\b", Pattern.CASE_INSENSITIVE);
    /** Blows with nothing that's really a weapon. They can sting or distract, but don't hit as hard as the soul weapon. */
    private static final Pattern BARE_BLOW = Pattern.compile("\\b((throw|hurl|toss|fling|chuck)(s|es|ing)? ((a|an|the|some|my|this|that) )?(\\w+ )?(rocks?|stones?|pebbles?|bricks?|sticks?|branch|dirt|mud|sand|bottle|boot|shoe|helmet)|(rock|stone|pebble|brick|stick|branch|bottle)\\b.{0,30}\\b(throw|hurl|toss|fling|chuck)(s|es|ing)?|bit(e|es|ing)|headbutt\\w*|punch\\w*|elbow\\w*|kick\\w*)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern WEAPON_WORDS = Pattern.compile("\\b(sword|blade|katana|greatsword|axe|spear|dagger|knife|staff|revolver|gun|shield|bow|spell|slash\\w*|stab\\w*|cut\\w*|swing\\w*|shoot\\w*|fire)\\b", Pattern.CASE_INSENSITIVE);
    /** Things that grow or lie about. Nobody needs to carry them to put them in their mouth. */
    private static final Pattern FOUND_FOOD = Pattern.compile("\\b(herbs?|berr(y|ies)|grass|leaf|leaves|roots?|moss|mushrooms?|fungus|bark|nuts?|seeds?|water|stream|river|rain|snow|pick(s|ing)?|gather(s|ing)?|forag(e|es|ing)|pluck(s|ing)?)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MONEY_WORDS = Pattern.compile("\\b(copper|silver|gold|coins?|money|gift|tip|donation|alms|charity)\\b", Pattern.CASE_INSENSITIVE);
    /** A sale that names nothing in particular. */
    private static final Pattern VAGUE_GOODS = Pattern.compile("\\b(whatever|everything|anything|something|all|stuff|things?|loot|don'?t need)\\b", Pattern.CASE_INSENSITIVE);
    private static final String LIMB_HURT = "limb_hurt:";
    /** Each exchange, how likely it is that someone who has lost a limb and isn't fanatical stops fighting. */
    private static final int MAIMED_BREAKS_PERCENT = 50;
    private static final int MAIMED_EASIER_TO_PERSUADE = 20;
    private static final Pattern BLUNT_WEAPON = Pattern.compile("\\b(clubs?|maces?|hammers?|mauls?|staffs?|staves|cudgels?|flails?|rods?|sticks?|gauntlets?)\\b", Pattern.CASE_INSENSITIVE);

    private record FrozenLimb(DtEncounterEnemy enemy, String limb, String how) {
    }
    private static final String STUNNED = "stunned:";
    private static final String ARMOR_BROKEN = "armor_broken:";
    public static final String RESCUE_FIGHT = "rescue_fight";
    public static final String FIGHT_SIZE = "fight_size";
    public static final String ENEMIES_AFRAID = "enemies_afraid";
    private static final String FIGHT_DEATHS = "fight_deaths";
    private static final String FIGHT_BROKEN = "fight_broken";
    private static final String FIGHT_ROUNDS = "fight_rounds";
    private static final String FIGHT_SAW_IMPOSSIBLE = "fight_saw_impossible";
    private static final String ALLY_HOLDING = "ally_holding:";
    private static final String SAW_TIME_STOP = "saw_time_stop:";
    public static final String FIGHTING = "fighting";
    /** Still out there where the avatar ran from them, and back in the fight if the avatar returns. */
    public static final String LEFT_BEHIND = "left_behind";
    public static final String JOINED = "joined";
    /** The monster record of a person who ended up fighting the avatar. They leave a body, not a corpse to sell. */
    public static final String PERSON_MONSTER_PREFIX = "npc_";
    private static final int STARTING_COMRADE_FRIENDSHIP = 5;
    private static final String FLED = "fled";
    public static final String SURRENDERED = "surrendered";
    private static final String RELEASED = "released";
    private static final List<List<String>> SAME_BODY_PART = List.of(List.of("neck", "throat", "jugular"), List.of("heart", "chest"), List.of("eye"),
            List.of("belly", "stomach", "gut"), List.of("leg", "thigh", "knee"));
    private static final List<String> NAME_FILLER = List.of("the", "a", "an", "that", "this", "last", "surrender", "surrendered", "surrendering", "yielding", "kneeling");

    /** What a turn's actions produced. */
    private static final String SKILL_READY_AT = "skill_ready_at:";
    private static final String ENGAGED_BY = "engaged_by:";
    private static final int DEFENDING_HIT_PENALTY = 25;
    private static final double DEFENDING_DAMAGE = 0.5;
    /** A badly hurt enemy holds back this often, unless it never breaks. */
    private static final int HANGS_BACK_PERCENT = 50;
    /** How often someone but the avatar reaches for a skill that's ready, instead of a plain blow. */
    private static final int OTHERS_SKILL_PERCENT = 25;
    private static final int OTHERS_MIN_SKILL_COOLDOWN = 2;
    private static final int OTHERS_HEAL_BELOW_PERCENT = 60;

    public static class Resolution {
        /** Who fought each enemy this turn, by character id, so it knows whom to go for. */
        final Map<Long, Set<Long>> engagedBy = new HashMap<>();
        /** Struck in stopped time: the wounds appear all at once, and they lose this turn. */
        final Set<Long> frozenStruck = new HashSet<>();
        /** The avatar spent the moment guarding, dodging or taking cover. */
        boolean defending;
        /** The others said no this turn, so nothing else in the plan tries the same claim again. */
        boolean claimRefused;

        void engage(DtEncounterEnemy enemy, DtCharacter fighter) {
            engagedBy.computeIfAbsent(enemy.getId(), k -> new HashSet<>()).add(fighter.getId());
        }
        /** The blow that takes a limb spares the life, so its bleeding starts on the next turn. */
        final java.util.Set<Long> maimedThisTurn = new java.util.HashSet<>();
        public final List<String> outcomes = new ArrayList<>();
        public final StringBuilder calculation = new StringBuilder();
        public final List<DtMonster> defeated = new ArrayList<>();
        /** How each enemy stood when the turn ended, shown to the player under the scene. */
        public final List<FightEntryDto> fightReport = new ArrayList<>();
        public boolean bigMoment;
        public boolean failedRoll;
        public boolean playerAttacked;
        public boolean inCombat;
        public boolean restedFull;
        public int minMinutes;
        public boolean avatarDied;
        int timeStopBlowMp;
        int timeStopReserve;
        boolean strikingWhileFrozen;
        /** XP waits for time to start again: a level-up refills MP, which would otherwise pay for the freeze forever. */
        final List<Object[]> xpAfterFreeze = new ArrayList<>();
        /** True from the moment time stops until it starts again. Nobody else acts in between. */
        boolean frozen;
        boolean struckWhileFrozen;
        boolean fightClosed;
        boolean crowdAttacked;
        /** The player planned more blows than they could pay for. The plan ends there, and they choose what happens next. */
        boolean freezeRanOut;
        boolean fled;
        DtEncounterEnemy lastStruck;
        boolean lastStrikeHit;
        /** Killed in stopped time, so they only go down once it starts again. */
        final List<String> frozenDead = new ArrayList<>();
        /** Limbs taken in stopped time. They come away when time starts again. */
        final List<FrozenLimb> frozenLimbs = new ArrayList<>();
        /** Whose limb this attack goes for, so a sweep across a whole group only maims the one it was aimed at. */
        Long limbTargetId;
        /** A limb taken this turn starts bleeding next turn, so taking one doesn't kill by itself. */
        /** Someone else's blow or a wound's bleeding kills without the avatar doing anything to the body. */
        boolean killedByOther;
        boolean avatarKilled;
        boolean avatarKilledInStoppedTime;
        int lastHitOnAvatar;

        void calc(String format, Object... args) {
            // A line that isn't indented starts a new block, which is what makes the text readable at a glance.
            if (!calculation.isEmpty() && !format.startsWith(" ")) calculation.append('\n');
            calculation.append(String.format(Locale.ROOT, format, args)).append('\n');
        }

        public String engineResults() {
            return outcomes.isEmpty() ? "- The player takes no uncertain action." : "- " + String.join("\n- ", outcomes);
        }
    }

    private final GameStore store;
    private final DiceHelper dice;

    public ActionResolver(GameStore store, DiceHelper dice) {
        this.store = store;
        this.dice = dice;
    }

    // =====================================================================
    // Validation: a blocked action costs nothing and spends no turn.
    // =====================================================================

    /**
     * A strip torn from a shirt, a coat off their back or a stone from the ground isn't an inventory item, and refusing it because "you
     * don't have one" makes no sense. It happens as an ordinary action. It's only story, so it can't be used to conjure up a potion's effect.
     */
    public List<IntentAction> makeDoWithWhatsAtHand(DtCharacter avatar, List<PlayerInputHelper.Segment> segments, List<IntentAction> actions, String lastScene, List<String> notes) {
        String done = String.join(" ", segments.stream().filter(PlayerInputHelper.Segment::action).map(PlayerInputHelper.Segment::text).toList());
        List<IntentAction> out = new ArrayList<>();
        for (IntentAction a : actions) {
            String name = a.itemName();
            String type = lower(a.type());
            if ("tame".equals(type) && BEFRIENDS.matcher(done).find()) {
                out.add(new IntentAction("other", "", a.targetName(), "", false, false, "", "", "", 0, "", false, "", "", "", false, false, 0));
                notes.add("The avatar tries to win over an animal with patience. It may come closer or take food, but this isn't taming, and it doesn't become theirs or join them in this scene.");
                continue;
            }
            if ("attack".equals(type) && !a.wholeFight() && a.targetName() != null && !a.targetName().isBlank() && aimedByHabit(avatar, a.targetName(), done)
                    && !(Limbs.isLimb(a.weakPoint()) && surrenderedTarget(avatar.getGame(), a.targetName()).isPresent())) {
                // Going for a prisoner's arm is a choice, so "I cut off its arm" means them. A bare "I shoot again" doesn't.
                // "I shoot again" doesn't mean the one who just gave up or ran. The intent parser reaches for the last name it saw.
                if (!store.enemies.findByGameIdAndActiveTrue(avatar.getGame().getId()).isEmpty()) {
                    out.add(new IntentAction("attack", "", "", a.weakPoint(), a.weakPointReachable(), a.heavyAttack(), "", a.difficulty(), a.relevantStat(), 0, "", false, "", "", "", a.weaponUltimate(), false, 0, a.condition(), a.untilDown()));
                } else {
                    out.add(new IntentAction("other", "", "", "", false, false, "", "", "", 0, "", false, "", "", "", false, false, 0));
                    notes.add("The avatar readies another blow, but nobody here is fighting any more, so it hits nobody. Anyone who gave up isn't touched, and anyone who ran is gone.");
                }
                continue;
            }
            Optional<DtCharacterPower> staffSpell = "attack".equals(type) && (a.wholeFight() || a.untilDown()) && SoulWeaponCatalog.ARCHMAGE_STAFF.equals(avatar.getSoulWeapon())
                    ? store.findKnownPower(avatar, ARCANE_BOLT) : Optional.empty();
            if (staffSpell.isPresent() && staffSpell.get().getCooldownLeft() == 0
                    && currentMpCost(avatar, staffSpell.get().getPower(), def(staffSpell.get())) <= avatar.getMp()) {
                // A mage fighting to the end casts: the staff's own blow barely scratches anything. The spell's repeats are paid for as usual.
                out.add(new IntentAction("use_power", staffSpell.get().getPower().getName(), a.targetName(), a.weakPoint(), a.weakPointReachable(), false, "", a.difficulty(), a.relevantStat(),
                        0, "", a.wholeFight(), "", "", "", false, false, 0, a.condition(), a.untilDown()));
                continue;
            }
            if ("attack".equals(type) && !a.weaponUltimate() && (a.improvised() || BARE_BLOW.matcher(done).find()) && !WEAPON_WORDS.matcher(done).find()) {
                out.add(new IntentAction("check", "", a.targetName(), "", false, false, "", "normal", "DEX", 0, "", false, "", "", "", false, false, 0));
                notes.add("The avatar hits with nothing that's really a weapon. If it succeeds it stings, blinds or distracts for a moment, but it does little harm and kills nobody.");
                continue;
            }
            if ("eat".equals(type) && !a.recipientPresent() && name != null && store.findInInventory(avatar, name).isEmpty()
                    && (a.improvised() || FOUND_FOOD.matcher(name).find() || FOUND_FOOD.matcher(done).find())) {
                out.add(new IntentAction("other", "", "", "", false, false, name, "", "", 0, "", false, "", "", "", false, false, 0));
                notes.add("The avatar eats or drinks a little of what's at hand: " + name + ". It's a mouthful, and doesn't take away real hunger.");
                continue;
            }
            if ("sell".equals(type) && name != null && !BODY_WORDS.matcher(name).find() && CLOTHES.matcher(name).find() && store.findOwned(avatar, name).isEmpty()) {
                out.add(new IntentAction("other", "", a.targetName(), "", false, false, name, "", "", 0, "", false, "", "", "", false, false, 0));
                notes.add("The avatar offers the " + name + " they're wearing for sale. Worn clothes are worth almost nothing, a few copper at most, and only if someone here wants them.");
                continue;
            }
            boolean needsOwning = NEEDS_OWNING.contains(type) && name != null && !name.isBlank();
            boolean carried = !needsOwning || namesSoulWeapon(avatar, name) || BODY_WORDS.matcher(name).find()
                    || store.findOwned(avatar, name).isPresent() || store.findInInventory(avatar, name).isPresent();
            if (carried || !(a.improvised() || CLOTHES.matcher(name).find() || FOUND_FOOD.matcher(name).find() || MAKES_DO.matcher(done).find() || sceneShows(lastScene, name))) {
                out.add(a);
                continue;
            }
            out.add(new IntentAction("other", "", a.targetName(), "", false, false, name, "", "", 0, "", false, "", "", "", false, false, 0));
            notes.add("The avatar makes do with what's at hand: " + name + ". If it's clothing, it's what the avatar has on, so they take it off themself. It's part of the story only. It isn't an item anyone keeps on their sheet, and it restores no health or strength, though a bandage can slow bleeding and comfort someone.");
        }
        return out;
    }

    /** True if the attack names someone out of the fight, but the player's own words never pointed at them. */
    private boolean aimedByHabit(DtCharacter avatar, String target, String done) {
        String wanted = target.trim().toLowerCase();
        boolean outOfFight = store.enemies.findByGameId(avatar.getGame().getId()).stream()
                .anyMatch(e -> !Boolean.TRUE.equals(e.getActive()) && e.getHp() > 0 && !LEFT_BEHIND.equals(e.getMoraleState()) && e.getLabel().toLowerCase().equals(wanted));
        return outOfFight && !POINTS_AT_SOMEONE.matcher(done).find()
                && Arrays.stream(wanted.split(" ")).noneMatch(w -> Pattern.compile("\\b" + Pattern.quote(w) + "\\b", Pattern.CASE_INSENSITIVE).matcher(done).find());
    }

    /**
     * "Cut its neck until it dies, then behead it" used to lose the beheading, because the engine only records the death. What the player
     * wrote goes to the narrator with the kill. In stopped time the cut is made, but nothing comes away until time starts again.
     */
    public void carryOutWhatThePlayerWrote(List<PlayerInputHelper.Segment> segments, Resolution res) {
        if (!res.avatarKilled) return;
        String done = String.join(" ", segments.stream().filter(PlayerInputHelper.Segment::action).map(PlayerInputHelper.Segment::text).toList());
        if (done.isBlank()) return;
        String wrote = "The player wrote what the avatar does: \"" + done + "\" Anything in it about how the kill is done or what's done to the body, such as beheading it, is physically possible and really happens, so show it.";
        int starts = indexOfOutcome(res, "Time starts again here");
        if (!res.avatarKilledInStoppedTime || starts < 0) {
            res.outcomes.add(wrote);
            return;
        }
        int falls = indexOfOutcome(res, "Now, and not before");
        res.outcomes.add(falls < 0 ? res.outcomes.size() : falls + 1, "Only now does what the avatar did in the stillness show: a head or limb that was cut through comes away as the body goes down, not before.");
        res.outcomes.add(starts, wrote + " Time is stopped, so the blade goes all the way through, but nothing comes away: a severed head or limb stays exactly in place on the frozen body until time starts again.");
    }

    private static int indexOfOutcome(Resolution res, String start) {
        for (int i = 0; i < res.outcomes.size(); i++) {
            if (res.outcomes.get(i).startsWith(start)) return i;
        }
        return -1;
    }

    /** The scene just had this thing in it, such as a rope someone holds or a lantern on a rock. Common words like "the" don't count. */
    private static boolean sceneShows(String scene, String name) {
        if (scene == null) return false;
        String lowered = scene.toLowerCase();
        return Arrays.stream(name.toLowerCase().split("[^a-z]+")).filter(w -> w.length() >= 4)
                .anyMatch(w -> Pattern.compile("\\b" + Pattern.quote(w) + "\\b").matcher(lowered).find());
    }

    /** Returns the reason shown to the player, or null if every action is possible. */
    public String findBlockedReason(DtGame game, DtCharacter avatar, List<IntentAction> actions) {
        // A conditional step may never happen, so it can't block the turn. It's checked when its moment comes.
        return firstProblem(game, avatar, withSoulWeaponInHand(game, avatar, actions).stream().filter(a -> !isConditional(a)).toList());
    }

    private static boolean isConditional(IntentAction action) {
        return !lower(action.condition()).isBlank();
    }

    private String firstProblem(DtGame game, DtCharacter avatar, List<IntentAction> actions) {
        int mp = avatar.getMp();
        int stamina = avatar.getStamina();
        long money = avatar.getMoneyCp();

        for (IntentAction action : actions) {
            String type = lower(action.type());
            switch (type) {
                case "use_power" -> {
                    String name = action.powerName();
                    Optional<DtCharacterPower> known = store.findKnownPower(avatar, name);
                    if (known.isEmpty()) {
                        List<String> knownNames = store.characterPowers.findByCharacterId(avatar.getId()).stream().map(p -> p.getPower().getName()).toList();
                        return "You can't use " + name + " — you've never learned it. You could train with a teacher or find a book or scroll that teaches it."
                                + (knownNames.isEmpty() ? "" : " You can use: " + String.join(", ", knownNames) + ".");
                    }
                    DtCharacterPower row = known.get();
                    DtPower power = row.getPower();
                    if (StartingSkillCatalog.APPRAISAL_EYE.equals(power.getCode())) return PlayerInputHelper.APPRAISE_FROM_THE_SHEET;
                    PowerDef def = GameDefs.read(power.getDefinition(), PowerDef.class);
                    String reason = powerRequirementProblem(avatar, power, def);
                    if (reason != null) return reason;
                    if ("spell".equals(power.getType())) {
                        String blockedBy = statusBlocking(avatar, "cast_spells");
                        if (blockedBy != null) return "You can't cast " + power.getName() + " — you're affected by " + blockedBy + ".";
                    }
                    if (row.getCooldownLeft() > 0) {
                        return "You can't use " + power.getName() + " yet — it needs " + row.getCooldownLeft() + " more turn(s) to recover.";
                    }
                    int mpCost = currentMpCost(avatar, power, def);
                    if (mpCost > mp) {
                        return "You can't cast " + power.getName() + " — it costs " + mpCost + " MP and you have " + mp + " MP.";
                    }
                    if (def.staminaCost() > stamina) {
                        return "You can't use " + power.getName() + " — it costs " + def.staminaCost() + " Stamina and you have " + stamina + ".";
                    }
                    mp -= mpCost;
                    stamina -= def.staminaCost();
                }
                case "attack" -> {
                    if (action.heavyAttack()) {
                        if (stamina < HEAVY_ATTACK_STAMINA) {
                            return "You can't make a heavy attack — it costs " + HEAVY_ATTACK_STAMINA + " Stamina and you have " + stamina + ".";
                        }
                        stamina -= HEAVY_ATTACK_STAMINA;
                    }
                    // Fighting to the end doesn't depend on who has run off by now.
                    String reason = action.wholeFight() ? null : deadTargetProblem(game, action.targetName());
                    if (reason != null) return reason;
                }
                case "flee" -> {
                    String method = lower(action.fleeMethod());
                    if (method.equals("spell")) {
                        Optional<DtCharacterPower> known = store.findKnownPower(avatar, action.powerName());
                        if (known.isEmpty()) {
                            return "You can't escape with " + blankTo(action.powerName(), "a spell") + " — you've never learned it.";
                        }
                        int cost = currentMpCost(avatar, known.get().getPower(), GameDefs.read(known.get().getPower().getDefinition(), PowerDef.class));
                        if (cost > mp) {
                            return "You can't cast " + known.get().getPower().getName() + " — it costs " + cost + " MP and you have " + mp + " MP.";
                        }
                        mp -= cost;
                    } else if (method.equals("item")) {
                        if (store.findInInventory(avatar, action.itemName()).isEmpty()) {
                            return "You can't use " + blankTo(action.itemName(), "that item") + " — you don't have one.";
                        }
                    } else {
                        if (stamina < FLEE_STAMINA) {
                            return "You can't run — sprinting costs " + FLEE_STAMINA + " Stamina and you have " + stamina + ".";
                        }
                        stamina -= FLEE_STAMINA;
                    }
                }
                case "use_item", "equip" -> {
                    if (store.findInInventory(avatar, action.itemName()).isEmpty()) {
                        return "You can't use " + blankTo(action.itemName(), "that item") + " — you don't have one.";
                    }
                }
                case "unequip" -> {
                    Optional<DtInventory> entry = store.findInInventory(avatar, action.itemName());
                    if (entry.isEmpty() || entry.get().getSlot() == null) {
                        return "You can't take off " + blankTo(action.itemName(), "that") + " — you aren't wearing it.";
                    }
                }
                case "buy", "pay" -> {
                    long price = priceCp(action);
                    if (price > money) {
                        return MONEY_WORDS.matcher(blankTo(action.itemName(), "")).find()
                                ? "You don't have " + formatMoney(price) + " to hand over. You have " + formatMoney(money) + "."
                                : "You can't afford " + blankTo(action.itemName(), "that") + " — it costs " + formatMoney(price) + " and you have " + formatMoney(money) + ".";
                    }
                    money -= price;
                }
                case "sell" -> {
                    String reason = sellProblem(avatar, action);
                    if (reason != null) return reason;
                }
                case "harvest" -> {
                    String reason = harvestProblem(game, avatar, action);
                    if (reason != null) return reason;
                }
                case "give" -> {
                    String reason = giveProblem(game, avatar, action);
                    if (reason != null) return reason;
                }
                case "drop" -> {
                    String reason = dropProblem(avatar, action);
                    if (reason != null) return reason;
                }
                case "rest" -> {
                    String reason = lodgingProblem(game, avatar, action);
                    if (reason != null) return reason;
                }
                case "eat" -> {
                    String reason = eatProblem(avatar, action);
                    if (reason != null) return reason;
                }
                case "claim" -> {
                    String reason = claimProblem(game, avatar, action);
                    if (reason != null) return reason;
                }
                case "tame" -> {
                    String reason = tameProblem(game, avatar);
                    if (reason != null) return reason;
                }
                case "register" -> {
                    if (game.getGuildRank() != null) return "You're already registered with the Adventurers' Guild, at rank " + game.getGuildRank() + ".";
                    if (!action.recipientPresent()) return "There's no one here who can register you with the Adventurers' Guild. Its clerk can.";
                    if (money < Guild.FEE_CP) {
                        return "You can't afford to register — the Guild's fee is " + formatMoney(Guild.FEE_CP) + " and you have " + formatMoney(money) + ".";
                    }
                    money -= Guild.FEE_CP;
                }
                case "persuade" -> {
                    // Only actions aimed at someone alive. Mourning at a grave or searching a body stays possible.
                    String reason = deadTargetProblem(game, action.targetName());
                    if (reason != null) return reason;
                }
                default -> {
                    // Rest and anything unrecognized are always allowed.
                }
            }
        }
        return null;
    }

    private String powerRequirementProblem(DtCharacter avatar, DtPower power, PowerDef def) {
        if (def.startingSkill()) return null;
        Attrs attrs = store.effectiveAttrs(avatar);
        if (def.requiredStat() > 0) {
            String stat = blankTo(def.scalingStat(), "spell".equals(power.getType()) ? "INT" : "STR");
            int have = "physical_skill".equals(power.getType()) ? Math.max(attrs.str(), attrs.dex()) : attrs.get(stat);
            if (have < def.requiredStat()) {
                return "You can't use " + power.getName() + " — it needs " + stat + " " + def.requiredStat() + " and you have " + have + ".";
            }
        }
        List<String> elements = GameStore.elementsOf(power.getElements());
        int required = def.requiredAffinity();
        if (elements.size() == 2) {
            boolean easierCombos = store.hasSkill(avatar, StartingSkillCatalog.ELEMENTAL_SOVEREIGN) && store.skillLevel(avatar) >= 2;
            required = Math.max(required, easierCombos ? 15 : 21);
        } else if (elements.size() >= 3) {
            required = Math.max(required, 51);
            if (store.hasSkill(avatar, StartingSkillCatalog.ELEMENTAL_SOVEREIGN) && store.skillLevel(avatar) < 5) {
                return "You can't cast " + power.getName() + " yet — Elemental Sovereign must reach level 5.";
            }
        }
        for (String element : elements) {
            int have = store.affinity(avatar, element);
            if (have < Math.max(1, required)) {
                return "You can't cast " + power.getName() + " — it needs " + Math.max(1, required) + " " + element + " affinity and you have " + have + ".";
            }
        }
        return null;
    }

    private String statusBlocking(DtCharacter c, String block) {
        for (DtActiveStatus active : store.activeStatuses.findByCharacterId(c.getId())) {
            List<String> blocks = store.statusDef(active.getStatusEffect()).blocks();
            if (blocks != null && blocks.contains(block)) return active.getStatusEffect().getName();
        }
        return null;
    }

    private String deadTargetProblem(DtGame game, String targetName) {
        if (targetName == null || targetName.isBlank()) return null;
        Optional<DtCharacter> npc = store.characters.findFirstByGameIdAndNameIgnoreCase(game.getId(), targetName.trim());
        if (npc.isPresent() && "dead".equals(npc.get().getStatus())) {
            return "You can't do that — " + npc.get().getName() + " is dead.";
        }
        // Without this, attacking someone who already ran lets the scene bring them back.
        String wanted = targetName.trim().toLowerCase();
        List<DtEncounterEnemy> named = store.enemies.findByGameId(game.getId()).stream().filter(e -> wanted.contains(e.getLabel().toLowerCase())).toList();
        if (!named.isEmpty() && named.stream().noneMatch(e -> Boolean.TRUE.equals(e.getActive()) || List.of(SURRENDERED, LEFT_BEHIND, JOINED).contains(e.getMoraleState()))) {
            DtEncounterEnemy gone = named.getFirst();
            return gone.getHp() > 0
                    ? "You can't do that — " + gone.getLabel() + " got away and isn't here."
                    : "You can't do that — " + gone.getLabel() + " is already dead.";
        }
        return null;
    }

    private String sellProblem(DtCharacter avatar, IntentAction action) {
        String soulBound = soulWeaponProblem(avatar, "sell", action.itemName());
        if (soulBound != null) return soulBound;
        String name = blankTo(action.itemName(), "that");
        Optional<DtInventory> owned = store.findOwned(avatar, action.itemName());
        if (owned.isEmpty()) {
            if (store.findNpc(avatar.getGame().getId(), action.itemName()).isPresent()) return "You can't sell " + name + " — a person isn't yours to sell.";
            if (VAGUE_GOODS.matcher(name).find()) return whichToSell(avatar);
            String unclaimed = unclaimedProblem(avatar, "sell", action.itemName());
            return unclaimed != null ? unclaimed : "You can't sell " + name + " — you don't own one.";
        }
        DtInventory entry = owned.get();
        if (!store.isAtCurrentLocation(avatar, entry)) {
            return "You can't sell " + entry.getItem().getName() + " here — it's at " + entry.getStoredAt().getName() + ".";
        }
        if (action.quantity() > entry.getQuantity()) {
            return "You can't sell " + action.quantity() + " of " + entry.getItem().getName() + " — you only own " + entry.getQuantity() + ".";
        }
        if (saleValueCp(entry.getItem()) <= 0) {
            return "You can't sell " + entry.getItem().getName() + " — no one would pay for it.";
        }
        return null;
    }

    /** "I sell whatever I don't need" can't be guessed at, since the player may want to keep any of it. Asking costs them nothing. */
    private String whichToSell(DtCharacter avatar) {
        List<String> goods = store.inventory.findByCharacterId(avatar.getId()).stream()
                .filter(e -> e.getSlot() == null && e.getQuantity() > 0 && store.isAtCurrentLocation(avatar, e) && saleValueCp(e.getItem()) > 0)
                .map(e -> e.getItem().getName()).distinct().toList();
        return goods.isEmpty() ? "You don't have anything to sell." : "Say which you want to sell. You have: " + String.join(", ", goods) + ".";
    }

    /** The soul-bound weapon isn't an item and can't leave the avatar, so it gets its own answer. */
    private String soulWeaponProblem(DtCharacter avatar, String verb, String itemName) {
        if (!namesSoulWeapon(avatar, itemName)) return null;
        return SoulWeaponCatalog.find(avatar.getSoulWeapon())
                .map(w -> "You can't " + verb + " your " + w.name() + " — it's bound to your soul.")
                .orElse(null);
    }

    private static boolean namesSoulWeapon(DtCharacter avatar, String name) {
        String wanted = name == null ? "" : name.toLowerCase().trim();
        if (wanted.isEmpty() || avatar.getSoulWeapon() == null) return false;
        return SoulWeaponCatalog.find(avatar.getSoulWeapon())
                .filter(w -> w.name().toLowerCase().contains(wanted) || wanted.contains(w.name().toLowerCase()))
                .isPresent();
    }

    /**
     * The soul weapon comes to hand at will and isn't in the inventory or the known powers, so the intent parser naming it as an
     * item or a power mustn't block the turn. Drawing or sheathing it is free, and using it in a fight is an attack.
     */
    private List<IntentAction> withSoulWeaponInHand(DtGame game, DtCharacter avatar, List<IntentAction> actions) {
        boolean canStrike = !store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()
                && actions.stream().noneMatch(a -> "attack".equals(lower(a.type())));
        List<IntentAction> out = new ArrayList<>();
        for (IntentAction a : actions) {
            String type = lower(a.type());
            boolean isPower = "use_power".equals(type);
            String name = isPower ? a.powerName() : a.itemName();
            boolean misread = isPower
                    ? store.findKnownPower(avatar, name).isEmpty()
                    : List.of("use_item", "equip", "unequip").contains(type) && store.findInInventory(avatar, name).isEmpty();
            if (!misread || !namesSoulWeapon(avatar, name)) {
                out.add(a);
            } else if (canStrike && (isPower || "use_item".equals(type))) {
                out.add(new IntentAction("attack", "", a.targetName(), a.weakPoint(), a.weakPointReachable(), a.heavyAttack(), "", a.difficulty(), a.relevantStat(),
                        a.moneyCostCp(), a.argumentQuality(), a.wholeFight(), a.fleeMethod(), a.restType(), a.environment(), a.weaponUltimate(), a.recipientPresent(), a.quantity(), a.condition(), a.untilDown()));
                canStrike = false;
            }
        }
        return out;
    }

    private String giveProblem(DtGame game, DtCharacter avatar, IntentAction action) {
        String soulBound = soulWeaponProblem(avatar, "give away", action.itemName());
        if (soulBound != null) return soulBound;
        String name = blankTo(action.itemName(), "that");
        Optional<DtInventory> owned = store.findOwned(avatar, action.itemName());
        if (owned.isEmpty()) {
            String unclaimed = unclaimedProblem(avatar, "give away", action.itemName());
            return unclaimed != null ? unclaimed : "You can't give " + name + " away — you don't own one.";
        }
        DtInventory entry = owned.get();
        if (!store.isAtCurrentLocation(avatar, entry)) {
            return "You can't give " + entry.getItem().getName() + " away from here — it's at " + entry.getStoredAt().getName() + ".";
        }
        if (action.quantity() > entry.getQuantity()) {
            return "You can't give away " + action.quantity() + " of " + entry.getItem().getName() + " — you only own " + entry.getQuantity() + ".";
        }
        String reason = deadTargetProblem(game, action.targetName());
        if (reason != null) return reason;
        if (action.targetName() == null || action.targetName().isBlank()) {
            return "You can't give " + entry.getItem().getName() + " away — there's no one to give it to.";
        }
        // Someone the story hasn't met can be looked for. Someone known who is elsewhere can't be handed anything.
        if (!action.recipientPresent() && store.findNpc(game.getId(), action.targetName()).isPresent()) {
            return "You can't give " + entry.getItem().getName() + " to " + action.targetName() + " — they aren't here.";
        }
        return null;
    }

    private String dropProblem(DtCharacter avatar, IntentAction action) {
        String soulBound = soulWeaponProblem(avatar, "drop", action.itemName());
        if (soulBound != null) return soulBound;
        Optional<DtInventory> owned = store.findOwned(avatar, action.itemName());
        if (owned.isEmpty()) {
            return "You can't get rid of " + blankTo(action.itemName(), "that") + " — you don't own one.";
        }
        if (action.quantity() > owned.get().getQuantity()) {
            return "You can't get rid of " + action.quantity() + " of " + owned.get().getItem().getName() + " — you only own " + owned.get().getQuantity() + ".";
        }
        return null;
    }

    private String harvestProblem(DtGame game, DtCharacter avatar, IntentAction action) {
        if (picksSomethingUp(game, avatar, action)) return null;
        if (!store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            return "You can't harvest anything during a fight.";
        }
        Optional<DtInventory> corpse = findCorpseToHarvest(avatar, action.itemName());
        // Cutting into an unclaimed body is claiming it, so the claim happens first when the turn plays out.
        if (corpse.isEmpty() && !matchUnclaimed(avatar, action.itemName()).isEmpty()) return null;
        if (corpse.isEmpty()) {
            return unclaimedCorpsesHere(avatar).isEmpty()
                    ? "You can't harvest that — you don't own a corpse here."
                    : "You can't harvest that yet — the corpse isn't yours until you claim it.";
        }
        if (action.quantity() > corpse.get().getQuantity()) {
            return "You can't harvest " + action.quantity() + " of " + corpse.get().getItem().getName() + " — there are only " + corpse.get().getQuantity() + ".";
        }
        return null;
    }

    /** The named corpse here, or the only kind of corpse here when the player names a part instead, such as "the tusks". */
    /** "I pick up the cleaver" can reach the engine as a harvest. Taking an object needs no corpse, and mustn't cut up one the avatar owns. */
    private boolean picksSomethingUp(DtGame game, DtCharacter avatar, IntentAction action) {
        String name = action.itemName();
        if (name == null || name.isBlank() || BODY_WORDS.matcher(name).find()) return false;
        String wanted = name.toLowerCase().trim();
        boolean namesCorpse = store.inventory.findByCharacterId(avatar.getId()).stream()
                .anyMatch(e -> ITEM_TYPE_CORPSE.equals(e.getItem().getType()) && e.getItem().getName().toLowerCase().contains(wanted));
        boolean namesMonster = store.monsters.findByGameId(game.getId()).stream().anyMatch(m -> m.getName().toLowerCase().contains(wanted) || wanted.contains(m.getName().toLowerCase()));
        return !namesCorpse && !namesMonster;
    }

    private Optional<DtInventory> findCorpseToHarvest(DtCharacter avatar, String name) {
        List<DtInventory> here = store.inventory.findByCharacterId(avatar.getId()).stream()
                .filter(e -> ITEM_TYPE_CORPSE.equals(e.getItem().getType()) && e.getQuantity() > 0 && e.getStoredAt() != null && store.isAtCurrentLocation(avatar, e))
                .toList();
        if (here.isEmpty()) return Optional.empty();
        if (name != null && !name.isBlank()) {
            String wanted = name.toLowerCase().trim();
            Optional<DtInventory> named = here.stream().filter(e -> e.getItem().getName().toLowerCase().contains(wanted)).findFirst();
            if (named.isPresent()) return named;
        }
        return here.size() == 1 ? Optional.of(here.getFirst()) : Optional.empty();
    }

    /** What a buyer pays. Corpses, parts and materials pay full value; made goods sell for half their price, so buying and reselling can't earn money. */
    public static long saleValueCp(DtItem item) {
        boolean materials = ITEM_TYPE_CORPSE.equals(item.getType()) || ITEM_TYPE_PARTS.equals(item.getType()) || "material".equals(item.getType());
        return materials ? item.getPriceCp() : item.getPriceCp() / 2;
    }

    private String tameProblem(DtGame game, DtCharacter avatar) {
        if (!store.hasSkill(avatar, StartingSkillCatalog.MONSTER_SOVEREIGN)) {
            return "You can't tame monsters — that takes the Monster Sovereign gift, which you don't have.";
        }
        Optional<String> code = store.flag(game.getId(), "tame_candidate");
        if (code.isEmpty()) {
            return "You can't tame anything right now — only a monster you've just defeated can be tamed.";
        }
        Optional<DtMonster> monster = store.monsters.findFirstByGameIdAndCode(game.getId(), code.get());
        if (monster.isEmpty()) {
            return "You can't tame anything right now — only a monster you've just defeated can be tamed.";
        }
        MonsterDef def = GameDefs.read(monster.get().getDefinition(), MonsterDef.class);
        if ("boss".equals(monster.get().getRankCode()) || def.intelligent()) {
            return "You can't tame the " + monster.get().getName() + " — bosses and intelligent beings can't be tamed.";
        }
        if (store.flagInt(game.getId(), "tamed_count") >= StartingSkillCatalog.tameMax(store.skillLevel(avatar))) {
            return "You can't tame another monster — you're already at your limit.";
        }
        return null;
    }

    public int currentMpCost(DtCharacter avatar, DtPower power, PowerDef def) {
        if (StartingSkillCatalog.TIME_STOP.equals(power.getCode())) {
            return StartingSkillCatalog.timeStopMp();
        }
        if (StartingSkillCatalog.APPRAISAL_EYE.equals(power.getCode())) {
            return Appraisal.MP_PER_SECTION;
        }
        if ("spell".equals(power.getType()) && SoulWeaponCatalog.ARCHMAGE_STAFF.equals(avatar.getSoulWeapon())) {
            return weaponLevel(avatar) >= 5 ? 0 : def.mpCost() / 2;
        }
        return def.mpCost();
    }

    // =====================================================================
    // Resolution: pay costs and roll.
    // =====================================================================

    public Resolution resolve(DtGame game, DtCharacter avatar, List<IntentAction> actions) {
        Resolution res = new Resolution();
        if (applyNeeds(game, avatar, res)) return res;
        res.inCombat = !store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty();
        if (res.inCombat && store.enemies.findByGameIdAndActiveTrue(game.getId()).stream()
                .anyMatch(e -> "boss".equals(e.getMonster().getRankCode()))) {
            res.bigMoment = true;
        }

        String frozenBy = statusBlocking(avatar, "act");
        if (frozenBy != null) {
            res.outcomes.add("The avatar can't act this turn because of " + frozenBy + "; whatever the player tried simply doesn't happen.");
            res.calc("%s: no action possible", frozenBy);
            enemiesAct(game, avatar, res);
            crowdPresses(game, avatar, res);
            return res;
        }

        List<IntentAction> steps = withSoulWeaponInHand(game, avatar, actions);
        res.defending = steps.stream().anyMatch(IntentAction::defending);
        if (res.defending && !store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            if (avatar.getStamina() < DEFEND_STAMINA) {
                res.defending = false;
                res.calc("Too tired to keep a guard up: defending costs %d Stamina, and there's %d left", DEFEND_STAMINA, avatar.getStamina());
                res.outcomes.add("The avatar tries to keep their guard up, but they're too exhausted: their arms won't hold it, so the blows come in as if they weren't defending.");
            } else {
                int before = avatar.getStamina();
                spend(game, avatar, "stamina", DEFEND_STAMINA, "Defending");
                res.calc("Defending costs %d Stamina: Stamina %d → %d", DEFEND_STAMINA, before, avatar.getStamina());
            }
        }
        boolean hasConditions = steps.stream().anyMatch(ActionResolver::isConditional);
        boolean previousSkipped = false;
        for (IntentAction action : steps) {
            if (res.avatarDied || res.freezeRanOut) break;
            if ("unknown".equals(lower(action.condition()))) {
                res.calc("Stopped before: %s (the condition is for the story to show)", describeStep(action));
                res.outcomes.add("The player will only do this next if something the scene must show turns out to be so: " + describeStep(action)
                        + ". The avatar doesn't do it, or anything after it, yet. Play the scene up to that point and end it there so the player can choose.");
                break;
            }
            if (hasConditions) {
                String unmet = unmetCondition(game, avatar, action, res);
                if (unmet != null) {
                    res.calc("Skipped: %s (%s)", describeStep(action), unmet);
                    if (!previousSkipped) {
                        res.outcomes.add("The player planned this next only under a condition that didn't happen (" + unmet + "), so the avatar does not do it: "
                                + describeStep(action) + ". Don't narrate it happening. End the scene here so the player can choose what to do.");
                    }
                    previousSkipped = true;
                    continue;
                }
            }
            previousSkipped = false;
            switch (lower(action.type())) {
                case "attack" -> resolveAttack(game, avatar, action, null, res);
                case "use_power" -> resolvePower(game, avatar, action, res);
                case "flee" -> resolveFlee(game, avatar, action, res);
                case "check" -> resolveCheck(game, avatar, action, res);
                case "persuade" -> resolvePersuade(game, avatar, action, res);
                case "order_allies" -> resolveOrder(game, action, res);
                case "use_item" -> resolveUseItem(game, avatar, action, res);
                case "equip" -> resolveEquip(avatar, action, res);
                case "unequip" -> resolveUnequip(avatar, action, res);
                case "buy" -> resolveBuy(game, avatar, action, res);
                case "pay" -> resolvePay(game, avatar, action, res);
                case "eat" -> resolveEat(game, avatar, action, res);
                case "rest" -> resolveRest(game, avatar, action, res);
                case "sell" -> resolveSell(game, avatar, action, res);
                case "harvest" -> resolveHarvest(game, avatar, action, res);
                case "give" -> resolveGive(game, avatar, action, res);
                case "drop" -> resolveDrop(game, avatar, action, res);
                case "claim" -> resolveClaim(game, avatar, action, res);
                case "tame" -> resolveTame(game, avatar, res);
                case "register" -> resolveRegister(game, avatar, res);
                default -> {
                    // Talk, movement and the like need no roll; the narrator handles them.
                }
            }
        }
        endFreeze(game, avatar, res);
        fightGoesOn(game, avatar, res);
        enemiesAct(game, avatar, res);
        // Talking or standing still in front of an army doesn't stop it.
        if (!res.crowdAttacked) crowdPresses(game, avatar, res);
        return res;
    }

    /** Returns why this step can't happen right now, or null if it goes ahead. Only the engine's own results decide this. */
    private String unmetCondition(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        DtEncounterEnemy struck = res.lastStruck;
        String unmet = switch (lower(action.condition())) {
            case "target_died" -> struck == null ? "there was no attack" : struck.getHp() > 0 ? struck.getLabel() + " is still alive" : null;
            case "target_survived" -> struck == null ? "there was no attack" : struck.getHp() <= 0 ? struck.getLabel() + " is dead" : null;
            case "attack_hit" -> struck == null ? "there was no attack" : res.lastStrikeHit ? null : "the attack missed";
            case "attack_missed" -> struck == null ? "there was no attack" : res.lastStrikeHit ? "the attack hit" : null;
            case "time_stop_left" -> res.frozen && canPayBlow(avatar, res) ? null : "time is no longer stopped";
            default -> null;
        };
        if (unmet != null) return unmet;
        if ("attack".equals(lower(action.type())) && isConditional(action) && store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            return "no enemies are left";
        }
        return firstProblem(game, avatar, List.of(action));
    }

    private static String describeStep(IntentAction action) {
        String name = String.join(" ", List.of(blankTo(action.powerName(), ""), blankTo(action.itemName(), ""), blankTo(action.targetName(), ""))).trim().replaceAll(" +", " ");
        return lower(action.type()).replace('_', ' ') + (name.isEmpty() ? "" : " " + name);
    }

    // ----- Commands -----

    /** Returns the reason shown to the player, or null if the command can run. No AI call is made for a refused command. */
    public String findCommandBlockedReason(DtGame game, PlayerInputHelper.Command command) {
        return switch (command.name()) {
            case PlayerInputHelper.SKIP -> store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()
                    ? null : "You can't skip during a fight. Fight, flee or talk your way out first.";
            case PlayerInputHelper.CONTINUE -> null;
            case PlayerInputHelper.APPRAISE -> PlayerInputHelper.APPRAISE_FROM_THE_SHEET;
            default -> "There's no /" + command.name() + " command. You can use /skip, /skip with a condition such as /skip until arrived, or /continue.";
        };
    }

    public Resolution resolveCommand(DtGame game, DtCharacter avatar, PlayerInputHelper.Command command) {
        Resolution res = new Resolution();
        if (applyNeeds(game, avatar, res)) return res;
        if (PlayerInputHelper.SKIP.equals(command.name())) {
            res.outcomes.add(command.argument().isBlank()
                    ? "Skip: time passes until the nearest interesting event."
                    : "Skip: time passes until this condition is met, unless something important interrupts first: " + command.argument());
            res.calc("Skip: no rolls");
            return res;
        }
        // Continue: the avatar does nothing new. In a fight, that means holding back while everyone else acts.
        if (store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            res.outcomes.add("Continue: the avatar does and says nothing new. Move the scene forward through other characters and the world.");
            return res;
        }
        res.inCombat = true;
        res.outcomes.add("Continue: the avatar holds back and takes no action this moment, while the fight goes on around them.");
        res.calc("You hold back");
        alliesAct(game, res);
        enemiesAct(game, avatar, res);
        crowdPresses(game, avatar, res);
        return res;
    }

    /** Days that pass in a skip include sleeping rough: the same as a full sleep at camp. */
    public void restThroughSkippedNight(DtGame game, DtCharacter avatar, Resolution res) {
        res.calc("A night passes during the skip:");
        resolveRest(game, avatar, new IntentAction("rest", "", "", "", false, false, "", "", "", 0, "", false, "", "full", "camp", false, false, 0), res);
    }

    // ----- Rolls -----

    /** Roll 1 with Fate Rewrite applied automatically; the player never decides on rerolls. */
    private Outcome rollAction(DtGame game, DtCharacter avatar, String label, double chance, Resolution res) {
        Attrs attrs = store.effectiveAttrs(avatar);
        if (res.frozen && !res.strikingWhileFrozen && !canPayBlow(avatar, res)) endFreeze(game, avatar, res);
        if (res.frozen) {
            res.calc("%s: time is stopped — automatic success", label);
            if (!res.strikingWhileFrozen) payBlow(game, avatar, res);
            return Outcome.SUCCESS;
        }
        int roll = dice.d100();
        res.calc("%s: rolled %d, needed %.0f or less", label, roll, chance);
        Outcome first = DiceHelper.firstRollOutcome(roll, chance);
        if (first == null && spendReroll(game, avatar, res)) {
            int reroll = bestFateRoll(avatar);
            res.calc("  Fate Rewrite rerolls: rolled %d", reroll);
            first = DiceHelper.firstRollOutcome(reroll, chance);
        }
        if (first != null) return first;

        res.failedRoll = true;
        double[] odds = RulesHelper.failureOdds(attrs.luk());
        int tierRoll = dice.d100();
        Outcome tier = DiceHelper.failureTier(tierRoll, odds);
        res.calc("  Failed. How bad: rolled %d → %s (odds: minor %.0f%%, normal %.0f%%, major %.0f%%)", tierRoll, tier.label(), odds[0], odds[1], odds[2]);
        if (tier != Outcome.MINOR_FAILURE && spendReroll(game, avatar, res)) {
            int reroll = bestFateRoll(avatar);
            tier = DiceHelper.failureTier(reroll, odds);
            res.calc("  Fate Rewrite rerolls how bad: rolled %d → %s", reroll, tier.label());
        }
        return tier;
    }

    private int bestFateRoll(DtCharacter avatar) {
        int roll = dice.d100();
        return store.skillLevel(avatar) >= 5 ? Math.min(roll, dice.d100()) : roll;
    }

    private boolean spendReroll(DtGame game, DtCharacter avatar, Resolution res) {
        if (!store.hasSkill(avatar, StartingSkillCatalog.FATE_REWRITE)) return false;
        Optional<DtCharacterPower> row = findSkillRow(avatar, StartingSkillCatalog.FATE_REWRITE);
        if (row.isEmpty()) return false;
        if (row.get().getUsesToday() >= StartingSkillCatalog.fateRerolls(store.skillLevel(avatar))) return false;
        row.get().setUsesToday(row.get().getUsesToday() + 1);
        return true;
    }

    private Optional<DtCharacterPower> findSkillRow(DtCharacter avatar, String code) {
        return store.characterPowers.findByCharacterId(avatar.getId()).stream()
                .filter(p -> code.equals(p.getPower().getCode())).findFirst();
    }

    // ----- Combat -----

    private void resolveAttack(DtGame game, DtCharacter avatar, IntentAction action, DtCharacterPower power, Resolution res) {
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
        res.playerAttacked = true;
        Optional<DtEncounterEnemy> prisoner = surrenderedTarget(game, action.targetName());
        if (prisoner.isEmpty() && active.isEmpty() && store.findNpc(game.getId(), action.targetName()).isEmpty()) {
            // Nobody is left to fight, and nobody new was named, so a blow can only be meant for whoever gave up, whatever the player called them.
            prisoner = store.enemies.findByGameIdAndMoraleState(game.getId(), SURRENDERED).stream().findFirst();
        }
        if (prisoner.isPresent()) {
            if (aimsAtLimb(action, power)) maimPrisoner(game, avatar, action, power, prisoner.get(), res);
            else executePrisoner(game, avatar, prisoner.get(), res);
            return;
        }
        if (active.isEmpty()) {
            if (action.targetName() == null || action.targetName().isBlank() || action.wholeFight()) {
                res.calc("Nobody here to fight");
                res.outcomes.add("The avatar looks for someone to fight, but no enemy is here. Nothing happens, and nobody appears unless the story brings them.");
                return;
            }
            // Something that can't fight back: an uncertain feat. The scene can start an encounter from it.
            resolveCheck(game, avatar, action, res);
            return;
        }
        if (aimsAtBystander(game, active, action.targetName())) {
            // Attacking a registered NPC mid-fight is a risky act against them, not a swing at the nearest enemy.
            resolveCheck(game, avatar, action, res);
            return;
        }
        res.inCombat = true;
        int rolls = action.wholeFight() || action.untilDown() ? MAX_FIGHT_ROLLS : 1;
        // "Until it dies" stays on one enemy: when that one is gone, moving on is a separate step of the plan.
        Long stayOn = action.untilDown() && !action.wholeFight() ? chooseTarget(active, action.targetName()).getId() : null;
        for (int i = 0; i < rolls; i++) {
            active = store.enemies.findByGameIdAndActiveTrue(game.getId());
            if (active.isEmpty() || res.avatarDied) break;
            if (stayOn != null && active.stream().noneMatch(e -> stayOn.equals(e.getId()))) break;
            if (i > 0 && avatar.getHp() * 4 <= store.maxHp(avatar) && active.stream().anyMatch(ActionResolver::isCrowd)) {
                res.outcomes.add("The avatar is too badly hurt to keep pressing into the crowd, and stops.");
                break;
            }
            // Time stays stopped for as long as the blows can be paid for. The Katana's first strike is free.
            boolean freeBlow = power == null && SoulWeaponCatalog.KATANA.equals(avatar.getSoulWeapon()) && store.flag(game.getId(), FIRST_STRIKE_USED).isEmpty();
            if (res.frozen && !freeBlow && !canPayBlow(avatar, res)) {
                res.freezeRanOut = true;
                endFreeze(game, avatar, res);
                res.calc("Out of MP for more blows: the plan stops here");
                res.outcomes.add("The avatar can't keep time stopped any longer, so they stop here and do nothing more that they planned. End the scene so the player can choose what to do next.");
                break;
            }
            boolean paysBlow = res.frozen && !freeBlow;
            res.strikingWhileFrozen = res.frozen;
            if (power != null && i > 0 && !canPayAgain(avatar, power)) {
                res.outcomes.add("The avatar runs out of strength to keep using " + power.getPower().getName() + ".");
                break;
            }
            if (power != null && i > 0) payPower(game, avatar, power, res);
            if (action.heavyAttack() && avatar.getStamina() < HEAVY_ATTACK_STAMINA && i > 0) break;
            if (action.heavyAttack()) {
                int before = avatar.getStamina();
                spend(game, avatar, "stamina", HEAVY_ATTACK_STAMINA, "Heavy attack");
                res.calc("Heavy attack costs %d Stamina: Stamina %d → %d", HEAVY_ATTACK_STAMINA, before, avatar.getStamina());
            }

            String weapon = avatar.getSoulWeapon();
            boolean ultimate = power == null && action.weaponUltimate() && spendWeaponDaily(game, avatar);
            if (ultimate) res.bigMoment = true;

            boolean area = power != null ? "area".equalsIgnoreCase(def(power).target()) : SoulWeaponCatalog.GREATSWORD.equals(weapon);
            res.limbTargetId = aimsAtLimb(action, power) ? chooseTarget(active, action.targetName()).getId() : null;
            if (area) {
                for (DtEncounterEnemy enemy : active) {
                    strikeEnemy(game, avatar, action, power, enemy, ultimate, res);
                }
            } else {
                strikeEnemy(game, avatar, action, power, chooseTarget(active, action.targetName()), ultimate, res);
            }

            boolean castsTwice = power != null && "spell".equals(power.getPower().getType())
                    && SoulWeaponCatalog.ARCHMAGE_STAFF.equals(weapon) && weaponLevel(avatar) >= 4;
            if (castsTwice && !res.avatarDied && canPayAgain(avatar, power)) {
                List<DtEncounterEnemy> remaining = store.enemies.findByGameIdAndActiveTrue(game.getId());
                if (!remaining.isEmpty()) {
                    payPower(game, avatar, power, res);
                    res.calc("Archmage Staff casts %s again", power.getPower().getName());
                    if (area) {
                        for (DtEncounterEnemy enemy : remaining) {
                            strikeEnemy(game, avatar, action, power, enemy, false, res);
                        }
                    } else {
                        strikeEnemy(game, avatar, action, power, chooseTarget(remaining, action.targetName()), false, res);
                    }
                }
            }
            res.strikingWhileFrozen = false;
            if (res.frozen) {
                res.struckWhileFrozen = true;
                if (paysBlow) payBlow(game, avatar, res);
                countBlowsLeft(avatar, res);
                continue;
            }
            alliesAct(game, res);
            checkMorale(game, avatar, res);
            crowdPresses(game, avatar, res);
        }
        if (store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            endFreeze(game, avatar, res);
            closeFightIfOver(game, avatar, res);
        } else if (action.wholeFight()) {
            res.outcomes.add("The fight isn't over; remaining enemies: " + describeEnemies(game) + ".");
        }
    }

    private static int blowsLeft(DtCharacter avatar, Resolution res) {
        return res.timeStopBlowMp <= 0 ? Integer.MAX_VALUE : Math.max(0, avatar.getMp() - res.timeStopReserve) / res.timeStopBlowMp;
    }

    private static void countBlowsLeft(DtCharacter avatar, Resolution res) {
        int left = blowsLeft(avatar, res);
        if (left > BLOWS_WORTH_COUNTING) return;
        res.outcomes.add(switch (left) {
            case 0 -> "Countdown: that was the last blow the avatar has the strength for. Show it now, in a short sentence of its own: they stand shaking and empty, and can't hold on. Time is about to start again, ready or not.";
            case 1 -> "Countdown: show the strain now, in a short sentence of its own, before anything else: their arms shake and the blade weighs twice what it did. They can hold time still for one more blow.";
            default -> "Countdown: show the strain now, in a short sentence of its own, before anything else: their breath comes shorter and the stillness presses on them. They can hold time still for " + left + " more blows.";
        });
    }

    /**
     * A warning the player can act on, and only once it's true: at the start of a fight three hits away isn't news. It's measured by the
     * hit just taken, which is the hit they can expect next.
     */
    private static String hitsLeftWarning(String who, int hp, int maxHp, int lastHit) {
        if (hp <= 0 || lastHit <= 0 || hp * 2 >= maxHp) return null;
        int hits = (int) Math.ceil((double) hp / lastHit);
        if (hits > HITS_WORTH_COUNTING) return null;
        return "Countdown: " + (hits == 1 ? "one more hit like that will bring " : "two more hits like that will bring ") + who + " down.";
    }

    private static boolean canPayBlow(DtCharacter avatar, Resolution res) {
        return avatar.getMp() - res.timeStopBlowMp >= res.timeStopReserve;
    }

    private void payBlow(DtGame game, DtCharacter avatar, Resolution res) {
        int before = avatar.getMp();
        spend(game, avatar, "mp", res.timeStopBlowMp, "Blow during Time Stop");
        res.calc("  Time stays stopped: %d MP, MP %d → %d", res.timeStopBlowMp, before, avatar.getMp());
    }

    /**
     * Enemies don't wait while the avatar talks, walks off or does anything else that isn't fighting them, and neither do the avatar's
     * allies. Without this, a fight stops dead whenever the player stops attacking.
     */
    private void fightGoesOn(DtGame game, DtCharacter avatar, Resolution res) {
        if (!res.inCombat || res.playerAttacked || res.fled || res.avatarDied) return;
        if (store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            closeFightIfOver(game, avatar, res);
            return;
        }
        res.calc("The fight goes on");
        res.outcomes.add("The fight doesn't stop while the avatar does this. Everyone else keeps fighting:");
        alliesAct(game, res);
        checkMorale(game, avatar, res);
        closeFightIfOver(game, avatar, res);
    }

    /** Nobody moves while time is stopped, so everyone else acts only once it starts again. */
    private void endFreeze(DtGame game, DtCharacter avatar, Resolution res) {
        if (!res.frozen) return;
        res.frozen = false;
        res.strikingWhileFrozen = false;
        res.calc("Time starts again");
        res.outcomes.add("Time starts again here. Everything above happened while the world stood still, and everything below happens after it. Every wound made in the stillness opens at once.");
        if (!res.frozenDead.isEmpty()) {
            res.outcomes.add("Now, and not before, " + String.join(", ", res.frozenDead) + (res.frozenDead.size() == 1 ? " falls dead." : " fall dead, all at the same moment."));
            res.frozenDead.clear();
        }
        res.frozenLimbs.forEach(f -> res.outcomes.add(f.enemy().getHp() <= 0
                ? "Only now, as " + f.enemy().getLabel() + " goes down, does the " + f.limb() + " give way too."
                : "Only now does it show: " + f.enemy().getLabel() + "'s " + f.limb() + " " + Limbs.result(f.limb(), f.how()) + ". The blood comes all at once, and " + f.enemy().getLabel() + " screams. " + Limbs.cost(f.limb())));
        res.frozenLimbs.clear();
        res.xpAfterFreeze.forEach(xp -> addXp(game, avatar, (int) xp[0], (String) xp[1], res));
        res.xpAfterFreeze.clear();
        if (!res.struckWhileFrozen) return;
        alliesAct(game, res);
        checkMorale(game, avatar, res);
        crowdPresses(game, avatar, res);
        closeFightIfOver(game, avatar, res);
    }

    // ----- Armies -----

    /** Whoever was there remembers it, and no rescue that follows makes up for it. */
    private void sawAKilling(DtGame game, DtCharacter avatar, DtEncounterEnemy victim, Resolution res) {
        store.setFlag(game, FIGHT_TURNED_ON_ALLY, "1");
        store.clearFlag(game, RESCUE_FIGHT);
        for (DtCharacter witness : store.characters.findByGameIdAndIsPlayerFalse(game.getId())) {
            if (!"alive".equals(witness.getStatus()) || !Boolean.TRUE.equals(witness.getInScene()) || witness.equals(victim.getNpc())) continue;
            store.relationships.findByGameIdAndNpcId(game.getId(), witness.getId()).ifPresent(rel -> {
                int before = rel.getFriendship();
                rel.setFriendship(RulesHelper.clamp(before + FRIENDSHIP_LOST_SEEING_A_KILLING, -100, 100));
                store.logRelationship(game, game.getTurnNumber() + 1, avatar, witness, "friendship", rel.getFriendship() - before, "Saw the avatar kill " + victim.getLabel());
            });
        }
        res.outcomes.add("Everyone here saw the avatar kill someone they knew. They don't forget it or forgive it. From now on they're afraid of the avatar or hate them, and they'll get away from them or turn on them as soon as they safely can.");
    }

    private static boolean isPersonMonster(DtMonster monster) {
        return monster.getCode() != null && monster.getCode().startsWith(PERSON_MONSTER_PREFIX);
    }

    static boolean isCrowd(DtEncounterEnemy enemy) {
        return enemy.getHeadcount() != null;
    }

    private static int soldierHp(DtEncounterEnemy crowd) {
        return Math.max(1, crowd.getMaxHp() / Math.max(1, crowd.getStartHeadcount()));
    }

    /** Brings the count in line with the HP pool, and returns how many just fell. Does nothing to a single enemy. */
    private static int countFallen(DtEncounterEnemy enemy) {
        if (!isCrowd(enemy)) return 0;
        int per = soldierHp(enemy);
        int left = (enemy.getHp() + per - 1) / per;
        int fallen = enemy.getHeadcount() - left;
        enemy.setHeadcount(left);
        return fallen;
    }

    private static String crowdLoss(DtEncounterEnemy crowd, int fallen) {
        if (crowd.getHeadcount() <= 0) return "None of them are left.";
        String left = "About " + crowd.getHeadcount() + " are left.";
        return fallen > 0 ? fallen + (fallen == 1 ? " of them falls. " : " of them fall. ") + left : "It wounds one of them, but none falls yet. " + left;
    }

    /** A crowd is a lot of weapons: it keeps swinging whatever the avatar does, whether or not a blow landed. */
    private void crowdPresses(DtGame game, DtCharacter avatar, Resolution res) {
        for (DtEncounterEnemy crowd : store.enemies.findByGameIdAndActiveTrue(game.getId())) {
            if (!isCrowd(crowd)) continue;
            res.crowdAttacked = true;
            MonsterDef monster = store.monsterDef(crowd);
            for (int i = 0; i < CROWD_ATTACKS_PER_EXCHANGE && !res.avatarDied; i++) {
                enemyStrikesBack(game, avatar, crowd, monster, res);
            }
        }
    }

    private void routCrowd(DtGame game, DtCharacter avatar, DtEncounterEnemy crowd, String why, Resolution res) {
        crowd.setActive(false);
        crowd.setMoraleState(FLED);
        store.setFlag(game, FIGHT_BROKEN, String.valueOf(store.flagInt(game.getId(), FIGHT_BROKEN) + 1));
        int fallen = crowd.getStartHeadcount() - crowd.getHeadcount();
        int xp = crowd.getMonster().getXp() * RulesHelper.clamp(fallen, 1, CROWD_XP_SOLDIERS);
        addXp(game, avatar, xp, "routed " + crowd.getLabel(), res);
        res.calc("  %s breaks and runs: +%d XP", crowd.getLabel(), xp);
        res.fightReport.add(new FightEntryDto(crowd.getLabel(), FLED, GameContextBuilder.condition(crowd)));
        res.outcomes.add(crowd.getLabel() + " breaks, because " + why + ". Show plainly that the whole force turns and runs away. About " + crowd.getHeadcount() + " of them escape alive and are out of the fight.");
    }

    /** Losing the chief ends a crowd at once, even in the first exchange: this is the way to beat an army without killing it all. */
    private void routLeaderlessCrowds(DtGame game, DtCharacter avatar, Resolution res) {
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
        for (DtEncounterEnemy crowd : active) {
            if (!isCrowd(crowd) || crowd.getChiefEnemyId() == null) continue;
            if (active.stream().noneMatch(e -> crowd.getChiefEnemyId().equals(e.getId()))) {
                routCrowd(game, avatar, crowd, "its leader is gone", res);
            }
        }
    }

    private void closeFightIfOver(DtGame game, DtCharacter avatar, Resolution res) {
        if (res.fightClosed || !store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) return;
        res.fightClosed = true;
        res.outcomes.add(store.flagInt(game.getId(), FIGHT_BROKEN) > 0
                ? "No enemy in this fight is still fighting." : "All enemies in this fight are down.");
        wearWeapon(avatar, res);
        fightOver(game, res);
    }

    /**
     * Fixes how the fight stands before the scene is written, because the scene is told what it has to match. Without this, a bad
     * wound reads as a death, and the next scene has to bring the "dead" enemy back. The player sees the same list.
     */
    public void reportFight(DtGame game, Resolution res) {
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
        DtCharacter avatar = game.getAvatar();
        if (avatar != null && !res.avatarDied && !active.isEmpty()) {
            String warning = hitsLeftWarning("the avatar", avatar.getHp(), store.maxHp(avatar), res.lastHitOnAvatar);
            if (warning != null) res.outcomes.add(warning);
        }
        if (active.isEmpty() && res.fightReport.isEmpty()) return;
        for (DtEncounterEnemy prisoner : store.enemies.findByGameIdAndMoraleState(game.getId(), SURRENDERED)) {
            if (res.fightReport.stream().noneMatch(e -> e.name().equals(prisoner.getLabel()))) {
                res.fightReport.add(new FightEntryDto(prisoner.getLabel(), SURRENDERED, GameContextBuilder.condition(prisoner)));
            }
        }
        active.forEach(e -> res.fightReport.add(new FightEntryDto(e.getLabel(), FIGHTING, GameContextBuilder.condition(e))));
        List<String> deadNow = res.fightReport.stream().filter(e -> "dead".equals(e.state())).map(FightEntryDto::name).toList();
        if (!deadNow.isEmpty()) res.outcomes.add("Dead by the end of this scene, whoever struck the last blow: " + String.join(", ", deadNow) + ". The scene shows them dying. They don't move or speak again.");
        if (active.isEmpty()) return;
        res.outcomes.add("How the fight stands when this scene ends, which the scene must match. Still on their feet and fighting: "
                + String.join(", ", active.stream().map(e -> e.getLabel() + " (" + GameContextBuilder.condition(e) + ")").toList())
                + ". None of them falls, dies, runs or gives up in this scene, however bad their wounds look.");
    }

    // ----- The end of a fight, and morale -----

    /**
     * The game, not the AI, awards this: the AI scores friendship from what a scene shows, so a scene that forgot the thanks would
     * leave someone whose life was saved at 0. It also orders the follow-up, which a general rule left too easy to overlook.
     */
    private void fightOver(DtGame game, Resolution res) {
        List<DtCharacter> allies = store.fightingAllies(game.getId()).stream().filter(a -> !"tamed monster".equals(a.getOccupation())).toList();
        if (allies.isEmpty()) return;
        if (store.flag(game.getId(), FIGHT_TURNED_ON_ALLY).isPresent()) {
            store.clearFlag(game, FIGHT_TURNED_ON_ALLY);
            store.clearFlag(game, RESCUE_FIGHT);
            res.bigMoment = true;
            res.outcomes.add("The fight is over, but nobody is relieved or thankful, because the avatar killed one of their own in it. Show what that does to them: they see to their dead, and they keep away from the avatar.");
            return;
        }
        boolean rescue = store.flag(game.getId(), RESCUE_FIGHT).isPresent()
                || allies.stream().anyMatch(a -> "downed".equals(a.getStatus()) || a.getHp() * 4 <= store.maxHp(a));
        int gain = rescue ? RulesHelper.RESCUE_FRIENDSHIP : RulesHelper.SHARED_WIN_FRIENDSHIP;
        for (DtCharacter ally : allies) {
            store.relationships.findByGameIdAndNpcId(game.getId(), ally.getId()).ifPresent(rel -> {
                int before = rel.getFriendship();
                rel.setFriendship(RulesHelper.clamp(before + gain, -100, 100));
                store.logRelationship(game, game.getTurnNumber() + 1, game.getAvatar(), ally, "friendship", rel.getFriendship() - before,
                        rescue ? "The avatar saved them in a fight they were losing" : "Won a fight side by side");
            });
        }
        store.clearFlag(game, RESCUE_FIGHT);
        res.calc("Fight over: %+d Friendship with %s", gain, String.join(", ", allies.stream().map(DtCharacter::getName).toList()));
        res.bigMoment = true;
        res.outcomes.add("The fight is over and the danger has passed. " + (rescue ? "The avatar saved the lives of those fighting beside them. " : "")
                + "Show the aftermath as sensible people would live it: relief, thanks, fear or suspicion as suits each of them, while they see to wounds and any threat that's left and work out what this stranger means for them. "
                + "Someone may ask the avatar once about what they saw.");
    }

    /** The game decides who breaks, from each enemy's card, so the narrator can't write someone running while they're still in the fight. */
    private void checkMorale(DtGame game, DtCharacter avatar, Resolution res) {
        routLeaderlessCrowds(game, avatar, res);
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
        if (active.isEmpty()) return;
        Long id = game.getId();
        // Nobody breaks in the first exchange, however hard it goes: the first thing that happens in a fight shouldn't end it.
        int rounds = store.flagInt(id, FIGHT_ROUNDS);
        store.setFlag(game, FIGHT_ROUNDS, String.valueOf(rounds + 1));
        if (rounds == 0) return;
        int deaths = store.flagInt(id, FIGHT_DEATHS);
        int broken = store.flagInt(id, FIGHT_BROKEN);
        int size = Math.max(store.flagInt(id, FIGHT_SIZE), active.size() + deaths + broken);
        boolean afraid = store.flag(id, ENEMIES_AFRAID).isPresent();
        boolean sawImpossible = store.flag(id, FIGHT_SAW_IMPOSSIBLE).isPresent();
        boolean trouble = deaths + broken > 0 || active.stream().anyMatch(e -> !isCrowd(e) && e.getHp() * 100 <= e.getMaxHp() * 70);
        for (DtEncounterEnemy enemy : active) {
            if (isCrowd(enemy)) {
                // The mindless don't count their dead: only losing whoever drives them stops them.
                boolean mindless = EnemyTemplates.MINDLESS.equals(EnemyTemplates.normalizeKind(store.monsterDef(enemy).kind(), false));
                int percentLeft = enemy.getHeadcount() * 100 / Math.max(1, enemy.getStartHeadcount());
                if (!mindless && percentLeft <= (afraid ? AFRAID_CROWD_BREAKS_AT_PERCENT : CROWD_BREAKS_AT_PERCENT)) {
                    routCrowd(game, avatar, enemy, "too many of them have fallen", res);
                    broken++;
                }
                continue;
            }
            String breaksWhen;
            String action;
            String behavior;
            if (enemy.getNpc() != null) {
                breaksWhen = enemy.getNpc().getBreaksWhen();
                action = enemy.getNpc().getLosingAction();
                behavior = enemy.getNpc().getWhenLosing();
            } else {
                Optional<EnemyTemplates.Template> template = EnemyTemplates.find(enemy.getTemplateCode());
                if (template.isEmpty()) continue;
                breaksWhen = template.get().breaksWhen();
                action = template.get().losingAction();
                behavior = template.get().whenLosing();
            }
            if (breaksWhen == null || action == null || EnemyTemplates.NEVER.equals(breaksWhen) || EnemyTemplates.STAY.equals(action)) continue;
            boolean breaks = switch (breaksWhen) {
                case EnemyTemplates.FIRST_DEATH -> deaths > 0;
                case EnemyTemplates.HURT -> enemy.getHp() * 100 <= enemy.getMaxHp() * 65;
                case EnemyTemplates.BADLY_HURT -> enemy.getHp() * 100 <= enemy.getMaxHp() * 30;
                case EnemyTemplates.HALF_DOWN -> (deaths + broken) * 2 >= size;
                case EnemyTemplates.IMPOSSIBLE -> sawImpossible;
                case EnemyTemplates.TROUBLE -> trouble;
                default -> false;
            };
            if (!breaks && Limbs.any(enemy.getInjuries())) breaks = dice.chance(MAIMED_BREAKS_PERCENT);
            if (breaks || (afraid && trouble)) {
                if (EnemyTemplates.FLEE.equals(action) && !Limbs.canRun(enemy.getInjuries())) {
                    // Nobody runs on one leg. Someone who can talk gives up instead, and a beast fights on, cornered.
                    if (enemy.getNpc() == null && !store.monsterDef(enemy).intelligent()) continue;
                    action = EnemyTemplates.SURRENDER;
                    behavior = "can't run, and knows it";
                }
                breakEnemy(game, avatar, enemy, action, behavior, res);
                broken++;
            }
        }
    }

    private void breakEnemy(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, String action, String behavior, Resolution res) {
        boolean surrenders = EnemyTemplates.SURRENDER.equals(action);
        enemy.setActive(false);
        enemy.setMoraleState(surrenders ? SURRENDERED : FLED);
        store.setFlag(game, FIGHT_BROKEN, String.valueOf(store.flagInt(game.getId(), FIGHT_BROKEN) + 1));
        int xp = surrenders ? store.xpOf(enemy) : store.xpOf(enemy) / 2;
        addXp(game, avatar, xp, (surrenders ? "accepted the surrender of " : "drove off ") + enemy.getLabel(), res);
        res.calc("  %s %s: +%d XP", enemy.getLabel(), surrenders ? "surrenders" : "runs away", xp);
        String how = behavior == null || behavior.isBlank() ? "" : " (" + behavior + ")";
        res.fightReport.add(new FightEntryDto(enemy.getLabel(), surrenders ? SURRENDERED : FLED, GameContextBuilder.condition(enemy)));
        res.outcomes.add(surrenders
                ? enemy.getLabel() + " breaks and surrenders" + how + ". The reader must not be able to miss this: they stop fighting, and say out loud in plain words that they give up. They're alive, and what happens to them is the avatar's choice, so they stay right here in the scene: they don't walk off, run or slip away unless a later result says so."
                : enemy.getLabel() + " breaks and flees" + how + ". Show plainly that they turn and run away. They escape alive and are out of the fight.");
    }

    private Optional<DtEncounterEnemy> surrenderedTarget(DtGame game, String targetName) {
        if (targetName == null || targetName.isBlank()) return Optional.empty();
        String wanted = targetName.toLowerCase();
        return store.enemies.findByGameIdAndMoraleState(game.getId(), SURRENDERED).stream()
                .filter(e -> namesEnemy(e.getLabel(), wanted)).findFirst();
    }

    /** "the scarred orc" means Scarred High Orc: every word the player used has to be part of the name. */
    public static boolean namesEnemy(String label, String wanted) {
        String name = label.toLowerCase();
        String target = wanted.trim().toLowerCase();
        if (name.contains(target) || target.contains(name)) return true;
        List<String> words = Arrays.stream(target.split("[^a-z0-9-]+")).filter(w -> !w.isBlank() && !NAME_FILLER.contains(w)).toList();
        return !words.isEmpty() && Arrays.asList(name.split(" ")).containsAll(words);
    }

    /** No roll and no extra XP: they've already given up. */
    private void executePrisoner(DtGame game, DtCharacter avatar, DtEncounterEnemy prisoner, Resolution res) {
        prisoner.setHp(0);
        prisoner.setMoraleState(FIGHTING);
        res.avatarKilled = true;
        prisoner.setCorpseLocation(avatar.getLocation());
        markNpcDead(game, prisoner);
        res.calc("%s had surrendered: no roll, killed", prisoner.getLabel());
        res.fightReport.add(new FightEntryDto(prisoner.getLabel(), "dead", GameContextBuilder.healthWord(0, prisoner.getMaxHp())));
        res.outcomes.add("The avatar kills " + prisoner.getLabel() + ", who had already surrendered and doesn't fight back. Everyone present sees it.");
    }

    /** When the avatar moves on, anyone who surrendered goes free. Enemies they ran from are still there for a while, in case they come back. */
    public void releaseSurrendered(DtGame game) {
        store.enemies.findByGameIdAndMoraleState(game.getId(), SURRENDERED).forEach(e -> e.setMoraleState(RELEASED));
    }

    /** Whatever the avatar ran from has moved on after a while. */
    private void forgetEnemiesLeftBehind(DtGame game) {
        int leftAt = store.flagInt(game.getId(), LEFT_BEHIND_AT_TURN);
        if (leftAt == 0 || game.getTurnNumber() + 1 - leftAt <= TURNS_ENEMIES_STAY) return;
        store.enemies.findByGameIdAndMoraleState(game.getId(), LEFT_BEHIND).forEach(e -> e.setMoraleState(RELEASED));
        store.clearFlag(game, LEFT_BEHIND_AT_TURN);
        store.clearFlag(game, ALLIES_LEFT_BEHIND);
    }

    /**
     * Dropping the weapon or saying you give up works on people, who have no reason to go on killing someone on their knees. It decides
     * nothing else: they may bind the avatar, take them away or hate them. Beasts and raiders who take no prisoners keep coming.
     */
    public void giveUpIfAsked(DtGame game, List<PlayerInputHelper.Segment> segments, List<String> notes) {
        boolean givesUp = segments.stream().anyMatch(s -> s.action() ? GIVES_UP.matcher(s.text()).find() : SAYS_GIVES_UP.matcher(s.text()).find());
        if (!givesUp) return;
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
        if (active.isEmpty()) return;
        List<String> stopped = new ArrayList<>();
        for (DtEncounterEnemy enemy : active) {
            String kind = EnemyTemplates.normalizeKind(store.monsterDef(enemy).kind(), false);
            if (enemy.getNpc() == null && !EnemyTemplates.PEOPLE.equals(kind)) continue;
            enemy.setActive(false);
            enemy.setMoraleState(RELEASED);
            stopped.add(enemy.getLabel());
        }
        if (stopped.isEmpty()) {
            notes.add("The avatar tries to give up, but these enemies don't take prisoners, and they keep fighting.");
        } else {
            notes.add("The avatar gives up. " + String.join(", ", stopped) + " stop attacking, because they aren't here to kill someone who has given up. Each does what suits them: take away what the avatar holds, bind them, take them to whoever judges such things, or just stand over them. Nobody forgives what the avatar did because of this.");
        }
    }

    private void markNpcDead(DtGame game, DtEncounterEnemy enemy) {
        if (enemy.getNpc() == null) return;
        enemy.getNpc().setStatus("dead");
    }

    private void resolveOrder(DtGame game, IntentAction action, Resolution res) {
        boolean holdBack = !"attack".equalsIgnoreCase(action.restType());
        String wanted = action.targetName() == null ? "" : action.targetName().trim().toLowerCase();
        boolean everyone = wanted.isEmpty() || List.of("all", "everyone", "everybody", "party", "the party", "you all", "them", "allies").contains(wanted);
        List<DtCharacter> allies = store.fightingAllies(game.getId()).stream()
                .filter(a -> !"downed".equals(a.getStatus()) && !"tamed monster".equals(a.getOccupation()))
                .filter(a -> everyone || a.getName().toLowerCase().contains(wanted) || wanted.contains(a.getName().toLowerCase()))
                .toList();
        for (DtCharacter ally : allies) {
            int friendship = store.relationships.findByGameIdAndNpcId(game.getId(), ally.getId()).map(DtRelationship::getFriendship).orElse(0);
            int hpPercent = ally.getHp() * 100 / Math.max(1, store.maxHp(ally));
            int timesAwed = store.flagInt(game.getId(), SAW_TIME_STOP + ally.getId());
            int chance = RulesHelper.obedienceChance(friendship, Boolean.TRUE.equals(ally.getIsCompanion()), Boolean.TRUE.equals(ally.getIsTraveling()),
                    hpPercent, ally.getMoodTag(), holdBack, timesAwed);
            int roll = dice.d100();
            boolean obeys = roll <= chance;
            res.calc("Order to %s (%s): rolled %d, needed %d or less → %s", ally.getName(), holdBack ? "hold back" : "attack", roll, chance, obeys ? "obeys" : "refuses");
            if (obeys) {
                if (holdBack) store.setFlag(game, ALLY_HOLDING + ally.getId(), "1");
                else store.clearFlag(game, ALLY_HOLDING + ally.getId());
            }
            res.outcomes.add(ally.getName() + (obeys ? " obeys the avatar's order to " : " refuses the avatar's order to ") + (holdBack ? "fall back" : "attack")
                    + ", for reasons that fit who they are and how they feel right now.");
        }
    }

    private boolean aimsAtBystander(DtGame game, List<DtEncounterEnemy> active, String targetName) {
        if (targetName == null || targetName.isBlank()) return false;
        String wanted = targetName.toLowerCase();
        boolean isEnemy = active.stream().anyMatch(e -> namesEnemy(e.getLabel(), wanted)
                || wanted.contains(e.getMonster().getName().toLowerCase()));
        return !isEnemy && store.findNpc(game.getId(), targetName).isPresent();
    }

    private DtEncounterEnemy chooseTarget(List<DtEncounterEnemy> active, String targetName) {
        if (targetName != null && !targetName.isBlank()) {
            String wanted = targetName.toLowerCase();
            for (DtEncounterEnemy enemy : active) {
                if (namesEnemy(enemy.getLabel(), wanted)) {
                    return enemy;
                }
            }
            for (DtEncounterEnemy enemy : active) {
                if (wanted.contains(enemy.getMonster().getName().toLowerCase())) return enemy;
            }
        }
        return active.getFirst();
    }

    private void strikeEnemy(DtGame game, DtCharacter avatar, IntentAction action, DtCharacterPower powerRow, DtEncounterEnemy enemy, boolean ultimate, Resolution res) {
        res.lastStruck = enemy;
        res.lastStrikeHit = true;
        res.engage(enemy, avatar);
        if (res.frozen) res.frozenStruck.add(enemy.getId());
        // The overwhelming power rule comes first, so a weapon's costs and reloads don't apply to swatting something far below you.
        boolean crowd = isCrowd(enemy);
        boolean aimsLimb = !crowd && enemy.getId().equals(res.limbTargetId);
        String limb = aimsLimb ? limbWithinReach(action, enemy) : null;
        boolean sweep = powerRow != null ? "area".equalsIgnoreCase(def(powerRow).target()) : SoulWeaponCatalog.GREATSWORD.equals(avatar.getSoulWeapon());
        if (RulesHelper.isOverwhelmed(avatar.getLevel(), store.levelOf(enemy), enemy.getMonster().getRankCode())) {
            String attack = powerRow == null ? "The avatar's attack" : powerRow.getPower().getName();
            if (crowd) {
                // Far stronger than any of them, but it still only reaches so many at a time.
                int kills = sweep ? OVERWHELMED_KILLS_AREA : OVERWHELMED_KILLS_SINGLE;
                enemy.setHp(Math.max(0, enemy.getHp() - kills * soldierHp(enemy)));
                int fallen = countFallen(enemy);
                res.calc("%s → %s: overwhelming power (level %d vs %s) — no roll, %d fall", attack, enemy.getLabel(), avatar.getLevel(), Hidden.of(enemy, Hidden.HP_LEVEL, store.levelOf(enemy)), fallen);
                res.outcomes.add(attack + " cuts through " + enemy.getLabel() + " effortlessly. " + crowdLoss(enemy, fallen));
                if (enemy.getHp() == 0) defeatEnemy(game, avatar, enemy, res);
                return;
            }
            if (limb != null) {
                res.calc("%s → %s: overwhelming power (level %d vs %s) — no roll, takes the %s", attack, enemy.getLabel(), avatar.getLevel(), Hidden.of(enemy, Hidden.HP_LEVEL, store.levelOf(enemy)), limb);
                enemy.setHp(Math.max(1, enemy.getHp() / 2));
                takeLimb(game, avatar, powerRow, enemy, limb, res);
                return;
            }
            res.calc("%s → %s: overwhelming power (level %d vs %s) — no roll, automatic kill", attack, enemy.getLabel(), avatar.getLevel(), Hidden.of(enemy, Hidden.HP_LEVEL, store.levelOf(enemy)));
            res.outcomes.add(attack + " kills " + enemy.getLabel() + " effortlessly in one blow; it was never a contest.");
            enemy.setHp(0);
            defeatEnemy(game, avatar, enemy, res);
            return;
        }
        MonsterDef monster = store.monsterDef(enemy);
        Attrs attrs = store.effectiveAttrs(avatar);
        Attrs defender = monster.attrs();
        String weapon = avatar.getSoulWeapon();
        int weaponLevel = weaponLevel(avatar);
        boolean basicAttack = powerRow == null;

        if (basicAttack && SoulWeaponCatalog.RIFT_REVOLVER.equals(weapon) && !ultimate && !revolverHasShot(game, weaponLevel, res)) {
            res.lastStrikeHit = false;
            return;
        }
        if (basicAttack && SoulWeaponCatalog.DEMON_BLADE.equals(weapon) && !ultimate) {
            payDemonBladeCost(game, avatar, weaponLevel, res);
        }

        boolean katanaBasic = basicAttack && SoulWeaponCatalog.KATANA.equals(weapon);
        int aimCost = limb == null ? 0 : Limbs.AIM_PENALTY;
        boolean heavy = action.heavyAttack() && !(powerRow != null && "spell".equals(powerRow.getPower().getType()));
        double chance = cappedHit(RulesHelper.hitChance(attrs.agi(), defender.agi()) + RulesHelper.levelGapHit(avatar.getLevel(), store.levelOf(enemy))
                + Limbs.easierToHit(enemy.getInjuries()) - aimCost - store.needsOf(avatar).accuracyPenalty() - (heavy ? HEAVY_ATTACK_HIT_PENALTY : 0)
                + SkillTemplates.easierToHit(SkillTemplates.codes(enemy.getStatuses())) - SkillTemplates.hitPenalty(store.statusCodes(avatar)));
        String powerName = powerRow == null ? weaponAttackName(weapon) : powerRow.getPower().getName();

        boolean firstStrike = katanaBasic && store.flag(game.getId(), FIRST_STRIKE_USED).isEmpty();
        if (firstStrike) store.setFlag(game, FIRST_STRIKE_USED, "1");
        boolean cannotMiss = firstStrike || ultimate || (basicAttack && SoulWeaponCatalog.RIFT_REVOLVER.equals(weapon));

        Outcome outcome;
        if (cannotMiss) {
            res.calc("%s → %s: can't miss", powerName, enemy.getLabel());
            outcome = Outcome.SUCCESS;
        } else {
            outcome = rollAction(game, avatar, powerName + " → " + enemy.getLabel(), chance, res);
        }

        if (!outcome.isSuccess()) {
            res.lastStrikeHit = false;
            res.outcomes.add(powerName + " against " + enemy.getLabel() + ": " + outcome.label() + "."
                    + (limb == null ? "" : " The avatar aimed for the " + limb + ", and the blow misses it, so the limb isn't touched."));
            if (outcome != Outcome.MINOR_FAILURE) {
                if (outcome == Outcome.MAJOR_FAILURE) {
                    res.outcomes.add("Complication: narrate a stumble, a dropped weapon or a similar setback.");
                    wearWeapon(avatar, res);
                }
            }
            return;
        }

        double damage = powerRow != null && "spell".equals(powerRow.getPower().getType())
                ? spellDamage(avatar, attrs, powerRow, monster, enemy, res)
                : physicalDamage(game, avatar, attrs, powerRow, monster, enemy, res);
        if (heavy) {
            damage *= HEAVY_ATTACK_DAMAGE;
            res.calc("  × Heavy attack %.1f", HEAVY_ATTACK_DAMAGE);
        }

        if (ultimate) {
            int multiplier = SoulWeaponCatalog.RIFT_REVOLVER.equals(weapon) ? SoulWeaponCatalog.REVOLVER_ULTIMATE_MULTIPLIER : SoulWeaponCatalog.ULTIMATE_MULTIPLIER;
            damage *= multiplier;
            res.calc("  × Ultimate %d", multiplier);
        }

        // Only the crit chance decides this, unless the target can't move at all. Naming a body part changes what the avatar tries, not what happens.
        boolean crit = firstStrike || res.frozen;
        if (firstStrike) {
            res.calc("  First strike: automatic crit");
        } else if (res.frozen) {
            res.calc("  Time is stopped: automatic crit");
        } else {
            double rate = RulesHelper.critRate(attrs.dex(), attrs.luk());
            if (basicAttack && SoulWeaponCatalog.RIFT_REVOLVER.equals(weapon) && weaponLevel >= 4) {
                rate = Math.min(100.0, rate + 30.0);
            }
            int critRoll = dice.d100();
            crit = critRoll <= rate || outcome == Outcome.CRITICAL_SUCCESS;
            res.calc("  Crit: rolled %d, needed %.0f or less → %s", critRoll, rate, crit ? "crit" : "no crit");
        }
        String critSpot = !crit ? null : limb != null ? "the " + limb : critSpot(game, action, enemy, monster);
        if (crit) {
            double multiplier = RulesHelper.critDamage(attrs.dex());
            damage *= multiplier;
            res.calc("  × Crit damage %.0f%%", multiplier * 100);
            res.calc("  Lands on a weak point: %s", critSpot);
        }

        damage *= SkillTemplates.incomingMultiplier(SkillTemplates.codes(enemy.getStatuses()));
        int dealt = Math.max(1, (int) Math.round(damage));
        if (crowd && sweep) {
            dealt *= CROWD_AREA_MULTIPLIER;
            res.calc("  × Sweeping a packed crowd: %d", CROWD_AREA_MULTIPLIER);
        }
        int before = enemy.getHp();
        enemy.setHp(Math.max(0, before - dealt));
        boolean limbTaken = limb != null && limbGivesWay(game, enemy, limb, dealt);
        // They asked for the limb, not the life, so this blow leaves them alive, if only just.
        if (limbTaken) enemy.setHp(Math.max(enemy.getHp(), Math.min(before, Math.max(1, enemy.getMaxHp() / 10))));
        res.calc("  Damage: %d. %s HP %s → %s", dealt, enemy.getLabel(), Hidden.of(enemy, Hidden.HP_LEVEL, before), Hidden.of(enemy, Hidden.HP_LEVEL, enemy.getHp()));
        if (!limbTaken && !crowd && basicAttack && SoulWeaponCatalog.KATANA.equals(weapon) && weaponLevel >= 5 && enemy.getHp() > 0 && enemy.getHp() * 4 < enemy.getMaxHp()) {
            res.calc("  Katana: below 25%% HP — instant kill");
            enemy.setHp(0);
        }
        String detail = crit ? " (a perfect blow that lands on " + critSpot + ". Say plainly that it lands there)" : "";
        String aimMissed = !crit && enemy.getHp() > 0 && action.weakPoint() != null && !action.weakPoint().isBlank() && !Limbs.isLimb(action.weakPoint())
                ? " The avatar aimed for the " + action.weakPoint() + ", but this blow doesn't land there: it hits somewhere less vital." : "";
        if (aimsLimb && enemy.getHp() > 0 && !limbTaken) {
            aimMissed = limb != null
                    ? " The blow goes deep into the " + limb + ", but the limb stays on and still works."
                    : " The avatar aimed for the " + action.weakPoint() + ", but " + whyNoLimb(action, enemy) + ", so this blow lands somewhere else.";
        }
        res.outcomes.add(powerName + " against " + enemy.getLabel() + ": " + outcome.label() + detail
                + (crowd ? ". " + crowdLoss(enemy, countFallen(enemy)) : ", hurting it " + severity(dealt, enemy.getMaxHp()) + (enemy.getHp() == 0 ? (res.frozen ? ". This blow is fatal, but nothing happens yet: the body stays exactly where it is, on its feet, until time starts again." : ", and it falls.") : ".")) + aimMissed);
        if (limbTaken) takeLimb(game, avatar, powerRow, enemy, limb, res);
        if (powerRow != null && enemy.getHp() > 0) afflictEnemy(avatarAttackPower(avatar, powerRow), enemy, monster, def(powerRow), powerRow.getPower(), res);
        if (basicAttack) {
            applyWeaponOnHit(game, avatar, weapon, weaponLevel, enemy, dealt, res);
        }
        if (enemy.getHp() == 0) {
            defeatEnemy(game, avatar, enemy, res);
            if (basicAttack) applyWeaponOnKill(avatar, weapon, res);
        }
        if (basicAttack && SoulWeaponCatalog.RIFT_REVOLVER.equals(weapon) && weaponLevel >= 2) {
            ricochet(game, avatar, enemy, dealt, res);
        }
    }

    // ----- Taking a limb -----

    /** Fighting until something dies is a different wish from taking its arm, and a blast that hits everyone can't pick out one limb. */
    private static boolean aimsAtLimb(IntentAction action, DtCharacterPower power) {
        if (action.wholeFight() || action.untilDown() || !Limbs.isLimb(action.weakPoint())) return false;
        return power == null || !"area".equalsIgnoreCase(def(power).target());
    }

    /** Which limb this blow can really go for, or null if there's nothing there to take. */
    private String limbWithinReach(IntentAction action, DtEncounterEnemy enemy) {
        if (!action.weakPointReachable() || Limbs.isFormless(enemy.getMonster().getName())) return null;
        return Limbs.choose(action.weakPoint(), enemy.getInjuries());
    }

    private String whyNoLimb(IntentAction action, DtEncounterEnemy enemy) {
        return !action.weakPointReachable() || Limbs.isFormless(enemy.getMonster().getName()) ? "there's no such limb to take within reach of this blow" : "that limb is already gone";
    }

    /** Blows on the same limb add up, so someone weak can still hack through in the end. */
    private boolean limbGivesWay(DtGame game, DtEncounterEnemy enemy, String limb, int dealt) {
        String key = LIMB_HURT + enemy.getId() + ":" + limb;
        int total = store.flagInt(game.getId(), key) + dealt;
        if (total * 100L < (long) enemy.getMaxHp() * Limbs.TAKEN_AT_PERCENT) {
            store.setFlag(game, key, String.valueOf(total));
            return false;
        }
        store.clearFlag(game, key);
        return true;
    }

    /** A blade takes the limb off, a bullet shatters it, a blunt weapon crushes it, and a spell ruins it. */
    private String howLimbIsTaken(DtCharacter avatar, DtCharacterPower powerRow) {
        if (powerRow != null && "spell".equals(powerRow.getPower().getType())) return Limbs.RUINED;
        String soulWeapon = avatar.getSoulWeapon();
        if (SoulWeaponCatalog.RIFT_REVOLVER.equals(soulWeapon)) return Limbs.SHATTERED;
        if (SoulWeaponCatalog.ARCHMAGE_STAFF.equals(soulWeapon)) return Limbs.CRUSHED;
        if (soulWeapon != null) return Limbs.CUT_OFF;
        return store.equippedIn(avatar, "weapon")
                .filter(w -> w.getDurability() == null || w.getDurability() > 0)
                .map(w -> BLUNT_WEAPON.matcher(w.getItem().getName()).find() ? Limbs.CRUSHED : Limbs.CUT_OFF)
                .orElse(Limbs.CRUSHED);
    }

    private void takeLimb(DtGame game, DtCharacter avatar, DtCharacterPower powerRow, DtEncounterEnemy enemy, String limb, Resolution res) {
        String how = Limbs.isEye(limb)
                ? (powerRow != null && "spell".equals(powerRow.getPower().getType()) ? Limbs.BURNED_OUT : Limbs.PUT_OUT)
                : howLimbIsTaken(avatar, powerRow);
        enemy.setInjuries(Limbs.add(enemy.getInjuries(), limb, how));
        if (enemy.getNpc() != null) enemy.getNpc().setInjuries(Limbs.add(enemy.getNpc().getInjuries(), limb, how));
        bleed(enemy, avatarAttackPower(avatar, powerRow), res);
        res.maimedThisTurn.add(enemy.getId());
        res.calc("  %s: %s %s", enemy.getLabel(), limb, how);
        if (res.frozen) {
            res.frozenLimbs.add(new FrozenLimb(enemy, limb, how));
            res.outcomes.add("The blow does its work on " + enemy.getLabel() + "'s " + limb + ", but nothing shows yet: time is stopped, so the limb stays exactly in place on the frozen body, with no blood and no scream, until time starts again.");
        } else {
            res.outcomes.add(enemy.getLabel() + "'s " + limb + " " + Limbs.result(limb, how) + ". Show this plainly, with the blood and the scream. " + enemy.getLabel() + " is still alive. " + Limbs.cost(limb) + " This is permanent, so the limb stays lost in every later scene. Only this limb is hurt: every other limb is untouched and works as it did.");
        }
        if (enemy.getNpc() != null || isPersonMonster(enemy.getMonster())) {
            res.bigMoment = true;
            res.outcomes.add("This is a person, and everyone here sees what the avatar did to them. Show what that does to the people watching, and to how they look at the avatar.");
        }
    }

    /** No roll: they've already given up. It's a choice to hurt them, not a fight. */
    private void maimPrisoner(DtGame game, DtCharacter avatar, IntentAction action, DtCharacterPower power, DtEncounterEnemy prisoner, Resolution res) {
        String limb = limbWithinReach(action, prisoner);
        if (limb == null) {
            res.outcomes.add("The avatar goes for " + prisoner.getLabel() + "'s " + action.weakPoint() + ", but " + whyNoLimb(action, prisoner) + ". " + prisoner.getLabel() + " had already surrendered and is still alive.");
            return;
        }
        res.calc("%s had surrendered: no roll", prisoner.getLabel());
        res.outcomes.add(prisoner.getLabel() + " had already surrendered and doesn't fight back.");
        takeLimb(game, avatar, power, prisoner, limb, res);
    }

    /** Bleeding from a lost limb doesn't depend on the weapon that took it. */
    // ----- Soul weapon -----

    private int weaponLevel(DtCharacter avatar) {
        return SoulWeaponCatalog.level(avatar.getLevel());
    }

    private static String weaponAttackName(String weapon) {
        return SoulWeaponCatalog.find(weapon == null ? "" : weapon).map(w -> w.name() + " attack").orElse("Attack");
    }

    /** Once-a-day weapon powers share one flag, which a full sleep clears. Returns false if there's nothing to spend. */
    private boolean spendWeaponDaily(DtGame game, DtCharacter avatar) {
        if (!SoulWeaponCatalog.hasAttackUltimate(avatar.getSoulWeapon(), weaponLevel(avatar))) return false;
        if (store.flag(game.getId(), WEAPON_DAILY_USED).isPresent()) return false;
        store.setFlag(game, WEAPON_DAILY_USED, "1");
        return true;
    }

    /** Returns true if a round is available. An empty cylinder spends this attack on reloading. */
    private boolean revolverHasShot(DtGame game, int weaponLevel, Resolution res) {
        int fired = store.flagInt(game.getId(), REVOLVER_SHOTS_FIRED);
        if (fired >= SoulWeaponCatalog.revolverCapacity(weaponLevel)) {
            store.setFlag(game, REVOLVER_SHOTS_FIRED, "0");
            res.calc("Rift Revolver: empty, reloads instead of firing");
            res.outcomes.add("The avatar's revolver clicks empty, and this moment goes to reloading it. Every chamber is full again by the end of this scene.");
            return false;
        }
        store.setFlag(game, REVOLVER_SHOTS_FIRED, String.valueOf(fired + 1));
        int left = SoulWeaponCatalog.revolverCapacity(weaponLevel) - fired - 1;
        if (left <= ROUNDS_WORTH_COUNTING) {
            res.outcomes.add(left == 0 ? "Countdown: this is the last round in the revolver." : "Countdown: this shot leaves " + (left == 1 ? "one round" : left + " rounds") + " in the revolver.");
        }
        return true;
    }

    /**
     * Saying you reload does it, and fills the gun, so the story and the count can't drift apart. A turn that also attacks is left to the
     * attack: an empty gun already spends it reloading, and otherwise reloading would be a free action.
     */
    public void reloadIfAsked(DtGame game, DtCharacter avatar, List<PlayerInputHelper.Segment> segments, List<IntentAction> actions, Resolution res) {
        if (!SoulWeaponCatalog.RIFT_REVOLVER.equals(avatar.getSoulWeapon())) return;
        if (actions.stream().anyMatch(a -> "attack".equals(lower(a.type())))) return;
        if (segments.stream().noneMatch(s -> s.action() && RELOADS.matcher(s.text()).find())) return;
        int capacity = SoulWeaponCatalog.revolverCapacity(weaponLevel(avatar));
        if (store.flagInt(game.getId(), REVOLVER_SHOTS_FIRED) == 0) {
            res.calc("Rift Revolver: already full");
            res.outcomes.add("The avatar's revolver is already full, with all " + capacity + " rounds in it, so there's nothing to load.");
            return;
        }
        store.setFlag(game, REVOLVER_SHOTS_FIRED, "0");
        res.calc("Rift Revolver: reloaded, %d rounds", capacity);
        res.outcomes.add("The avatar reloads the revolver. It takes this moment, and all " + capacity + " chambers are full by the end of the scene.");
    }

    private void payDemonBladeCost(DtGame game, DtCharacter avatar, int weaponLevel, Resolution res) {
        int cost = Math.max(1, store.maxHp(avatar) * (weaponLevel >= 4 ? 2 : 5) / 100);
        int before = avatar.getHp();
        avatar.setHp(Math.max(1, before - cost));
        store.logStat(game, game.getTurnNumber() + 1, avatar, "hp", avatar.getHp() - before, "Demon Blade");
        res.calc("Demon Blade drinks %d HP: HP %d → %d", before - avatar.getHp(), before, avatar.getHp());
    }

    private void applyWeaponOnHit(DtGame game, DtCharacter avatar, String weapon, int weaponLevel, DtEncounterEnemy enemy, int dealt, Resolution res) {
        if (weapon == null) return;
        switch (weapon) {
            case SoulWeaponCatalog.KATANA -> {
                if (weaponLevel >= 2) bleed(enemy, avatarAttackPower(avatar, null), res);
            }
            case SoulWeaponCatalog.GREATSWORD -> {
                if (weaponLevel >= 2 && enemy.getHp() > 0 && dice.chance(30)) stun(game, enemy, res);
                if (weaponLevel >= 4 && enemy.getHp() > 0) store.setFlag(game, ARMOR_BROKEN + enemy.getId(), "1");
            }
            case SoulWeaponCatalog.DEMON_BLADE -> {
                if (weaponLevel >= 2) {
                    int before = avatar.getHp();
                    avatar.setHp(Math.min(store.maxHp(avatar), before + dealt / 10));
                    res.calc("  Demon Blade heals: HP %d → %d", before, avatar.getHp());
                }
                if (weaponLevel >= 3 && enemy.getHp() > 0 && dice.chance(25)) stun(game, enemy, res);
            }
            default -> {
            }
        }
    }

    private void applyWeaponOnKill(DtCharacter avatar, String weapon, Resolution res) {
        int percent = SoulWeaponCatalog.GREATSWORD.equals(weapon) ? 20 : SoulWeaponCatalog.DEMON_BLADE.equals(weapon) ? 30 : 0;
        if (percent == 0) return;
        int before = avatar.getHp();
        int max = store.maxHp(avatar);
        avatar.setHp(Math.min(max, before + max * percent / 100));
        res.calc("  The kill restores HP: %d → %d", before, avatar.getHp());
    }

    private void stun(DtGame game, DtEncounterEnemy enemy, Resolution res) {
        if (isCrowd(enemy)) return;
        store.setFlag(game, STUNNED + enemy.getId(), "1");
        res.calc("  %s loses its next attack", enemy.getLabel());
        res.outcomes.add(enemy.getLabel() + " reels and loses its next attack.");
    }

    private void ricochet(DtGame game, DtCharacter avatar, DtEncounterEnemy from, int dealt, Resolution res) {
        List<DtEncounterEnemy> others = store.enemies.findByGameIdAndActiveTrue(game.getId()).stream()
                .filter(e -> !e.getId().equals(from.getId())).toList();
        if (others.isEmpty()) return;
        DtEncounterEnemy target = dice.pick(others);
        int before = target.getHp();
        target.setHp(Math.max(0, before - Math.max(1, dealt / 2)));
        countFallen(target);
        res.calc("  Ricochet → %s: %d | HP %s → %s", target.getLabel(), before - target.getHp(), Hidden.of(target, Hidden.HP_LEVEL, before), Hidden.of(target, Hidden.HP_LEVEL, target.getHp()));
        res.outcomes.add("The shot ricochets into " + target.getLabel() + (target.getHp() == 0 ? ", dropping it." : "."));
        if (target.getHp() == 0) defeatEnemy(game, avatar, target, res);
    }

    /** Gives the Archmage Staff's spells for the weapon's level. Safe to call repeatedly. */
    public void grantWeaponSpells(DtGame game, DtCharacter avatar) {
        if (!SoulWeaponCatalog.ARCHMAGE_STAFF.equals(avatar.getSoulWeapon())) return;
        List<String> elements = store.affinities.findByCharacterId(avatar.getId()).stream()
                .sorted((a, b) -> b.getAffinity() - a.getAffinity()).map(DtElementAffinity::getElement).toList();
        if (elements.isEmpty()) return;
        grantSpell(game, avatar, "arcane_bolt", "Arcane Bolt", elements.getFirst(), "single", 150, 30,
                "A bolt of pure power from the Archmage Staff.");
        if (weaponLevel(avatar) >= 2) {
            grantSpell(game, avatar, "arcane_lance", "Arcane Lance", elements.size() > 1 ? elements.get(1) : elements.getFirst(), "area", 120, 40,
                    "A burst from the Archmage Staff that hits all enemies.");
        }
    }

    private void grantSpell(DtGame game, DtCharacter avatar, String code, String name, String element, String target, int base, int mp, String description) {
        if (store.findKnownPower(avatar, name).isPresent()) return;
        PowerDef def = new PowerDef("soul_weapon", target, base, mp, 0, 0, 0, "INT", 0, 1, 0, description, false);
        DtPower power = new DtPower();
        power.setGame(game);
        power.setCode(code);
        power.setName(name);
        power.setType("spell");
        power.setElements(element);
        power.setDefinition(GameDefs.write(def));
        store.powers.save(power);
        DtCharacterPower row = new DtCharacterPower();
        row.setGame(game);
        row.setCharacter(avatar);
        row.setPower(power);
        row.setLearnedFrom("soul_weapon");
        row.setLearnedTurn(game.getTurnNumber());
        row.setCooldownLeft(0);
        row.setUsesToday(0);
        store.characterPowers.save(row);
    }

    /** Where a critical hit lands: the spot the player aimed for if it's a real weak point the attack can reach, otherwise any of them. */
    private String critSpot(DtGame game, IntentAction action, DtEncounterEnemy enemy, MonsterDef monster) {
        String unnamed = "a vital spot";
        if (monster.weakPoints() == null || monster.weakPoints().isEmpty()) return unnamed;
        // Boss weak points stay hidden until discovered.
        if ("boss".equals(enemy.getMonster().getRankCode())
                && store.flag(game.getId(), "weak_points_known:" + enemy.getMonster().getCode()).isEmpty()) {
            return unnamed;
        }
        List<String> parts = monster.weakPoints().stream().map(GameDefs.WeakPointDef::part).toList();
        if (action.weakPointReachable() && action.weakPoint() != null && !action.weakPoint().isBlank()) {
            String aimed = action.weakPoint().toLowerCase();
            Optional<String> match = parts.stream().filter(part -> sameBodyPart(aimed, part.toLowerCase())).findFirst();
            if (match.isPresent()) return "the " + match.get();
        }
        return "the " + dice.pick(parts);
    }

    /** A cut throat is a cut neck: the same place shouldn't do half the damage because of the word used. */
    public static boolean sameBodyPart(String aimed, String weakPoint) {
        if (aimed.contains(weakPoint) || weakPoint.contains(aimed)) return true;
        return SAME_BODY_PART.stream().anyMatch(group -> group.stream().anyMatch(aimed::contains) && group.stream().anyMatch(weakPoint::contains));
    }

    private record WeaponProfile(double base, String style) {
    }

    /** What the avatar fights with: the soul weapon, else an equipped weapon that isn't worn out, else bare hands. */
    private WeaponProfile weaponProfile(DtCharacter avatar) {
        String soulWeapon = avatar.getSoulWeapon();
        if (soulWeapon != null) {
            return new WeaponProfile(SoulWeaponCatalog.baseDamage(soulWeapon, avatar.getLevel()), SoulWeaponCatalog.style(soulWeapon));
        }
        Optional<DtInventory> weapon = store.equippedIn(avatar, "weapon");
        if (weapon.isPresent() && (weapon.get().getDurability() == null || weapon.get().getDurability() > 0)) {
            ItemDef def = store.itemDef(weapon.get().getItem());
            return new WeaponProfile(def.weaponBase(), blankTo(def.weaponStyle(), "heavy"));
        }
        return new WeaponProfile(2, "heavy");
    }

    /** The numbers for the status panel, from the same formulas combat uses. */
    public CombatStatsDto combatStats(DtCharacter avatar) {
        Attrs attrs = store.effectiveAttrs(avatar);
        String weapon = avatar.getSoulWeapon();
        int level = weaponLevel(avatar);
        WeaponProfile profile = weaponProfile(avatar);
        double physical = RulesHelper.physicalAttack(profile.base(), profile.style(), attrs.str(), attrs.dex());
        double spell = (SoulWeaponCatalog.ARCHMAGE_STAFF.equals(weapon) ? SoulWeaponCatalog.staffSpellBase(avatar.getLevel(), false) * SkillTemplates.SPELL_BONUS : 0) + attrs.intel() * 2.0;
        double ward = wardOf(avatar);
        double armor = RulesHelper.armorRating(armorBase(avatar), attrs.vit(), attrs.agi());
        double crit = RulesHelper.critRate(attrs.dex(), attrs.luk());
        if (SoulWeaponCatalog.RIFT_REVOLVER.equals(weapon) && level >= 4) {
            crit = Math.min(100.0, crit + 30.0);
        }
        Integer block = SoulWeaponCatalog.SWORD_AND_SHIELD.equals(weapon) ? SoulWeaponCatalog.blockPercent(level) : null;
        Integer dodge = SoulWeaponCatalog.KATANA.equals(weapon) && level >= 3 ? 30 : null;

        return new CombatStatsDto(round(physical), profile.style(), SoulWeaponCatalog.piercesArmor(weapon), round(spell), round(armor),
                round(RulesHelper.physicalMitigation(armor, avatar.getLevel()) * 100), round(Math.max(5.0, RulesHelper.accuracy(attrs.agi()) - store.needsOf(avatar).accuracyPenalty())), round(RulesHelper.evasion(attrs.agi())),
                round(crit), round(RulesHelper.critDamage(attrs.dex()) * 100), attrs.agi(), block, dodge,
                round(ward), round(RulesHelper.spellMitigation(ward, avatar.getLevel()) * 100));
    }

    /** The numbers on a person's sheet, from the same formulas their blows use in a fight. */
    public CombatStatsDto personCombatStats(DtCharacter person) {
        Attrs attrs = store.effectiveAttrs(person);
        double attack = RulesHelper.physicalAttack(othersWeaponBase(person), "heavy", attrs.str(), attrs.dex()) * Limbs.attackMultiplier(person.getInjuries());
        return sheetCombatStats(attrs, attack, armorBase(person), wardOf(person), person.getLevel());
    }

    /** The numbers on a monster's sheet, from the same formulas its blows use in a fight. */
    public CombatStatsDto monsterCombatStats(MonsterDef monster, String injuries, int level) {
        Attrs attrs = monster.attrs();
        double attack = RulesHelper.physicalAttack(monster.weaponBase(), "heavy", attrs.str(), attrs.dex()) * Limbs.attackMultiplier(injuries);
        return sheetCombatStats(attrs, attack, monster.armorBase(), monsterWard(monster, level), level);
    }

    /** Armor shown against an attacker of their own level. */
    private static CombatStatsDto sheetCombatStats(Attrs attrs, double attack, double armorBase, double ward, int level) {
        double armor = RulesHelper.armorRating(armorBase, attrs.vit(), attrs.agi());
        return new CombatStatsDto(round(attack), "heavy", false, round(attrs.intel() * 2.0), round(armor), round(RulesHelper.physicalMitigation(armor, level) * 100),
                round(RulesHelper.accuracy(attrs.agi())), round(RulesHelper.evasion(attrs.agi())), round(RulesHelper.critRate(attrs.dex(), attrs.luk())),
                round(RulesHelper.critDamage(attrs.dex()) * 100), attrs.agi(), null, null, round(ward), round(RulesHelper.spellMitigation(ward, level) * 100));
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private double physicalDamage(DtGame game, DtCharacter avatar, Attrs attrs, DtCharacterPower powerRow, MonsterDef monster, DtEncounterEnemy enemy, Resolution res) {
        WeaponProfile profile = weaponProfile(avatar);
        double weaponBase = profile.base();
        String style = profile.style();
        String soulWeapon = avatar.getSoulWeapon();
        boolean scaled = powerRow != null && SkillTemplates.scales(def(powerRow));
        if (powerRow != null && !scaled) {
            weaponBase += def(powerRow).basePower();
        }
        double attack = RulesHelper.physicalAttack(weaponBase, style, attrs.str(), attrs.dex());
        if (scaled) {
            attack *= SkillTemplates.blowMultiplier(def(powerRow));
            res.calc("  %s: × %.2f of a normal blow", powerRow.getPower().getName(), SkillTemplates.blowMultiplier(def(powerRow)));
        }
        Attrs defender = monster.attrs();
        double rating = RulesHelper.armorRating(monster.armorBase(), defender.vit(), defender.agi());
        boolean armorBroken = store.flag(game.getId(), ARMOR_BROKEN + enemy.getId()).isPresent();
        double counted = SoulWeaponCatalog.piercesArmor(soulWeapon) ? rating * 0.5 : rating;
        double mitigation = armorBroken ? 0.0 : RulesHelper.physicalMitigation(counted, avatar.getLevel());
        res.calc("  Attack power %.0f, armor blocks %s%%", attack, Hidden.of(enemy, Hidden.COMBAT, Math.round(mitigation * 100)));
        double damage = attack * (1 - mitigation) * levelGap(avatar.getLevel(), enemy, res);
        if (soulWeapon != null) {
            if (SoulWeaponCatalog.GREATSWORD.equals(soulWeapon) && weaponLevel(avatar) >= 3) {
                double rage = 2.0 - (double) avatar.getHp() / Math.max(1, store.maxHp(avatar));
                damage *= rage;
                res.calc("  × Low HP rage: %.2f", rage);
            }
        }
        if (powerRow != null) {
            List<String> elements = GameStore.elementsOf(powerRow.getPower().getElements());
            if (!elements.isEmpty()) {
                double m = bestMatchup(elements, monster);
                double resist = enemyResistance(elements, monster);
                damage *= m * (1 - resist / 100.0);
                res.calc("  × Matchup %s × (1 − %s%% resist)", Hidden.of(enemy, Hidden.AFFINITY, String.format(Locale.ROOT, "%.2f", m)), Hidden.of(enemy, Hidden.AFFINITY, Math.round(resist)));
            }
        }
        return damage;
    }

    private double spellDamage(DtCharacter avatar, Attrs attrs, DtCharacterPower powerRow, MonsterDef monster, DtEncounterEnemy enemy, Resolution res) {
        int defenderLevel = store.levelOf(enemy);
        PowerDef def = def(powerRow);
        List<String> elements = GameStore.elementsOf(powerRow.getPower().getElements());
        double multiplier = elements.stream().mapToDouble(e -> RulesHelper.affinityMultiplier(store.affinity(avatar, e))).average().orElse(1.0);
        int base = spellBase(avatar, def);
        double attack = RulesHelper.spellAttack(base, attrs.intel(), multiplier);
        if (elements.size() == 2 && store.hasSkill(avatar, StartingSkillCatalog.ELEMENTAL_SOVEREIGN) && store.skillLevel(avatar) >= 3) {
            attack *= 1.1;
        }
        boolean staff = SoulWeaponCatalog.ARCHMAGE_STAFF.equals(avatar.getSoulWeapon());
        double m = bestMatchup(elements, monster);
        double resist = staff && weaponLevel(avatar) >= 3 ? 0 : enemyResistance(elements, monster);
        res.calc("  Spell base %d + INT %d × 2 × affinity %.2f = %.1f", base, attrs.intel(), multiplier, attack);
        res.calc("  × Matchup %s × (1 − %s%% resist)", Hidden.of(enemy, Hidden.AFFINITY, String.format(Locale.ROOT, "%.2f", m)), Hidden.of(enemy, Hidden.AFFINITY, Math.round(resist)));
        countCast(powerRow, avatar, elements);
        double ward = RulesHelper.spellMitigation(monsterWard(monster, defenderLevel), avatar.getLevel());
        res.calc("  Ward blocks %s%%", Hidden.of(enemy, Hidden.COMBAT, Math.round(ward * 100)));
        double damage = attack * m * (1 - resist / 100.0) * (1 - ward) * levelGap(avatar.getLevel(), enemy, res);
        if (staff && !isStaffSpell(def)) {
            damage *= SoulWeaponCatalog.STAFF_OTHER_SPELLS;
            res.calc("  × Archmage Staff: %.1f", SoulWeaponCatalog.STAFF_OTHER_SPELLS);
        }
        return damage;
    }

    private static boolean isStaffSpell(PowerDef def) {
        return "soul_weapon".equals(def.tier());
    }

    /** The staff's own spells grow with the avatar. Every other spell has the base its template set. */
    private int spellBase(DtCharacter avatar, PowerDef def) {
        if (isStaffSpell(def) && SoulWeaponCatalog.ARCHMAGE_STAFF.equals(avatar.getSoulWeapon())) {
            return (int) Math.round(SoulWeaponCatalog.staffSpellBase(avatar.getLevel(), "area".equals(def.target())) * SkillTemplates.SPELL_BONUS);
        }
        return (int) Math.round(SkillTemplates.spellBase(def, avatar.getLevel()));
    }

    /** Someone's ward: what they wear, plus INT and LUK. Someone of this world with no gear of record wears common armor of middle weight. */
    private double wardOf(DtCharacter c) {
        double gear = 0;
        boolean any = false;
        for (DtInventory entry : store.inventory.findByCharacterId(c.getId())) {
            if (entry.getSlot() == null || (entry.getDurability() != null && entry.getDurability() <= 0)) continue;
            GameDefs.ItemDef item = store.itemDef(entry.getItem());
            gear += item.wardBase();
            any = any || item.wardBase() > 0 || item.armorBase() > 0;
        }
        if (!any && !Boolean.TRUE.equals(c.getIsPlayer())) gear = RulesHelper.commonArmorSet(c.getLevel()) * RulesHelper.armorWeightShares("medium")[1];
        Attrs attrs = store.effectiveAttrs(c);
        return RulesHelper.wardRating(gear, attrs.intel(), attrs.luk());
    }

    /** A monster's ward: its level stands in for gear, plus its INT and LUK. A brute has little, a caster a lot. */
    private static double monsterWard(MonsterDef monster, int level) {
        return RulesHelper.wardRating(Math.max(1, level), monster.intel(), monster.luk());
    }

    /** Nothing is ever certain to hit or certain to miss. */
    private static double cappedHit(double chance) {
        return Math.max(5.0, Math.min(99.0, chance));
    }

    /** The soft level gap's damage, shown in the calculation when it changes anything. */
    private double levelGap(int attackerLevel, DtEncounterEnemy defender, Resolution res) {
        int defenderLevel = store.levelOf(defender);
        double gap = RulesHelper.levelGapDamage(attackerLevel, defenderLevel);
        // The factor gives the level away, so it hides with it.
        if (gap != 1.0) res.calc("  × Level %d against %s: %s", attackerLevel, Hidden.of(defender, Hidden.HP_LEVEL, defenderLevel),
                Hidden.of(defender, Hidden.HP_LEVEL, String.format(Locale.ROOT, "%.2f", gap)));
        return gap;
    }

    /** Affinity growth: +1 per 10 successful casts of an element, twice as fast for Elemental Sovereign. */
    private void countCast(DtCharacterPower powerRow, DtCharacter avatar, List<String> elements) {
        DtGame game = avatar.getGame();
        int needed = store.hasSkill(avatar, StartingSkillCatalog.ELEMENTAL_SOVEREIGN) ? 5 : 10;
        for (String element : elements) {
            String key = "casts:" + element;
            int casts = store.flagInt(game.getId(), key) + 1;
            if (casts >= needed) {
                store.addAffinity(game, avatar, element, 1);
                casts = 0;
            }
            store.setFlag(game, key, String.valueOf(casts));
        }
    }

    private double bestMatchup(List<String> elements, MonsterDef monster) {
        double best = 0.75;
        boolean any = false;
        for (String element : elements) {
            double value = 1.0;
            if (monster.weaknesses() != null && monster.weaknesses().contains(element)) value = 1.5;
            else if (monster.resistances() != null && monster.resistances().contains(element)) value = 0.75;
            else if (monster.elements() != null && !monster.elements().isEmpty()) {
                value = monster.elements().keySet().stream().mapToDouble(d -> RulesHelper.matchup(element, d)).max().orElse(1.0);
            }
            best = Math.max(best, value);
            any = true;
        }
        return any ? best : 1.0;
    }

    private double enemyResistance(List<String> elements, MonsterDef monster) {
        if (monster.elements() == null || elements.isEmpty()) return 0;
        double avg = elements.stream().mapToInt(e -> monster.elements().getOrDefault(e, 0)).average().orElse(0);
        return RulesHelper.elementalResistance(avg, 50);
    }

    private void enemyStrikesBack(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, MonsterDef monster, Resolution res) {
        if (store.flag(game.getId(), STUNNED + enemy.getId()).isPresent()) {
            store.clearFlag(game, STUNNED + enemy.getId());
            res.calc("  %s can't attack: it lost this attack", enemy.getLabel());
            res.outcomes.add(enemy.getLabel() + " tries to strike back but is still reeling.");
            return;
        }
        if (enemyLosesActionOrUsesSkill(game, avatar, enemy, monster, res)) return;
        List<DtCharacter> allies = store.fightingAllies(game.getId());
        if (!allies.isEmpty() && dice.d100() <= 50) {
            strikeAlly(game, avatar, dice.pick(allies), enemy, monster, res);
            return;
        }
        enemyHitsAvatar(game, avatar, enemy, monster, res);
    }

    private void enemyHitsAvatar(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, MonsterDef monster, Resolution res) {
        String soulWeapon = avatar.getSoulWeapon();
        int weaponLevel = weaponLevel(avatar);
        if (SoulWeaponCatalog.KATANA.equals(soulWeapon) && weaponLevel >= 3 && dice.chance(30)) {
            res.calc("  Katana: dodges %s's attack", enemy.getLabel());
            res.outcomes.add(enemy.getLabel() + " strikes back, but the avatar is already somewhere else.");
            return;
        }
        if (SoulWeaponCatalog.SWORD_AND_SHIELD.equals(soulWeapon) && dice.chance(SoulWeaponCatalog.blockPercent(weaponLevel))) {
            blockAndStrikeBack(game, avatar, enemy, monster, res);
            return;
        }
        Attrs attacker = monster.attrs();
        Attrs defender = store.effectiveAttrs(avatar);
        double chance = cappedHit(enemyHitChance(enemy, attacker, avatar, defender) - (res.defending ? DEFENDING_HIT_PENALTY : 0));
        int roll = dice.d100();
        res.calc("  %s strikes back: rolled %d, needed %.0f or less", enemy.getLabel(), roll, chance);
        if (!fateLetsItLand(game, avatar, roll <= chance, chance, res)) {
            res.outcomes.add(enemy.getLabel() + " strikes back but misses the avatar.");
            return;
        }
        double attack = RulesHelper.physicalAttack(monster.weaponBase(), "heavy", attacker.str(), attacker.dex()) * Limbs.attackMultiplier(enemy.getInjuries());
        double mitigation = RulesHelper.physicalMitigation(RulesHelper.armorRating(armorBase(avatar), defender.vit(), defender.agi()), store.levelOf(enemy));
        double damage = attack * (1 - mitigation) * SkillTemplates.incomingMultiplier(store.statusCodes(avatar)) * (res.defending ? DEFENDING_DAMAGE : 1.0)
                * RulesHelper.levelGapDamage(store.levelOf(enemy), avatar.getLevel());
        int critRoll = dice.d100();
        if (critRoll <= RulesHelper.critRate(attacker.dex(), attacker.luk())) {
            damage *= RulesHelper.critDamage(attacker.dex());
            res.calc("  Enemy crit: rolled %d", critRoll);
        }
        int dealt = Math.max(1, (int) Math.round(damage));
        wearArmor(avatar);
        res.outcomes.add(enemy.getLabel() + " hits the avatar, " + severity(dealt, store.maxHp(avatar)) + ".");
        damageAvatar(game, avatar, dealt, "Hit by " + enemy.getLabel(), res);
    }

    private double enemyHitChance(DtEncounterEnemy enemy, Attrs attacker, DtCharacter target, Attrs defender) {
        // Not capped here: whoever uses it takes off defending first, then caps it.
        return (RulesHelper.hitChance(attacker.agi(), defender.agi()) + RulesHelper.levelGapHit(store.levelOf(enemy), target.getLevel())
                - SkillTemplates.hitPenalty(SkillTemplates.codes(enemy.getStatuses())) - Limbs.hitPenalty(enemy.getInjuries())
                + SkillTemplates.easierToHit(store.statusCodes(target)));
    }

    private boolean fateLetsItLand(DtGame game, DtCharacter avatar, boolean hit, double chance, Resolution res) {
        if (hit && store.hasSkill(avatar, StartingSkillCatalog.FATE_REWRITE) && store.skillLevel(avatar) >= 4 && spendReroll(game, avatar, res)) {
            int reroll = dice.d100();
            res.calc("  Fate Rewrite rerolls the enemy's hit: rolled %d", reroll);
            return reroll <= chance;
        }
        return hit;
    }

    // ----- Skills used by everyone but the avatar -----

    /** Which of someone's skills they could use right now. They pay no MP or Stamina: the cooldown is what limits them. */
    private List<DtPower> readySkills(DtGame game, String who, List<DtPower> skills, String injuries, List<String> statuses, boolean someoneNeedsHealing) {
        boolean silenced = SkillTemplates.silenced(statuses);
        return skills.stream().filter(power -> {
            PowerDef def = GameDefs.read(power.getDefinition(), PowerDef.class);
            Optional<SkillTemplates.Template> template = SkillTemplates.find(def.template());
            if (template.isEmpty() || store.flagInt(game.getId(), SKILL_READY_AT + who + ":" + power.getId()) > game.getTurnNumber() + 1) return false;
            boolean spell = SkillTemplates.SPELL.equals(template.get().type());
            if (spell ? silenced : Limbs.lostWeaponArm(injuries)) return false;
            if (SkillTemplates.HEAL.equals(template.get().effect())) return someoneNeedsHealing;
            return !SkillTemplates.GUARD.equals(template.get().effect()) || !statuses.contains(SkillTemplates.GUARD);
        }).toList();
    }

    private void startCooldown(DtGame game, String who, DtPower power, PowerDef def) {
        int wait = Math.max(def.cooldownTurns(), OTHERS_MIN_SKILL_COOLDOWN);
        store.setFlag(game, SKILL_READY_AT + who + ":" + power.getId(), String.valueOf(game.getTurnNumber() + 2 + wait));
    }

    private boolean enemyLosesActionOrUsesSkill(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, MonsterDef monster, Resolution res) {
        List<String> statuses = SkillTemplates.codes(enemy.getStatuses());
        if (SkillTemplates.losesAction(statuses)) {
            res.calc("  %s can't act: %s", enemy.getLabel(), SkillTemplates.describe(enemy.getStatuses()));
            res.outcomes.add(enemy.getLabel() + " can't act this moment, because it's " + SkillTemplates.describe(enemy.getStatuses()) + ".");
            return true;
        }
        if (isCrowd(enemy)) return false;
        List<DtPower> ready = readySkills(game, "e" + enemy.getId(), store.skillsOf(enemy), enemy.getInjuries(), statuses, enemy.getHp() * 100 < enemy.getMaxHp() * OTHERS_HEAL_BELOW_PERCENT);
        if (ready.isEmpty() || !dice.chance(OTHERS_SKILL_PERCENT)) return false;

        DtPower power = dice.pick(ready);
        PowerDef def = GameDefs.read(power.getDefinition(), PowerDef.class);
        SkillTemplates.Template template = SkillTemplates.find(def.template()).orElseThrow();
        startCooldown(game, "e" + enemy.getId(), power, def);
        res.calc("  %s uses %s", enemy.getLabel(), power.getName());

        if (SkillTemplates.HEAL.equals(template.effect())) {
            int before = enemy.getHp();
            enemy.setHp(Math.min(enemy.getMaxHp(), before + SkillTemplates.healAmount(def, store.levelOf(enemy), monster.intel())));
            res.calc("  %s heals itself: HP %s → %s", enemy.getLabel(), Hidden.of(enemy, Hidden.HP_LEVEL, before), Hidden.of(enemy, Hidden.HP_LEVEL, enemy.getHp()));
            res.outcomes.add(enemy.getLabel() + " uses " + power.getName() + " and heals itself.");
            return true;
        }
        if (SkillTemplates.GUARD.equals(template.effect())) {
            SkillTemplates.status(def.status()).ifPresent(status -> enemy.setStatuses(SkillTemplates.with(enemy.getStatuses(), status)));
            res.outcomes.add(enemy.getLabel() + " uses " + power.getName() + " and braces, so blows on it are halved for now.");
            return true;
        }

        List<DtCharacter> allies = store.fightingAllies(game.getId()).stream().filter(a -> !"downed".equals(a.getStatus())).toList();
        List<DtCharacter> targets = new ArrayList<>();
        if ("area".equals(template.target())) {
            targets.add(avatar);
            targets.addAll(allies);
        } else {
            targets.add(!allies.isEmpty() && dice.chance(50) ? dice.pick(allies) : avatar);
        }
        for (DtCharacter target : targets) {
            if (res.avatarDied) break;
            enemySkillLands(game, avatar, enemy, monster, power, def, template, target, res);
        }
        return true;
    }

    private void enemySkillLands(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, MonsterDef monster, DtPower power, PowerDef def,
                                 SkillTemplates.Template template, DtCharacter target, Resolution res) {
        boolean onAvatar = target.getId().equals(avatar.getId());
        boolean physical = SkillTemplates.PHYSICAL.equals(template.type());
        String targetName = onAvatar ? "the avatar" : target.getName();
        String use = enemy.getLabel() + " uses " + power.getName() + " on " + targetName;
        if (onAvatar && SoulWeaponCatalog.KATANA.equals(avatar.getSoulWeapon()) && weaponLevel(avatar) >= 3 && dice.chance(30)) {
            res.calc("  Katana: dodges %s", power.getName());
            res.outcomes.add(use + ", but the avatar is already somewhere else.");
            return;
        }
        if (onAvatar && physical && SoulWeaponCatalog.SWORD_AND_SHIELD.equals(avatar.getSoulWeapon()) && dice.chance(SoulWeaponCatalog.blockPercent(weaponLevel(avatar)))) {
            blockAndStrikeBack(game, avatar, enemy, monster, res);
            return;
        }
        Attrs attacker = monster.attrs();
        Attrs defender = store.effectiveAttrs(target);
        double chance = cappedHit(enemyHitChance(enemy, attacker, target, defender) - (onAvatar && res.defending ? DEFENDING_HIT_PENALTY : 0));
        int roll = dice.d100();
        res.calc("  %s → %s: rolled %d, needed %.0f or less", power.getName(), target.getName(), roll, chance);
        boolean hit = roll <= chance;
        if (onAvatar) hit = fateLetsItLand(game, avatar, hit, chance, res);
        if (!hit) {
            res.outcomes.add(use + " and misses.");
            return;
        }
        List<String> elements = GameStore.elementsOf(power.getElements());
        if (!SkillTemplates.AFFLICT.equals(template.effect())) {
            double attack = physical
                    ? othersBlow(attacker, monster.weaponBase(), enemy.getInjuries(), def)
                    : RulesHelper.spellAttack(SkillTemplates.spellBase(def, store.levelOf(enemy)), attacker.intel(), 1.0);
            double reduced = physical
                    ? 1 - RulesHelper.physicalMitigation(RulesHelper.armorRating(armorBase(target), defender.vit(), defender.agi()), store.levelOf(enemy))
                    : (1 - personResistance(target, elements) / 100.0) * (1 - RulesHelper.spellMitigation(wardOf(target), store.levelOf(enemy)));
            int dealt = Math.max(1, (int) Math.round(attack * reduced * RulesHelper.levelGapDamage(store.levelOf(enemy), target.getLevel()) * SkillTemplates.incomingMultiplier(store.statusCodes(target))
                    * (onAvatar && res.defending ? DEFENDING_DAMAGE : 1.0)));
            if (onAvatar) {
                if (physical) wearArmor(avatar);
                res.outcomes.add(use + ", hurting them " + severity(dealt, store.maxHp(avatar)) + ".");
                damageAvatar(game, avatar, dealt, "Hit by " + enemy.getLabel() + "'s " + power.getName(), res);
            } else {
                if (SoulWeaponCatalog.SWORD_AND_SHIELD.equals(avatar.getSoulWeapon()) && weaponLevel(avatar) >= 2) dealt = Math.max(1, dealt / 2);
                res.outcomes.add(use + ".");
                hurtAlly(enemy, target, dealt, res);
            }
        } else {
            res.outcomes.add(use + ".");
        }
        if (target.getHp() > 0) afflictPerson(game, avatar, target, def, power, othersAttackPower(attacker, monster.weaponBase(), enemy.getInjuries(), null, def, power, store.levelOf(enemy)), res);
    }

    private double personResistance(DtCharacter person, List<String> elements) {
        double average = elements.stream().mapToInt(e -> store.affinity(person, e)).average().orElse(0);
        return RulesHelper.elementalResistance(average, 50);
    }

    private void afflictPerson(DtGame game, DtCharacter avatar, DtCharacter target, PowerDef def, DtPower power, double attackPower, Resolution res) {
        Optional<SkillTemplates.Status> found = SkillTemplates.status(def.status()).filter(s -> !SkillTemplates.GUARD.equals(s.code()));
        if (found.isEmpty()) return;
        boolean onAvatar = target.getId().equals(avatar.getId());
        if (onAvatar && SoulWeaponCatalog.SWORD_AND_SHIELD.equals(avatar.getSoulWeapon()) && weaponLevel(avatar) >= 3) return;
        SkillTemplates.Status status = found.get();
        double resist = personResistance(target, GameStore.elementsOf(power.getElements()));
        if (status.hurtsOverTime()) {
            // It always takes hold, and affinity lowers what it does, just as it lowers the blow.
            int damage = Math.max(1, (int) Math.round(SkillTemplates.damagePerTurn(status, attackPower) * (1 - resist / 100.0)));
            res.calc("  %s on %s: %d a turn (%s%% resisted)", status.name(), target.getName(), damage, Hidden.of(target, Hidden.AFFINITY, Math.round(resist)));
            store.inflict(game, target, status, damage);
        } else {
            double chance = status.chance() * (1 - resist / 100.0);
            int roll = dice.d100();
            res.calc("  %s on %s: rolled %d, needed %.0f or less", status.name(), target.getName(), roll, chance);
            if (roll > chance) return;
            store.inflict(game, target, status);
        }
        res.outcomes.add((onAvatar ? "The avatar" : target.getName()) + " is now " + status.word() + ". Show it.");
    }

    private void afflictEnemy(double attackPower, DtEncounterEnemy enemy, MonsterDef monster, PowerDef def, DtPower power, Resolution res) {
        Optional<SkillTemplates.Status> found = SkillTemplates.status(def.status()).filter(s -> !SkillTemplates.GUARD.equals(s.code()));
        if (found.isEmpty() || isCrowd(enemy)) return;
        SkillTemplates.Status status = found.get();
        List<String> elements = GameStore.elementsOf(power.getElements());
        if (status.hurtsOverTime()) {
            // It always takes hold, and weakness and affinity change what it does, just as they change the blow.
            double matchup = elements.isEmpty() ? 1.0 : bestMatchup(elements, monster);
            double resist = enemyResistance(elements, monster);
            int damage = Math.max(1, (int) Math.round(SkillTemplates.damagePerTurn(status, attackPower) * matchup * (1 - resist / 100.0)));
            res.calc("  %s on %s: %d a turn (matchup %s, %s%% resisted)", status.name(), enemy.getLabel(), damage,
                    Hidden.of(enemy, Hidden.AFFINITY, String.format(java.util.Locale.ROOT, "%.2f", matchup)), Hidden.of(enemy, Hidden.AFFINITY, Math.round(resist)));
            enemy.setStatuses(SkillTemplates.with(enemy.getStatuses(), status, damage));
            res.outcomes.add(enemy.getLabel() + " is now " + status.word() + ". Show it.");
            return;
        }
        double chance = status.chance() * (1 - enemyResistance(elements, monster) / 100.0);
        if (monster.resistances() != null && elements.stream().anyMatch(monster.resistances()::contains)) chance /= 2;
        // A boss shakes off being stopped more easily than being hurt.
        if ("boss".equals(enemy.getMonster().getRankCode()) && status.blocks().contains("act")) chance /= 2;
        int roll = dice.d100();
        res.calc("  %s on %s: rolled %d, needed %.0f or less", status.name(), enemy.getLabel(), roll, chance);
        if (roll > chance) return;
        enemy.setStatuses(SkillTemplates.with(enemy.getStatuses(), status));
        res.outcomes.add(enemy.getLabel() + " is now " + status.word() + ". Show it.");
    }

    /** How hard the avatar's blow or spell is before armor, crits or resistance, which is what a status it leaves is a share of. */
    private double avatarAttackPower(DtCharacter avatar, DtCharacterPower powerRow) {
        Attrs attrs = store.effectiveAttrs(avatar);
        String weapon = avatar.getSoulWeapon();
        if (powerRow != null && "spell".equals(powerRow.getPower().getType())) {
            List<String> elements = GameStore.elementsOf(powerRow.getPower().getElements());
            double multiplier = elements.stream().mapToDouble(e -> RulesHelper.affinityMultiplier(store.affinity(avatar, e))).average().orElse(1.0);
            double power = RulesHelper.spellAttack(spellBase(avatar, def(powerRow)), attrs.intel(), multiplier);
            return SoulWeaponCatalog.ARCHMAGE_STAFF.equals(weapon) && !isStaffSpell(def(powerRow)) ? power * SoulWeaponCatalog.STAFF_OTHER_SPELLS : power;
        }
        WeaponProfile profile = weaponProfile(avatar);
        boolean scaled = powerRow != null && SkillTemplates.scales(def(powerRow));
        double base = profile.base() + (powerRow == null || scaled ? 0 : def(powerRow).basePower());
        return RulesHelper.physicalAttack(base, profile.style(), attrs.str(), attrs.dex()) * (scaled ? SkillTemplates.blowMultiplier(def(powerRow)) : 1.0);
    }

    /** The same for an ally or an enemy, whose plain blow is weaponBase. */
    private double othersAttackPower(Attrs attrs, double weaponBase, String injuries, DtCharacter caster, PowerDef def, DtPower power, int level) {
        if (SkillTemplates.SPELL.equals(power.getType())) {
            List<String> elements = GameStore.elementsOf(power.getElements());
            double multiplier = caster == null ? 1.0 : elements.stream().mapToDouble(e -> RulesHelper.affinityMultiplier(store.affinity(caster, e))).average().orElse(1.0);
            return RulesHelper.spellAttack(SkillTemplates.spellBase(def, level), attrs.intel(), multiplier);
        }
        return othersBlow(attrs, weaponBase, injuries, def);
    }

    /** An ally's or enemy's physical skill: their plain blow, times what the skill multiplies it by. */
    private static double othersBlow(Attrs attrs, double weaponBase, String injuries, PowerDef def) {
        boolean scaled = SkillTemplates.scales(def);
        return RulesHelper.physicalAttack(weaponBase + (scaled ? 0 : def.basePower()), "heavy", attrs.str(), attrs.dex()) * Limbs.attackMultiplier(injuries)
                * (scaled ? SkillTemplates.blowMultiplier(def) : 1.0);
    }

    /** A wound that won't stop bleeding: a lost limb, or the katana's cut. It follows the same rule as a skill's bleed. */
    private void bleed(DtEncounterEnemy enemy, double attackPower, Resolution res) {
        if (isCrowd(enemy) || enemy.getHp() <= 0) return;
        SkillTemplates.Status status = SkillTemplates.status("bleed").orElseThrow();
        int damage = Math.max(1, (int) Math.round(SkillTemplates.damagePerTurn(status, attackPower)));
        enemy.setStatuses(SkillTemplates.with(enemy.getStatuses(), status, damage));
        res.calc("  %s bleeds: %d a turn for %d turns", enemy.getLabel(), damage, status.duration());
    }

    /** A skill's burn, poison or bleed set its own damage. A status the story made up hurts by a share of max HP, as it always has. */
    private int statusDamage(DtActiveStatus active, DtCharacter person) {
        if (active.getDamagePerTurn() != null) return active.getDamagePerTurn();
        int pct = store.statusDef(active.getStatusEffect()).damagePctMaxHp();
        return pct <= 0 ? 0 : Math.max(1, store.maxHp(person) * pct * active.getStacks() / 100);
    }

    /** Runs before the scene is written, so the scene can show what statuses did. */
    public void tickStatuses(DtGame game, DtCharacter avatar, Resolution res) {
        for (DtActiveStatus active : store.activeStatuses.findByGameId(game.getId())) {
            DtCharacter person = active.getCharacter();
            if (person.getId().equals(avatar.getId())) continue;
            int hurt = statusDamage(active, person);
            if (hurt > 0 && person.getHp() > 0 && !"dead".equals(person.getStatus())) {
                int before = person.getHp();
                person.setHp(Math.max(0, before - hurt));
                res.calc("%s suffers %s: HP %s → %s", person.getName(), active.getStatusEffect().getName(), Hidden.of(person, Hidden.HP_LEVEL, before), Hidden.of(person, Hidden.HP_LEVEL, person.getHp()));
                if (person.getHp() == 0) {
                    person.setStatus("downed");
                    res.outcomes.add(active.getStatusEffect().getName() + " takes " + person.getName() + " down; they're unconscious and in danger, not dead.");
                }
            }
            active.setTurnsLeft(active.getTurnsLeft() - 1);
            if (active.getTurnsLeft() <= 0) store.activeStatuses.delete(active);
        }
        boolean someoneFell = false;
        for (DtEncounterEnemy enemy : List.copyOf(store.enemies.findByGameIdAndActiveTrue(game.getId()))) {
            List<String> left = new ArrayList<>();
            for (String entry : SkillTemplates.list(enemy.getStatuses())) {
                String code = entry.split(":")[0];
                if ("bleed".equals(code) && res.maimedThisTurn.contains(enemy.getId())) {
                    left.add(entry);
                    continue;
                }
                int hurt = SkillTemplates.damageOf(entry);
                if (hurt > 0 && enemy.getHp() > 0) {
                    int before = enemy.getHp();
                    enemy.setHp(Math.max(0, before - hurt));
                    res.calc("%s suffers %s: HP %s → %s", enemy.getLabel(), SkillTemplates.status(code).orElseThrow().name(), Hidden.of(enemy, Hidden.HP_LEVEL, before), Hidden.of(enemy, Hidden.HP_LEVEL, enemy.getHp()));
                    res.outcomes.add(enemy.getLabel() + " is still " + SkillTemplates.status(code).orElseThrow().word() + ", and it costs them.");
                }
                int turns = SkillTemplates.turnsLeft(entry) - 1;
                if (turns > 0) left.add(code + ":" + turns + (hurt > 0 ? ":" + hurt : ""));
            }
            enemy.setStatuses(SkillTemplates.join(left));
            if (enemy.getHp() == 0) {
                res.outcomes.add(enemy.getLabel() + " dies of its wounds.");
                res.killedByOther = true;
                defeatEnemy(game, avatar, enemy, res);
                res.killedByOther = false;
                someoneFell = true;
            }
        }
        if (someoneFell) closeFightIfOver(game, avatar, res);
    }

    private void blockAndStrikeBack(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, MonsterDef monster, Resolution res) {
        Attrs attrs = store.effectiveAttrs(avatar);
        res.calc("  Shield blocks %s's attack and strikes back", enemy.getLabel());
        int dealt = Math.max(1, (int) Math.round(physicalDamage(game, avatar, attrs, null, monster, enemy, res)));
        int before = enemy.getHp();
        enemy.setHp(Math.max(0, before - dealt));
        countFallen(enemy);
        res.calc("  Counter: %d | %s HP %s → %s", dealt, enemy.getLabel(), Hidden.of(enemy, Hidden.HP_LEVEL, before), Hidden.of(enemy, Hidden.HP_LEVEL, enemy.getHp()));
        res.outcomes.add("The avatar's shield stops " + enemy.getLabel() + "'s blow and the sword answers" + (enemy.getHp() == 0 ? ", felling it." : "."));
        if (enemy.getHp() == 0) defeatEnemy(game, avatar, enemy, res);
    }

    private void strikeAlly(DtGame game, DtCharacter avatar, DtCharacter ally, DtEncounterEnemy enemy, MonsterDef monster, Resolution res) {
        Attrs attacker = monster.attrs();
        Attrs defender = store.effectiveAttrs(ally);
        double attack = RulesHelper.physicalAttack(monster.weaponBase(), "heavy", attacker.str(), attacker.dex()) * Limbs.attackMultiplier(enemy.getInjuries());
        double mitigation = RulesHelper.physicalMitigation(RulesHelper.armorRating(armorBase(ally), defender.vit(), defender.agi()), store.levelOf(enemy));
        int dealt = Math.max(1, (int) Math.round(attack * (1 - mitigation) * SkillTemplates.incomingMultiplier(store.statusCodes(ally))
                * RulesHelper.levelGapDamage(store.levelOf(enemy), ally.getLevel())));
        if (SoulWeaponCatalog.SWORD_AND_SHIELD.equals(avatar.getSoulWeapon()) && weaponLevel(avatar) >= 2) {
            dealt = Math.max(1, dealt / 2);
        }

        if ("downed".equals(ally.getStatus())) {
            ally.setStatus("dead");
            ally.setSceneAlly(false);
            ally.setIsCompanion(false);
            res.bigMoment = true;
            res.outcomes.add(enemy.getLabel() + " strikes the downed " + ally.getName() + ", killing them outright. This death is real and permanent.");
            res.calc("  %s strikes downed ally %s → dead", enemy.getLabel(), ally.getName());
            return;
        }
        hurtAlly(enemy, ally, dealt, res);
    }

    private void hurtAlly(DtEncounterEnemy enemy, DtCharacter ally, int dealt, Resolution res) {
        int before = ally.getHp();
        ally.setHp(Math.max(0, before - dealt));
        res.calc("  %s hits %s: %d | HP %s → %s", enemy.getLabel(), ally.getName(), dealt, Hidden.of(ally, Hidden.HP_LEVEL, before), Hidden.of(ally, Hidden.HP_LEVEL, ally.getHp()));
        if (ally.getHp() == 0) {
            ally.setStatus("downed");
            res.outcomes.add(enemy.getLabel() + " strikes " + ally.getName() + " down; they're unconscious and in danger, not dead.");
        } else {
            res.outcomes.add(enemy.getLabel() + " hits " + ally.getName() + ", " + severity(dealt, store.maxHp(ally)) + ".");
            String warning = hitsLeftWarning(ally.getName(), ally.getHp(), store.maxHp(ally), dealt);
            if (warning != null) res.outcomes.add(warning);
        }
    }

    private void alliesAct(DtGame game, Resolution res) {
        boolean headed = false;
        List<String> exchange = new ArrayList<>();
        for (DtCharacter ally : store.fightingAllies(game.getId())) {
            if ("downed".equals(ally.getStatus()) || store.flag(game.getId(), ALLY_HOLDING + ally.getId()).isPresent()) continue;
            if (SkillTemplates.losesAction(store.statusCodes(ally))) {
                res.calc("  Ally %s can't act", ally.getName());
                exchange.add(ally.getName() + " can't act this moment");
                continue;
            }
            List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
            if (active.isEmpty()) break;
            if (!headed) {
                res.calc("Your allies");
                headed = true;
            }
            if (allyUsesSkill(game, ally, active, exchange, res)) continue;
            DtEncounterEnemy enemy = dice.pick(active);
            res.engage(enemy, ally);
            MonsterDef monster = store.monsterDef(enemy);
            Attrs attrs = store.effectiveAttrs(ally);
            Attrs defender = monster.attrs();
            double chance = allyHitChance(ally, attrs, enemy, defender);
            int roll = dice.d100();
            if (roll > chance) {
                res.calc("  Ally %s → %s: missed (rolled %d, needed %.0f or less)", ally.getName(), enemy.getLabel(), roll, chance);
                exchange.add(ally.getName() + " attacks " + enemy.getLabel() + " and misses");
                continue;
            }
            double attack = RulesHelper.physicalAttack(othersWeaponBase(ally), "heavy", attrs.str(), attrs.dex()) * Limbs.attackMultiplier(ally.getInjuries());
            double mitigation = RulesHelper.physicalMitigation(RulesHelper.armorRating(monster.armorBase(), defender.vit(), defender.agi()), ally.getLevel());
            int dealt = Math.max(1, (int) Math.round(attack * (1 - mitigation) * RulesHelper.levelGapDamage(ally.getLevel(), store.levelOf(enemy))));
            int before = enemy.getHp();
            enemy.setHp(Math.max(0, before - dealt));
            res.calc("  Ally %s → %s: hit for %d, HP %s → %s (rolled %d, needed %.0f or less)", ally.getName(), enemy.getLabel(), dealt, Hidden.of(enemy, Hidden.HP_LEVEL, before), Hidden.of(enemy, Hidden.HP_LEVEL, enemy.getHp()), roll, chance);
            exchange.add(ally.getName() + " hits " + enemy.getLabel() + (isCrowd(enemy)
                    ? ", and " + crowdLoss(enemy, countFallen(enemy))
                    : ", hurting it " + severity(dealt, enemy.getMaxHp()) + (enemy.getHp() == 0 ? ", and it falls" : "")));
            if (enemy.getHp() == 0) {
                DtCharacter avatar = game.getAvatar();
                res.outcomes.add("Allies: " + String.join("; ", exchange) + ".");
                exchange.clear();
                res.killedByOther = true;
                defeatEnemy(game, avatar, enemy, res);
                res.killedByOther = false;
            }
        }
        if (!exchange.isEmpty()) res.outcomes.add("Allies: " + String.join("; ", exchange) + ".");
    }

    private double allyHitChance(DtCharacter ally, Attrs attrs, DtEncounterEnemy enemy, Attrs defender) {
        return cappedHit(RulesHelper.hitChance(attrs.agi(), defender.agi()) + RulesHelper.levelGapHit(ally.getLevel(), store.levelOf(enemy)) + Limbs.easierToHit(enemy.getInjuries())
                - Limbs.hitPenalty(ally.getInjuries())
                + SkillTemplates.easierToHit(SkillTemplates.codes(enemy.getStatuses())) - SkillTemplates.hitPenalty(store.statusCodes(ally)));
    }

    private boolean allyUsesSkill(DtGame game, DtCharacter ally, List<DtEncounterEnemy> active, List<String> exchange, Resolution res) {
        DtCharacter avatar = game.getAvatar();
        List<DtCharacter> side = new ArrayList<>(store.fightingAllies(game.getId()));
        side.add(avatar);
        Optional<DtCharacter> hurt = side.stream().filter(p -> p.getHp() * 100 < store.maxHp(p) * OTHERS_HEAL_BELOW_PERCENT)
                .min(java.util.Comparator.comparingDouble(p -> (double) p.getHp() / store.maxHp(p)));
        String who = "c" + ally.getId();
        List<DtPower> ready = readySkills(game, who, store.skillsOf(ally), ally.getInjuries(), store.statusCodes(ally), hurt.isPresent());
        if (ready.isEmpty() || !dice.chance(OTHERS_SKILL_PERCENT)) return false;

        DtPower power = dice.pick(ready);
        PowerDef def = GameDefs.read(power.getDefinition(), PowerDef.class);
        SkillTemplates.Template template = SkillTemplates.find(def.template()).orElseThrow();
        startCooldown(game, who, power, def);

        if (SkillTemplates.HEAL.equals(template.effect())) {
            DtCharacter target = hurt.orElseThrow();
            int before = target.getHp();
            target.setHp(Math.min(store.maxHp(target), before + SkillTemplates.healAmount(def, ally.getLevel(), store.effectiveAttrs(ally).intel())));
            if ("downed".equals(target.getStatus()) && target.getHp() > 0) target.setStatus("alive");
            res.calc("  Ally %s uses %s on %s: HP %s → %s", ally.getName(), power.getName(), target.getName(), Hidden.of(target, Hidden.HP_LEVEL, before), Hidden.of(target, Hidden.HP_LEVEL, target.getHp()));
            exchange.add(ally.getName() + " uses " + power.getName() + " to heal " + (target.getId().equals(avatar.getId()) ? "the avatar" : target.getName()));
            return true;
        }
        if (SkillTemplates.GUARD.equals(template.effect())) {
            SkillTemplates.status(def.status()).ifPresent(status -> store.inflict(game, ally, status));
            res.calc("  Ally %s uses %s", ally.getName(), power.getName());
            exchange.add(ally.getName() + " uses " + power.getName() + " and braces");
            return true;
        }
        List<DtEncounterEnemy> targets = "area".equals(template.target()) ? List.copyOf(active) : List.of(dice.pick(active));
        for (DtEncounterEnemy enemy : targets) {
            allySkillLands(game, ally, enemy, power, def, template, exchange, res);
        }
        return true;
    }

    private void allySkillLands(DtGame game, DtCharacter ally, DtEncounterEnemy enemy, DtPower power, PowerDef def, SkillTemplates.Template template, List<String> exchange, Resolution res) {
        res.engage(enemy, ally);
        MonsterDef monster = store.monsterDef(enemy);
        Attrs attrs = store.effectiveAttrs(ally);
        Attrs defender = monster.attrs();
        double chance = allyHitChance(ally, attrs, enemy, defender);
        int roll = dice.d100();
        if (roll > chance) {
            res.calc("  Ally %s: %s → %s missed (rolled %d, needed %.0f or less)", ally.getName(), power.getName(), enemy.getLabel(), roll, chance);
            exchange.add(ally.getName() + " uses " + power.getName() + " on " + enemy.getLabel() + " and misses");
            return;
        }
        if (SkillTemplates.AFFLICT.equals(template.effect())) {
            res.calc("  Ally %s: %s → %s", ally.getName(), power.getName(), enemy.getLabel());
            exchange.add(ally.getName() + " uses " + power.getName() + " on " + enemy.getLabel());
            afflictEnemy(othersAttackPower(attrs, othersWeaponBase(ally), ally.getInjuries(), ally, def, power, ally.getLevel()), enemy, monster, def, power, res);
            return;
        }
        boolean physical = SkillTemplates.PHYSICAL.equals(template.type());
        List<String> elements = GameStore.elementsOf(power.getElements());
        double damage;
        if (physical) {
            double attack = othersBlow(attrs, othersWeaponBase(ally), ally.getInjuries(), def);
            damage = attack * (1 - RulesHelper.physicalMitigation(RulesHelper.armorRating(monster.armorBase(), defender.vit(), defender.agi()), ally.getLevel()));
        } else {
            double multiplier = elements.stream().mapToDouble(e -> RulesHelper.affinityMultiplier(store.affinity(ally, e))).average().orElse(1.0);
            damage = RulesHelper.spellAttack(SkillTemplates.spellBase(def, ally.getLevel()), attrs.intel(), multiplier) * bestMatchup(elements, monster)
                    * (1 - enemyResistance(elements, monster) / 100.0) * (1 - RulesHelper.spellMitigation(monsterWard(monster, store.levelOf(enemy)), ally.getLevel()));
        }
        int dealt = Math.max(1, (int) Math.round(damage * RulesHelper.levelGapDamage(ally.getLevel(), store.levelOf(enemy)) * SkillTemplates.incomingMultiplier(SkillTemplates.codes(enemy.getStatuses()))));
        int before = enemy.getHp();
        enemy.setHp(Math.max(0, before - dealt));
        res.calc("  Ally %s: %s → %s hit for %d, HP %s → %s (rolled %d, needed %.0f or less)", ally.getName(), power.getName(), enemy.getLabel(), dealt, Hidden.of(enemy, Hidden.HP_LEVEL, before), Hidden.of(enemy, Hidden.HP_LEVEL, enemy.getHp()), roll, chance);
        exchange.add(ally.getName() + " uses " + power.getName() + " on " + enemy.getLabel() + (isCrowd(enemy)
                ? ", and " + crowdLoss(enemy, countFallen(enemy))
                : ", hurting it " + severity(dealt, enemy.getMaxHp()) + (enemy.getHp() == 0 ? ", and it falls" : "")));
        if (enemy.getHp() == 0) {
            res.outcomes.add("Allies: " + String.join("; ", exchange) + ".");
            exchange.clear();
            res.killedByOther = true;
            defeatEnemy(game, game.getAvatar(), enemy, res);
            res.killedByOther = false;
            return;
        }
        afflictEnemy(othersAttackPower(attrs, othersWeaponBase(ally), ally.getInjuries(), ally, def, power, ally.getLevel()), enemy, monster, def, power, res);
    }

    /** What they wear. Someone of this world who fights and carries no armor of record is taken to wear common armor for their level. */
    private double armorBase(DtCharacter c) {
        double total = 0;
        boolean any = false;
        for (DtInventory entry : store.inventory.findByCharacterId(c.getId())) {
            if (entry.getSlot() == null || (entry.getDurability() != null && entry.getDurability() <= 0)) continue;
            double piece = store.itemDef(entry.getItem()).armorBase();
            total += piece;
            any = any || piece > 0;
        }
        if (!any && !Boolean.TRUE.equals(c.getIsPlayer())) return RulesHelper.commonArmorSet(c.getLevel());
        return total;
    }

    /** An ally's or NPC's weapon: the one they hold, or a common one for their level. */
    private double othersWeaponBase(DtCharacter c) {
        return store.equippedIn(c, "weapon").filter(w -> w.getDurability() == null || w.getDurability() > 0)
                .map(w -> (double) store.itemDef(w.getItem()).weaponBase()).filter(b -> b > 0)
                .orElse((double) RulesHelper.commonWeapon(c.getLevel()));
    }

    private void wearWeapon(DtCharacter avatar, Resolution res) {
        store.equippedIn(avatar, "weapon").ifPresent(weapon -> {
            if (weapon.getDurability() == null || weapon.getDurability() <= 0) return;
            int loss = "legendary".equals(weapon.getItem().getRarity()) && dice.d100() <= 50 ? 0 : 1;
            weapon.setDurability(Math.max(0, weapon.getDurability() - loss));
            if (weapon.getDurability() == 0) {
                res.outcomes.add("The avatar's " + weapon.getItem().getName() + " is worn out and stops working until repaired.");
            }
        });
    }

    private void wearArmor(DtCharacter avatar) {
        List<DtInventory> pieces = store.inventory.findByCharacterId(avatar.getId()).stream()
                .filter(e -> List.of("helmet", "body", "arms", "legs").contains(String.valueOf(e.getSlot())))
                .filter(e -> e.getDurability() != null && e.getDurability() > 0)
                .toList();
        if (pieces.isEmpty()) return;
        DtInventory piece = dice.pick(pieces);
        int loss = "legendary".equals(piece.getItem().getRarity()) && dice.d100() <= 50 ? 0 : 1;
        piece.setDurability(Math.max(0, piece.getDurability() - loss));
    }

    /** All HP loss on the avatar goes through here, because 0 HP ends the game unless Undying catches it. */
    public void damageAvatar(DtGame game, DtCharacter avatar, int damage, String source, Resolution res) {
        int before = avatar.getHp();
        int after = Math.max(0, before - damage);
        res.calc("  Damage to you: %d (%s) | HP %d → %d", damage, source, before, after);
        store.logStat(game, game.getTurnNumber() + 1, avatar, "hp", after - before, source);
        avatar.setHp(after);
        if (after > 0) {
            res.lastHitOnAvatar = damage;
            return;
        }

        Optional<DtCharacterPower> undying = store.hasSkill(avatar, StartingSkillCatalog.UNDYING)
                ? findSkillRow(avatar, StartingSkillCatalog.UNDYING) : Optional.empty();
        int level = store.skillLevel(avatar);
        if (undying.isPresent() && undying.get().getUsesToday() < StartingSkillCatalog.undyingUses(level)) {
            undying.get().setUsesToday(undying.get().getUsesToday() + 1);
            avatar.setHp(level >= 5 ? Math.max(1, store.maxHp(avatar) * 30 / 100) : 1);
            if (level >= 3) {
                store.activeStatuses.deleteAll(store.activeStatuses.findByCharacterId(avatar.getId()));
            }
            res.bigMoment = true;
            res.calc("  Undying triggers: HP → %d", avatar.getHp());
            res.outcomes.add("A fatal blow lands, but Undying refuses to let the avatar die; they cling to life.");
            return;
        }
        if (SoulWeaponCatalog.SWORD_AND_SHIELD.equals(avatar.getSoulWeapon()) && weaponLevel(avatar) >= 5
                && store.flag(game.getId(), WEAPON_DAILY_USED).isEmpty()) {
            store.setFlag(game, WEAPON_DAILY_USED, "1");
            avatar.setHp(Math.max(1, store.maxHp(avatar) / 2));
            res.bigMoment = true;
            res.calc("  Soul shield saves you: HP → %d", avatar.getHp());
            res.outcomes.add("A fatal blow lands, but the soul-bound shield flares and throws death back; the avatar stands, half healed.");
            return;
        }
        res.avatarDied = true;
        res.bigMoment = true;
        res.outcomes.add("The avatar's HP reaches 0. The avatar dies. This is the end of their story: narrate it as final.");
    }

    private void defeatEnemy(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, Resolution res) {
        enemy.setActive(false);
        store.setFlag(game, FIGHT_DEATHS, String.valueOf(store.flagInt(game.getId(), FIGHT_DEATHS) + 1));
        markNpcDead(game, enemy);
        DtMonster monster = enemy.getMonster();
        res.defeated.add(monster);
        store.setFlag(game, "tame_candidate", monster.getCode());
        int xp = store.xpOf(enemy) * (isCrowd(enemy) ? Math.min(CROWD_XP_SOLDIERS, enemy.getStartHeadcount()) : 1);
        addXp(game, avatar, xp, "defeated " + enemy.getLabel(), res);
        res.calc("  %s defeated: +%d XP", enemy.getLabel(), xp);
        if (!res.killedByOther) {
            res.avatarKilled = true;
            res.avatarKilledInStoppedTime = res.avatarKilledInStoppedTime || res.frozen;
        }
        if (res.frozen) res.frozenDead.add(enemy.getLabel());
        else res.outcomes.add(enemy.getLabel() + " is dead.");
        if (isPersonMonster(monster)) sawAKilling(game, avatar, enemy, res);
        res.fightReport.add(new FightEntryDto(enemy.getLabel(), "dead", GameContextBuilder.healthWord(0, enemy.getMaxHp())));
        // The corpse belongs to no one until someone claims it. A crowd's dead are a battlefield, not hundreds of corpses to sell.
        if (!isCrowd(enemy) && !isPersonMonster(monster)) enemy.setCorpseLocation(avatar.getLocation());
        applyDevour(game, avatar, monster, res);
    }

    private void applyDevour(DtGame game, DtCharacter avatar, DtMonster monster, Resolution res) {
        if (!store.hasSkill(avatar, StartingSkillCatalog.DEVOUR)) return;
        int level = store.skillLevel(avatar);
        String key = "devour:" + monster.getCode();
        int gained = store.flagInt(game.getId(), key);
        if (gained < 5 && dice.chance(StartingSkillCatalog.devourStatChance(level))) {
            MonsterDef def = GameDefs.read(monster.getDefinition(), MonsterDef.class);
            String stat = highestStat(def.attrs());
            addStat(avatar, stat, 1);
            store.setFlag(game, key, String.valueOf(gained + 1));
            store.logStat(game, game.getTurnNumber() + 1, avatar, stat.toLowerCase(), 1, "Devour: " + monster.getName());
            res.calc("  Devour: +1 %s", stat);
            res.outcomes.add("Devour awakens: the avatar absorbs the " + monster.getName() + "'s power and gains +1 " + stat + ".");
        }
    }

    private static String highestStat(Attrs a) {
        int max = Math.max(a.str(), Math.max(a.dex(), Math.max(a.vit(), Math.max(a.intel(), Math.max(a.agi(), a.luk())))));
        if (a.str() == max) return "STR";
        if (a.dex() == max) return "DEX";
        if (a.vit() == max) return "VIT";
        if (a.intel() == max) return "INT";
        if (a.agi() == max) return "AGI";
        return "LUK";
    }

    public void addStat(DtCharacter c, String stat, int amount) {
        switch (stat.toUpperCase()) {
            case "STR" -> c.setStrStat(c.getStrStat() + amount);
            case "DEX" -> c.setDexStat(c.getDexStat() + amount);
            case "VIT" -> c.setVitStat(c.getVitStat() + amount);
            case "INT" -> c.setIntStat(c.getIntStat() + amount);
            case "AGI" -> c.setAgiStat(c.getAgiStat() + amount);
            case "LUK" -> c.setLukStat(c.getLukStat() + amount);
            default -> {
            }
        }
    }

    /** Doc 08: +3 points and a full restore per level; past the cap, XP keeps paying points every 10 levels' worth. */
    public void addXp(DtGame game, DtCharacter avatar, int amount, String reason, Resolution res) {
        if (amount <= 0) return;
        if (res.frozen) {
            res.xpAfterFreeze.add(new Object[]{amount, reason});
            return;
        }
        avatar.setXp(avatar.getXp() + amount);
        store.logStat(game, game.getTurnNumber() + 1, avatar, "xp", amount, reason);
        while (true) {
            int level = avatar.getLevel();
            int needed = level >= RulesHelper.MAX_LEVEL ? RulesHelper.xpToNext(RulesHelper.MAX_LEVEL) * 10 : RulesHelper.xpToNext(level);
            if (avatar.getXp() < needed) break;
            avatar.setXp(avatar.getXp() - needed);
            avatar.setUnspentPoints(avatar.getUnspentPoints() + 3);
            if (level < RulesHelper.MAX_LEVEL) {
                avatar.setLevel(level + 1);
                store.logStat(game, game.getTurnNumber() + 1, avatar, "level", 1, "Reached level " + avatar.getLevel());
                avatar.setHp(store.maxHp(avatar));
                avatar.setMp(store.maxMp(avatar));
                avatar.setStamina(store.maxStamina(avatar));
                res.outcomes.add("The avatar grows stronger: their wounds and tiredness are gone. Show this in a sentence, as a feeling in their body, and never mention a level.");
                res.calc("Level up → %d (+3 attribute points, HP/MP/Stamina restored)", avatar.getLevel());
                if (avatar.getSoulWeapon() != null && weaponLevel(avatar) > SoulWeaponCatalog.level(level)) {
                    res.bigMoment = true;
                    res.calc("Soul weapon reaches level %d", weaponLevel(avatar));
                    res.outcomes.add("The soul-bound weapon answers the avatar's growth and awakens to level " + weaponLevel(avatar) + ", gaining new power.");
                    grantWeaponSpells(game, avatar);
                }
            } else {
                res.calc("Past the level cap: +3 attribute points");
            }
        }
    }

    /**
     * Every enemy able to fight gets its turn, once all the avatar's steps are done, and the situation decides what it does. One struck in
     * stopped time is still reeling, one stunned or frozen can't act, and one badly hurt may hang back. Otherwise it may use a skill, then it
     * goes for someone fighting it, this turn or last; if nobody is, anyone on the avatar's side. A crowd makes its own attacks.
     */
    private void enemiesAct(DtGame game, DtCharacter avatar, Resolution res) {
        if (!res.inCombat || res.avatarDied || res.frozen) return;
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId()).stream().filter(e -> !isCrowd(e)).toList();
        if (active.isEmpty()) return;
        res.calc("Enemies act");
        for (DtEncounterEnemy enemy : active) {
            if (res.avatarDied) break;
            if (!Boolean.TRUE.equals(enemy.getActive()) || enemy.getHp() <= 0) continue;
            MonsterDef monster = store.monsterDef(enemy);
            if (res.frozenStruck.contains(enemy.getId())) {
                res.calc("  %s is reeling from wounds it never saw coming", enemy.getLabel());
                res.outcomes.add(enemy.getLabel() + " is reeling from wounds that appeared from nowhere, and can't act this moment.");
                continue;
            }
            if (store.flag(game.getId(), STUNNED + enemy.getId()).isPresent()) {
                store.clearFlag(game, STUNNED + enemy.getId());
                res.calc("  %s can't attack: it lost this attack", enemy.getLabel());
                res.outcomes.add(enemy.getLabel() + " is still reeling and can't attack.");
                continue;
            }
            boolean neverBreaks = EnemyTemplates.find(enemy.getTemplateCode()).map(tpl -> EnemyTemplates.NEVER.equals(tpl.breaksWhen())).orElse(true);
            if (!neverBreaks && enemy.getHp() * 4 < enemy.getMaxHp() && dice.chance(HANGS_BACK_PERCENT)) {
                res.calc("  %s hangs back, badly hurt", enemy.getLabel());
                res.outcomes.add(enemy.getLabel() + " is badly hurt and hangs back this moment instead of attacking.");
                continue;
            }
            if (enemyLosesActionOrUsesSkill(game, avatar, enemy, monster, res)) continue;
            DtCharacter target = enemyTarget(game, avatar, enemy, res);
            if (target.getId().equals(avatar.getId())) enemyHitsAvatar(game, avatar, enemy, monster, res);
            else strikeAlly(game, avatar, target, enemy, monster, res);
        }
        // Who fought whom this turn is remembered for the next one.
        for (DtEncounterEnemy enemy : active) {
            Set<Long> fighters = res.engagedBy.get(enemy.getId());
            if (fighters == null || fighters.isEmpty()) store.clearFlag(game, ENGAGED_BY + enemy.getId());
            else store.setFlag(game, ENGAGED_BY + enemy.getId(), String.join(",", fighters.stream().map(String::valueOf).toList()));
        }
        if (store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) closeFightIfOver(game, avatar, res);
    }

    private DtCharacter enemyTarget(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, Resolution res) {
        List<DtCharacter> allies = store.fightingAllies(game.getId()).stream().filter(a -> !"downed".equals(a.getStatus())).toList();
        Set<Long> ids = new HashSet<>(res.engagedBy.getOrDefault(enemy.getId(), Set.of()));
        GameStore.csv(store.flag(game.getId(), ENGAGED_BY + enemy.getId()).orElse("")).forEach(id -> ids.add(Long.parseLong(id.trim())));
        List<DtCharacter> fighting = new ArrayList<>();
        if (ids.contains(avatar.getId())) fighting.add(avatar);
        allies.stream().filter(a -> ids.contains(a.getId())).forEach(fighting::add);
        if (fighting.isEmpty()) {
            fighting.add(avatar);
            fighting.addAll(allies);
        }
        return dice.pick(fighting);
    }

    private String describeEnemies(DtGame game) {
        List<String> names = store.enemies.findByGameIdAndActiveTrue(game.getId()).stream().map(DtEncounterEnemy::getLabel).toList();
        return String.join(", ", names);
    }

    private static String severity(int damage, int maxHp) {
        double ratio = (double) damage / Math.max(1, maxHp);
        if (ratio < 0.1) return "only lightly";
        if (ratio < 0.3) return "solidly";
        if (ratio < 0.6) return "badly";
        return "devastatingly";
    }

    // ----- Powers -----

    private void resolvePower(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        DtCharacterPower row = store.findKnownPower(avatar, action.powerName()).orElseThrow();
        DtPower power = row.getPower();
        PowerDef def = def(row);
        String code = power.getCode();

        if (StartingSkillCatalog.TIME_STOP.equals(code)) {
            useTimeStop(game, avatar, row, action, res);
            return;
        }
        if (StartingSkillCatalog.APPRAISAL_EYE.equals(code)) {
            res.outcomes.add("Nothing comes of it: Appraisal Eye isn't something the avatar does in the story.");
            return;
        }
        if (def.startingSkill()) {
            res.outcomes.add(power.getName() + " works on its own; the avatar needs no deliberate effort to use it.");
            return;
        }

        payPower(game, avatar, row, res);
        if (def.healAmount() > 0) {
            int amount = SkillTemplates.healAmount(def, avatar.getLevel(), store.effectiveAttrs(avatar).intel());
            Optional<DtCharacter> ally = store.findNpc(game.getId(), action.targetName());
            DtCharacter target = ally.orElse(avatar);
            int before = target.getHp();
            target.setHp(Math.min(store.maxHp(target), before + amount));
            if ("downed".equals(target.getStatus()) && target.getHp() > 0) target.setStatus("alive");
            res.calc("%s heals %s: HP %s → %s", power.getName(), target.getName(), Hidden.of(target, Hidden.HP_LEVEL, before), Hidden.of(target, Hidden.HP_LEVEL, target.getHp()));
            res.outcomes.add(power.getName() + " heals " + target.getName() + ".");
            return;
        }
        if (SkillTemplates.GUARD.equals(def.status())) {
            DtCharacter target = store.findNpc(game.getId(), action.targetName()).orElse(avatar);
            SkillTemplates.status(def.status()).ifPresent(status -> store.inflict(game, target, status));
            res.calc("%s guards %s", power.getName(), target.getName());
            res.outcomes.add(power.getName() + " guards " + target.getName() + ", halving the damage they take for 2 turns.");
            return;
        }
        List<DtEncounterEnemy> inFight = store.enemies.findByGameIdAndActiveTrue(game.getId());
        if (SkillTemplates.find(def.template()).filter(t -> SkillTemplates.AFFLICT.equals(t.effect())).isPresent() && !inFight.isEmpty()) {
            DtEncounterEnemy enemy = chooseTarget(inFight, action.targetName());
            MonsterDef monster = store.monsterDef(enemy);
            Outcome outcome = rollAction(game, avatar, power.getName() + " → " + enemy.getLabel(), RulesHelper.hitChance(store.effectiveAttrs(avatar).agi(), monster.attrs().agi()) + RulesHelper.levelGapHit(avatar.getLevel(), store.levelOf(enemy)), res);
            res.outcomes.add(power.getName() + " against " + enemy.getLabel() + ": " + outcome.label() + ".");
            if (outcome.isSuccess()) afflictEnemy(avatarAttackPower(avatar, row), enemy, monster, def, power, res);
            return;
        }
        if (def.basePower() > 0 && !inFight.isEmpty()) {
            resolveAttack(game, avatar, action, row, res);
            return;
        }
        res.playerAttacked = res.playerAttacked || def.basePower() > 0;
        Outcome outcome = rollAction(game, avatar, power.getName(), RulesHelper.nonCombatChance(action.difficulty(), relevant(avatar, action, def)), res);
        res.outcomes.add(power.getName() + ": " + outcome.label() + ".");
    }

    private int relevant(DtCharacter avatar, IntentAction action, PowerDef def) {
        Attrs attrs = store.effectiveAttrs(avatar);
        return attrs.get(blankTo(action.relevantStat(), blankTo(def.scalingStat(), "INT")));
    }

    private void payPower(DtGame game, DtCharacter avatar, DtCharacterPower row, Resolution res) {
        PowerDef def = def(row);
        int mpCost = currentMpCost(avatar, row.getPower(), def);
        if (mpCost > 0) {
            res.calc("%s costs %d MP: MP %d → %d", row.getPower().getName(), mpCost, avatar.getMp(), avatar.getMp() - mpCost);
            spend(game, avatar, "mp", mpCost, "Used " + row.getPower().getName());
        }
        if (def.staminaCost() > 0) {
            spend(game, avatar, "stamina", def.staminaCost(), "Used " + row.getPower().getName());
        }
        if (def.cooldownTurns() > 0) {
            // One extra because cooldowns tick at the end of this same turn.
            row.setCooldownLeft(def.cooldownTurns() + 1);
        }
    }

    private boolean canPayAgain(DtCharacter avatar, DtCharacterPower row) {
        PowerDef def = def(row);
        return avatar.getMp() >= currentMpCost(avatar, row.getPower(), def) && avatar.getStamina() >= def.staminaCost() && def.cooldownTurns() == 0;
    }

    private void spend(DtGame game, DtCharacter avatar, String resource, int amount, String reason) {
        if ("mp".equals(resource)) avatar.setMp(Math.max(0, avatar.getMp() - amount));
        else avatar.setStamina(Math.max(0, avatar.getStamina() - amount));
        store.logStat(game, game.getTurnNumber() + 1, avatar, resource, -amount, reason);
    }

    private void useTimeStop(DtGame game, DtCharacter avatar, DtCharacterPower row, IntentAction action, Resolution res) {
        int level = store.skillLevel(avatar);
        payPower(game, avatar, row, res);
        boolean boss = store.enemies.findByGameIdAndActiveTrue(game.getId()).stream().anyMatch(e -> "boss".equals(e.getMonster().getRankCode()));
        res.timeStopBlowMp = StartingSkillCatalog.timeStopBlowMp(level) * (boss ? 2 : 1);
        res.timeStopReserve = Math.max(0, action.quantity());
        res.frozen = true;
        res.bigMoment = true;
        res.calc("  Level %d: each blow costs %d MP%s", level, res.timeStopBlowMp, boss ? " (twice as much against a boss)" : "");
        store.setFlag(game, FIGHT_SAW_IMPOSSIBLE, "1");
        res.outcomes.add("Time Stop: the world freezes for everyone but the avatar, until the line that says time starts again. Every blow listed before that line happens in the frozen moment and can't fail: show each one, and nobody else moves. A frozen body doesn't react to anything: a blow leaves a cut, but no blood flows, nobody flinches, staggers or falls, and whatever they hold stays where it is, even if the blow is fatal. All of that happens only when time starts again. The avatar can walk around, and does nothing else to anyone unless it's listed. "
                + "No one else experiences it or knows that time stopped: when it ends, the avatar is simply somewhere else, with whatever they did already done. "
                + "Show that through what the witnesses do and say, never by explaining what it looks like to them. They talk about the avatar having moved, the way anyone would when startled, in everyday words, such as: How did that stranger get over there? I was looking right at them.");
        boolean freeFirstBlow = SoulWeaponCatalog.KATANA.equals(avatar.getSoulWeapon()) && store.flag(game.getId(), FIRST_STRIKE_USED).isEmpty();
        int blows = blowsLeft(avatar, res) + (freeFirstBlow ? 1 : 0);
        if (res.timeStopBlowMp > 0 && blows <= BLOWS_WORTH_COUNTING) {
            res.outcomes.add("Countdown: holding time still drains the avatar from the first moment, and they can feel it. Before the first blow, say it in one short sentence in the third person, as the narrator, such as: " + avatar.getName() + " knows "
                    + ("female".equals(avatar.getSex()) ? "she" : "male".equals(avatar.getSex()) ? "he" : "they") + " can hold time still for " + (blows == 1 ? "only one blow." : blows + " blows."));
        }
        List<String> witnessed = new ArrayList<>();
        for (DtCharacter npc : store.characters.findByGameIdAndIsPlayerFalse(game.getId())) {
            if (!"alive".equals(npc.getStatus()) || "tamed monster".equals(npc.getOccupation())) continue;
            if (!Boolean.TRUE.equals(npc.getInScene()) && !store.fightingAllies(game.getId()).contains(npc)) continue;
            int times = store.flagInt(game.getId(), SAW_TIME_STOP + npc.getId()) + 1;
            store.setFlag(game, SAW_TIME_STOP + npc.getId(), String.valueOf(times));
            witnessed.add(npc.getName() + " " + times + (times == 1 ? " time" : " times"));
        }
        if (!witnessed.isEmpty()) {
            res.outcomes.add("How many times each witness has now seen the avatar vanish like this: " + String.join(", ", witnessed) + ".");
        }
    }

    // ----- Other actions -----

    private void resolveFlee(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(game.getId());
        String method = lower(action.fleeMethod());
        if (method.equals("spell")) {
            store.findKnownPower(avatar, action.powerName()).ifPresent(row -> payPower(game, avatar, row, res));
        } else if (method.equals("item")) {
            store.findInInventory(avatar, action.itemName()).ifPresent(entry -> consume(entry));
        } else {
            spend(game, avatar, "stamina", FLEE_STAMINA, "flee");
        }
        if (active.isEmpty()) {
            res.outcomes.add("The avatar gets away without anyone stopping them.");
            return;
        }
        int strongest = active.stream().filter(e -> Limbs.canRun(e.getInjuries())).mapToInt(e -> store.monsterDef(e).agi()).max().orElse(0);
        double chance = RulesHelper.fleeChance(method, store.effectiveAttrs(avatar).agi(), strongest, active.size());
        Outcome outcome = rollAction(game, avatar, "Flee", chance, res);
        if (outcome.isSuccess()) {
            res.fled = true;
            active.forEach(e -> {
                e.setActive(false);
                e.setMoraleState(LEFT_BEHIND);
            });
            store.setFlag(game, LEFT_BEHIND_AT_TURN, String.valueOf(game.getTurnNumber() + 1));
            store.setFlag(game, ALLIES_LEFT_BEHIND, String.join(",", store.fightingAllies(game.getId()).stream()
                    .filter(c -> !Boolean.TRUE.equals(c.getIsCompanion()) && !Boolean.TRUE.equals(c.getIsTraveling())).map(c -> String.valueOf(c.getId())).toList()));
            // Only people traveling with the avatar come along.
            store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream().filter(c -> !Boolean.TRUE.equals(c.getIsCompanion()) && !Boolean.TRUE.equals(c.getIsTraveling()))
                    .forEach(c -> {
                        c.setSceneAlly(false);
                        c.setInScene(false);
                    });
            res.outcomes.add("The avatar escapes the fight (" + outcome.label() + ") and gets away from that place. The enemies, and anyone who isn't traveling with the avatar, stay behind there. Don't bring them along: from now on they can be heard at most, until the avatar goes back or they come after them.");
            return;
        }
        res.fled = true;
        res.outcomes.add("The escape fails: " + outcome.label() + ".");
        if (outcome != Outcome.MINOR_FAILURE) {
            DtEncounterEnemy enemy = dice.pick(active);
            enemyStrikesBack(game, avatar, enemy, store.monsterDef(enemy), res);
        }
        if (outcome == Outcome.MAJOR_FAILURE) {
            res.outcomes.add("Complication: the avatar is cornered or knocked down.");
        }
    }

    private void resolveCheck(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        int stat = store.effectiveAttrs(avatar).get(blankTo(action.relevantStat(), "LUK"));
        double chance = RulesHelper.nonCombatChance(action.difficulty(), stat);
        String label = blankTo(action.targetName(), "Attempt");
        Outcome outcome = rollAction(game, avatar, label + " (" + blankTo(action.difficulty(), "normal") + ", " + blankTo(action.relevantStat(), "LUK") + ")", chance, res);
        res.outcomes.add("The attempt" + (label.equals("Attempt") ? "" : " involving " + label) + ": " + outcome.label() + ".");
    }

    private void resolvePersuade(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        double chance = RulesHelper.difficultyBase(action.difficulty());
        Optional<DtCharacter> npc = store.findNpc(game.getId(), action.targetName());
        int friendship = 0;
        if (npc.isPresent()) {
            Optional<DtRelationship> rel = store.relationships.findByGameIdAndNpcId(game.getId(), npc.get().getId());
            if (rel.isPresent()) {
                friendship = RulesHelper.persuasionFriendshipModifier(rel.get().getFriendship());
            }
        }
        int fame = game.getFame() / 10;
        int argument = RulesHelper.argumentModifier(action.argumentQuality());
        String goal = lower(action.restType());
        Optional<DtEncounterEnemy> enemy = List.of("surrender", "leave", "join").contains(goal) ? enemyNamed(game, action.targetName()) : Optional.empty();
        int situation = enemy.map(this::persuasionSituation).orElse(0);
        chance = RulesHelper.clamp(chance + friendship + fame + argument + situation, 5.0, 95.0);
        res.calc("Persuasion: difficulty %s, friendship %+d, fame %+d, argument %+d, situation %+d", blankTo(action.difficulty(), "normal"), friendship, fame, argument, situation);
        Outcome outcome = rollAction(game, avatar, "Persuade " + blankTo(action.targetName(), "them"), chance, res);
        res.outcomes.add("Persuading " + blankTo(action.targetName(), "them") + ": " + outcome.label() + ".");
        if (outcome.isSuccess() && enemy.isPresent()) enemyPersuaded(game, avatar, enemy.get(), goal, res);
    }

    private Optional<DtEncounterEnemy> enemyNamed(DtGame game, String target) {
        if (target == null || target.isBlank()) return Optional.empty();
        return store.enemies.findByGameIdAndActiveTrue(game.getId()).stream().filter(e -> namesEnemy(e.getLabel(), target)).findFirst();
    }

    /** It's easier to talk someone down once they're hurt and the fight is going badly, and the mindless can't be talked to at all. */
    private int persuasionSituation(DtEncounterEnemy enemy) {
        MonsterDef def = store.monsterDef(enemy);
        if (EnemyTemplates.MINDLESS.equals(EnemyTemplates.normalizeKind(def.kind(), def.intelligent()))) return -100;
        if ("boss".equals(enemy.getMonster().getRankCode())) return -30;
        double health = (double) enemy.getHp() / Math.max(1, enemy.getMaxHp());
        return (health > 0.75 ? -20 : health > 0.4 ? 0 : health > 0.15 ? 15 : 30) + (Limbs.any(enemy.getInjuries()) ? MAIMED_EASIER_TO_PERSUADE : 0);
    }

    private void enemyPersuaded(DtGame game, DtCharacter avatar, DtEncounterEnemy enemy, String goal, Resolution res) {
        if (isCrowd(enemy)) {
            routCrowd(game, avatar, enemy, "the avatar talked them out of it", res);
        } else if ("join".equals(goal) && partyHasRoom(game)) {
            enemy.setActive(false);
            enemy.setMoraleState(JOINED);
            store.setFlag(game, FIGHT_BROKEN, String.valueOf(store.flagInt(game.getId(), FIGHT_BROKEN) + 1));
            int xp = store.xpOf(enemy) / 2;
            addXp(game, avatar, xp, "won over " + enemy.getLabel(), res);
            res.calc("  %s joins the avatar: +%d XP", enemy.getLabel(), xp);
            DtCharacter comrade = enemy.getNpc() != null ? enemy.getNpc() : createComrade(game, avatar, enemy.getMonster(), enemy.getLabel());
            comrade.setIsTraveling(true);
            comrade.setInScene(true);
            comrade.setHp(Math.max(1, enemy.getHp() * store.maxHp(comrade) / Math.max(1, enemy.getMaxHp())));
            res.fightReport.add(new FightEntryDto(enemy.getLabel(), JOINED, GameContextBuilder.condition(enemy)));
            res.outcomes.add(enemy.getLabel() + " stops fighting and joins the avatar, and travels with them from now on. They say out loud that they're coming with the avatar, and they don't change their mind about it later. They're wary and hurt, and they don't turn into a friend at once.");
        } else {
            boolean surrenders = !"leave".equals(goal);
            breakEnemy(game, avatar, enemy, surrenders ? EnemyTemplates.SURRENDER : EnemyTemplates.FLEE, "because the avatar talked them out of it", res);
        }
    }

    private boolean partyHasRoom(DtGame game) {
        return store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                .filter(c -> (Boolean.TRUE.equals(c.getIsCompanion()) || Boolean.TRUE.equals(c.getIsTraveling())) && !"tamed monster".equals(c.getOccupation())).count() < WorldRegistrar.MAX_PARTY;
    }

    /**
     * A creature or stranger who travels with the avatar is a person in the game, not an item, whatever they are. They have stats, fight
     * alongside the avatar and can die. They aren't a candidate for romance, because nothing about them says they're an adult human.
     */
    public DtCharacter createComrade(DtGame game, DtCharacter avatar, DtMonster monster, String name) {
        MonsterDef def = GameDefs.read(monster.getDefinition(), MonsterDef.class);
        DtCharacter comrade = new DtCharacter();
        comrade.setGame(game);
        comrade.setIsPlayer(false);
        comrade.setName(name);
        comrade.setSex("unknown");
        comrade.setBloodRelatedToAvatar(false);
        comrade.setStatus("alive");
        comrade.setIsCompanion(false);
        comrade.setIsTraveling(true);
        comrade.setSceneAlly(false);
        comrade.setInScene(true);
        comrade.setOccupation(monster.getName());
        comrade.setPersonality(blankTo(def.behavior(), "wary"));
        comrade.setLocation(avatar.getLocation());
        comrade.setLevel(monster.getLevel());
        comrade.setXp(0);
        comrade.setStrStat(def.str());
        comrade.setDexStat(def.dex());
        comrade.setVitStat(def.vit());
        comrade.setIntStat(def.intel());
        comrade.setAgiStat(def.agi());
        comrade.setLukStat(def.luk());
        comrade.setUnspentPoints(0);
        comrade.setHp(RulesHelper.maxHp(def.str(), def.vit()));
        comrade.setMp(RulesHelper.maxMp(def.intel()));
        comrade.setStamina(RulesHelper.maxStamina(monster.getLevel()));
        comrade.setMoneyCp(0L);
        comrade.setCardTier(WorldRegistrar.TIER_RECURRING);
        comrade.setCardWritten(false);
        store.characters.save(comrade);
        DtRelationship rel = new DtRelationship();
        rel.setGame(game);
        rel.setNpc(comrade);
        rel.setFriendship(STARTING_COMRADE_FRIENDSHIP);
        rel.setRomanceStatus("none");
        store.relationships.save(rel);
        return comrade;
    }

    private void resolveUseItem(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        DtInventory entry = store.findInInventory(avatar, action.itemName()).orElseThrow();
        ItemDef def = store.itemDef(entry.getItem());
        String name = entry.getItem().getName();
        boolean restores = def.fullRestore() || def.hpRestore() > 0 || def.mpRestore() > 0;
        if (restores) {
            Optional<DtCharacter> other = store.findNpc(game.getId(), action.targetName());
            DtCharacter target = other.orElse(avatar);
            int hp = target.getHp();
            int mp = target.getMp();
            target.setHp(def.fullRestore() ? store.maxHp(target) : Math.min(store.maxHp(target), hp + def.hpRestore()));
            target.setMp(def.fullRestore() ? store.maxMp(target) : Math.min(store.maxMp(target), mp + def.mpRestore()));
            if ("downed".equals(target.getStatus()) && target.getHp() > 0) target.setStatus("alive");
            res.calc("%s on %s: HP %s → %s, MP %s → %s", name, target.getName(), Hidden.of(target, Hidden.HP_LEVEL, hp), Hidden.of(target, Hidden.HP_LEVEL, target.getHp()), Hidden.of(target, Hidden.HP_LEVEL, mp), Hidden.of(target, Hidden.HP_LEVEL, target.getMp()));
            res.outcomes.add(target.getName() + " uses " + name + " and recovers.");
        } else {
            res.outcomes.add("The avatar uses " + name + ".");
        }
        if ("potion".equals(entry.getItem().getType()) || restores) {
            consume(entry);
        }
    }

    private void consume(DtInventory entry) {
        entry.setQuantity(entry.getQuantity() - 1);
        if (entry.getQuantity() <= 0) {
            store.inventory.delete(entry);
        }
    }

    private void resolveEquip(DtCharacter avatar, IntentAction action, Resolution res) {
        DtInventory entry = store.findInInventory(avatar, action.itemName()).orElseThrow();
        ItemDef def = store.itemDef(entry.getItem());
        String slot = normalizeSlot(def.equipSlot(), entry.getItem().getType());
        if (slot == null) {
            res.outcomes.add(entry.getItem().getName() + " can't be equipped.");
            return;
        }
        if ("accessory".equals(slot)) {
            slot = store.equippedIn(avatar, "accessory_1").isEmpty() ? "accessory_1" : "accessory_2";
        }
        store.equippedIn(avatar, slot).ifPresent(old -> old.setSlot(null));
        if (def.twoHanded()) {
            store.equippedIn(avatar, "secondary").ifPresent(old -> old.setSlot(null));
        }
        entry.setSlot(slot);
        // Equipment can raise maximums, and can lower them when swapped out.
        avatar.setHp(Math.min(avatar.getHp(), store.maxHp(avatar)));
        avatar.setMp(Math.min(avatar.getMp(), store.maxMp(avatar)));
        res.outcomes.add("The avatar equips " + entry.getItem().getName() + ".");
    }

    private void resolveUnequip(DtCharacter avatar, IntentAction action, Resolution res) {
        DtInventory entry = store.findInInventory(avatar, action.itemName()).orElseThrow();
        entry.setSlot(null);
        avatar.setHp(Math.min(avatar.getHp(), store.maxHp(avatar)));
        avatar.setMp(Math.min(avatar.getMp(), store.maxMp(avatar)));
        res.outcomes.add("The avatar takes off " + entry.getItem().getName() + ".");
    }

    private static String normalizeSlot(String slot, String itemType) {
        String s = slot == null ? "" : slot.toLowerCase();
        if (List.of("weapon", "secondary", "helmet", "body", "arms", "legs", "accessory").contains(s)) return s;
        if ("weapon".equals(itemType)) return "weapon";
        if ("armor".equals(itemType)) return "body";
        if ("artifact".equals(itemType)) return "accessory";
        return null;
    }

    /** Food comes from what's carried, or from what's served: paid for, or given. Anything else is nothing to eat. */
    private String eatProblem(DtCharacter avatar, IntentAction action) {
        Optional<DtInventory> carried = store.findInInventory(avatar, action.itemName());
        if (carried.isPresent()) {
            DtItem item = carried.get().getItem();
            return "food".equals(item.getType()) || RulesHelper.looksLikeFood(item.getName()) ? null : "You can't eat " + item.getName() + ".";
        }
        return action.recipientPresent() ? null : "You can't eat " + blankTo(action.itemName(), "that") + " — you don't have any food.";
    }

    private void resolveEat(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        Optional<DtInventory> carried = store.findInInventory(avatar, action.itemName());
        String name = carried.map(e -> e.getItem().getName()).orElse(blankTo(action.itemName(), "a meal"));
        // A carried food has its own size. A served one is judged from the scene.
        int fromItem = carried.map(e -> store.itemDef(e.getItem()).foodHours()).orElse(0);
        String tier = blankTo(action.restType(), "meal");
        int hours = fromItem > 0 ? fromItem : RulesHelper.foodHours(tier);
        feed(game, avatar, hours);
        carried.ifPresent(e -> removeFromInventory(avatar, e, 1));
        res.calc("Ate %s: full for %d more hours", name, hours);
        if ("feast".equalsIgnoreCase(tier) && fromItem == 0) {
            int max = store.maxStamina(avatar);
            avatar.setStamina(Math.min(max, avatar.getStamina() + max / 4));
            res.calc("A feast restores Stamina");
        }
        res.outcomes.add("The avatar eats " + name + " and is no longer hungry for now.");
    }

    /** Being full stacks, up to a limit, so the avatar can eat ahead of a long trip. */
    private void feed(DtGame game, DtCharacter avatar, int hours) {
        long now = GameStore.nowMinute(game);
        long from = Math.max(now, avatar.getFedUntilMinute() == null ? now : avatar.getFedUntilMinute());
        avatar.setFedUntilMinute(Math.min(from + hours * 60L, now + RulesHelper.MAX_FED_HOURS * 60L));
        store.clearFlag(game, STARVING_DAYS_PAID);
    }

    /** Applied before the scene is written, so the narrator knows. Returns true if the avatar passes out and can't act this turn. */
    private boolean applyNeeds(DtGame game, DtCharacter avatar, Resolution res) {
        long now = GameStore.nowMinute(game);
        if (avatar.getAwakeSinceMinute() == null) avatar.setAwakeSinceMinute(now);
        if (avatar.getFedUntilMinute() == null) avatar.setFedUntilMinute(now + RulesHelper.START_FED_HOURS * 60L);
        RulesHelper.Needs needs = store.needsOf(avatar);

        if (needs.starving()) {
            int days = (needs.hoursHungry() - 48) / 24 + 1;
            int paid = store.flagInt(game.getId(), STARVING_DAYS_PAID);
            if (days > paid) {
                store.setFlag(game, STARVING_DAYS_PAID, String.valueOf(days));
                int damage = Math.max(1, store.maxHp(avatar) * (days - paid) * 5 / 100);
                res.outcomes.add("The avatar is starving, and it's wearing away at their body.");
                damageAvatar(game, avatar, damage, "Starving", res);
                if (res.avatarDied) return true;
            }
        }
        if (needs.collapsing() && store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            res.outcomes.add("The avatar has gone three days without sleep. Whatever the player tried simply doesn't happen: they collapse where they stand and sleep, exposed, until they wake.");
            res.calc("Awake for %d hours: you collapse", needs.hoursAwake());
            resolveRest(game, avatar, new IntentAction("rest", "", "", "", false, false, "", "", "", 0, "", false, "", "full", "dangerous", false, false, 0), res);
            return true;
        }
        if (!"Fine".equals(needs.hunger())) res.outcomes.add("The avatar is " + needs.hunger().toLowerCase() + ", and it shows in how they feel and move.");
        if (!"Fine".equals(needs.tiredness())) res.outcomes.add("The avatar is " + needs.tiredness().toLowerCase() + " from going without sleep, and it shows in how they feel and move.");
        return false;
    }

    /** During a long skip, the avatar eats what they carry when they get hungry. */
    public void eatCarriedFoodDuringSkip(DtGame game, DtCharacter avatar, Resolution res) {
        long now = GameStore.nowMinute(game);
        for (DtInventory entry : List.copyOf(store.inventory.findByCharacterId(avatar.getId()))) {
            if (!"food".equals(entry.getItem().getType()) || entry.getStoredAt() != null) continue;
            int hours = store.itemDef(entry.getItem()).foodHours();
            hours = hours > 0 ? hours : RulesHelper.foodHours("light");
            while (entry.getQuantity() > 0 && avatar.getFedUntilMinute() != null && avatar.getFedUntilMinute() <= now) {
                avatar.setFedUntilMinute(avatar.getFedUntilMinute() + hours * 60L);
                res.calc("During the skip you ate %s", entry.getItem().getName());
                removeFromInventory(avatar, entry, 1);
                store.clearFlag(game, STARVING_DAYS_PAID);
                if (entry.getQuantity() <= 0) break;
            }
        }
    }

    /** Joining the Adventurers' Guild: the fee goes, and they start at rank F however strong they are. */
    private void resolveRegister(DtGame game, DtCharacter avatar, Resolution res) {
        if (game.getGuildRank() != null) return;
        long before = avatar.getMoneyCp();
        avatar.setMoneyCp(before - Guild.FEE_CP);
        store.logStat(game, game.getTurnNumber() + 1, avatar, "money_cp", -Guild.FEE_CP, "Adventurers' Guild registration");
        game.setGuildRank(Guild.FIRST_RANK);
        res.calc("Registered with the Adventurers' Guild for %s: money %s → %s. Guild rank %s", formatMoney(Guild.FEE_CP), formatMoney(before),
                formatMoney(avatar.getMoneyCp()), Guild.FIRST_RANK);
        res.outcomes.add("The Adventurers' Guild registers the avatar for a fee of exactly " + formatMoney(Guild.FEE_CP) + ". They start at rank "
                + Guild.FIRST_RANK + ", like every newcomer, however strong they are, and may now take Guild jobs up to rank E. Show them being given proof of it, such as a card or a mark in the ledger. "
                + Guild.nextStep(Guild.FIRST_RANK) + moneyLeft(avatar));
    }

    /** Paying for a service, like a room or a meal: the money goes, and nothing is added to the inventory. */
    private void resolvePay(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        long price = priceCp(action);
        String what = blankTo(action.itemName(), "a service");
        long before = avatar.getMoneyCp();
        avatar.setMoneyCp(before - price);
        store.logStat(game, game.getTurnNumber() + 1, avatar, "money_cp", -price, "Paid for " + what);
        res.calc("Paid for %s: money %s → %s", what, formatMoney(before), formatMoney(avatar.getMoneyCp()));
        if (action.quantity() > 0) {
            DtBooking booking = bookFor(game, avatar, what, action.quantity());
            res.calc("Booked %s until the morning of Day %d", booking.getLabel(), booking.getEndDay());
            res.outcomes.add("The avatar pays exactly " + formatMoney(price) + " for " + what + ", booked until the morning of Day " + booking.getEndDay() + ". Paid in full, and no one asks for this money again during that time." + moneyLeft(avatar));
            return;
        }
        res.outcomes.add("The avatar pays exactly " + formatMoney(price) + " for " + what + ", and now receives it." + moneyLeft(avatar));
    }

    /** A booking of the same thing at the same place that's still running gets longer. Otherwise a new one starts today. */
    private DtBooking bookFor(DtGame game, DtCharacter avatar, String what, int nights) {
        Optional<DtBooking> running = store.bookingsOf(game).stream()
                .filter(b -> GameStore.isActive(b, game) && store.isAtCurrentLocation(avatar, b) && isSameBooking(b.getLabel(), what))
                .findFirst();
        if (running.isPresent()) {
            running.get().setEndDay(running.get().getEndDay() + nights);
            return running.get();
        }
        DtBooking booking = new DtBooking();
        booking.setGame(game);
        booking.setLabel(what.length() > 255 ? what.substring(0, 255) : what);
        booking.setLocation(avatar.getLocation());
        booking.setStartDay(game.getGameDay());
        booking.setEndDay(game.getGameDay() + nights);
        return store.bookings.save(booking);
    }

    /** The same room can get a different name each time, such as "room" and "Room at The Crooked Lantern", and those must extend one stay. */
    static boolean isSameBooking(String existing, String wanted) {
        String a = existing.toLowerCase().trim();
        String b = wanted.toLowerCase().trim();
        if (a.equals(b) || a.contains(b) || b.contains(a)) return true;
        return isLodging(a) && isLodging(b);
    }

    private static boolean isLodging(String label) {
        return label.contains("room") || label.contains("bed") || label.contains("lodging") || label.contains("stay");
    }

    /** Sleeping somewhere that charges needs a running booking there. Camps, homes and free beds aren't affected. */
    private String lodgingProblem(DtGame game, DtCharacter avatar, IntentAction action) {
        if (!action.recipientPresent()) return null;
        List<DtBooking> here = store.bookingsOf(game).stream().filter(b -> store.isAtCurrentLocation(avatar, b)).toList();
        if (here.stream().anyMatch(b -> GameStore.isActive(b, game))) return null;
        String place = avatar.getLocation() == null ? "here" : "at " + avatar.getLocation().getName();
        if (here.isEmpty()) {
            return "You can't sleep there — you haven't paid for a room " + place + ".";
        }
        DtBooking last = here.getLast();
        return "You can't sleep there — your " + last.getLabel() + " " + place + " ended on the morning of Day " + last.getEndDay() + ".";
    }

    private void resolveBuy(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        long price = priceCp(action);
        if (price == 0) {
            res.calc("No price named yet: nothing bought");
            res.outcomes.add("The avatar asks about buying " + blankTo(action.itemName(), "this") + ". No sale happens in this scene and nothing changes hands. The seller names a fair price, so the player can pay it next.");
            return;
        }
        long before = avatar.getMoneyCp();
        avatar.setMoneyCp(before - price);
        store.logStat(game, game.getTurnNumber() + 1, avatar, "money_cp", -price, "bought " + blankTo(action.itemName(), "something"));
        res.calc("Bought %s: money %s → %s", blankTo(action.itemName(), "something"), formatMoney(before), formatMoney(avatar.getMoneyCp()));

        String name = blankTo(action.itemName(), "");
        if (!name.isBlank()) {
            DtItem item = store.items.findFirstByGameIdAndNameIgnoreCase(game.getId(), name).orElseGet(() -> {
                DtItem created = new DtItem();
                created.setGame(game);
                created.setCode(slug(name));
                created.setName(name);
                // The purchase itself says it's food, so it counts as food even if no later step reports it.
                boolean sized = List.of("snack", "light", "meal", "feast").contains(lower(action.restType()));
                boolean food = sized || RulesHelper.looksLikeFood(name);
                created.setType(food ? "food" : "other");
                if (food) {
                    created.setDefinition(GameDefs.write(new ItemDef(0, null, false, 0, null, 0, 0, 0, false, null, null, RulesHelper.foodHours(sized ? action.restType() : "light"))));
                }
                created.setRarity("common");
                // The price paid is for all of them, while an item's price is for one.
                created.setPriceCp(price / Math.max(1, action.quantity()));
                return store.items.save(created);
            });
            giveItem(game, avatar, item, Math.max(1, action.quantity()));
        }
        res.outcomes.add("The avatar pays " + formatMoney(price) + " for " + (action.quantity() > 1 ? action.quantity() + " × " : "") + blankTo(action.itemName(), "the purchase") + "." + moneyLeft(avatar));
    }

    /** The engine sets the price here, before the scene is written, so the narrator states the amount that was really paid. */
    private void resolveSell(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        // Looking for a buyer is something to do, not an error. It's the story's job to say if there's anyone to find.
        if (!action.recipientPresent()) {
            res.calc("No buyer here yet: nothing sold");
            res.outcomes.add("The avatar looks for someone who'd buy " + blankTo(action.itemName(), "this") + ". No sale happens in this scene. If this is a place with buyers, show the avatar finding one, who names the price from the sheet, so the player can sell next.");
            return;
        }
        Optional<DtInventory> owned = store.findOwned(avatar, action.itemName());
        if (owned.isEmpty() || !store.isAtCurrentLocation(avatar, owned.get())) {
            res.outcomes.add("The avatar has nothing left of " + blankTo(action.itemName(), "that") + " to sell.");
            return;
        }
        DtInventory entry = owned.get();
        DtItem item = entry.getItem();
        int quantity = action.quantity() <= 0 ? entry.getQuantity() : Math.min(action.quantity(), entry.getQuantity());
        long total = saleValueCp(item) * quantity;
        long before = avatar.getMoneyCp();
        avatar.setMoneyCp(before + total);
        removeFromInventory(avatar, entry, quantity);
        String sold = quantity + " × " + item.getName();
        store.logStat(game, game.getTurnNumber() + 1, avatar, "money_cp", total, "sold " + sold);
        res.calc("Sold %s for %s: money %s → %s", sold, formatMoney(total), formatMoney(before), formatMoney(avatar.getMoneyCp()));
        res.outcomes.add("The avatar sells " + sold + " to a buyer in the scene and receives exactly " + formatMoney(total) + ". State this exact amount in the scene." + moneyLeft(avatar));
    }

    private void resolveHarvest(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        if (picksSomethingUp(game, avatar, action)) {
            res.outcomes.add("The avatar picks up the " + action.itemName() + " if it's here to be taken. It's an ordinary object and nobody is cut up for it.");
            return;
        }
        Optional<DtInventory> found = findCorpseToHarvest(avatar, action.itemName());
        String trophy = trophyPart(action.itemName());
        if (found.isEmpty() && trophy != null && !matchUnclaimed(avatar, action.itemName()).isEmpty()) {
            takeTrophies(game, avatar, action, trophy, res);
            return;
        }
        if (found.isEmpty() && !res.claimRefused && !matchUnclaimed(avatar, action.itemName()).isEmpty()) {
            res.calc("Harvesting a corpse nobody owns yet: claiming it first");
            resolveClaim(game, avatar, action, res);
            if (res.claimRefused) return;
            found = findCorpseToHarvest(avatar, action.itemName());
        }
        if (found.isEmpty()) {
            res.outcomes.add("There's nothing left here to harvest.");
            return;
        }
        DtInventory corpse = found.get();
        int quantity = action.quantity() <= 0 ? corpse.getQuantity() : Math.min(action.quantity(), corpse.getQuantity());
        String corpseName = corpse.getItem().getName();
        String partsName = corpseName.replaceAll(" Corpse$", "") + " Parts";
        long partsValue = Math.max(1L, corpse.getItem().getPriceCp() * HARVEST_VALUE_PERCENT / 100);

        DtItem parts = store.items.findFirstByGameIdAndNameIgnoreCase(game.getId(), partsName).orElseGet(() -> {
            DtItem created = new DtItem();
            created.setGame(game);
            created.setCode(slug(partsName));
            created.setName(partsName);
            created.setType(ITEM_TYPE_PARTS);
            created.setRarity("common");
            created.setPriceCp(partsValue);
            created.setDefinition(GameDefs.write(new ItemDef(0, null, false, 0, null, 0, 0, 0, false, null, "Usable parts cut from a " + corpseName.replaceAll(" Corpse$", "") + ".", 0)));
            return store.items.save(created);
        });
        removeFromInventory(avatar, corpse, quantity);
        giveItem(game, avatar, parts, quantity);
        res.minMinutes = Math.max(res.minMinutes, HARVEST_MINUTES);
        res.calc("Harvested %d × %s into %s, worth %s each", quantity, corpseName, partsName, formatMoney(partsValue));
        res.outcomes.add("The avatar cuts up " + quantity + " × " + corpseName + " and keeps " + quantity + " × " + partsName + ", the valuable parts of the body, leaving the rest. This takes a while.");
    }

    /** The part named, such as "tusks", when the player takes a trophy rather than the whole body. Null otherwise. */
    private static String trophyPart(String itemName) {
        if (itemName == null) return null;
        Matcher m = TROPHY.matcher(itemName);
        return m.find() ? m.group(1).toLowerCase() : null;
    }

    /** One body's worth of that part, so taking it twice from the same body finds nothing. */
    private static String trophyKey(String part) {
        String p = part.equals("teeth") ? "tooth" : part;
        return (p.endsWith("s") && !p.endsWith("ss") ? p.substring(0, p.length() - 1) : p) + ":" + TROPHY_TAKEN;
    }

    /**
     * Tusks, horns or fangs taken from a body nobody owns. It's a trophy, not the corpse: the body stays unclaimed for whoever wants it,
     * so nobody's claim is needed and nobody has to agree. Each body gives its part once.
     */
    private void takeTrophies(DtGame game, DtCharacter avatar, IntentAction action, String part, Resolution res) {
        String key = trophyKey(part);
        String wanted = (blankTo(action.itemName(), "") + " " + blankTo(action.targetName(), "")).toLowerCase();
        List<DtEncounterEnemy> bodies = new ArrayList<>(matchUnclaimed(avatar, action.itemName()).stream()
                .filter(e -> e.getInjuries() == null || !e.getInjuries().contains(key)).toList());
        // The body they name first, such as "the Red High Orc's tusks".
        bodies.sort(Comparator.comparing(e -> wanted.contains(e.getLabel().toLowerCase()) ? 0 : 1));
        if (bodies.isEmpty()) {
            res.calc("No %s left to take: each body here has already given them", part);
            res.outcomes.add("The avatar looks for " + part + " to take, but the bodies here have none left: they were already taken. Nothing is gained.");
            return;
        }
        int count = Math.min(Math.max(1, action.quantity()), bodies.size());
        DtMonster monster = bodies.getFirst().getMonster();
        String name = monster.getName() + " " + Character.toUpperCase(part.charAt(0)) + part.substring(1);
        long value = Math.max(1L, RulesHelper.monsterMaterialValueCp(monster.getRankCode(), monster.getLevel()) * TROPHY_VALUE_PERCENT / 100);
        DtItem item = store.items.findFirstByGameIdAndNameIgnoreCase(game.getId(), name).orElseGet(() -> {
            DtItem created = new DtItem();
            created.setGame(game);
            created.setCode(slug(name));
            created.setName(name);
            created.setType(ITEM_TYPE_PARTS);
            created.setRarity("common");
            created.setPriceCp(value);
            created.setDefinition(GameDefs.write(new ItemDef(0, null, false, 0, null, 0, 0, 0, false, null, "Taken from a " + monster.getName() + " as a trophy, or to sell.", 0)));
            return store.items.save(created);
        });
        List<String> from = new ArrayList<>();
        for (DtEncounterEnemy body : bodies.subList(0, count)) {
            body.setInjuries(body.getInjuries() == null || body.getInjuries().isBlank() ? key : body.getInjuries() + "," + key);
            store.enemies.save(body);
            from.add(body.getLabel());
        }
        giveItem(game, avatar, item, count);
        res.minMinutes = Math.max(res.minMinutes, TROPHY_MINUTES);
        res.calc("Took the %s from %s: %d × %s, worth %s each. The bodies stay unclaimed", part, String.join(", ", from), count, name, formatMoney(item.getPriceCp()));
        res.outcomes.add("The avatar takes the " + part + " from " + String.join(" and ", from) + " and keeps them: " + count + " × " + name
                + ". Only that: the rest of each body stays where it lies, unclaimed, for whoever wants it. Anyone watching sees it done.");
    }

    /** Ownership really moves. Someone not yet registered still takes it, but only the story remembers that. */
    private void resolveGive(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        if (!action.recipientPresent()) {
            res.calc("Nobody to give it to yet: nothing given");
            res.outcomes.add("The avatar looks for " + blankTo(action.targetName(), "someone") + " to give " + blankTo(action.itemName(), "this") + " to. It stays with the avatar in this scene. If there's such a person here, show the avatar finding them, so the player can hand it over next.");
            return;
        }
        Optional<DtInventory> owned = store.findOwned(avatar, action.itemName());
        if (owned.isEmpty() || !store.isAtCurrentLocation(avatar, owned.get())) {
            res.outcomes.add("The avatar has nothing left of " + blankTo(action.itemName(), "that") + " to give.");
            return;
        }
        DtInventory entry = owned.get();
        DtItem item = entry.getItem();
        int quantity = action.quantity() <= 0 ? entry.getQuantity() : Math.min(action.quantity(), entry.getQuantity());
        Optional<DtCharacter> npc = store.findNpc(game.getId(), action.targetName());
        String receiver = npc.map(DtCharacter::getName).orElse(action.targetName());

        npc.ifPresent(person -> {
            DtInventory theirs = store.inventory.findByCharacterIdAndItemId(person.getId(), item.getId()).orElseGet(() -> {
                DtInventory created = new DtInventory();
                created.setGame(game);
                created.setCharacter(person);
                created.setItem(item);
                created.setQuantity(0);
                created.setDurability(entry.getDurability());
                created.setStoredAt(entry.getStoredAt());
                return created;
            });
            theirs.setQuantity(theirs.getQuantity() + quantity);
            store.inventory.save(theirs);
        });
        removeFromInventory(avatar, entry, quantity);

        String gift = quantity + " × " + item.getName();
        DtStoryFact fact = new DtStoryFact();
        fact.setGame(game);
        fact.setTurnNumber(game.getTurnNumber() + 1);
        fact.setFact(avatar.getName() + " gave " + gift + " to " + receiver + ", who now owns it.");
        fact.setActive(true);
        store.facts.save(fact);
        res.calc("Gave %s to %s", gift, receiver);
        res.outcomes.add("The avatar gives " + gift + " to " + receiver + ", who now owns it. No longer the avatar's, and no money changes hands.");
    }

    private void resolveDrop(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        Optional<DtInventory> owned = store.findOwned(avatar, action.itemName());
        if (owned.isEmpty()) {
            res.outcomes.add("The avatar has nothing left of " + blankTo(action.itemName(), "that") + " to get rid of.");
            return;
        }
        DtInventory entry = owned.get();
        String name = entry.getItem().getName();
        boolean elsewhere = !store.isAtCurrentLocation(avatar, entry);
        int quantity = action.quantity() <= 0 ? entry.getQuantity() : Math.min(action.quantity(), entry.getQuantity());
        removeFromInventory(avatar, entry, quantity);
        res.calc("Gave up %d × %s", quantity, name);
        res.outcomes.add(elsewhere
                ? "The avatar gives up their claim to " + quantity + " × " + name + ", left behind elsewhere. It's no longer theirs."
                : "The avatar leaves behind " + quantity + " × " + name + ". It's no longer theirs.");
    }

    private void removeFromInventory(DtCharacter avatar, DtInventory entry, int quantity) {
        boolean wasEquipped = entry.getSlot() != null;
        entry.setQuantity(entry.getQuantity() - quantity);
        if (entry.getQuantity() <= 0) {
            store.inventory.delete(entry);
            store.inventory.flush();
        }
        if (wasEquipped) {
            avatar.setHp(Math.min(avatar.getHp(), store.maxHp(avatar)));
            avatar.setMp(Math.min(avatar.getMp(), store.maxMp(avatar)));
        }
    }

    /** The unclaimed corpses at the avatar's current place. */
    public List<DtEncounterEnemy> unclaimedCorpsesHere(DtCharacter avatar) {
        if (avatar.getLocation() == null) return List.of();
        return store.enemies.findByGameIdAndCorpseLocationId(avatar.getGame().getId(), avatar.getLocation().getId());
    }

    /** Unclaimed corpses of the kind named, or of the only kind here when the name doesn't fit any, such as "the tusks". */
    public List<DtEncounterEnemy> matchUnclaimed(DtCharacter avatar, String name) {
        List<DtEncounterEnemy> here = unclaimedCorpsesHere(avatar);
        if (here.isEmpty()) return here;
        String wanted = name == null ? "" : name.toLowerCase().replace("corpses", "").replace("corpse", "").trim();
        if (!wanted.isEmpty()) {
            List<DtEncounterEnemy> named = here.stream().filter(e -> {
                String monster = e.getMonster().getName().toLowerCase();
                return monster.contains(wanted) || wanted.contains(monster);
            }).toList();
            if (!named.isEmpty()) {
                Long kind = named.getFirst().getMonster().getId();
                return named.stream().filter(e -> e.getMonster().getId().equals(kind)).toList();
            }
        }
        long kinds = here.stream().map(e -> e.getMonster().getId()).distinct().count();
        return kinds == 1 ? here : List.of();
    }

    private String claimProblem(DtGame game, DtCharacter avatar, IntentAction action) {
        if (!store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            return "You can't claim anything during a fight.";
        }
        List<DtEncounterEnemy> corpses = matchUnclaimed(avatar, action.itemName());
        if (corpses.isEmpty()) {
            return "You can't claim " + blankTo(action.itemName(), "that") + " — there's no unclaimed corpse like that here.";
        }
        if (action.quantity() > corpses.size()) {
            return "You can't claim " + action.quantity() + " — there are only " + corpses.size() + " unclaimed here.";
        }
        return null;
    }

    /** A hint for sell, harvest and give when the thing named is still unclaimed. Null if it isn't. */
    private String unclaimedProblem(DtCharacter avatar, String verb, String itemName) {
        if (itemName == null || itemName.isBlank()) return null;
        String wanted = itemName.toLowerCase().trim();
        if (!wanted.contains("corpse") && !wanted.contains("body")) {
            boolean names = unclaimedCorpsesHere(avatar).stream().anyMatch(e -> e.getMonster().getName().toLowerCase().contains(wanted));
            if (!names) return null;
        }
        return matchUnclaimed(avatar, itemName).isEmpty() ? null
                : "You can't " + verb + " that yet — the corpse isn't yours until you claim it.";
    }

    /** Taking a corpse is free when no one could object. Otherwise it's a persuasion roll, and a refusal leaves it unclaimed. */
    private void resolveClaim(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        List<DtEncounterEnemy> corpses = matchUnclaimed(avatar, action.itemName());
        if (corpses.isEmpty()) {
            res.outcomes.add("There's nothing unclaimed left here to take.");
            return;
        }
        DtMonster monster = corpses.getFirst().getMonster();
        int quantity = action.quantity() <= 0 ? corpses.size() : Math.min(action.quantity(), corpses.size());
        String name = quantity + " × " + monster.getName() + " Corpse";

        if (action.recipientPresent()) {
            int friendship = store.findNpc(game.getId(), action.targetName())
                    .flatMap(npc -> store.relationships.findByGameIdAndNpcId(game.getId(), npc.getId()))
                    .map(rel -> RulesHelper.persuasionFriendshipModifier(rel.getFriendship())).orElse(0);
            int argument = RulesHelper.argumentModifier(action.argumentQuality());
            double chance = RulesHelper.clamp(RulesHelper.difficultyBase("normal") + friendship + argument, 5.0, 95.0);
            res.calc("Claim, others could object: friendship %+d, argument %+d", friendship, argument);
            Outcome outcome = rollAction(game, avatar, "Claim " + name, chance, res);
            if (!outcome.isSuccess()) {
                res.claimRefused = true;
                res.outcomes.add("The avatar tries to claim " + name + ", but the others object: " + outcome.label() + ". The corpse stays unclaimed, and the avatar can keep talking.");
                return;
            }
            res.outcomes.add("The others accept the avatar's claim, grudgingly or not.");
        }
        claimCorpses(game, avatar, corpses.subList(0, quantity), res);
        res.outcomes.add("The avatar claims " + name + ". It's theirs now, and stays where it lies.");
    }

    /** Hands unclaimed corpses to a new owner, who may be an NPC. */
    public void claimCorpses(DtGame game, DtCharacter owner, List<DtEncounterEnemy> corpses, Resolution res) {
        for (DtEncounterEnemy corpse : corpses) {
            DtLocation place = corpse.getCorpseLocation();
            corpse.setCorpseLocation(null);
            addOwnedCorpse(game, owner, corpse.getMonster(), place, res);
        }
    }

    /** It's too big to carry, so each place has its own pile. */
    private void addOwnedCorpse(DtGame game, DtCharacter owner, DtMonster monster, DtLocation here, Resolution res) {
        String code = "corpse_" + monster.getId() + "_" + here.getId();
        DtItem item = store.items.findFirstByGameIdAndCode(game.getId(), code).orElseGet(() -> {
            DtItem created = new DtItem();
            created.setGame(game);
            created.setCode(code);
            created.setName(monster.getName() + " Corpse");
            created.setType(ITEM_TYPE_CORPSE);
            created.setRarity("common");
            created.setPriceCp(RulesHelper.monsterMaterialValueCp(monster.getRankCode(), monster.getLevel()));
            created.setDefinition(GameDefs.write(new ItemDef(0, null, false, 0, null, 0, 0, 0, false, null, "Too big to carry. Sell it here to a buyer, or harvest its parts.", 0)));
            return store.items.save(created);
        });
        DtInventory entry = store.inventory.findByCharacterIdAndItemId(owner.getId(), item.getId()).orElseGet(() -> {
            DtInventory created = new DtInventory();
            created.setGame(game);
            created.setCharacter(owner);
            created.setItem(item);
            created.setQuantity(0);
            created.setStoredAt(here);
            return created;
        });
        entry.setQuantity(entry.getQuantity() + 1);
        store.inventory.save(entry);
        res.calc("%s now belongs to %s, at %s, worth %s", item.getName(), owner.getName(), here.getName(), formatMoney(item.getPriceCp()));
    }

    public void giveItem(DtGame game, DtCharacter owner, DtItem item, int quantity) {
        DtInventory entry = store.inventory.findByCharacterIdAndItemId(owner.getId(), item.getId()).orElseGet(() -> {
            DtInventory created = new DtInventory();
            created.setGame(game);
            created.setCharacter(owner);
            created.setItem(item);
            created.setQuantity(0);
            int durability = store.itemDef(item).maxDurability();
            created.setDurability(durability > 0 ? durability : null);
            return created;
        });
        entry.setQuantity(entry.getQuantity() + Math.max(1, quantity));
        store.inventory.save(entry);
    }

    private void resolveRest(DtGame game, DtCharacter avatar, IntentAction action, Resolution res) {
        boolean full = "full".equalsIgnoreCase(action.restType());
        double environment = switch (lower(action.environment())) {
            case "camp" -> 0.7;
            case "dangerous" -> 0.4;
            case "hostile_magic" -> 0.0;
            case "blessed" -> 1.2;
            default -> 1.0;
        };
        Attrs attrs = store.effectiveAttrs(avatar);
        double hunger = store.needsOf(avatar).restMultiplier();
        double hpPct = (full ? 100 : 10 + attrs.vit() * 0.5) * environment * hunger;
        double mpPct = (full ? 100 : 10 + attrs.intel() * 0.5) * environment * hunger;
        double staminaPct = (full ? 100 : 50 + attrs.agi()) * environment * hunger;
        int maxHp = store.maxHp(avatar);
        int maxMp = store.maxMp(avatar);
        int maxStamina = store.maxStamina(avatar);
        int hp = avatar.getHp();
        int mp = avatar.getMp();
        int stamina = avatar.getStamina();
        avatar.setHp(Math.min(maxHp, hp + (int) Math.round(maxHp * hpPct / 100)));
        avatar.setMp(Math.min(maxMp, mp + (int) Math.round(maxMp * mpPct / 100)));
        avatar.setStamina(Math.min(maxStamina, stamina + (int) Math.round(maxStamina * staminaPct / 100)));
        res.calc("%s rest (×%.1f): HP %d → %d, MP %d → %d, Stamina %d → %d", full ? "Full" : "Short", environment, hp, avatar.getHp(), mp, avatar.getMp(), stamina, avatar.getStamina());
        res.minMinutes = Math.max(res.minMinutes, full ? 360 : 60);
        if (full) {
            res.restedFull = true;
            avatar.setAwakeSinceMinute(GameStore.nowMinute(game));
            avatar.setStamina(Math.min(avatar.getStamina(), store.maxStamina(avatar)));
            store.clearFlag(game, WEAPON_DAILY_USED);
            store.characterPowers.findByCharacterId(avatar.getId()).forEach(p -> p.setUsesToday(0));
            store.fightingAllies(game.getId()).forEach(a -> {
                a.setHp(store.maxHp(a));
                if ("downed".equals(a.getStatus())) a.setStatus("alive");
            });
        }
        res.outcomes.add("The avatar takes a " + (full ? "full sleep" : "short rest") + (environment == 0 ? ", but this cursed place gives no recovery." : " and recovers."));
    }

    private void resolveTame(DtGame game, DtCharacter avatar, Resolution res) {
        DtMonster monster = store.monsters.findFirstByGameIdAndCode(game.getId(), store.flag(game.getId(), "tame_candidate").orElseThrow()).orElseThrow();
        double chance = RulesHelper.clamp(50.0 + StartingSkillCatalog.tameBonus(store.skillLevel(avatar))
                - Math.max(0, monster.getLevel() - avatar.getLevel()) * 2.0, 5.0, 95.0);
        Outcome outcome = rollAction(game, avatar, "Tame " + monster.getName(), chance, res);
        store.clearFlag(game, "tame_candidate");
        if (!outcome.isSuccess()) {
            res.outcomes.add("The taming fails: " + outcome.label() + "; the " + monster.getName() + " won't submit.");
            return;
        }
        MonsterDef def = GameDefs.read(monster.getDefinition(), MonsterDef.class);
        DtCharacter pet = new DtCharacter();
        pet.setGame(game);
        pet.setIsPlayer(false);
        pet.setName("Tamed " + monster.getName());
        pet.setBloodRelatedToAvatar(false);
        pet.setStatus("alive");
        pet.setIsCompanion(true);
        pet.setSceneAlly(false);
        pet.setOccupation("tamed monster");
        pet.setLocation(avatar.getLocation());
        pet.setLevel(monster.getLevel());
        pet.setXp(0);
        pet.setStrStat(def.str());
        pet.setDexStat(def.dex());
        pet.setVitStat(def.vit());
        pet.setIntStat(def.intel());
        pet.setAgiStat(def.agi());
        pet.setLukStat(def.luk());
        pet.setUnspentPoints(0);
        pet.setHp(RulesHelper.maxHp(def.str(), def.vit()));
        pet.setMp(RulesHelper.maxMp(def.intel()));
        pet.setStamina(RulesHelper.maxStamina(monster.getLevel()));
        pet.setMoneyCp(0L);
        store.characters.save(pet);
        DtRelationship rel = new DtRelationship();
        rel.setGame(game);
        rel.setNpc(pet);
        rel.setFriendship(0);
        rel.setRomanceStatus("none");
        store.relationships.save(rel);
        store.setFlag(game, "tamed_count", String.valueOf(store.flagInt(game.getId(), "tamed_count") + 1));
        // The monster got back up, so its corpse is gone.
        unclaimedCorpsesHere(avatar).stream()
                .filter(e -> e.getMonster().getId().equals(monster.getId())).findFirst()
                .ifPresent(e -> e.setCorpseLocation(null));
        res.outcomes.add("The " + monster.getName() + " submits and joins the avatar as a tamed companion.");
    }

    // ----- End of turn -----

    /** Cooldowns, status effects and out-of-combat recovery. Runs once per resolved turn. */
    public void endOfTurn(DtGame game, DtCharacter avatar, Resolution res) {
        forgetEnemiesLeftBehind(game);
        // Someone who fought the avatar and lived keeps their wounds.
        store.enemies.findByGameId(game.getId()).stream().filter(e -> e.getNpc() != null && e.getHp() > 0 && !JOINED.equals(e.getMoraleState()))
                .forEach(e -> e.getNpc().setHp(Math.min(e.getHp(), store.maxHp(e.getNpc()))));
        store.characterPowers.findByCharacterId(avatar.getId()).forEach(p -> {
            if (p.getCooldownLeft() > 0) p.setCooldownLeft(p.getCooldownLeft() - 1);
        });

        for (DtActiveStatus active : store.activeStatuses.findByCharacterId(avatar.getId())) {
            StatusDef def = store.statusDef(active.getStatusEffect());
            int damage = statusDamage(active, avatar);
            if (damage > 0 && !res.avatarDied) {
                res.outcomes.add(active.getStatusEffect().getName() + " wears at the avatar.");
                damageAvatar(game, avatar, damage, "Suffered " + active.getStatusEffect().getName(), res);
            }
            active.setTurnsLeft(active.getTurnsLeft() - 1);
            if (active.getTurnsLeft() <= 0) {
                store.activeStatuses.delete(active);
            }
        }

        applyWeaponEndOfTurn(game, avatar, res);
        avatar.setStamina(Math.min(avatar.getStamina(), store.maxStamina(avatar)));

        boolean inCombat = !store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty();
        if (!inCombat) {
            // Allies of a fight stop being allies when it ends; only companions stay at the avatar's side.
            store.characters.findByGameIdAndIsPlayerFalse(game.getId()).forEach(c -> {
                c.setSceneAlly(false);
                store.clearFlag(game, ALLY_HOLDING + c.getId());
            });
            store.clearFlag(game, FIRST_STRIKE_USED);
            List.of(FIGHT_SIZE, FIGHT_DEATHS, FIGHT_BROKEN, FIGHT_ROUNDS, FIGHT_SAW_IMPOSSIBLE, ENEMIES_AFRAID, RESCUE_FIGHT, FIGHT_TURNED_ON_ALLY).forEach(flag -> store.clearFlag(game, flag));
        }
        if (!inCombat && !res.avatarDied) {
            int maxStamina = store.maxStamina(avatar);
            avatar.setStamina(Math.min(maxStamina, avatar.getStamina() + maxStamina / 5));
            if (store.hasSkill(avatar, StartingSkillCatalog.UNDYING)) {
                int maxHp = store.maxHp(avatar);
                avatar.setHp(Math.min(maxHp, avatar.getHp() + maxHp * StartingSkillCatalog.undyingRegenPercent(store.skillLevel(avatar)) / 100));
            }
        }
    }

    private void applyWeaponEndOfTurn(DtGame game, DtCharacter avatar, Resolution res) {
        String weapon = avatar.getSoulWeapon();
        if (weapon == null || res.avatarDied) return;
        if (SoulWeaponCatalog.SWORD_AND_SHIELD.equals(weapon)) {
            int max = store.maxHp(avatar);
            avatar.setHp(Math.min(max, avatar.getHp() + max / 10));
        } else if (SoulWeaponCatalog.ARCHMAGE_STAFF.equals(weapon)) {
            int max = store.maxMp(avatar);
            avatar.setMp(Math.min(max, avatar.getMp() + max / 5));
        }
    }

    // ----- Helpers -----

    private static PowerDef def(DtCharacterPower row) {
        return GameDefs.read(row.getPower().getDefinition(), PowerDef.class);
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase().trim();
    }

    private static String blankTo(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    public static String slug(String name) {
        String slug = name.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        return slug.length() > 90 ? slug.substring(0, 90) : slug;
    }

    private static final Pattern COINS = Pattern.compile("\\b(\\d+|an?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|fifty|hundred)\\s+"
            + "(copper|coppers|cp|silver|silvers|sp|gold|golds|gp)\\b", Pattern.CASE_INSENSITIVE);
    /** "3 copper a loaf", "1 silver each", "a silver per night": the price is for one, so it's paid for each. */
    private static final Pattern PER_ONE = Pattern.compile("\\b(a|an|each|per|apiece)\\b", Pattern.CASE_INSENSITIVE);
    private static final Map<String, Integer> NUMBER_WORDS = Map.ofEntries(Map.entry("a", 1), Map.entry("an", 1), Map.entry("one", 1), Map.entry("two", 2),
            Map.entry("three", 3), Map.entry("four", 4), Map.entry("five", 5), Map.entry("six", 6), Map.entry("seven", 7), Map.entry("eight", 8),
            Map.entry("nine", 9), Map.entry("ten", 10), Map.entry("eleven", 11), Map.entry("twelve", 12), Map.entry("fifteen", 15), Map.entry("twenty", 20),
            Map.entry("fifty", 50), Map.entry("hundred", 100));

    /**
     * What a buy or pay costs in copper. The engine works it out from the price as it was named, coins and all, because converting coins
     * and multiplying by how many is exactly where the AI slips. Only if that can't be read does it use the AI's own total.
     */
    static long priceCp(IntentAction action) {
        Long said = readPrice(action.priceSaid(), action.quantity());
        return said != null ? said : Math.max(0, action.moneyCostCp());
    }

    static Long readPrice(String said, int quantity) {
        if (said == null || said.isBlank()) return null;
        Matcher m = COINS.matcher(said);
        long total = 0;
        int lastEnd = -1;
        while (m.find()) {
            String n = m.group(1).toLowerCase();
            long amount = Character.isDigit(n.charAt(0)) ? Long.parseLong(n) : NUMBER_WORDS.get(n);
            String coin = m.group(2).toLowerCase();
            long unit = coin.startsWith("g") ? 10_000 : coin.startsWith("s") ? 100 : 1;
            total += amount * unit;
            lastEnd = m.end();
        }
        if (lastEnd < 0) return null;
        boolean perOne = PER_ONE.matcher(said.substring(lastEnd)).find();
        return perOne ? total * Math.max(1, quantity) : total;
    }

    /** The narrator gets the total, so it never does the sum itself. */
    private static String moneyLeft(DtCharacter avatar) {
        return " They now have exactly " + formatMoney(avatar.getMoneyCp()) + " in all. If the scene says how much they have, it says this.";
    }

    public static String formatMoney(long copper) {
        long gold = copper / 10_000;
        long silver = (copper % 10_000) / 100;
        long cp = copper % 100;
        StringBuilder out = new StringBuilder();
        if (gold > 0) out.append(gold).append(" gp ");
        if (silver > 0) out.append(silver).append(" sp ");
        if (cp > 0 || out.isEmpty()) out.append(cp).append(" cp");
        return out.toString().trim();
    }
}
