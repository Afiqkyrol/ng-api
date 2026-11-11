package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.SceneEdit;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.SceneEdits;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A fresh reader checks each scene for lines that don't make sense, because the writer can't reliably catch its own. It's a helper:
 * if it fails, the scene stands as written. It only swaps exact sentences, so it can't rewrite a scene or quietly change what happened.
 */
@Component
public class SceneEditor {

    private static final Logger log = LoggerFactory.getLogger(SceneEditor.class);

    private static final int MAX_EDITS = 8;
    /** A clearer line can be longer, but a fix this much longer is adding something new. */
    private static final int MAX_GROWTH_CHARS = 150;

    public record Result(String scene, List<SceneEdit> applied) {
    }

    private final AiService ai;

    public SceneEditor(AiService ai) {
        this.ai = ai;
    }

    public Result edit(String avatarName, String previousScene, String engineResults, String playerInput, String scene) {
        try {
            SceneEdits edits = ai.editScene(previousScene, engineResults, playerInput, scene);
            return apply(scene, edits == null ? List.of() : edits.edits(), avatarName);
        } catch (BusinessException e) {
            log.warn("Scene left as written: {}", e.getMessage());
            return new Result(tidyQuotes(scene), List.of());
        }
    }

    public static final String NO_GAME_WORDS = "Write this as a story, not a game. Outside of what people say, never use words such as critical hit, weak point, HP, MP or XP. Just show the blow landing where it lands.";
    private static final Pattern SPOKEN = Pattern.compile("[\"“][^\"”]*[\"”]");
    private static final Pattern GAME_PHRASES = Pattern.compile("\\b(critical hits?|crits?|weak points?|hit points?|experience points?|level(s|ed)? up)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern GAME_STATS = Pattern.compile("\\b(HP|MP|XP)\\b");
    /** "That hurt." it says: a full stop before a lowercase speech tag should be a comma. */
    private static final Pattern LINE_ENDS_TOO_SOON = Pattern.compile("\\.([\"”] (?:he|she|it|they) [a-z]+\\b)");

    /**
     * A fix only counts if its sentence appears exactly once, so a misquote can't change the wrong place. It also can't add the
     * avatar's name, because the editor doesn't know who has been told it, and a stranger calling them by name is worse than any unclear line.
     */
    public static Result apply(String scene, List<SceneEdit> proposed, String avatarName) {
        String text = scene;
        List<SceneEdit> applied = new ArrayList<>();
        for (SceneEdit edit : proposed == null ? List.<SceneEdit>of() : proposed) {
            if (applied.size() == MAX_EDITS) break;
            if (edit == null || edit.original() == null || edit.replacement() == null) continue;
            String original = edit.original().strip();
            String replacement = edit.replacement().strip();
            if (original.isEmpty() || replacement.isEmpty() || original.equals(replacement)) continue;
            if (replacement.length() > original.length() + MAX_GROWTH_CHARS) continue;
            if (addsName(original, replacement, avatarName)) continue;
            int first = text.indexOf(original);
            if (first < 0 || text.indexOf(original, first + 1) >= 0) continue;
            text = text.substring(0, first) + replacement + text.substring(first + original.length());
            applied.add(new SceneEdit(original, replacement));
        }
        return new Result(tidyQuotes(text), applied);
    }

    /** Game words outside of what people say break the story. Someone can still shout that its neck is the weak point. */
    public static boolean usesGameWords(String scene) {
        if (scene == null) return false;
        String story = SPOKEN.matcher(scene).replaceAll(" ");
        return GAME_PHRASES.matcher(story).find() || GAME_STATS.matcher(story).find();
    }

    /** A doubled or unclosed quote mark shows up on the page and confuses who is speaking. Each paragraph is checked on its own. */
    public static String tidyQuotes(String scene) {
        String[] paragraphs = LINE_ENDS_TOO_SOON.matcher(scene.replace("\"\"", "\"")).replaceAll(",$1").split("\n", -1);
        for (int i = 0; i < paragraphs.length; i++) {
            long marks = paragraphs[i].chars().filter(c -> c == '"').count();
            if (marks % 2 == 1) paragraphs[i] = paragraphs[i].stripTrailing() + "\"";
        }
        return String.join("\n", paragraphs);
    }

    private static boolean addsName(String original, String replacement, String avatarName) {
        if (avatarName == null || avatarName.isBlank()) return false;
        Pattern name = Pattern.compile("\\b" + Pattern.quote(avatarName.trim().split(" ")[0]) + "\\b", Pattern.CASE_INSENSITIVE);
        return name.matcher(replacement).find() && !name.matcher(original).find();
    }
}
