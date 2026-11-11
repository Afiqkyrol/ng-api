package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Builds what the AI reads each turn (design doc 05). This is server-side only: the story plan is never sent to the browser.
 */
@Component
public class GameContextBuilder {

    private static final int PLAYER_VIEW_TURNS = 15;
    private static final int RECENT_MONEY_ENTRIES = 8;
    private static final int GONE_ENEMIES_SHOWN = 12;

    private final GameStore store;

    public GameContextBuilder(GameStore store) {
        this.store = store;
    }

    public String build(DtGame game, DtCharacter avatar) {
        return build(game, avatar, "");
    }

    /** playerInput brings anyone the player names into the scene's cards, so calling for someone who's away still has their voice. */
    public String build(DtGame game, DtCharacter avatar, String playerInput) {
        StringBuilder out = new StringBuilder();
        Long id = game.getId();

        out.append("## Story plan (hidden from the player)\n");
        store.threads.findByGameId(id).stream()
                .filter(t -> !List.of("resolved", "abandoned").contains(t.getStatus()))
                .forEach(t -> out.append("- ").append(t.getTitle()).append(" [").append(t.getStatus()).append("]: ").append(t.getPlan()).append('\n'));
        store.flag(id, "story_note").ifPresent(note -> out.append("Note: ").append(note).append('\n'));

        out.append("\n## Avatar\n").append(avatarSheet(game, avatar));
        titleLine(id).ifPresent(line -> out.append(line).append('\n'));
        out.append(guildLine(game)).append('\n');
        out.append("How well known they are: ").append(RulesHelper.fameReach(game.getFame() == null ? 0 : game.getFame())).append('\n');

        out.append("The most money the avatar can find, loot or steal in one scene is ").append(ActionResolver.formatMoney(50L * avatar.getLevel())).append(", unless the engine results say more.\n");

        List<String> payments = recentMoneyChanges(id);
        if (!payments.isEmpty()) {
            out.append("\n## Money changes already applied (the Money above includes them)\n- ").append(String.join("\n- ", payments)).append('\n');
        }

        out.append("\n## Time and place\nDay ").append(game.getGameDay()).append(", ")
                .append(String.format("%02d:%02d", game.getGameMinute() / 60, game.getGameMinute() % 60))
                .append(game.getGameMinute() >= 360 && game.getGameMinute() < 1080 ? " (day)" : " (night)");
        DtLocation here = avatar.getLocation();
        if (here != null) {
            out.append(", at ").append(here.getName()).append(" (").append(here.getType()).append("): ").append(here.getDescription());
        }
        out.append('\n');

        List<DtEncounterEnemy> enemies = store.enemies.findByGameIdAndActiveTrue(id);
        if (!enemies.isEmpty()) {
            out.append("\n## Enemies in this fight\n");
            enemies.forEach(e -> out.append("- ").append(e.getLabel()).append(" (level ").append(store.levelOf(e)).append(", rank ").append(Ranks.of(store.levelOf(e)))
                    .append(' ').append(e.getMonster().getRankCode()).append(store.flag(id, "anomaly:" + e.getId()).isPresent() ? ", unusually strong for its kind" : "").append("), ").append(condition(e)).append(whatTheyFightWith(e)).append(enemyCard(e)).append('\n'));
        }

        List<String> prisoners = store.enemies.findByGameIdAndMoraleState(id, "surrendered").stream().map(GameContextBuilder::prisonerLine).toList();
        if (!prisoners.isEmpty()) {
            out.append("\n## Surrendered, alive, still right here and at the avatar's mercy. They don't leave unless the results say so\n- ").append(String.join("\n- ", prisoners)).append('\n');
        }

        List<String> leftBehind = store.enemies.findByGameIdAndMoraleState(id, ActionResolver.LEFT_BEHIND).stream().map(e -> e.getLabel() + " (" + condition(e) + ")").toList();
        if (!leftBehind.isEmpty()) {
            out.append("\n## Enemies the avatar ran from, still back where the fight was. They aren't in this scene unless the avatar goes back or they catch up\n- ").append(String.join("\n- ", leftBehind)).append('\n');
        }

        out.append(goneSection(id));

        List<DtCharacter> npcs = store.characters.findByGameIdAndIsPlayerFalse(id);
        String lastScene = store.turns.findTop5ByGameIdOrderByTurnNumberDesc(id).stream().findFirst().map(DtTurn::getNarration).orElse("");
        String mentions = (playerInput + " " + lastScene).toLowerCase();
        List<DtCharacter> inScene = npcs.stream().filter(npc -> inThisScene(npc, avatar, mentions)).toList();
        if (!inScene.isEmpty()) {
            out.append("\n## People in this scene\n");
            inScene.forEach(npc -> out.append(npcLine(game, npc)).append('\n'));
        }
        List<DtCharacter> away = npcs.stream().filter(npc -> !inScene.contains(npc)).toList();
        if (!away.isEmpty()) {
            out.append("\n## Registered characters who aren't here. They're somewhere else, and not in this scene unless it shows them arriving for a believable reason\n");
            away.forEach(npc -> out.append(awayLine(game, npc)).append('\n'));
        }

        List<String> places = store.locations.findByGameId(id).stream().map(DtLocation::getName).toList();
        if (!places.isEmpty()) out.append("\n## Known places\n").append(String.join(", ", places)).append('\n');

        List<DtFaction> factions = store.factions.findByGameId(id);
        if (!factions.isEmpty()) {
            out.append("\n## Factions\n");
            factions.forEach(f -> out.append("- ").append(f.getName()).append(": ").append(RulesHelper.reputationTier(f.getReputation())).append('\n'));
        }

        List<String> quests = store.quests.findByGameId(id).stream()
                .filter(q -> "active".equals(q.getStatus()) || "available".equals(q.getStatus()))
                .map(q -> q.getTitle() + " [" + q.getRankCode() + ", " + q.getStatus() + "]: " + q.getObjective()).toList();
        if (!quests.isEmpty()) out.append("\n## Quests\n- ").append(String.join("\n- ", quests)).append('\n');

        store.summaries.findFirstByGameIdOrderByUpToTurnDesc(id)
                .ifPresent(s -> out.append("\n## Story so far\n").append(s.getSummary()).append('\n'));

        List<DtStoryFact> facts = store.facts.findTop30ByGameIdAndActiveTrueOrderByTurnNumberDesc(id);
        if (!facts.isEmpty()) {
            out.append("\n## Established facts\n");
            facts.forEach(f -> out.append("- ").append(f.getFact()).append('\n'));
        }

        List<DtTurn> recent = new ArrayList<>(store.turns.findTop5ByGameIdOrderByTurnNumberDesc(id));
        Collections.reverse(recent);
        if (!recent.isEmpty()) {
            out.append("\n## Recent turns\n");
            recent.forEach(t -> {
                if (t.getPlayerInput() != null) out.append("Player: ").append(t.getPlayerInput()).append('\n');
                out.append("Scene: ").append(t.getNarration()).append("\n\n");
            });
        }
        return out.toString();
    }

    private static final String THEORY_LABEL = "their theory about how the avatar does it, a guess that may be wrong";

    /** The latest ones only. A name in use again by someone still fighting isn't gone. */
    public List<DtEncounterEnemy> goneEnemies(Long gameId) {
        List<String> fighting = store.enemies.findByGameIdAndActiveTrue(gameId).stream().map(DtEncounterEnemy::getLabel).toList();
        List<DtEncounterEnemy> gone = store.enemies.findByGameIdAndActiveFalse(gameId).stream()
                .filter(e -> !List.of(ActionResolver.SURRENDERED, ActionResolver.LEFT_BEHIND, ActionResolver.JOINED).contains(e.getMoraleState()) && !fighting.contains(e.getLabel()))
                .sorted(java.util.Comparator.comparing(DtEncounterEnemy::getId).reversed()).toList();
        return gone.subList(0, Math.min(GONE_ENEMIES_SHOWN, gone.size()));
    }

    /** Without this, a scene that follows a fight can bring back someone who died or ran away. */
    public String goneSection(Long gameId) {
        List<DtEncounterEnemy> gone = goneEnemies(gameId);
        if (gone.isEmpty()) return "";
        StringBuilder out = new StringBuilder("\n## Enemies who are gone\n");
        List<String> dead = gone.stream().filter(e -> e.getHp() <= 0).map(DtEncounterEnemy::getLabel).toList();
        List<String> left = gone.stream().filter(e -> e.getHp() > 0).map(DtEncounterEnemy::getLabel).toList();
        if (!dead.isEmpty()) out.append("Dead, so they can't hear, answer or fight: ").append(String.join(", ", dead)).append('\n');
        if (!left.isEmpty()) out.append("Ran away or let go, so they aren't here: ").append(String.join(", ", left)).append('\n');
        if (store.enemies.findByGameIdAndActiveTrue(gameId).isEmpty()) out.append("Nobody is fighting right now.\n");
        return out.toString();
    }

    /**
     * Left to itself, the narrator gives everyone present a line in every scene, in turn, which reads like a roll call. So the game picks
     * who speaks: anyone the player spoke to, whoever spoke last to the avatar, and otherwise someone who has been quiet.
     */
    public String sceneDirection(DtGame game, DtCharacter avatar, String playerInput, boolean bigMoment) {
        Long id = game.getId();
        List<DtTurn> recent = store.turns.findTop5ByGameIdOrderByTurnNumberDesc(id);
        String avoid = avoidSection(game, avatar, recent) + moveThingsOn(game, avatar, playerInput);
        String lastScene = recent.stream().findFirst().map(DtTurn::getNarration).orElse("");
        String mentions = (playerInput + " " + lastScene).toLowerCase();
        List<DtCharacter> present = store.characters.findByGameIdAndIsPlayerFalse(id).stream()
                .filter(npc -> "alive".equals(npc.getStatus()) && inThisScene(npc, avatar, mentions)).toList();
        if (present.isEmpty()) return avoid;

        List<DtCharacter> speakers = new ArrayList<>();
        String input = playerInput == null ? "" : playerInput.toLowerCase();
        present.stream().filter(npc -> input.contains(npc.getName().split(" ")[0].toLowerCase())).forEach(speakers::add);
        DtCharacter lastMentioned = null;
        int latest = -1;
        for (DtCharacter npc : present) {
            int at = lastScene.lastIndexOf(npc.getName().split(" ")[0]);
            if (at > latest) {
                latest = at;
                lastMentioned = npc;
            }
        }
        if (lastMentioned != null && !speakers.contains(lastMentioned)) speakers.add(lastMentioned);
        int wanted = bigMoment ? 3 : 2;
        String earlier = recent.stream().skip(0).limit(2).map(DtTurn::getNarration).reduce("", String::concat);
        List<DtCharacter> others = new ArrayList<>(present);
        others.removeAll(speakers);
        Collections.shuffle(others);
        others.sort(java.util.Comparator.comparingInt(npc -> earlier.split(npc.getName().split(" ")[0], -1).length));
        for (DtCharacter npc : others) {
            if (speakers.size() >= wanted) break;
            speakers.add(npc);
        }
        List<String> silent = present.stream().filter(npc -> !speakers.contains(npc)).map(DtCharacter::getName).toList();
        StringBuilder out = new StringBuilder("\n\n## Who speaks in this scene\nOnly these people have lines: ")
                .append(String.join(", ", speakers.stream().map(DtCharacter::getName).toList())).append(". They needn't all speak. ");
        if (!silent.isEmpty()) out.append("These people don't speak in this scene, though they can do something small if it matters: ").append(String.join(", ", silent)).append(". ");
        out.append("At most one enemy speaks, in one short line, and only if it says something new.");
        // A rule to use pet words rarely isn't enough on its own, so most scenes simply have none.
        if (game.getTurnNumber() % 4 != 0) out.append(" In this scene nobody uses their pet word or catchphrase, or anything from their sample lines.");
        int askedAt = store.flagInt(id, "asked_about_powers_turn");
        if (askedAt > 0 && game.getTurnNumber() + 1 - askedAt <= 25) {
            out.append(" Someone has already asked how the avatar does what they do, so nobody asks about it or presses them in this scene.");
        }
        if (store.flag(id, SecretGuard.AVATAR_NAME_TOLD).isEmpty()) {
            out.append(" The avatar hasn't told anyone their name, so nobody here knows it: they call them stranger or something like it.");
        }
        return out + avoid;
    }

    /**
     * A rule against repeating yourself doesn't hold, so the game counts. Whatever has turned up in most of the recent scenes, such as a
     * person's habit, catchphrase or a threat that keeps being hinted at, is named so this scene can leave it out.
     */
    private String avoidSection(DtGame game, DtCharacter avatar, List<DtTurn> recent) {
        Set<String> names = new HashSet<>();
        store.characters.findByGameIdAndIsPlayerFalse(game.getId()).forEach(c -> names.addAll(nameWords(c.getName())));
        store.enemies.findByGameId(game.getId()).forEach(e -> names.addAll(nameWords(e.getLabel())));
        names.addAll(nameWords(avatar.getName()));
        SoulWeaponCatalog.find(avatar.getSoulWeapon() == null ? "" : avatar.getSoulWeapon()).ifPresent(w -> names.addAll(nameWords(w.name())));
        List<String> phrases = overusedPhrases(recent.stream().map(DtTurn::getNarration).filter(n -> n != null).toList(), names);
        if (phrases.isEmpty()) return "";
        return "\n\n## Worn out\nThese have been in most of the recent scenes. Don't write them in this scene, or the same habit or hint in other words. If a person has done one of these every scene, they do something else or nothing. If a threat has been hinted at this way, it either happens now or isn't mentioned: "
                + String.join("; ", phrases) + ".";
    }

    /** Many turns in one place with nothing changing: people wait on the avatar for ever, unless something makes the world move. */
    private String moveThingsOn(DtGame game, DtCharacter avatar, String playerInput) {
        Long id = game.getId();
        int turn = game.getTurnNumber() + 1;
        String here = avatar.getLocation() == null ? "" : String.valueOf(avatar.getLocation().getId());
        boolean changed = !here.equals(store.flag(id, SCENE_PLACE).orElse("")) || !store.enemies.findByGameIdAndActiveTrue(id).isEmpty()
                || (playerInput != null && playerInput.startsWith("/"));
        if (changed) {
            store.setFlag(game, SCENE_PLACE, here);
            store.setFlag(game, SCENE_SINCE_TURN, String.valueOf(turn));
            return "";
        }
        if (turn - store.flagInt(id, SCENE_SINCE_TURN) < TURNS_BEFORE_MOVING_ON) return "";
        // It gets a few turns to work before the next push.
        store.setFlag(game, SCENE_SINCE_TURN, String.valueOf(turn - TURNS_BEFORE_MOVING_ON + TURNS_BETWEEN_PUSHES));
        return "\n\n## Move things on\nThis has stayed in one place for a long time with nothing changing. Answer the player, then make something change that isn't their choice to make: people finish what they're doing and decide to leave, a question gets settled so nobody asks it again, someone arrives, news comes, the weather or the light turns, or a threat that was hinted at finally arrives. Nobody stands and waits for the avatar.";
    }

    private static final String SCENE_PLACE = "scene_place";
    private static final String SCENE_SINCE_TURN = "scene_since_turn";
    private static final int TURNS_BEFORE_MOVING_ON = 8;
    private static final int TURNS_BETWEEN_PUSHES = 4;

    private static List<String> nameWords(String name) {
        return Arrays.asList(name.toLowerCase().split(" "));
    }

    private static final int SCENES_TO_BE_WORN_OUT = 3;
    private static final int MAX_WORN_OUT = 12;
    private static final Set<String> COMMON_WORDS = Set.of("the", "a", "an", "and", "or", "but", "of", "to", "in", "on", "at", "by", "for", "from", "with", "as", "is", "was", "are", "were", "be", "been",
            "it", "its", "he", "she", "they", "them", "their", "his", "her", "him", "you", "your", "i", "me", "my", "we", "us", "our", "that", "this", "these", "those", "then", "than", "there", "here", "not", "no",
            "do", "does", "did", "has", "have", "had", "will", "would", "can", "could", "shall", "should", "into", "over", "under", "back", "up", "down", "out", "off", "away", "still", "only", "just", "very", "more",
            "most", "one", "two", "each", "every", "what", "who", "when", "where", "how", "why", "if", "so", "all", "some", "like", "says", "said", "say", "asks", "don't", "doesn't", "didn't", "again", "before", "after");

    /** Phrases of two or three words found in enough of these scenes. Two-word ones come first, because they cover the longer ones containing them. */
    public static List<String> overusedPhrases(List<String> scenes, Collection<String> names) {
        Map<String, Integer> scenesWith = new LinkedHashMap<>();
        for (String scene : scenes) {
            String[] words = scene.toLowerCase().replace('’', '\'').replaceAll("[^a-z' ]+", " ").trim().split("\\s+");
            Set<String> here = new HashSet<>();
            for (int size = 2; size <= 3; size++) {
                for (int i = 0; i + size <= words.length; i++) {
                    List<String> phrase = Arrays.asList(words).subList(i, i + size);
                    if (phrase.stream().noneMatch(w -> names.contains(w.replaceAll("'s$", ""))) && worthCounting(phrase)) here.add(String.join(" ", phrase));
                }
            }
            here.forEach(p -> scenesWith.merge(p, 1, Integer::sum));
        }
        List<String> worn = scenesWith.entrySet().stream().filter(e -> e.getValue() >= SCENES_TO_BE_WORN_OUT)
                .sorted(java.util.Comparator.<Map.Entry<String, Integer>>comparingInt(e -> e.getKey().split(" ").length).thenComparing(e -> -e.getValue()))
                .map(Map.Entry::getKey).toList();
        List<String> out = new ArrayList<>();
        for (String phrase : worn) {
            if (out.size() == MAX_WORN_OUT) break;
            if (out.stream().noneMatch(phrase::contains)) out.add(phrase);
        }
        return out;
    }

    private static boolean worthCounting(List<String> phrase) {
        String last = phrase.getLast();
        if (COMMON_WORDS.contains(last) || last.length() < 4) return false;
        if (phrase.size() == 3) return true;
        String first = phrase.getFirst();
        return !COMMON_WORDS.contains(first) && first.length() >= 4;
    }

    /** Whoever travels with the avatar is always here. Anyone else only if they're at the same place, however recently they were seen or named. */
    private static boolean inThisScene(DtCharacter npc, DtCharacter avatar, String mentions) {
        if (Boolean.TRUE.equals(npc.getIsCompanion()) || Boolean.TRUE.equals(npc.getIsTraveling())) return true;
        if (!samePlace(npc, avatar)) return false;
        if (Boolean.TRUE.equals(npc.getInScene()) || Boolean.TRUE.equals(npc.getSceneAlly())) return true;
        String firstName = npc.getName().split(" ")[0].toLowerCase();
        return !"dead".equals(npc.getStatus()) && mentions.contains(firstName);
    }

    private static boolean samePlace(DtCharacter npc, DtCharacter avatar) {
        return npc.getLocation() == null || avatar.getLocation() == null || npc.getLocation().getId().equals(avatar.getLocation().getId());
    }

    /** The same things their sheet shows, so the scene can't give them anything else. */
    private String whatTheyFightWith(DtEncounterEnemy enemy) {
        if (ActionResolver.isCrowd(enemy)) return "";
        DtCharacter person = enemy.getNpc();
        GameDefs.MonsterDef monster = GameDefs.read(enemy.getMonster().getDefinition(), GameDefs.MonsterDef.class);
        String weapon = person != null && person.getGear() != null && !person.getGear().isBlank() ? person.getGear() : monster.weaponName();
        String skills = skillLine(store.skillsOf(enemy));
        String line = weapon == null || weapon.isBlank() ? ". Fights with no weapon" : Limbs.lostWeaponArm(enemy.getInjuries()) ? ". Has dropped its " + weapon : ". Fights with: " + weapon;
        return line + (skills.isEmpty() ? ". No skills" : ". Its only skills: " + skills);
    }

    private static String skillLine(List<DtPower> skills) {
        return String.join(", ", skills.stream().map(power -> {
            String effect = SkillTemplates.shortEffect(GameDefs.read(power.getDefinition(), PowerDef.class));
            return effect.isEmpty() ? power.getName() : power.getName() + " (" + effect + ")";
        }).toList());
    }

    private static String enemyCard(DtEncounterEnemy enemy) {
        if (ActionResolver.isCrowd(enemy)) return ". A crowd fighting as one body, not one person: its members have no names of their own";
        return EnemyTemplates.find(enemy.getTemplateCode()).map(t -> {
            String line = ". Short card, adapted to what they are: " + t.habit() + "; wants " + t.wants();
            return t.manner().isEmpty() ? line : line + "; if they speak: " + t.manner();
        }).orElse("");
    }

    /** The Guild gives its jobs only to members, by Guild rank. Private requests from people don't need it. */
    private String guildLine(DtGame game) {
        String rank = game.getGuildRank();
        if (rank == null) {
            return "Adventurers' Guild: not registered. The Guild won't give them any of its jobs until they register with its clerk, for a fee of "
                    + ActionResolver.formatMoney(Guild.FEE_CP) + ". Private requests from people need no registration.";
        }
        return "Adventurers' Guild: registered, rank " + rank + ". The Guild gives them its jobs up to one rank above that. " + Guild.nextStep(rank);
    }

    private Optional<String> titleLine(Long gameId) {
        List<String> names = store.titles.findByGameIdOrderByIdAsc(gameId).stream().map(DtTitle::getName).toList();
        return names.isEmpty() ? Optional.empty() : Optional.of("Names people have called them, as heard so far: " + String.join(", ", names));
    }

    /** The latest money entries, so the same payment isn't reported again on a later turn. */
    private List<String> recentMoneyChanges(Long gameId) {
        List<DtStatLog> entries = store.statLogs.findByGameId(gameId).stream().filter(l -> "money_cp".equals(l.getFieldName())).toList();
        return entries.subList(Math.max(0, entries.size() - RECENT_MONEY_ENTRIES), entries.size()).stream()
                .map(l -> "Turn " + l.getTurnNumber() + ": " + (l.getDelta() >= 0 ? "+" : "-") + ActionResolver.formatMoney(Math.abs(l.getDelta())) + " (" + l.getReason() + ")")
                .toList();
    }

    /**
     * What the story helper reads: only what the player has already been shown. Unlike {@link #build}, it leaves out the story plan,
     * what NPCs know, their personalities and tastes, and levels the player hasn't appraised.
     */
    public String buildPlayerView(DtGame game, DtCharacter avatar) {
        StringBuilder out = new StringBuilder();
        Long id = game.getId();

        out.append("## Your character\n").append(avatarSheet(game, avatar));
        titleLine(id).ifPresent(line -> out.append(line).append('\n'));

        out.append("\n## Time and place\nDay ").append(game.getGameDay()).append(", ")
                .append(String.format("%02d:%02d", game.getGameMinute() / 60, game.getGameMinute() % 60));
        DtLocation here = avatar.getLocation();
        if (here != null) {
            out.append(", at ").append(here.getName()).append(": ").append(here.getDescription());
        }
        out.append('\n');

        List<DtEncounterEnemy> enemies = store.enemies.findByGameIdAndActiveTrue(id);
        if (!enemies.isEmpty()) {
            out.append("\n## Enemies in the current fight\n");
            enemies.forEach(e -> out.append("- ").append(e.getLabel()).append(", ").append(condition(e)).append('\n'));
        }

        List<String> prisoners = store.enemies.findByGameIdAndMoraleState(id, "surrendered").stream().map(GameContextBuilder::prisonerLine).toList();
        if (!prisoners.isEmpty()) {
            out.append("\n## Surrendered, alive and at your mercy\n- ").append(String.join("\n- ", prisoners)).append('\n');
        }

        List<DtCharacter> npcs = store.characters.findByGameIdAndIsPlayerFalse(id);
        if (!npcs.isEmpty()) {
            out.append("\n## People met\n");
            npcs.forEach(npc -> {
                out.append("- ").append(npc.getName()).append(" (").append(npc.getOccupation()).append(", ").append(npc.getStatus());
                if (Boolean.TRUE.equals(npc.getIsCompanion())) out.append(", companion");
                out.append("): ").append(npc.getAppearance());
                store.relationships.findByGameIdAndNpcId(id, npc.getId()).ifPresent(rel -> {
                    out.append("; Friendship ").append(RulesHelper.friendshipTier(rel.getFriendship()));
                    if (rel.getAffection() != null) out.append(", Affection ").append(RulesHelper.affectionTier(rel.getAffection()));
                    if (!"none".equals(rel.getRomanceStatus())) out.append(", ").append(rel.getRomanceStatus());
                });
                out.append('\n');
            });
        }

        List<String> places = store.locations.findByGameId(id).stream().map(l -> l.getName() + ": " + l.getDescription()).toList();
        if (!places.isEmpty()) out.append("\n## Places discovered\n- ").append(String.join("\n- ", places)).append('\n');

        List<DtFaction> factions = store.factions.findByGameId(id);
        if (!factions.isEmpty()) {
            out.append("\n## Factions\n");
            factions.forEach(f -> out.append("- ").append(f.getName()).append(": ").append(f.getDescription())
                    .append(" (standing: ").append(RulesHelper.reputationTier(f.getReputation())).append(")\n"));
        }

        List<String> quests = store.quests.findByGameId(id).stream()
                .filter(q -> !WorldRegistrar.QUEST_WITHDRAWN.equals(q.getStatus()))
                .map(q -> q.getTitle() + " [rank " + q.getRankCode() + ", " + q.getStatus() + "]: " + q.getObjective() + " Reward: " + q.getReward()).toList();
        if (!quests.isEmpty()) out.append("\n## Quests\n- ").append(String.join("\n- ", quests)).append('\n');

        store.summaries.findFirstByGameIdOrderByUpToTurnDesc(id)
                .ifPresent(s -> out.append("\n## Story so far\n").append(s.getSummary()).append('\n'));

        List<DtStoryFact> facts = store.facts.findTop30ByGameIdAndActiveTrueOrderByTurnNumberDesc(id);
        if (!facts.isEmpty()) {
            out.append("\n## Things established\n");
            facts.forEach(f -> out.append("- ").append(f.getFact()).append('\n'));
        }

        List<DtTurn> recent = new ArrayList<>(store.turns.findByGameIdAndTurnNumberLessThanOrderByTurnNumberDesc(
                id, Integer.MAX_VALUE, PageRequest.of(0, PLAYER_VIEW_TURNS)));
        Collections.reverse(recent);
        if (!recent.isEmpty()) {
            out.append("\n## Recent scenes, oldest first\n");
            recent.forEach(t -> {
                if (t.getPlayerInput() != null) out.append("Player typed: ").append(t.getPlayerInput()).append('\n');
                out.append("Scene: ").append(t.getNarration()).append("\n\n");
            });
        }
        return out.toString();
    }

    private String avatarSheet(DtGame game, DtCharacter a) {
        Attrs attrs = store.effectiveAttrs(a);
        StringBuilder out = new StringBuilder();
        out.append(a.getName()).append(", ").append(a.getSex()).append(", level ").append(a.getLevel()).append('\n');
        out.append("Personality and appearance: ").append(a.getAppearance()).append('\n');
        out.append("HP ").append(a.getHp()).append('/').append(store.maxHp(a))
                .append(", MP ").append(a.getMp()).append('/').append(store.maxMp(a))
                .append(", Stamina ").append(a.getStamina()).append('/').append(store.maxStamina(a))
                .append(", Money ").append(ActionResolver.formatMoney(a.getMoneyCp())).append('\n');
        out.append("STR ").append(attrs.str()).append(" DEX ").append(attrs.dex()).append(" VIT ").append(attrs.vit())
                .append(" INT ").append(attrs.intel()).append(" AGI ").append(attrs.agi()).append(" LUK ").append(attrs.luk()).append('\n');
        out.append("Affinities: ").append(store.affinities.findByCharacterId(a.getId()).stream()
                .filter(x -> x.getAffinity() > 0).map(x -> x.getElement() + " " + x.getAffinity()).collect(Collectors.joining(", "))).append('\n');
        out.append("Known powers: ").append(store.characterPowers.findByCharacterId(a.getId()).stream().map(p -> {
            PowerDef def = GameDefs.read(p.getPower().getDefinition(), PowerDef.class);
            return p.getPower().getName() + " (" + p.getPower().getType() + (def.description() == null ? "" : ": " + def.description()) + ")";
        }).collect(Collectors.joining("; "))).append('\n');
        RulesHelper.Needs needs = store.needsOf(a);
        out.append("Condition: ").append(needs.hunger().equals("Fine") ? "not hungry" : needs.hunger().toLowerCase()).append(", ")
                .append(needs.tiredness().equals("Fine") ? "rested" : needs.tiredness().toLowerCase()).append('\n');
        String soulWeapon = SoulWeaponCatalog.describeForAi(a.getSoulWeapon(), a.getLevel());
        if (soulWeapon != null) out.append("Soul-bound weapon: ").append(soulWeapon).append('\n');
        if (SoulWeaponCatalog.RIFT_REVOLVER.equals(a.getSoulWeapon())) {
            int capacity = SoulWeaponCatalog.revolverCapacity(SoulWeaponCatalog.level(a.getLevel()));
            int fired = store.flagInt(a.getGame().getId(), ActionResolver.REVOLVER_SHOTS_FIRED);
            out.append("Revolver rounds loaded: ").append(capacity - fired).append(" of ").append(capacity).append('\n');
        }
        List<DtInventory> items = store.inventory.findByCharacterId(a.getId());
        out.append("Equipped: ").append(items.stream().filter(i -> i.getSlot() != null).map(i -> i.getItem().getName()).collect(Collectors.joining(", "))).append('\n');
        out.append("Carrying: ").append(items.stream().filter(i -> i.getSlot() == null && i.getStoredAt() == null).map(i -> i.getItem().getName() + " ×" + i.getQuantity() + sellsFor(i)).collect(Collectors.joining(", "))).append('\n');
        List<String> elsewhere = items.stream().filter(i -> i.getStoredAt() != null)
                .map(i -> i.getItem().getName() + " ×" + i.getQuantity() + sellsFor(i) + " at " + i.getStoredAt().getName()).toList();
        if (!elsewhere.isEmpty()) out.append("Owned but too big to carry: ").append(String.join(", ", elsewhere)).append('\n');
        out.append(unclaimedLine(game, a));
        List<String> bookings = store.relevantBookings(game).stream().map(b -> {
            String place = b.getLocation() == null ? "" : " at " + b.getLocation().getName();
            return GameStore.isActive(b, game)
                    ? b.getLabel() + place + ", paid until the morning of Day " + b.getEndDay()
                    : b.getLabel() + place + ", ENDED on the morning of Day " + b.getEndDay();
        }).toList();
        if (!bookings.isEmpty()) out.append("Paid bookings: ").append(String.join("; ", bookings)).append('\n');
        List<String> statuses = store.activeStatuses.findByCharacterId(a.getId()).stream().map(s -> s.getStatusEffect().getName()).toList();
        if (!statuses.isEmpty()) out.append("Affected by: ").append(String.join(", ", statuses)).append('\n');
        return out.toString();
    }

    private String unclaimedLine(DtGame game, DtCharacter avatar) {
        if (avatar.getLocation() == null) return "";
        Map<String, Long> counts = new LinkedHashMap<>();
        Map<String, Long> values = new LinkedHashMap<>();
        for (DtEncounterEnemy corpse : store.enemies.findByGameIdAndCorpseLocationId(game.getId(), avatar.getLocation().getId())) {
            String name = corpse.getMonster().getName() + " Corpse";
            counts.merge(name, 1L, Long::sum);
            values.put(name, RulesHelper.monsterMaterialValueCp(corpse.getMonster().getRankCode(), corpse.getMonster().getLevel()));
        }
        if (counts.isEmpty()) return "";
        return "Unclaimed corpses here, owned by no one: " + counts.entrySet().stream()
                .map(e -> e.getKey() + " ×" + e.getValue() + " (would sell for " + ActionResolver.formatMoney(values.get(e.getKey())) + " each)")
                .collect(Collectors.joining(", ")) + "\n";
    }

    private static String sellsFor(DtInventory entry) {
        long value = ActionResolver.saleValueCp(entry.getItem());
        return value > 0 ? " (sells for " + ActionResolver.formatMoney(value) + " each)" : "";
    }

    private String npcLine(DtGame game, DtCharacter npc) {
        StringBuilder out = new StringBuilder("- ").append(npc.getName());
        out.append(" (").append(npc.getAge() == null ? "not human" : npc.getSex() + ", " + npc.getAge()).append(", ").append(npc.getOccupation()).append(", level ").append(npc.getLevel()).append(", ").append(npc.getStatus());
        if (Boolean.TRUE.equals(npc.getIsCompanion())) out.append(", companion");
        if (Boolean.TRUE.equals(npc.getIsTraveling())) out.append(", traveling with the avatar for now, free to leave");
        if (Boolean.TRUE.equals(npc.getSceneAlly())) out.append(", fighting at the avatar's side");
        out.append("): ").append(npc.getPersonality());
        cardPart(out, "looks", npc.getAppearance());
        cardPart(out, "voice", npc.getVoice());
        cardPart(out, "wants", npc.getWantText());
        cardPart(out, "fears", npc.getFearText());
        cardPart(out, "won't do", npc.getWontDo());
        cardPart(out, "under pressure", npc.getUnderPressure());
        cardPart(out, "when losing a fight", npc.getWhenLosing());
        cardPart(out, "secret, hidden from everyone", npc.getSecret());
        cardPart(out, "wound, which shows in what they do and is said aloud only when the moment earns it", npc.getWound());
        cardPart(out, "right now", npc.getMood());
        cardPart(out, "calls the avatar", npc.getCallsAvatar());
        cardPart(out, THEORY_LABEL, npc.getAvatarTheory());
        cardPart(out, "since the avatar last saw them", npc.getOffscreenNote());
        cardPart(out, "likes", npc.getLikes());
        cardPart(out, "dislikes", npc.getDislikes());
        cardPart(out, "lost for good", Limbs.describe(npc.getInjuries()));
        cardPart(out, "carries", npc.getGear());
        String skills = skillLine(store.skillsOf(npc));
        out.append("; ").append(skills.isEmpty() ? "no skills" : "their only skills: " + skills);
        cardPart(out, "affected by", String.join(", ", store.activeStatuses.findByCharacterId(npc.getId()).stream().map(s -> s.getStatusEffect().getName()).toList()));
        cardPart(out, "attitude to romance", npc.getRomanceAttitude());
        store.npcRelationships.findByGameId(game.getId()).stream()
                .filter(r -> r.getNpcA().getId().equals(npc.getId()) || r.getNpcB().getId().equals(npc.getId()))
                .filter(r -> r.getLabel() != null && !r.getLabel().isBlank())
                .map(r -> (r.getNpcA().getId().equals(npc.getId()) ? r.getNpcB() : r.getNpcA()).getName() + ": " + r.getLabel())
                .reduce((a, b) -> a + ", " + b)
                .ifPresent(bonds -> out.append("; bonds: ").append(bonds));
        store.relationships.findByGameIdAndNpcId(game.getId(), npc.getId()).ifPresent(rel -> {
            out.append("; Friendship ").append(RulesHelper.friendshipTier(rel.getFriendship()));
            if (rel.getAffection() != null) out.append(", Affection ").append(RulesHelper.affectionTier(rel.getAffection()));
            if (!"none".equals(rel.getRomanceStatus())) out.append(", ").append(rel.getRomanceStatus());
        });
        List<String> owns = store.inventory.findByCharacterId(npc.getId()).stream().map(i -> i.getItem().getName() + " ×" + i.getQuantity()).toList();
        if (!owns.isEmpty()) out.append("; owns: ").append(String.join(", ", owns));
        List<String> knows = store.npcKnowledge.findByNpcId(npc.getId()).stream().map(k -> k.getFact().getFact()).toList();
        if (!knows.isEmpty()) out.append("; knows: ").append(String.join("; ", knows));
        return out.toString();
    }

    private static void cardPart(StringBuilder out, String label, String value) {
        if (value != null && !value.isBlank()) out.append("; ").append(label).append(": ").append(value);
    }

    /** Enough to bring someone back into the story, without paying for a full card they aren't using. */
    private String awayLine(DtGame game, DtCharacter npc) {
        StringBuilder out = new StringBuilder("- ").append(npc.getName()).append(" (").append(npc.getOccupation()).append(", ").append(npc.getStatus())
                .append(npc.getLocation() == null ? "" : ", last known at " + npc.getLocation().getName()).append("): ").append(npc.getPersonality());
        store.relationships.findByGameIdAndNpcId(game.getId(), npc.getId()).ifPresent(rel -> out.append("; Friendship ").append(RulesHelper.friendshipTier(rel.getFriendship())));
        cardPart(out, "lost for good", Limbs.describe(npc.getInjuries()));
        cardPart(out, "carries", npc.getGear());
        cardPart(out, THEORY_LABEL, npc.getAvatarTheory());
        cardPart(out, "since the avatar last saw them", npc.getOffscreenNote());
        return out.toString();
    }

    /** A crowd is counted, not described: how many are left says more than how hurt it is. */
    static String condition(DtEncounterEnemy enemy) {
        if (ActionResolver.isCrowd(enemy)) return "about " + enemy.getHeadcount() + " of " + enemy.getStartHeadcount() + " left";
        String health = healthWord(enemy.getHp(), enemy.getMaxHp());
        boolean active = Boolean.TRUE.equals(enemy.getActive());
        String affected = active && enemy.getStatuses() != null && !enemy.getStatuses().isBlank() ? ", " + SkillTemplates.describe(enemy.getStatuses()) : "";
        if (!Limbs.any(enemy.getInjuries())) return health + affected;
        return health + ", " + Limbs.describe(enemy.getInjuries()) + affected;
    }

    private static String prisonerLine(DtEncounterEnemy prisoner) {
        return Limbs.any(prisoner.getInjuries()) ? prisoner.getLabel() + " (" + Limbs.describe(prisoner.getInjuries()) + ")" : prisoner.getLabel();
    }

    static String healthWord(int hp, int maxHp) {
        double ratio = (double) hp / Math.max(1, maxHp);
        if (ratio > 0.75) return "barely hurt";
        if (ratio > 0.4) return "wounded";
        if (ratio > 0.15) return "badly wounded";
        return "near death";
    }
}
