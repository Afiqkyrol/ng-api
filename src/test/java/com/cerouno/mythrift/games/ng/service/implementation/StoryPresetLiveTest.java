package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.engine.GeminiClient;
import com.cerouno.mythrift.games.ng.engine.GeminiClient.Turn;
import com.cerouno.mythrift.games.ng.engine.StoryPrompts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.Mockito;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * A new preset's first turns on the real model, before it is saved (docs/games/story/02-daily-spin.md). Off unless
 * PRESET_LIVE=1; PRESET_DIR holds world.txt and prologue.txt, GEMINI_KEY the key, PRESET_MODEL the model. Prints the
 * replies; nothing is saved.
 */
@EnabledIfEnvironmentVariable(named = "PRESET_LIVE", matches = "1")
class StoryPresetLiveTest {

    @Test
    void firstTurns() throws Exception {
        Path dir = Path.of(System.getenv("PRESET_DIR"));
        String world = Files.readString(dir.resolve("world.txt"), StandardCharsets.UTF_8);
        String prologue = Files.readString(dir.resolve("prologue.txt"), StandardCharsets.UTF_8);
        String model = System.getenv("PRESET_MODEL");
        GeminiClient gemini = new GeminiClient(Mockito.mock(AiUsageTracker.class), System.getenv("GEMINI_KEY"), model, -1);
        String system = StoryPrompts.NARRATOR + "\n\nWriting style: " + StoryPrompts.styleGuide(null)
                + "\n\n# The story, as its creator wrote it\n" + world
                + "\n\n# The player's character\nName: Su Qing\nSex: male\nFighting ability: none stated."
                + "\n\n# Memories\n## Long-term\n(None yet.)\n\n## People met\n(None yet.)\n\n## Goal\n(None yet.)\n\n## Status\n(Not recorded yet.)";
        String spinLine = StorySpin.status(1, 0);
        List<Turn> talk = new ArrayList<>();
        talk.add(new Turn("user", "(The story begins.)"));
        talk.add(new Turn("model", prologue));

        // 1. The panel at the start
        talk.add(new Turn("user", "Su Qing: /system\n(Don't continue the story, and let no time pass. The player calls their power: "
                + "show its full panel now, exactly as the world lays it out, with the true numbers given here. " + spinLine + ")"));
        String panel = gemini.text(model, "story", system, talk, 1200);
        System.out.println("\n===== /system\n" + panel);
        talk.add(new Turn("model", panel));

        // 2. The first spin, rolled in code
        StorySpin.Rolled rolled = StorySpin.roll(new Random(26), 1, 100, 0, null, 0, 0);
        String spin = StorySpin.directive(rolled, 0, 100, 0);
        talk.add(new Turn("user", "Su Qing: /spin\n(" + spin + " " + StorySpin.status(0, rolled.sinceRare()) + ")"));
        String spun = gemini.text(model, "story", system, talk, 1200);
        System.out.println("\n===== /spin (rolled: " + rolled.results() + ")\n" + spun);
        talk.add(new Turn("model", spun));

        // 3. An ordinary turn in the queue: no mission may appear
        talk.add(new Turn("user", "Su Qing: *I look around the queue, then quietly ask the freckled girl behind me how long she has been waiting.*\n("
                + StorySpin.status(0, rolled.sinceRare()) + ")"));
        String scene = gemini.text(model, "story", system, talk, 1500);
        System.out.println("\n===== ordinary turn\n" + scene);
    }
}
