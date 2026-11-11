package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.FightEntryDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.HighlightDto;
import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.games.ng.entity.DtEncounterEnemy;
import com.cerouno.mythrift.games.ng.entity.DtTurn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tells the reader who is who in a scene: the names to mark as an ally, an enemy or someone else who's there. Each turn keeps its own
 * list, because the people in a scene change and old scenes should stay marked the way they were.
 */
public final class SceneNames {

    public static final String ALLY = "ally";
    public static final String ENEMY = "enemy";
    public static final String NEUTRAL = "neutral";
    /** Someone met before who isn't in this scene, but may be talked about. */
    public static final String KNOWN = "known";

    private SceneNames() {
    }

    /** Longest names first, so "Scarred High Orc" is matched before anything shorter inside it. */
    public static List<HighlightDto> current(GameStore store, Long gameId) {
        Map<String, HighlightDto> names = new LinkedHashMap<>();
        List<DtEncounterEnemy> enemies = new ArrayList<>(store.enemies.findByGameIdAndActiveTrue(gameId));
        enemies.addAll(store.enemies.findByGameIdAndMoraleState(gameId, "surrendered"));
        for (DtEncounterEnemy enemy : enemies) {
            String kind = enemy.getNpc() != null ? Appraisal.PERSON : Appraisal.ENEMY;
            Long id = enemy.getNpc() != null ? enemy.getNpc().getId() : enemy.getId();
            add(names, enemy.getLabel(), ENEMY, kind, id);
            if (enemy.getNpc() != null) addPerson(names, enemy.getNpc(), ENEMY);
            // Prose may shorten "Scarred High Orc" to "scarred orc".
            String[] words = enemy.getLabel().split(" ");
            if (enemy.getHeadcount() != null) {
                // "the orc army", or simply "the army".
                add(names, words[words.length - 2] + " " + words[words.length - 1], ENEMY, kind, id);
                add(names, words[words.length - 1], ENEMY, kind, id);
            } else if (enemy.getNpc() == null && words.length > 2) {
                add(names, words[0] + " " + words[words.length - 1], ENEMY, kind, id);
                // "Scarred High Orc Chief" may be written without the rank.
                if (enemy.getLabel().endsWith(" Chief")) add(names, enemy.getLabel().substring(0, enemy.getLabel().length() - " Chief".length()), ENEMY, kind, id);
            }
        }
        store.fightingAllies(gameId).forEach(ally -> addPerson(names, ally, ALLY));
        List<DtCharacter> people = store.characters.findByGameIdAndIsPlayerFalse(gameId);
        people.stream().filter(npc -> Boolean.TRUE.equals(npc.getInScene()) && !"dead".equals(npc.getStatus())).forEach(npc -> addPerson(names, npc, NEUTRAL));
        people.forEach(npc -> addPerson(names, npc, KNOWN));
        return sorted(names);
    }

    /** Whoever was there at the start of the turn stays marked, even if they died or left during it. The earlier side wins. */
    public static List<HighlightDto> merge(List<HighlightDto> before, List<HighlightDto> after) {
        Map<String, HighlightDto> names = new LinkedHashMap<>();
        before.forEach(h -> names.putIfAbsent(h.name().toLowerCase(), h));
        after.forEach(h -> names.putIfAbsent(h.name().toLowerCase(), h));
        return sorted(names);
    }

    private static void addPerson(Map<String, HighlightDto> names, DtCharacter person, String side) {
        add(names, person.getName(), side, Appraisal.PERSON, person.getId());
        String first = person.getName().split(" ")[0];
        if (first.length() > 2) add(names, first, side, Appraisal.PERSON, person.getId());
    }

    private static void add(Map<String, HighlightDto> names, String name, String side, String kind, Long id) {
        if (name != null && !name.isBlank()) names.putIfAbsent(name.toLowerCase(), new HighlightDto(name, side, kind, id));
    }

    private static List<HighlightDto> sorted(Map<String, HighlightDto> names) {
        return names.values().stream().sorted(Comparator.comparingInt((HighlightDto h) -> h.name().length()).reversed()).toList();
    }

    public static List<HighlightDto> readHighlights(DtTurn turn) {
        if (turn.getHighlights() == null || turn.getHighlights().isBlank()) return List.of();
        return Arrays.asList(GameDefs.read(turn.getHighlights(), HighlightDto[].class));
    }

    public static List<FightEntryDto> readFightReport(DtTurn turn) {
        if (turn.getFightReport() == null || turn.getFightReport().isBlank()) return List.of();
        return Arrays.asList(GameDefs.read(turn.getFightReport(), FightEntryDto[].class));
    }
}
