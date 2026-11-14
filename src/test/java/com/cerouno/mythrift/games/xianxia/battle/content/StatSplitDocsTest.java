package com.cerouno.mythrift.games.xianxia.battle.content;

import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Every art's stat split in the game (branches.json) is the one its doc gives (docs/games/xianxia/branches/*.md,
 * the "Stat split" line). They drifted apart once, unnoticed, and Shield, Saber and the precision arts were weak for
 * it; this keeps the next drift from going unnoticed. Change both together.
 */
class StatSplitDocsTest {

    private static final Path DOCS = Path.of("docs", "games", "xianxia", "branches");
    /** A doc's file name when it isn't the art's id with dashes. */
    private static final Map<String, String> FILES = Map.of(
            "fist", "fist-arts", "iron_body", "iron-body", "blood", "blood-refining", "beast", "beast-taming",
            "artifact", "artifact-refining");
    private static final Pattern PART = Pattern.compile("(\\d+)\\s+(Physique|Essence|Divine Sense|Agility|Comprehension|Dao Heart)");

    @Test
    void everyArtsStatSplitIsTheOneItsDocGives() throws IOException {
        Content content = Content.load();
        List<String> wrong = new ArrayList<>();
        int checked = 0;
        for (BranchDef b : content.branches()) {
            if (b.kind() != BranchDef.Kind.BRANCH || b.npcOnly()) continue;
            Path doc = DOCS.resolve(FILES.getOrDefault(b.id(), b.id().replace('_', '-')) + ".md");
            assertTrue(Files.exists(doc), b.id() + " has a doc at " + doc);
            String line = Files.readAllLines(doc).stream().filter(l -> l.contains("Stat split")).findFirst()
                    .orElseThrow(() -> new AssertionError(doc + " has no Stat split line"));
            Map<Stat, Integer> written = split(line);
            if (written.isEmpty()) fail(doc + ": no split found in \"" + line + "\"");
            Map<Stat, Integer> game = new EnumMap<>(Stat.class);
            game.putAll(b.gains());
            if (!written.equals(game)) wrong.add(b.id() + ": the game has " + game + ", " + doc.getFileName() + " says " + written);
            checked++;
        }
        assertTrue(checked >= 28, "checked " + checked + " arts");
        assertEquals(List.of(), wrong, "art stat splits that differ from their docs");
    }

    /** The split in a doc's line: the last bold run with numbers in it ("**3 Physique, 1 Divine Sense**"). */
    static Map<Stat, Integer> split(String line) {
        // Split on the bold markers: the odd pieces are the bold runs
        String[] pieces = line.split("\\*\\*", -1);
        String last = null;
        for (int i = 1; i < pieces.length; i += 2) if (pieces[i].matches(".*\\d.*")) last = pieces[i];
        Map<Stat, Integer> out = new EnumMap<>(Stat.class);
        if (last == null) return out;
        Matcher m = PART.matcher(last);
        while (m.find()) out.merge(Stat.valueOf(m.group(2).toUpperCase().replace(' ', '_')), Integer.parseInt(m.group(1)), Integer::sum);
        return out;
    }
}
