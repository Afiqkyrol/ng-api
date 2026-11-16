package com.cerouno.mythrift.games.xianxia.world.sect;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A sect a player founded (29-abodes-founding-and-lords.md, section 2), kept in the world's state: it outlives its
 * founder and goes on as an NPC sect. The game knows it as an ordinary sect too ({@link OwnSects#asSect}). Saved as JSON.
 */
public class OwnSect {

    public String id;
    public String name;
    public String region;
    /** The seat's vein id ({@code region:<id>} or {@code site:<id>}). */
    public String vein;
    public int tier;
    /** The life that founded it, and whether that founder still lives (a dead founder's sect runs itself). */
    public int founderLife;
    public boolean founderAlive = true;
    /** The disciple who leads it once the founder is gone (an NPC id), or 0. */
    public int leader;
    public int foundedDay;
    public OwnSects.Grade grade = OwnSects.Grade.MINOR;
    public int reputation;
    /** Righteous, neutral or demonic, from the founder's karma when founded. */
    public String alignment;
    /** The arts it teaches: the founding art, and a second with a Scripture Pavilion. */
    public List<String> arts = new ArrayList<>();
    /** Stones in the treasury; below 0 is debt, paid first next month. */
    public double treasury;
    /** Stipends paid at this share of the table: 0.5 (low), 1 (normal) or 1.5 (generous): the stipend dial. */
    public double stipendShare = 1;
    /** The vein split (Sect v2): % to the founder's tithe, the treasury, and the disciples' cultivation; they sum to 100. */
    public int tithePct = 40, treasuryPct = 40, disciplesPct = 20;
    /** How many disciples the founder wants at each post (a building's name, or WAR for the war party); placed by the game. */
    public Map<String, Integer> posts = new LinkedHashMap<>();
    /** The Elder heading each hall (building name → NPC id). */
    public Map<String, Integer> heads = new LinkedHashMap<>();
    /** The Training Hall's limit the founder holds disciples to (a realm, 1–6; 0: the hall's full level). */
    public int trainingHold;
    /** What the Pill Hall and the Forge do with what they make: SELL, FEED (pills) or ARM (gear). */
    public String pillUse = "SELL", forgeUse = "SELL";
    /** The sect's storehouse: herbs, ore and goods by item key; gear given to disciples (the armoury). */
    public Map<String, Integer> stock = new LinkedHashMap<>();
    public int armoury;
    /** Relocation: the vein the sect is moving to, and the day it arrives (0: not moving). */
    public String transitTo;
    public int transitUntil;
    /** Last month's works, for the view: each building's output, and what the halls made. */
    public Map<String, Long> lastWorks = new LinkedHashMap<>();
    public List<String> lastMade = new ArrayList<>();
    /** The last war's champion duels, as lines. */
    public List<String> duels = new ArrayList<>();
    /** Sect v2 data format (v1 sects are migrated once). */
    public int version;
    /** The tithe waiting for the founder (paid out by the service), missions' stones this month, pills fed this month (value), the Arena's talent for the next rite. */
    public double titheDue;
    public double missionStones;
    public double fedValue;
    public boolean arenaTalent;
    /** Last month's ledger: vein, tithe, to disciples, fields, mine, halls, bought, missions, stipends, net. */
    public double[] lastLedger;
    /** Buildings (enum name) → 1 when built; the day each is ready (built or repaired). */
    public Map<String, Integer> buildings = new LinkedHashMap<>();
    public Map<String, Integer> readyDay = new LinkedHashMap<>();
    public List<Disciple> disciples = new ArrayList<>();
    /** Candidates from the last recruiting rite (NPC ids), and the day the next rite may be held. */
    public List<Integer> candidates = new ArrayList<>();
    public int recruitDay;
    public List<Posted> missions = new ArrayList<>();
    public int nextMission = 1;
    /** Months are counted up to this day; years up to this one. */
    public int monthDay;
    public int year;
    /** Wars it has won, and sects it took a vein from (they may come for it). */
    public int warsWon;
    public List<String> grudges = new ArrayList<>();
    /** This year's happenings, and last year's report. */
    public List<String> yearLog = new ArrayList<>();
    public List<String> report = new ArrayList<>();

    public OwnSect() {
    }

    /** A disciple: an NPC, its rank, until when it's injured, and the mission it's on (or null). */
    public static class Disciple {
        public int npc;
        public Sects.Rank rank = Sects.Rank.OUTER;
        public int injuredUntil;
        public String mission;
        public int joinedDay;
        /** Where the game placed it this month: a building's name, WAR, HEAD:<building>, or null (idle). */
        public String post;

        public Disciple() {
        }
    }

    /** A mission posted on the seat's board: its kind, danger, level, pay and deadline, and who took it. */
    public static class Posted {
        public String id;
        public Sects.MissionType type;
        public OwnSects.Danger danger;
        public int tier;
        public int level;
        public int contribution;
        public long stones;
        public int postedDay;
        public int deadline;
        public int disciple;

        public Posted() {
        }
    }
}
