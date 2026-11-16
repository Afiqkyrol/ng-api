package com.cerouno.mythrift.games.xianxia.world.event;

import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.battle.model.Stats;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import com.cerouno.mythrift.games.xianxia.world.life.RootGrade;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;
import com.cerouno.mythrift.games.xianxia.world.narrate.PlainText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The event runner (docs/games/xianxia/13-events-and-narrator.md): which events fit, opening one with its NPCs, the
 * choices on offer, checks, and applying outcomes. Pure rules over the sheet and the world's state; the caller saves.
 */
public final class Events {

    private Events() {
    }

    public static final String WORLD = "world:";
    private static final List<RootGrade> GRADE_ORDER = List.of(RootGrade.NONE, RootGrade.MIXED, RootGrade.HUMAN, RootGrade.EARTH, RootGrade.HEAVENLY);

    // ---- Which events fit ----

    public static boolean hasFlag(CharacterSheet sheet, WorldState state, String flag) {
        if (flag.startsWith(WORLD)) return Boolean.TRUE.equals(state.flags.get(flag.substring(WORLD.length())));
        return sheet.flags.contains(flag) || Boolean.TRUE.equals(state.flags.get(flag));
    }

    public static boolean holds(EventDef.Conditions c, CharacterSheet sheet, WorldState state) {
        if (c == null) return true;
        // A place found in this region (21-ai-discovery.md): a village, a hidden market, a rogue camp…
        if (c.site() != null && state.sites.stream().noneMatch(x -> x.region.equals(sheet.region) && x.kind.name().equals(c.site()))) return false;
        // A region ruled by a sect found past the map's edge ("@here" in an outcome names it)
        if (Boolean.TRUE.equals(c.foundSect()) && here(sheet, state) == null) return false;
        int realm = sheet.highestRealm();
        if (c.minRealm() != null && realm < c.minRealm()) return false;
        if (c.maxRealm() != null && realm > c.maxRealm()) return false;
        if (c.rootMin() != null) {
            for (var e : c.rootMin().entrySet()) {
                int level = "body".equalsIgnoreCase(e.getKey()) ? sheet.body() : sheet.qi();
                if (level < e.getValue()) return false;
            }
        }
        if (c.branchMin() != null) {
            for (var e : c.branchMin().entrySet()) {
                // A job (Alchemy, Craft) is read from its job level, not an art's
                int have = com.cerouno.mythrift.games.xianxia.world.item.Jobs.isJob(e.getKey())
                        ? com.cerouno.mythrift.games.xianxia.world.item.Jobs.level(sheet, e.getKey()) : sheet.level(e.getKey());
                if (have < e.getValue()) return false;
            }
        }
        if (c.flags() != null) for (String f : c.flags()) if (!hasFlag(sheet, state, f)) return false;
        if (c.notFlags() != null) for (String f : c.notFlags()) if (hasFlag(sheet, state, f)) return false;
        if (c.countMin() != null) {
            for (var e : c.countMin().entrySet()) if (sheet.counters.getOrDefault(e.getKey(), 0) < e.getValue()) return false;
        }
        if (c.karmaMin() != null && sheet.karma < c.karmaMin()) return false;
        if (c.karmaMax() != null && sheet.karma > c.karmaMax()) return false;
        if (c.origins() != null && !c.origins().contains(sheet.origin)) return false;
        if (c.sect() != null) {
            if ("any".equals(c.sect()) && sheet.sect == null) return false;
            if ("none".equals(c.sect()) && sheet.sect != null) return false;
            if (!"any".equals(c.sect()) && !"none".equals(c.sect()) && !c.sect().equals(sheet.sect)) return false;
        }
        if (c.standingMin() != null) {
            for (var e : c.standingMin().entrySet()) if (sheet.standing.getOrDefault(e.getKey(), 0) < e.getValue()) return false;
        }
        if (c.items() != null) for (String id : c.items()) if (!carries(sheet, id)) return false;
        if (c.stones() != null && sheet.stones < stones(sheet, c.stones())) return false;
        if (c.rootGradeMin() != null
                && GRADE_ORDER.indexOf(sheet.rootGrade()) < GRADE_ORDER.indexOf(RootGrade.valueOf(c.rootGradeMin()))) return false;
        if (c.rootGradeMax() != null
                && GRADE_ORDER.indexOf(sheet.rootGrade()) > GRADE_ORDER.indexOf(RootGrade.valueOf(c.rootGradeMax()))) return false;
        if (c.any() != null && !c.any().isEmpty() && c.any().stream().noneMatch(a -> holds(a, sheet, state))) return false;
        return true;
    }

    private static boolean carries(CharacterSheet sheet, String id) {
        if (id.contains("@")) return sheet.itemCount(id) > 0;
        return sheet.items.keySet().stream().anyMatch(k -> k.equals(id) || k.startsWith(id + "@"));
    }

    /** Events that can happen while exploring here today. */
    public static List<EventDef> eligible(EventCatalog catalog, CharacterSheet sheet, WorldState state, String region,
                                          int tier, int day) {
        List<EventDef> out = new ArrayList<>();
        for (EventDef e : catalog.events()) {
            if (e.followUp()) continue;
            if (!e.regions().isEmpty() && !e.regions().contains(region)) continue;
            if (!e.tiers().isEmpty() && !e.tiers().contains(tier)) continue;
            if (!fresh(e, sheet, state, day)) continue;
            if (!holds(e.conditions(), sheet, state)) continue;
            out.add(e);
        }
        return out;
    }

    /** Not yet seen in this life (or past its cooldown, for a repeatable one), and not used up for the world. */
    static boolean fresh(EventDef e, CharacterSheet sheet, WorldState state, int day) {
        if (e.worldOnce() && Boolean.TRUE.equals(state.flags.get("event:" + e.id()))) return false;
        Integer seen = sheet.eventSeen.get(e.id());
        if (seen == null) return true;
        return e.repeatable() && day - seen >= (e.cooldown() == null ? 30 : e.cooldown());
    }

    public static EventDef pick(List<EventDef> events, Rng rng) {
        int total = events.stream().mapToInt(EventDef::weightOrDefault).sum();
        int roll = rng.nextInt(Math.max(1, total));
        for (EventDef e : events) {
            roll -= e.weightOrDefault();
            if (roll < 0) return e;
        }
        return events.getLast();
    }

    /** The follow-up due today, if any, taken off the list. */
    public static CharacterSheet.FollowUp dueFollowUp(CharacterSheet sheet, int day) {
        for (int i = 0; i < sheet.followUps.size(); i++) {
            if (sheet.followUps.get(i).day() <= day) return sheet.followUps.remove(i);
        }
        return null;
    }

    // ---- Opening ----

    /** Opens an event: marks it seen and fills its roles with named NPCs, old or new. */
    public static OpenEvent open(EventDef def, CharacterSheet sheet, WorldState state, String region, int day, int life,
                                 Names names, Rng rng) {
        return open(def, sheet, state, region, day, life, names, rng, Map.of());
    }

    /**
     * As above; {@code inherit} carries NPCs over from the event before (a chain's next step, a follow-up), so a role of
     * the same name is the same person.
     */
    public static OpenEvent open(EventDef def, CharacterSheet sheet, WorldState state, String region, int day, int life,
                                 Names names, Rng rng, Map<String, Integer> inherit) {
        OpenEvent open = new OpenEvent();
        open.id = def.id();
        open.day = day;
        sheet.eventSeen.put(def.id(), day);
        if (def.worldOnce()) state.flags.put("event:" + def.id(), true);
        def.roles().forEach((role, spec) -> {
            Integer kept = inherit.get(role);
            if (kept != null && npc(state, kept) != null && spec.key() == null) open.roles.put(role, kept);
            else open.roles.put(role, npcFor(spec, state, region, day, life, names, rng).id);
        });
        return open;
    }

    public static Npc npcFor(EventDef.Role spec, WorldState state, String region, int day, int life, Names names, Rng rng) {
        if (spec.key() != null) {
            for (Npc npc : state.npcs) if (spec.key().equals(npc.key)) return npc;
        }
        Npc npc = new Npc();
        npc.id = state.nextNpcId++;
        npc.key = spec.key();
        npc.gender = spec.gender() != null ? spec.gender() : rng.chance(0.5) ? "male" : "female";
        npc.name = spec.key() != null && spec.name() != null ? spec.name() : names.name(npc.gender, rng);
        npc.kind = spec.kind() == null ? "mortal" : spec.kind();
        npc.region = region;
        npc.life = life;
        npc.metDay = day;
        NpcTicks.born(npc, day, rng);
        NpcTicks.personality(npc, rng);
        if (spec.level() != null) npc.level = spec.level();
        if (spec.age() != null) npc.bornDay = day - spec.age() * com.cerouno.mythrift.games.xianxia.world.life.Cultivation.DAYS_PER_YEAR;
        state.npcs.add(npc);
        return npc;
    }

    public static Npc npc(WorldState state, int id) {
        for (Npc npc : state.npcs) if (npc.id == id) return npc;
        return null;
    }

    /** {role} in a text becomes the NPC's name; a generated NPC with a title reads "Lin Feng, the guild clerk,". */
    public static String fill(String text, EventDef def, Map<String, Integer> roles, WorldState state) {
        if (text == null) return "";
        String out = text;
        for (var e : roles.entrySet()) {
            Npc npc = npc(state, e.getValue());
            if (npc == null) continue;
            EventDef.Role spec = def.roles().get(e.getKey());
            String name = spec != null && spec.key() == null && spec.name() != null ? npc.name + ", " + spec.name() + "," : npc.name;
            out = out.replace("{" + e.getKey() + "}", name);
        }
        return out;
    }

    /** The choices on offer: those whose requirements hold. */
    public static List<EventDef.Choice> offered(EventDef def, CharacterSheet sheet, WorldState state) {
        return def.choices().stream().filter(c -> holds(c.requires(), sheet, state)).toList();
    }

    // ---- Checks ----

    /** 50% + 100% × (the stat's share of all six − the target), limited to 5–95% (13-events-and-narrator.md). */
    public static int chance(Stats stats, EventDef.Check check) {
        double total = Math.max(1, stats.physique() + stats.essence() + stats.divineSense() + stats.agility()
                + stats.comprehension() + stats.daoHeart());
        double share = stats.get(check.stat()) / total;
        int percent = (int) Math.round(50 + 100 * (share - check.target()));
        return Math.max(5, Math.min(95, percent));
    }

    // ---- Outcomes ----

    /**
     * What applying an outcome did, for the scene text and the caller.
     *
     * @param lines what happened, in order
     * @param days  calendar days that passed
     * @param fight the fight to start now, or null
     * @param next  the event to open right after, or null
     */
    public record Applied(List<String> lines, int days, EventDef.Fight fight, String next) {
    }

    /** The found sect that rules the character's region, or null. */
    public static String here(CharacterSheet sheet, WorldState state) {
        for (var r : state.discovered) {
            if (r.id().equals(sheet.region) && r.controller() != null && r.controller().startsWith("gsect_")) return r.controller();
        }
        return null;
    }

    private static String resolve(String faction, CharacterSheet sheet, WorldState state) {
        if (!"@here".equals(faction)) return faction;
        String h = here(sheet, state);
        return h == null ? faction : h;
    }

    private static String sectName(String id, WorldState state) {
        for (var s : state.foundSects) if (s.id().equals(id)) return s.name();
        return PlainText.label(id);
    }

    public static Applied apply(EventDef.Outcome o, EventDef def, Map<String, Integer> roles, CharacterSheet sheet,
                                WorldState state, int day) {
        List<String> lines = new ArrayList<>();
        if (o == null) return new Applied(lines, 0, null, null);
        if (o.text() != null) lines.add(fill(o.text(), def, roles, state));
        int days = o.days() == null ? 0 : Math.max(0, o.days());
        if (days > 0) lines.add(PlainText.span(days) + (days == 1 ? " passes." : " pass."));
        if (o.cult() != null && o.cult() > 0) {
            String root = sheet.body() > sheet.qi() || Cultivation.speed(sheet, Realms.QI) <= 0 ? Realms.BODY : Realms.QI;
            Cultivation.Gain gain = Cultivation.gain(sheet, root, o.cult());
            String line = String.format(Locale.ROOT, "Your %s deepens (%.0f cycles).", PlainText.rootName(root), o.cult());
            if (gain.toLevel() > gain.fromLevel()) line += " " + PlainText.realmName(root, gain.toLevel()) + ", layer " + ((gain.toLevel() - 1) % 10 + 1) + ".";
            lines.add(line);
        }
        if (o.stones() != null && o.stones() != 0) {
            long amount = stones(sheet, Math.abs(o.stones()));
            if (o.stones() > 0) {
                sheet.stones += amount;
                lines.add("+" + amount + " spirit stones.");
            } else {
                long paid = Math.min(sheet.stones, amount);
                sheet.stones -= paid;
                if (paid > 0) lines.add("−" + paid + " spirit stones.");
            }
        }
        if (o.items() != null && !o.items().isEmpty()) {
            Map<String, Integer> gained = new LinkedHashMap<>();
            Map<String, Integer> lost = new LinkedHashMap<>();
            o.items().forEach((id, n) -> {
                if (n > 0) {
                    sheet.addItem(id, n);
                    gained.put(id, n);
                } else if (n < 0) {
                    String held = id.contains("@") ? id : sheet.items.keySet().stream().filter(k -> k.equals(id) || k.startsWith(id + "@")).findFirst().orElse(null);
                    if (held != null) {
                        sheet.addItem(held, n);
                        lost.put(held, -n);
                    }
                }
            });
            if (!gained.isEmpty()) lines.add("You get " + PlainText.items(gained) + ".");
            if (!lost.isEmpty()) lines.add("You lose " + PlainText.items(lost) + ".");
        }
        if (o.karma() != null && o.karma() != 0) {
            sheet.karma += o.karma();
            lines.add("Karma " + signed(o.karma()) + ".");
        }
        if (o.standing() != null) {
            o.standing().forEach((given, n) -> {
                String faction = resolve(given, sheet, state);
                sheet.standing.merge(faction, n, (a, b) -> Math.max(-100, Math.min(100, a + b)));
                lines.add("Standing with " + (faction.startsWith("gsect_") ? sectName(faction, state) : PlainText.label(faction)) + " " + signed(n) + ".");
            });
        }
        if (o.stats() != null) {
            o.stats().forEach((stat, n) -> {
                sheet.bonusStats.merge(stat, n, Integer::sum);
                lines.add(PlainText.label(stat.name()) + " " + signed(n) + ".");
            });
        }
        if (o.injury() != null) {
            Injury injury = Cultivation.injure(sheet, Injury.valueOf(o.injury().toUpperCase(Locale.ROOT)), day + days);
            lines.add("A " + injury.label() + " injury.");
        }
        if (o.joinSect() != null) {
            String sect = resolve(o.joinSect(), sheet, state);
            com.cerouno.mythrift.games.xianxia.world.sect.Sects.join(sheet, sect,
                    o.sectRank() == null ? com.cerouno.mythrift.games.xianxia.world.sect.Sects.Rank.OUTER
                            : com.cerouno.mythrift.games.xianxia.world.sect.Sects.Rank.valueOf(o.sectRank()));
            lines.add("You are now of the " + (sect.startsWith("gsect_") ? sectName(sect, state) : PlainText.label(sect)) + ".");
        }
        if (o.manuals() != null) {
            o.manuals().forEach((branch, volumes) -> {
                sheet.manuals.merge(branch, volumes, Math::max);
                lines.add("You have the " + PlainText.label(branch) + " manual, volume " + sheet.manuals.get(branch) + ".");
            });
        }
        if (o.focus() != null && !o.focus().isEmpty()) {
            sheet.focus.clear();
            sheet.focus.putAll(o.focus());
        }
        if (o.region() != null) sheet.region = o.region();
        if (o.flags() != null) {
            for (String flag : o.flags()) {
                if (flag.startsWith(WORLD)) state.flags.put(flag.substring(WORLD.length()), true);
                else sheet.flags.add(flag);
            }
        }
        if (o.clearFlags() != null) {
            for (String flag : o.clearFlags()) {
                if (flag.startsWith(WORLD)) state.flags.remove(flag.substring(WORLD.length()));
                else sheet.flags.remove(flag);
            }
        }
        if (o.count() != null) o.count().forEach((k, n) -> sheet.counters.merge(k, n, Integer::sum));
        if (o.facts() != null) {
            o.facts().forEach((role, fact) -> {
                Integer id = roles.get(role);
                Npc npc = id == null ? null : npc(state, id);
                if (npc != null) {
                    npc.facts.add(fact);
                    npc.facts.add("met");
                }
            });
        }
        if (o.followUp() != null) {
            EventDef.FollowUp f = o.followUp();
            int span = Math.max(0, f.maxDays() - f.minDays());
            // Spread inside the range by the day, so the same choice doesn't always come back on the same day.
            int when = day + days + f.minDays() + (span == 0 ? 0 : Math.floorMod(day * 31 + f.event().hashCode(), span + 1));
            sheet.followUps.add(new CharacterSheet.FollowUp(f.event(), when, new LinkedHashMap<>(roles)));
        }
        return new Applied(lines, days, o.fight(), o.next());
    }

    /** {@code multiple} × D(level) stones, at least 1 (17-economy.md). */
    public static long stones(CharacterSheet sheet, double multiple) {
        return Math.max(1, Math.round(multiple * Encounters.stonesPerDay(Encounters.playerLevel(sheet))));
    }

    private static String signed(int n) {
        return n > 0 ? "+" + n : "−" + (-n);
    }

    public static Stat statOf(String name) {
        return Stat.valueOf(name.toUpperCase(Locale.ROOT));
    }
}
