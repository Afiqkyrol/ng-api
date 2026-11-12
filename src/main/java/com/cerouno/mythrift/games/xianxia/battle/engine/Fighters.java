package com.cerouno.mythrift.games.xianxia.battle.engine;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.content.ProfileCalculator;
import com.cerouno.mythrift.games.xianxia.battle.model.Build;
import com.cerouno.mythrift.games.xianxia.battle.model.Profile;

import java.util.List;

/** Creates fighters from builds. Players and NPC cultivators are the same kind of fighter. */
public final class Fighters {

    private Fighters() {
    }

    /** A fighter from a build; throws if the build breaks the rules. */
    public static Fighter create(Content content, Build build, Fighter.Side side) {
        List<String> errors = ProfileCalculator.validate(build, content);
        if (!errors.isEmpty()) throw new IllegalArgumentException(build.name() + ": " + String.join("; ", errors));
        Profile profile = ProfileCalculator.compute(build, content);
        return Fighter.of(profile, build.name(), side, build.skills().stream().map(content::skill).toList());
    }
}
