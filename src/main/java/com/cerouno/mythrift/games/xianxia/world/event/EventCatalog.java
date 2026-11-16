package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every event, read from the files {@code events/index.json} lists (docs/games/xianxia/13-events-and-narrator.md).
 * Checked when the game loads: ids unique, every follow-up and next step known, every fight's template in the bestiary,
 * every role used in a text defined.
 */
public final class EventCatalog {

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Index(List<String> files) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record File(List<EventDef> events) {
    }

    private final Map<String, EventDef> events = new LinkedHashMap<>();

    private EventCatalog(List<EventDef> all, Bestiary bestiary) {
        for (EventDef e : all) {
            if (events.put(e.id(), e) != null) throw new IllegalStateException("Duplicate event id " + e.id());
        }
        List<String> problems = new ArrayList<>();
        for (EventDef e : events.values()) {
            if (e.choices().isEmpty()) problems.add(e.id() + ": no choices");
            checkRoles(e, e.summary(), problems);
            for (EventDef.Choice c : e.choices()) {
                if (c.label() == null || c.id() == null) problems.add(e.id() + ": a choice without an id or label");
                checkOutcome(e, c.success(), bestiary, problems);
                checkOutcome(e, c.failure(), bestiary, problems);
                if (c.check() != null && c.failure() == null) problems.add(e.id() + "." + c.id() + ": a check without a failure");
            }
        }
        if (!problems.isEmpty()) throw new IllegalStateException("Event files: " + String.join("; ", problems));
    }

    private void checkOutcome(EventDef e, EventDef.Outcome o, Bestiary bestiary, List<String> problems) {
        if (o == null) return;
        checkRoles(e, o.text(), problems);
        if (o.next() != null && !events.containsKey(o.next())) problems.add(e.id() + ": unknown next event " + o.next());
        if (o.followUp() != null && !events.containsKey(o.followUp().event())) problems.add(e.id() + ": unknown follow-up " + o.followUp().event());
        if (o.facts() != null) {
            for (String role : o.facts().keySet()) if (!e.roles().containsKey(role)) problems.add(e.id() + ": fact for unknown role " + role);
        }
        if (o.fight() != null) {
            try {
                bestiary.template(o.fight().template());
            } catch (IllegalArgumentException ex) {
                problems.add(e.id() + ": " + ex.getMessage());
            }
            checkOutcome(e, o.fight().win(), bestiary, problems);
            checkOutcome(e, o.fight().lose(), bestiary, problems);
            checkOutcome(e, o.fight().flee(), bestiary, problems);
        }
    }

    private static void checkRoles(EventDef e, String text, List<String> problems) {
        if (text == null) return;
        var m = java.util.regex.Pattern.compile("\\{([a-z_]+)}").matcher(text);
        while (m.find()) if (!e.roles().containsKey(m.group(1))) problems.add(e.id() + ": unknown role {" + m.group(1) + "}");
    }

    public static EventCatalog load(Bestiary bestiary) {
        Index index = com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "events/index.json", new TypeReference<Index>() {
        });
        List<EventDef> all = new ArrayList<>();
        for (String file : index.files()) {
            all.addAll(com.cerouno.mythrift.games.xianxia.common.Json.read(com.cerouno.mythrift.games.xianxia.common.Json.mapper(), "events/" + file, new TypeReference<File>() {
            }).events());
        }
        return new EventCatalog(all, bestiary);
    }

    public EventDef event(String id) {
        EventDef e = events.get(id);
        if (e == null) throw new IllegalArgumentException("Unknown event " + id);
        return e;
    }

    public boolean has(String id) {
        return events.containsKey(id);
    }

    public List<EventDef> events() {
        return List.copyOf(events.values());
    }
}
