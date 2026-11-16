package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle.engine.Move;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * A fight in progress, kept in the world's state (docs/games/xianxia/16-save-and-data.md, "Fights by replay"): its seed,
 * its setup and the player's moves so far. The battle is rebuilt from these and replayed on every request.
 */
public class OpenFight {

    /** One enemy as spawned: its template, its level, the family material it leaves (or null) and its build. */
    public record Enemy(String template, Bestiary.Kind kind, int level, String drop, Build build) {
    }

    /** A companion as it came into the fight: its NPC, build and stance (fixed, so every replay is the same). */
    public record Companion(int npcId, int level, Build build, String stance) {
    }

    /** The companions fighting beside the player, after it in the fighter list. */
    public List<Companion> companions = new ArrayList<>();

    public long seed;
    /** "Three Grey Wolves", for the scene text. */
    public String label;
    public boolean elite;
    public String region;
    public int startedDay;
    /** The player's build, bonus stats and injury factor when the fight began: the replay never depends on later changes. */
    public Build player;
    /** The fight items the player carried in (key → count), fixed when it opened so every replay is the same. */
    public Map<String, Integer> pack = new java.util.LinkedHashMap<>();
    /** The player's free stat points placed by hand, when they are; null when they follow the focus. */
    public Map<Stat, Integer> placed;
    public Map<Stat, Integer> bonusStats = new EnumMap<>(Stat.class);
    public double statFactor = 1;
    public List<Enemy> enemies = new ArrayList<>();
    public List<Move> moves = new ArrayList<>();
    /** When the fight broke out on a road: where the road leads and the days of it left. */
    public String travelTo;
    public int travelDaysLeft;
    /** When an event started the fight: the event, the choice and whether its check passed, and its NPCs by role. */
    public String eventId;
    public String choiceId;
    public boolean eventSuccess;
    public Map<String, Integer> eventRoles = new java.util.LinkedHashMap<>();
    /** The share of HP the player starts the fight without (ambushed in the night). */
    public double hurt;
    /** A death fight: no fleeing, and losing ends the life unless an escape saves it. */
    public boolean deathFight;
    /** A killer's fight (some enemies, from realm 2): fleeing is allowed, but losing is death, as in a death fight. */
    public boolean lethal;
    /** A tribulation: the root breaking through and the level it reaches when the lightning is survived. */
    public String tribulationRoot;
    public int tribulationLevel;
    /** The last tribulation at Heaven's Rift: surviving it ends the life in Ascension. */
    public boolean ascension;
    /** A fight inside a secret realm: losing throws you out with half of what you found. */
    public boolean inRealm;
    /** A site's guardian: winning opens its treasure. */
    public String siteId;
    /** A fight to seize this spirit vein for an abode (29-abodes-founding-and-lords.md). */
    public String abodeVein;
    /** A rival's duel: the rival's NPC id. */
    public Integer rivalId;
    /** A past-life enemy who recognised you and came to kill you. */
    public Integer hunterId;
    /** A boss fight: the first enemy is a boss (resists stuns, BOSS_HP × its HP; 05-combat.md, Encounters). */
    public boolean boss;
    /**
     * The enemies' HP share when they couldn't be set far enough below a low-level player (0 or 1: full). A group belongs
     * a few layers below you, which can't happen at layer 1, so a new life met equals; this makes up the gap.
     */
    public double enemyHp;
    /** A sect contest's round (1-3), or 0. */
    public int contestRound;
    /** What the player's gear added when the fight began (09-items-and-equipment.md). */
    public Map<com.cerouno.mythrift.games.xianxia.battle.model.AttackType, Integer> gearAttack = new java.util.EnumMap<>(com.cerouno.mythrift.games.xianxia.battle.model.AttackType.class);
    public int gearPhysDef;
    public int gearSpellDef;
    /** The player's equipped weapon when the fight began (its kind and attack), or null for bare hands. */
    public String weaponName;
    public com.cerouno.mythrift.games.xianxia.battle.model.AttackType weaponAttack;
    /** The bonuses of the gear worn when the fight began, as passives. */
    public List<com.cerouno.mythrift.games.xianxia.battle.content.Passive> gearPassives = new ArrayList<>();

    public OpenFight() {
    }
}
