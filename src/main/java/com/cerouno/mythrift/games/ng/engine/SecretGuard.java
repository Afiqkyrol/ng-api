package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;
import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.games.ng.entity.DtCharacterPower;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The avatar's gift and soul weapon stay secret until the player chooses to reveal them by saying so. A narrator rule alone doesn't hold
 * this: "tell her everything" has been written as a full confession. So the game checks what's spoken in each scene.
 */
@Component
public class SecretGuard {

    public static final String KEEP_THE_SECRET = "The player didn't name the avatar's powers or say where their weapon comes from, so the avatar doesn't reveal them. "
            + "They explain only what an onlooker could see and why they did it, in their own manner. If they haven't given their name, nobody says it: people call them stranger or something like it.";

    private static final String REVEALED = "secret_told:";
    public static final String AVATAR_NAME_TOLD = REVEALED + "avatar_name";
    private static final String SOUL_WEAPON = "soul_weapon";
    private static final Pattern TIME_STOP_WORDS = Pattern.compile(
            "\\b(time stop|stop(s|ped|ping)? time|fr(ee|o)z(e|es|ing|en)? time|time (stood|stands|stopped|stops) still)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern SOUL_WEAPON_WORDS = Pattern.compile(
            "\\b(inside me|within me|in my chest|(in|from) my soul|soul[- ]bound)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern TELLS = Pattern.compile("\\b(tell|tells|explain|explains|reveal|reveals|admit|admits|confess|confesses|show|shows|say|says)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ALL_SECRETS = Pattern.compile("\\b(powers?|abilit(y|ies)|gift|skills?|secrets?)\\b", Pattern.CASE_INSENSITIVE);
    /** Pressing someone about how they did what they did, which they've every right not to explain. */
    private static final Pattern PRESSING = Pattern.compile(
            "\\b(how did you|how you (did|got|moved?|crossed)|how do you (do|move)|where did you learn|tell (me|us) how|tell (me|us) what you|(not|isn'?t) an answer|what are you[?!]|what was that\\b|your (full )?name, and where|account for you|where did you come from|where you came from|(ask|asking) (you )?how|who taught you|when did you (cross|get|move|come)|explain (that|this|yourself|how)|how you crossed|you crossed|tell me again how|how you came to be|where (that|the) \\w+ came from)", Pattern.CASE_INSENSITIVE);
    /** The first time is fair: anyone would ask. After that they let it go for this many turns. */
    private static final int TURNS_BEFORE_ASKING_AGAIN = 25;
    private static final String ASKED_AT_TURN = "asked_about_powers_turn";
    public static final String STOP_PRESSING = "Somebody has already asked the avatar how they do what they do, so nobody asks again, presses or says it isn't an answer. People get on with what's in front of them. Their curiosity shows only in a look or a word among themselves.";

    private static final Pattern SPOKEN = Pattern.compile("[\"“]([^\"”]*)[\"”]");

    private final GameStore store;

    public SecretGuard(GameStore store) {
        this.store = store;
    }

    /**
     * Words said aloud that name a secret reveal it, and so does an action about telling it. Using a power doesn't: "*I activate time
     * stop*" shows nothing to anyone.
     */
    public void noteReveals(DtGame game, DtCharacter avatar, String playerInput) {
        Map<String, Pattern> secrets = secretsOf(avatar);
        for (PlayerInputHelper.Segment segment : PlayerInputHelper.parse(playerInput)) {
            boolean counts = !segment.action() || TELLS.matcher(segment.text()).find();
            if (!counts) continue;
            if (nameOf(avatar).matcher(segment.text()).find()) store.setFlag(game, AVATAR_NAME_TOLD, "1");
            boolean all = segment.action() && ALL_SECRETS.matcher(segment.text()).find();
            secrets.forEach((key, words) -> {
                if (all || words.matcher(segment.text()).find()) store.setFlag(game, REVEALED + key, "1");
            });
        }
    }

    /** True if someone in the scene says aloud a secret the player hasn't revealed. */
    public boolean leaks(DtGame game, DtCharacter avatar, String scene) {
        Map<String, Pattern> secrets = secretsOf(avatar);
        secrets.keySet().removeIf(key -> store.flag(game.getId(), REVEALED + key).isPresent());
        if (store.flag(game.getId(), AVATAR_NAME_TOLD).isEmpty() && !nameEverTyped(game, avatar)) secrets.put("avatar_name", nameOf(avatar));
        if (secrets.isEmpty() || scene == null) return false;
        Matcher spoken = SPOKEN.matcher(scene);
        while (spoken.find()) {
            String line = spoken.group(1);
            if (secrets.values().stream().anyMatch(words -> words.matcher(line).find())) return true;
        }
        return false;
    }

    private static Pattern nameOf(DtCharacter avatar) {
        return Pattern.compile("\\b" + Pattern.quote(avatar.getName().trim().split(" ")[0]) + "\\b", Pattern.CASE_INSENSITIVE);
    }

    /** Games played before the name was tracked: if the player said it in the recent turns, people know it. */
    private boolean nameEverTyped(DtGame game, DtCharacter avatar) {
        Pattern name = nameOf(avatar);
        boolean typed = store.turns.findTop5ByGameIdOrderByTurnNumberDesc(game.getId()).stream()
                .anyMatch(t -> t.getNarration() != null && t.getTurnNumber() > 0 && spokenBy(t.getNarration(), name));
        if (typed) store.setFlag(game, AVATAR_NAME_TOLD, "1");
        return typed;
    }

    private static boolean spokenBy(String scene, Pattern words) {
        Matcher spoken = SPOKEN.matcher(scene);
        while (spoken.find()) {
            if (words.matcher(spoken.group(1)).find()) return true;
        }
        return false;
    }

    /** True if the scene presses the avatar again about what they've already been asked, and the player didn't bring it up. */
    public boolean presses(DtGame game, String playerInput, String scene) {
        return askedRecently(game) && !PRESSING.matcher(playerInput == null ? "" : playerInput).find() && scene != null && spokenBy(scene, PRESSING);
    }

    public boolean askedRecently(DtGame game) {
        int asked = store.flagInt(game.getId(), ASKED_AT_TURN);
        return asked > 0 && game.getTurnNumber() + 1 - asked <= TURNS_BEFORE_ASKING_AGAIN;
    }

    /** Remembers when they were first asked, or asked again after a long time. */
    public void noteAsking(DtGame game, String playerInput, String scene) {
        if (askedRecently(game) || scene == null || PRESSING.matcher(playerInput == null ? "" : playerInput).find()) return;
        if (spokenBy(scene, PRESSING)) store.setFlag(game, ASKED_AT_TURN, String.valueOf(game.getTurnNumber() + 1));
    }

    /** Only what the avatar was given on arrival. Ordinary spells are things people here know about. */
    private Map<String, Pattern> secretsOf(DtCharacter avatar) {
        Map<String, Pattern> secrets = new LinkedHashMap<>();
        if (avatar.getSoulWeapon() != null) secrets.put(SOUL_WEAPON, SOUL_WEAPON_WORDS);
        List<DtCharacterPower> powers = store.characterPowers.findByCharacterId(avatar.getId());
        for (DtCharacterPower row : powers) {
            if (!GameDefs.read(row.getPower().getDefinition(), PowerDef.class).startingSkill()) continue;
            String code = row.getPower().getCode();
            secrets.put(code, StartingSkillCatalog.TIME_STOP.equals(code) ? TIME_STOP_WORDS
                    : Pattern.compile("\\b" + Pattern.quote(row.getPower().getName()) + "\\b", Pattern.CASE_INSENSITIVE));
        }
        return secrets;
    }
}
