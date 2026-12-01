package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpacePerson;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SpaceView;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters;
import com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Opening;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * The personal space (phase 2 of docs/games/cultivation/01-design.md, §9): the place he lives, what he does there and how
 * fast, all counted by the code with no AI call. Each action moves the clock; the narrator hears of it when he leaves.
 */
final class CultivationSpace {

    private CultivationSpace() {
    }

    static final double[] TIER_CULTIVATION = {1.0, 1.2, 1.5, 2.0, 3.0};
    static final int[] TIER_CRAFT = {0, 5, 10, 15, 25};
    static final double[] TIER_HEALING = {1.5, 1.6, 1.8, 2.0, 2.5};
    /** Ten years: the longest one action runs. */
    static final double MAX_HOURS = 10 * 360 * 24.0;
    private static final int VISIT_KEPT = 30;

    // ----- The place and its bonuses -----

    /** The tier the place works at: its vein, +1 with a Qi Gathering Formation, at most 4. */
    static int tier(Space s) {
        return Math.min(4, s.tierNow() + (s.facility("gathering formation") > 0 ? 1 : 0));
    }

    /** Cultivation speed from the place: its tier, and a meditation chamber +10/20/30%. */
    static double cultivationFactor(Space s) {
        return TIER_CULTIVATION[tier(s)] * (1 + 0.1 * Math.min(3, s.facility("meditation chamber")));
    }

    /** Art practice from the place: a training ground +10/20/30%. */
    static double practiceFactor(Space s) {
        return 1 + 0.1 * Math.min(3, s.facility("training ground"));
    }

    static double healingFactor(Space s) {
        return TIER_HEALING[tier(s)];
    }

    static int craftBonus(Space s) {
        return TIER_CRAFT[tier(s)];
    }

    /** What he can do at his age (§9): 0–2 meditate and rest; 3–5 also practise; 6 on, everything. */
    static List<String> actions(double ageYears) {
        List<String> out = new ArrayList<>(List.of("meditate", "rest"));
        if (ageYears >= 3) out.add("practise");
        if (ageYears >= 6) {
            out.add("study");
            out.add("craft");
            out.add("build");
        }
        return out;
    }

    /** He may change the place itself (formations, facilities) only where he owns or rents it. */
    static boolean mayBuild(Space s) {
        return s != null && ("owner".equals(s.holding()) || "tenant".equals(s.holding()));
    }

    // ----- Reading the story's start -----

    @SuppressWarnings("unchecked")
    static Space fromSpec(Object o) {
        if (!(o instanceof Map<?, ?> m0)) return null;
        Map<String, Object> m = (Map<String, Object>) m0;
        String name = str(m.get("name"));
        if (name == null) return null;
        Map<String, Integer> facilities = new LinkedHashMap<>();
        if (m.get("facilities") instanceof Map<?, ?> f) {
            for (Map.Entry<?, ?> e : f.entrySet()) {
                if (e.getKey() == null || !(e.getValue() instanceof Number n)) continue;
                facilities.put(e.getKey().toString().toLowerCase(Locale.ROOT).trim(), Math.max(1, Math.min(3, n.intValue())));
            }
        }
        List<String> roles = new ArrayList<>();
        if (m.get("residents") instanceof List<?> list) for (Object r : list) if (str(r) != null) roles.add(str(r));
        String holding = str(m.get("holding"));
        String owner = str(m.get("owner"));
        if (holding == null) holding = owner == null ? "owner" : "dweller";
        int tier = m.get("tier") instanceof Number n ? Math.max(0, Math.min(4, n.intValue())) : 0;
        int rooms = m.get("rooms") instanceof Number n ? Math.max(0, n.intValue()) : 1;
        return new Space(name, str(m.get("kind")), owner, null, holding.toLowerCase(Locale.ROOT), tier, facilities, rooms, roles,
                List.of(), List.of(), Boolean.TRUE.equals(m.get("startInside")), List.of(), null);
    }

    /** Cards that match the space's residents by role ("his father", "mother") become its residents, and the owner's card is found. */
    static Space withCards(Space s, List<StoryCast.Card> cards) {
        if (s == null) return null;
        List<Long> residents = new ArrayList<>(s.residentsOrEmpty());
        boolean changed = false;
        boolean familyHome = s.residentRoles() != null && !s.residentRoles().isEmpty();
        for (String role : familyHome ? s.residentRoles() : List.<String>of()) {
            StoryCast.Card c = byRole(cards, role);
            if (c == null) c = familyMember(cards, role);
            if (c != null && c.id != null && !residents.contains(c.id)) {
                residents.add(c.id);
                changed = true;
            }
        }
        // A family home: all his family who live are its household
        if (familyHome) for (StoryCast.Card c : family(cards)) {
            if (c.id != null && !residents.contains(c.id)) {
                residents.add(c.id);
                changed = true;
            }
        }
        Long ownerId = s.ownerCardId();
        if (ownerId == null && s.owner() != null) {
            StoryCast.Card c = byRole(cards, s.owner());
            if (c == null) c = familyMember(cards, s.owner());
            if (c == null) c = Cultivation.cardNamed(cards, s.owner());
            // "Lin De (father, mortal stone-cutter)": the name before its description (the 1 Dec QA)
            if (c == null) c = Cultivation.cardNamed(cards, s.owner().replaceFirst("\\s*[(,].*$", "").trim());
            if (c != null && c.id != null) {
                ownerId = c.id;
                changed = true;
                if (!residents.contains(c.id) && "dweller".equals(s.holding())) residents.add(c.id);
            }
        }
        // The dead no longer live there
        List<Long> living = residents.stream().filter(id -> cards.stream().noneMatch(c -> id.equals(c.id) && StoryCast.DEAD.equals(c.status))).toList();
        if (living.size() != residents.size()) changed = true;
        // ...nor stay as guests (the 1 Dec QA: his late mother, made alive by mistake, came in as a guest)
        List<Long> guests = s.guestsOrEmpty().stream().filter(id -> cards.stream().noneMatch(c -> id.equals(c.id) && StoryCast.DEAD.equals(c.status))).toList();
        if (guests.size() != s.guestsOrEmpty().size()) changed = true;
        if (!changed) return s;
        return new Space(s.name(), s.kind(), s.owner(), ownerId, s.holding(), s.tier(), s.facilities(), s.rooms(), s.residentRoles(),
                living, guests, s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases());
    }

    /**
     * His family's cards (the world marks them): the household of a family home. The 30 Nov story #1 test: the world wrote
     * the parents' roles as "Coastal overseer of the Lin Clan side branch" and "Wife of Lin Kang", so roles alone found nobody.
     */
    static List<StoryCast.Card> family(List<StoryCast.Card> cards) {
        return cards.stream().filter(c -> Boolean.TRUE.equals(c.family) && !StoryCast.DEAD.equals(c.status)).toList();
    }

    /**
     * What each of the home's family residents is to him ("his father", "his mother"), as the code matched them. The 30 Nov
     * playtest: the world wrote Wei Ruo's role as "Household manager", the opening made her his mother, and the screen
     * still called her household manager. The screen and the narrator now both use this one match.
     */
    static Map<Long, String> familyRoles(Space s, List<StoryCast.Card> cards) {
        Map<Long, String> out = new LinkedHashMap<>();
        if (s == null || s.residentRoles() == null || cards == null) return out;
        for (String role : s.residentRoles()) {
            StoryCast.Card c = byRole(cards, role);
            if (c == null) c = familyMember(cards, role);
            String r = role.trim().toLowerCase(Locale.ROOT);
            if (c != null && c.id != null && !out.containsKey(c.id)) out.put(c.id, r.startsWith("his ") ? r : "his " + r);
        }
        return out;
    }

    /** One of his family by what they are to him: the role or bonds name it, else a spouse, else by sex. */
    static StoryCast.Card familyMember(List<StoryCast.Card> cards, String role) {
        if (role == null) return null;
        String key = role.toLowerCase(Locale.ROOT).replaceAll("\\b(his|her|their|the|a|an)\\b", "").trim();
        List<StoryCast.Card> fam = family(cards);
        boolean father = key.contains("father"), mother = key.contains("mother");
        // What they are to him: their role and their feeling toward him ("He is Lin Feng's father"), with every phrase that
        // ties the word to someone else taken out. The 30 Nov playtest (story 62): Lin Biao's bond "Father of Lin Yuzhu"
        // made the grandfather his father, while Lin Yuzhu's feeling said he was
        for (StoryCast.Card c : fam) {
            String t = toHim(c, cards, key);
            if ((father || mother) && t.contains("grand")) continue;
            if (t.matches("(?s).*\\b" + java.util.regex.Pattern.quote(key) + "\\b.*")) return c;
        }
        for (StoryCast.Card c : fam) {
            String t = relationText(c);
            // A grandfather is someone's father too (his bonds say so): never his
            if ((father || mother) && t.contains("grand")) continue;
            if (t.matches("(?s).*\\b" + java.util.regex.Pattern.quote(key) + "\\b.*") && !isOfSomeoneElse(t, cards, c, key)) return c;
        }
        if (!father && !mother) return null;
        for (StoryCast.Card c : fam) {
            String t = relationText(c);
            if (t.contains("grand")) continue;
            if (father && (t.contains("husband") || "male".equalsIgnoreCase(c.sex) && t.contains("wife"))) return c;
            if (mother && (t.matches("(?s).*\\bwife\\b.*") || "female".equalsIgnoreCase(c.sex) && t.contains("husband"))) return c;
        }
        for (StoryCast.Card c : fam) {
            if (relationText(c).contains("grand")) continue;
            if (father && "male".equalsIgnoreCase(c.sex) || mother && "female".equalsIgnoreCase(c.sex)) return c;
        }
        return null;
    }

    /** Role and feeling, without "X's father" or "father of X" where X is another carded person. */
    private static String toHim(StoryCast.Card c, List<StoryCast.Card> cards, String key) {
        String t = ((c.role == null ? "" : c.role) + " " + (c.feeling == null ? "" : c.feeling)).toLowerCase(Locale.ROOT);
        return withoutOthers(t, cards, c, key);
    }

    private static String withoutOthers(String t, List<StoryCast.Card> cards, StoryCast.Card self, String key) {
        String out = t;
        for (StoryCast.Card o : cards) {
            if (o == self || o.name == null || o.name.isBlank()) continue;
            // Full names only: a family shares a surname ("father of Lin Feng" must stay)
            for (String n : List.of(o.name.toLowerCase(Locale.ROOT))) {
                if (n.length() < 2) continue;
                String q = java.util.regex.Pattern.quote(n), k = java.util.regex.Pattern.quote(key);
                out = out.replaceAll(q + "[’']s\\s+" + k, " ").replaceAll(k + "\\s+(of|to)\\s+" + q, " ");
            }
        }
        return out;
    }

    private static boolean isOfSomeoneElse(String t, List<StoryCast.Card> cards, StoryCast.Card self, String key) {
        return !withoutOthers(t, cards, self, key).matches("(?s).*\\b" + java.util.regex.Pattern.quote(key) + "\\b.*");
    }

    private static String relationText(StoryCast.Card c) {
        StringBuilder b = new StringBuilder(c.role == null ? "" : c.role);
        if (c.bonds != null) for (StoryCast.Bond bond : c.bonds) if (bond != null && bond.bond != null) b.append(" ").append(bond.bond);
        return b.toString().toLowerCase(Locale.ROOT);
    }

    /** A card whose role names it ("father" matches "his father, a clan guard"); words like his/her/the are left out. */
    static StoryCast.Card byRole(List<StoryCast.Card> cards, String role) {
        if (role == null) return null;
        String key = role.toLowerCase(Locale.ROOT).replaceAll("\\b(his|her|their|the|a|an)\\b", "").trim();
        if (key.isEmpty()) return null;
        for (StoryCast.Card c : cards) {
            if (StoryCast.DEAD.equals(c.status)) continue;
            String r = c.role == null ? "" : c.role.toLowerCase(Locale.ROOT);
            if (r.matches(".*\\b" + java.util.regex.Pattern.quote(key) + "\\b.*")) return c;
        }
        return null;
    }

    // ----- Actions -----

    /** What one action did: the new state and clock, the lines for the log, or a warning to confirm first. */
    record Done(CultState state, int day, int minute, List<String> lines, String warning, String interrupt) {
        Done(CultState state, int day, int minute, List<String> lines, String warning) {
            this(state, day, minute, lines, warning, null);
        }
    }

    /**
     * One action, counted by the code. hours: how long (until: to the next stage when meditating, until healed when
     * resting). A dated event the action would pass is a warning first, unless confirmed. Returns null state with a warning
     * when it can't be done.
     */
    static Done act(long storyId, CultState c, String action, Double hours, boolean until, String artName, boolean confirm,
                    Integer today, Chapters chapters) {
        return act(storyId, c, action, hours, until, artName, confirm, today, chapters, null);
    }

    /** cards: the people, so visitors and deaths can reach him inside (step 5); null leaves them out. */
    static Done act(long storyId, CultState c, String action, Double hours, boolean until, String artName, boolean confirm,
                    Integer today, Chapters chapters, List<StoryCast.Card> cards) {
        return act(storyId, c, action, hours, until, artName, confirm, today, chapters, cards, 0);
    }

    static Done act(long storyId, CultState c, String action, Double hours, boolean until, String artName, boolean confirm,
                    Integer today, Chapters chapters, List<StoryCast.Card> cards, double raid) {
        Space s = c.here();
        int day = today == null ? 1 : today;
        int minute = c.minuteNow();
        if (s == null) return refused(c, day, minute, "He isn't in his space.");
        if (c.fxOrEmpty().ended() != null) return refused(c, day, minute, c.fxOrEmpty().ended() + " Rewind to go back.");
        if (action != null && action.equalsIgnoreCase("dismiss")) return dismissed(c, s, artName, day, minute);
        String guestNo = guestRefusal(s, today);
        if (guestNo != null) return refused(c, day, minute, guestNo);
        Sheet h = c.hero();
        double age = Cultivation.ageYears(h, today, c);
        String a = action == null ? "" : action.toLowerCase(Locale.ROOT).trim();
        if (!actions(age).contains(a) || "guest".equals(s.holding()) && a.equals("build")) {
            if (!actions(99).contains(a)) return refused(c, day, minute, "Choose what to do: " + String.join(", ", actions(age)) + ".");
            return refused(c, day, minute, a.isEmpty() ? "Choose what to do." : "At " + Cultivation.ageText(age) + " he can't "
                    + a + " yet: " + String.join(", ", actions(age)) + " only.");
        }
        double wound = h.woundNow();
        if ((a.equals("meditate") || a.equals("study") || a.equals("practise")) && wound > 45) {
            return refused(c, day, minute, "Too badly hurt (" + CultivationRules.woundLevel(wound) + "): he can only rest.");
        }
        double cap = CultivationRules.dailyCap(age, h.realmNow());
        if (a.equals("craft")) return crafted(c, s, h, age, artName, confirm, day, minute, cap, chapters);
        if (a.equals("build")) return built(c, s, h, artName, confirm, day, minute, chapters);
        if ((a.equals("meditate") || a.equals("study") || a.equals("practise")) && CultivationEffects.blocked(c, "cultivate", today)) {
            return refused(c, day, minute, "Something on him stops him cultivating: " + conditionNames(c, today) + ".");
        }
        if (a.equals("craft") && CultivationEffects.blocked(c, "craft", today)) {
            return refused(c, day, minute, "Something on him stops him crafting: " + conditionNames(c, today) + ".");
        }
        // Conditions and special things change his speed and healing (§20)
        double speedMod = Math.max(0.1, 1 + CultivationEffects.mod(c, "speed", today));
        double healMod = Math.max(0.1, 1 + CultivationEffects.mod(c, "heal", today));
        double perHour = switch (a) {
            case "meditate" -> CultivationRules.progressPerHour(h, cultivationFactor(s), age) * speedMod; // shown only, not used to cultivate
            case "rest" -> CultivationRules.healPerHour(h, healingFactor(s)) * healMod;
            default -> 0;
        };
        // How many hours of the action: as asked, or until the next stage / until healed
        double want;
        if (until && a.equals("meditate")) {
            if (CultivationRules.atGate(h)) return refused(c, day, minute, "He is at the peak of his realm: the next step is /breakthrough.");
            // In Qi, with his age moving on over the years it takes
            double need = CultivationRules.qiToNext(h) / speedMod;
            // The Star Body's nights depend on how long he sits: count the hours, then again with that stretch's nights
            double hrs = CultivationRules.hoursFor(h, cultivationFactor(s), age, need, cap,
                    CultivationRules.starFactor(h, minute, 24 * 30, cap));
            if (hrs > 0) hrs = CultivationRules.hoursFor(h, cultivationFactor(s), age, need, cap, CultivationRules.starFactor(h, minute, hrs, cap));
            // The spirit stones set out here make it shorter (twice over, as the boosted share depends on the length)
            for (int k = 0; k < 2 && hrs > 0 && c.boostAt(s.name()) > 0; k++) {
                hrs = CultivationRules.hoursFor(h, cultivationFactor(s), age, need / CultivationRules.stoneFactor(c, s.name(), hrs), cap,
                        CultivationRules.starFactor(h, minute, hrs, cap));
            }
            want = hrs < 0 ? 0 : hrs;
        } else if (until && a.equals("rest")) {
            if (wound <= 0) return refused(c, day, minute, "He isn't hurt.");
            want = perHour <= 0 ? 0 : wound / perHour;
        } else {
            want = hours == null ? 0 : hours;
            // At the peak of his realm meditation adds nothing; short of it, he stops when he gets there (the 1 Dec QA:
            // 5,000 h meditations at QC9 100% spent 312 days each for nothing)
            if (a.equals("meditate") && h.realmNow() >= 1 && h.realmNow() < CultivationRules.TOP_REALM) {
                if (CultivationRules.atGate(h)) {
                    return refused(c, day, minute, "He is at the peak of his realm: meditating adds nothing now. The next step is /breakthrough.");
                }
                double toPeak = (CultivationRules.qiToNext(h)
                        + (CultivationRules.stages(h.realmNow()) - h.stageNow()) * CultivationRules.qiNeeded(h.realmNow())) / speedMod;
                double hrsPeak = CultivationRules.hoursFor(h, cultivationFactor(s), age, toPeak, cap,
                        CultivationRules.starFactor(h, minute, Math.min(want, 24 * 30), cap));
                for (int k = 0; k < 2 && hrsPeak > 0 && c.boostAt(s.name()) > 0; k++) {
                    hrsPeak = CultivationRules.hoursFor(h, cultivationFactor(s), age, toPeak / CultivationRules.stoneFactor(c, s.name(), hrsPeak), cap,
                            CultivationRules.starFactor(h, minute, hrsPeak, cap));
                }
                if (hrsPeak > 0 && want > hrsPeak + 0.25) want = hrsPeak + 0.01;
            }
        }
        want = Math.max(0, want);
        double capFor = a.equals("rest") ? 24 : cap;
        if (wallHours(want, capFor) > MAX_HOURS) want = busyWithin(MAX_HOURS, capFor);
        if (want < 0.25) return refused(c, day, minute, "Say how many hours (at least a quarter of an hour).");
        Art art = null;
        Item manual = null;
        if (a.equals("practise") || a.equals("study")) {
            art = artName == null ? null : Cultivation.artNamed(h.artsOrEmpty(), artName);
            if (a.equals("study") && art == null) manual = artName == null ? null : Cultivation.itemNamed(h.itemsOrEmpty(), artName);
            // Only a manual teaches an art: a recipe, a pill or a token isn't studied (the 30 Nov QA made an art of a recipe)
            if (manual != null && !"manual".equals(manual.kind())) return refused(c, day, minute, manual.name() + " isn't a manual to study.");
            if (a.equals("practise") && (art == null || art.masteryNow() == 0)) return refused(c, day, minute, "Practise which art he knows?");
            if (a.equals("study") && art == null && manual == null) return refused(c, day, minute, "Study which manual or art?");
            if (a.equals("study") && art != null && art.masteryNow() > 0) return refused(c, day, minute, art.name() + " is already learned: practise it.");
        }
        // Rest needs no sleep break; the others run at most the day's cap of waking hours
        double busyCap = a.equals("rest") ? 24 : cap;
        // The world reaching him (step 5): the first visitor or death in the time it would take stops it there
        Interrupt stop = null;
        double wallToStop = -1;
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> quiet = new ArrayList<>();
        if (cards != null) {
            double wall = wallHours(want, busyCap);
            int lastDay = day + (int) ((minute + Math.round(wall * 60)) / Cultivation.DAY_MINUTES);
            stop = firstInterrupt(storyId, c, cards, s, day, lastDay, quiet, raid);
            // His household's trips that began in these days, quietly in the inbox (the player, 1 Dec)
            quiet.addAll(tripsBegun(storyId, withCards(s, cards), cards, day, stop == null ? lastDay : stop.day(), age));
            if (stop != null) {
                double wallTo = Math.max(0, (stop.day() - day) * 24.0 + 8 - minute / 60.0);
                wallToStop = wallTo;
                want = Math.min(want, busyWithin(wallTo, busyCap));
                if (want < 0.25) {
                    CultState now = c.withInbox(withItems(c.inboxOrEmpty(), quiet, stop.item()));
                    return new Done(now, day, minute, List.of(), null, stop.item().text());
                }
            }
        }
        double elapsed = wallHours(want, busyCap);
        // The 30 Nov playtest: a visitor knocked at 02:15 while the house slept. Stopped by someone at the door, he is
        // done when they come, at 08:00 on their day (the hours between are sleep)
        if (stop != null && wallToStop >= elapsed) elapsed = wallToStop;
        int endDay = day + (int) ((minute + Math.round(elapsed * 60)) / Cultivation.DAY_MINUTES);
        if (!confirm) {
            String passing = passes(chapters, day, endDay);
            if (passing != null) {
                return new Done(null, day, minute, List.of(), passing + " Do it anyway, or choose fewer hours.");
            }
        }

        List<String> lines = new ArrayList<>();
        String start = Cultivation.clockText(minute);
        // Boosted hours this meditation draws from the spirit stones set out here
        double usedStones = 0;
        switch (a) {
            case "meditate" -> {
                double before = h.progressNow();
                int realmBefore = h.realmNow(), stageBefore = h.stageNow();
                double qi = CultivationRules.qiOver(h, cultivationFactor(s), age, want, busyCap,
                        CultivationRules.starFactor(h, minute, want, busyCap)) * speedMod;
                // The spirit stones set out here: their hours are used only while he meditates (the player, 1 Dec)
                if (c.boostAt(s.name()) > 0) {
                    usedStones = Math.min(want, c.boostAt(s.name()));
                    qi *= CultivationRules.stoneFactor(c, s.name(), want);
                }
                double[] r = CultivationRules.advanceQi(h.realmNow(), h.stageNow(), h.progressNow(), qi);
                h = Cultivation.withRealm(h, (int) r[0], (int) r[1], r[2]);
                if (r[3] > 0) h = Cultivation.withPills(h, 0);
                lines.add("Meditated " + spanText(want, wallHours(want, busyCap)) + ": " + CultivationRules.shortRealm(realmBefore, stageBefore) + " "
                        + round(before, 2) + "% → " + CultivationRules.shortRealm(h.realmNow(), h.stageNow()) + " " + round(h.progressNow(), 2) + "%");
                if (usedStones > 0) {
                    List<String> used = new ArrayList<>();
                    CultivationRules.drawStones(c, s.name(), want, used);
                    lines.add("Spirit stones: " + String.join(", ", used) + " (" + round(Math.max(0, c.boostAt(s.name()) - usedStones), 1)
                            + " h left here)");
                }
                if (r[3] > 0) lines.add("Breakthrough: " + CultivationRules.realmName(h.realmNow(), h.stageNow()));
                if (CultivationRules.atGate(h)) lines.add("He reached the peak of his realm: the next step is a realm breakthrough");
            }
            case "rest" -> {
                double w = Math.max(0, wound - want * perHour);
                h = Cultivation.withWound(h, w);
                lines.add("Rested " + spanText(want, wallHours(want, busyCap)) + ": wound " + round(wound, 1) + " → " + round(w, 1) + " (" + CultivationRules.woundLevel(w) + ")");
            }
            case "practise", "study" -> {
                List<String> artLines = new ArrayList<>();
                double effective = a.equals("practise") ? want * practiceFactor(s) : want;
                String name = art != null ? art.name() : manual.name();
                h = Cultivation.practiseIn(h, name, effective, a.equals("study"), artLines);
                // Where the art stands now (the 1 Dec QA: "Practised … 40 h" said nothing of how far he got)
                Art now = Cultivation.artNamed(h.artsOrEmpty(), name);
                String stands = now == null ? "" : now.masteryNow() == 0
                        ? (now.studied() == null ? "" : " → " + Cultivation.round1(now.studied()) + " h studied")
                        : " → " + CultivationRules.masteryName(now.masteryNow())
                        + (now.masteryNow() < 3 && now.toNext() != null && now.toNext() > 0 ? " " + Cultivation.round1(now.toNext()) + "%" : "");
                lines.add((a.equals("study") ? "Studied " : "Practised ") + name + " " + spanText(want, wallHours(want, busyCap)) + stands);
                for (String l : artLines) if (!l.startsWith("Studied ")) lines.add(l);
            }
            default -> {
            }
        }
        // Healing goes on through the other hours too: sleep at the place's rate, waking hours at the base rate
        if (!a.equals("rest") && h.woundNow() > 0) {
            double sleep = Math.max(0, elapsed - want);
            double healed = want * CultivationRules.healPerHour(h, 1) + sleep * CultivationRules.healPerHour(h, healingFactor(s));
            h = Cultivation.withWound(h, Math.max(0, h.woundNow() - healed));
        }
        int total = minute + (int) Math.round(elapsed * 60);
        int newDay = day + total / Cultivation.DAY_MINUTES;
        int newMinute = total % Cultivation.DAY_MINUTES;
        String stamp = StoryServiceImpl.dateOfDay(day) + " " + start + "–" + (newDay > day ? StoryServiceImpl.dateOfDay(newDay) + " " : "")
                + Cultivation.clockText(newMinute) + " ";
        List<String> logs = new ArrayList<>(c.logOrEmpty());
        for (String l : lines) logs.add(stamp + l);
        List<String> visit = new ArrayList<>(s.visitOrEmpty());
        visit.addAll(lines);
        // Guests go home when he settles into something long (§9: over 4 hours)
        List<Long> guests = s.guestsOrEmpty();
        if (elapsed > 4 && !guests.isEmpty()) {
            lines.add("His guests went home");
            visit.add("His guests went home while he was at it");
            guests = List.of();
        }
        Space after = new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), guests, true, tail(visit, VISIT_KEPT), s.enteredDay(), s.claimed(), s.aliases());
        CultState next = put(new CultState(h, c.people(), newMinute, c.startAgeDays(), c.grownDay(), tail(logs, 40), c.news(), c.fight(),
                c.space(), c.visiting(), c.at(), c.settings(), withItems(c.inboxOrEmpty(), quiet, stop == null ? null : stop.item()), c.fx(), c.boost()), after);
        if (usedStones > 0) next = CultivationRules.drawStones(next, s.name(), usedStones, new ArrayList<>());
        if (stop != null) {
            lines.add("Stopped: " + stop.item().text());
            List<String> v = new ArrayList<>(after.visitOrEmpty());
            v.add(stop.item().text());
            next = put(next, new Space(after.name(), after.kind(), after.owner(), after.ownerCardId(), after.holding(), after.tier(), after.facilities(),
                    after.rooms(), after.residentRoles(), after.residents(), after.guests(), after.inside(), tail(v, VISIT_KEPT), after.enteredDay(), after.claimed(), after.aliases()));
        }
        return new Done(next, newDay, newMinute, lines, null, stop == null ? null : stop.item().text());
    }

    // ----- Crafting and building (step 3) -----

    private static Done crafted(CultState c, Space s, Sheet h, double age, String name, boolean confirm, int day, int minute,
                                double cap, Chapters chapters) {
        CultivationCraft.Recipe r = CultivationCraft.recipe(name);
        if (r == null || !CultivationCraft.known(h).contains(r)) return refused(c, day, minute, "He holds no recipe for that.");
        if (CultivationCraft.level(h, r.craft()) < r.level()) {
            return refused(c, day, minute, r.name() + " needs " + r.craft() + " level " + r.level() + "; his is "
                    + CultivationCraft.level(h, r.craft()) + ".");
        }
        if (r.kind().startsWith("facility") && !mayBuild(s)) return refused(c, day, minute, "A formation is set into the place itself: only where he owns or rents it.");
        List<Item> left = CultivationCraft.takeMaterials(h.itemsOrEmpty(), r);
        if (left == null) return refused(c, day, minute, "Not enough materials: " + CultivationCraft.needsText(r, h.itemsOrEmpty()) + ".");
        double elapsed = wallHours(r.hours(), cap);
        int endDay = day + (int) ((minute + Math.round(elapsed * 60)) / Cultivation.DAY_MINUTES);
        if (!confirm) {
            String passing = passes(chapters, day, endDay);
            if (passing != null) return new Done(null, day, minute, List.of(), passing + " Do it anyway, or wait.");
        }
        int chance = CultivationCraft.chance(h, r, s);
        // A child's small hands: −10% until 10 (§9)
        if (age < 10) chance = Math.max(5, chance - 10);
        java.util.Random rnd = new java.util.Random();
        CultivationCraft.Batch b = rnd.nextInt(100) < chance ? CultivationCraft.roll(h, r, s, new java.util.Random(rnd.nextLong()))
                : new CultivationCraft.Batch(false, null, 0, r.step(), 5 * r.level());
        // A roll that the success check passed but the inner roll failed counts as a success at low quality
        if (!b.success() && b.xp() > 5 * r.level()) b = new CultivationCraft.Batch(true, "low", 1, r.step(), 10 * r.level());
        List<String> lines = new ArrayList<>();
        Sheet after = Cultivation.withItems(h, left);
        Space place = s;
        if (!b.success()) {
            lines.add("Crafting " + r.name() + " failed (" + chance + "%): the materials are lost");
        } else if (r.kind().startsWith("facility")) {
            String[] parts = r.kind().split(":");
            String facility = parts[1];
            int level = parts.length > 2 ? Integer.parseInt(parts[2]) : 1;
            Map<String, Integer> f = new java.util.LinkedHashMap<>(s.facilitiesOrEmpty());
            f.put(facility, Math.max(level, f.getOrDefault(facility, 0)));
            place = withFacilities(s, f);
            lines.add("Set " + r.name() + " into " + s.name() + " (" + chance + "%)");
        } else {
            String kind = r.kind().startsWith("gear") ? "gear" : r.kind();
            String made = b.step() > r.step() && kind.equals("gear") ? "Perfect " + r.name() : r.name();
            List<Item> items = new ArrayList<>(after.itemsOrEmpty());
            Item had = null;
            for (Item i : items) if (i.name() != null && i.name().equalsIgnoreCase(made)) had = i;
            if (had != null && !kind.equals("gear")) items.set(items.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + b.count()));
            else items.add(new Item(made, kind, b.step(), b.quality(), b.count()));
            after = Cultivation.withItems(after, items);
            lines.add("Crafted " + (b.count() > 1 ? b.count() + " × " : "") + made + " (" + b.quality() + " quality, " + chance + "%)");
        }
        // XP, and the level it may bring
        int lvl = CultivationCraft.level(after, r.craft());
        int[] g = CultivationCraft.gain(lvl, CultivationCraft.xp(after, r.craft()), b.xp());
        Map<String, Integer> crafts = new java.util.LinkedHashMap<>(after.crafts() == null ? Map.of() : after.crafts());
        crafts.put(r.craft(), g[0]);
        crafts.put(r.craft() + ".xp", g[1]);
        if (g[0] > lvl) lines.add(capital(r.craft()) + " rose to level " + g[0]);
        after = withCrafts(after, crafts);
        return finish(c, place, after, lines, r.hours(), elapsed, day, minute);
    }

    private static Done built(CultState c, Space s, Sheet h, String facility, boolean confirm, int day, int minute, Chapters chapters) {
        String f = facility == null ? "" : facility.toLowerCase(Locale.ROOT).trim();
        if (!CultivationCraft.BUILT.contains(f)) return refused(c, day, minute, "Build what? " + String.join(", ", CultivationCraft.BUILT) + ".");
        if (!mayBuild(s)) return refused(c, day, minute, "It isn't his place to build in" + (s.owner() == null ? "" : ": it belongs to " + s.owner()) + ".");
        long[] cost = CultivationCraft.buildCost(s, f);
        if (cost == null) return refused(c, day, minute, "The " + f + " is already at its highest level.");
        Money paid = CultivationCraft.pay(h.moneyOrZero(), cost[0]);
        if (paid == null) return refused(c, day, minute, "Level " + cost[2] + " " + f + " costs " + cost[0] + " low-grade stones; he has "
                + CultivationRules.moneyText(h.moneyOrZero()) + ".");
        double elapsed = cost[1] * 24.0;
        if (!confirm) {
            String passing = passes(chapters, day, day + (int) cost[1]);
            if (passing != null) return new Done(null, day, minute, List.of(), passing + " Do it anyway, or wait.");
        }
        Map<String, Integer> fac = new java.util.LinkedHashMap<>(s.facilitiesOrEmpty());
        fac.put(f, (int) cost[2]);
        List<String> lines = List.of("Built a level " + cost[2] + " " + f + " for " + cost[0] + " low-grade stones (" + cost[1] + " days)");
        return finish(c, withFacilities(s, fac), Cultivation.withMoney(h, paid), new ArrayList<>(lines), 0, elapsed, day, minute);
    }

    /** The clock, the log and the visit after a craft or a build. */
    private static Done finish(CultState c, Space s, Sheet h, List<String> lines, double busy, double elapsed, int day, int minute) {
        if (h.woundNow() > 0) {
            double healed = busy * CultivationRules.healPerHour(h, 1) + Math.max(0, elapsed - busy) * CultivationRules.healPerHour(h, healingFactor(s));
            h = Cultivation.withWound(h, Math.max(0, h.woundNow() - healed));
        }
        int total = minute + (int) Math.round(elapsed * 60);
        int newDay = day + total / Cultivation.DAY_MINUTES;
        int newMinute = total % Cultivation.DAY_MINUTES;
        String stamp = StoryServiceImpl.dateOfDay(day) + " " + Cultivation.clockText(minute) + "–" + (newDay > day ? StoryServiceImpl.dateOfDay(newDay) + " " : "")
                + Cultivation.clockText(newMinute) + " ";
        List<String> logs = new ArrayList<>(c.logOrEmpty());
        for (String l : lines) logs.add(stamp + l);
        List<String> visit = new ArrayList<>(s.visitOrEmpty());
        visit.addAll(lines);
        List<Long> guests = elapsed > 4 ? List.of() : s.guestsOrEmpty();
        if (elapsed > 4 && !s.guestsOrEmpty().isEmpty()) lines.add("His guests went home");
        Space after = new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), guests, true, tail(visit, VISIT_KEPT), s.enteredDay(), s.claimed(), s.aliases());
        return new Done(put(new CultState(h, c.people(), newMinute, c.startAgeDays(), c.grownDay(), tail(logs, 40), c.news(), c.fight(),
                c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost()), after), newDay, newMinute, lines, null);
    }

    /**
     * Spirit stones set out in the place he is in (the player, 1 Dec): paid now for days × the day's cost, kept here as hours
     * (days × 24) that only his meditation here uses up.
     */
    record Boosted(CultState state, String line, String refused) {
    }

    static Boosted boosted(CultState c, Space s, Integer days, String grade) {
        if (s == null) return new Boosted(c, null, "Only in his own home or one of his places.");
        int d = days == null ? 0 : days;
        if (d < 1) return new Boosted(c, null, "Set out stones for at least one day.");
        if (d > 365) return new Boosted(c, null, "A year at most at a time.");
        Sheet h = c.hero();
        String g = grade == null ? "low" : grade.trim().toLowerCase(Locale.ROOT);
        if (!CultivationRules.STONE_GRADES.contains(g)) return new Boosted(c, null, "Which stones? low, mid, high or top.");
        long perDay = CultivationRules.stonesPerDay(h.realmNow());
        if (perDay < 0) return new Boosted(c, null, "A mortal can't draw Qi from spirit stones yet: that comes with Qi Condensation.");
        long count = perDay * d;
        long cost = count * CultivationRules.stoneLow(g);
        Money paid = CultivationCraft.pay(h.moneyOrZero(), cost);
        if (paid == null) {
            return new Boosted(c, null, d + " day" + (d == 1 ? "" : "s") + " take " + count + " " + g + "-grade stone" + (count == 1 ? "" : "s")
                    + " (" + perDay + " a day in his realm); he has " + CultivationRules.moneyText(h.moneyOrZero()) + ".");
        }
        double before = c.boostAt(s.name(), g);
        CultState next = c.withHero(Cultivation.withMoney(h, paid)).withBoost(s.name(), g, before + d * 24.0);
        return new Boosted(next, "Set out " + count + " " + g + "-grade stone" + (count == 1 ? "" : "s") + " in " + s.name() + ": " + (d * 24)
                + " h of meditation at +" + Math.round(CultivationRules.stoneBonus(g) * 100) + "% (" + Math.round(next.boostAt(s.name())) + " h here now)", null);
    }

    /** The place after an action goes back where it came from: the friend's he is visiting, or his own. */
    static CultState put(CultState c, Space after) {
        if (c.visiting() != null && c.visiting().insideNow()) return c.withVisiting(after);
        return c.withSpace(after);
    }

    // ----- The world reaching him inside (step 5) -----

    /** What stops an action: the day it comes, and its inbox item. */
    record Interrupt(int day, com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem item) {
    }

    private static final java.util.regex.Pattern FAMILY = java.util.regex.Pattern.compile(
            "(?i)\\b(mother|father|mum|mom|dad|brother|sister|grand\\w*|wife|husband|son|daughter|aunt|uncle|cousin|master|teacher|disciple|betrothed)\\b");
    /** A close person comes by about once in fifty days. */
    static final double VISIT_CHANCE = 0.02;
    private static final int INBOX_KEPT = 30;

    /**
     * How likely someone is to come by on a day: someone welcome or close chooses for themselves (the player, 2026-11-30: an
     * invitation is permission, not a promise). By closeness: +3 2%, +2 1.5%, +1 0.7%, else 0.3% if welcome; never if hostile.
     */
    static double visitChance(CultState c, StoryCast.Card card, boolean welcome) {
        // someone he took from by force keeps away from him (the player, 2 Dec)
        if (card.extorted != null && card.extorted > 0) return 0;
        int k = CultivationEffects.closeness(c, card);
        if (k < 0) return 0;
        if (k >= 3) return VISIT_CHANCE;
        if (k == 2) return 0.015;
        if (k == 1) return 0.007;
        return welcome || close(card) ? 0.003 : 0;
    }

    /** Someone close: family, a master or disciple, or someone whose feeling for him is warm. */
    static boolean close(StoryCast.Card c) {
        return c.role != null && FAMILY.matcher(c.role).find() || c.feeling != null && CLOSE.matcher(c.feeling).find();
    }

    /**
     * The first visitor at the door or death of someone close between the two days, when that kind interrupts; the ones
     * he chose not to be stopped by go into quiet (the inbox). Deterministic for a story, a person and a day.
     */
    static Interrupt firstInterrupt(long storyId, CultState c, List<StoryCast.Card> cards, Space s, int fromDay, int toDay,
                                    List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> quiet) {
        return firstInterrupt(storyId, c, cards, s, fromDay, toDay, quiet, 0);
    }

    /** raid: the chance a day raiders come (phase 5, §9); a raid always interrupts, whatever the settings. */
    static Interrupt firstInterrupt(long storyId, CultState c, List<StoryCast.Card> cards, Space s, int fromDay, int toDay,
                                    List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> quiet, double raid) {
        if (toDay <= fromDay) return null;
        Interrupt best = null;
        int span = Math.min(toDay, fromDay + 3650);
        if (raid > 0) {
            for (int d = fromDay + 1; d <= span; d++) {
                if (CultivationRules.seeded(storyId * 13L + d * 31L + 777).nextDouble() < raid) {
                    best = new Interrupt(d, new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(d, "raid",
                            "⚔ Raiders at the gate!", null, true));
                    break;
                }
            }
        }
        for (StoryCast.Card card : cards) {
            boolean welcome = card.id != null && c.fxOrEmpty().welcomeOrEmpty().contains(card.id);
            if (card.id == null || StoryCast.DEAD.equals(card.status) || !close(card) && !welcome) continue;
            String name = StoryCast.display(card);
            // A death of old age, by their sheet
            Sheet p = Cultivation.sheetOf(c.peopleOrEmpty(), card.id);
            if (p != null && p.bornDay() != null && !Boolean.TRUE.equals(p.dead())) {
                int dies = p.bornDay() + CultivationRules.lifespan(p.realmNow()) * 360 + 1;
                if (dies > fromDay && dies <= span) {
                    var item = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(dies, "death",
                            "🕯 " + name + " has passed away (" + StoryServiceImpl.dateOfDay(dies) + ").", card.id, false);
                    if (c.interrupts("deaths")) {
                        if (best == null || dies < best.day()) best = new Interrupt(dies, item);
                    } else if (quiet.size() < 10) quiet.add(item);
                }
            }
            // A visit: not those who live there or are already in
            if (s.residentsOrEmpty().contains(card.id) || s.guestsOrEmpty().contains(card.id) || card.id.equals(s.ownerCardId())) continue;
            for (int d = fromDay + 1; d <= span; d++) {
                if (CultivationRules.seeded(storyId * 1_000_003L + card.id * 7919L + d).nextDouble() >= visitChance(c, card, welcome)) continue;
                if (c.interrupts("visitors")) {
                    var door = new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(d, "door",
                            "🚪 " + name + " is at the door.", card.id, true);
                    if (best == null || d < best.day()) best = new Interrupt(d, door);
                    break;
                }
                if (quiet.size() < 10) quiet.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(d, "visit",
                        name + " came by on " + StoryServiceImpl.dateOfDay(d) + "; he didn't come to the door.", card.id, false));
            }
        }
        return best;
    }

    private static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> withItems(
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> inbox,
            List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> quiet,
            com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem stop) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> out = new ArrayList<>(inbox);
        out.addAll(quiet);
        if (stop != null) out.add(stop);
        return tail(out, INBOX_KEPT);
    }

    /** The busy hours that fit into so many hours on the clock, with nights between days. */
    static double busyWithin(double wall, double cap) {
        if (cap >= 24) return wall;
        int days = (int) Math.floor(wall / 24);
        return days * cap + Math.min(wall - days * 24.0, cap);
    }

    /** Answers the door: in as a guest, or not now (it stays in the inbox as a visit). */
    static CultState answered(CultState c, Long cardId, boolean letIn, List<StoryCast.Card> cards) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> out = new ArrayList<>();
        boolean found = false;
        String name = null;
        for (var i : c.inboxOrEmpty()) {
            if (i.openNow() && "door".equals(i.kind()) && i.cardId() != null && i.cardId().equals(cardId)) {
                found = true;
                StoryCast.Card card = cardOf(cards, cardId);
                name = card == null ? "Someone" : StoryCast.display(card);
                out.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(i.day(), "visit",
                        letIn ? name + " came by and he let them in." : name + " came by; he sent them away for now.", cardId, false));
            } else {
                out.add(i);
            }
        }
        if (!found) return null;
        CultState next = c.withInbox(out);
        Space s = next.here();
        if (s == null) return next;
        List<String> visit = new ArrayList<>(s.visitOrEmpty());
        visit.add(letIn ? name + " came by and he let them in" : name + " came to the door; he sent them away for now");
        List<Long> guests = new ArrayList<>(s.guestsOrEmpty());
        if (letIn && !guests.contains(cardId)) guests.add(cardId);
        return put(next, new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), guests, s.inside(), tail(visit, VISIT_KEPT), s.enteredDay(), s.claimed(), s.aliases()));
    }

    // ----- Guests, residents and guest mode (step 4) -----

    private static final java.util.regex.Pattern COLD = java.util.regex.Pattern.compile(
            "(?i)(hostil|hate|loath|despis|distrust|resent|wary|suspicio|dislike|contempt|angry|furious|annoy|irritat|fear)");
    private static final java.util.regex.Pattern CLOSE = java.util.regex.Pattern.compile(
            "(?i)(love|adore|devot|trust|fond|close|dear|cherish|loyal|sworn|brother|sister|friend|admir|warm)");

    /** As a guest he may use the place while the host is willing: three days for most, a month for someone close. */
    static String guestRefusal(Space s, Integer today) {
        if (!"guest".equals(s.holding())) return null;
        String feeling = s.kind() == null ? "" : s.kind();
        int stay = s.enteredDay() == null || today == null ? 0 : today - s.enteredDay();
        boolean close = CLOSE.matcher(feeling).find();
        if (COLD.matcher(feeling).find()) return (s.owner() == null ? "The host" : s.owner()) + " won't have him use the place.";
        if (stay > (close ? 30 : 3)) return (s.owner() == null ? "The host" : s.owner()) + " has had enough of a guest: it is time to leave.";
        return null;
    }

    // A host named as a group or a public place is no one's home (story 76, 1 Dec: "Trial Grounds", host "Iron Sword Sect",
    // was offered as a guest's visit at tier 0)
    private static final java.util.regex.Pattern NOT_A_PERSON = java.util.regex.Pattern.compile(
            "(?i)(\\b(sect|clan|guild|academy|pavilion|palace|brotherhood|sisterhood|alliance|society|league|gang|order|army|"
                    + "empire|kingdom|dynasty|temple|monastery|school|association|council|court)\\b"
                    + "|\\b(hall|halls|grounds|ground|arena|square|plaza|market|peak|mountain|valley|city|town|village|gate|tower|"
                    + "library|pavilions|realm|forest|wilds|ruins)\\s*$)");

    /** A host that is a person: someone with a card, or a name that reads as no group or public place. */
    static boolean personHost(String host, Long hostCardId) {
        if (host == null || host.isBlank()) return false;
        return hostCardId != null || !NOT_A_PERSON.matcher(host.trim()).find();
    }

    /** Going in as a guest where the story has him at someone's home: their place, at a tier by their realm. */
    static CultState visit(CultState c, List<StoryCast.Card> cards, Integer today) {
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where at = c.at();
        if (at == null || !personHost(at.host(), at.hostCardId())) return null;
        StoryCast.Card host = at.hostCardId() == null ? Cultivation.cardNamed(cards, at.host()) : cardOf(cards, at.hostCardId());
        Sheet hs = host == null ? null : Cultivation.sheetOf(c.peopleOrEmpty(), host.id);
        int realm = hs == null ? 0 : hs.realmNow();
        int tier = realm <= 0 ? 0 : Math.min(4, realm);
        String hostName = host == null ? at.host() : StoryCast.display(host);
        String name = at.place() != null && !at.place().isBlank() ? at.place() : hostName + "'s home";
        // The host's feeling rides in kind, so the guest rules read it without the card
        String feeling = host == null || host.feeling == null ? "" : host.feeling;
        Space v = new Space(name, feeling, hostName, host == null ? null : host.id, "guest", tier, Map.of(), 0, List.of(),
                host == null || host.id == null ? List.of() : List.of(host.id), List.of(), true, List.of(), today);
        return c.withVisiting(v);
    }

    /** Lines of something done in his space (a closed-door breakthrough), into the log and the stay the narrator hears of. */
    static CultState noted(CultState c, List<String> lines, Integer day) {
        Space s = c.here();
        if (s == null || lines.isEmpty()) return c;
        List<String> visit = new ArrayList<>(s.visitOrEmpty());
        visit.addAll(lines);
        List<String> logs = new ArrayList<>(c.logOrEmpty());
        for (String l : lines) logs.add((day == null ? "" : StoryServiceImpl.dateOfDay(day) + " ") + l);
        Space after = new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), s.guests(), true, tail(visit, VISIT_KEPT), s.enteredDay(), s.claimed(), s.aliases());
        return put(new CultState(c.hero(), c.people(), c.minute(), c.startAgeDays(), c.grownDay(), tail(logs, 40), c.news(), c.fight(),
                c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost()), after);
    }

    /** Asks a resident to move out of a place he owns or rents. */
    private static Done dismissed(CultState c, Space s, String who, int day, int minute) {
        if (!mayBuild(s)) return refused(c, day, minute, "Only the owner says who lives here.");
        Long id = null;
        try {
            id = who == null ? null : Long.valueOf(who.trim());
        } catch (NumberFormatException e) {
            // a name, not an id
        }
        List<Long> residents = new ArrayList<>(s.residentsOrEmpty());
        if (id == null || !residents.remove(id)) return refused(c, day, minute, "They don't live here.");
        Space after = new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), residents, s.guests(), s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases());
        List<String> lines = new ArrayList<>(List.of("Asked a resident to move out"));
        List<String> visit = new ArrayList<>(after.visitOrEmpty());
        visit.add("He asked someone living here to move out (card " + id + ")");
        after = new Space(after.name(), after.kind(), after.owner(), after.ownerCardId(), after.holding(), after.tier(), after.facilities(),
                after.rooms(), after.residentRoles(), after.residents(), after.guests(), after.inside(), tail(visit, VISIT_KEPT), after.enteredDay(), after.claimed(), after.aliases());
        return new Done(put(c, after), day, minute, lines, null);
    }

    /**
     * An invitation the story made, by the rules of his place: a guest may always come; someone may live there only where
     * he owns or rents it and a room is free, or where the owner agreed. Returns the place after it and a line, or why not.
     */
    static Object[] invited(Space s, StoryCast.Card who, String as, boolean ownerAgreed) {
        if (s == null || who == null || who.id == null) return new Object[]{s, null};
        boolean resident = as != null && as.toLowerCase(Locale.ROOT).startsWith("resid");
        if (!resident) {
            if (s.guestsOrEmpty().contains(who.id) || s.residentsOrEmpty().contains(who.id)) return new Object[]{s, null};
            List<Long> guests = new ArrayList<>(s.guestsOrEmpty());
            guests.add(who.id);
            return new Object[]{new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                    s.residentRoles(), s.residents(), guests, s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases()), StoryCast.display(who) + " is his guest at " + s.name()};
        }
        if (s.residentsOrEmpty().contains(who.id)) return new Object[]{s, null};
        if ("dweller".equals(s.holding()) && !ownerAgreed) {
            return new Object[]{s, "refused: " + StoryCast.display(who) + " can't live at " + s.name() + " without "
                    + (s.owner() == null ? "the owner" : s.owner()) + " agreeing"};
        }
        if ("guest".equals(s.holding())) return new Object[]{s, "refused: it isn't his place to offer"};
        int used = s.residentsOrEmpty().size();
        int rooms = s.rooms() == null ? 1 : s.rooms();
        if (!"dweller".equals(s.holding()) && used >= rooms) {
            return new Object[]{s, "refused: " + s.name() + " has no free room (" + used + "/" + rooms + ")"};
        }
        List<Long> residents = new ArrayList<>(s.residentsOrEmpty());
        residents.add(who.id);
        List<Long> guests = new ArrayList<>(s.guestsOrEmpty());
        guests.remove(who.id);
        return new Object[]{new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), residents, guests, s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases()), StoryCast.display(who) + " moved in at " + s.name()};
    }

    /** The rules of his place, for the narrator before a reply. */
    static String rulesLine(CultState c) {
        Space s = c.space();
        if (s == null) return null;
        int used = s.residentsOrEmpty().size();
        String who = switch (s.holding() == null ? "owner" : s.holding()) {
            case "dweller" -> "he lives there in " + (s.owner() == null ? "someone else's" : s.owner() + "'s") + " home: he may have guests, "
                    + "but nobody can move in unless " + (s.owner() == null ? "the owner" : s.owner()) + " agrees";
            case "tenant" -> "he rents it: guests, and people may move in while a room is free (" + used + "/" + (s.rooms() == null ? 1 : s.rooms()) + " used)";
            default -> "it is his own: guests, and people may move in while a room is free (" + used + "/" + (s.rooms() == null ? 1 : s.rooms()) + " used)";
        };
        String visiting = c.visiting() != null && c.visiting().insideNow() ? " He is a guest at " + c.visiting().name()
                + " now; it isn't his to offer." : "";
        return "His home: " + s.name() + " (" + who + ")." + visiting + " Anyone asked to live there answers by how they feel about him.";
    }

    static Space withFacilities(Space s, Map<String, Integer> f) {
        return new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), Map.copyOf(f), s.rooms(), s.residentRoles(),
                s.residents(), s.guests(), s.inside(), s.visit(), s.enteredDay(), s.claimed(), s.aliases());
    }

    private static Sheet withCrafts(Sheet s, Map<String, Integer> crafts) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(), s.lasting(),
                s.money(), Map.copyOf(crafts), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    private static String capital(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** The recipes he holds, for the craft screen. */
    static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.RecipeView> recipeViews(Sheet h, Space s, double age) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.RecipeView> out = new ArrayList<>();
        for (CultivationCraft.Recipe r : CultivationCraft.known(h)) {
            int mine = CultivationCraft.level(h, r.craft());
            int chance = Math.max(5, CultivationCraft.chance(h, r, s) - (age < 10 ? 10 : 0));
            String why = mine < r.level() ? "needs " + r.craft() + " level " + r.level()
                    : r.kind().startsWith("facility") && !mayBuild(s) ? "only where he owns or rents the place"
                    : CultivationCraft.takeMaterials(h.itemsOrEmpty(), r) == null ? "not enough materials" : null;
            out.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.RecipeView(r.name(), r.craft(),
                    CultivationRules.gradeName(r.step()), r.level(), mine, chance, r.hours(), CultivationCraft.needsText(r, h.itemsOrEmpty()),
                    why == null, why));
        }
        return out;
    }

    /** The facilities he could build next here. */
    static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.BuildView> buildViews(Sheet h, Space s) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.BuildView> out = new ArrayList<>();
        for (String f : CultivationCraft.BUILT) {
            long[] cost = CultivationCraft.buildCost(s, f);
            if (cost == null) continue;
            boolean afford = CultivationCraft.pay(h.moneyOrZero(), cost[0]) != null;
            String why = !mayBuild(s) ? "not his place to build in" : !afford ? "not enough money" : null;
            out.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.BuildView(f, (int) cost[2], cost[0] + " low-grade stones",
                    (int) cost[1], why == null, why));
        }
        return out;
    }

    private static Done refused(CultState c, int day, int minute, String why) {
        return new Done(null, day, minute, List.of(), why);
    }

    /** Hours on the clock for a number of busy hours, with the sleep between days when they run past the day's cap. */
    static double wallHours(double busy, double cap) {
        if (cap >= 24 || busy <= cap) return busy;
        int fullDays = (int) Math.floor(busy / cap);
        double rest = busy - fullDays * cap;
        if (rest < 1e-9) return (fullDays - 1) * 24.0 + cap;
        return fullDays * 24.0 + rest;
    }

    /** A dated chapter or opening whose day falls inside the action, as a warning line. */
    static String passes(Chapters chapters, int fromDay, int toDay) {
        if (chapters == null || toDay <= fromDay) return null;
        if (chapters.active() != null && chapters.active().date() != null) {
            Integer d = StoryServiceImpl.dayNumber(chapters.active().date());
            if (d != null && d > fromDay && d <= toDay) return "⚠ This would pass " + chapters.active().title() + " (" + chapters.active().date() + ").";
        }
        for (Opening o : chapters.openingsOrEmpty()) {
            if (o.date() == null || !o.toldNow()) continue;
            Integer d = StoryServiceImpl.dayNumber(o.date());
            if (d != null && d > fromDay && d <= toDay) return "⚠ This would pass " + o.title() + " (" + o.date() + ").";
        }
        return null;
    }

    /** Dated things he knows of in the next 60 days, for the screen. */
    static List<String> upcoming(Chapters chapters, Integer today) {
        List<String> out = new ArrayList<>();
        if (chapters == null || today == null) return out;
        if (chapters.active() != null && chapters.active().date() != null) {
            Integer d = StoryServiceImpl.dayNumber(chapters.active().date());
            if (d != null && d >= today) out.add(chapters.active().title() + ": " + chapters.active().date() + " (" + (d - today) + " days)");
        }
        for (Opening o : chapters.openingsOrEmpty()) {
            if (o.date() == null || !o.toldNow()) continue;
            Integer d = StoryServiceImpl.dayNumber(o.date());
            if (d != null && d >= today && d - today <= 60) out.add(o.title() + ": " + o.date() + " (" + (d - today) + " days)");
        }
        return out;
    }

    // ----- Going in and out -----

    static CultState entered(CultState c, Integer today) {
        return entered(c, today, List.of());
    }

    /** Home, with the people who came with him as guests. */
    static CultState entered(CultState c, Integer today, List<Long> with) {
        Space s = c.space();
        if (s == null) return c;
        List<Long> guests = new ArrayList<>(s.guestsOrEmpty());
        for (Long id : with) if (id != null && !guests.contains(id) && !s.residentsOrEmpty().contains(id)) guests.add(id);
        return c.withVisiting(null).withSpace(new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), guests, true, List.of(), today, s.claimed(), s.aliases()));
    }

    /**
     * The story left him at his home's door, lately (the player's wish, 30 Nov: /home narrates the way back, and he goes in
     * by a click when he has read it). His home: the host is its owner or someone living there, or the place is its name.
     */
    static boolean atHome(CultState c, Integer today) {
        Space s = c.space();
        var at = c.at();
        if (s == null || s.insideNow() || at == null || c.visiting() != null && c.visiting().insideNow()) return false;
        if (today != null && at.day() != null && today - at.day() > 1) return false;
        if (at.hostCardId() != null && (at.hostCardId().equals(s.ownerCardId()) || s.residentsOrEmpty().contains(at.hostCardId()))) return true;
        // The owner by name, when his home keeps no card for him (the 1 Dec QA: host Lin Hu, owner "Lin Hu (father, …)")
        String host = norm(at.host()), owner = norm(s.owner());
        if (host.length() >= 3 && !owner.isEmpty() && (owner.equals(host) || owner.startsWith(host + " "))) return true;
        String place = norm(at.place()), name = norm(s.name());
        if (!place.isEmpty() && !name.isEmpty() && (place.contains(name) || name.contains(place))) return true;
        // Word by word: "Lin family farmhouse" is "the Lin farmhouse" (the 1 Dec QA: /home stopped short of the door)
        if (sameWords(place, name)) return true;
        if (namedAs(s, at.place())) return true;
        // His own place: no host, or he is it
        return at.host() == null && !place.isEmpty() && "owner".equals(s.holding()) && place.equals(name);
    }

    /** The place goes by this name: its own, word by word, or one the story has called it by before. */
    static boolean namedAs(Space s, String placeName) {
        String place = norm(placeName);
        if (s == null || place.isEmpty()) return false;
        for (String n : java.util.stream.Stream.concat(java.util.stream.Stream.of(s.name()), s.aliasesOrEmpty().stream()).toList()) {
            String name = norm(n);
            if (name.isEmpty()) continue;
            if (place.equals(name) || place.contains(name) || name.contains(place) || sameWords(place, name)) return true;
        }
        return false;
    }

    /**
     * The story put him at his home under another name, known only by its people (the 1 Dec QA: "Lin Family Hut", host his
     * father): that name is kept for it, so next time the name alone is enough.
     */
    static CultState learnedName(CultState c, List<StoryCast.Card> cards, Integer today) {
        if (c == null || c.space() == null || c.at() == null || c.at().place() == null || c.at().place().isBlank()) return c;
        if (namedAs(c.space(), c.at().place())) return c;
        Space bound = withCards(c.space(), cards);
        if (!atHome(c.withSpace(bound), today)) return c;
        return c.withSpace(c.space().withAlias(c.at().place()));
    }

    /** Someone of his household (owner, resident or family): never a host he visits as a guest. */
    static boolean household(Space home, List<StoryCast.Card> cards, Long cardId) {
        if (home == null || cardId == null) return false;
        Space s = withCards(home, cards);
        if (cardId.equals(s.ownerCardId()) || s.residentsOrEmpty().contains(cardId)) return true;
        if (cards != null) for (StoryCast.Card k : cards) if (cardId.equals(k.id) && Boolean.TRUE.equals(k.family)) return true;
        return false;
    }

    /** Every word of the shorter name (two words at least) is in the longer one. */
    static boolean sameWords(String a, String b) {
        if (a.isEmpty() || b.isEmpty()) return false;
        List<String> x = List.of(a.split(" ")), y = List.of(b.split(" "));
        List<String> shorter = x.size() <= y.size() ? x : y, longer = x.size() <= y.size() ? y : x;
        return shorter.size() >= 2 && longer.containsAll(shorter);
    }

    private static String norm(String t) {
        return t == null ? "" : t.toLowerCase(Locale.ROOT).replaceAll("\\b(the|a|an|his|of)\\b", " ").replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\s+", " ").trim();
    }

    /** At his home's door, now. */
    static CultState atDoor(CultState c, Integer today) {
        Space s = c.space();
        if (s == null) return c;
        return c.withAt(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where(s.name(), s.owner(), s.ownerCardId(), today));
    }

    static CultState left(CultState c) {
        // Out of a friend's place: the visit ends
        if (c.visiting() != null && c.visiting().insideNow()) return c.withVisiting(null);
        Space s = c.space();
        if (s == null) return c;
        return c.withSpace(new Space(s.name(), s.kind(), s.owner(), s.ownerCardId(), s.holding(), s.tier(), s.facilities(), s.rooms(),
                s.residentRoles(), s.residents(), List.of(), false, List.of(), null, s.claimed(), s.aliases()));
    }

    /** /leave: what the narrator is told of his time inside and how he comes out. */
    static String leaveNote(CultState c, String hero, String with, Integer today, List<StoryCast.Card> cards) {
        Space s = c.here() != null ? c.here() : c.space();
        StringBuilder n = new StringBuilder("Don't replay his time inside: it is done and counted. " + hero + " comes out of " + s.name());
        double age = Cultivation.ageYears(c.hero(), today, c);
        if (age < 3) {
            // The 30 Nov playtest: a newborn walked out alone. Under 3 he is carried, by someone of the house
            List<String> carriers = new ArrayList<>();
            for (Long id : s.residentsOrEmpty()) {
                StoryCast.Card k = cardOf(cards, id);
                if (k != null) carriers.add(StoryCast.display(k));
            }
            n.append(": he can't walk out on his own (").append(Cultivation.ageText(age)).append(" old), so ")
                    .append(carriers.isEmpty() ? "someone of the household" : "one of " + String.join(", ", carriers))
                    .append(" carries him").append(with == null || with.isBlank() ? "" : ", with " + with).append(". ");
        } else {
            n.append(with == null || with.isBlank() ? ", alone" : ", with " + with).append(". ");
        }
        List<String> visit = s.visitOrEmpty();
        if (!visit.isEmpty()) n.append("While inside he: ").append(String.join("; ", visit)).append(". ");
        int days = s.enteredDay() == null || today == null ? 0 : today - s.enteredDay();
        if (days >= 7) {
            n.append("He was inside ").append(days).append(" days: open with a short passage of what changed meanwhile, as the world would ")
                    .append("have moved (his family and the people he knows, news of the place), then the moment he steps out. ");
        } else {
            n.append("Open as he steps out. ");
        }
        Integer since = s.enteredDay();
        List<String> reached = c.inboxOrEmpty().stream().filter(i -> since == null || i.day() != null && i.day() >= since)
                .filter(i -> !i.openNow()).map(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem::text).toList();
        if (!reached.isEmpty()) n.append("What reached him while inside: ").append(String.join(" ", reached)).append(" ");
        String overstay = guestRefusal(s, today);
        if (overstay != null) n.append(overstay).append(" ");
        n.append("Then stop where he would act next.");
        return n.toString();
    }

    /** /home: the way home, played only when he isn't there already. */
    static String homeNote(CultState c, String hero, Integer today) {
        Space s = c.space();
        double age = Cultivation.ageYears(c.hero(), today, c);
        // The player's wish (30 Nov): the reply ends at the door; he goes in by a click when he has read it
        return hero + " goes home to " + s.name() + (age < 3 ? ", carried by whoever has him (he can't walk there himself)" : "")
                + ". If he isn't there already, play the way back (time passes as the journey "
                + "takes, the world goes on around him); end the reply as he reaches its door, before he goes in: "
                + "don't play the people inside or his welcome, they come after. If something on the way stops him, play that instead.";
    }

    /** "His family: Lin Haoran is his father; Wei Ruo is his mother (keep to this)." for the narrator, or null. */
    static String familyLine(CultState c, List<StoryCast.Card> cards) {
        if (c == null || c.space() == null || cards == null) return null;
        Map<Long, String> kin = familyRoles(withCards(c.space(), cards), cards);
        List<String> parts = new ArrayList<>();
        for (var e : kin.entrySet()) {
            StoryCast.Card k = cardOf(cards, e.getKey());
            if (k != null) parts.add(StoryCast.display(k) + " is " + e.getValue());
        }
        return parts.isEmpty() ? null : "His family, as the game keeps it: " + String.join("; ", parts) + " (keep to this).";
    }

    private static String kinRole(Map<Long, String> kin, StoryCast.Card c) {
        String k = kin.get(c.id);
        if (k == null) return c.role;
        return k + (c.role == null || c.role.isBlank() ? "" : " · " + c.role);
    }

    // ----- The screen -----

    static SpaceView view(CultState c, List<StoryCast.Card> cards, Integer today, Chapters chapters, String warning) {
        return view(0L, c, cards, today, chapters, warning);
    }

    static SpaceView view(long storyId, CultState c, List<StoryCast.Card> cards, Integer today, Chapters chapters, String warning) {
        Space s = c.here() != null ? c.here() : c.space();
        if (s == null) return null;
        Space k = withCards(s, cards);
        Sheet h = c.hero();
        double age = Cultivation.ageYears(h, today, c);
        Map<Long, String> kin = familyRoles(k, cards);
        List<SpacePerson> people = new ArrayList<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        // Those of the household who are out are listed apart: not here to talk to, take along or defend (the player, 1 Dec)
        List<SpacePerson> away = new ArrayList<>();
        if (k.ownerCardId() != null && k.residentsOrEmpty().contains(k.ownerCardId())) {
            StoryCast.Card o = cardOf(cards, k.ownerCardId());
            if (o != null) {
                Away a = away(storyId, o, today, c.minuteNow(), age);
                if (a == null) people.add(new SpacePerson(o.id, StoryCast.display(o), kinRole(kin, o), "owner", doing(c.minuteNow())));
                else away.add(new SpacePerson(o.id, StoryCast.display(o), kinRole(kin, o), "owner", a.why() + ", " + a.back()));
                seen.add(o.id);
            }
        }
        for (Long id : k.residentsOrEmpty()) {
            if (!seen.add(id)) continue;
            StoryCast.Card r = cardOf(cards, id);
            if (r == null) continue;
            Away a = away(storyId, r, today, c.minuteNow(), age);
            if (a == null) people.add(new SpacePerson(r.id, StoryCast.display(r), kinRole(kin, r), "resident", doing(c.minuteNow())));
            else away.add(new SpacePerson(r.id, StoryCast.display(r), kinRole(kin, r), "resident", a.why() + ", " + a.back()));
        }
        for (Long id : k.guestsOrEmpty()) {
            if (!seen.add(id)) continue;
            StoryCast.Card g = cardOf(cards, id);
            if (g != null) people.add(new SpacePerson(g.id, StoryCast.display(g), g.role, "guest", null));
        }
        List<String> can = new ArrayList<>(actions(age));
        if ("guest".equals(k.holding())) can.remove("build");
        List<String> blocked = new ArrayList<>();
        if (h.woundNow() > 45) blocked.add("Too badly hurt to meditate, study or practise: rest first");
        String guestNo = guestRefusal(k, today);
        if (guestNo != null) blocked.add(guestNo);
        if (age < 3) blocked.add("A baby's body: only meditating and resting (practice from 3, study and crafts from 6)");
        else if (age < 6) blocked.add("A child's body: study and crafts come at 6");
        return new SpaceView(k.name(), "guest".equals(k.holding()) ? "a guest's stay" : k.kind(), ownerText(k, cards), k.holding(), tier(k), round(cultivationFactor(k), 2), craftBonus(k),
                healingFactor(k), k.facilitiesOrEmpty(), k.rooms() == null ? 1 : k.rooms(), k.insideNow(), people, can, blocked,
                upcoming(chapters, today), k.visitOrEmpty(), warning, recipeViews(h, k, age), buildViews(h, k), craftLevels(h),
                tail(c.inboxOrEmpty(), 15), Map.of("visitors", c.interrupts("visitors"), "deaths", c.interrupts("deaths")),
                c.inboxOrEmpty().stream().filter(i -> i.openNow() && ("door".equals(i.kind()) || "raid".equals(i.kind()))).reduce((x, y) -> y).orElse(null), age < 3, away);
    }

    private static Map<String, String> craftLevels(Sheet h) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String craft : List.of(CultivationCraft.ALCHEMY, CultivationCraft.FORGING, CultivationCraft.TALISMANS, CultivationCraft.FORMATIONS)) {
            int l = CultivationCraft.level(h, craft);
            out.put(craft, "level " + l + (l < 9 ? " (" + CultivationCraft.xp(h, craft) + "/" + CultivationCraft.xpToLeave(l) + " xp)" : ""));
        }
        return out;
    }

    private static String ownerText(Space s, List<StoryCast.Card> cards) {
        if (s.owner() == null) return "his own";
        StoryCast.Card o = s.ownerCardId() == null ? null : cardOf(cards, s.ownerCardId());
        return o == null ? s.owner() : StoryCast.display(o) + (o.role == null ? "" : " (" + o.role + ")");
    }

    private static StoryCast.Card cardOf(List<StoryCast.Card> cards, Long id) {
        for (StoryCast.Card c : cards) if (id != null && id.equals(c.id)) return c;
        return null;
    }

    // ----- Residents' routines (the player, 1 Dec: does the family never leave the house?) -----

    /**
     * A resident's routine from their role: out working (fields, hunting, quarries), at home working (crafts), sect (home
     * every few days), trading (out by day, often on the road), or home (children, elders, anyone else).
     */
    static String routine(StoryCast.Card r) {
        if (r == null) return "home";
        Integer age = null;
        if (r.age != null) {
            var m = java.util.regex.Pattern.compile("(\\d+)").matcher(r.age);
            if (m.find()) age = Integer.parseInt(m.group(1));
        }
        if (age != null && age < 12) return "home";
        String role = r.role == null ? "" : r.role.toLowerCase(Locale.ROOT);
        if (role.matches(".*\\b(disciple|guard|soldier|patrol|constable|sect)\\b.*")) return "sect";
        if (role.matches(".*\\b(merchant|trader|peddler|caravan)\\b.*")) return "trading";
        if (role.matches(".*\\b(weaver|potter|smith|blacksmith|tailor|cook|scribe|carpenter|healer|herbalist|alchemist|seamstress|embroider\\w*)\\b.*")) return "workshop";
        if (role.matches(".*\\b(farmer|hunter|fisher\\w*|woodcutter|herder|shepherd|quarry|miner|labou?rer|worker|porter|boatman|stonemason|mason|salt)\\b.*")) return "field";
        return "home";
    }

    /** Away now: why, and when back. */
    record Away(String why, String back) {
    }

    /** A trip under way on this day: its first day and its length, or null. Seeded: a rewind sees the same trips. */
    static int[] trip(long storyId, long cardId, int day, String routine) {
        double perDay = switch (routine) {
            case "trading" -> 0.03;
            case "field", "workshop" -> 0.005;
            case "home" -> 0.003;
            default -> 0;
        };
        if (perDay <= 0) return null;
        for (int d = day - 6; d <= day; d++) {
            java.util.Random r = CultivationRules.seeded(storyId * 31L + cardId * 1009L + d * 7L);
            if (r.nextDouble() >= perDay) continue;
            int len = 2 + r.nextInt(5);
            if (d + len > day) return new int[]{d, len};
        }
        return null;
    }

    /** Where a resident is at this hour: null at home, else why and when back. Children and the bedridden stay home. */
    static Away away(long storyId, StoryCast.Card r, Integer today, int minute) {
        return away(storyId, r, today, minute, 99);
    }

    /** heroAge: while he is under six his mother stays home with him (no work hours, no trips). */
    static Away away(long storyId, StoryCast.Card r, Integer today, int minute, double heroAge) {
        if (r == null || r.id == null || today == null) return null;
        if (caresForHim(r, heroAge)) return null;
        String routine = routine(r);
        int[] t = trip(storyId, r.id, today, routine);
        if (t != null) {
            String why = routine.equals("trading") ? "trading in the nearest town" : routine.equals("field") ? "at the town market" : "visiting relatives";
            return new Away(why, "back " + StoryServiceImpl.dateOfDay(t[0] + t[1]));
        }
        int h = Math.floorMod(minute, Cultivation.DAY_MINUTES) / 60;
        return switch (routine) {
            case "field" -> h >= 6 && h < 18 ? new Away("out at work", "back about 18:00") : null;
            case "trading" -> h >= 8 && h < 18 ? new Away("out trading", "back about 18:00") : null;
            case "sect" -> CultivationRules.seeded(storyId * 37L + r.id * 13L + today).nextInt(5) == 0 ? null
                    : new Away("at the sect", "home every few days");
            default -> null;
        };
    }

    /** His mother, while he is a small child: she keeps to the home (a sect-born baby's parents are both disciples). */
    static boolean caresForHim(StoryCast.Card r, double heroAge) {
        return heroAge < 6 && r.role != null && r.role.toLowerCase(Locale.ROOT).matches(".*\\b(his )?mother\\b.*");
    }

    /** Trips that began between two days, as quiet inbox lines (the player, 1 Dec). */
    static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> tripsBegun(long storyId, Space home, List<StoryCast.Card> cards,
                                                                                                    int fromDay, int toDay) {
        return tripsBegun(storyId, home, cards, fromDay, toDay, 99);
    }

    static List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> tripsBegun(long storyId, Space home, List<StoryCast.Card> cards,
                                                                                                    int fromDay, int toDay, double heroAge) {
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem> out = new ArrayList<>();
        if (home == null || cards == null) return out;
        for (Long id : home.residentsOrEmpty()) {
            StoryCast.Card r = cardOf(cards, id);
            if (r == null || StoryCast.DEAD.equals(r.status) || caresForHim(r, heroAge)) continue;
            String routine = routine(r);
            for (int d = fromDay + 1; d <= Math.min(toDay, fromDay + 365); d++) {
                int[] t = trip(storyId, id, d, routine);
                if (t == null || t[0] != d) continue;
                Away a = away(storyId, r, d, 12 * 60);
                out.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.InboxItem(d, "trip", StoryCast.display(r) + " left, "
                        + (a == null ? "away" : a.why()) + " (" + (a == null ? "" : a.back()) + ")", id, false));
            }
        }
        return out;
    }

    /** The narrator's line of who of his household is away now, or null. */
    static String awayLine(long storyId, CultState c, List<StoryCast.Card> cards, Integer today) {
        Space s = c.here() != null ? c.here() : c.space();
        if (s == null || cards == null) return null;
        Space k = withCards(s, cards);
        List<String> out = new ArrayList<>();
        for (Long id : k.residentsOrEmpty()) {
            StoryCast.Card r = cardOf(cards, id);
            Away a = away(storyId, r, today, c.minuteNow(), Cultivation.ageYears(c.hero(), today, c));
            if (r != null && a != null) out.add(StoryCast.display(r) + " (" + a.why() + ", " + a.back() + ")");
        }
        return out.isEmpty() ? null : "Away from " + k.name() + " now, not there in person: " + String.join("; ", out) + ".";
    }

    /** A household's day by the clock, as a line on their card. */
    static String doing(int minute) {
        int h = minute / 60;
        if (h < 6) return "asleep";
        if (h < 8) return "up early, at the morning's chores";
        if (h < 12) return "at work";
        if (h < 14) return "at the midday meal";
        if (h < 18) return "at work";
        if (h < 20) return "at the evening meal";
        if (h < 22) return "resting at home";
        return "asleep";
    }

    /** "17,280 h over 1,080 days": the busy hours and the time on the clock they took. */
    static String spanText(double busy, double wall) {
        if (wall < 24) return round(busy, 2) + " h";
        long days = Math.round(wall / 24);
        return String.format(Locale.ROOT, "%,.0f h over %,d day%s", busy, days, days == 1 ? "" : "s");
    }

    private static String conditionNames(CultState c, Integer today) {
        List<String> n = new ArrayList<>();
        for (var k : c.fxOrEmpty().conditionsOrEmpty()) if (k.untilDay() == null || today == null || today <= k.untilDay()) n.add(k.name());
        return n.isEmpty() ? "something he carries" : String.join(", ", n);
    }

    static String hoursText(double h) {
        if (h < 24) return round(h, 2) + " h";
        double days = h / 24;
        return round(h, 1) + " h (" + round(days, 1) + " days)";
    }

    private static <T> List<T> tail(List<T> list, int n) {
        return list.size() <= n ? list : new ArrayList<>(list.subList(list.size() - n, list.size()));
    }

    private static double round(double v, int places) {
        double f = Math.pow(10, places);
        return Math.round(v * f) / f;
    }

    private static String str(Object o) {
        if (o == null) return null;
        String s = o.toString().trim();
        return s.isEmpty() ? null : s;
    }
}
