package com.cerouno.mythrift.games.ng.world;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The memory step's smaller form (v2, phase 2): the second read of a turn, in the same verbs as the narrator's change lines,
 * so the two can be compared. It replaces today's things, money, home and sect reports (build plan: "Reused or replaced").
 */
public final class ChangeForm {

    private ChangeForm() {
    }

    /** What sort of thing an item is, for the game's prices and caps (as today's item effects). */
    public static final List<String> SORTS = List.of("pill:cultivation", "pill:healing", "pill:breakthrough", "pill:fight", "talisman",
            "material", "manual", "recipe", "gear:weapon", "gear:armour", "gear:accessory", "treasure", "token", "food", "other", "place");

    public static final List<String> OPS = List.of("give", "pay", "use", "steal", "lend", "return", "join", "leave", "name", "trait",
            "dies", "tells", "promise", "moves", "note");

    /** One change as the memory step reports it: plain words, read into a {@link Change} by {@link #toChange}. */
    public record Item(String op, String kind, String who, String from, String to, String thing, Integer count, String amount,
                       String group, String rank, String name, Boolean falseName, String trait, String value, String cause,
                       String until, String about, String when, String place, String note, String grade, String sort,
                       Integer tier) {
        public Item(String op, String kind, String who, String from, String to, String thing, Integer count, String amount,
                    String group, String rank, String name, Boolean falseName, String trait, String value, String cause,
                    String until, String about, String when, String place, String note, String grade, String sort) {
            this(op, kind, who, from, to, thing, count, amount, group, rank, name, falseName, trait, value, cause, until, about, when,
                    place, note, grade, sort, null);
        }
    }

    /** Added to the memory step's instructions in a v2 story. */
    public static final String INSTRUCTION = """

            changes: every lasting change the newest exchange itself made to who has what, who belongs where, who is who and \
            who knows what, one entry each, in these ops (names as the story gives them; "Lin Feng" for the player's character \
            by his name):
            give: from gives to a thing (thing, count). He found or looted it: from "world". A sale's goods are a give and \
            its price a pay.
            pay: from pays to an amount of money ("15 copper", "2 silver", "3 low-grade spirit stones").
            use: who used up a thing (a pill swallowed, a talisman burned): who, thing, count.
            steal: to (the thief) took from from (the victim) a thing or an amount.
            lend: from lets to use a thing that stays someone else's: a sect's cave or room assigned to him (group: the sect; \
            until: "while a member"), a borrowed sword (until: "until returned"), a rented room (until: "until Day N"), a \
            home someone lets him stay in (until: "while allowed").
            return: from gives back to its owner something lent to him.
            join: who joins or rises in group (a sect, clan, family, guild, brotherhood) as rank. leave: who leaves group \
            (rank: left or expelled).
            name: whenever someone's name is said or learned for the first time: who = how the story called them before \
            (the label on their card, "the purple-haired woman"), name = the name; falseName true when it isn't their own. \
            A title or a way of addressing someone ("Lady", "Young Master", "Senior Brother") is never a name.
            trait: who's trait (hair, eyes, face, build, scar, root, voice) is value; cause: what changed it, when it changed.
            dies: who died; cause.
            tells: who tells to something (about) they now know and that matters later (news, a secret, his deeds, a lie), \
            never small talk and never a name; a listener knows only what was said to them or what they saw.
            promise: from owes to something (thing, amount or about), when: its condition or day.
            moves: who is now at place (someone other than the player's character; his own place is in cultivation.at).
            note: a lasting fact about who that no other op fits; never a passing moment (being treated, resting, talking).
            One change per entry, never two in one.
            For a thing given, used, stolen or lent, also sort (pill:cultivation, pill:healing, pill:breakthrough, pill:fight, \
            talisman, material, manual, recipe, gear:weapon, gear:armour, gear:accessory, treasure, token, food, other, or \
            place for a cave, house or room) and grade as the story says it. For a place given or lent, also tier: how good             a place it is to cultivate in, 0 a bare hut or shelter, 1 a plain room or cave, 2 a good one with some spirit Qi, 3 a             fine cave or courtyard on rich Qi (a core disciple's), 4 a place on a spirit vein's heart (an elder's or better).
            kind: happened, or rumoured when it is only talk, claimed when someone says it and it may be false, imagined for a \
            dream or illusion, promised for what is only promised. Leave out what didn't change; an empty list when nothing did.""";

    private static final Map<String, Object> TEXT = Map.of("type", "string");
    private static final Map<String, Object> INT = Map.of("type", "integer");

    /** The JSON form of one item, for the memory step's schema. */
    public static Map<String, Object> itemSchema() {
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("op", Map.of("type", "string", "enum", OPS));
        props.put("kind", Map.of("type", "string", "enum", List.of(World.HAPPENED, World.RUMOURED, World.CLAIMED, World.IMAGINED, World.PROMISED)));
        for (String f : List.of("who", "from", "to", "thing")) props.put(f, TEXT);
        props.put("count", INT);
        for (String f : List.of("amount", "group", "rank", "name")) props.put(f, TEXT);
        props.put("falseName", Map.of("type", "boolean"));
        for (String f : List.of("trait", "value", "cause", "until", "about", "when", "place", "note", "grade")) props.put(f, TEXT);
        props.put("sort", Map.of("type", "string", "enum", SORTS));
        props.put("tier", Map.of("type", "integer"));
        return Map.of("type", "object", "properties", props, "required", List.of("op"), "propertyOrdering", new ArrayList<>(props.keySet()));
    }

    public static Map<String, Object> listSchema() {
        return Map.of("type", "array", "items", itemSchema());
    }

    /** The memory step's items as changes (unreadable ones dropped). */
    public static List<Change> toChanges(List<Item> items) {
        List<Change> out = new ArrayList<>();
        if (items == null) return out;
        for (Item i : items) {
            Change c = toChange(i);
            if (c != null) out.add(c);
            // a place's quality, as the story shows it (0 a bare shelter … 4 a spirit vein's heart): a trait of the place
            Change t = tierOf(i.thing(), i.tier());
            if (c != null && t != null) out.add(t);
        }
        return out;
    }

    /** A place's tier as its trait (0–4), set by the story; null when there is none. */
    public static Change tierOf(String place, Integer tier) {
        if (place == null || place.isBlank() || tier == null) return null;
        int t = Math.max(0, Math.min(4, tier));
        String name = ChangeLines.counted(place).thing();
        return Change.of("trait").who(name == null ? place : name).thingKind(World.PLACE).trait("tier", String.valueOf(t)).cause("the story").build();
    }

    public static Change toChange(Item i) {
        if (i == null || i.op() == null) return null;
        String op = i.op().trim().toLowerCase(Locale.ROOT);
        String kind = i.kind() == null || i.kind().isBlank() || World.HAPPENED.equalsIgnoreCase(i.kind()) ? null : i.kind().trim().toLowerCase(Locale.ROOT);
        Change.Builder b;
        switch (op) {
            case "give" -> {
                Long copper = ChangeLines.money(i.amount());
                if (copper == null && i.thing() != null) copper = ChangeLines.money(i.thing());
                // a gift with no receiver named is to him (the memory step leaves it out)
                b = Change.of("give").from(i.from() != null ? i.from() : World.NOBODY).to(i.to() != null ? i.to() : i.who() != null && i.from() != null ? i.who() : World.HERO);
                if (copper != null) b.copper(copper);
                else thing(b, i);
            }
            case "pay" -> {
                Long copper = ChangeLines.money(i.amount() != null ? i.amount() : i.thing());
                if (copper == null) return null;
                b = Change.of("give").from(i.from()).to(i.to()).copper(copper);
            }
            case "use" -> {
                b = Change.of("give").from(i.who() != null ? i.who() : i.from()).to(World.NOBODY);
                thing(b, i);
            }
            case "steal" -> {
                Long copper = ChangeLines.money(i.amount());
                b = Change.of("steal").from(i.from()).to(i.to());
                if (copper != null) b.copper(copper);
                else thing(b, i);
            }
            case "lend" -> {
                Change lent = ChangeLines.parse("lend: " + i.from() + " -> " + i.to() + " | " + i.thing() + " | "
                        + (i.group() == null ? "" : i.group() + "'s ") + (i.until() == null ? "" : i.until()));
                if (lent == null) return null;
                b = Change.of("lend").from(lent.from()).to(lent.to()).thing(lent.thing()).group(i.group());
                if (lent.whileMember() != null || (i.group() != null && i.until() != null && i.until().toLowerCase(Locale.ROOT).contains("member"))) b.whileMember(i.group());
                if (lent.untilDay() != null) b.untilDay(lent.untilDay());
                if (Boolean.TRUE.equals(lent.untilReturned())) b.untilReturned();
                if (Boolean.TRUE.equals(lent.whileAllowed())) b.whileAllowed();
            }
            case "return" -> b = Change.of("return").from(i.from()).to(i.to()).thing(i.thing());
            case "join" -> b = Change.of("join").who(i.who()).group(i.group()).rank(i.rank());
            case "leave" -> b = Change.of("leave").who(i.who()).group(i.group())
                    .how(i.rank() != null && i.rank().toLowerCase(Locale.ROOT).contains("expel") ? "expelled" : "left");
            case "name" -> {
                b = Change.of("name").who(i.who()).name(i.name());
                if (Boolean.TRUE.equals(i.falseName())) b.claimed(true);
            }
            case "trait" -> b = Change.of("trait").who(i.who()).trait(i.trait(), i.value()).cause(i.cause());
            case "dies" -> b = Change.of("die").who(i.who()).cause(i.cause());
            case "tells" -> b = Change.of("tell").who(i.who() != null ? i.who() : i.from()).to(i.to()).about(i.about() != null ? i.about() : i.note());
            case "promise" -> {
                b = Change.of("promise").from(i.from() != null ? i.from() : i.who()).to(i.to() != null ? i.to() : World.HERO).when(i.when());
                Long copper = ChangeLines.money(i.amount());
                if (copper != null) b.copper(copper);
                else if (i.thing() != null) thing(b, i);
                else b.what(i.about() != null ? i.about() : i.amount());
            }
            case "moves" -> b = Change.of("move").who(i.who()).place(i.place());
            case "note" -> b = Change.of("note").who(i.who()).what(i.note() != null ? i.note() : i.about());
            default -> {
                return null;
            }
        }
        if (kind != null) b.kind(kind);
        return b.build();
    }

    private static void thing(Change.Builder b, Item i) {
        ChangeLines.Counted c = ChangeLines.counted(i.thing());
        b.thing(c.thing() == null ? i.thing() : c.thing()).grade(i.grade()).sort(i.sort());
        if (i.count() != null) b.count(i.count());
        else if (c.count() != null) b.count(c.count());
    }
}
