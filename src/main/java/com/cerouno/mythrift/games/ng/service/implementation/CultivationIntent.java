package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.world.ChangeLines;
import com.cerouno.mythrift.games.ng.world.Money;
import com.cerouno.mythrift.games.ng.world.World;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Cultivation Life v2, phase 7 of docs/games/cultivation/03-v2-build-plan.md: what the player tries to do is settled before
 * the narrator writes. Fights and cultivation are already rolled before the reply (Cultivation.fightLine, Cultivation.note);
 * this settles the rest by the blocks: money he pays or offers (is it there?), things he gives, sells or lends (are they his
 * to give: R1), and places he goes into to use (is his use still live: R2). The narrator is told the outcome and writes it;
 * nothing moves here: what the story shows done is read after, as every turn.
 */
final class CultivationIntent {

    private CultivationIntent() {
    }

    /** Only a message with something to settle is read: the read costs a call before the reply. */
    private static final Pattern ACTS = Pattern.compile("(?i)\\b(pay|paid|give|gave|hand|offer|sell|buy|purchase|trade|lend|bribe|tip|donat|gift|enter|go into|step into|sleep in|move into|move in|use)\\w*");

    static boolean worthReading(String input) {
        if (input == null || input.isBlank()) return false;
        String t = input.trim();
        if (t.startsWith("/") || t.startsWith("(")) return false;
        return ACTS.matcher(t).find();
    }

    static final String SYSTEM = """
            You read a player's message in a cultivation story game and list what his character tries to do that moves money, \
            things or places. Only what he does or tries in this message, not what he thinks of or plans for later. act: pay \
            (money to someone), give (a thing to someone), sell, buy, lend (a thing to someone), use (go into, live in or use a \
            place). thing: the thing or place as he names it. count: how many, when said. money: the sum as said ("15 copper", \
            "2 silver", "3 low-grade spirit stones"), when money is named. to: who it goes to or who he deals with. None: an \
            empty list.""";

    record Intent(String act, String thing, Integer count, String money, String to) {
    }

    record Intents(List<Intent> intents) {
    }

    static Map<String, Object> schema() {
        Map<String, Object> text = Map.of("type", "string");
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("act", Map.of("type", "string", "enum", List.of("pay", "give", "sell", "buy", "lend", "use")));
        item.put("thing", text);
        item.put("count", Map.of("type", "integer"));
        item.put("money", text);
        item.put("to", text);
        Map<String, Object> props = new LinkedHashMap<>();
        props.put("intents", Map.of("type", "array", "items", Map.of("type", "object", "properties", item, "required", List.of("act"),
                "propertyOrdering", List.of("act", "thing", "count", "money", "to"))));
        return Map.of("type", "object", "properties", props, "required", List.of("intents"));
    }

    /** The read's input: the message and what he has, so "my sword" and "the cave" can be named as he holds them. */
    static String userText(String hero, String input, CultState c, World w) {
        StringBuilder sb = new StringBuilder();
        sb.append("His character: ").append(hero == null ? "the hero" : hero).append('\n');
        Long copper = CultivationWorld.heroCopper(c);
        if (copper != null) sb.append("His money: ").append(Money.say(copper)).append('\n');
        var items = CultivationWorld.heroItems(c);
        if (!items.isEmpty()) sb.append("His things: ").append(String.join("; ", items.keySet())).append('\n');
        if (w != null) {
            List<String> places = new ArrayList<>();
            for (World.Holding h : w.holdingsOf(World.HERO)) {
                w.thing(h.thing()).filter(t -> World.PLACE.equals(t.kind())).ifPresent(t -> places.add(t.called()));
            }
            if (!places.isEmpty()) sb.append("His places: ").append(String.join("; ", places)).append('\n');
        }
        sb.append("\nThe player's message:\n").append(input);
        return sb.toString();
    }

    /** Each act settled by the rules: a line for the narrator, or none when there is nothing to say. */
    static List<String> settle(Intents in, CultState c, World w, int day) {
        List<String> out = new ArrayList<>();
        if (in == null || in.intents() == null) return out;
        Long has = CultivationWorld.heroCopper(c);
        Map<String, Integer> items = CultivationWorld.heroItems(c);
        for (Intent i : in.intents()) {
            if (i == null || i.act() == null) continue;
            String act = i.act().toLowerCase(Locale.ROOT);
            String to = i.to() == null || i.to().isBlank() ? "" : " to " + i.to().trim();
            Long sum = i.money() == null ? null : ChangeLines.money(i.money());
            if (sum != null && sum > 0 && has != null && (act.equals("pay") || act.equals("buy") || act.equals("give"))) {
                out.add(sum > has
                        ? "He can't pay " + Money.say(sum) + to + ": he has only " + Money.say(has) + ". Write that he can't (he may offer less, or nothing)."
                        : "He has the " + Money.say(sum) + " to pay" + to + "; it is paid only if the story shows it taken.");
                continue;
            }
            if (i.thing() == null || i.thing().isBlank()) continue;
            String thing = i.thing().trim();
            if (act.equals("use")) {
                String why = placeRefusal(w, thing, day);
                if (why != null) out.add(why);
                continue;
            }
            if (!(act.equals("give") || act.equals("sell") || act.equals("lend"))) continue;
            World.Thing place = w == null ? null : w.find(thing).filter(t -> World.PLACE.equals(t.kind())).orElse(null);
            if (place != null) {
                if (!act.equals("lend") && !w.owns(World.HERO, place.id()) && w.holding(World.HERO, place.id(), World.USES).isPresent()) {
                    out.add("He can't " + act + " " + place.called() + ": it is " + w.called(w.holding(World.HERO, place.id(), World.USES).get().from())
                            + "'s, only lent to him (only an owner may sell or give a place away). Write that he can't.");
                }
                continue;
            }
            String held = heldName(items, thing);
            if (held == null) {
                // a gift may be something he picks up or makes in the scene; selling or lending needs it in hand already
                if (!act.equals("give")) out.add("He has no " + thing + ": he can't " + act + " it. Write that he can't.");
                continue;
            }
            int have = items.getOrDefault(held, 0);
            if (i.count() != null && i.count() > have) {
                out.add("He has only " + have + " × " + held + ", not " + i.count() + ".");
                continue;
            }
            World.Thing t = w == null ? null : w.find(held).orElse(null);
            if (t != null && !act.equals("lend") && !w.owns(World.HERO, t.id())) {
                var lent = w.holding(World.HERO, t.id(), World.USES);
                if (lent.isPresent()) {
                    out.add("He can't " + act + " " + held + ": it is " + w.called(lent.get().from()) + "'s, only lent to him (only an owner may sell or give it). Write that he can't.");
                }
                // carried (taken from someone): his to sell or give like his own; the one he took it from keeps a claim (the player, 1 Dec)
            }
        }
        return out;
    }

    /** A place he may no longer use: his use of it ended (membership over, the day passed). */
    private static String placeRefusal(World w, String said, int day) {
        if (w == null) return null;
        World.Thing t = w.find(said).filter(x -> World.PLACE.equals(x.kind())).orElse(null);
        if (t == null || w.owns(World.HERO, t.id()) || w.mayUse(World.HERO, t.id(), day)) return null;
        if (w.holding(World.HERO, t.id(), World.USES).isEmpty()) return null;
        return "His use of " + t.called() + " has ended: it is no longer his to go into, live in or use. Write that he can't, unless its keeper lets him in again.";
    }

    /** His thing by the name said: the same name, or one name inside the other ("the sword" is "Standard-issue sect blade" only when it says so). */
    static String heldName(Map<String, Integer> items, String said) {
        String k = World.key(said);
        if (k.isEmpty()) return null;
        for (String n : items.keySet()) if (World.key(n).equals(k)) return n;
        List<String> near = new ArrayList<>();
        for (String n : items.keySet()) {
            String kn = World.key(n);
            if (kn.contains(k) || k.contains(kn)) near.add(n);
        }
        return near.size() == 1 ? near.get(0) : null;
    }

    /** The narrator's line: what the rules settled before it writes. */
    static String note(List<String> lines) {
        if (lines == null || lines.isEmpty()) return null;
        return "SETTLED BEFORE THIS REPLY (the game's rules, from what he tries in his message; write the outcome as settled, never otherwise): "
                + String.join(" ", lines);
    }
}
