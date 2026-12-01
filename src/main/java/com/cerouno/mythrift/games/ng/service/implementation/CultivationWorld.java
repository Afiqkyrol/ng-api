package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing;
import com.cerouno.mythrift.games.ng.world.Change;
import com.cerouno.mythrift.games.ng.world.Money;
import com.cerouno.mythrift.games.ng.world.World;
import com.cerouno.mythrift.games.ng.world.WorldRules;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Cultivation Life v2's bridge between the building blocks ({@link World}) and the game's numbers ({@link CultState}): the
 * world seeded for a new story and kept in step with the cast cards; the brief the narrator and the memory step read; and
 * what the rules applied, turned into today's effects (things, money, a home, a sect) so the sheet, the caps, the space
 * screen and the stipend keep working as they are (build plan: "Reused or replaced").
 */
final class CultivationWorld {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(CultivationWorld.class);

    private CultivationWorld() {
    }

    private static final Pattern SECT_LIKE = Pattern.compile("(?i)\\b(sect|pavilion|palace|valley|academy|temple|gate|peak|hall|school|mountain|monastery)\\b");

    // ----- Seeding and syncing -----

    /** A v2 story's world at its start: the hero (his root set by the game), his home and his sect as the start sheet has them. */
    static World seed(CultState c, String heroName) {
        World w = World.start(heroName);
        WorldRules.Ctx code = WorldRules.Ctx.at(0, 0, "code");
        List<Change> start = new ArrayList<>();
        if (c != null && c.hero() != null && c.hero().root() != null && !c.hero().root().isBlank()) {
            start.add(Change.of("trait").who(World.HERO).trait("root", c.hero().root()).build());
        }
        if (c != null && c.fxOrEmpty().sect() != null) {
            start.add(Change.of("join").who(World.HERO).group(c.fxOrEmpty().sect()).rank(c.fxOrEmpty().rank()).build());
        }
        if (c != null && c.space() != null && c.space().name() != null) {
            var s = c.space();
            String holding = s.holding() == null ? "owner" : s.holding().toLowerCase(Locale.ROOT);
            if (holding.equals("owner") || s.owner() == null) {
                start.add(Change.of("give").from(World.NOBODY).to(World.HERO).thing(s.name()).thingKind(World.PLACE).build());
            } else {
                Change.Builder b = Change.of("lend").from(s.owner()).to(World.HERO).thing(s.name()).thingKind(World.PLACE);
                if (holding.equals("dweller") && c.fxOrEmpty().sect() != null && s.owner().equalsIgnoreCase(c.fxOrEmpty().sect())) {
                    b.group(s.owner()).whileMember(s.owner());
                } else {
                    b.whileAllowed();
                }
                start.add(b.build());
            }
        }
        return WorldRules.applyAll(w, start, code).world().marked();
    }

    /**
     * The cast cards into the world: each card is one person, its name when heard (a title only as a label, R6), its label,
     * dead when the card says so. Cards stay the cast's record; the world follows them.
     */
    static World syncCards(World w, List<StoryCast.Card> cards) {
        if (w == null || cards == null || cards.isEmpty()) return w;
        World out = w;
        List<World.Thing> things = new ArrayList<>(out.things());
        boolean changed = false;
        for (StoryCast.Card card : cards) {
            if (card == null || card.id == null) continue;
            String name = card.known() && !StoryCast.titleOnly(card.name) ? card.name.trim() : null;
            String label = card.label == null || card.label.isBlank() ? null : card.label.trim();
            if (name == null && label == null) continue;
            int at = -1;
            for (int i = 0; i < things.size(); i++) if (Objects.equals(things.get(i).cardId(), card.id)) at = i;
            if (at < 0) {
                World.Thing byName = null;
                for (World.Thing t : things) {
                    if (t.cardId() != null || !World.PERSON.equals(t.kind())) continue;
                    if (name != null && t.name() != null && World.key(t.name()).equals(World.key(name))
                            || label != null && t.labels().stream().anyMatch(l -> World.key(l).equals(World.key(label)))) {
                        byName = t;
                        break;
                    }
                }
                if (byName != null) at = things.indexOf(byName);
            }
            World.Thing t = at >= 0 ? things.get(at)
                    : new World.Thing("c" + card.id, World.PERSON, null, List.of(), List.of(), Map.of(), List.of(), null, card.id, null);
            World.Thing next = t.withCard(card.id);
            if (name != null && !name.equals(t.name())) {
                List<World.Alias> aliases = new ArrayList<>(t.aliases());
                if (t.name() != null) aliases.add(new World.Alias(t.name(), false));
                next = new World.Thing(next.id(), next.kind(), name, aliases, next.labels(), next.traits(), next.notes(), next.at(), card.id, next.value());
            }
            if (label != null && next.labels().stream().noneMatch(l -> World.key(l).equals(World.key(label)))
                    && (next.name() == null || !World.key(next.name()).equals(World.key(label)))) {
                List<String> labels = new ArrayList<>(next.labels());
                labels.add(label);
                next = new World.Thing(next.id(), next.kind(), next.name(), next.aliases(), labels, next.traits(), next.notes(), next.at(), card.id, next.value());
            }
            if (card.dead() && !next.dead()) {
                Map<String, World.Trait> traits = new LinkedHashMap<>(next.traits());
                traits.put("life", new World.Trait("dead", "the cast's record", null));
                next = new World.Thing(next.id(), next.kind(), next.name(), next.aliases(), next.labels(), traits, next.notes(), next.at(), card.id, next.value());
            }
            if (at < 0) {
                things.add(next);
                changed = true;
            } else if (!next.equals(t)) {
                things.set(at, next);
                changed = true;
            }
        }
        if (!changed) return out;
        return new World(things, out.holdings(), out.members(), out.events(), out.knows(), out.owed(), out.seq(), out.mark());
    }

    // ----- What the readers are told -----

    /**
     * For the narrator, beside the message: what he holds and how, the groups he belongs to, what is owed, and for each
     * person in the scene what they know of him and what has happened, so no one says what they never saw or heard (R5).
     */
    static String note(World w, List<StoryCast.Card> present) {
        if (w == null) return null;
        List<String> parts = new ArrayList<>();
        List<String> holds = holdingsSaid(w, World.HERO);
        if (!holds.isEmpty()) parts.add("What he holds, and how (only an owner may sell or give a thing away): " + String.join("; ", holds) + ".");
        List<String> groups = w.memberships(World.HERO).stream()
                .map(m -> w.called(m.group()) + (m.rank() == null ? "" : " (" + m.rank() + ")")).toList();
        parts.add(groups.isEmpty() ? "He belongs to no sect, clan or group." : "He belongs to: " + String.join("; ", groups) + ".");
        List<String> owed = w.owed().stream().filter(World.Owed::open).map(o -> w.called(o.from()) + " owes " + w.called(o.to()) + " "
                + owedWhat(w, o) + ("overdue".equals(o.state()) ? " (overdue; " + w.called(o.to()) + " minds)" : o.due() == null ? "" : " (due Day " + o.due() + ")"))
                .toList();
        if (!owed.isEmpty()) parts.add("Owed: " + String.join("; ", owed) + ".");
        // phase 6, R7: the dead never come back unless an event brings them back
        List<String> dead = w.things().stream().filter(t -> World.PERSON.equals(t.kind()) && t.dead() && t.name() != null)
                .map(World.Thing::called).toList();
        if (!dead.isEmpty()) parts.add("Dead (they never appear, speak or act; others may remember or mourn them): " + String.join(", ", tail(dead, 15)) + ".");
        if (present != null) {
            for (StoryCast.Card c : present) {
                if (c == null || c.id == null) continue;
                World.Thing t = w.things().stream().filter(x -> c.id.equals(x.cardId())).findFirst().orElse(null);
                if (t == null) continue;
                List<String> knows = w.knowledgeOf(t.id());
                String who = StoryCast.display(c);
                List<String> fixed = new ArrayList<>(t.traits().entrySet().stream().filter(e -> !e.getKey().equals("life"))
                        .map(e -> e.getKey() + " " + e.getValue().value()).toList());
                // phase 6: the looks on their card (a face LoRA's own, where they have one) are as fixed as any trait (R8)
                if (c.looks != null && !c.looks.isBlank()) fixed.add(0, "looks: " + c.looks.trim());
                if (!fixed.isEmpty()) parts.add(who + "'s fixed traits (unchanged unless the story gives a cause): " + String.join(", ", fixed) + ".");
                parts.add(knows.isEmpty()
                        ? who + " knows nothing of what he has done beyond what is in front of them now."
                        : who + " knows only this (nothing else he did or that happened to him): " + String.join("; ", tail(knows, 12)) + ".");
            }
        }
        return parts.isEmpty() ? null : "THE WORLD AS IT STANDS (the game's record; keep to it): " + String.join(" ", parts)
                + " Anyone who wasn't there for something and wasn't told of it knows nothing of it; they may only guess from what is in front of them, as a guess or a question.";
    }

    /** For the memory step: who is who (names and the labels the story used), and what he holds. */
    static String forKeeper(World w) {
        if (w == null) return "";
        StringBuilder sb = new StringBuilder("\n\n# The world's record (v2)");
        List<String> people = new ArrayList<>();
        for (World.Thing t : w.things()) {
            if (!World.PERSON.equals(t.kind()) || World.HERO.equals(t.id())) continue;
            List<String> ways = new ArrayList<>();
            if (t.name() != null) ways.add(t.name());
            ways.addAll(t.labels());
            t.aliases().forEach(a -> ways.add(a.name() + (a.claimedNow() ? " (a false name)" : "")));
            if (!ways.isEmpty()) people.add(String.join(" / ", ways) + (t.dead() ? " (dead)" : ""));
        }
        if (!people.isEmpty()) sb.append("\nPeople, with every way they are called: ").append(String.join("; ", tail(people, 40))).append('.');
        List<String> holds = holdingsSaid(w, World.HERO);
        sb.append("\nHe holds: ").append(holds.isEmpty() ? "nothing recorded" : String.join("; ", holds)).append('.');
        List<String> groups = w.memberships(World.HERO).stream().map(m -> w.called(m.group()) + (m.rank() == null ? "" : " (" + m.rank() + ")")).toList();
        sb.append("\nHe belongs to: ").append(groups.isEmpty() ? "no group" : String.join("; ", groups)).append('.');
        return sb.toString();
    }

    /** Who is who, for the yes-or-no questions: every way each person in the world is called. */
    static List<String> whoIsWho(World w, List<StoryCast.Card> cards) {
        List<String> out = new ArrayList<>();
        if (w == null) return out;
        for (World.Thing t : w.things()) {
            if (!World.PERSON.equals(t.kind())) continue;
            List<String> ways = new ArrayList<>();
            if (t.name() != null) ways.add(t.name());
            ways.addAll(t.labels());
            t.aliases().forEach(a -> ways.add(a.name()));
            if (World.HERO.equals(t.id())) ways.add("he, the player's character");
            StoryCast.Card card = t.cardId() == null || cards == null ? null : cards.stream().filter(c -> t.cardId().equals(c.id)).findFirst().orElse(null);
            if (card != null && card.looks != null && !card.looks.isBlank()) ways.add("looks: " + card.looks.trim());
            if (ways.size() > 1 || card != null) out.add(String.join(", ", ways));
        }
        return out;
    }

    static List<String> holdingsSaid(World w, String who) {
        List<String> out = new ArrayList<>();
        for (World.Holding h : w.holdingsOf(who)) {
            String what = w.called(h.thing()) + (h.count() != null && h.countNow() > 1 ? " × " + h.countNow() : "");
            switch (h.how()) {
                case World.OWNS -> out.add(what + " (his own)");
                case World.MANAGES -> out.add(what + " (he manages it for " + w.called(h.from()) + ")");
                case World.USES -> out.add(what + " (" + w.called(h.from()) + "'s, lent to him" + untilSaid(w, h.until()) + "; not his to sell)");
                case World.CARRIES -> out.add(what + (h.stolenNow() ? " (taken from " + w.called(h.from()) + ", who keeps a claim)" : " (carried for " + w.called(h.from()) + ")"));
                default -> {
                }
            }
        }
        return out;
    }

    private static String untilSaid(World w, World.Until u) {
        if (u == null) return "";
        if (u.member() != null) return " while he is of " + w.called(u.member());
        if (u.day() != null) return " until Day " + u.day();
        if (Boolean.TRUE.equals(u.returned())) return " until he gives it back";
        if (Boolean.TRUE.equals(u.allowed())) return " while allowed";
        return "";
    }

    private static String owedWhat(World w, World.Owed o) {
        if (o.thing() != null) return (o.count() != null && o.count() > 1 ? o.count() + " × " : "") + w.called(o.thing());
        if (o.copper() != null) return Money.say(o.copper());
        return "a promise" + (o.when() == null ? "" : " (" + o.when() + ")");
    }

    private static <T> List<T> tail(List<T> l, int n) {
        return l.size() <= n ? l : l.subList(l.size() - n, l.size());
    }

    // ----- What the rules applied, as today's effects -----

    /** The effects and used things the applied changes make for the hero's sheet and home. */
    record Bridged(List<Effect> effects, List<Thing> used) {
    }

    static Bridged bridge(WorldRules.Batch b, World before) {
        List<Effect> effects = new ArrayList<>();
        List<Thing> used = new ArrayList<>();
        World w = b.world();
        // who the hero paid, and who he gave things to, in this batch: a thing back from them is a trade, not a gift
        List<String> paidTo = new ArrayList<>(), gaveTo = new ArrayList<>();
        for (int i = 0; i < b.steps().size(); i++) {
            WorldRules.Step s = b.steps().get(i);
            if (!s.applied()) continue;
            for (World.Move m : s.heroMoves()) {
                if (m.copper() != null && m.copper() < 0) paidTo.add(m.to());
                if (m.thing() != null && m.count() != null && m.count() < 0) gaveTo.add(m.to());
            }
        }
        for (int i = 0; i < b.steps().size(); i++) {
            WorldRules.Step s = b.steps().get(i);
            Change c = b.changes().get(i);
            if (!s.applied()) continue;
            String op = c.op() == null ? "" : c.op().toLowerCase(Locale.ROOT);
            boolean steal = op.equals("steal");
            for (World.Move m : s.heroMoves()) {
                String other = World.HERO.equals(m.to()) ? m.from() : m.to();
                String otherName = World.NOBODY.equals(other) ? null : w.called(other);
                if (m.thing() == null) {
                    long v = m.copper() == null ? 0 : m.copper();
                    if (v == 0) continue;
                    String source = v > 0
                            ? (steal ? "loot" : World.NOBODY.equals(other) ? "found" : gaveTo.contains(other) ? "trade" : "gift")
                            : (steal ? "stolen" : gaveTo.contains(other) || World.NOBODY.equals(other) ? "trade" : "given");
                    effects.add(new Effect("money", source, otherName, "money", null, null, null, v > 0 ? "gain" : "lose", null,
                            new Coins(Math.abs(v), null, null, null, null, null, null), null, null, null, null, null, null, null));
                    continue;
                }
                String name = w.called(m.thing());
                int n = m.count() == null ? 1 : m.count();
                if (n > 0) {
                    String source = steal ? "loot" : World.NOBODY.equals(other) ? "found" : paidTo.contains(other) ? "trade" : "gift";
                    effects.add(new Effect("item", source, otherName, name, c.sort(), c.grade(), n, "gain", null, null, null, null, null, null,
                            null, null, null));
                } else if (World.NOBODY.equals(m.to()) && !steal) {
                    used.add(new Thing(name, c.sort(), c.grade(), -n, null));
                } else {
                    effects.add(new Effect("item", steal ? "stolen" : paidTo.contains(other) || gaveTo.contains(other) ? "given" : "given",
                            otherName, name, c.sort(), c.grade(), -n, "lose", null, null, null, null, null, null, null, null, null));
                }
            }
            // places: his home, and memberships: his sect, as today's effects read them
            switch (op) {
                case "give" -> {
                    String place = w.find(c.thing()).filter(t -> World.PLACE.equals(t.kind())).map(World.Thing::id).orElse(null);
                    if (place == null) break;
                    if (World.HERO.equals(partyIn(w, c.to())) && w.owns(World.HERO, place)) {
                        String from = partyIn(w, c.from());
                        effects.add(new Effect("home", World.NOBODY.equals(from) ? "found" : paidTo.contains(from) ? "trade" : "gift",
                                World.NOBODY.equals(from) ? null : w.called(from), w.called(place), null, null, null, "gain", null, null,
                                null, null, null, null, "owner", tierFor(w, place), null));
                    } else if (World.HERO.equals(partyIn(w, c.from())) && before.owns(World.HERO, place) && !"share".equalsIgnoreCase(c.how())) {
                        effects.add(new Effect("home", "given", w.called(partyIn(w, c.to())), w.called(place), null, null, null, "lose", null,
                                null, null, null, null, null, null, null, null));
                    }
                }
                case "lend" -> {
                    if (!World.HERO.equals(partyIn(w, c.to()))) break;
                    World.Thing place = w.find(c.thing()).orElse(null);
                    if (place == null) break;
                    if (!World.PLACE.equals(place.kind())) {
                        // a thing lent to him (sect robes, a borrowed sword) is in his hands, though not his to sell (R1)
                        World.Holding lent = w.holding(World.HERO, place.id(), World.USES).orElse(null);
                        effects.add(new Effect("item", "gift", lent == null ? null : w.called(lent.from()), place.called(), c.sort(), c.grade(),
                                1, "gain", null, null, null, null, null, null, null, null, null));
                        break;
                    }
                    World.Holding use = w.holding(World.HERO, place.id(), World.USES).orElse(null);
                    if (use == null) break;
                    String owner = w.called(use.from());
                    String holding = use.until() != null && use.until().day() != null ? "tenant" : "dweller";
                    effects.add(new Effect("home", "gift", owner, place.called(), null, null, null, "gain", null, null, null, null, null, null,
                            holding, tierFor(w, place.id()), null));
                }
                case "join", "rise" -> {
                    if (!World.HERO.equals(partyIn(w, c.who()))) break;
                    String group = w.find(c.group()).map(World.Thing::called).orElse(c.group());
                    if (group == null || !SECT_LIKE.matcher(group).find()) break;
                    effects.add(new Effect("sect", "event", null, group, rankOf(c.rank()), null, null, "gain", null, null, null, null, null, null,
                            null, null, null));
                }
                case "leave" -> {
                    if (!World.HERO.equals(partyIn(w, c.who()))) break;
                    String group = before.find(c.group()).map(World.Thing::called).orElse(c.group());
                    if (group == null || !SECT_LIKE.matcher(group).find()) break;
                    effects.add(new Effect("sect", "event", null, group, null, null, null, "lose", null, null, null, null, null, null,
                            null, null, null));
                }
                default -> {
                }
            }
        }
        return new Bridged(effects, used);
    }

    /** A place's tier: as the story set it, else a sect's place by his rank in it (outer 1, inner 2, core 3, elder 4), else none. */
    static Integer tierFor(World w, String placeId) {
        World.Thing t = w.thing(placeId).orElse(null);
        if (t == null) return null;
        String set = t.trait("tier");
        if (set != null) {
            try {
                return Math.max(0, Math.min(4, Integer.parseInt(set.trim())));
            } catch (NumberFormatException e) {
                // not a number: as if unset
            }
        }
        for (String owner : w.owners(placeId)) {
            if (!World.GROUP.equals(w.thing(owner).map(World.Thing::kind).orElse(null))) continue;
            var m = w.membership(World.HERO, owner).orElse(null);
            if (m == null) continue;
            return switch (rankOf(m.rank())) {
                case "elder" -> 4;
                case "core" -> 3;
                case "inner" -> 2;
                default -> 1;
            };
        }
        return null;
    }

    /**
     * His places as the world has them (build plan: the space screen reads holdings): add, places he owns or uses that his
     * home and places don't list, as the home effects today's code adopts; gone, places the world knows that he no longer
     * holds (given away, a use ended); tiers, places whose tier the world knows and his space shows otherwise. A place the
     * world never heard of is left as it is.
     */
    record Places(List<Effect> add, List<String> gone, Map<String, Integer> tiers) {
    }

    static Places places(World w, CultState c, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st, int day) {
        List<Effect> add = new ArrayList<>();
        List<String> gone = new ArrayList<>();
        Map<String, Integer> tiers = new LinkedHashMap<>();
        if (w == null || c == null) return new Places(add, gone, tiers);
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space> listed = new ArrayList<>();
        if (c.space() != null && c.space().name() != null) listed.add(c.space());
        if (st != null) for (var p : st.propertiesOrEmpty()) if (p != null && p.space() != null && p.space().name() != null) listed.add(p.space());
        java.util.Set<String> held = new java.util.HashSet<>();
        for (World.Holding h : w.holdingsOf(World.HERO)) {
            World.Thing t = w.thing(h.thing()).orElse(null);
            if (t == null || !World.PLACE.equals(t.kind())) continue;
            boolean owned = h.how().equals(World.OWNS);
            if (!owned && !(h.how().equals(World.USES) && w.mayUse(World.HERO, t.id(), day))) continue;
            held.add(t.id());
            Integer tier = tierFor(w, t.id());
            var shown = listed.stream().filter(sp -> sameName(w, t, sp)).findFirst().orElse(null);
            if (shown == null) {
                String holding = owned ? "owner" : h.until() != null && h.until().day() != null ? "tenant" : "dweller";
                add.add(new Effect("home", owned ? "found" : "gift", owned ? null : w.called(h.from()), t.called(), null, null, null, "gain", null,
                        null, null, null, null, null, holding, tier, null));
            } else if (tier != null && shown.tierNow() != tier) {
                tiers.put(shown.name(), tier);
            }
        }
        for (var sp : listed) {
            World.Thing t = w.things().stream().filter(x -> World.PLACE.equals(x.kind()) && sameName(w, x, sp)).findFirst().orElse(null);
            if (t != null && !held.contains(t.id()) && !w.holdingsOn(t.id()).isEmpty()) gone.add(sp.name());
        }
        return new Places(add, gone, tiers);
    }

    private static boolean sameName(World w, World.Thing t, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space sp) {
        java.util.Set<String> names = new java.util.HashSet<>();
        names.add(World.key(sp.name()));
        sp.aliasesOrEmpty().forEach(a -> names.add(World.key(a)));
        if (names.contains(World.key(t.called()))) return true;
        for (World.Alias a : t.aliases()) if (names.contains(World.key(a.name()))) return true;
        return false;
    }

    /** What selling or leaving a place did in the world: the world after, or why the rules refuse it. */
    record Parted(World world, String refused) {
    }

    /**
     * Selling or leaving one of his places from the space screen, by the rules (R1, R2): only what he owns can be sold
     * (with every co-owner agreeing); leaving a place lent to him gives it back to its owner, leaving his own gives it up.
     * A place the world never heard of is left to today's code (world unchanged, nothing refused).
     */
    static Parted part(World w, String name, boolean sell, int day, int minute) {
        if (w == null || name == null) return new Parted(w, null);
        World.Thing t = w.find(name).filter(x -> World.PLACE.equals(x.kind())).orElse(null);
        if (t == null) return new Parted(w, null);
        boolean uses = w.holding(World.HERO, t.id(), World.USES).isPresent();
        Change c;
        if (sell) c = Change.of("give").from(World.HERO).to("a buyer").thing(t.called()).thingKind(World.PLACE).build();
        else if (uses) c = Change.of("return").from(World.HERO).to(w.called(w.holding(World.HERO, t.id(), World.USES).get().from())).thing(t.called()).build();
        else c = Change.of("give").from(World.HERO).to(World.NOBODY).thing(t.called()).thingKind(World.PLACE).build();
        WorldRules.Step s = WorldRules.apply(w, c, WorldRules.Ctx.at(day, minute, "code"));
        if (WorldRules.REFUSED.equals(s.status())) {
            return new Parted(w, s.why() == null ? "The rules don't allow it." : s.why().replaceAll("\\s*\\(R\\d+(, R\\d+)*\\)", "") + ".");
        }
        return new Parted(s.world(), null);
    }

    private static final java.util.regex.Pattern TIER_TAIL = java.util.regex.Pattern.compile("(?i)[\\s,;:\\-–—]*\\btier\\s*\\d\\s*$");

    /**
     * His places with a copy kept under a name with its tier after it ("Spirit-Gathering Cave (Third Peak), tier 3", story 76)
     * dropped when his home or another place has the bare name; with none, the copy just loses the tier from its name.
     */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing tidyPlaces(
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st,
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space home, List<String> said) {
        if (st == null || st.propertiesOrEmpty().isEmpty()) return st;
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property> keep = new ArrayList<>();
        boolean changed = false;
        for (var p : st.propertiesOrEmpty()) {
            String name = p == null || p.space() == null ? null : p.space().name();
            if (name == null || !TIER_TAIL.matcher(name).find()) {
                keep.add(p);
                continue;
            }
            String bare = TIER_TAIL.matcher(name).replaceAll("").trim();
            boolean twin = home != null && World.key(home.name()).equals(World.key(bare))
                    || st.propertiesOrEmpty().stream().anyMatch(q -> q != p && q != null && q.space() != null
                    && World.key(q.space().name()).equals(World.key(bare)));
            changed = true;
            if (twin) {
                if (said != null) said.add("Kept once: " + bare);
                continue;
            }
            var s = p.space();
            keep.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property(
                    new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space(bare, s.kind(), s.owner(), s.ownerCardId(), s.holding(),
                            s.tier(), s.facilities(), s.rooms(), s.residentRoles(), s.residents(), s.guests(), s.inside(), s.visit(),
                            s.enteredDay(), s.claimed(), s.aliases()), p.store()));
        }
        if (!changed) return st;
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing(st.fame(), st.home(), st.here(), st.contribution(),
                st.auction(), st.fameDay(), st.events(), st.store(), List.copyOf(keep));
    }

    /** A place with another tier, as the world has it. */
    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space withTier(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space s, int tier) {
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), tier,
                s.facilities(), s.rooms(), s.residentRoles(), s.residents(), s.guests(), s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases());
    }

    /** A rank as the sect effect counts it: outer, inner, core or elder. */
    static String rankOf(String rank) {
        if (rank == null) return "outer";
        String r = rank.toLowerCase(Locale.ROOT);
        if (r.contains("elder") || r.contains("master")) return "elder";
        if (r.contains("core") || r.contains("true") || r.contains("direct") || r.contains("personal")) return "core";
        if (r.contains("inner") || r.contains("elite")) return "inner";
        return "outer";
    }

    private static String partyIn(World w, String said) {
        if (said == null) return null;
        String k = World.key(said);
        if (java.util.Set.of("hero", "he", "him", "player", "you").contains(k)) return World.HERO;
        if (java.util.Set.of("world", "nobody", "found", "ground").contains(k)) return World.NOBODY;
        World.Thing hero = w.hero();
        if (hero.name() != null && World.key(hero.name()).equals(k)) return World.HERO;
        return w.find(said).map(World.Thing::id).orElse(k);
    }

    /** The cultivation report with the bridged effects and used things added (its own things and money left out in v2). */
    static CultUpdate withBridged(CultUpdate u, Bridged b) {
        if (b == null || b.effects().isEmpty() && b.used().isEmpty()) return u;
        if (u == null) u = new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null);
        List<Effect> effects = new ArrayList<>(b.effects());
        if (u.effects() != null) effects.addAll(u.effects());
        List<Thing> used = new ArrayList<>(b.used());
        if (u.used() != null) used.addAll(u.used());
        return new CultUpdate(u.clock(), u.cultivated(), u.practice(), u.study(), u.fight(), u.learned(), null, used, null, null,
                u.equipped(), u.people(), u.invited(), u.at(), effects);
    }

    /**
     * What a space chat handed over, recorded in the world as the chat's own events (the chat's code already moved them on
     * his sheet), so the memory step's report of the stay on /leave is the same event and never counted again (R3).
     */
    static World recordChat(World w, List<Effect> handed, List<String> foughtWith, int day, int minute) {
        if (w == null) return null;
        List<Change> changes = new ArrayList<>();
        for (Effect e : handed == null ? List.<Effect>of() : handed) {
            if (e == null || e.type() == null) continue;
            boolean gain = !"lose".equalsIgnoreCase(e.direction());
            String other = e.from() == null || e.from().isBlank() ? World.NOBODY : e.from();
            String from = gain ? other : World.HERO, to = gain ? World.HERO : other;
            if ("money".equalsIgnoreCase(e.type()) && e.coins() != null) {
                var k = e.coins();
                long copper = Math.abs(Money.of(k.copper(), k.silver(), k.gold(), k.low()) + (k.mid() == null ? 0 : k.mid()) * Money.LOW_STONE * 100
                        + (k.high() == null ? 0 : k.high()) * Money.LOW_STONE * 10_000);
                if (copper > 0) changes.add(Change.of("give").from(from).to(to).copper(copper).build());
            } else if ("item".equalsIgnoreCase(e.type()) && e.what() != null) {
                changes.add(Change.of("give").from(from).to(to).thing(e.what()).count(e.count()).sort(e.kind()).grade(e.grade()).build());
            }
        }
        for (String foe : foughtWith == null ? List.<String>of() : foughtWith) {
            changes.add(Change.of("happen").what(w.hero().called() + " fought " + foe).present(World.HERO, foe).build());
        }
        if (changes.isEmpty()) return w;
        // his sheet already holds these: the rules record them, nothing more (no hero checks: the chat counted them)
        Map<String, Integer> had = new LinkedHashMap<>();
        for (Change c : changes) if (World.HERO.equals(c.from()) && c.thing() != null) had.merge(c.thing(), c.countNow(), Integer::sum);
        WorldRules.Batch b = WorldRules.applyAll(w, changes, WorldRules.Ctx.at(day, minute, "chat").withHero(null, had));
        if (!b.refused().isEmpty()) log.info("v2 chat: not recorded: {}", b.refused().stream().map(WorldRules.Step::why).toList());
        return b.world();
    }

    /**
     * A trade the code settled outside the story (the market): what changed on his sheet, recorded as the market's events,
     * so the memory step's later report of it is the same event (R3).
     */
    static World recordTrade(World w, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet before,
                             com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet after, String party, int day, int minute) {
        if (w == null || before == null || after == null) return w;
        List<Effect> fx = new ArrayList<>();
        long delta = CultivationRules.copperValue(after.moneyOrZero()) - CultivationRules.copperValue(before.moneyOrZero());
        if (delta != 0) fx.add(new Effect("money", "trade", party, "money", null, null, null, delta > 0 ? "gain" : "lose", null,
                new Coins(Math.abs(delta), null, null, null, null, null, null), null, null, null, null, null, null, null));
        Map<String, Integer> was = new LinkedHashMap<>(), now = new LinkedHashMap<>();
        for (Item i : before.itemsOrEmpty()) if (i != null && i.name() != null) was.merge(i.name(), i.countNow(), Integer::sum);
        for (Item i : after.itemsOrEmpty()) if (i != null && i.name() != null) now.merge(i.name(), i.countNow(), Integer::sum);
        java.util.Set<String> names = new java.util.LinkedHashSet<>(was.keySet());
        names.addAll(now.keySet());
        for (String n : names) {
            int d = now.getOrDefault(n, 0) - was.getOrDefault(n, 0);
            if (d != 0) fx.add(new Effect("item", "trade", party, n, null, null, Math.abs(d), d > 0 ? "gain" : "lose", null, null, null, null,
                    null, null, null, null, null));
        }
        return recordChat(w, fx, List.of(), day, minute);
    }

    /** The world after a turn, and his state with the news the turn left for the narrator. */
    record After(World world, CultState state) {
    }

    /**
     * After a v2 turn's changes: what the rules refused goes to the narrator as news (so the story keeps to how things
     * stand); the days run (uses past their day end, debts go overdue once and the lender minds: closeness down one, the
     * user's rule); the turn is marked, so the next turn's reads may match what was recorded since (R3).
     */
    static After after(long storyId, WorldRules.Batch b, Integer day, CultState c, List<StoryCast.Card> cards) {
        World w = b.world();
        // a realm taken for a group before the rule refused it (story 75: "Foundation Establishment") is no group of his
        World w0 = w;
        List<World.Member> kept = w.members().stream().filter(m -> !WorldRules.realmName(w0.called(m.group()))).toList();
        if (kept.size() != w.members().size()) w = new World(w.things(), w.holdings(), kept, w.events(), w.knows(), w.owed(), w.seq(), w.mark());
        List<String> news = new ArrayList<>(c.newsOrEmpty());
        for (WorldRules.Step s : b.refused()) {
            if (s.why() == null || !s.why().contains("(R")) continue;
            news.add("The story wrote something that can't be so, and it didn't happen: " + s.why().replaceAll("\\s*\\(R\\d+(, R\\d+)*\\)", "")
                    + ". Keep to how things stand.");
        }
        var fx = c.fxOrEmpty();
        Map<Long, Integer> close = new LinkedHashMap<>(fx.closenessOrEmpty());
        if (day != null) {
            WorldRules.Tick t = WorldRules.tick(w, day);
            w = t.world();
            for (String line : t.lines()) news.add(line);
            for (World.Owed o : t.overdue()) {
                Long card = w.thing(o.to()).map(World.Thing::cardId).orElse(null);
                if (card != null) close.merge(card, -1, (a, x) -> Math.max(-3, a + x));
            }
            if (!t.lines().isEmpty()) log.info("Story {}: v2 days: {}", storyId, t.lines());
        }
        CultState out = new CultState(c.hero(), c.people(), c.minute(), c.startAgeDays(), c.grownDay(), c.log(), news, c.fight(), c.space(),
                c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
        if (!close.equals(fx.closenessOrEmpty())) {
            out = out.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(close, fx.welcome(), fx.facts(), fx.conditions(),
                    fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(), fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
        }
        return new After(w.marked(), out);
    }

    /** What the hero has, for the rules' checks: his money in copper and his things by name. */
    static Long heroCopper(CultState c) {
        return c == null || c.hero() == null ? null : CultivationRules.copperValue(c.hero().moneyOrZero());
    }

    static Map<String, Integer> heroItems(CultState c) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (c == null || c.hero() == null) return out;
        for (Item i : c.hero().itemsOrEmpty()) if (i != null && i.name() != null) out.merge(i.name(), i.countNow(), Integer::sum);
        if (c.hero().weapon() != null && c.hero().weapon().name() != null) out.merge(c.hero().weapon().name(), 1, Integer::sum);
        if (c.hero().armour() != null && c.hero().armour().name() != null) out.merge(c.hero().armour().name(), 1, Integer::sum);
        for (var g : c.hero().accessoriesOrEmpty()) if (g != null && g.name() != null) out.merge(g.name(), 1, Integer::sum);
        return out;
    }
}
