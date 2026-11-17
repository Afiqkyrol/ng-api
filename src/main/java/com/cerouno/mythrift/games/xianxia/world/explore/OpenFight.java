package com.cerouno.mythrift.games.xianxia.world.explore;

import com.cerouno.mythrift.games.xianxia.battle5.LiveFight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A fight in progress, kept in the world's state (docs/games/xianxia/16-save-and-data.md, "Fights by replay"): its seed,
 * every fighter as it came in ({@link LiveFights.Spec}) and the player's moves so far. battle5 rebuilds the fight from
 * these and replays it on every request ({@link LiveFights#setup}; 30-engine-switch.md, stage 4).
 */
public class OpenFight {

    /** One enemy as spawned: its template, its level, the family material it leaves (or null) and what it fights as. */
    public record Enemy(String template, Bestiary.Kind kind, int level, String drop, LiveFights.Spec spec) {
    }

    /** A companion as it came into the fight: its NPC, what it fights as and its stance (fixed, so every replay is the same). */
    public record Companion(int npcId, int level, LiveFights.Spec spec, String stance, boolean guardian) {
        public Companion(int npcId, int level, LiveFights.Spec spec, String stance) {
            this(npcId, level, spec, stance, false);
        }
    }

    /** The companions fighting beside the player, after it in the fighter list. */
    public List<Companion> companions = new ArrayList<>();

    public long seed;
    /** "Three Grey Wolves", for the scene text. */
    public String label;
    public boolean elite;
    public String region;
    public int startedDay;
    /** The player as they came in (attributes with any injury applied, arts, loadout, gear): replays never depend on later changes. */
    public LiveFights.Spec player;
    /** The fight items the player carried in (key → count), fixed when it opened so every replay is the same. */
    public Map<String, Integer> pack = new java.util.LinkedHashMap<>();
    public List<Enemy> enemies = new ArrayList<>();
    /** The player's moves so far, in battle5's form; targets are fighter indexes (the player 0, then companions, then enemies). */
    public List<LiveFight.Move> moves = new ArrayList<>();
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
    /** A Region Lord challenged (29-abodes-founding-and-lords.md, section 5): the region whose lord it is. */
    public String lordRegion;
    /** A patrol of a lord's men in a contested region. */
    public boolean patrol;
    /** The seizure is for a founded sect's new seat (a relocation), not an abode. */
    public boolean relocate;
    /** A rival's duel: the rival's NPC id. */
    public Integer rivalId;
    /** A rival from the auction waiting outside to rob you: its NPC and the lot it wants. */
    public Integer robberId;
    public String robberLot;
    /** A past-life enemy who recognised you and came to kill you. */
    public Integer hunterId;
    /** A boss fight: the first enemy is a boss (a higher cultivator by its level, never a stat multiplier; 05-combat.md, Enemies). */
    public boolean boss;
    /**
     * The enemies' HP share when they couldn't be set far enough below a low-level player (0 or 1: full). A group belongs
     * a few layers below you, which can't happen at layer 1, so a new life met equals; this makes up the gap.
     */
    public double enemyHp;
    /** A close companion or a Kindred spirit saw the ambush coming: no surprise, and your side acts first in the first round. */
    public boolean warned;
    /** A companion's personal quest: the companion whose foe this is (a HUNT quest). */
    public Integer questNpc;
    /** A sect contest's round (1-3), or 0. */
    public int contestRound;

    public OpenFight() {
    }
}
