package com.cerouno.mythrift.games.xianxia.battle5;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One fighter's state in a fight. Mutable, and copied whole for the planner's look-ahead ({@link #copy()}). The fields
 * after the generic ones belong to one art's mechanic each (Thunder's Charge, Spear's Momentum, Corpse's coffin).
 */
public final class Fighter implements Cloneable {

    // ---- Who ----
    public int id;
    public int side;
    public String name;
    public Kit kit;
    /** The cultivation layer: initiative and the profile come from it. A simulated fighter's art is at this level too. */
    public int level;
    /**
     * Live play: each art the fighter knows and its own level (02-stats.md: an art is levelled apart from the layer).
     * Empty for a simulated fighter, whose single art is at {@link #level}. Fixed for the fight; shared between copies.
     */
    public Map<String, Integer> arts = new LinkedHashMap<>();
    /** The art whose hook is running now ({@link MultiKit} sets it), so a kit's {@link #learned(int)} reads its own level. */
    public String artCtx;
    /** The AP the fighter has left now, while it's choosing (the live view shows it). */
    public int apNow;
    /** Fight items carried (id → count): pills and talismans, 1 AP each. */
    public Map<String, Integer> pack = new LinkedHashMap<>();
    public Profile p;
    /** A puppet or another summon: it doesn't count for winning, and acts only through its owner. */
    public boolean summon;
    public int ownerId = -1;

    // ---- Resistances (fixed for the fight; shared between copies) ----
    public Map<DamageType, Double> res = new EnumMap<>(DamageType.class);
    public double paralyzeRes;
    public double stunRes;
    /** The player in live play: Strike is always among its options (the AI only reaches for it when artless). */
    public boolean strikeAlways;
    public double slowRes;
    public double freezeRes;
    public double dazeRes;
    public double knockdownRes;
    public double bleedRes;

    // ---- Bars ----
    public double hp, maxHp, pa, maxPa, sa, maxSa;
    public boolean alive = true;

    // ---- Turn state ----
    public Map<String, Integer> cd = new HashMap<>();
    /** AP to lose at the start of the next turn from Paralyze (at most 2; fractional while planning). */
    public double pendingAp;
    /** Paralyzed since its last turn (Heaven's Wrath, Thunderhead read it). */
    public boolean paralyzed;
    /** Knocked down: loses 1 AP next turn and can't dodge until then. */
    public double knockPending;
    public boolean knockedDown;
    public double dodgeBonus;
    public boolean actFirst;
    public boolean untargetable;
    /** Physical attacks miss (Pole Vault). */
    public boolean vaulted;
    /** Can't drop below 1 HP until its next turn (Body Transfer's Deathless Shell). */
    public boolean deathless;
    /** Guarding (the default skill): hits on it deal x0.75 until its next turn; damage over time doesn't. */
    public boolean guard;
    /** The Guard rule (Fight.GUARD_PER_AP): the share of both armours that comes back at its next turn. */
    public double guardBack;
    /** Spirit roots (SpiritRoots): extra damage with each art they favour, and the healing it takes (Wood). */
    public Map<String, Double> artBonus = Map.of();
    public double healTaken = 1;
    /** It guarded on its last turn: a Guard now is a chained one (Fight.GUARD_CHAINED). */
    public boolean guardedLastTurn;
    /** Spell armour doesn't regenerate at the start of the next turn (Thunderclap). */
    public boolean noSpellRegen;
    public List<Dot> dots = new ArrayList<>();
    /** The enemy this fighter last struck with a skill (puppets strike it). */
    public int lastTarget = -1;

    // ---- Thunder ----
    public int charge;
    /** The turn (Fight.turnNo) a Spark last tried to Paralyze this fighter: only the first Spark a turn can. */
    public int sparkTurn = -1;
    public int stored;
    public boolean afterimage;
    public boolean barrier;
    /** The attackers Lightning Barrier has struck back at (bit per fighter id): once each while it lasts. */
    public long barrierStruck;
    public boolean grounding;
    public boolean riding;
    public int domainRounds;

    // ---- Spear ----
    public int mark = -1;
    /** The turn Twin Thrust last struck twice: only the first Thrust a turn does. */
    public int twinTurn = -1;
    public int momentum;
    public boolean hitMark;
    public int wallTurns;
    public boolean runningStart;
    public boolean landing;
    public boolean vaultStrike;
    public int intentRounds;
    public boolean unstoppable;
    public double overflowBonus;

    // ---- Shadow ----
    /** Hidden: no single-target attack can choose it; area attacks still hit and reveal it. */
    public boolean hidden;
    /** The turn (Fight.turnNo) it became Hidden: it ends at the end of its next turn. */
    public int hiddenSince = -1;
    /** Hidden by Vanish (Deep Shadow reads it). */
    public boolean hiddenByVanish;
    /** Shadow Step: the next attack this turn is an Ambush. */
    public boolean ambushReady;
    /** Patient Blade: the Ambush after a Vanish deals +30%. */
    public boolean patient;
    public int smokeTurns;
    public int nightRounds;
    /** Exposed: can't dodge, takes +20% crit damage. Counts down at the end of its turns. */
    public int exposedTurns;
    /** Thousand Faces has hidden it since its last turn (once between turns). */
    public boolean facesUsed;

    // ---- Water ----
    /** The Spring: HP-to-give, filled by Water damage. */
    public double spring;
    /** Wet (a reaction status): −10% dodge; Lightning on it is Shock. Counts down at the end of its turns. */
    public int wetTurns;
    /** Slow: acts last next round, −15% dodge until then. */
    public boolean slowed;
    /** A shield that absorbs damage before armour, and its turns left (it ends at the start of its turn). */
    public double shield;
    public int shieldTurns;
    /** The fighter who laid the shield (Mirror Surface strikes back for it). */
    public int shieldBy = -1;
    /** Undertow Step: the ally this fighter takes the next single-target attack for, until its next turn. */
    public int guardFor = -1;
    public boolean endlessFlow;
    public int springRounds;
    public boolean reviveUsed;
    /** Undertow Step on yourself: the next single-target attack on you this round flows into the Spring. */
    public boolean springWard;

    // ---- Iron Body, and the statuses it brings ----
    /** Taunted: its single-target attacks must aim at this fighter (an id), until that fighter's next turn. */
    public int tauntBy = -1;
    /** Stunned: loses its whole next turn (fractional while planning). */
    public double stunPending;
    /** Tempering: a gauge filled by the damage it takes. */
    public double tempering;
    /** Iron Skin's turns left: no single hit takes more than a share of max HP. The Iron Body cultivator whose skin it is. */
    public int ironSkinTurns;
    public int ironSkinBy = -1;
    public int diamondTurns;
    public long diamondHitters;
    public int mountainRounds;
    /** Aftershock: Stunned by Quake Stomp, it also loses 1 AP on the turn after. */
    public boolean aftershock;
    /** Provoke holds until its next turn (Banner of Iron reads it). */
    public boolean provoking;
    /** It took a hit since its last turn (Iron Fist's counter-punch), and the enemy that hit hardest this round. */
    public boolean hitSinceTurn;
    public int hardestBy = -1;
    public double hardestHit;

    // ---- Fist, and the statuses it brings ----
    /** Dazed: −20% hit chance and no crits, until the end of its next turn. */
    public int dazedTurns;
    /** Sealed: only 1-AP skills (and Guard) on its next turns. */
    public int sealedTurns;
    /** Combo: built by Fist skills inside one turn; banked Combo starts the next turn. */
    public double combo;
    public double comboBank;
    public String lastFist;
    public int parryLeft;
    public boolean parried;
    public int weaveTurns;
    public int endlessRounds;
    public boolean firstJabDone;

    // ---- Ice ----
    /** Chill: 0-5 on an enemy, −2% armour regeneration each; at the threshold it Freezes. */
    public double chill;
    /** Frozen: turns left (it loses AP at the start of each, can't dodge, no armour regeneration); the AP it loses. */
    public int frozenTurns;
    public int frozenAp;
    /** The Ice cultivator who froze it (Brittle reads it). */
    public int frozenBy = -1;
    /** Thawed: just out of a Freeze, it gains no Chill until the end of its next turn. */
    public int thawedTurns;
    /** Whiteout: −10% hit chance until its turn ends. */
    public boolean whiteout;
    /** Ice Mirror: attacks it still stops; Glacial Slide's turn; Endless Snow's rounds; Eternal Winter's rounds. */
    public int mirrorCharges;
    public boolean sliding;
    public int snowRounds;
    public int winterRounds;

    // ---- Saber, and the Sundered status ----
    /** AP left unspent when the turn ends (set by the turn loop and by the planner's look-ahead). */
    public int apLeft;
    /** Heft: unspent AP banked into the next heavy swing. */
    public double heft;
    /** Sundered: turns left, and how much worse its armour soaks a physical hit (+0.3 = armour loses 30% more). */
    public int sunderTurns;
    public double sunder;
    public int braceTurns;
    /** Retreating Draw: until its next turn, single-target physical attacks on it are out of reach. */
    public int drawTurns;
    public int unsheathedRounds;
    /** Disarming Hilt: its next turn's hits deal less. */
    public int disarmedTurns;

    // ---- Sword ----
    /** Flying swords: how many this Sword cultivator holds, and how many are aloft around it (the rest are embedded in enemies). */
    public int swordsMax;
    public int swordsAloft;
    /** Swords embedded in this fighter, and whose they are. */
    public int embedded;
    public int embeddedBy = -1;
    /** Sword Flight: area attacks can't reach it until its next turn. */
    public boolean swordFlight;
    public int lotusTurns;
    public int heartRounds;
    /** Returning Guard: swords back from a Recall guard double until its next turn. */
    public boolean returnedGuard;

    // ---- Fire ----
    /** Heat: stoked by Fire skills, +4% Fire damage each, burns its owner past the line. */
    public double heat;
    /** Sea of Flames: rounds the field still burns. */
    public int fieldRounds;
    public int phoenixRounds;
    public boolean rebornUsed;
    /** Reborn by Phoenix Body this hit: the ashes burst. */
    public boolean justReborn;
    public int shroudTurns;
    /** Banked Coals: Heat doesn't cool at the next turn's start. */
    public boolean banked;
    /** Afterburn: the next Fire skill this turn costs 1 AP less. */
    public boolean afterburn;
    /** Steam took this hit's Fire: it puts no Burn. */
    public boolean steamBlock;

    // ---- Beasts and undead (MonsterKit) ----
    /** Howl: the pack hits +25% for this many more of the beast's turns. */
    public int howlRounds;
    /** A Berserk Pill's rounds left, and its damage dealt and taken. */
    public int berserkRounds;
    public double berserkDealt;
    public double berserkTaken;
    /** A Divine Wind Talisman's bonus to the next flee. */
    public double fleeBonus;
    /**
     * A companion's stance (FOLLOW, PROTECT, SUPPORT, FREE; null for anyone else) and the fighter it stands by (the
     * player): the planner leans its choices by it (11-sects-and-factions.md, Companions).
     */
    public String stance;
    public int leaderId = -1;
    /** A Bonded companion (29-abodes-founding-and-lords.md, section 3): +10% damage while its leader is below half HP. */
    public boolean guardian;

    // ---- Blood, and the Drained status ----
    /** HP paid for Blood skills this fight, as a share of max HP (Blood Debt reads it). */
    public double bloodPaid;
    /** Drained: healing it receives is halved. Counts down at the end of its turns. */
    public int drainedTurns;
    /** Coagulate: until its next turn, hits on it land at less now and part of what they lost comes back as a Clot. */
    public int coagTurns;
    /** The share of the hit landing now that Coagulate held back (the Clot is made from it). */
    public double coagCutNow;
    /** Blood Rush: the next Blood skill costs no HP. */
    public boolean rushFree;
    /** Blood Rush's Red Wake: until its next turn, an enemy that attacks it Bleeds. */
    public int wakeTurns;
    /** Blood Demon Form's rounds left. */
    public int demonRounds;

    // ---- Corpse ----
    public int coffin;
    public boolean swap;
    public int vigourTurns;

    /** Damage over time: Bleed (physical, straight to HP) or Corpse Poison. */
    public static final class Dot {
        public String kind;
        public DamageType type;
        public int sourceId;
        public int turns;
        public double amount;
        public boolean straight;
        /** Eternal Pyre: this Burn ignores Fire resistance. */
        public boolean ignoreRes;

        Dot copy() {
            Dot d = new Dot();
            d.kind = kind;
            d.type = type;
            d.sourceId = sourceId;
            d.turns = turns;
            d.amount = amount;
            d.straight = straight;
            d.ignoreRes = ignoreRes;
            return d;
        }
    }

    public Fighter copy() {
        try {
            Fighter f = (Fighter) super.clone();
            f.cd = new HashMap<>(cd);
            f.pack = new LinkedHashMap<>(pack);
            f.dots = new ArrayList<>(dots.size());
            for (Dot d : dots) f.dots.add(d.copy());
            return f;
        } catch (CloneNotSupportedException e) {
            throw new IllegalStateException(e);
        }
    }

    public double res(DamageType type) {
        return res.getOrDefault(type, 0.0);
    }

    public boolean has(String dotKind) {
        for (Dot d : dots) if (d.kind.equals(dotKind)) return true;
        return false;
    }

    /**
     * Whether an art level is reached. Inside an art's hook ({@link #artCtx} set) it's that art's own level; a
     * simulated fighter, with no {@link #arts}, has its art at its layer.
     */
    public boolean learned(int lv) {
        if (artCtx != null && !arts.isEmpty()) return arts.getOrDefault(artCtx, 0) >= lv;
        return level >= lv;
    }

    /** Whether this fighter knows an art at this level or above (Fight's cross-art rules ask this way). */
    public boolean learned(String art, int lv) {
        if (arts.isEmpty()) return kit != null && kit.id().equals(art) && level >= lv;
        return arts.getOrDefault(art, 0) >= lv;
    }

    /** Whether this fighter fights with this art. */
    public boolean hasArt(String art) {
        if (arts.isEmpty()) return kit != null && kit.id().equals(art);
        return arts.containsKey(art);
    }

    /** The art a skill belongs to (for usage counts); a simulated fighter's single kit. */
    public String artOf(Skill s) {
        if (kit instanceof MultiKit m) return m.artOf(s);
        return kit == null ? "?" : kit.id();
    }

    /** Whether a skill can be used at all: learned at its art's level (and, live, in the loadout). */
    public boolean knows(Skill s) {
        if (kit instanceof MultiKit m) return m.knows(this, s);
        return learned(s.level());
    }

    /**
     * A clean copy of a fighter set up for a fight but not yet in one: its own maps (resistances, cooldowns, pack),
     * so a replay starts from the same fighter every time.
     */
    public Fighter fresh() {
        Fighter f = copy();
        f.res = new java.util.EnumMap<>(DamageType.class);
        f.res.putAll(res);
        return f;
    }

    @Override
    public String toString() {
        return name;
    }
}
