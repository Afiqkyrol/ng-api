package com.cerouno.mythrift.games.xianxia.world.narrate;

import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;

import java.util.List;
import java.util.Set;

/**
 * The narrator's prompts (docs/games/xianxia/13-events-and-narrator.md, "When the AI is called", "What the narrator
 * receives", "Narrator rules"; 20-setting-and-tone.md, "Prose and narrator voice"). The engine has already decided what
 * happened; the narrator only writes it. Pure text building: the caller calls the model and saves the result.
 */
public final class Narrator {

    private Narrator() {
    }

    public static final String ROLE = "xianxia.narrator";

    /** Scene kinds the narrator writes; an elite fight too (see {@link #narratable}). */
    private static final Set<String> NARRATED = Set.of("CHOICE", "BREAKTHROUGH", "DEATH");

    /** Whether a scene is one the narrator writes: an event's outcome, a major breakthrough, a death, an elite fight. */
    public static boolean narratable(String kind, boolean eliteFight) {
        return NARRATED.contains(kind) || ("FIGHT".equals(kind) && eliteFight);
    }

    public static final String SYSTEM = """
            You are the narrator of a xianxia cultivation game set on the Broken Sky Continent, in the Decline: three \
            thousand years after the Sky War broke the heavens, Qi is thinning and the great sects are old. You write one \
            short scene at a time for the player, from the result the game engine has already decided.

            The result is fixed:
            - Narrate exactly the engine result. Never change an outcome, a check, a fight's winner or who lives.
            - Never add items, spirit stones, cultivation, injuries, deaths, techniques or people that aren't in the result \
            or the cards you are given. Never name a technique the character doesn't have.
            - Never speak or act for the player beyond the choice they made. End where the player can act again, \
            without asking the player anything.
            - "Just before" is context only: never retell it or carry its details into this scene.
            - When a choice starts a fight, the fight hasn't happened yet: end as it begins, without saying who wins.
            - People act by their cards and facts: a grudge shows, a debt is remembered, a stranger who helps probably \
            wants something.

            The voice (follow it closely):
            - Second person and past tense throughout, even for the moment a fight begins. English. Short and restrained: two to four sentences for a small scene, up to six \
            for a big one. Never more than 120 words.
            - Cold, not cruel: state violence plainly and move on; no gore lingered on. Nothing sexual.
            - Concrete senses, few adjectives. Show strength by how others react. Let time be felt.
            - Genre terms used plainly: dantian, meridians, Qi, spirit stones, Divine Sense, Dao Heart, senior brother.
            - No game words: never "HP", "stats", "level", "layer up", "check", percentages or numbers of points, and \
            never say how many stones, items or days: "a few stones", not "four". Realm \
            names (Qi Condensation, Foundation Establishment, Core Formation; Skin Tempering, Bone Forging, Marrow \
            Washing) are fine.
            - Never tell the player what to feel; describe what makes them feel it.
            - The world is cold, talent isn't destiny, heaven is not your friend, karma comes back, treasure brings \
            death, time takes everything, ruthlessness has a price. Not grimdark for its own sake, not comedic, not a \
            power fantasy.

            Example of the voice:
            Three of them came out of the reeds, and only one ran back in. You didn't chase him. That was a mistake \
            you'd think about later.

            Write only the scene's prose: no title, no lists, no notes.""";

    /**
     * The scene's prompt: the character card, the region, the people in it, the last scenes and the engine result.
     *
     * @param setup        an event's hand-written summary, for an event outcome, or null
     * @param result       the engine's plain-text result line: what happened, exactly
     * @param recentScenes the scenes just before, oldest first
     */
    public static String prompt(CharacterSheet sheet, int day, String regionName, String regionLine, List<Npc> people,
                                List<String> recentScenes, String kind, String setup, String result) {
        return prompt(sheet, day, regionName, regionLine, people, recentScenes, kind, setup, result, false, null);
    }

    /**
     * @param startsFight the choice starts a fight, still to be played
     * @param afterFight  for an event's outcome after its fight: how the fight ended (PLAYER_WIN, ENEMY_WIN…), else null
     */
    public static String prompt(CharacterSheet sheet, int day, String regionName, String regionLine, List<Npc> people,
                                List<String> recentScenes, String kind, String setup, String rawResult, boolean startsFight,
                                String afterFight) {
        String result = clean(rawResult);
        StringBuilder p = new StringBuilder();
        p.append("WHEN: ").append(PlainText.date(day)).append(".\n\n");
        p.append("THE CHARACTER (the player): ").append(sheet.name).append(", age ").append(Cultivation.age(sheet, day)).append(". ")
                .append(Realms.display(sheet.qi(), sheet.body())).append(".");
        List<String> branches = sheet.levels.entrySet().stream()
                .filter(e -> !e.getKey().equals(Realms.QI) && !e.getKey().equals(Realms.BODY) && e.getValue() > 0)
                .map(e -> PlainText.label(e.getKey())).toList();
        if (!branches.isEmpty()) p.append(" Practises ").append(String.join(", ", branches)).append(".");
        if (sheet.sect != null) p.append(" A disciple of the ").append(PlainText.label(sheet.sect)).append(".");
        if (sheet.karma >= 10) p.append(" Known for kindness.");
        if (sheet.karma <= -10) p.append(" Has blood on their hands.");
        if (sheet.injuredOn(day)) p.append(" Carrying a ").append(sheet.injury.label().toLowerCase()).append(" injury.");
        p.append("\n\n");
        if (regionName != null) p.append("WHERE: ").append(regionName).append(". ").append(regionLine == null ? "" : regionLine).append("\n\n");
        if (people != null && !people.isEmpty()) {
            p.append("PEOPLE IN THE SCENE:\n");
            for (Npc npc : people) {
                p.append("- ").append(npc.name).append(" (").append(npc.kind).append(", ").append(npc.gender).append(")");
                List<String> facts = npc.facts.stream().filter(f -> !f.equals("met")).map(f -> f.replace('_', ' ')).toList();
                p.append(facts.isEmpty() ? (npc.facts.contains("met") ? ": has met the player before" : ": a stranger")
                        : ": " + String.join(", ", facts) + " (toward the player)");
                if (!npc.traits.isEmpty()) p.append("; ").append(String.join(" and ", npc.traits));
                if (npc.goal != null) p.append("; wants to ").append(npc.goal);
                p.append("\n");
            }
            p.append("\n");
        }
        if (recentScenes != null && !recentScenes.isEmpty()) {
            p.append("JUST BEFORE:\n");
            for (String s : recentScenes) p.append("- ").append(s.replace('\n', ' ')).append("\n");
            p.append("\n");
        }
        switch (kind) {
            case "CHOICE" -> {
                if (setup != null) p.append("THE SITUATION: ").append(setup).append("\n\n");
                if (afterFight != null) {
                    p.append("THE FIGHT HAS JUST ENDED: ").append(fightEnd(afterFight)).append("\n");
                    p.append("WHAT CAME OF IT (exact):\n").append(result).append("\n\n");
                    p.append("Write the aftermath: what this outcome means now. Don't replay the fight.");
                } else if (startsFight) {
                    p.append("WHAT THE PLAYER CHOSE (exact):\n").append(result).append("\n\n");
                    p.append("This choice starts a fight that hasn't been fought yet. Write up to the moment it begins and stop: ")
                            .append("no blows landed, no winner. Past tense: \"The wolf crouched\", not \"The wolf crouches\".");
                } else {
                    p.append("WHAT THE PLAYER CHOSE AND WHAT CAME OF IT (exact):\n").append(result).append("\n\n");
                    p.append("Write the scene of this choice and its outcome.");
                }
            }
            case "BREAKTHROUGH" -> p.append("A MAJOR BREAKTHROUGH, AND HOW IT WENT (exact):\n").append(result)
                    .append("\n\nWrite the breakthrough: the attempt in the body and the meridians, and its result.");
            case "DEATH" -> p.append("THE CHARACTER'S DEATH (exact):\n").append(result)
                    .append("\n\nWrite the end of this life, quietly. The Wheel turns; do not describe the next life.");
            case "FIGHT" -> p.append("A HARD FIGHT, AND ITS RESULT (exact):\n").append(result)
                    .append("\n\nWrite the fight's end and what it left behind, in a few sentences.");
            default -> p.append("WHAT HAPPENED (exact):\n").append(result).append("\n\nWrite it as a short scene.");
        }
        return p.toString();
    }

    private static String fightEnd(String outcome) {
        return switch (outcome) {
            case "PLAYER_WIN" -> "the player won.";
            case "ENEMY_FLED" -> "the enemies broke and ran.";
            case "ENEMY_WIN" -> "the player lost and was left on the ground.";
            case "PLAYER_FLED" -> "the player got away.";
            default -> "neither side could finish it.";
        };
    }

    /**
     * The engine's line without what's meant for the UI: hints about panels, and a check's numbers (kept as whether it
     * worked).
     */
    static String clean(String result) {
        if (result == null) return "";
        return result
                .replaceAll(" ?Spend branch points on [^.]+ from your character panel\\.", "")
                .replaceAll("\\(([A-Za-z ]+) check, \\d+%: success\\)", "(it worked)")
                .replaceAll("\\(([A-Za-z ]+) check, \\d+%: failure\\)", "(it didn't work)")
                .trim();
    }
}
