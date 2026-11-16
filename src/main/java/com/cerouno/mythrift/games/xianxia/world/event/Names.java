package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.List;

/** Generated NPC names from {@code names.json}: a family name and a given name (15-npcs.md, Generation). */
public final class Names {

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<String> family, List<String> male, List<String> female) {
    }

    private final File file;

    private Names(File file) {
        this.file = file;
    }

    public static Names load() {
        return new Names(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "names.json", new TypeReference<File>() {
        }));
    }

    /** "Lin Feng", or with a two-syllable given name, "Su Xueling". */
    public String name(String gender, Rng rng) {
        List<String> given = "female".equals(gender) ? file.female() : file.male();
        String first = rng.pick(given);
        if (rng.chance(0.35)) first = first + rng.pick(given).toLowerCase();
        return rng.pick(file.family()) + " " + first;
    }
}
