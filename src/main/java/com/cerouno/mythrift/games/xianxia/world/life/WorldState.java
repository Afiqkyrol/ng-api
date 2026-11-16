package com.cerouno.mythrift.games.xianxia.world.life;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A world's state column (docs/games/xianxia/16-save-and-data.md): what isn't a row. Grows with later milestones
 * (region controllers, schedules, legacy sites).
 */
public class WorldState {

    /** The starting options waiting to be picked; empty while a life is alive. */
    public List<StartingOption> pendingOptions = new ArrayList<>();
    /** How many rolls the world has made: each action's random source is seeded from the world seed and this count. */
    public long rolls;
    /** World flags that outlive a life (13-events-and-narrator.md). */
    public Map<String, Boolean> flags = new LinkedHashMap<>();
    /** The fight going on, or null. While it's open, only fight moves can be taken (18-ui-screens.md). */
    public com.cerouno.mythrift.games.xianxia.world.explore.OpenFight fight;
    /** The event waiting for a choice, or null. */
    public com.cerouno.mythrift.games.xianxia.world.event.OpenEvent event;
    /** A secret realm run in progress (14-secret-realms.md), or null. */
    public com.cerouno.mythrift.games.xianxia.world.realm.SecretRealms.Run realm;
    /** A lot being bid on at an auction house, or null (29-abodes-founding-and-lords.md, section 4). */
    public com.cerouno.mythrift.games.xianxia.world.item.Auctions.Open auction;
    /** Lots already sold this season, as "season|shop|lot" (to you or to a rival). */
    public java.util.Set<String> auctionSold = new java.util.LinkedHashSet<>();
    /** Spirits remembered by treasures a past life left behind, by item key: they come back when the treasure is found. */
    public java.util.Map<String, com.cerouno.mythrift.games.xianxia.world.item.Spirits.Spirit> spiritMemory = new java.util.LinkedHashMap<>();
    /** The frontier's uncharted exits (null until first needed), and the regions and roads found through them. */
    public List<com.cerouno.mythrift.games.xianxia.world.explore.Frontier.Slot> frontier;
    /** Hidden sites and settlements found while exploring (21-ai-discovery.md). */
    public List<com.cerouno.mythrift.games.xianxia.world.explore.Sites.Site> sites = new ArrayList<>();
    public int nextSite = 1;
    /** The codex (07-death-and-reincarnation.md, Memories): every skill seen used in a fight, kept across lives. */
    public java.util.Set<String> codex = new java.util.LinkedHashSet<>();
    /** Commissions posted in towns (10-crafting.md, Selling and commissions), by region; refreshed when they run out. */
    public List<Commission> commissions = new ArrayList<>();
    /** Sect wars (11-sects-and-factions.md): who fights whom, and until which year; the last year the odds were rolled. */
    public List<War> wars = new ArrayList<>();
    public int warYear;

    public static class War {
        public String a;
        public String b;
        public int startYear;
        public int endYear;
        /** Enemy disciples the player hunted for each side (tilts the outcome). */
        public Map<String, Integer> help = new LinkedHashMap<>();

        public War() {
        }

        public boolean involves(String sect) {
            return sect != null && (sect.equals(a) || sect.equals(b));
        }

        public String enemyOf(String sect) {
            return sect.equals(a) ? b : a;
        }
    }
    public int nextCommission = 1;

    /** An order for crafted goods: deliver {@code count} of {@code item} (at least its grade) by {@code until}, for {@code stones}. */
    public static class Commission {
        public String id;
        public String region;
        public String item;
        public int count;
        public long stones;
        public int until;
        public String from;

        public Commission() {
        }
    }
    /** Continents reached by sea (21-ai-discovery.md, Continents). */
    public List<com.cerouno.mythrift.games.xianxia.world.explore.Frontier.Continent> continents = new ArrayList<>();
    /** Sects founded by the player's lives (29-abodes-founding-and-lords.md, section 2): they outlive their founders. */
    public List<com.cerouno.mythrift.games.xianxia.world.sect.OwnSect> ownSects = new ArrayList<>();
    public int nextOwnSect = 1;
    /** Sects found with discovered regions. */
    public List<com.cerouno.mythrift.games.xianxia.world.sect.Sects.Sect> foundSects = new ArrayList<>();
    /** What each found sect is like, in a line (its card). */
    public Map<String, String> foundSectLines = new LinkedHashMap<>();
    public List<com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.Region> discovered = new ArrayList<>();
    public List<com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog.Road> discoveredRoads = new ArrayList<>();
    /**
     * Who holds each spirit vein (29-abodes-founding-and-lords.md): {@code empty}, {@code npc}, {@code sect:<id>} or
     * {@code you}; a vein not listed is held as its region says ({@code Abodes.holder}).
     */
    public Map<String, String> veinHolders = new LinkedHashMap<>();
    /** Abodes past lives left: their buildings, and the world year someone else takes the vein. */
    public Map<String, OldAbode> oldAbodes = new LinkedHashMap<>();

    public static class OldAbode {
        public int life;
        public Map<String, Integer> buildings = new LinkedHashMap<>();
        public int emptyUntilYear;

        public OldAbode() {
        }
    }

    /** Named NPCs (15-npcs.md). */
    public List<com.cerouno.mythrift.games.xianxia.world.event.Npc> npcs = new ArrayList<>();
    public int nextNpcId = 1;

    // ---- Death and the next life (07-death-and-reincarnation.md) ----

    /** A past life's insight that can be kept: a branch and its old level. */
    public record Insight(String branch, int level) {
    }

    /** The insight the next life starts with, if kept; and the branches the last death offered in its place. */
    public Insight insight;
    public List<Insight> insightOffer = new ArrayList<>();
    /** The Dao Heart the next life starts with: 25% of the last life's. */
    public int daoHeartCarry;
    /** Where past lives left their things (legacy sites). */
    public List<Legacy> legacies = new ArrayList<>();
    /** The last world year whose tick has run. */
    public int tickedYear;

    /** A past life's belongings where it died. {@code looted}: someone got there first; {@code found}: this site is done. */
    public static class Legacy {
        public int life;
        public String region;
        public Map<String, Integer> items = new LinkedHashMap<>();
        public long stones;
        public boolean looted;
        public boolean found;

        public Legacy() {
        }
    }

    public WorldState() {
    }
}
