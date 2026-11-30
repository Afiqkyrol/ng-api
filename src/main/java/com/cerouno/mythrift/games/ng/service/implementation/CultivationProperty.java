package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Property;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.PropertyView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * His places (the player, 30 Nov): a better house or cave abode is another place he holds, not a replacement. One is his
 * home (where /home goes); the others keep their buildings, storage and residents, and he can go to them and use them.
 * Nobody moves without saying yes (the chat asks them).
 */
final class CultivationProperty {

    private CultivationProperty() {
    }

    /** What a change did: him, his standing, the line, or why not. */
    record Changed(CultState state, Standing standing, String line, String refused) {
    }

    static Property named(Standing st, String name) {
        if (st == null || name == null) return null;
        String n = name.trim();
        for (Property p : st.propertiesOrEmpty()) if (p.space() != null && p.space().name().equalsIgnoreCase(n)) return p;
        return null;
    }

    private static Standing withProperties(Standing s, List<Property> list) {
        return new Standing(s.fame(), s.home(), s.here(), s.contribution(), s.auction(), s.fameDay(), s.events(), s.store(), List.copyOf(list));
    }

    private static Space closed(Space s) {
        return new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(), s.residentRoles(),
                s.residents(), List.of(), false, List.of(), null);
    }

    /** A place the story gave him while he already has a home: kept as another of his places. */
    static Standing adopted(Standing st, Space s, List<String> lines) {
        if (s == null) return st;
        if (named(st, s.name()) != null) return st;
        List<Property> list = new ArrayList<>(st.propertiesOrEmpty());
        list.add(new Property(closed(s), List.of()));
        lines.add("Another place of his: " + s.name() + " (" + s.holding() + ", tier " + s.tierNow() + "); his home is still where it was");
        return withProperties(st, list);
    }

    /**
     * Makes a place his home: the old home becomes one of his places with its store, buildings and residents; the new
     * home brings its own. Nobody moves (ask them in the chat).
     */
    static Changed madeHome(CultState c, Standing st, String name) {
        Property p = named(st, name);
        if (p == null) return new Changed(c, st, null, "He has no place by that name.");
        if (CultivationStanding.isCache(p.space())) return new Changed(c, st, null, "A hidden cache can't be his home.");
        if (c.space() != null && c.space().insideNow()) return new Changed(c, st, null, "Step out of his home first.");
        boolean inIt = c.visiting() != null && c.visiting().insideNow() && c.visiting().name().equalsIgnoreCase(p.space().name());
        List<Property> list = new ArrayList<>(st.propertiesOrEmpty());
        list.remove(p);
        if (c.space() != null) list.add(new Property(closed(c.space()), st.storeOrEmpty()));
        Space home = inIt ? c.visiting() : p.space();
        Standing out = new Standing(st.fame(), st.home(), st.here(), st.contribution(), st.auction(), st.fameDay(), st.events(),
                p.storeOrEmpty(), List.copyOf(list));
        CultState next = c.withSpace(home);
        if (inIt) next = next.withVisiting(null);
        return new Changed(next, out, "His home is now " + home.name() + (c.space() == null ? "" : "; " + c.space().name() + " stays his"), null);
    }

    /** What a place of his would sell for, in low-grade stones: 300 × 3^tier, and half of what its buildings cost. */
    static double price(Space s) {
        double v = 300 * Math.pow(3, Math.max(0, s.tierNow()));
        long[] build = {50, 500, 5000};
        for (var f : s.facilitiesOrEmpty().entrySet()) for (int l = 1; l <= Math.min(3, f.getValue()); l++) v += build[l - 1] * 0.5;
        return Math.round(v);
    }

    /** Sells a place he owns (not his home); its people must have moved, and what's stored there goes to his home if it fits. */
    static Changed sold(CultState c, Standing st, String name, boolean sell) {
        Property p = named(st, name);
        if (p == null) return new Changed(c, st, null, "He has no other place by that name (his home can't be " + (sell ? "sold" : "left") + ").");
        Space s = p.space();
        if (CultivationStanding.isCache(s)) {
            if (sell) return new Changed(c, st, null, "A hidden cache can't be sold.");
            if (!p.storeOrEmpty().isEmpty()) return new Changed(c, st, null, "Take what's hidden there first.");
        }
        if (c.visiting() != null && c.visiting().insideNow() && c.visiting().name().equalsIgnoreCase(s.name())) {
            return new Changed(c, st, null, "Step out of it first.");
        }
        if (c.space() == null && !p.storeOrEmpty().isEmpty()) {
            return new Changed(c, st, null, "He has no home for what's stored there: take it out first.");
        }
        if (sell && !"owner".equals(s.holding())) return new Changed(c, st, null, "It isn't his to sell (" + s.holding() + ").");
        if (!s.residentsOrEmpty().isEmpty() && "owner".equals(s.holding()) || "tenant".equals(s.holding()) && !s.residentsOrEmpty().isEmpty()) {
            return new Changed(c, st, null, "People still live there: ask them to move first.");
        }
        List<Item> home = new ArrayList<>(st.storeOrEmpty());
        int room = CultivationStanding.homeCapacity(c.space()) - home.size();
        if (p.storeOrEmpty().size() > room) {
            return new Changed(c, st, null, "What's stored there (" + p.storeOrEmpty().size() + " stacks) won't fit at home (" + Math.max(0, room)
                    + " free): take it out first.");
        }
        home.addAll(p.storeOrEmpty());
        List<Property> list = new ArrayList<>(st.propertiesOrEmpty());
        list.remove(p);
        Standing out = new Standing(st.fame(), st.home(), st.here(), st.contribution(), st.auction(), st.fameDay(), st.events(), List.copyOf(home),
                List.copyOf(list));
        CultState next = c;
        String line;
        if (sell) {
            double v = price(s);
            next = c.withHero(Cultivation.withMoney(c.hero(), CultivationCraft.receive(c.hero().moneyOrZero(), v)));
            line = "Sold " + s.name() + " for " + CultivationCraft.priceText(v);
        } else {
            line = ("tenant".equals(s.holding()) ? "Gave up the lease on " : "Left ") + s.name();
        }
        if (!p.storeOrEmpty().isEmpty()) line += "; what was stored there came home";
        return new Changed(next, out, line, null);
    }

    /** The place of his the story has him at now (by its name or its owner), or null. */
    static Property atOne(CultState c, Standing st, Integer today) {
        var at = c.at();
        if (at == null || st == null || c.here() != null) return null;
        if (today != null && at.day() != null && today - at.day() > 1) return null;
        String place = norm(at.place());
        for (Property p : st.propertiesOrEmpty()) {
            Space s = p.space();
            if (CultivationStanding.isCache(s)) continue;
            String name = norm(s.name());
            if (!place.isEmpty() && !name.isEmpty() && (place.contains(name) || name.contains(place))) return p;
            if (at.hostCardId() != null && (at.hostCardId().equals(s.ownerCardId()) || s.residentsOrEmpty().contains(at.hostCardId()))) return p;
        }
        return null;
    }

    /** The hidden cache where the story has him now (he isn't inside anywhere), or null. */
    static Property atCache(CultState c, Standing st, Integer today) {
        var at = c.at();
        if (at == null || st == null || c.here() != null) return null;
        if (c.space() != null && c.space().insideNow() || c.visiting() != null && c.visiting().insideNow()) return null;
        if (today != null && at.day() != null && today - at.day() > 1) return null;
        String place = norm(at.place());
        if (place.isEmpty()) return null;
        for (Property p : st.propertiesOrEmpty()) {
            if (!CultivationStanding.isCache(p.space())) continue;
            String name = norm(p.space().name().replaceFirst("(?i)^hidden cache at ", ""));
            if (!name.isEmpty() && (place.contains(name) || name.contains(place))) return p;
        }
        return null;
    }

    /** His cache with its store changed (emptied: it is gone). */
    static Standing withCacheStore(Standing st, Property cache, List<Item> store) {
        List<Property> list = new ArrayList<>();
        for (Property p : st.propertiesOrEmpty()) {
            if (p != cache) list.add(p);
            else if (!store.isEmpty()) list.add(new Property(p.space(), List.copyOf(store)));
        }
        return withProperties(st, list);
    }

    private static String norm(String t) {
        return t == null ? "" : t.toLowerCase(Locale.ROOT).replaceAll("\\b(the|a|an|his|of)\\b", " ").replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ").trim();
    }

    /** He goes into one of his places: it is where he is, with its own holding (he owns, rents or lives in it). */
    static CultState entered(CultState c, Property p, Integer today) {
        Space s = p.space();
        return c.withVisiting(new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), List.of(), true, List.of(), today));
    }

    /** Is he inside one of his places (not his home, not a host's)? */
    static Property inOne(CultState c, Standing st) {
        if (c.visiting() == null || !c.visiting().insideNow() || "guest".equals(c.visiting().holding())) return null;
        return named(st, c.visiting().name());
    }

    /** What changed inside one of his places (buildings, residents, the visit) is kept with it. */
    static Standing synced(CultState c, Standing st) {
        Property p = inOne(c, st);
        if (p == null) return st;
        List<Property> list = new ArrayList<>();
        for (Property q : st.propertiesOrEmpty()) list.add(q == p ? new Property(closed(c.visiting()), q.store()) : q);
        return withProperties(st, list);
    }

    /** The store where he is: his home's, or the place's he is in. Swapped in so storing and taking work on it. */
    static Standing storeHere(CultState c, Standing st) {
        Property p = inOne(c, st);
        if (p == null) return st;
        return new Standing(st.fame(), st.home(), st.here(), st.contribution(), st.auction(), st.fameDay(), st.events(), p.storeOrEmpty(),
                st.properties());
    }

    /** ...and swapped back: the place keeps its store, the home keeps its own. */
    static Standing storeBack(CultState c, Standing original, Standing changed) {
        Property p = inOne(c, original);
        if (p == null) return changed;
        List<Property> list = new ArrayList<>();
        for (Property q : original.propertiesOrEmpty()) list.add(q == p ? new Property(q.space(), changed.storeOrEmpty()) : q);
        return new Standing(original.fame(), original.home(), original.here(), original.contribution(), original.auction(), original.fameDay(),
                original.events(), original.store(), List.copyOf(list));
    }

    /** People moving to one of his places (they said yes in the chat): from where they live now to there, as its rules allow. */
    static Changed moved(CultState c, Standing st, List<Long> who, String to, List<StoryCast.Card> cards) {
        boolean toHome = c.space() != null && c.space().name().equalsIgnoreCase(to == null ? "" : to.trim());
        Property target = toHome ? null : named(st, to);
        Space dest = toHome ? c.space() : target == null ? null : target.space();
        if (dest == null) return new Changed(c, st, null, "He has no place by that name.");
        if (CultivationStanding.isCache(dest)) return new Changed(c, st, null, "No one can live in a hidden cache.");
        if ("dweller".equals(dest.holding()) || "guest".equals(dest.holding())) return new Changed(c, st, null, dest.name() + " isn't his to offer.");
        List<Long> residents = new ArrayList<>(dest.residentsOrEmpty());
        int rooms = dest.rooms() == null ? 1 : dest.rooms();
        List<String> came = new ArrayList<>(), full = new ArrayList<>();
        for (Long id : who) {
            if (residents.contains(id)) continue;
            String name = cards.stream().filter(k -> id.equals(k.id)).map(StoryCast::display).findFirst().orElse("someone");
            if (residents.size() >= rooms) {
                full.add(name);
                continue;
            }
            residents.add(id);
            came.add(name);
        }
        if (came.isEmpty()) return new Changed(c, st, null, dest.name() + " has no free room (" + residents.size() + "/" + rooms + ").");
        Space newDest = new Space(dest.name(), dest.kind(), dest.owner(), dest.ownerCardId(), dest.holding(), dest.tier(), dest.facilities(),
                dest.rooms(), dest.residentRoles(), List.copyOf(residents), dest.guests(), dest.inside(), dest.visit(), dest.enteredDay());
        // They leave where they lived: his home or the place he is in
        java.util.Set<Long> gone = new java.util.HashSet<>();
        for (Long id : who) if (residents.contains(id)) gone.add(id);
        CultState next = c;
        Standing out = st;
        if (toHome) next = next.withSpace(newDest);
        else {
            List<Property> list = new ArrayList<>();
            for (Property q : out.propertiesOrEmpty()) list.add(q == target ? new Property(newDest, q.store()) : q);
            out = withProperties(out, list);
        }
        Space here = next.here();
        if (here != null && !here.name().equalsIgnoreCase(dest.name())) {
            List<Long> keep = here.residentsOrEmpty().stream().filter(id -> !gone.contains(id)).toList();
            Space left = new Space(here.name(), here.kind(), here.owner(), here.ownerCardId(), here.holding(), here.tier(), here.facilities(),
                    here.rooms(), here.residentRoles(), keep, here.guests(), here.inside(), here.visit(), here.enteredDay());
            if (next.visiting() != null && next.visiting().insideNow()) next = next.withVisiting(left);
            else next = next.withSpace(left);
        }
        return new Changed(next, out, String.join(", ", came) + " moved to " + dest.name()
                + (full.isEmpty() ? "" : " (no room for " + String.join(", ", full) + ")"), null);
    }

    static List<PropertyView> views(CultState c, Standing st) {
        return views(c, st, null);
    }

    static List<PropertyView> views(CultState c, Standing st, Integer today) {
        List<PropertyView> out = new ArrayList<>();
        if (c.space() != null) {
            Space h = c.space();
            out.add(new PropertyView(h.name(), h.kind(), h.holding(), h.tierNow(), h.facilitiesOrEmpty(), h.residentsOrEmpty().size(),
                    st.storeOrEmpty().size(), true, null, false, List.of(), false));
        }
        Property here = atCache(c, st, today);
        for (Property p : st.propertiesOrEmpty()) {
            Space s = p.space();
            boolean cache = CultivationStanding.isCache(s);
            out.add(new PropertyView(s.name(), s.kind(), s.holding(), s.tierNow(), s.facilitiesOrEmpty(), s.residentsOrEmpty().size(),
                    p.storeOrEmpty().size(), false, !cache && "owner".equals(s.holding()) ? CultivationCraft.priceText(price(s)) : null,
                    cache, cache ? p.storeOrEmpty().stream().map(i -> (i.countNow() > 1 ? i.countNow() + " × " : "") + i.name()).toList() : List.of(),
                    cache && p == here));
        }
        return out;
    }
}
