package com.cerouno.mythrift.games.ng.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Which limbs and eyes someone has lost, and what that costs them. Kept as text such as "right arm:cut off,left eye:put out". The right
 * arm is the weapon arm, so "its sword arm" and a plain "its arm" both mean it. A lost eye is blind for good: one costs aim, both leave
 * them blind.
 */
public final class Limbs {

    /** A blow, or several on the same limb, has to do this share of the enemy's full health to take the limb. */
    public static final int TAKEN_AT_PERCENT = 20;
    /** Aiming at a limb instead of the body is harder to land. */
    public static final int AIM_PENALTY = 15;
    public static final int EASIER_TO_HIT_PER_LIMB = 15;
    public static final int EASIER_TO_HIT_MAX = 30;

    public static final String CUT_OFF = "cut off";
    public static final String SHATTERED = "shattered";
    public static final String CRUSHED = "crushed";
    public static final String RUINED = "ruined";
    public static final String PUT_OUT = "put out";
    public static final String BURNED_OUT = "burned out";

    /** One eye gone: it misjudges distance. Both: it's blind, as the Blind status but for good. */
    public static final int ONE_EYE_HIT_PENALTY = 15;
    public static final int BLIND_HIT_PENALTY = 30;
    /** Something that can't see a blow coming can't get out of its way. */
    public static final int BLIND_EASIER_TO_HIT = 15;

    private static final Pattern HAND = word("hands?|wrists?|fingers?|claws?|paws?");
    private static final Pattern ARM = word("(fore)?arms?|elbows?");
    private static final Pattern FOOT = word("foot|feet|ankles?|hoof|hooves");
    private static final Pattern LEG = word("(fore|hind)?legs?|thighs?|knees?|shins?|calf|calves|hamstrings?");
    private static final Pattern WING = word("wings?");
    private static final Pattern TAIL = word("tails?");
    private static final Pattern TENTACLE = word("tentacles?");
    private static final Pattern EYE = word("eyes?|eyeballs?|eye sockets?");
    private static final Pattern LEFT = word("left|shield");
    private static final Pattern RIGHT = word("right|sword|axe|weapon|blade|main|spear|club|mace|knife");
    /** Nothing to cut off these, whatever the player or the intent parser says. */
    private static final Pattern FORMLESS = word("slimes?|oozes?|jell(y|ies)|blobs?|wisps?|ghosts?|spirits?|shades?|phantoms?|wraiths?|elementals?");

    private Limbs() {
    }

    private static Pattern word(String words) {
        return Pattern.compile("\\b(" + words + ")\\b", Pattern.CASE_INSENSITIVE);
    }

    public static boolean isLimb(String aimed) {
        return aimed != null && noun(aimed) != null;
    }

    public static boolean isFormless(String monsterName) {
        return monsterName != null && FORMLESS.matcher(monsterName).find();
    }

    /** The word for the limb, or null if this isn't one. */
    private static String noun(String aimed) {
        if (ARM.matcher(aimed).find() && !HAND.matcher(aimed).find()) return "arm";
        if (HAND.matcher(aimed).find()) return "hand";
        if (FOOT.matcher(aimed).find()) return "foot";
        if (LEG.matcher(aimed).find()) return "leg";
        if (WING.matcher(aimed).find()) return "wing";
        if (TAIL.matcher(aimed).find()) return "tail";
        if (TENTACLE.matcher(aimed).find()) return "tentacle";
        if (EYE.matcher(aimed).find()) return "eye";
        return null;
    }

    /** The limb a blow aimed like this goes for, such as "right arm". Null if it isn't a limb, or that limb is already gone. */
    public static String choose(String aimed, String injuries) {
        if (!isLimb(aimed)) return null;
        String noun = noun(aimed);
        if (noun.equals("tail") || noun.equals("tentacle")) return taken(injuries, noun) ? null : noun;
        List<String> sides = LEFT.matcher(aimed).find() ? List.of("left") : RIGHT.matcher(aimed).find() ? List.of("right") : List.of("right", "left");
        for (String side : sides) {
            String limb = side + " " + noun;
            if (!taken(injuries, limb)) return limb;
        }
        return null;
    }

    /** A hand is on an arm: without the arm there's no hand to take, and without the hand the arm is no use. */
    private static String slot(String limb) {
        return limb.replace("hand", "arm").replace("foot", "leg");
    }

    private static boolean taken(String injuries, String limb) {
        return entries(injuries).stream().anyMatch(e -> slot(partOf(e)).equals(slot(limb)));
    }

    private static List<String> entries(String injuries) {
        return injuries == null || injuries.isBlank() ? List.of() : Arrays.asList(injuries.split(","));
    }

    private static String partOf(String entry) {
        return entry.split(":")[0];
    }

    public static boolean any(String injuries) {
        return !entries(injuries).isEmpty();
    }

    public static String add(String injuries, String limb, String how) {
        List<String> all = new ArrayList<>(entries(injuries));
        all.add(limb + ":" + how);
        return String.join(",", all);
    }

    /** For the story: "right arm cut off, left leg crushed". */
    public static String describe(String injuries) {
        return String.join(", ", entries(injuries).stream().map(e -> e.replace(":", " ")).toList());
    }

    public static boolean isEye(String limb) {
        return limb != null && limb.endsWith("eye");
    }

    private static long eyesLost(String injuries) {
        return entries(injuries).stream().filter(e -> isEye(partOf(e))).count();
    }

    public static boolean blind(String injuries) {
        return eyesLost(injuries) >= 2;
    }

    /** How much worse they aim for the eyes they've lost. */
    public static int hitPenalty(String injuries) {
        long eyes = eyesLost(injuries);
        return eyes >= 2 ? BLIND_HIT_PENALTY : eyes == 1 ? ONE_EYE_HIT_PENALTY : 0;
    }

    public static boolean isWeaponArm(String limb) {
        return slot(limb).equals("right arm");
    }

    public static boolean lostWeaponArm(String injuries) {
        return entries(injuries).stream().anyMatch(e -> isWeaponArm(partOf(e)));
    }

    /** What's left of someone's blows. */
    public static double attackMultiplier(String injuries) {
        double multiplier = 1.0;
        for (String entry : entries(injuries)) {
            String limb = slot(partOf(entry));
            if (limb.equals("right arm")) multiplier *= 0.5;
            else if (limb.equals("left arm")) multiplier *= 0.8;
            else if (limb.equals("tentacle")) multiplier *= 0.7;
            else if (limb.equals("tail")) multiplier *= 0.9;
        }
        return multiplier;
    }

    private static boolean carriesThem(String limb) {
        return limb.endsWith("leg") || limb.endsWith("wing");
    }

    /** Without a leg or a wing, there's no dodging. */
    public static int easierToHit(String injuries) {
        long lost = entries(injuries).stream().filter(e -> carriesThem(slot(partOf(e)))).count();
        return (int) Math.min(EASIER_TO_HIT_MAX, lost * EASIER_TO_HIT_PER_LIMB + (blind(injuries) ? BLIND_EASIER_TO_HIT : 0));
    }

    /** Without a leg or a wing there's no running, and nobody blind gets far either. */
    public static boolean canRun(String injuries) {
        return entries(injuries).stream().noneMatch(e -> carriesThem(slot(partOf(e)))) && !blind(injuries);
    }

    /** What the loss means from here on, in words the scene can show. */
    public static String cost(String limb) {
        if (isEye(limb)) return "From now on it sees only on one side and misjudges every distance. If both eyes are gone, it is blind for good.";
        String slot = slot(limb);
        if (isWeaponArm(limb)) return "Any weapon held in it is dropped, and from now on the blows are far weaker.";
        if (slot.equals("left arm")) return "From now on no shield can be held, and nothing can be gripped with two hands.";
        if (slot.endsWith("leg")) return "From now on there's no running, and no getting out of the way of a blow.";
        if (slot.endsWith("wing")) return "From now on there's no flying, and no getting out of the way of a blow.";
        return "From now on it can't be used.";
    }

    /** How the limb looks once it has happened. */
    public static String result(String limb, String how) {
        return switch (how) {
            case PUT_OUT -> "is put out: it will never see again";
            case BURNED_OUT -> "is burned out of its socket: it will never see again";
            case CUT_OFF -> "comes right off and falls away from the body";
            case SHATTERED -> "is shattered, and what's left of it hangs useless";
            case RUINED -> "is burned or blasted past any use";
            default -> "is crushed: it's still attached, but it will never work again";
        };
    }
}
