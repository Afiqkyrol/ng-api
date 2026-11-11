package com.cerouno.mythrift.games.ng.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Splits what the player typed: text in *asterisks* is an action, everything else is the avatar speaking aloud.
 * A missing closing asterisk counts as an action up to the end of the input.
 */
public final class PlayerInputHelper {

    private static final Pattern ACTION = Pattern.compile("\\*+([^*]*)(?:\\*+|$)");

    public static final String SKIP = "skip";
    public static final String CONTINUE = "continue";

    public static final String APPRAISE = "appraise";
    public static final String APPRAISE_FROM_THE_SHEET = "Appraisal Eye isn't used in the story. Click someone's name in the story to open their sheet, then reveal what you want for 5 MP a section. Nothing was spent.";

    private static final Pattern APPRAISING = Pattern.compile("\\b(appraise|appraised|appraising|appraisal)\\b", Pattern.CASE_INSENSITIVE);
    /** "I ask the merchant to appraise it" and "the sword gets appraised" are things other people do. */
    private static final Pattern SOMEONE_ELSE_APPRAISES = Pattern.compile(
            "\\b(ask|asks|asked|asking|have|has|hire|hires|pay|pays|paid|tell|tells|told|request|requests|bring|take|takes)\\b.{0,60}\\b(appraise|appraised|appraisal)\\b|\\b(is|was|be|being|get|gets|got)\\s+appraised\\b",
            Pattern.CASE_INSENSITIVE);
    /** Text with no asterisks is speech, so "can you appraise this?" is fine and only the avatar's own act counts. */
    private static final Pattern SAYS_THEY_APPRAISE = Pattern.compile(
            "^(now\\s+)?(i|i'll|i'm|let me)\\b.{0,40}\\b(appraise|appraised|appraising|appraisal)\\b|^appraise\\b|^(use|activate|cast)\\b.{0,20}\\bappraisal\\b",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern COMMAND = Pattern.compile("^\\s*/([A-Za-z]+)(?:\\s+(.*?))?\\s*$", Pattern.DOTALL);

    public record Segment(boolean action, String text) {
    }

    /** A command to the game such as "/skip until arrived". It's never the avatar's words or actions. */
    public record Command(String name, String argument) {
    }

    private PlayerInputHelper() {
    }

    public static Optional<Command> parseCommand(String input) {
        if (input == null) return Optional.empty();
        Matcher matcher = COMMAND.matcher(input);
        if (!matcher.matches()) return Optional.empty();
        String argument = matcher.group(2);
        return Optional.of(new Command(matcher.group(1).toLowerCase(), argument == null ? "" : argument));
    }

    public static String formatCommandForAi(Command command) {
        String argument = command.argument().replace('<', '(').replace('>', ')');
        return "<command name=\"" + command.name() + "\">" + argument + "</command>";
    }

    public static List<Segment> parse(String input) {
        List<Segment> segments = new ArrayList<>();
        if (input == null) return segments;
        Matcher matcher = ACTION.matcher(input);
        int last = 0;
        while (matcher.find()) {
            add(segments, false, input.substring(last, matcher.start()));
            add(segments, true, matcher.group(1));
            last = matcher.end();
        }
        add(segments, false, input.substring(last));
        return segments;
    }

    private static void add(List<Segment> segments, boolean action, String text) {
        String trimmed = text.trim();
        if (!trimmed.isEmpty()) segments.add(new Segment(action, trimmed));
    }

    /** True when the avatar themselves tries to appraise, which is only done from someone's sheet. */
    public static boolean triesToAppraise(List<Segment> segments) {
        if (!hasAction(segments)) return segments.stream().anyMatch(s -> SAYS_THEY_APPRAISE.matcher(s.text()).find());
        return segments.stream().filter(Segment::action)
                .anyMatch(s -> APPRAISING.matcher(s.text()).find() && !SOMEONE_ELSE_APPRAISES.matcher(s.text()).find());
    }

    public static boolean hasAction(List<Segment> segments) {
        return segments.stream().anyMatch(Segment::action);
    }

    /** The form the AI reads. Angle brackets are replaced so typed text can't pose as these tags. */
    public static String formatForAi(List<Segment> segments) {
        StringBuilder out = new StringBuilder();
        for (Segment segment : segments) {
            String tag = segment.action() ? "action" : "speech";
            String text = segment.text().replace('<', '(').replace('>', ')');
            if (!out.isEmpty()) out.append('\n');
            out.append('<').append(tag).append('>').append(text).append("</").append(tag).append('>');
        }
        return out.toString();
    }
}
