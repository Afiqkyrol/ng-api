package com.cerouno.mythrift.games.xianxia.common;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;

/** Reading the game's JSON content files under {@code src/main/resources/games/xianxia/}. */
public final class Json {

    private static final String BASE = "/games/xianxia/";

    private Json() {
    }

    /** Unknown fields are typos and fail; missing numbers and flags mean 0 / false, which keeps the files short. */
    public static JsonMapper mapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
                .build();
    }

    /** Reads a JSON file under {@code /games/xianxia/}. */
    public static <T> T read(JsonMapper mapper, String file, TypeReference<T> type) {
        try (InputStream in = Json.class.getResourceAsStream(BASE + file)) {
            if (in == null) throw new IllegalStateException("Missing content file " + BASE + file);
            return mapper.readValue(in, type);
        } catch (IOException e) {
            throw new IllegalStateException("Couldn't read " + BASE + file, e);
        }
    }
}
