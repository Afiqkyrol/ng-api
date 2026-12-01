package com.cerouno.mythrift.games.ng.dto.custom;

import java.util.List;
import java.util.Map;

/**
 * A Cultivation Life game's numbers, kept by the code, never by the AI (docs/games/cultivation/01-design.md). They live in
 * the story's ledger, so every message's snapshot holds them and a rewind undoes them.
 */
public final class CultivationDtos {

    private CultivationDtos() {
    }

    /**
     * The game's stats: the hero's sheet, the sheets of carded people (by card id), the minute of the day (the date itself
     * is the ledger's today), the hero's age in days when the game began (the birth day is set once the date is known),
     * the last day the people were grown to, the log of what the code did, and news for the narrator to bring in once
     * (someone who died of old age).
     */
    /**
     * boost: by place and grade of stone ("the cliff cave#mid"), the hours of spirit-stone meditation he paid for there and
     * hasn't used yet; it works only in that place (the player, 1 Dec).
     */
    public record CultState(Sheet hero, List<Sheet> people, Integer minute, Integer startAgeDays, Integer grownDay,
                            List<String> log, List<String> news, OpenFight fight, Space space, Space visiting, Where at,
                            Map<String, Boolean> settings, List<InboxItem> inbox, Fx fx, Map<String, Double> boost) {
        public CultState(Sheet hero, List<Sheet> people, Integer minute, Integer startAgeDays, Integer grownDay,
                         List<String> log, List<String> news, OpenFight fight, Space space, Space visiting, Where at,
                         Map<String, Boolean> settings, List<InboxItem> inbox, Fx fx) {
            this(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, settings, inbox, fx, null);
        }

        /** The boost hours left in this place, of every grade of stone. */
        public double boostAt(String place) {
            if (boost == null || place == null) return 0;
            String key = place.trim().toLowerCase(java.util.Locale.ROOT) + "#";
            return boost.entrySet().stream().filter(e -> e.getKey().startsWith(key)).mapToDouble(e -> Math.max(0, e.getValue())).sum();
        }

        /** The boost hours left in this place of one grade of stone (low, mid, high, top). */
        public double boostAt(String place, String grade) {
            if (boost == null || place == null) return 0;
            Double h = boost.get(place.trim().toLowerCase(java.util.Locale.ROOT) + "#" + grade);
            return h == null ? 0 : Math.max(0, h);
        }

        /** This place's hours of one grade set to hours (none left: dropped). */
        public CultState withBoost(String place, String grade, double hours) {
            java.util.Map<String, Double> m = new java.util.HashMap<>(boost == null ? Map.of() : boost);
            String key = place.trim().toLowerCase(java.util.Locale.ROOT) + "#" + grade;
            if (hours <= 0.001) m.remove(key);
            else m.put(key, Math.round(hours * 100) / 100.0);
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, settings, inbox, fx,
                    Map.copyOf(m));
        }

        /** Every grade of this place's stones gone (sold, left). */
        public CultState withoutBoost(String place) {
            if (boost == null || place == null) return this;
            String key = place.trim().toLowerCase(java.util.Locale.ROOT) + "#";
            java.util.Map<String, Double> m = new java.util.HashMap<>(boost);
            m.keySet().removeIf(k -> k.startsWith(key));
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, settings, inbox, fx,
                    Map.copyOf(m));
        }

        public CultState withSpace(Space s) {
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, s, visiting, at, settings, inbox, fx, boost);
        }

        /** Someone else's place he is visiting as a guest, or none. */
        public CultState withVisiting(Space v) {
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, v, at, settings, inbox, fx, boost);
        }

        public CultState withAt(Where w) {
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, w, settings, inbox, fx, boost);
        }

        public CultState withSettings(Map<String, Boolean> s) {
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, s, inbox, fx, boost);
        }

        public CultState withInbox(List<InboxItem> i) {
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, settings, i, fx, boost);
        }

        public CultState withFx(Fx f) {
            return new CultState(hero, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, settings, inbox, f, boost);
        }

        public CultState withHero(Sheet h) {
            return new CultState(h, people, minute, startAgeDays, grownDay, log, news, fight, space, visiting, at, settings, inbox, fx, boost);
        }

        public Fx fxOrEmpty() {
            return fx == null ? Fx.EMPTY : fx;
        }

        public List<InboxItem> inboxOrEmpty() {
            return inbox == null ? List.of() : inbox;
        }

        /** Whether this kind of event pauses what he is doing (visitors, deaths); on unless he turned it off. */
        public boolean interrupts(String kind) {
            return settings == null || !Boolean.FALSE.equals(settings.get(kind));
        }

        /** The place he is in now: a friend's he is visiting, else his own when he is inside it. */
        public Space here() {
            if (visiting != null && visiting.insideNow()) return visiting;
            return space != null && space.insideNow() ? space : null;
        }

        public List<String> newsOrEmpty() {
            return news == null ? List.of() : news;
        }

        public List<Sheet> peopleOrEmpty() {
            return people == null ? List.of() : people;
        }

        public List<String> logOrEmpty() {
            return log == null ? List.of() : log;
        }

        public int minuteNow() {
            return minute == null ? 8 * 60 : minute;
        }
    }

    /**
     * His personal space (docs/games/cultivation/01-design.md §9): always a whole place, never one room. kind: house, shelter,
     * courtyard, dorm, cave abode, …. owner: who owns it, by name or role ("his father"), null when it is his own; ownerCardId
     * once the owner's card is known. holding: dweller (lives in someone else's home), tenant or owner. tier 0–4; facilities by
     * name with levels 1–3 ("alchemy room", "meditation chamber", "gathering formation"); rooms: how many can live there.
     * residentRoles: who lives there by role, matched to cards as they appear; residents and guests: card ids. inside: he is in
     * it now. visit: what he did inside since he entered, for the narrator when he leaves; enteredDay: the day he went in.
     */
    /** claimed: a place he found and took, with no deed (the 1 Dec QA): it sells only for what he built there. */
    public record Space(String name, String kind, String owner, Long ownerCardId, String holding, Integer tier,
                        Map<String, Integer> facilities, Integer rooms, List<String> residentRoles, List<Long> residents,
                        List<Long> guests, Boolean inside, List<String> visit, Integer enteredDay, Boolean claimed,
                        List<String> aliases) {
        public Space(String name, String kind, String owner, Long ownerCardId, String holding, Integer tier,
                     Map<String, Integer> facilities, Integer rooms, List<String> residentRoles, List<Long> residents,
                     List<Long> guests, Boolean inside, List<String> visit, Integer enteredDay) {
            this(name, kind, owner, ownerCardId, holding, tier, facilities, rooms, residentRoles, residents, guests, inside, visit,
                    enteredDay, null, null);
        }

        public Space(String name, String kind, String owner, Long ownerCardId, String holding, Integer tier,
                     Map<String, Integer> facilities, Integer rooms, List<String> residentRoles, List<Long> residents,
                     List<Long> guests, Boolean inside, List<String> visit, Integer enteredDay, Boolean claimed) {
            this(name, kind, owner, ownerCardId, holding, tier, facilities, rooms, residentRoles, residents, guests, inside, visit,
                    enteredDay, claimed, null);
        }

        /** Other names the story has called this place by (the 1 Dec QA: "Lin Family Hut" for "the Lin farmhouse"). */
        public List<String> aliasesOrEmpty() {
            return aliases == null ? List.of() : aliases;
        }

        public Space withAlias(String alias) {
            if (alias == null || alias.isBlank() || alias.equalsIgnoreCase(name)) return this;
            List<String> all = new java.util.ArrayList<>(aliasesOrEmpty());
            if (all.stream().anyMatch(x -> x.equalsIgnoreCase(alias.trim()))) return this;
            all.add(alias.trim());
            while (all.size() > 6) all.remove(0);
            return new Space(name, kind, owner, ownerCardId, holding, tier, facilities, rooms, residentRoles, residents, guests, inside,
                    visit, enteredDay, claimed, List.copyOf(all));
        }

        public int tierNow() {
            return tier == null ? 0 : Math.max(0, Math.min(4, tier));
        }

        public boolean insideNow() {
            return Boolean.TRUE.equals(inside);
        }

        public Map<String, Integer> facilitiesOrEmpty() {
            return facilities == null ? Map.of() : facilities;
        }

        public List<Long> residentsOrEmpty() {
            return residents == null ? List.of() : residents;
        }

        public List<Long> guestsOrEmpty() {
            return guests == null ? List.of() : guests;
        }

        public List<String> visitOrEmpty() {
            return visit == null ? List.of() : visit;
        }

        public int facility(String name) {
            Integer v = facilitiesOrEmpty().get(name);
            return v == null ? 0 : v;
        }
    }

    /**
     * Story effects (docs/games/cultivation/01-design.md §20): what the story did that has no plain stat of its own.
     * closeness: by card id, −3 hostile … +3 family, master or Dao companion, as the memory step judges it. welcome: cards
     * he has invited to come by (permission, not a promise). facts: story facts no rule fits yet. conditions: on him.
     * itemMods: what special things do while he carries them; itemCures: the condition a thing cures when used. sect, rank
     * and stipendDay: his sect and the day its stipend was last paid. ended: why the game is over (his death), else null.
     * undo: the states before his last space actions (JSON, newest last). actions: space actions since the last story turn.
     */
    public record Fx(Map<Long, Integer> closeness, List<Long> welcome, List<Fact> facts, List<Condition> conditions,
                     Map<String, List<Mod>> itemMods, Map<String, String> itemCures, String sect, String rank, Integer stipendDay,
                     String ended, List<String> undo, Integer actions) {
        public static final Fx EMPTY = new Fx(Map.of(), List.of(), List.of(), List.of(), Map.of(), Map.of(), null, null, null, null, List.of(), 0);

        public Map<Long, Integer> closenessOrEmpty() {
            return closeness == null ? Map.of() : closeness;
        }

        public List<Long> welcomeOrEmpty() {
            return welcome == null ? List.of() : welcome;
        }

        public List<Fact> factsOrEmpty() {
            return facts == null ? List.of() : facts;
        }

        public List<Condition> conditionsOrEmpty() {
            return conditions == null ? List.of() : conditions;
        }

        public Map<String, List<Mod>> itemModsOrEmpty() {
            return itemMods == null ? Map.of() : itemMods;
        }

        public Map<String, String> itemCuresOrEmpty() {
            return itemCures == null ? Map.of() : itemCures;
        }

        public List<String> undoOrEmpty() {
            return undo == null ? List.of() : undo;
        }

        public int actionsNow() {
            return actions == null ? 0 : actions;
        }
    }

    /**
     * One building block of an effect. stat: bp, speed (cultivation), heal (healing), each a fraction (−0.2 = −20%); or
     * block:cultivate, block:craft, block:fight; conceal (hides his realm); sense (senses realms higher, value = realms).
     */
    public record Mod(String stat, Double value) {
    }

    /** Something on him: a poison, a curse, a seal, a blessing. untilDay: when it ends (null: until cured). cure: what cures it. */
    public record Condition(String name, List<Mod> mods, Integer untilDay, String cure) {
    }

    /** A story fact no rule fits yet: kept for the panel and the narrator, with no effect on numbers. */
    public record Fact(Integer day, String what, String why) {
    }

    /**
     * One change the exchange made (§20). type: progress, realm, root, physique, art, item, money, condition, home, sect,
     * relation, lifespan or fact. source: gift, reward, found, loot, teaching, treasure, trade, barter, debt, given, stolen,
     * lost, injury, cure or event. from: who or where. what: the thing, art, condition, home or sect. kind: an item kind or
     * an art type. direction: gain or lose. amount: % of a stage, stages, years, a closeness. coins: money. mods, days, cure:
     * a condition's or a special thing's blocks. holding and tier: a new home's.
     */
    public record Effect(String type, String source, String from, String what, String kind, String grade, Integer count,
                         String direction, Double amount, Coins coins, List<Mod> mods, Integer days, String cure, String reason,
                         String holding, Integer tier, String element) {
        public Effect(String type, String source, String from, String what, String kind, String grade, Integer count,
                      String direction, Double amount, Coins coins, List<Mod> mods, Integer days, String cure, String reason,
                      String holding, Integer tier) {
            this(type, source, from, what, kind, grade, count, direction, amount, coins, mods, days, cure, reason, holding, tier, null);
        }
    }

    /**
     * The inbox (§9, step 5): what reached him while he was inside. kind: door (someone at the door, waiting for an answer
     * while open), visit (someone came by), death, news. cardId: whom it is about. open: a door not answered yet.
     */
    public record InboxItem(Integer day, String kind, String text, Long cardId, Boolean open) {
        public boolean openNow() {
            return Boolean.TRUE.equals(open);
        }
    }

    /** Answers the door: let the visitor in, or not now. */
    public record DoorRequest(Long storyId, Long cardId, Boolean letIn) {
    }

    /** Which events pause what he does in his space: visitors and deaths, true or false. */
    public record SpaceSettingsRequest(Long storyId, Map<String, Boolean> settings) {
    }

    /**
     * Where the story has him now, by the memory step: the place, and whose home it is when it is someone's (hostCardId once
     * the card is known), so he can go in as a guest.
     */
    /** region: the wide land he is in (a prefecture, kingdom, continent), hidden: a hidden or secret realm (phase 4). */
    public record Where(String place, String host, Long hostCardId, Integer day, String region, Boolean hidden) {
        public Where(String place, String host, Long hostCardId, Integer day) {
            this(place, host, hostCardId, day, null, null);
        }
    }

    /** One action in his space: meditate, rest, study or practise, for hours (or until the next stage, or until healed). */
    public record SpaceActRequest(Long storyId, String action, Double hours, Boolean until, String art, Boolean confirm) {
    }

    /** The space screen: the place, the people there, what he can do and how fast, and what an action would run into. */
    public record SpaceView(String name, String kind, String owner, String holding, int tier, double cultivationFactor,
                            int craftBonus, double healingFactor, Map<String, Integer> facilities, int rooms, boolean inside,
                            List<SpacePerson> people, List<String> actions, List<String> blocked, List<String> upcoming,
                            List<String> visit, String warning, List<RecipeView> recipes, List<BuildView> builds,
                            Map<String, String> crafts, List<InboxItem> inbox, Map<String, Boolean> settings, InboxItem door,
                            boolean carried, List<SpacePerson> away) {
    }

    /** A recipe he holds, as the craft screen shows it: what it takes, his chance and whether he can make it now. */
    public record RecipeView(String name, String craft, String grade, int level, int myLevel, int chance, double hours,
                             String needs, boolean canMake, String why) {
    }

    /** The next level of a facility he could build here, for stones and days. */
    public record BuildView(String facility, int level, String cost, int days, boolean canBuild, String why) {
    }

    /** The market while he is out in the world: this month's stock, and what it pays for his things. */
    public record MarketView(String month, List<OfferView> offers, List<OfferView> buys) {
    }

    /** price: as he would pay it ("12 low-grade stones", "3 gold, 40 silver"); value: the same in low-grade stones. */
    public record OfferView(String name, String kind, String grade, String price, double value, int count) {
    }

    /** Buy or sell one thing at the market. */
    public record ShopRequest(Long storyId, String action, String name, Integer count) {
    }

    /** The panel after an action, the lines it added to the log, and a warning (a dated event it would pass, or why it can't be done). */
    public record SpaceActResult(StoryDtos.StoryPanel panel, List<String> lines, String warning, String interrupt, List<Going> going) {
        public SpaceActResult(StoryDtos.StoryPanel panel, List<String> lines, String warning) {
            this(panel, lines, warning, null, null);
        }

        public SpaceActResult(StoryDtos.StoryPanel panel, List<String> lines, String warning, String interrupt) {
            this(panel, lines, warning, interrupt, null);
        }
    }

    /** relation: owner, resident or guest; doing: what they are at by the clock. */
    public record SpacePerson(Long cardId, String name, String role, String relation, String doing) {
    }

    /**
     * A fight that runs over several replies (the 30 Nov local test counted one brawl twice): who it is against and the rolls
     * drawn when it began, kept until it ends so every reply plays the same result, and how many exchanges it has run.
     */
    public record OpenFight(List<String> against, String realmOfUnnamed, Double win, Double wound, Double flee, Integer exchanges,
                            Double applied) {
        public OpenFight(List<String> against, String realmOfUnnamed, Double win, Double wound, Double flee, Integer exchanges) {
            this(against, realmOfUnnamed, win, wound, flee, exchanges, 0.0);
        }
    }

    /**
     * One cultivator. realm: 0 mortal, 1 Qi Condensation … 9 Tribulation Transcendence. stage: a Qi Condensation layer
     * (1–9), or 1–4 (early, middle, late, peak) after it; 0 for a mortal. progress: % of the stage (or, for a mortal, of
     * sensing Qi). root: trash, average, genius:fire …, variant:thunder …. methodStep: the grade step of the method (0–15),
     * null with no method. bornDay: day number of birth. wound: 0–100. cardId: the people card a person's sheet belongs to.
     * gateFrom: the day number before which a failed realm gate can't be tried again. undyingUsedAt: the realm the
     * Undying Body last saved him in.
     */
    public record Sheet(Long cardId, String name, Integer realm, Integer stage, Double progress, String root, String physique,
                        String method, Integer methodStep, String path, Integer heartMarks, Integer bornDay, List<Art> arts,
                        Gear weapon, Gear armour, List<Gear> accessories, List<Item> items, Double wound, List<String> lasting,
                        Money money, Map<String, Integer> crafts, Integer pillsThisStage, Integer gateFrom, Boolean dead,
                        Integer undyingUsedAt) {
        public int realmNow() {
            return realm == null ? 0 : realm;
        }

        public int stageNow() {
            return stage == null ? 0 : stage;
        }

        public double progressNow() {
            return progress == null ? 0 : progress;
        }

        public double woundNow() {
            return wound == null ? 0 : wound;
        }

        public List<Art> artsOrEmpty() {
            return arts == null ? List.of() : arts;
        }

        public List<Item> itemsOrEmpty() {
            return items == null ? List.of() : items;
        }

        public List<Gear> accessoriesOrEmpty() {
            return accessories == null ? List.of() : accessories;
        }

        public Money moneyOrZero() {
            return money == null ? Money.ZERO : money;
        }
    }

    /**
     * An art. type: attack, defence, movement or support. step: grade step 0–15. mastery: 0 still being studied, 1 Initial,
     * 2 Medium, 3 Full. toNext: % toward the next mastery. studied: hours put into reaching Initial. gift: given by the
     * System, fitted to him, so the realm gate doesn't hold it back.
     */
    public record Art(String name, String type, String element, Integer step, Integer mastery, Double toNext, Double studied,
                      Boolean gift) {
        public int stepNow() {
            return step == null ? 0 : step;
        }

        public int masteryNow() {
            return mastery == null ? 0 : mastery;
        }
    }

    /** A piece of gear: slot is weapon, armour or accessory; effect says what an accessory does ("storage", "concealment"). */
    public record Gear(String name, String slot, Integer step, String effect) {
        public int stepNow() {
            return step == null ? 0 : step;
        }
    }

    /**
     * Something owned. kind: pill:cultivation, pill:healing, pill:breakthrough, pill:fight, talisman, material, manual,
     * recipe, gear or other. quality: low, mid, high or perfect for crafted things.
     */
    public record Item(String name, String kind, Integer step, String quality, Integer count) {
        public int countNow() {
            return count == null ? 1 : count;
        }

        public int stepNow() {
            return step == null ? 0 : step;
        }
    }

    /** Coins and spirit stones, each counted as held: 100 copper = 1 silver, 100 silver = 1 gold, 10 gold = 1 low stone, 100 a grade. */
    public record Money(long copper, long silver, long gold, long low, long mid, long high, long top) {
        public static final Money ZERO = new Money(0, 0, 0, 0, 0, 0, 0);
    }

    // ----- What the memory step reports of one exchange -----

    /**
     * clock: the time of day the reply ends at ("14:30"). cultivated: hours he spent cultivating. practice and study: hours on
     * an art. fight: the one this exchange had, if any. learned: arts he gained outright (a teacher, the System). gained,
     * used, lost: things. money: what he gained (positive) or paid (negative), per coin. equipped: gear he now wears. people:
     * what the story showed of someone's cultivation.
     */
    public record CultUpdate(String clock, Double cultivated, List<Hours> practice, List<Hours> study, Fight fight,
                             List<Learned> learned, List<Thing> gained, List<Thing> used, List<Thing> lost, Coins money,
                             List<Thing> equipped, List<PersonSeen> people, List<Invite> invited, Where at, List<Effect> effects) {
        public CultUpdate(String clock, Double cultivated, List<Hours> practice, List<Hours> study, Fight fight,
                          List<Learned> learned, List<Thing> gained, List<Thing> used, List<Thing> lost, Coins money,
                          List<Thing> equipped, List<PersonSeen> people, List<Invite> invited, Where at) {
            this(clock, cultivated, practice, study, fight, learned, gained, used, lost, money, equipped, people, invited, at, null);
        }

        public CultUpdate(String clock, Double cultivated, List<Hours> practice, List<Hours> study, Fight fight,
                          List<Learned> learned, List<Thing> gained, List<Thing> used, List<Thing> lost, Coins money,
                          List<Thing> equipped, List<PersonSeen> people) {
            this(clock, cultivated, practice, study, fight, learned, gained, used, lost, money, equipped, people, null, null, null);
        }
    }

    /**
     * An invitation the exchange made: as guest (to visit his place) or resident (to live there); accepted: they said yes;
     * ownerAgreed: the place's owner agreed to it, where he isn't the owner.
     */
    public record Invite(String name, String as, Boolean accepted, Boolean ownerAgreed) {
    }

    public record Hours(String art, Double hours, String type, String element, String grade) {
    }

    /** against: who he fought (names as the cards give them, or a short description); result: won, lost, fled or stopped. */
    public record Fight(Boolean happened, List<String> against, String realmOfUnnamed, String result, String fate,
                        List<String> artsUsed) {
    }

    /** grade: as the story says it ("Earth-grade mid", "Mortal"). type: attack, defence, movement or support. */
    public record Learned(String name, String type, String element, String grade) {
    }

    /** kind as in Item; slot for gear (weapon, armour, accessory). */
    /** source and from: where a gained thing came from (gift, found, trade …, and who), so its rule caps it (§20). */
    public record Thing(String name, String kind, String grade, Integer count, String slot, String source, String from) {
        public Thing(String name, String kind, String grade, Integer count, String slot) {
            this(name, kind, grade, count, slot, null, null);
        }
    }

    public record Coins(Long copper, Long silver, Long gold, Long low, Long mid, Long high, Long top) {
    }

    public record PersonSeen(String name, String realm, String root, List<String> arts, String weapon, Integer closeness) {
        public PersonSeen(String name, String realm, String root, List<String> arts, String weapon) {
            this(name, realm, root, arts, weapon, null);
        }
    }

    // ----- What the panel shows -----

    /** The Stats tab: the hero with his rates, and the people he knows as he senses them. */
    /** canEnter: his home's name when the story left him at its door (he goes in by a click, not by the reply). */
    public record CultView(String clock, HeroView hero, List<PersonView> people, List<String> log, SpaceView space,
                           MarketView market, String canVisit, EffectsView effects, ChatView chat, String canEnter, SystemView system,
                           StandingView standing) {
        public CultView(String clock, HeroView hero, List<PersonView> people, List<String> log, SpaceView space,
                        MarketView market, String canVisit, EffectsView effects) {
            this(clock, hero, people, log, space, market, canVisit, effects, null, null, null, null);
        }

        public CultView withStanding(StandingView s) {
            return new CultView(clock, hero, people, log, space, market, canVisit, effects, chat, canEnter, system, s);
        }

        public CultView withChat(ChatView c) {
            return new CultView(clock, hero, people, log, space, market, canVisit, effects, c, canEnter, system, standing);
        }

        public CultView withCanVisit(String place) {
            return new CultView(clock, hero, people, log, space, market, place, effects, chat, canEnter, system, standing);
        }

        public CultView withCanEnter(String home) {
            return new CultView(clock, hero, people, log, space, market, canVisit, effects, chat, home, system, standing);
        }

        public CultView withSystem(SystemView s) {
            return new CultView(clock, hero, people, log, space, market, canVisit, effects, chat, canEnter, s, standing);
        }
    }

    // ----- Standing (phase 5): fame by land, sect contribution, an auction under way -----

    /**
     * fame: 0–100 by land (normalised name); home: his home's land, raided by its fame; here: the land he is in now;
     * contribution: sect points (1 = 1 low-grade stone at the Exchange); auction: the sale he is at, if any.
     */
    /** fameDay: the day each land's fame last grew (it fades after); events: dated invitations; store: what he keeps at home. */
    public record Standing(Map<String, Integer> fame, String home, String here, Integer contribution, Auction auction,
                           Map<String, Integer> fameDay, List<Event> events, List<Item> store, List<Property> properties) {
        public static final Standing EMPTY = new Standing(Map.of(), null, null, 0, null, Map.of(), List.of(), List.of(), List.of());

        public List<Property> propertiesOrEmpty() {
            return properties == null ? List.of() : properties;
        }

        public Map<String, Integer> fameDayOrEmpty() {
            return fameDay == null ? Map.of() : fameDay;
        }

        public List<Event> eventsOrEmpty() {
            return events == null ? List.of() : events;
        }

        public List<Item> storeOrEmpty() {
            return store == null ? List.of() : store;
        }

        public Map<String, Integer> fameOrEmpty() {
            return fame == null ? Map.of() : fame;
        }

        public int contributionNow() {
            return contribution == null ? 0 : contribution;
        }

        public int fameAt(String land) {
            return land == null ? 0 : fameOrEmpty().getOrDefault(land, 0);
        }
    }

    /** One of his other places (the player, 30 Nov: he keeps them and can use them): the place, and what is stored there. */
    public record Property(Space space, List<Item> store) {
        public List<Item> storeOrEmpty() {
            return store == null ? List.of() : store;
        }
    }

    /** For the panel: one of his places. home: where /home goes. */
    /** stones: hours of spirit stones set out there, lost if it is sold or left. */
    public record PropertyView(String name, String kind, String holding, int tier, Map<String, Integer> facilities, int residents,
                               int stored, boolean home, String sellPrice, double stones) {
    }

    /** Make a place his home, sell it, or abandon it. */
    public record PropertyRequest(Long storyId, String name, String action) {
    }

    /** A dated event he is invited to (kind: auction, banquet, tournament, recruitment, ambush), in a land, on a day. */
    public record Event(String kind, String title, String place, String land, Integer day) {
    }

    /** An auction (§12): lots rolled by the code, rivals with hidden ceilings; open until he leaves or the story moves on. */
    public record Auction(String name, Integer day, List<Lot> lots, Boolean open, List<String> results) {
    }

    /**
     * A lot: what it is (kind and grade step as for items), its opening price and the rival's hidden ceiling, in low-grade
     * stones; bid: the highest bid so far; leader: "him" or the rival who holds it.
     */
    public record Lot(String name, String kind, Integer step, Double start, Double rivalMax, Double bid, String leader, String rival) {
    }

    /** For the panel: fame where he is and at home, contribution, the auction's lots (without the rivals' ceilings). */
    public record StandingView(String here, int fameHere, String fameWord, String home, int fameHome, int contribution, String path,
                               int heartMarks, AuctionView auction, List<String> events, int carried, int capacity,
                               List<String> store, int storeCapacity, List<PropertyView> places) {
    }

    public record AuctionView(String name, List<LotView> lots, List<String> results) {
    }

    public record LotView(int index, String name, String grade, String start, String bid, double bidValue, boolean his, String leader,
                          String minNext, double minNextValue) {
    }

    public record AuctionRequest(Long storyId, Integer lot, Double amount) {
    }

    /** Moving a stack between what he carries and his home's store: action store or take. */
    public record StoreRequest(Long storyId, String action, String name, Integer count) {
    }

    /** Spirit stones set out for days of boosted meditation in the place he is in. */
    public record BoostRequest(Long storyId, Integer days, String grade) {
    }

    /** Raiders at the gate: fight beside his people, or flee. */
    public record RaidRequest(Long storyId, Boolean fight) {
    }

    // ----- The System (phase 4, §11): milestones and the Life Simulator -----

    /**
     * highest: the furthest stage index a milestone was given for (realm × 10 + stage), so a stage counts once; pending:
     * rewards waiting to be picked; sims: simulated lives; log: what he took.
     */
    /** regions: the lands he has entered (normalised names), the first being his home's, for first-entry milestones. */
    public record SystemState(Integer highest, List<Milestone> pending, List<Simulation> sims, List<String> log, List<String> regions) {
        public static final SystemState EMPTY = new SystemState(null, List.of(), List.of(), List.of(), List.of());

        public List<String> regionsOrEmpty() {
            return regions == null ? List.of() : regions;
        }

        public List<Milestone> pendingOrEmpty() {
            return pending == null ? List.of() : pending;
        }

        public List<Simulation> simsOrEmpty() {
            return sims == null ? List.of() : sims;
        }

        public List<String> logOrEmpty() {
            return log == null ? List.of() : log;
        }
    }

    /** A milestone: why ("Qi Condensation 3rd layer"), the stage index it was for, and its three rewards. */
    public record Milestone(String id, String why, Integer index, Integer day, List<Boon> options) {
    }

    /**
     * A reward. kind: art, method, root, physique, temper (a lasting body blessing), insight (progress), mastery, craft.
     * step: the grade for an art or method; stat and amount: a temper's block, an insight's %; target: the art, craft or root.
     */
    public record Boon(String kind, String title, String detail, String type, String element, Integer step, String stat, Double amount,
                       String target) {
    }

    /** A simulated life: why it ran, at what realm, its "Age N:" lines (empty until run), its rewards, and the one taken. */
    public record Simulation(String id, String why, Integer realm, Integer day, List<String> lines, List<Boon> options, String chosen) {
        public List<String> linesOrEmpty() {
            return lines == null ? List.of() : lines;
        }
    }

    public record SystemRequest(Long storyId, String id, Integer option) {
    }

    /** What the Life Simulator call returns. */
    public record SimLines(List<String> lines, List<String> names) {
        public SimLines(List<String> lines) {
            this(lines, null);
        }
    }

    /** For the panel: what waits (milestones, a simulation to run or choose from) and what has been. */
    public record SystemView(List<Milestone> pending, List<Simulation> sims, List<String> log, int waiting) {
    }

    // ----- Chat in his space (phase 3, §10) -----

    /** A message in a thread ("group", "p:<card ids>"); with: card ids for a new private talk (someone far needs a transmission talisman). */
    /** moveTo: with ask, the place he asks them to come and live at (one of his), instead of coming along. */
    public record ChatRequest(Long storyId, String thread, String text, List<Long> with, List<Long> ask, String moveTo) {
    }

    /** Asked to come along: their answer, and any condition ("back before dark"). */
    public record Going(String name, Boolean yes, String condition) {
    }

    /** id: the line (for its picture and clip); cardId: who said it, for their profile and portrait. */
    public record ChatLine(Long id, String from, boolean mine, String text, String time, Long cardId, Long imageId, Long videoId) {
    }

    /** A picture or a clip of one chat line. */
    public record ChatMediaRequest(Long storyId, Long chatId, Integer seconds) {
    }

    /** The scene a chat line's picture is drawn from: the line and those before it in its talk, with who said it. */
    public record ChatScene(Long storyId, Long chatId, int seq, String scene, String speaker) {
    }

    /** kind: group, private or far (a sound transmission). */
    public record ChatThreadView(String key, String title, String kind, List<String> names, List<Long> cardIds, List<ChatLine> lines) {
    }

    /** The threads of this stay; far: people he could reach by sound transmission (he holds a talisman), else empty. */
    public record ChatView(List<ChatThreadView> threads, List<ChatPerson> far, String body) {
    }

    public record ChatPerson(Long cardId, String name) {
    }

    /** One stay's talks, read again later: the turn that saved it, where, when, and its threads (lines, pictures, clips). */
    public record ChatStay(Integer keptSeq, String place, String when, List<ChatThreadView> threads) {
    }

    /** Every place's past talks (the player, 2 Dec: kept forever), newest stay first, and the places that have any. */
    public record ChatHistory(List<String> places, List<ChatStay> stays) {
    }

    /** What the chat call returns: each answer, and any move-in he asked for. */
    /**
     * handed: money and things that changed hands in this exchange (the 1 Dec QA: 15 copper paid in chat never left his
     * purse); leaving: guests who go now (the guest told to go stayed, with no way to leave).
     */
    public record ChatReply(List<ChatAnswer> replies, List<Invite> invited, List<Going> going, List<Handed> handed, List<String> leaving,
                            Fight fight, List<ChatFeeling> feelings, String fame, List<ChatPersonNow> people, List<ChatAsk> asks,
                            List<String> answered) {
        public ChatReply(List<ChatAnswer> replies, List<Invite> invited, List<Going> going) {
            this(replies, invited, going, null, null, null, null, null, null, null, null);
        }

        public ChatReply(List<ChatAnswer> replies, List<Invite> invited, List<Going> going, List<Handed> handed, List<String> leaving) {
            this(replies, invited, going, handed, leaving, null, null, null, null, null, null);
        }

        public ChatReply(List<ChatAnswer> replies, List<Invite> invited, List<Going> going, List<Handed> handed, List<String> leaving,
                         Fight fight, List<ChatFeeling> feelings, String fame) {
            this(replies, invited, going, handed, leaving, fight, feelings, fame, null, null, null);
        }
    }

    /**
     * B, chat updates the cards as it goes (the player, 2 Dec): what this exchange changed in one person, in the memory
     * step's words: how they feel about him now (a sentence), their mood, what they learned, a bond formed or changed,
     * what they want now, their manner changed by something big (with the event), and whether they died.
     */
    public record ChatPersonNow(String name, String feeling, String mood, List<String> learned, String bondWith, String bond,
                                String bondWhy, String want, String nature, String natureWhy, Boolean died) {
    }

    /** Something a person in the talk asks or demands of him that waits on his answer (rent, a favour, a question). */
    public record ChatAsk(String name, String what) {
    }

    /** A person whose feeling for him changed in the talk: their closeness now, -3 to 3 (the player, 1 Dec: chat is the story). */
    public record ChatFeeling(String name, Integer closeness) {
    }

    /** One hand-over in a chat: type money or item; direction gain (to him) or lose (from him); from: the other person. */
    public record Handed(String type, String direction, String from, String what, Integer count, Coins coins, Boolean forced) {
        public Handed(String type, String direction, String from, String what, Integer count, Coins coins) {
            this(type, direction, from, what, count, coins, null);
        }
    }

    public record ChatAnswer(String name, String text) {
    }

    /**
     * Story effects for the panel: conditions on him, his sect, story facts no rule fits yet, his end, and how many space
     * actions can be undone one by one (a story rewind would undo them all).
     */
    public record EffectsView(List<String> conditions, String sect, List<String> facts, String ended, int undoable, Integer yearsLeft,
                              String undoLast) {
    }

    public record HeroView(String name, String realm, double progress, long bp, double wound, String woundLevel, String age,
                           int lifespan, String root, String physique, String method, double cultivatePerHour,
                           double hoursToNext, double healPerHour, List<String> arts, List<String> gear, List<String> items,
                           String money, List<String> lasting, List<String> limits, String gate,
                           long qi, long qiNeeded, double qiPerHour, List<String> qiSteps, Double boostHours, Long boostPerDay) {
    }

    /** realm and bp as he senses them: the exact realm at or below his own, else "unfathomable". */
    /** wealth: how he'd judge what they have, a word (destitute … very rich), never the numbers (the player, 2 Dec). */
    public record PersonView(Long cardId, String name, String realm, String bp, String wound, boolean dead, String wealth) {
        public PersonView(Long cardId, String name, String realm, String bp, String wound, boolean dead) {
            this(cardId, name, realm, bp, wound, dead, null);
        }
    }
}
