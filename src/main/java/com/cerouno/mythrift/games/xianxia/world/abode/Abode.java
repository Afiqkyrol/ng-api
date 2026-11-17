package com.cerouno.mythrift.games.xianxia.world.abode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A life's cave abode on a spirit vein (29-abodes-founding-and-lords.md, section 1), kept on the character sheet: one
 * per life. Saved as JSON with the sheet.
 */
public class Abode {

    /** The vein's id: {@code region:<id>} or {@code site:<id>}. */
    public String vein;
    public String region;
    public String name;
    public Abodes.Grade grade;
    public int tier;
    public int claimedDay;
    /** The sect this abode is the seat of: its yield goes to the sect treasury instead of the bank. */
    public String seatOf;
    /** The yield and the garden are counted up to this day (whole months). */
    public int yieldDay;
    /** Its keeper's Earth root: the vein yields this much more (SpiritRoots.mineYield; set as it's counted). */
    public double rootYield = 1;
    /** Stones the vein has given and nobody has collected. */
    public double banked;
    /** What the Herb Garden has grown, waiting to be collected. */
    public Map<String, Integer> stock = new LinkedHashMap<>();
    /** Building (enum name) → level. */
    public Map<String, Integer> buildings = new LinkedHashMap<>();
    /** Building → the day it's ready (built or repaired). */
    public Map<String, Integer> readyDay = new LinkedHashMap<>();
    /** The last world year the raids were rolled for. */
    public int raidYear;
    /** The latest raid news, newest first (at most 10). */
    public List<String> log = new ArrayList<>();

    public Abode() {
    }
}
