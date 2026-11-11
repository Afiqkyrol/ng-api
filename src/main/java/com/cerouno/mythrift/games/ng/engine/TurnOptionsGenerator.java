package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.games.ng.entity.DtEncounterEnemy;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import com.cerouno.mythrift.games.ng.entity.DtTurn;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Suggests the responses the player can choose instead of typing. They're a convenience, so a failure here never costs the
 * player their turn: they get no options and can still type.
 */
@Component
public class TurnOptionsGenerator {

    private static final Logger log = LoggerFactory.getLogger(TurnOptionsGenerator.class);

    private static final int OPTION_COUNT = 3;
    private static final int MAX_OPTION_LENGTH = 300;
    /** Words said about the dead are fine if they're about the body or the death. */
    private static final Pattern ABOUT_THE_DEAD = Pattern.compile("\\b(body|bodies|corpse|corpses|remains|carcass|loot|search|harvest|claim|skin|bury|dead|killed|died|slain)\\b", Pattern.CASE_INSENSITIVE);
    /** Doing these to someone only makes sense if they're alive. Cutting tusks from them or picking up their sword doesn't need that. */
    private static final Pattern NEEDS_THEM_ALIVE = Pattern.compile("\\b(attack|strike|slash|stab|swing|charge|fight|face|duel|lunge|challenge|threaten|taunt|wait|watch|keep my eyes|stare|ask|tell|warn|question|shout)\\b", Pattern.CASE_INSENSITIVE);

    private final GameStore store;
    private final GameContextBuilder contextBuilder;
    private final AiService ai;

    public TurnOptionsGenerator(GameStore store, GameContextBuilder contextBuilder, AiService ai) {
        this.store = store;
        this.contextBuilder = contextBuilder;
        this.ai = ai;
    }

    /** Generates and saves the options for a turn that has just been played. */
    public List<String> generate(DtGame game, DtCharacter avatar, DtTurn turn) {
        try {
            List<DtCharacter> strangers = namesNotTold(game);
            List<String> dead = contextBuilder.goneEnemies(game.getId()).stream().filter(e -> e.getHp() <= 0).map(DtEncounterEnemy::getLabel).toList();
            String view = contextBuilder.buildPlayerView(game, avatar) + strangersSection(strangers) + contextBuilder.goneSection(game.getId());

            List<String> options = new ArrayList<>();
            Map<String, String> rejected = new LinkedHashMap<>();
            collect(ai.suggestOptions(view), strangers, dead, options, rejected);
            if (options.size() < OPTION_COUNT) {
                try {
                    collect(ai.suggestOptions(view + rejectedSection(rejected)), strangers, dead, options, rejected);
                } catch (BusinessException e) {
                    log.warn("Second try at options failed for turn {} of game {}: {}", turn.getTurnNumber(), game.getId(), e.getMessage());
                }
            }
            turn.setSuggestions(GameDefs.write(options));
            if (!rejected.isEmpty()) {
                List<String> entries = rejected.entrySet().stream().map(e -> e.getKey() + " [" + e.getValue() + "]").toList();
                turn.setRejectedOptions(GameDefs.write(entries));
                log.info("Options rejected for game {} turn {}: {}", game.getId(), turn.getTurnNumber(), entries);
            }
            return options;
        } catch (BusinessException e) {
            log.warn("No options for turn {} of game {}: {}", turn.getTurnNumber(), game.getId(), e.getMessage());
            return List.of();
        }
    }

    private static void collect(List<String> proposed, List<DtCharacter> strangers, List<String> dead, List<String> options, Map<String, String> rejected) {
        for (String option : clean(proposed)) {
            if (options.contains(option)) continue;
            String problem = problemWith(option, strangers, dead);
            if (problem != null) rejected.put(option, problem);
            else if (options.size() < OPTION_COUNT) options.add(option);
        }
    }

    private static String problemWith(String option, List<DtCharacter> strangers, List<String> dead) {
        for (DtCharacter stranger : strangers) {
            if (usesName(option, stranger.getName())) return "uses the name " + stranger.getName() + ", which the character hasn't been told";
        }
        for (String name : dead) {
            if (aimedAtTheDead(option, name)) return "treats " + name + " as alive, but they're dead";
        }
        return null;
    }

    /**
     * Spoken words naming them count unless they're about the body or the death; actions count only if they need the target alive.
     * "Their sword" or "the orc's tusks" is about something of theirs, not them.
     */
    public static boolean aimedAtTheDead(String option, String label) {
        String[] words = label.split(" ");
        String shortName = words.length > 2 ? words[0] + " " + words[words.length - 1] : null;
        for (PlayerInputHelper.Segment segment : PlayerInputHelper.parse(option)) {
            String text = segment.text();
            if (!namesThem(text, label) && (shortName == null || !namesThem(text, shortName))) continue;
            if (segment.action() ? NEEDS_THEM_ALIVE.matcher(text).find() : !ABOUT_THE_DEAD.matcher(text).find()) return true;
        }
        return false;
    }

    private static boolean namesThem(String text, String name) {
        return Pattern.compile("\\b" + Pattern.quote(name) + "\\b(?!['’]s)", Pattern.CASE_INSENSITIVE).matcher(text).find();
    }

    private static String rejectedSection(Map<String, String> rejected) {
        StringBuilder out = new StringBuilder("\n## Suggestions that were thrown out, so write different ones\n");
        rejected.forEach((option, why) -> out.append("- ").append(option).append(": ").append(why).append('\n'));
        return out.toString();
    }

    /** Hearing a name shouted in a fight isn't being told it. People who travel with the avatar are known by now, whatever was recorded. */
    private List<DtCharacter> namesNotTold(DtGame game) {
        return store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                .filter(npc -> !Boolean.TRUE.equals(npc.getIsCompanion()) && !Boolean.TRUE.equals(npc.getIsTraveling()))
                .filter(npc -> store.flag(game.getId(), WorldRegistrar.NAME_TOLD + npc.getId()).isEmpty())
                .toList();
    }

    private static String strangersSection(List<DtCharacter> strangers) {
        if (strangers.isEmpty()) return "";
        StringBuilder out = new StringBuilder("\n## People whose names the character hasn't been told\n");
        strangers.forEach(s -> out.append("- ").append(s.getName()).append(": ").append(s.getAppearance()).append('\n'));
        return out.toString();
    }

    static boolean usesName(String option, String name) {
        for (String part : name.split(" ")) {
            if (part.length() > 2 && Pattern.compile("\\b" + Pattern.quote(part) + "\\b", Pattern.CASE_INSENSITIVE).matcher(option).find()) return true;
        }
        return false;
    }

    /** An option is typed as it stands, so quote marks around all of it would be read as part of what's said. */
    private static String withoutWrappingQuotes(String text) {
        boolean wrapped = text.length() > 1 && List.of('"', '“').contains(text.charAt(0)) && List.of('"', '”').contains(text.charAt(text.length() - 1));
        return wrapped ? text.substring(1, text.length() - 1).trim() : text;
    }

    /** Only usable options get through: not blank, not a command, not repeated, and at most 3. */
    public static List<String> clean(List<String> proposed) {
        List<String> options = new ArrayList<>();
        if (proposed == null) return options;
        for (String option : proposed) {
            if (option == null) continue;
            String text = withoutWrappingQuotes(option.trim());
            if (text.isEmpty() || text.startsWith("/") || text.length() > MAX_OPTION_LENGTH || options.contains(text)) continue;
            if (PlayerInputHelper.parse(text).isEmpty()) continue;
            options.add(text);
            if (options.size() == OPTION_COUNT) break;
        }
        return options;
    }

    /** Reads a saved turn's options. Turns played before options existed have none. */
    public static List<String> read(DtTurn turn) {
        if (turn.getSuggestions() == null || turn.getSuggestions().isBlank()) return List.of();
        return Arrays.asList(GameDefs.read(turn.getSuggestions(), String[].class));
    }
}
