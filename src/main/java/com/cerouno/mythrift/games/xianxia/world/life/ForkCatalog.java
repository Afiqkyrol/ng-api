package com.cerouno.mythrift.games.xianxia.world.life;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.Map;

/** Each art's fork options, their names and what they do, read from {@code forks.json} (the art docs' Fork tables). */
public final class ForkCatalog {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Option(String name, String about, String perk) {
    }

    /** fork1: A and B at Lv 20; fork2: by the fork 1 taken, A and B at Lv 40. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Entry(Map<String, Option> fork1, Map<String, Map<String, Option>> fork2) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(Map<String, Entry> forks) {
    }

    private final Map<String, Entry> forks;

    private ForkCatalog(File file) {
        this.forks = file.forks();
    }

    public static ForkCatalog load() {
        return new ForkCatalog(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "forks.json", new TypeReference<File>() {
        }));
    }

    /** An art's fork options, or null when it has none on record. */
    public Entry of(String art) {
        return forks.get(art);
    }
}
