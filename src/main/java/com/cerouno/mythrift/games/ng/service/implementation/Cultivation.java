package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Coins;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultUpdate;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fight;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Gear;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.HeroView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Hours;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Item;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Learned;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.PersonSeen;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.PersonView;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Thing;
import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.service.implementation.CultivationRules.Band;
import com.cerouno.mythrift.games.ng.service.implementation.CultivationRules.Outcome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cultivation Life's stats layer inside the novel (phase 1 of docs/games/cultivation/01-design.md): the hero's and the
 * people's sheets, kept by the code. Before a reply the narrator is told the real numbers and the fight results already
 * rolled; after it the memory step reports what happened and the code applies it.
 */
final class Cultivation {

    private static final Logger log = LoggerFactory.getLogger(Cultivation.class);
    static final int DAY_MINUTES = 24 * 60;
    private static final int LOG_KEPT = 40;
    private static final int NEWS_KEPT = 10;

    private Cultivation() {
    }

    // ----- The game's start -----

    /**
     * The hero's sheet from the story's "cultivation.start" (and the picked choice's own "cultivation" over it): realm,
     * stage, ageYears, root, physique, method and methodGrade, arts, weapon, armour, accessories, items, money.
     */
    @SuppressWarnings("unchecked")
    static CultState start(Map<String, Object> spec, Map<String, Object> override, String heroName) {
        Map<String, Object> s = new LinkedHashMap<>();
        if (spec != null && spec.get("start") instanceof Map<?, ?> st) s.putAll((Map<String, Object>) st);
        if (override != null) s.putAll(override);
        int realm = intOf(s.get("realm"), 0);
        int stage = intOf(s.get("stage"), realm == 0 ? 0 : 1);
        double ageYears = numOf(s.get("ageYears"), 16);
        String method = str(s.get("method"));
        Integer methodStep = method == null ? null : CultivationRules.parseGrade(str(s.get("methodGrade")));
        if (method != null && methodStep == null) methodStep = 0;
        List<Art> arts = new ArrayList<>();
        if (s.get("arts") instanceof List<?> list) {
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> a)) continue;
                Map<String, Object> m = (Map<String, Object>) a;
                String name = str(m.get("name"));
                if (name == null) continue;
                Integer step = CultivationRules.parseGrade(str(m.get("grade")));
                arts.add(new Art(name, typeOf(str(m.get("type"))), str(m.get("element")), step == null ? 0 : step,
                        intOf(m.get("mastery"), 1), 0.0, 0.0, Boolean.TRUE.equals(m.get("gift"))));
            }
        }
        List<Item> items = new ArrayList<>();
        if (s.get("items") instanceof List<?> list) {
            for (Object o : list) {
                if (!(o instanceof Map<?, ?> it)) continue;
                Map<String, Object> m = (Map<String, Object>) it;
                String name = str(m.get("name"));
                if (name == null) continue;
                Integer step = CultivationRules.parseGrade(str(m.get("grade")));
                items.add(new Item(name, kindOf(str(m.get("kind")), name), step == null ? 0 : step, str(m.get("quality")), intOf(m.get("count"), 1)));
            }
        }
        Money money = Money.ZERO;
        if (s.get("money") instanceof Map<?, ?> mm) {
            Map<String, Object> m = (Map<String, Object>) mm;
            money = new Money(longOf(m.get("copper")), longOf(m.get("silver")), longOf(m.get("gold")), longOf(m.get("low")),
                    longOf(m.get("mid")), longOf(m.get("high")), longOf(m.get("top")));
        }
        String rootSpec = str(s.get("root"));
        boolean rolled = rootSpec == null || "random".equalsIgnoreCase(rootSpec) || "pick".equalsIgnoreCase(rootSpec);
        Random dice = new Random();
        String root = rolled ? randomRoot(dice) : rootOf(rootSpec);
        // Random may also roll a physique (§16): one game in ten; he is a man, and the Chaos Body is one in a hundred
        String physique = str(s.get("physique"));
        if (physique == null && rolled && dice.nextInt(10) == 0) {
            List<String> bodies = new ArrayList<>(CultivationEffects.PHYSIQUES);
            bodies.remove("Nine Yin Body");
            bodies.remove("Chaos Body");
            bodies.removeAll(CultivationEffects.NO_EFFECT_PHYSIQUES);
            physique = dice.nextInt(10) == 0 ? "Chaos Body" : bodies.get(dice.nextInt(bodies.size()));
        }
        Sheet hero = new Sheet(null, heroName, realm, stage, numOf(s.get("progress"), 0), root,
                physique, method, methodStep, "demonic".equalsIgnoreCase(str(s.get("path"))) ? "demonic" : "righteous",
                0, null, arts, gearOf(s.get("weapon"), "weapon"), gearOf(s.get("armour"), "armour"), accessoriesOf(s.get("accessories")),
                items, 0.0, List.of(), money, Map.of(), 0, null, false, null);
        int minute = clockMinutes(str(s.get("clock")));
        // An untested root (the orphan story, 1 Dec): he doesn't know it until a test in the story shows it
        Map<String, Boolean> settings = Boolean.TRUE.equals(s.get("rootHidden")) ? Map.of(ROOT_HIDDEN, true) : null;
        return new CultState(hero, List.of(), minute < 0 ? 8 * 60 : minute, (int) Math.round(ageYears * 360), null, List.of(), List.of(), null, spaceOf(s.get("space")), null, null, settings, null, null);
    }

    private static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space spaceOf(Object o) {
        return CultivationSpace.fromSpec(o);
    }

    /**
     * A root rolled for a game whose root isn't picked (story #1 until its root picker, phase 4): trash 25%, average 40%, a
     * single-element genius 25% (5% each), a heaven-grade variant 10%.
     */
    static String randomRoot(Random r) {
        int x = r.nextInt(100);
        if (x < 25) return "trash";
        if (x < 65) return "average";
        String[] elements = {"metal", "wood", "water", "fire", "earth"};
        if (x < 90) return "genius:" + elements[(x - 65) / 5];
        String[] variants = {"thunder", "ice", "wind", "space", "time", "darkness", "light"};
        return "variant:" + variants[r.nextInt(variants.length)];
    }

    @SuppressWarnings("unchecked")
    private static Gear gearOf(Object o, String slot) {
        if (!(o instanceof Map<?, ?> g)) return null;
        Map<String, Object> m = (Map<String, Object>) g;
        String name = str(m.get("name"));
        if (name == null) return null;
        Integer step = CultivationRules.parseGrade(str(m.get("grade")));
        return new Gear(name, slot, step == null ? 0 : step, str(m.get("effect")));
    }

    private static List<Gear> accessoriesOf(Object o) {
        List<Gear> out = new ArrayList<>();
        if (o instanceof List<?> list) for (Object a : list) {
            Gear g = gearOf(a, "accessory");
            if (g != null && out.size() < 2) out.add(g);
        }
        return out;
    }

    // ----- Age and the clock -----

    /** The birth day is set the first time the date is known, from the age the game began at. */
    static CultState dated(CultState c, Integer today) {
        if (c.hero().bornDay() != null || today == null) return c;
        int born = today - (c.startAgeDays() == null ? 16 * 360 : c.startAgeDays());
        return withHero(c, withBorn(c.hero(), born));
    }

    static double ageYears(Sheet s, Integer today, CultState c) {
        if (s.bornDay() != null && today != null) return Math.max(0, (today - s.bornDay()) / 360.0);
        if (c != null && c.startAgeDays() != null) return c.startAgeDays() / 360.0;
        return 30;
    }

    private static final Pattern CLOCK = Pattern.compile("(\\d{1,2})\\s*[:.h]\\s*(\\d{2})");

    /** Minutes into the day from "14:30", or -1. */
    static int clockMinutes(String clock) {
        if (clock == null) return -1;
        Matcher m = CLOCK.matcher(clock);
        if (!m.find()) return -1;
        int h = Integer.parseInt(m.group(1)), min = Integer.parseInt(m.group(2));
        if (h > 23 || min > 59) return -1;
        return h * 60 + min;
    }

    static String clockText(int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", minute / 60, minute % 60);
    }

    /** Hours between two moments; a clock that went back on the same day counts as no time. */
    static double elapsedHours(Integer dayBefore, int minuteBefore, Integer dayAfter, int minuteAfter) {
        int days = dayBefore == null || dayAfter == null ? 0 : Math.max(0, dayAfter - dayBefore);
        int minutes = days * DAY_MINUTES + minuteAfter - minuteBefore;
        return Math.max(0, minutes / 60.0);
    }

    // ----- The people's sheets -----

    /**
     * Every carded person whose card names a realm gets a sheet; a card whose realm the story changed moves the sheet to it.
     * A new sheet is an ordinary cultivator of that realm: a method, an attack art at Medium and a weapon at its norm.
     */
    static CultState withPeople(CultState c, List<StoryCast.Card> cards, Integer today) {
        List<Sheet> people = new ArrayList<>(c.peopleOrEmpty());
        boolean changed = false;
        for (StoryCast.Card card : cards) {
            if (card.id == null) continue;
            int[] rs = CultivationRules.parseRealm(card.level);
            Sheet had = sheetOf(people, card.id);
            // A dead card's sheet is dead too: no aging, no news of their death, no fight (the 1 Dec QA)
            if (StoryCast.DEAD.equals(card.status)) {
                if (had != null && !Boolean.TRUE.equals(had.dead())) {
                    people.set(people.indexOf(had), withDead(had));
                    changed = true;
                }
                continue;
            }
            if (had == null) {
                if (rs == null) continue;
                people.add(typical(card, rs[0], rs[1], today, ageYears(c.hero(), today, c)));
                changed = true;
            } else if (rs != null && (rs[0] != had.realmNow() || rs[0] >= 1 && rs[1] != had.stageNow())
                    && !CultivationRules.realmName(had.realmNow(), had.stageNow()).equalsIgnoreCase(nonNull(card.level).trim())) {
                // The story (the memory step) wrote a new realm for them: the story wins
                people.set(people.indexOf(had), withRealm(had, rs[0], rs[1], 0));
                changed = true;
            }
        }
        return changed ? new CultState(c.hero(), people, c.minute(), c.startAgeDays(), c.grownDay(), c.log(), c.news(), c.fight(), c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost()) : c;
    }

    static Sheet typical(StoryCast.Card card, int realm, int stage, Integer today) {
        return typical(card, realm, stage, today, 16);
    }

    static Sheet typical(StoryCast.Card card, int realm, int stage, Integer today, double heroAge) {
        int n = CultivationRules.normStep(realm, stage);
        // Everyone ages: a card with no number gets one from words, their role or their realm (the 30 Nov QA)
        Integer age = CultivationEffects.ageFor(card, realm, heroAge);
        Integer born = age == null || today == null ? null : today - age * 360;
        List<Art> arts = realm == 0 ? List.of() : List.of(new Art("their art", "attack", null, n, 2, 0.0, 0.0, false));
        Gear weapon = realm == 0 ? null : new Gear("their weapon", "weapon", n, null);
        // Money by realm: a few low stones in Qi Condensation, ten times more each realm
        long low = realm <= 0 ? 0 : (long) (5 * Math.pow(10, realm - 1));
        return new Sheet(card.id, StoryCast.display(card), realm, stage, 0.0, "average", null, realm == 0 ? null : "their method",
                realm == 0 ? null : n, "righteous", 0, born, arts, weapon, null, List.of(), List.of(), 0.0, List.of(),
                new Money(realm == 0 ? 50 : 0, realm == 0 ? 2 : 0, 0, low, 0, 0, 0), Map.of(), 0, null, false, null);
    }

    static Sheet sheetOf(List<Sheet> people, Long cardId) {
        for (Sheet s : people) if (cardId != null && cardId.equals(s.cardId())) return s;
        return null;
    }

    /**
     * People cultivate while time passes: 8 hours a day at their own rate; a realm's last stage tries its gate every two
     * years at the base chance; they age, and one past their lifespan dies of old age (as news for the narrator).
     */
    static CultState growPeople(long storyId, CultState c, List<StoryCast.Card> cards, Integer today) {
        if (today == null) return c;
        int from = c.grownDay() == null ? today : c.grownDay();
        if (today <= from) return c.grownDay() == null ? new CultState(c.hero(), c.people(), c.minute(), c.startAgeDays(), today, c.log(), c.news(), c.fight(), c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost()) : c;
        int days = today - from;
        List<Sheet> people = new ArrayList<>();
        List<String> news = new ArrayList<>(c.newsOrEmpty());
        List<String> logs = new ArrayList<>(c.logOrEmpty());
        for (Sheet p : c.peopleOrEmpty()) {
            if (Boolean.TRUE.equals(p.dead())) {
                people.add(p);
                continue;
            }
            Sheet s = p;
            if (s.realmNow() >= 1) {
                // The 30 Nov playtest: a low-ranked father grew to the peak of Qi Condensation in ten years at 8 h a day.
                // People cultivate by their age: 8 h a day young, 4 h with work and family, 2 h old
                double npcAge = ageYears(s, today, null);
                double qi = CultivationRules.qiPerHour(s, 1, npcAge) * CultivationRules.npcHoursPerDay(npcAge) * days;
                double[] a = CultivationRules.advanceQi(s.realmNow(), s.stageNow(), s.progressNow(), qi);
                s = withRealm(s, (int) a[0], (int) a[1], a[2]);
                // At the gate: one try each 720 days of waiting, at 30% (+ root), rolled the same way each time for this day
                if (CultivationRules.atGate(s)) {
                    Random r = CultivationRules.seeded(storyId * 31 + p.cardId() * 7 + today / 720);
                    if (days >= 720 || r.nextInt(720) < days) {
                        if (r.nextInt(100) < CultivationRules.gateChance(s, false, false)) {
                            s = withRealm(s, s.realmNow() + 1, 1, 0);
                            logs.add(s.name() + " broke through to " + CultivationRules.realmName(s.realmNow(), 1));
                        }
                    }
                }
            }
            if (s.bornDay() != null && (today - s.bornDay()) / 360.0 > CultivationRules.lifespan(s.realmNow())) {
                s = withDead(s);
                news.add(s.name() + " died of old age at " + (today - s.bornDay()) / 360 + ".");
                log.info("Story {}: {} died of old age", storyId, s.name());
            }
            if (s != p && s.realmNow() != p.realmNow()) log.info("Story {}: {} grew to {}", storyId, s.name(), CultivationRules.realmName(s.realmNow(), s.stageNow()));
            people.add(s);
        }
        return new CultState(c.hero(), people, c.minute(), c.startAgeDays(), today, tail(logs, LOG_KEPT), tail(news, NEWS_KEPT), c.fight(), c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
    }

    /** Cards follow their sheets: a person who grew shows the new realm, one who died of old age is dead. */
    static boolean syncCards(CultState c, List<StoryCast.Card> cards) {
        boolean changed = false;
        for (Sheet s : c.peopleOrEmpty()) {
            for (StoryCast.Card card : cards) {
                if (card.id == null || !card.id.equals(s.cardId())) continue;
                String level = CultivationRules.realmName(s.realmNow(), s.stageNow());
                int[] rs = CultivationRules.parseRealm(card.level);
                if (rs == null || rs[0] != s.realmNow() || s.realmNow() >= 1 && rs[1] != s.stageNow()) {
                    card.level = level;
                    changed = true;
                }
                if (Boolean.TRUE.equals(s.dead()) && !StoryCast.DEAD.equals(card.status)) {
                    card.status = StoryCast.DEAD;
                    changed = true;
                }
            }
        }
        return changed;
    }

    // ----- Before the reply: the narrator's note -----

    /** The rolls for the fight this reply may have, drawn when the note is written and used when the memory step reports it. */
    record Rolls(int seq, double win, double wound, double flee) {
    }

    private static final Map<Long, Rolls> ROLLS = new ConcurrentHashMap<>();

    static Rolls rollFor(long storyId, int seq) {
        Rolls r = new Rolls(seq, Math.random(), Math.random(), Math.random());
        ROLLS.put(storyId, r);
        return r;
    }

    /** The rolls of a chat exchange (the player, 1 Dec: chat is the story in chat form): an open fight keeps its own. */
    static Rolls chatRolls(long storyId, CultState c, int seq) {
        return c.fight() != null ? keep(storyId, new Rolls(seq, num(c.fight().win()), num(c.fight().wound()), num(c.fight().flee())))
                : rollFor(storyId, seq);
    }

    private static Rolls keep(long storyId, Rolls r) {
        ROLLS.put(storyId, r);
        return r;
    }

    private static double num(Double d) {
        return d == null ? Math.random() : d;
    }

    /** The rolls drawn for this exchange; a restart in between draws new ones. */
    static Rolls rolled(long storyId, int seq) {
        Rolls r = ROLLS.get(storyId);
        return r != null && r.seq() == seq ? r : new Rolls(seq, Math.random(), Math.random(), Math.random());
    }

    /**
     * The real numbers and what a fight would come to, for the narrator to keep to: his realm, prowess, wound and limits;
     * the people here as he senses them, with the fight already rolled for each; the odds against strangers by realm.
     */
    static String note(long storyId, CultState c, List<StoryCast.Card> here, Integer today, String hero, String input, int seq) {
        Sheet h = c.hero();
        double age = ageYears(h, today, c);
        double bp = CultivationRules.bp(h, age) * Math.max(0.1, 1 + CultivationEffects.mod(c, "bp", today));
        // A fight under way keeps the rolls it began with, so every reply plays the same result
        Rolls rolls = c.fight() != null ? keep(storyId, new Rolls(seq, num(c.fight().win()), num(c.fight().wound()), num(c.fight().flee())))
                : rollFor(storyId, seq);
        List<String> trumps = trumpsIn(h, input);
        double heroFightBp = bp * trumpFactor(h, trumps);
        StringBuilder n = new StringBuilder("Cultivation, as the code keeps it (true numbers: never change or invent them, and "
                + "keep them in the prose the way the story's own rules show numbers; never add a status box, panel or list the "
                + "story doesn't already use): ");
        if (today != null) n.append("Today is ").append(StoryServiceImpl.dateOfDay(today)).append(" (days pass only as the story lives them). ");
        n.append(hero).append(" is ").append(CultivationRules.realmName(h.realmNow(), h.stageNow()));
        if (h.realmNow() >= 1 || h.progressNow() > 0) n.append(" (").append(round1(h.progressNow())).append("% of the way to the next)");
        n.append(", battle prowess ").append(Math.round(bp)).append(", age ").append(ageText(age)).append(". Time now: ")
                .append(clockText(c.minuteNow())).append(".");
        String body = body(age);
        if (body != null) n.append(" His body: ").append(body).append(".");
        // His talent, so the story can show it (the 30 Nov QA: a Star Body the story never mentioned)
        if (!rootHidden(c)) n.append(" Root: ").append(rootName(h.root()));
        else if (input != null && TESTING.matcher(input).find()) n.append(" Root: untested so far; if it is tested in this reply (a testing stone, a sect's trial), the test shows exactly: ")
                .append(rootName(h.root()));
        else n.append(" Root: untested: no one, he included, knows it; never name it or hint at it until a test in the story shows it");
        if (h.physique() != null) n.append("; special physique: ").append(CultivationRules.physiqueText(h.physique()));
        n.append(".");
        n.append(" Wound: ").append(round1(h.woundNow())).append(" (").append(CultivationRules.woundLevel(h.woundNow())).append(")");
        String limits = limits(h);
        n.append(limits.isEmpty() ? "." : "; " + limits + ".");
        // Spirit stones set out for his meditation (the player, 1 Dec): flavour only, never their numbers
        if (c.boost() != null && !c.boost().isEmpty()) {
            List<String> places = c.boost().keySet().stream().map(k -> k.contains("#") ? k.substring(0, k.indexOf('#')) : k).distinct().toList();
            n.append(" Spirit stones are set out for his meditation in ").append(String.join(", ", places))
                    .append(": their glow and slow drain may colour a scene there; never their numbers.");
        }
        if (!h.artsOrEmpty().isEmpty()) {
            n.append(" Arts: ").append(String.join("; ", h.artsOrEmpty().stream().map(a -> artLine(a, h.realmNow(), h) + sig(c, a.name())).toList())).append(".");
        }
        String gear = gearLine(h);
        if (!gear.isEmpty()) n.append(" Gear: ").append(gear).append(".");
        n.append(" Money: ").append(CultivationRules.moneyText(h.moneyOrZero())).append(".");
        if (!h.itemsOrEmpty().isEmpty()) n.append(" Carried: ").append(String.join("; ", h.itemsOrEmpty().stream().map(i -> itemLine(i) + sig(c, i.name())).toList())).append(".");
        // The people here, as he senses them, each with the fight already rolled
        List<String> faced = new ArrayList<>();
        for (StoryCast.Card card : here) {
            Sheet p = sheetOf(c.peopleOrEmpty(), card.id);
            if (p == null || Boolean.TRUE.equals(p.dead())) continue;
            double pbp = CultivationRules.bp(p, ageYears(p, today, null));
            Outcome o = CultivationRules.fight(heroFightBp, pbp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
            Outcome planned = CultivationRules.withTactics(heroFightBp, pbp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
            String realm = CultivationRules.realmName(p.realmNow(), p.stageNow());
            String sensed = senses(h, p) ? "he senses it" : "beyond what he can sense";
            faced.add(p.name() + ": " + realm + " (" + sensed + "), battle prowess " + Math.round(pbp)
                    + (p.woundNow() > 0 ? ", wounded (" + CultivationRules.woundLevel(p.woundNow()) + ")" : "")
                    + "; if they fight: " + outcomeLine(o, h, p, rolls)
                    + (planned.won() != o.won() ? "; with a real plan in the player's own message: " + outcomeLine(planned, h, p, rolls) : "")
                    + "; at most they would give him about " + CultivationCraft.priceText(CultivationEffects.giftCap(c, card, h))
                    + " in worth, and teach an art of up to " + CultivationRules.gradeName(CultivationRules.normStep(p.realmNow(), p.stageNow()) + 1));
        }
        if (!faced.isEmpty()) n.append(" People here: ").append(String.join(" | ", faced)).append(".");
        n.append(" Against strangers of each realm, if a fight breaks out: ").append(strangers(h, heroFightBp, rolls)).append(".");
        if (c.fight() != null) {
            n.append(" A fight is under way (").append(String.join(", ", c.fight().against() == null ? List.of() : c.fight().against()))
                    .append("): it keeps the result given here; end it within ").append(Math.max(1, 3 - (c.fight().exchanges() == null ? 1 : c.fight().exchanges())))
                    .append(" more replies.");
        }
        if (!trumps.isEmpty()) n.append(" He uses ").append(String.join(", ", trumps)).append(" in it (already counted).");
        n.append(" A fight comes only when he seeks one or his own choices bring it; never start one. When one happens, play the "
                + "result given here: who wins and how badly each is hurt. An Even fight runs over two or three replies and ends "
                + "as given, or as the \"with a real plan\" result only when the player's own message lays out a real plan (a feint, "
                + "the ground, an opening he makes; wanting to win or fighting hard is not a plan); in an Outclassed or Hopeless one "
                + "each reply gives him a chance to flee.");
        if (!c.newsOrEmpty().isEmpty()) {
            n.append(" News to bring in where it fits, once: ").append(String.join(" ", c.newsOrEmpty()));
        }
        String rules = CultivationSpace.rulesLine(c);
        if (rules != null) n.append(" ").append(rules);
        n.append(" ").append(effectsLine(c, today));
        if (buying(input)) n.append(" ").append(pricesLine());
        return n.toString();
    }

    private static final Pattern FIGHT_WORDS = Pattern.compile("(?i)\\b(fight|fights|fighting|strike|strikes|attack|attacks|duel|spar|"
            + "battle|clash|parry|lunge|slash|stab|thrust|punch|kick|counter|blade|sword|spear|rapier|round|bout|kill|defeat|win the)");

    /**
     * The fight of this reply, said on its own beside the player's message (the 1 Dec QA: with the result one clause in a long
     * note, the narrator wrote the win the player asked for twice, over a rolled loss). Only when his message fights, or a
     * fight is under way; the same rolls as note(), which must run first for this seq.
     */
    static String fightLine(long storyId, CultState c, List<StoryCast.Card> here, Integer today, String input, int seq) {
        if (c == null || c.hero() == null) return null;
        String said = input == null ? "" : input;
        if (c.fight() == null && !FIGHT_WORDS.matcher(said).find()) return null;
        Sheet h = c.hero();
        double bp = CultivationRules.bp(h, ageYears(h, today, c)) * Math.max(0.1, 1 + CultivationEffects.mod(c, "bp", today));
        double heroFightBp = bp * trumpFactor(h, trumpsIn(h, said));
        Rolls rolls = rolled(storyId, seq);
        String lower = said.toLowerCase(Locale.ROOT);
        List<String> against = c.fight() == null || c.fight().against() == null ? List.of() : c.fight().against();
        List<StoryCast.Card> foes = new ArrayList<>();
        for (StoryCast.Card card : here) {
            boolean named = card.name != null && lower.contains(card.name.toLowerCase(Locale.ROOT))
                    || card.label != null && !card.label.isBlank() && lower.contains(card.label.toLowerCase(Locale.ROOT));
            boolean fighting = against.stream().anyMatch(a -> a != null && card.name != null && a.equalsIgnoreCase(card.name));
            if (named || fighting) foes.add(card);
        }
        // "her", "him": the one person here
        if (foes.isEmpty() && here.size() == 1) foes.add(here.get(0));
        List<String> parts = new ArrayList<>();
        // A fight under way is settled against all its opponents together: say that one result, not one each
        if (c.fight() != null && against.size() + (c.fight().realmOfUnnamed() == null ? 0 : 1) > 1) {
            List<Double> side = new ArrayList<>();
            List<String> names = new ArrayList<>();
            for (String a : against) {
                if (a == null) continue;
                Sheet p = c.peopleOrEmpty().stream().filter(x -> x.name() != null && x.name().equalsIgnoreCase(a)).findFirst().orElse(null);
                if (p != null && Boolean.TRUE.equals(p.dead())) continue;
                if (p != null) side.add(CultivationRules.bp(p, ageYears(p, today, null)));
                else {
                    int[] rs = CultivationRules.parseRealm(c.fight().realmOfUnnamed());
                    if (rs == null) rs = new int[]{Math.max(1, h.realmNow()), Math.max(1, h.stageNow())};
                    side.add(CultivationRules.typicalBp(rs[0], rs[1]));
                }
                names.add(a);
            }
            if (!side.isEmpty()) {
                double foeBp = CultivationRules.sideBp(side);
                Outcome o = CultivationRules.fight(heroFightBp, foeBp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
                Outcome planned = CultivationRules.withTactics(heroFightBp, foeBp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
                String s = "the fight under way against " + String.join(", ", names) + " together: " + o.band().label + ": "
                        + (o.won() ? "he wins" : "he loses") + ", his wound " + Math.round(o.heroWound());
                if (planned.won() != o.won()) s += "; with a real plan in the player's own message: he wins, his wound " + Math.round(planned.heroWound());
                parts.add(s);
                foes = List.of();
            }
        }
        for (StoryCast.Card card : foes) {
            Sheet p = sheetOf(c.peopleOrEmpty(), card.id);
            if (p == null || Boolean.TRUE.equals(p.dead())) continue;
            double pbp = CultivationRules.bp(p, ageYears(p, today, null));
            Outcome o = CultivationRules.fight(heroFightBp, pbp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
            Outcome planned = CultivationRules.withTactics(heroFightBp, pbp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
            String s = "against " + p.name() + " " + outcomeLine(o, h, p, rolls);
            if (planned.won() != o.won()) {
                s += "; but if the player's own message lays out a real plan (a feint, the ground, an opening he makes; wanting to win "
                        + "or fighting hard is not one), " + outcomeLine(planned, h, p, rolls);
            }
            parts.add(s);
        }
        // No one known: whoever the story brings against him, by their realm (the 1 Dec QA: a tournament run in one reply
        // against an opponent made up on the spot, won over a rolled loss)
        if (parts.isEmpty()) parts.add("against anyone the story brings against him now (a new opponent too), by their realm: "
                + strangers(h, heroFightBp, rolls) + "; give a new opponent a realm and keep to its row");
        return "THE FIGHT IN THIS REPLY, fixed by the game whatever he says or wants: " + String.join(" | ", parts)
                + ". If they fight now, write exactly this outcome: who wins, and how badly each is hurt. When he loses, he loses "
                + "(he may yield or flee), however hard he tries.";
    }

    /**
     * The pill a realm breakthrough takes, by its kind or the realm's own pill by name; the gate shown and the gate rolled
     * use this one test (the 1 Dec QA: a "Foundation-Tempering Pill", a cultivation pill, showed 40% but would roll 70%).
     */
    static Item breakthroughPill(Sheet h, int toRealm) {
        String key = CultivationRules.keyPill(toRealm);
        return h.itemsOrEmpty().stream().filter(i -> i.name() != null && ("pill:breakthrough".equals(i.kind()) || same(i.name(), key)))
                .findFirst().orElse(null);
    }

    /**
     * What the System's status panel shows, exactly (the 1 Dec QA: the opening's panel said "Pentad-Elemental Mixed Root
     * (Cripple Grade)" for a time variant root, since the narrator was never told).
     */
    static String systemStatus(CultState c, Integer today, String hero) {
        if (c == null || c.hero() == null) return null;
        Sheet h = c.hero();
        double age = ageYears(h, today, c);
        return "If the System shows his status, it shows exactly this, in its own terse style and nothing else invented: Name: " + hero
                + "; Age: " + ageText(age) + "; Cultivation base: " + CultivationRules.realmName(h.realmNow(), h.stageNow())
                + (h.realmNow() >= 1 || h.progressNow() > 0 ? " (" + round1(h.progressNow()) + "%)" : "")
                + "; Spiritual root: " + (rootHidden(c) ? "untested" : rootName(h.root()))
                + (h.physique() == null ? "" : "; Physique: " + h.physique()) + ".";
    }

    /** The settings key of an untested root (the orphan story): he doesn't know it until a test shows it. */
    static final String ROOT_HIDDEN = "rootHidden";

    static boolean rootHidden(CultState c) {
        return c != null && c.settings() != null && Boolean.TRUE.equals(c.settings().get(ROOT_HIDDEN));
    }

    /** His root shown to him: the untested flag gone. */
    static CultState rootShown(CultState c) {
        if (!rootHidden(c)) return c;
        Map<String, Boolean> set = new java.util.LinkedHashMap<>(c.settings());
        set.remove(ROOT_HIDDEN);
        return c.withSettings(Map.copyOf(set));
    }

    private static final Pattern TESTING = Pattern.compile("(?i)\\b(test|tested|testing|trial|aptitude|talent|measure|recruit|examin|root|stone tablet|crystal ball)");

    static String limits(Sheet h) {
        double w = h.woundNow();
        List<String> out = new ArrayList<>();
        if (w > 20 && w <= 45) out.add("cultivation at half speed");
        if (w > 45 && w <= 70) out.add("he can't cultivate or craft, only rest");
        if (w > 70) out.add("bedridden: he can barely move and needs pills or a healer");
        if (h.lasting() != null) for (String l : h.lasting()) out.add("lasting injury: " + l);
        if (CultivationRules.atGate(h)) out.add("at the peak of his realm: the next step is a realm breakthrough the player starts with /breakthrough");
        return String.join("; ", out);
    }

    private static String outcomeLine(Outcome o, Sheet h, Sheet foe, Rolls rolls) {
        String who = o.won() ? "he wins" : "he loses";
        String flee = "";
        if (o.band() == Band.OUTCLASSED || o.band() == Band.HOPELESS) {
            int mine = CultivationRules.movementStep(h), theirs = CultivationRules.movementStep(foe);
            flee = mine > theirs ? "; he can get away if he flees" : rolls.flee() < 0.3 + 0.1 * Math.max(0, mine - theirs + 1)
                    ? "; fleeing would work" : "; fleeing would fail";
        }
        return o.band().label + ": " + who + ", his wound " + Math.round(o.heroWound()) + " ("
                + CultivationRules.woundLevel(o.heroWound()) + "), theirs " + Math.round(o.foeWound()) + flee;
    }

    /** The odds against an ordinary cultivator of each stage near his, grouped where the result is the same. */
    static String strangers(Sheet h, double heroBp, Rolls rolls) {
        int realm = Math.max(1, h.realmNow());
        List<String> out = new ArrayList<>();
        String lastKey = null;
        int[] first = null, last = null;
        // A mortal or a beginner meets mortals too
        for (int r = h.realmNow() <= 1 ? 0 : realm - 1; r <= Math.min(CultivationRules.TOP_REALM, realm + 1); r++) {
            for (int st = r == 0 ? 0 : 1; st <= (r == 0 ? 0 : CultivationRules.stages(r)); st++) {
                Outcome o = CultivationRules.fight(heroBp, CultivationRules.typicalBp(r, st), rolls.win(), rolls.wound(),
                        CultivationRules.woundReduction(h));
                Outcome planned = CultivationRules.withTactics(heroBp, CultivationRules.typicalBp(r, st), rolls.win(), rolls.wound(),
                        CultivationRules.woundReduction(h));
                String key = o.band().label + ": " + (o.won() ? "he wins" : "he loses") + ", his wound about "
                        + Math.round(o.heroWound() / 5) * 5
                        + (planned.won() != o.won() ? " (with a real plan: he wins, his wound about " + Math.round(planned.heroWound() / 5) * 5 + ")" : "");
                if (!key.equals(lastKey)) {
                    if (lastKey != null) out.add(range(first, last) + " → " + lastKey);
                    lastKey = key;
                    first = new int[]{r, st};
                }
                last = new int[]{r, st};
            }
        }
        if (lastKey != null) out.add(range(first, last) + " → " + lastKey);
        return String.join("; ", out);
    }

    private static String range(int[] a, int[] b) {
        String x = CultivationRules.shortRealm(a[0], a[1]), y = CultivationRules.shortRealm(b[0], b[1]);
        return x.equals(y) ? x : x + " to " + y;
    }

    static boolean senses(Sheet h, Sheet p) {
        int reach = h.realmNow() + (CultivationRules.physiqueIs(h, "spirit eye") ? 1 : 0);
        return p.realmNow() <= reach;
    }

    private static final Pattern BUYING = Pattern.compile("(?i)\\b(buy|sell|shop|price|cost|market|auction|pay|trade|merchant|store)");

    static boolean buying(String input) {
        return input != null && BUYING.matcher(input).find();
    }

    /** The price table (§12), for buying and selling in the story. */
    static String pricesLine() {
        StringBuilder b = new StringBuilder("Prices (low-grade spirit stones; a place may ask up to 20% more or less, shops buy at 60%): pills ");
        for (int g = 0; g < 4; g++) {
            if (g > 0) b.append(", ");
            b.append(CultivationRules.GRADES[g]).append(" ").append(priceText(CultivationRules.price(g * 4, "pill")))
                    .append("–").append(priceText(CultivationRules.price(g * 4 + 3, "pill")));
        }
        b.append("; manuals and recipes ×10, gear ×5, materials ×0.3 of a pill of the same grade. 1 low-grade stone = 10 gold, "
                + "1 gold = 100 silver, 1 silver = 100 copper; mortals pay in coins (a meal about 5 copper, a night at an inn 30 copper).");
        return b.toString();
    }

    static String priceText(double low) {
        if (low < 1) return Math.round(low * 10) + " gold";
        if (low >= 10_000) return Math.round(low / 100) + " mid";
        return Math.round(low) + "";
    }

    /** Talismans and fight pills he carries that his message uses. */
    static List<String> trumpsIn(Sheet h, String input) {
        List<String> out = new ArrayList<>();
        if (input == null) return out;
        String t = input.toLowerCase(Locale.ROOT);
        for (Item i : h.itemsOrEmpty()) {
            if (i.kind() == null || !(i.kind().startsWith("talisman") || i.kind().equals("pill:fight"))) continue;
            if (i.name() != null && t.contains(i.name().toLowerCase(Locale.ROOT))) out.add(i.name());
        }
        return out;
    }

    static double trumpFactor(Sheet h, List<String> names) {
        double f = 1;
        for (String name : names) {
            Item i = itemNamed(h.itemsOrEmpty(), name);
            if (i == null) continue;
            f *= i.kind().startsWith("talisman") ? CultivationRules.talismanFactor(i.stepNow()) : CultivationRules.fightPillFactor(i.stepNow());
        }
        return f;
    }

    // ----- For the memory step -----

    static String forKeeper(CultState c, String hero) {
        Sheet h = c.hero();
        StringBuilder b = new StringBuilder("\n\n# Cultivation (the code keeps the numbers)\n").append(hero).append(": ")
                .append(CultivationRules.realmName(h.realmNow(), h.stageNow())).append("; time before this exchange ")
                .append(clockText(c.minuteNow()));
        if (!h.artsOrEmpty().isEmpty()) b.append("\nArts: ").append(String.join("; ", h.artsOrEmpty().stream().map(Art::name).toList()));
        if (!h.itemsOrEmpty().isEmpty()) b.append("\nCarried: ").append(String.join("; ", h.itemsOrEmpty().stream().map(i -> itemLine(i) + sig(c, i.name())).toList()));
        b.append("\nMoney: ").append(CultivationRules.moneyText(h.moneyOrZero()));
        // What the code already counted from the exchanges before (the 30 Nov test: a purchase reported again a turn later)
        List<String> counted = c.logOrEmpty().subList(Math.max(0, c.logOrEmpty().size() - 6), c.logOrEmpty().size());
        if (!counted.isEmpty()) b.append("\nAlready counted from earlier exchanges (never report these again):\n- ").append(String.join("\n- ", counted));
        return b.toString();
    }

    // ----- After the reply: what the memory step reported -----

    record Applied(CultState state, List<String> lines) {
    }

    /**
     * Applies one exchange: time passes (healing, the people growing), hours he cultivated, practised or studied, the fight
     * with the rolls drawn for it, things gained, used and lost, money, gear put on, and what the story showed of people.
     */
    private static final Pattern CULTIVATING = Pattern.compile("(?i)(cultivat|meditat|breath|\\bqi\\b|seclusion|circulat|absorb|dantian|meridian|"
            + "sense the|feel the energy|refine (my|his) )");

    private static final Pattern FIGHTING = Pattern.compile("(?i)(attack|fight|punch|kick|strike|hit|stab|slash|kill|duel|spar|"
            + "defend|block|dodge|parry|flee|run|escape|struggle|grab|shove|throw|burn the|use the .*talisman|counter|charge|ambush|waylay|robber)");

    /** His message seeks or meets a fight; /continue lets the story move him (within the danger he already chose). */
    static boolean fighting(String input) {
        return input == null || input.startsWith("/continue") || FIGHTING.matcher(input).find();
    }

    /** His message asks for cultivation (a reply can't decide he spent hours on it); /continue lets the story move him. */
    static boolean cultivating(String input) {
        return input == null || input.startsWith("/continue") || CULTIVATING.matcher(input).find();
    }

    static Applied apply(long storyId, CultState c0, CultUpdate u, Integer dayBefore, Integer dayAfter, List<StoryCast.Card> cards, Rolls rolls) {
        return apply(storyId, c0, u, dayBefore, dayAfter, cards, rolls, null);
    }

    static Applied apply(long storyId, CultState c0, CultUpdate u, Integer dayBefore, Integer dayAfter, List<StoryCast.Card> cards, Rolls rolls,
                         String input) {
        return apply(storyId, c0, u, dayBefore, dayAfter, cards, rolls, input, null);
    }

    private static final Pattern MONEY_WORDS = Pattern.compile("(?i)(copper|silver|gold|coin|tael|stone|pay|paid|buy|bought|sold|sell|"
            + "price|cost|wage|reward|purse|pouch|money|spent|handed over|took .*from)");

    private static final Pattern ASKS_TO_PAY = Pattern.compile("(?i)\\b(buy|bought|pay|paid|purchase|sell|sold|trade|hire|rent|give|hand|spend|bribe|tip|donat)");
    /**
     * Purchases at the market are told to the narrator as news; the memory step then reported them again as one payment
     * (the 30 Nov local test). While such news is out, the exchange's payments and the things bought count only when his
     * own message buys or pays again.
     */
    private static CultUpdate notTheMarketAgain(long storyId, CultState c, CultUpdate u, String input) {
        if (u == null || c == null) return u;
        List<String> market = c.newsOrEmpty().stream().filter(n -> n.contains(" at the market for ")).toList();
        if (market.isEmpty() || input != null && ASKS_TO_PAY.matcher(input).find()) return u;
        if (u.money() != null) log.info("Story {}: money {} not counted: the market trade was already counted", storyId, u.money());
        List<Thing> gained = u.gained() == null ? null : u.gained().stream()
                .filter(t -> t == null || t.name() == null || market.stream().noneMatch(n -> n.toLowerCase(Locale.ROOT)
                        .contains(t.name().trim().toLowerCase(Locale.ROOT)))).toList();
        return new CultUpdate(u.clock(), u.cultivated(), u.practice(), u.study(), u.fight(), u.learned(), gained, u.used(), u.lost(),
                null, u.equipped(), u.people(), u.invited(), u.at(), u.effects());
    }

    private static final Pattern ASKS_TO_GET =Pattern.compile("(?i)\\b(buy|bought|take|took|pick|gather|collect|loot|search|receive|"
            + "accept|get|steal|find|harvest|craft|refine|make|forge|win|earn|trade|ask for)");

    private static String gotLine(Thing t) {
        int n = Math.max(1, t.count() == null ? 1 : t.count());
        return "Got " + (n > 1 ? n + " × " : "") + t.name().trim();
    }

    private static final Pattern MONEY_DELTA =Pattern.compile("\\(([+-]?\\d+) copper in value\\)");

    /** The money change of the last exchange that had one, in copper, from the log; 0 when the log has none. */
    static long lastMoneyDelta(List<String> log) {
        for (int i = log.size() - 1; i >= 0; i--) {
            Matcher m = MONEY_DELTA.matcher(log.get(i));
            if (m.find()) return Long.parseLong(m.group(1));
        }
        return 0;
    }

    /** Words of a thing's name that would show in a reply telling of it ("steamed", "bun"). */
    static boolean told(String name, String newest) {
        if (newest == null) return true;
        if (name == null) return false;
        String t = newest.toLowerCase(Locale.ROOT);
        for (String w : name.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (w.length() < 3 || COMMON_NAME_WORDS.contains(w)) continue;
            String stem = w.length() > 4 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w;
            if (t.contains(stem)) return true;
        }
        return false;
    }

    private static final java.util.Set<String> COMMON_NAME_WORDS = java.util.Set.of("the", "and", "pill", "grade", "low", "mid", "high", "of");

    /**
     * The 30 Nov local test: the memory step copied a purchase from the exchange before into the next one. Things and money
     * count only when the newest exchange's own text (his message and the reply) speaks of them.
     */
    private static CultUpdate onlyTold(long storyId, CultUpdate u, String newest) {
        if (newest == null || u == null) return u;
        java.util.function.Function<List<Thing>, List<Thing>> keep = list -> {
            if (list == null) return null;
            List<Thing> out = new ArrayList<>();
            for (Thing t : list) {
                if (t != null && told(t.name(), newest)) out.add(t);
                else if (t != null) log.info("Story {}: \"{}\" not counted: the newest exchange doesn't tell of it", storyId, t.name());
            }
            return out;
        };
        Coins money = u.money();
        if (money != null && !MONEY_WORDS.matcher(newest).find()) {
            log.info("Story {}: money {} not counted: the newest exchange doesn't tell of any", storyId, money);
            money = null;
        }
        return new CultUpdate(u.clock(), u.cultivated(), u.practice(), u.study(), u.fight(), u.learned(), keep.apply(u.gained()),
                keep.apply(u.used()), keep.apply(u.lost()), money, keep.apply(u.equipped()), u.people(), u.invited(), u.at(), u.effects());
    }

    static Applied apply(long storyId, CultState c0, CultUpdate u, Integer dayBefore, Integer dayAfter, List<StoryCast.Card> cards, Rolls rolls,
                         String input, String newest) {
        u = onlyTold(storyId, u, newest);
        u = notTheMarketAgain(storyId, c0, u, input);
        // The opening tells of what the start sheet already gave him (the 30 Nov test: his 80 stones were counted again)
        if (u != null && input != null && input.startsWith("(The story begins")) {
            if (u.money() != null || u.gained() != null && !u.gained().isEmpty()) log.info("Story {}: the opening's money and things not counted: the start sheet has them", storyId);
            u = new CultUpdate(u.clock(), 0.0, null, null, null, u.learned(), null, null, null, null, null, u.people(), u.invited(), u.at(), u.effects());
        }
        CultState c = dated(withPeople(c0, cards, dayAfter), dayAfter);
        List<String> lines = new ArrayList<>();
        if (u == null) u = new CultUpdate(null, null, null, null, null, null, null, null, null, null, null, null);
        int minuteBefore = c.minuteNow();
        int minuteAfter = clockMinutes(u.clock());
        if (minuteAfter < 0) minuteAfter = minuteBefore;
        double hours = elapsedHours(dayBefore, minuteBefore, dayAfter, minuteAfter);
        // A day that moved without a time keeps the hour; a clock that went back on the same day keeps the old one
        if (dayBefore != null && dayAfter != null && dayAfter.equals(dayBefore) && minuteAfter < minuteBefore) minuteAfter = minuteBefore;
        Sheet h = c.hero();
        double age = ageYears(h, dayAfter, c);
        // Healing with the time that passed, before this exchange's fight lands (the 1 Dec QA: twelve days of travel healed
        // the tournament wound that came at their end)
        if (h.woundNow() > 0 && hours > 0) {
            double healed = Math.min(h.woundNow(), hours * CultivationRules.healPerHour(h, 1));
            if (healed >= 0.05) h = withWound(h, h.woundNow() - healed);
        }

        // Hours he cultivated, no more than the time that passed allows
        double cap = hours >= 24 ? hours * CultivationRules.dailyCap(age, h.realmNow()) / 24 : Math.min(hours, CultivationRules.dailyCap(age, h.realmNow()));
        double cult = Math.max(0, Math.min(u.cultivated() == null ? 0 : u.cultivated(), cap));
        if (cult > 0 && !cultivating(input)) {
            log.info("Story {}: {} h of cultivation not counted: the player's message didn't ask for it", storyId, round1(cult));
            cult = 0;
        }
        if (cult > 0) {
            double before = h.progressNow();
            int realmBefore = h.realmNow(), stageBefore = h.stageNow();
            double[] a = CultivationRules.advanceQi(h.realmNow(), h.stageNow(), h.progressNow(), cult * CultivationRules.qiPerHour(h, 1, age));
            h = withRealm(h, (int) a[0], (int) a[1], a[2]);
            if (a[3] > 0) h = withPills(h, 0);
            lines.add("Cultivated " + round1(cult) + " h: " + CultivationRules.shortRealm(realmBefore, stageBefore) + " " + round1(before)
                    + "% → " + CultivationRules.shortRealm(h.realmNow(), h.stageNow()) + " " + round1(h.progressNow()) + "%");
            if (a[3] > 0) lines.add("Breakthrough: " + CultivationRules.realmName(h.realmNow(), h.stageNow()));
        }
        // Arts studied and practised
        h = practised(h, u.study(), true, lines);
        h = practised(h, u.practice(), false, lines);
        // The keeper comparison (30 Nov): an art reported in learned and as an effect was added by learned first, so the
        // effect's teacher cap, element and signature never ran. A new art goes through the art effect; learned only
        // finishes an art he was already studying
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> learnedArts = new ArrayList<>();
        if (u.learned() != null) for (Learned l : u.learned()) {
            if (l == null || l.name() == null || l.name().isBlank()) continue;
            Art had = artNamed(h.artsOrEmpty(), l.name());
            if (had != null) {
                h = learned(h, l, lines);
                continue;
            }
            boolean asEffect = u.effects() != null && u.effects().stream().anyMatch(e -> e != null && "art".equalsIgnoreCase(e.type())
                    && e.what() != null && e.what().trim().equalsIgnoreCase(l.name().trim()));
            if (!asEffect) learnedArts.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("art", "teaching", null, l.name().trim(), l.type(), l.grade(), null, "gain", null, null,
                    null, null, null, null, null, null, l.element()));
        }

        // The fight
        List<Sheet> people = new ArrayList<>(c.peopleOrEmpty());
        Fight f = u.fight();
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OpenFight open = c.fight(), stillOpen = null;
        Rolls drawn = rolls == null ? rolled(storyId, -1) : rolls;
        Rolls use = open != null ? new Rolls(-1, num(open.win()), num(open.wound()), num(open.flee())) : drawn;
        boolean fightNow = f != null && Boolean.TRUE.equals(f.happened());
        // The 30 Nov QA: a fight appeared on a /home turn, Hopeless, +30 wound. A fight counts only when his message seeks or
        // meets one, or one is already going on
        if (fightNow && open == null && !fighting(input)) {
            log.warn("Story {}: a fight the player didn't seek isn't counted ({}): {}", storyId, f.against(), input);
            fightNow = false;
        }
        String result = fightNow && f.result() != null ? f.result().toLowerCase(Locale.ROOT) : "";
        int ran = open == null || open.exchanges() == null ? 0 : open.exchanges();
        double appliedBefore = open == null || open.applied() == null ? 0 : open.applied();
        if (fightNow && result.startsWith("ongoing") && ran + 1 < 3) {
            // It goes on into the next reply, with the rolls it began with; a part of its wound lands each reply, so a pill
            // taken mid-fight heals real hurt (the 30 Nov QA: a pill in reply 2 healed nothing, the whole wound came after)
            Fight sofar = new Fight(true, open != null ? open.against() : f.against(), open != null && open.realmOfUnnamed() != null
                    ? open.realmOfUnnamed() : f.realmOfUnnamed(), "lost", "none", List.of());
            Sheet probe = (Sheet) fought(storyId, h, sofar, new ArrayList<>(people), cards, dayAfter, c, open != null ? use : drawn, u.used(),
                    new ArrayList<>(), 0)[0];
            double total = Math.max(0, probe.woundNow() - h.woundNow());
            double share = Math.max(0, total * (ran + 1) / 3.0 - appliedBefore);
            if (share > 0) h = withWound(h, Math.min(99, h.woundNow() + share));
            stillOpen = open != null ? new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OpenFight(open.against(), open.realmOfUnnamed(),
                    open.win(), open.wound(), open.flee(), ran + 1, appliedBefore + share)
                    : new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.OpenFight(f.against(), f.realmOfUnnamed(), drawn.win(),
                    drawn.wound(), drawn.flee(), 1, share);
            lines.add("Fight goes on (" + String.join(", ", stillOpen.against() == null ? List.of() : stillOpen.against()) + ")"
                    + (share > 0 ? ": wound +" + round1(share) : ""));
        } else if (fightNow || open != null) {
            // It ends now, or the reply left it without a report: the fight is counted once, with the rolls it began with
            Fight settled = open == null ? f : new Fight(true, open.against(), open.realmOfUnnamed() != null ? open.realmOfUnnamed()
                    : f == null ? null : f.realmOfUnnamed(), fightNow && !result.startsWith("ongoing") ? f.result() : "stopped",
                    fightNow ? f.fate() : "none", fightNow ? f.artsUsed() : List.of());
            Object[] r = fought(storyId, h, settled, people, cards, dayAfter, c, use, u.used(), lines, appliedBefore);
            h = (Sheet) r[0];
        }
        // Things
        if (u.used() != null) for (Thing t : u.used()) h = used(h, t, lines);
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> fromGained = new ArrayList<>();
        if (u.gained() != null) for (Thing t : u.gained()) {
            // The same gain as last counted, with nothing in his message about getting anything, is a copy (the 30 Nov test)
            if (t != null && t.name() != null && c.logOrEmpty().stream().anyMatch(l -> l.endsWith(gotLine(t)) || l.contains(gotLine(t) + " (") || l.contains(t.name().trim() + " at the market"))
                    && (input == null || !ASKS_TO_GET.matcher(input).find())) {
                log.info("Story {}: \"{}\" not counted: the same as already counted", storyId, gotLine(t));
                continue;
            }
            if (t == null || t.name() == null || t.name().isBlank()) continue;
            boolean paid = u.money() != null && lng(u.money().copper()) + lng(u.money().silver()) * 100 + lng(u.money().gold()) * 10_000
                    + (lng(u.money().low()) + lng(u.money().mid()) * 100 + lng(u.money().high()) * 10_000 + lng(u.money().top()) * 1_000_000) * 100_000 < 0;
            String source = t.source() != null && CultivationEffects.SOURCES.contains(t.source()) ? t.source() : paid ? "trade" : "gift";
            fromGained.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("item", source, t.from(), t.name(), t.kind(), t.grade(), t.count(), "gain", null, null, null, null, null,
                    null, null, null));
        }
        if (u.lost() != null) for (Thing t : u.lost()) h = lost(h, t, lines);
        if (u.equipped() != null) for (Thing t : u.equipped()) h = equipped(h, t, lines);
        // Money: gained positive, paid negative, per coin. The keeper comparison (30 Nov): the same coins came in money and
        // as a money effect, so a stall's 6 stones were paid twice; when the effects carry money, they are the money
        Coins m = u.money();
        if (m != null && u.effects() != null && u.effects().stream().anyMatch(e -> e != null && "money".equalsIgnoreCase(e.type()) && e.coins() != null)) {
            log.info("Story {}: money {} left to the money effects (the same coins reported twice)", storyId, m);
            m = null;
        }
        long coinValue = m == null ? 0 : lng(m.copper()) + lng(m.silver()) * 100 + lng(m.gold()) * 10_000
                + (lng(m.low()) + lng(m.mid()) * 100 + lng(m.high()) * 10_000 + lng(m.top()) * 1_000_000) * 100_000;
        if (m != null && coinValue > 0) {
            boolean sold = u.lost() != null && !u.lost().isEmpty() || u.used() != null && !u.used().isEmpty();
            fromGained.add(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect("money", sold ? "trade" : "reward", null, "money", null, null, null, "gain", null, m, null, null, null,
                    null, null, null));
            m = null;
        }
        if (m != null) {
            Money now = CultivationRules.add(h.moneyOrZero(), lng(m.copper()), lng(m.silver()), lng(m.gold()), lng(m.low()), lng(m.mid()), lng(m.high()), lng(m.top()));
            if (now == null) {
                lines.add("Couldn't pay: he hasn't enough money (the reply's payment wasn't counted)");
                log.warn("Story {}: a payment he couldn't afford: {}", storyId, m);
            } else if (!now.equals(h.moneyOrZero())) {
                long delta = CultivationRules.copperValue(now) - CultivationRules.copperValue(h.moneyOrZero());
                // The same sum as the exchange before, with no new buying or paying in his message, is the memory step
                // copying the last one (the 30 Nov local test)
                if (delta == lastMoneyDelta(c.logOrEmpty()) && (input == null || !ASKS_TO_PAY.matcher(input).find())) {
                    log.info("Story {}: money {} not counted: the same as the exchange before", storyId, delta);
                } else {
                    lines.add("Money: " + CultivationRules.moneyText(h.moneyOrZero()) + " → " + CultivationRules.moneyText(now)
                            + " (" + (delta > 0 ? "+" : "") + delta + " copper in value)");
                    h = withMoney(h, now);
                }
            }
        }
        // What the story showed of people
        if (u.people() != null) for (PersonSeen p : u.people()) seen(people, p, cards, dayAfter);
        // Where he is now, so he can go in as a guest at someone's home; and invitations, by the rules of his place
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where at = c.at();
        if (u.at() != null) {
            String host = u.at().host() == null || u.at().host().isBlank() ? null : u.at().host().trim();
            StoryCast.Card hc = host == null ? null : cardNamed(cards, host);
            if (host != null && !CultivationSpace.personHost(host, hc == null ? null : hc.id)) {
                log.info("Story {}: host {} at {} is no one's home: no host", storyId, host, u.at().place());
                host = null;
            }
            at =new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Where(u.at().place(), hc == null ? host : StoryCast.display(hc),
                    hc == null ? null : hc.id, dayAfter);
            log.info("Story {}: at {} (host {}, card {})", storyId, u.at().place(), host, hc == null ? null : hc.id);
        }
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space home = c.space();
        List<String> refusals = new ArrayList<>();
        List<Long> welcomed = new ArrayList<>(c.fxOrEmpty().welcomeOrEmpty());
        if (u.invited() != null && home != null) {
            for (com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Invite inv : u.invited()) {
                if (inv == null || !Boolean.TRUE.equals(inv.accepted())) continue;
                StoryCast.Card who = cardNamed(cards, inv.name());
                boolean asGuest = inv.as() == null || !inv.as().toLowerCase(Locale.ROOT).startsWith("resid");
                // An invitation to visit is permission, not a promise (the player, 2026-11-30): they may come by on their own
                // chance, or never; only someone already with him at home is a guest now
                if (asGuest && !home.insideNow()) {
                    if (who != null && who.id != null && !welcomed.contains(who.id)) {
                        welcomed.add(who.id);
                        lines.add(StoryCast.display(who) + " is welcome to come by " + home.name());
                    }
                    continue;
                }
                Object[] r = CultivationSpace.invited(home, who, inv.as(), Boolean.TRUE.equals(inv.ownerAgreed()));
                home = (com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Space) r[0];
                String line = (String) r[1];
                if (line == null) continue;
                if (line.startsWith("refused: ")) {
                    refusals.add(line.substring(9));
                    lines.add("Can't move in: " + line.substring(9));
                } else {
                    lines.add(line);
                    if (line.contains(" moved in at ") && who != null) who.whereabouts = "lives at " + home.name();
                }
            }
        }

        List<String> logs = new ArrayList<>(c.logOrEmpty());
        String stamp = dayAfter == null ? "" : StoryServiceImpl.dateOfDay(dayAfter) + " " + clockText(minuteAfter) + " ";
        for (String l : lines) logs.add(stamp + l);
        // News shown to the narrator once is gone after this exchange
        // A move-in the rules don't allow goes to the narrator as news, so the story sets it right
        List<String> carry = refusals.stream().map(r -> "As things stand, " + r + ": it can't happen yet.").toList();
        CultState next = new CultState(h, people, minuteAfter, c.startAgeDays(), c.grownDay(), tail(logs, LOG_KEPT), carry, stillOpen, home,
                c.visiting(), at, c.settings(), c.inbox(), c.fx(), c.boost());
        next = growPeople(storyId, next, cards, dayAfter);
        next = new CultState(next.hero(), next.people(), next.minute(), next.startAgeDays(), next.grownDay(), next.log(),
                next.newsOrEmpty().stream().filter(x -> !c.newsOrEmpty().contains(x) || carry.contains(x)).toList(), next.fight(), next.space(),
                next.visiting(), next.at(), next.settings(), next.inbox(), next.fx(), next.boost());
        // Story effects (§20): typed, capped, trimmed with a note for the narrator, the rest kept as story facts
        List<String> extra = new ArrayList<>();
        next = withCloseness(next, u.people(), cards, welcomed);
        List<com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect> all = new ArrayList<>();
        if (u.effects() != null) all.addAll(u.effects());
        all.addAll(learnedArts);
        all.addAll(fromGained);
        CultivationEffects.Result fxr = CultivationEffects.apply(storyId, next, all, cards, dayAfter, input);
        next = fxr.state();
        extra.addAll(fxr.lines());
        if (u.used() != null) for (Thing t : u.used()) if (t != null) next = CultivationEffects.cured(next, t.name(), extra);
        next = CultivationEffects.expired(next, dayAfter, extra);
        next = CultivationEffects.stipend(next, dayAfter, extra);
        next = CultivationEffects.inherited(next, cards, extra);
        next = CultivationEffects.ended(next, dayAfter, extra);
        // The story moved on: space actions before it can no longer be undone one by one
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx f0 = next.fxOrEmpty();
        next = next.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(f0.closeness(), f0.welcome(), f0.facts(), f0.conditions(), f0.itemMods(), f0.itemCures(), f0.sect(),
                f0.rank(), f0.stipendDay(), f0.ended(), List.of(), 0));
        if (!extra.isEmpty() || !fxr.reconcile().isEmpty()) {
            lines.addAll(extra);
            List<String> logs2 = new ArrayList<>(next.logOrEmpty());
            for (String l : extra) logs2.add(stamp + l);
            List<String> news2 = new ArrayList<>(next.newsOrEmpty());
            news2.addAll(fxr.reconcile());
            next = new CultState(next.hero(), next.people(), next.minute(), next.startAgeDays(), next.grownDay(), tail(logs2, LOG_KEPT),
                    news2, next.fight(), next.space(), next.visiting(), next.at(), next.settings(), next.inbox(), next.fx(), next.boost());
        }
        if (!lines.isEmpty()) log.info("Story {}: cultivation: {}", storyId, lines);
        return new Applied(CultivationEffects.pruned(next), lines);
    }

    /** Closeness the memory step judged for people in the exchange, and who is now welcome to come by. */
    private static CultState withCloseness(CultState c, List<PersonSeen> seen, List<StoryCast.Card> cards, List<Long> welcomed) {
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx fx = c.fxOrEmpty();
        Map<Long, Integer> close = new java.util.LinkedHashMap<>(fx.closenessOrEmpty());
        if (seen != null) for (PersonSeen p : seen) {
            if (p == null || p.closeness() == null) continue;
            StoryCast.Card card = cardNamed(cards, p.name());
            if (card != null && card.id != null) close.put(card.id, Math.max(-3, Math.min(3, p.closeness())));
        }
        return c.withFx(new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx(close, List.copyOf(welcomed), fx.facts(), fx.conditions(), fx.itemMods(), fx.itemCures(), fx.sect(), fx.rank(),
                fx.stipendDay(), fx.ended(), fx.undo(), fx.actions()));
    }

    /** The conditions on him, his sect, his years and his end, for the narrator. */
    static String effectsLine(CultState c, Integer today) {
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx fx = c.fxOrEmpty();
        List<String> out = new ArrayList<>();
        if (fx.ended() != null) out.add("HE IS DEAD: " + fx.ended() + " Write only his end and what follows it; nothing he does changes that.");
        for (var k : fx.conditionsOrEmpty()) {
            if (k.untilDay() != null && today != null && today > k.untilDay()) continue;
            out.add("On him: " + k.name() + (CultivationEffects.blessing(k) && k.untilDay() == null ? " (a lasting blessing)"
                    : k.untilDay() == null ? " (until cured" + (k.cure() == null ? "" : " by " + k.cure()) + ")"
                    : " (until " + StoryServiceImpl.dateOfDay(k.untilDay()) + ")"));
        }
        if (fx.sect() != null) out.add("His sect: " + fx.sect() + (fx.rank() == null ? "" : ", " + fx.rank() + " disciple"));
        Integer left = CultivationEffects.yearsLeft(c, today);
        if (left != null) out.add("His lifespan runs out in about " + left + " years: he feels his age");
        out.add("Anything given, found, won, taught or suffered in the story is counted by the code: keep gifts to what the giver "
                + "could spare, finds to what the place could hold, teaching to what the teacher knows; a realm breakthrough only "
                + "comes through /breakthrough.");
        return String.join(". ", out) + ".";
    }

    private static Object[] fought(long storyId, Sheet h, Fight f, List<Sheet> people, List<StoryCast.Card> cards, Integer today,
                                   CultState c, Rolls rolls, List<Thing> used, List<String> lines, double alreadyApplied) {
        List<Double> foes = new ArrayList<>();
        List<Sheet> named = new ArrayList<>();
        if (f.against() != null) {
            for (String who : f.against()) {
                StoryCast.Card card = cardNamed(cards, who);
                Sheet p = card == null ? null : sheetOf(people, card.id);
                if (p != null) {
                    named.add(p);
                    foes.add(CultivationRules.bp(p, ageYears(p, today, null)));
                }
            }
        }
        int unnamed = (f.against() == null ? 0 : f.against().size()) - named.size();
        if (unnamed > 0) {
            int[] rs = CultivationRules.parseRealm(f.realmOfUnnamed());
            if (rs == null) rs = new int[]{Math.max(1, h.realmNow()), Math.max(1, h.stageNow())};
            for (int i = 0; i < unnamed; i++) foes.add(CultivationRules.typicalBp(rs[0], rs[1]));
        }
        if (foes.isEmpty()) return new Object[]{h};
        List<String> trumps = new ArrayList<>();
        if (used != null) for (Thing t : used) {
            Item i = t.name() == null ? null : itemNamed(h.itemsOrEmpty(), t.name());
            if (i != null && i.kind() != null && (i.kind().startsWith("talisman") || i.kind().equals("pill:fight"))) trumps.add(i.name());
        }
        double heroBp = CultivationRules.bp(h, ageYears(h, today, c)) * Math.max(0.1, 1 + CultivationEffects.mod(c, "bp", today))
                * trumpFactor(h, trumps);
        double foeBp = CultivationRules.sideBp(foes);
        Outcome o = CultivationRules.fight(heroBp, foeBp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
        String result = f.result() == null ? "" : f.result().toLowerCase(Locale.ROOT);
        // An Even fight the story won on his plan stands when the tactics roll wins too (the player, 1 Dec: two outcomes)
        boolean byPlan = false;
        if (o.band() == Band.EVEN && !o.won() && result.startsWith("won")) {
            Outcome planned = CultivationRules.withTactics(heroBp, foeBp, rolls.win(), rolls.wound(), CultivationRules.woundReduction(h));
            if (planned.won()) {
                o = planned;
                byPlan = true;
            }
        }
        double wound = o.heroWound();
        // Getting away: one blow on the way out
        if (result.startsWith("fled") || result.startsWith("stopp")) wound = Math.min(wound, o.band().woundLow * 0.5);
        // What the replies of an open fight already dealt him
        wound = Math.max(0, wound - alreadyApplied);
        boolean storyWon = result.startsWith("won");
        if (storyWon != o.won() && !result.startsWith("fled") && !result.startsWith("stopp")) {
            log.warn("Story {}: the reply's fight result \"{}\" isn't the rolled one ({}, won {})", storyId, f.result(), o.band().label, o.won());
        }
        double newWound = Math.min(100, h.woundNow() + wound);
        String level = CultivationRules.woundLevel(newWound);
        // The Undying Body: once a realm, a death blow leaves him at 99
        if (newWound >= 100 && CultivationRules.physiqueIs(h, "undying") && !Integer.valueOf(h.realmNow()).equals(h.undyingUsedAt())) {
            newWound = 99;
            h = withUndying(h, h.realmNow());
            lines.add("The Undying Body kept him alive");
        }
        h = withWound(h, newWound);
        lines.add("Fight (" + o.band().label + ", ratio " + round2(foeBp <= 0 ? 0 : heroBp / foeBp) + "): " + (o.won() ? "won" : "lost")
                + (byPlan ? " on his plan" : "")
                + (result.isEmpty() ? "" : ", story: " + result) + "; wound +" + round1(wound) + " → " + round1(newWound) + " (" + level + ")");
        if (newWound >= 100) lines.add("He died of his wounds");
        // Foes' wounds, death and loot
        String fate = f.fate() == null ? "" : f.fate().toLowerCase(Locale.ROOT);
        for (Sheet p : named) {
            int i = people.indexOf(p);
            Sheet q = withWound(p, Math.min(100, p.woundNow() + o.foeWound()));
            if (fate.startsWith("kill")) q = withDead(q);
            people.set(i, q);
            if ((fate.startsWith("kill") || fate.startsWith("captur")) && o.won()) {
                Money got = CultivationRules.add(h.moneyOrZero(), p.moneyOrZero().copper(), p.moneyOrZero().silver(), p.moneyOrZero().gold(),
                        p.moneyOrZero().low(), p.moneyOrZero().mid(), p.moneyOrZero().high(), p.moneyOrZero().top());
                if (got != null && !p.moneyOrZero().equals(Money.ZERO)) {
                    lines.add("Took from " + p.name() + ": " + CultivationRules.moneyText(p.moneyOrZero()));
                    h = withMoney(h, got);
                    people.set(i, withMoney(people.get(i), Money.ZERO));
                }
            }
        }
        // The demonic path (§11): a kill feeds him 5% of a stage × (their BP ÷ his), at most 20%
        if (o.won() && fate.startsWith("kill") && "demonic".equalsIgnoreCase(h.path())) {
            double pct = CultivationStanding.devoured(heroBp, foeBp);
            if (pct > 0) {
                double[] a = CultivationRules.advance(h.realmNow(), h.stageNow(), h.progressNow(), pct);
                h = withRealm(h, (int) a[0], (int) a[1], a[2]);
                lines.add("Devoured the slain: +" + round1(pct) + "% of a stage");
            }
        }
        // Arts used in a real fight grow: 10 practice hours each, 20 in an even one
        if (f.artsUsed() != null) {
            double each = o.band() == Band.EVEN ? 20 : 10;
            List<Hours> hrs = f.artsUsed().stream().filter(a -> a != null && !a.isBlank()).map(a -> new Hours(a, each, null, null, null)).toList();
            h = practised(h, hrs, false, lines);
        }
        return new Object[]{h};
    }

    /** Hours on one art in his space, with no cap on the hours (a seclusion of study is long). */
    static Sheet practiseIn(Sheet h, String art, double hours, boolean study, List<String> lines) {
        return practised(h, List.of(new Hours(art, hours, null, null, null)), study, lines, CultivationSpace.MAX_HOURS);
    }

    private static Sheet practised(Sheet h, List<Hours> list, boolean study, List<String> lines) {
        return practised(h, list, study, lines, 24 * 30);
    }

    private static Sheet practised(Sheet h, List<Hours> list, boolean study, List<String> lines, double maxHours) {
        if (list == null) return h;
        List<Art> arts = new ArrayList<>(h.artsOrEmpty());
        for (Hours x : list) {
            if (x == null || x.art() == null || x.art().isBlank() || x.hours() == null || x.hours() <= 0) continue;
            double hrs = Math.min(x.hours(), maxHours);
            Art a = artNamed(arts, x.art());
            if (a == null) {
                if (!study) continue;
                // Studying a manual he holds, or one the story named: a new art, still being studied
                Item manual = itemNamed(h.itemsOrEmpty(), x.art());
                // Only a manual teaches an art (the 30 Nov QA made an art of a recipe)
                if (manual != null && manual.kind() != null && !manual.kind().startsWith("manual")) continue;
                if (x.art().trim().toLowerCase(Locale.ROOT).startsWith("recipe")) continue;
                Integer step = manual != null ? Integer.valueOf(manual.stepNow()) : CultivationRules.parseGrade(x.grade());
                a = new Art(x.art().trim(), typeOf(x.type()), x.element(), step == null ? 0 : step, 0, 0.0, 0.0, false);
                arts.add(a);
            }
            int i = arts.indexOf(a);
            if (a.masteryNow() == 0) {
                double need = CultivationRules.studyHours(a.stepNow(), h.physique());
                double studied = (a.studied() == null ? 0 : a.studied()) + hrs;
                if (studied >= need) {
                    arts.set(i, new Art(a.name(), a.type(), a.element(), a.step(), 1, 0.0, need, a.gift()));
                    lines.add("Learned " + a.name() + " (Initial)");
                } else {
                    arts.set(i, new Art(a.name(), a.type(), a.element(), a.step(), 0, 0.0, studied, a.gift()));
                    lines.add("Studied " + a.name() + " " + round1(hrs) + " h (" + round1(studied) + "/" + round1(need) + " h)");
                }
                continue;
            }
            int m = a.masteryNow();
            int top = CultivationRules.masteryCap(a, h);
            if (m >= 3 || m >= top) continue;
            double need = CultivationRules.masteryHours(a.stepNow(), m, h.physique());
            double pct = (a.toNext() == null ? 0 : a.toNext()) + hrs / need * 100;
            // The last tenth to Full needs a real fight or an insight, so practice alone stops at 90%
            if (m == 2 && !hasFight(lines) && pct > 90) pct = Math.max(a.toNext() == null ? 0 : a.toNext(), 90);
            if (pct >= 100) {
                arts.set(i, new Art(a.name(), a.type(), a.element(), a.step(), m + 1, 0.0, a.studied(), a.gift()));
                lines.add(a.name() + " reached " + CultivationRules.masteryName(m + 1));
            } else {
                arts.set(i, new Art(a.name(), a.type(), a.element(), a.step(), m, Math.round(pct * 10) / 10.0, a.studied(), a.gift()));
            }
        }
        return withArts(h, arts);
    }

    private static boolean hasFight(List<String> lines) {
        return lines.stream().anyMatch(l -> l.startsWith("Fight ("));
    }

    private static Sheet learned(Sheet h, Learned l, List<String> lines) {
        if (l == null || l.name() == null || l.name().isBlank()) return h;
        List<Art> arts = new ArrayList<>(h.artsOrEmpty());
        Art had = artNamed(arts, l.name());
        Integer step = CultivationRules.parseGrade(l.grade());
        if (had != null) {
            if (had.masteryNow() == 0) {
                arts.set(arts.indexOf(had), new Art(had.name(), had.type(), had.element(), had.step(), 1, 0.0, had.studied(), had.gift()));
                lines.add("Learned " + had.name() + " (Initial)");
            }
            return withArts(h, arts);
        }
        arts.add(new Art(l.name().trim(), typeOf(l.type()), l.element(), step == null ? CultivationRules.normStep(h.realmNow(), h.stageNow()) : step,
                1, 0.0, 0.0, false));
        lines.add("Learned " + l.name().trim() + " (Initial)");
        return withArts(h, arts);
    }

    private static Sheet used(Sheet h, Thing t, List<String> lines) {
        if (t == null || t.name() == null) return h;
        Item i = itemNamed(h.itemsOrEmpty(), t.name());
        if (i == null) return h;
        int n = Math.max(1, Math.min(i.countNow(), t.count() == null ? 1 : t.count()));
        for (int k = 0; k < n; k++) {
            String kind = i.kind() == null ? "" : i.kind();
            if (kind.equals("pill:healing")) {
                double heal = CultivationRules.healingPill(i.stepNow(), h.realmNow(), h.stageNow());
                double w = Math.max(0, h.woundNow() - heal);
                lines.add("Took " + i.name() + ": wound " + round1(h.woundNow()) + " → " + round1(w));
                h = withWound(h, w);
            } else if (kind.equals("pill:cultivation")) {
                int taken = h.pillsThisStage() == null ? 0 : h.pillsThisStage();
                double gain = CultivationRules.cultivationPill(i.stepNow(), h.realmNow(), h.stageNow(), taken,
                        CultivationRules.physiqueIs(h, "hundred poison"));
                double[] a = CultivationRules.advance(h.realmNow(), h.stageNow(), h.progressNow(), gain);
                lines.add("Took " + i.name() + ": +" + round1(gain) + "%");
                h = withRealm(h, (int) a[0], (int) a[1], a[2]);
                h = withPills(h, a[3] > 0 ? 0 : taken + 1);
            }
        }
        return withItems(h, takeItem(h.itemsOrEmpty(), i, n));
    }

    private static Sheet gained(Sheet h, Thing t, List<String> lines) {
        if (t == null || t.name() == null || t.name().isBlank()) return h;
        int n = Math.max(1, t.count() == null ? 1 : t.count());
        Integer step = CultivationRules.parseGrade(t.grade());
        String kind = kindOf(t.kind(), t.name());
        List<Item> items = new ArrayList<>(h.itemsOrEmpty());
        Item had = itemNamed(items, t.name());
        if (had != null) items.set(items.indexOf(had), new Item(had.name(), had.kind(), had.step(), had.quality(), had.countNow() + n));
        else items.add(new Item(t.name().trim(), kind, step == null ? CultivationRules.normStep(h.realmNow(), h.stageNow()) : step, null, n));
        lines.add("Got " + (n > 1 ? n + " × " : "") + t.name().trim());
        return withItems(h, items);
    }

    private static Sheet lost(Sheet h, Thing t, List<String> lines) {
        if (t == null || t.name() == null) return h;
        Item i = itemNamed(h.itemsOrEmpty(), t.name());
        if (i != null) {
            int n = Math.max(1, Math.min(i.countNow(), t.count() == null ? i.countNow() : t.count()));
            lines.add("Lost " + (n > 1 ? n + " × " : "") + i.name());
            return withItems(h, takeItem(h.itemsOrEmpty(), i, n));
        }
        // Gear he wore
        if (h.weapon() != null && same(h.weapon().name(), t.name())) {
            lines.add("Lost " + h.weapon().name());
            return withGear(h, null, h.armour(), h.accessoriesOrEmpty());
        }
        if (h.armour() != null && same(h.armour().name(), t.name())) {
            lines.add("Lost " + h.armour().name());
            return withGear(h, h.weapon(), null, h.accessoriesOrEmpty());
        }
        return h;
    }

    /** Gear put on: from what he carries, or new from the story; what it replaces goes back into his things. */
    private static Sheet equipped(Sheet h, Thing t, List<String> lines) {
        if (t == null || t.name() == null || t.name().isBlank()) return h;
        Item carried = itemNamed(h.itemsOrEmpty(), t.name());
        Integer step = carried != null ? Integer.valueOf(carried.stepNow()) : CultivationRules.parseGrade(t.grade());
        String slot = t.slot() == null ? "weapon" : t.slot().toLowerCase(Locale.ROOT);
        Gear g = new Gear(t.name().trim(), slot.startsWith("arm") ? "armour" : slot.startsWith("acc") || slot.startsWith("ring") ? "accessory" : "weapon",
                step == null ? CultivationRules.normStep(h.realmNow(), h.stageNow()) : step,
                t.name().toLowerCase(Locale.ROOT).contains("storage") ? "storage" : null);
        List<Item> items = carried == null ? new ArrayList<>(h.itemsOrEmpty()) : new ArrayList<>(takeItem(h.itemsOrEmpty(), carried, 1));
        Gear weapon = h.weapon(), armour = h.armour();
        List<Gear> acc = new ArrayList<>(h.accessoriesOrEmpty());
        Gear off = null;
        switch (g.slot()) {
            case "armour" -> {
                if (armour != null && same(armour.name(), g.name())) return h;
                off = armour;
                armour = g;
            }
            case "accessory" -> {
                if (acc.stream().anyMatch(a -> same(a.name(), g.name()))) return h;
                if (acc.size() >= 2) off = acc.remove(0);
                acc.add(g);
            }
            default -> {
                if (weapon != null && same(weapon.name(), g.name())) return h;
                off = weapon;
                weapon = g;
            }
        }
        if (off != null) items.add(new Item(off.name(), "gear", off.step(), null, 1));
        lines.add("Equipped " + g.name() + " (" + g.slot() + ", " + CultivationRules.gradeName(g.stepNow()) + ")");
        return withGear(withItems(h, items), weapon, armour, acc);
    }

    private static void seen(List<Sheet> people, PersonSeen p, List<StoryCast.Card> cards, Integer today) {
        if (p == null || p.name() == null) return;
        StoryCast.Card card = cardNamed(cards, p.name());
        if (card == null) return;
        Sheet s = sheetOf(people, card.id);
        int[] rs = CultivationRules.parseRealm(p.realm());
        if (s == null) {
            if (rs == null) return;
            s = typical(card, rs[0], rs[1], today, 16);
            people.add(s);
        } else if (rs != null && (rs[0] != s.realmNow() || rs[0] >= 1 && rs[1] != s.stageNow())) {
            people.set(people.indexOf(s), s = withRealm(s, rs[0], rs[1], 0));
        }
        int i = people.indexOf(s);
        String root = rootOf(p.root());
        if (p.root() != null && !p.root().isBlank()) s = new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), root, s.physique(),
                s.method(), s.methodStep(), s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(),
                s.wound(), s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
        if (p.arts() != null && !p.arts().isEmpty()) {
            int n = CultivationRules.normStep(s.realmNow(), s.stageNow());
            List<Art> arts = new ArrayList<>(s.artsOrEmpty().stream().filter(a -> !"their art".equals(a.name())).toList());
            for (String a : p.arts()) {
                if (a == null || a.isBlank() || artNamed(arts, a) != null) continue;
                Integer step = CultivationRules.parseGrade(a);
                arts.add(new Art(a.trim(), typeOf(a), null, step == null ? n : step, 2, 0.0, 0.0, false));
            }
            s = withArts(s, arts);
        }
        if (p.weapon() != null && !p.weapon().isBlank()) {
            Integer step = CultivationRules.parseGrade(p.weapon());
            s = withGear(s, new Gear(p.weapon().trim(), "weapon", step == null ? CultivationRules.normStep(s.realmNow(), s.stageNow()) : step, null),
                    s.armour(), s.accessoriesOrEmpty());
        }
        people.set(i, s);
    }

    // ----- /breakthrough: the realm gate, rolled by the code -----

    record Gate(CultState state, String text, boolean tried) {
    }

    static Gate breakthrough(long storyId, CultState c, String hero, Integer today, Random rnd) {
        Sheet h = c.hero();
        if (h.realmNow() == 0) return new Gate(c, "[System] " + hero + " hasn't entered Qi Condensation yet: the first step comes on its own once he senses Qi fully.", false);
        if (h.realmNow() >= CultivationRules.TOP_REALM && h.stageNow() >= 4)
            return new Gate(c, "[System] Tribulation Transcendence, peak: nothing above it can be reached yet.", false);
        if (!CultivationRules.atGate(h)) {
            return new Gate(c, "[System] Not at a realm gate: " + CultivationRules.realmName(h.realmNow(), h.stageNow()) + ", "
                    + round1(h.progressNow()) + "%. Stages inside a realm break through on their own; a realm breakthrough needs "
                    + "the peak of the realm at 100%.", false);
        }
        if (h.gateFrom() != null && today != null && today < h.gateFrom()) {
            return new Gate(c, "[System] His meridians are still recovering from the failed breakthrough: he can try again from "
                    + StoryServiceImpl.dateOfDay(h.gateFrom()) + ".", false);
        }
        if (h.woundNow() > 20) return new Gate(c, "[System] Too wounded to attempt a breakthrough (wound " + round1(h.woundNow()) + ", "
                + CultivationRules.woundLevel(h.woundNow()) + "). Heal first.", false);
        int to = h.realmNow() + 1;
        String pillName = CultivationRules.keyPill(to);
        Item pill = breakthroughPill(h, to);
        int chance = CultivationRules.gateChance(h, pill != null, false);
        List<Item> items = pill == null ? h.itemsOrEmpty() : takeItem(h.itemsOrEmpty(), pill, 1);
        h = withItems(h, items);
        StringBuilder t = new StringBuilder("[System] Realm breakthrough: " + CultivationRules.REALMS[h.realmNow()] + " → "
                + CultivationRules.REALMS[to] + "\nChance: " + chance + "%" + (pill == null ? " (no " + pillName + ")" : " (" + pill.name() + " taken, +30%)"));
        boolean passed = rnd.nextInt(100) < chance;
        List<String> lines = new ArrayList<>();
        if (!passed) {
            double w = Math.min(99, h.woundNow() + 30);
            h = withWound(withRealm(h, h.realmNow(), h.stageNow(), 70), w);
            h = withGateFrom(h, today == null ? null : today + 90);
            t.append("\nResult: FAILED. Qi backlash: wound ").append(round1(w)).append(" (").append(CultivationRules.woundLevel(w))
                    .append("), progress back to 70%. Next attempt possible in 3 months.");
            lines.add("Realm breakthrough failed (" + chance + "%)");
        } else {
            Sheet after = withRealm(h, to, 1, 0);
            double bpAfter = CultivationRules.bp(after, ageYears(after, today, c));
            double survive = CultivationRules.tribulationSurvival(bpAfter, to, CultivationRules.physiqueIs(h, "thunder"));
            if (to >= 3) {
                double power = CultivationRules.baseBp(to, 1) * (CultivationRules.physiqueIs(h, "thunder") ? 0.7 : 1);
                t.append("\nThe breakthrough holds, and the heavens answer: TRIBULATION. Lightning ").append(Math.round(power))
                        .append(" against his ").append(Math.round(bpAfter)).append(" (survival ").append(Math.round(survive * 100)).append("%).");
            }
            if (to < 3 || rnd.nextDouble() < survive) {
                h = withPills(after, 0);
                t.append("\nResult: SUCCESS. ").append(hero).append(" enters ").append(CultivationRules.realmName(to, 1))
                        .append(". Battle prowess ").append(Math.round(bpAfter)).append(". Lifespan ").append(CultivationRules.lifespan(to)).append(" years.");
                lines.add("Realm breakthrough: " + CultivationRules.realmName(to, 1));
            } else {
                double r = bpAfter / (CultivationRules.baseBp(to, 1) * (CultivationRules.physiqueIs(h, "thunder") ? 0.7 : 1));
                double w = r < 0.8 ? 100 : Math.min(99, h.woundNow() + 60 + rnd.nextInt(31));
                if (w >= 100 && CultivationRules.physiqueIs(h, "undying") && !Integer.valueOf(h.realmNow()).equals(h.undyingUsedAt())) {
                    w = 99;
                    h = withUndying(h, h.realmNow());
                    t.append("\nThe Undying Body refuses death.");
                }
                h = withWound(withRealm(h, h.realmNow(), h.stageNow(), 70), w);
                h = withGateFrom(h, today == null ? null : today + 90);
                t.append("\nResult: the tribulation broke him. Wound ").append(round1(w)).append(" (").append(CultivationRules.woundLevel(w))
                        .append(")").append(w >= 100 ? ": he dies under the lightning." : ", the breakthrough is lost; progress back to 70%.");
                lines.add("Tribulation failed: wound " + round1(w));
            }
        }
        List<String> logs = new ArrayList<>(c.logOrEmpty());
        String stamp = today == null ? "" : StoryServiceImpl.dateOfDay(today) + " " + clockText(c.minuteNow()) + " ";
        for (String l : lines) logs.add(stamp + l);
        log.info("Story {}: /breakthrough: {}", storyId, lines);
        return new Gate(new CultState(h, c.people(), c.minute(), c.startAgeDays(), c.grownDay(), tail(logs, LOG_KEPT), c.news(), c.fight(), c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost()), t.toString(), true);
    }

    // ----- The panel -----

    static CultView view(CultState c, Integer today, String date) {
        return view(c, today, date, List.of(), null);
    }

    static CultView view(CultState c, Integer today, String date, List<StoryCast.Card> cards,
                         com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters chapters) {
        return view(0L, c, today, date, cards, chapters);
    }

    static CultView view(long storyId, CultState c, Integer today, String date, List<StoryCast.Card> cards,
                         com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.Chapters chapters) {
        Sheet h = c.hero();
        double age = ageYears(h, today, c);
        // With his blessings and conditions (the 30 Nov test: Widened Meridians wasn't in the rate shown)
        double speedMod = Math.max(0.1, 1 + CultivationEffects.mod(c, "speed", today));
        // The clock, for the Star Body (its night hours)
        int now = c.minuteNow();
        // The spirit stones set out in the place he is in (none elsewhere)
        var whereIn = c.visiting() != null && c.visiting().insideNow() ? c.visiting() : c.space() != null && c.space().insideNow() ? c.space() : null;
        String whereName = whereIn == null ? null : whereIn.name();
        double boostHere = whereName == null ? 0 : c.boostAt(whereName);
        String stoneHere = whereName == null ? null : CultivationRules.bestStone(c, whereName);
        double stoneNow = stoneHere == null ? 1 : 1 + CultivationRules.stoneBonus(stoneHere);
        double starNow = CultivationRules.starFactor(h, now, 0, 24);
        double perHourNow = CultivationRules.speed(h, 1, starNow) * CultivationRules.ageFactor(age);
        double rate = 100.0 / CultivationRules.qiNeeded(h.realmNow()) * perHourNow * speedMod;
        double toNext = h.realmNow() >= 1 && CultivationRules.atGate(h) ? 0
                : CultivationRules.hoursFor(h, 1, age, CultivationRules.qiToNext(h) / speedMod, CultivationRules.dailyCap(age, h.realmNow()),
                CultivationRules.starFactor(h, now, 24 * 30, CultivationRules.dailyCap(age, h.realmNow())));
        List<String> arts = h.artsOrEmpty().stream().map(a -> artLine(a, h.realmNow(), h) + sig(c, a.name())).toList();
        List<String> gear = new ArrayList<>();
        if (h.weapon() != null) gear.add("Weapon: " + h.weapon().name() + " (" + CultivationRules.gradeName(h.weapon().stepNow()) + ")" + sig(c, h.weapon().name()));
        if (h.armour() != null) gear.add("Armour: " + h.armour().name() + " (" + CultivationRules.gradeName(h.armour().stepNow()) + ")" + sig(c, h.armour().name()));
        for (Gear g : h.accessoriesOrEmpty()) gear.add("Accessory: " + g.name() + " (" + CultivationRules.gradeName(g.stepNow()) + (g.effect() == null ? "" : ", " + g.effect()) + ")");
        String gate = CultivationRules.atGate(h) ? "At the gate to " + CultivationRules.REALMS[h.realmNow() + 1] + ": "
                + CultivationRules.gateChance(h, breakthroughPill(h, h.realmNow() + 1) != null, false) + "% (/breakthrough)" : null;
        // After a failed attempt his meridians need their months (the 1 Dec QA: the card said "/breakthrough" through the lock)
        if (gate != null && h.gateFrom() != null && today != null && today < h.gateFrom()) {
            gate = gate.replace("(/breakthrough)", "(his meridians recover first: from " + StoryServiceImpl.dateOfDay(h.gateFrom()) + ")");
        }
        HeroView hv = new HeroView(h.name(), CultivationRules.realmName(h.realmNow(), h.stageNow()), round1(h.progressNow()),
                Math.round(CultivationRules.bp(h, age) * Math.max(0.1, 1 + CultivationEffects.mod(c, "bp", today))), round1(h.woundNow()),
                CultivationRules.woundLevel(h.woundNow()), ageText(age),
                CultivationRules.lifespan(h.realmNow()), rootHidden(c) ? "untested" : rootName(h.root()), CultivationRules.physiqueText(h.physique()),
                h.method() == null ? "none" : h.method() + " (" + CultivationRules.gradeName(h.methodStep() == null ? 0 : h.methodStep()) + ")",
                Math.round(rate * 100000) / 100000.0, Math.round(toNext), Math.round(CultivationRules.healPerHour(h, 1) * 1000) / 1000.0,
                arts, gear, h.itemsOrEmpty().stream().map(i -> itemLine(i) + sig(c, i.name())).toList(), CultivationRules.moneyText(h.moneyOrZero()),
                h.lasting() == null ? List.of() : h.lasting(), limits(h).isEmpty() ? List.of() : List.of(limits(h).split("; ")), gate,
                Math.round(h.progressNow() / 100 * CultivationRules.qiNeeded(h.realmNow())), Math.round(CultivationRules.qiNeeded(h.realmNow())),
                Math.round(perHourNow * speedMod * stoneNow * 1000) / 1000.0,
                qiSteps(c, h, age, today, speedMod, now, boostHere, stoneHere), whereName == null ? null : boostHere,
                CultivationRules.stonesPerDay(h.realmNow()) < 0 ? null : CultivationRules.stonesPerDay(h.realmNow()));
        List<PersonView> people = new ArrayList<>();
        for (Sheet p : c.peopleOrEmpty()) {
            boolean sensed = senses(h, p);
            StoryCast.Card pc = cards == null || p.cardId() == null ? null : cards.stream().filter(k -> p.cardId().equals(k.id)).findFirst().orElse(null);
            String wealth = pc == null || pc.wealthTier == null ? null : CultivationWealth.word(CultivationWealth.total(p, pc));
            people.add(new PersonView(p.cardId(), p.name(), sensed ? CultivationRules.realmName(p.realmNow(), p.stageNow()) : "unfathomable",
                    sensed ? "~" + Math.round(CultivationRules.typicalBp(p.realmNow(), Math.max(1, p.stageNow()))) : "?",
                    p.woundNow() > 0 ? CultivationRules.woundLevel(p.woundNow()) : null, Boolean.TRUE.equals(p.dead()), wealth));
        }
        // His home with its people's cards bound, so a host shown by a label ("his father", a name not heard yet) is still its
        // owner (the 1 Dec QA: a new game's farmhouse was offered as a guest's visit, with no Enter)
        boolean home = CultivationSpace.atHome(c.space() == null || cards == null || cards.isEmpty() ? c
                : c.withSpace(CultivationSpace.withCards(c.space(), cards)), today);
        return new CultView((date == null ? "" : date + " · ") + clockText(c.minuteNow()), hv, people, c.logOrEmpty(),
                c.space() == null ? null : CultivationSpace.view(storyId, c, cards, today, chapters, null),
                c.here() != null ? null : CultivationCraft.market(storyId, h, today),
                // Never a guest at his own family's: a household host is home (the 1 Dec QA)
                !home && c.here() == null && c.at() != null && CultivationSpace.personHost(c.at().host(), c.at().hostCardId()) && today != null && c.at().day() != null && today - c.at().day() <= 1
                        && !CultivationSpace.household(c.space(), cards, c.at().hostCardId())
                        ? (c.at().place() != null && !c.at().place().isBlank() ? c.at().place() : c.at().host() + "'s home") : null,
                effectsView(c, today)).withCanEnter(home ? c.space().name() : null);
    }

    static com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.EffectsView effectsView(CultState c, Integer today) {
        com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Fx fx = c.fxOrEmpty();
        List<String> conditions = new ArrayList<>();
        for (var k : fx.conditionsOrEmpty()) {
            if (k.untilDay() != null && today != null && today > k.untilDay()) continue;
            conditions.add(CultivationEffects.blessing(k) ? "✨ " + k.name() + (k.untilDay() == null ? " (lasting blessing)"
                    : " (until " + StoryServiceImpl.dateOfDay(k.untilDay()) + ")")
                    : k.name() + (k.untilDay() == null ? " (until cured" + (k.cure() == null ? "" : ": " + k.cure()) + ")"
                    : " (until " + StoryServiceImpl.dateOfDay(k.untilDay()) + ")"));
        }
        List<String> facts = fx.factsOrEmpty().stream().map(f -> (f.day() == null ? "" : StoryServiceImpl.dateOfDay(f.day()) + ": ") + f.what()).toList();
        return new com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.EffectsView(conditions,
                fx.sect() == null ? null : fx.sect() + (fx.rank() == null ? "" : ", " + fx.rank() + " disciple"), facts, fx.ended(),
                fx.undoOrEmpty().size(), CultivationEffects.yearsLeft(c, today), undoLast(fx.undoOrEmpty()));
    }

    /** The Qi-an-hour working, for the player: his factors, his blessings and conditions, the result before the place. */
    static List<String> qiSteps(CultState c, Sheet h, double age, Integer today, double speedMod, int minute) {
        return qiSteps(c, h, age, today, speedMod, minute, 0, null);
    }

    static List<String> qiSteps(CultState c, Sheet h, double age, Integer today, double speedMod, int minute, double boostHere, String stone) {
        List<String> out = new ArrayList<>(CultivationRules.qiSteps(h, age, minute));
        if (rootHidden(c)) out.replaceAll(s -> s.startsWith("Root: ") ? "Root: untested (it counts all the same; a test will tell)" : s);
        double named = 0;
        for (var k : c.fxOrEmpty().conditionsOrEmpty()) {
            if (k.untilDay() != null && today != null && today > k.untilDay()) continue;
            double v = 0;
            if (k.mods() != null) for (var m : k.mods()) if ("speed".equals(m.stat()) && m.value() != null) v += m.value();
            if (v == 0) continue;
            named += v;
            out.add(k.name() + ": " + (v > 0 ? "+" : "") + Math.round(v * 100) + "%");
        }
        double rest = (speedMod - 1) - named;
        if (Math.abs(rest) >= 0.005) out.add("Things he carries: " + (rest > 0 ? "+" : "") + Math.round(rest * 100) + "%");
        double stoneX = stone == null ? 1 : 1 + CultivationRules.stoneBonus(stone);
        if (stone != null) {
            out.add("Spirit stones set out here (" + stone + "-grade, used first): ×" + stoneX + " (" + Math.round(boostHere * 10) / 10.0
                    + " h left here, used only while he meditates here)");
        }
        out.add("= " + Math.round(CultivationRules.qiPerHourAt(h, 1, age, minute) * speedMod * stoneX * 1000) / 1000.0
                + " Qi an hour now (" + clockText(minute) + "), before the place");
        double need = CultivationRules.qiNeeded(h.realmNow());
        out.add("A stage of " + CultivationRules.REALMS[Math.max(0, Math.min(CultivationRules.REALMS.length - 1, h.realmNow()))] + " needs "
                + Math.round(need) + " Qi; he meditates at most " + Math.round(CultivationRules.dailyCap(age, h.realmNow())) + " h a day at his age");
        return out;
    }

    /** What the Undo button would undo (the 30 Nov QA: a bare count hid that it would undo a breakthrough). */
    static String undoLast(List<String> undo) {
        if (undo.isEmpty()) return null;
        String last = undo.get(undo.size() - 1);
        int cut = last.indexOf('\n');
        String head = cut < 0 ? last : last.substring(0, cut);
        int tab = head.indexOf('\t');
        return tab < 0 ? null : head.substring(tab + 1);
    }

    /**
     * The status card follows the code's sheet, so everything that reads it (the memory, /stat, the panel's sheet) sees the
     * real realm, money, things, arts and wounds; places stay as the story kept them.
     */
    static com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields statusOf(
            com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields card, CultState c, Integer today) {
        Sheet h = c.hero();
        List<String> injuries = new ArrayList<>();
        if (h.woundNow() > 0) injuries.add("Wound " + round1(h.woundNow()) + " (" + CultivationRules.woundLevel(h.woundNow()) + ")");
        if (h.lasting() != null) injuries.addAll(h.lasting());
        List<String> items = new ArrayList<>(h.itemsOrEmpty().stream().map(i -> itemLine(i) + sig(c, i.name())).toList());
        String gear = gearLine(h);
        if (!gear.isEmpty()) items.add(0, "Wearing: " + gear);
        List<String> arts = new ArrayList<>();
        if (h.method() != null) arts.add(h.method() + " (cultivation method, " + CultivationRules.gradeName(h.methodStep() == null ? 0 : h.methodStep()) + ")");
        arts.addAll(h.artsOrEmpty().stream().map(a -> artLine(a, h.realmNow(), h) + sig(c, a.name())).toList());
        String power = "Battle prowess " + Math.round(CultivationRules.bp(h, ageYears(h, today, c))) + "; " + round1(h.progressNow())
                + "% of the stage; " + (rootHidden(c) ? "spiritual root untested" : rootName(h.root()))
                + (h.physique() == null ? "" : "; " + CultivationRules.physiqueText(h.physique()));
        return new com.cerouno.mythrift.games.ng.dto.custom.StoryDtos.StatusFields(CultivationRules.moneyText(h.moneyOrZero()), items,
                injuries, CultivationRules.realmName(h.realmNow(), h.stageNow()), power, arts, card == null ? null : card.places());
    }

    // ----- Lines -----

    /** An art's or a thing's signature, " ✦ +10% battle prowess", or nothing. */
    static String sig(CultState c, String name) {
        var mods = name == null ? null : c.fxOrEmpty().itemModsOrEmpty().get(name);
        return mods == null || mods.isEmpty() ? "" : " ✦ " + CultivationEffects.modsText(mods);
    }

    static String artLine(Art a, int realm) {
        return artLine(a, realm, null);
    }

    /** With his sheet: an element his root doesn't carry holds the art at Medium, and it says so. */
    static String artLine(Art a, int realm, Sheet h) {
        String m = CultivationRules.masteryName(a.masteryNow());
        boolean wrongElement = h != null && !Boolean.TRUE.equals(a.gift()) && !CultivationRules.elementFits(a.element(), h.root(), h.physique());
        String cap = a.masteryNow() > 0 && CultivationRules.masteryCap(a, realm) < 3 ? ", held at Medium until "
                + CultivationRules.REALMS[CultivationRules.requiredRealm(a.stepNow())]
                : a.masteryNow() > 0 && wrongElement ? ", held at Medium: his root doesn't carry " + a.element() : "";
        String el = a.element() == null || a.element().isBlank() || a.element().equalsIgnoreCase("none") ? "" : a.element() + " ";
        return a.name() + " (" + el + (a.type() == null ? "attack" : a.type()) + ", " + CultivationRules.gradeName(a.stepNow()) + ", " + m
                + (a.masteryNow() > 0 && a.masteryNow() < 3 && a.toNext() != null && a.toNext() > 0 ? " " + round1(a.toNext()) + "%" : "")
                + (a.masteryNow() == 0 && a.studied() != null ? " " + round1(a.studied()) + " h" : "") + cap + ")";
    }

    private static String gearLine(Sheet h) {
        List<String> g = new ArrayList<>();
        if (h.weapon() != null) g.add(h.weapon().name() + " (weapon, " + CultivationRules.gradeName(h.weapon().stepNow()) + ")");
        if (h.armour() != null) g.add(h.armour().name() + " (armour, " + CultivationRules.gradeName(h.armour().stepNow()) + ")");
        for (Gear a : h.accessoriesOrEmpty()) g.add(a.name() + " (accessory, " + CultivationRules.gradeName(a.stepNow()) + ")");
        return String.join("; ", g);
    }

    static String itemLine(Item i) {
        String k = i.kind() == null ? "other" : i.kind();
        boolean graded = k.startsWith("pill") || k.startsWith("talisman") || k.startsWith("manual") || k.startsWith("recipe")
                || k.startsWith("gear") || k.startsWith("material");
        return (i.countNow() > 1 ? i.countNow() + " × " : "") + i.name()
                + (graded ? " (" + CultivationRules.gradeName(i.stepNow()) + " " + k + ")" : "");
    }

    /**
     * What a young body can do, for the narrator (the 30 Nov playtest: a newborn "stepped out into the courtyard" on his
     * own feet and staggered toward the market). Null from 6.
     */
    static String body(double years) {
        if (years < 1) return "a baby: he can't stand, walk, crawl far or talk; he lies, cries, grips, turns his head and watches. "
                + "His adult mind thinks, but his body can't act on it. Wherever he goes, someone carries him; what he tries "
                + "beyond that fails as a baby's would, and the story plays the failure, not the deed";
        if (years < 3) return "a toddler: he totters a few steps, falls often, says single words; he is never let out alone and is "
                + "carried anywhere far";
        if (years < 6) return "a small child: he walks and talks like one, tires fast, and is kept close to home by the adults";
        return null;
    }

    static String ageText(double years) {
        if (years < 1) return Math.round(years * 12) + " months";
        return (int) years + "";
    }

    static String rootName(String root) {
        if (root == null) return "unknown";
        if (root.startsWith("variant:")) return root.substring(8) + " variant root (heaven grade)";
        if (root.startsWith("genius:")) return "single " + root.substring(7) + " root (genius)";
        if (root.equals("trash")) return "five-element mixed root (trash)";
        if (root.equals("average")) return "three-element root (average)";
        return root;
    }

    /** A root as the code keeps it, from what the story or a picker says. */
    static String rootOf(String text) {
        if (text == null || text.isBlank()) return "average";
        String t = text.toLowerCase(Locale.ROOT).trim();
        if (t.startsWith("variant:") || t.startsWith("genius:") || t.equals("trash") || t.equals("average")) return t;
        for (String v : List.of("thunder", "lightning", "ice", "wind", "space", "time", "darkness", "dark", "light")) {
            if (t.contains(v)) return "variant:" + (v.equals("lightning") ? "thunder" : v.equals("dark") ? "darkness" : v);
        }
        if (t.contains("trash") || t.contains("five") || t.contains("mixed")) return "trash";
        for (String e : List.of("metal", "wood", "water", "fire", "earth")) {
            if (t.contains(e) && (t.contains("single") || t.contains("genius") || t.contains("pure"))) return "genius:" + e;
        }
        return "average";
    }

    static String typeOf(String text) {
        if (text == null) return "attack";
        String t = text.toLowerCase(Locale.ROOT);
        if (t.contains("movement") || t.contains("step") || t.contains("flight") || t.contains("escape")) return "movement";
        if (t.contains("defen") || t.contains("shield") || t.contains("guard") || t.contains("iron body")) return "defence";
        if (t.contains("support") || t.contains("heal") || t.contains("sens") || t.contains("conceal") || t.contains("hid")) return "support";
        return "attack";
    }

    static String kindOf(String kind, String name) {
        String k = kind == null ? "" : kind.toLowerCase(Locale.ROOT);
        String n = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (k.startsWith("pill:")) return k;
        // A recipe or manual is named for what it teaches ("Recipe: Qi Gathering Pill"), so it is read first (30 Nov test)
        if (k.contains("recipe") || n.startsWith("recipe")) return "recipe";
        if (k.contains("manual") || n.startsWith("manual")) return "manual";
        if (k.contains("pill") || n.contains("pill") || n.contains("elixir")) {
            if (k.contains("heal") || n.contains("heal") || n.contains("recover") || n.contains("mend")) return "pill:healing";
            if (k.contains("break") || n.contains("foundation establishment pill") || n.contains("core condensing") || n.contains("breakthrough")) return "pill:breakthrough";
            if (k.contains("fight") || k.contains("battle") || n.contains("berserk") || n.contains("blood burning") || n.contains("rage")) return "pill:fight";
            return "pill:cultivation";
        }
        if (k.contains("talisman") || n.contains("talisman")) return "talisman";
        if (k.contains("manual") || n.contains("manual") || n.contains("scripture") || n.contains("jade slip") || n.contains("sutra")) return "manual";
        if (k.contains("recipe")) return "recipe";
        if (k.contains("gear") || k.contains("weapon") || k.contains("armour") || k.contains("armor")) return "gear";
        if (k.contains("material") || k.contains("herb") || k.contains("ore")) return "material";
        return k.isEmpty() ? "other" : k;
    }

    // ----- Small helpers -----

    static StoryCast.Card cardNamed(List<StoryCast.Card> cards, String who) {
        if (who == null || who.isBlank()) return null;
        String key = who.trim().toLowerCase(Locale.ROOT);
        for (StoryCast.Card c : cards) if (c.name != null && c.name.trim().equalsIgnoreCase(key)) return c;
        List<StoryCast.Card> holding = cards.stream().filter(c -> c.name != null && (c.name.toLowerCase(Locale.ROOT).contains(key)
                || key.contains(c.name.toLowerCase(Locale.ROOT)))).toList();
        return holding.size() == 1 ? holding.get(0) : null;
    }

    static Art artNamed(List<Art> arts, String name) {
        for (Art a : arts) if (same(a.name(), name)) return a;
        return null;
    }

    static Item itemNamed(List<Item> items, String name) {
        for (Item i : items) if (same(i.name(), name)) return i;
        String key = name == null ? "" : name.toLowerCase(Locale.ROOT).trim();
        List<Item> holding = items.stream().filter(i -> i.name() != null && !key.isEmpty() && (i.name().toLowerCase(Locale.ROOT).contains(key)
                || key.contains(i.name().toLowerCase(Locale.ROOT)))).toList();
        return holding.size() == 1 ? holding.get(0) : null;
    }

    private static List<Item> takeItem(List<Item> items, Item i, int n) {
        List<Item> out = new ArrayList<>();
        for (Item x : items) {
            if (x != i) out.add(x);
            else if (x.countNow() > n) out.add(new Item(x.name(), x.kind(), x.step(), x.quality(), x.countNow() - n));
        }
        return out;
    }

    static boolean same(String a, String b) {
        return a != null && b != null && a.trim().equalsIgnoreCase(b.trim());
    }

    private static <T> List<T> tail(List<T> list, int n) {
        return list.size() <= n ? list : new ArrayList<>(list.subList(list.size() - n, list.size()));
    }

    private static Integer firstNumber(String text) {
        if (text == null) return null;
        Matcher m = Pattern.compile("(\\d{1,5})").matcher(text);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }

    private static long lng(Long v) {
        return v == null ? 0 : v;
    }

    private static String nonNull(String s) {
        return s == null ? "" : s;
    }

    private static String str(Object o) {
        if (o == null) return null;
        String s = o.toString().trim();
        return s.isEmpty() ? null : s;
    }

    private static int intOf(Object o, int dflt) {
        if (o instanceof Number n) return n.intValue();
        try {
            return o == null ? dflt : Integer.parseInt(o.toString().trim());
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    private static double numOf(Object o, double dflt) {
        if (o instanceof Number n) return n.doubleValue();
        try {
            return o == null ? dflt : Double.parseDouble(o.toString().trim());
        } catch (NumberFormatException e) {
            return dflt;
        }
    }

    private static long longOf(Object o) {
        if (o instanceof Number n) return n.longValue();
        try {
            return o == null ? 0 : Long.parseLong(o.toString().trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    // ----- Copies with one thing changed -----

    static CultState withHero(CultState c, Sheet h) {
        return new CultState(h, c.people(), c.minute(), c.startAgeDays(), c.grownDay(), c.log(), c.news(), c.fight(), c.space(), c.visiting(), c.at(), c.settings(), c.inbox(), c.fx(), c.boost());
    }

    static Sheet withRealm(Sheet s, int realm, int stage, double progress) {
        return new Sheet(s.cardId(), s.name(), realm, stage, progress, s.root(), s.physique(), s.method(), s.methodStep(), s.path(),
                s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(), s.lasting(),
                s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withWound(Sheet s, double wound) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(),
                Math.round(Math.max(0, wound) * 10) / 10.0, s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withArts(Sheet s, List<Art> arts) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), List.copyOf(arts), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withItems(Sheet s, List<Item> items) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), List.copyOf(items), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withMoney(Sheet s, Money m) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), m, s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withGear(Sheet s, Gear weapon, Gear armour, List<Gear> accessories) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), weapon, armour, List.copyOf(accessories), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withPills(Sheet s, int n) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), n, s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withGateFrom(Sheet s, Integer day) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), day, s.dead(), s.undyingUsedAt());
    }

    static Sheet withDead(Sheet s) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), true, s.undyingUsedAt());
    }

    static Sheet withBorn(Sheet s, int day) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), day, s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), s.undyingUsedAt());
    }

    static Sheet withUndying(Sheet s, int realm) {
        return new Sheet(s.cardId(), s.name(), s.realm(), s.stage(), s.progress(), s.root(), s.physique(), s.method(), s.methodStep(),
                s.path(), s.heartMarks(), s.bornDay(), s.arts(), s.weapon(), s.armour(), s.accessories(), s.items(), s.wound(),
                s.lasting(), s.money(), s.crafts(), s.pillsThisStage(), s.gateFrom(), s.dead(), realm);
    }

    /** For logging and tests: a state as JSON. */
    static String json(CultState c) {
        return GameDefs.write(c);
    }
}
