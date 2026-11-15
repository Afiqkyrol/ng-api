package com.cerouno.mythrift.games.xianxia.grid;

import com.cerouno.mythrift.games.xianxia.battle.model.AttackType;
import com.cerouno.mythrift.games.xianxia.battle.model.Element;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A fighter on the board: its numbers (from the stat profile), where it stands, its AP, statuses and cooldowns. */
public final class GFighter {

    public enum Ai {
        /** The player clicks for it. */
        PLAYER,
        /** Closes in and hits (boars, wolves, swordsmen, a spear ally). */
        CHARGER,
        /** Keeps its distance and shoots (archers, casters). */
        SKIRMISHER,
        /** Stands still and does nothing (a training dummy). */
        DUMMY
    }

    public enum Status { WET, SLOWED, ROOTED, BURN, SPEAR_WALL, BARRIER, AFTERIMAGE }

    public final int id;
    public final String name;
    /** 0: the player's side; 1: the enemy's. */
    public final int side;
    public final Ai ai;
    /** How the AI plays this fighter when it plays a player-controlled one (AI vs AI, or "play my turn"). */
    public Ai style = Ai.SKIRMISHER;
    public final String weapon;
    public final Element element;
    /** Art levels: "water", "spear", "lightning". */
    public final Map<String, Integer> arts;
    public final List<String> skills;

    public Pos pos;
    public int hp;
    public final int maxHp;
    /** Protective Qi (02-stats.md): absorbs before HP. */
    public int barrier;
    public final int maxBarrier;
    public final Map<AttackType, Integer> attack;
    public final int physDef;
    public final int spellDef;
    public final double crit;
    /** The dodge reaction's chance (05-combat.md, Reactions). */
    public final double dodge;
    public final int apPerTurn;
    public final double initiative;

    public int ap;
    /** AP kept at the end of the turn: dodges and opportunity strikes in the enemies' turns. */
    public int reactionAp;
    /** AP lost at the start of the next turn: Paralyze (at most 2 a turn) and Knocked down. */
    public int paralyzeLoss;
    public int knockLoss;
    public final Map<Status, Integer> status = new EnumMap<>(Status.class);
    public int burnPower;
    /** Lightning Barrier: hits left. */
    public int barrierHits;
    public final Map<String, Integer> cooldowns = new LinkedHashMap<>();
    /** Free steps through water used this turn (Flowing Steps). */
    public int freeWaterSteps;
    /** Spear Wall: enemies already struck by it. */
    public final Set<Integer> wallStruck = new HashSet<>();
    /** Where the other side last saw it (the faded marker). */
    public Pos lastSeen;
    /** It attacked this round: tall grass no longer hides it. */
    public boolean revealed;

    public GFighter(int id, String name, int side, Ai ai, String weapon, Element element, Map<String, Integer> arts,
                    List<String> skills, Pos pos, int maxHp, int maxBarrier, Map<AttackType, Integer> attack, int physDef,
                    int spellDef, double crit, double dodge, int apPerTurn, double initiative) {
        this.id = id;
        this.name = name;
        this.side = side;
        this.ai = ai;
        this.weapon = weapon;
        this.element = element;
        this.arts = Map.copyOf(arts);
        this.skills = List.copyOf(skills);
        this.pos = pos;
        this.maxHp = maxHp;
        this.hp = maxHp;
        this.maxBarrier = maxBarrier;
        this.barrier = maxBarrier;
        this.attack = new EnumMap<>(attack);
        this.physDef = physDef;
        this.spellDef = spellDef;
        this.crit = crit;
        this.dodge = dodge;
        this.apPerTurn = apPerTurn;
        this.initiative = initiative;
    }

    /** The role the AI plays it in: its own, or for the player's fighter, its style. */
    public Ai role() {
        return ai == Ai.PLAYER ? style : ai;
    }

    public boolean alive() {
        return hp > 0;
    }

    public int art(String art) {
        return arts.getOrDefault(art, 0);
    }

    public boolean has(Status s) {
        return status.getOrDefault(s, 0) > 0;
    }

    public int attack(AttackType type) {
        return attack.getOrDefault(type, 0);
    }

    /** Water Lv 10, Flowing Steps: water, steam and electrified water don't wet or hurt you. */
    public boolean flowing() {
        return art("water") >= 10;
    }

    /** Lightning Lv 10, Storm Conduit: electrified water and steam don't hurt or Paralyze you. */
    public boolean conduit() {
        return art("lightning") >= 10;
    }
}
