package com.cerouno.mythrift.games.xianxia.service.implementation;

import com.cerouno.mythrift.games.xianxia.world.life.SpiritRoots;

import com.cerouno.mythrift.core.entity.DtUser;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.repository.DtUserRepository;
import com.cerouno.mythrift.games.xianxia.common.Element;
import com.cerouno.mythrift.games.xianxia.world.explore.Outcome;
import com.cerouno.mythrift.games.xianxia.world.explore.Move;
import com.cerouno.mythrift.games.xianxia.common.Rng;
import com.cerouno.mythrift.games.xianxia.common.Realms;

import com.cerouno.mythrift.games.xianxia.world.life.Stats;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.*;
import com.cerouno.mythrift.games.xianxia.entity.DtXxLife;
import com.cerouno.mythrift.games.xianxia.entity.DtXxScene;
import com.cerouno.mythrift.games.xianxia.entity.DtXxWorld;
import com.cerouno.mythrift.games.xianxia.repository.DtXxLifeRepository;
import com.cerouno.mythrift.games.xianxia.repository.DtXxSceneRepository;
import com.cerouno.mythrift.games.xianxia.repository.DtXxWorldRepository;
import com.cerouno.mythrift.games.xianxia.service.XianxiaWorldService;
import com.cerouno.mythrift.games.xianxia.world.event.EventCatalog;
import com.cerouno.mythrift.games.xianxia.world.event.EventDef;
import com.cerouno.mythrift.games.xianxia.world.event.Events;
import com.cerouno.mythrift.games.xianxia.world.event.Names;
import com.cerouno.mythrift.games.xianxia.world.event.Npc;
import com.cerouno.mythrift.games.xianxia.world.event.Seclusion;
import com.cerouno.mythrift.games.xianxia.world.event.NpcTicks;
import com.cerouno.mythrift.games.xianxia.world.life.Reincarnation;
import com.cerouno.mythrift.games.xianxia.world.event.OpenEvent;
import com.cerouno.mythrift.games.xianxia.world.abode.Abode;
import com.cerouno.mythrift.games.xianxia.world.abode.Abodes;
import com.cerouno.mythrift.games.xianxia.world.item.Auctions;
import com.cerouno.mythrift.games.xianxia.world.item.Jobs;
import com.cerouno.mythrift.games.xianxia.world.item.Spirits;
import com.cerouno.mythrift.games.xianxia.world.explore.Bestiary;
import com.cerouno.mythrift.games.xianxia.world.item.ItemCatalog;
import com.cerouno.mythrift.games.xianxia.world.item.Items;
import com.cerouno.mythrift.games.xianxia.world.item.ShopCatalog;
import com.cerouno.mythrift.games.xianxia.world.sect.OwnSect;
import com.cerouno.mythrift.games.xianxia.world.sect.OwnSects;
import com.cerouno.mythrift.games.xianxia.world.sect.SectWorks;
import com.cerouno.mythrift.games.xianxia.world.sect.Sects;
import com.cerouno.mythrift.games.xianxia.world.narrate.Narrator;
import com.cerouno.mythrift.games.xianxia.entity.DtXxAiUsage;
import com.cerouno.mythrift.games.xianxia.repository.DtXxAiUsageRepository;
import com.cerouno.mythrift.games.ng.engine.AiUsageTracker;
import com.cerouno.mythrift.games.ng.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.cerouno.mythrift.games.xianxia.world.explore.Encounters;
import com.cerouno.mythrift.games.xianxia.world.explore.Expeditions;
import com.cerouno.mythrift.games.xianxia.world.explore.OpenFight;
import com.cerouno.mythrift.games.xianxia.world.explore.Lords;
import com.cerouno.mythrift.games.xianxia.world.explore.LiveFights;
import com.cerouno.mythrift.games.xianxia.world.explore.Frontier;
import com.cerouno.mythrift.games.xianxia.world.explore.RegionCatalog;
import com.cerouno.mythrift.games.xianxia.world.explore.Sites;
import com.cerouno.mythrift.games.xianxia.world.realm.SecretRealms;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
import com.cerouno.mythrift.games.xianxia.world.art.ArtCatalog;
import com.cerouno.mythrift.games.xianxia.world.life.Bonds;
import com.cerouno.mythrift.games.xianxia.world.life.CompanionState;
import com.cerouno.mythrift.games.xianxia.world.life.Injury;
import com.cerouno.mythrift.games.xianxia.world.life.OriginCatalog;
import com.cerouno.mythrift.games.xianxia.world.life.StartingOption;
import com.cerouno.mythrift.games.xianxia.world.life.StartingOptions;
import com.cerouno.mythrift.games.xianxia.world.life.WorldState;
import com.cerouno.mythrift.games.xianxia.world.narrate.PlainText;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class XianxiaWorldServiceImpl implements XianxiaWorldService {

    public static final int MAX_WORLDS = 3;
    /**
     * The world format. 1.0 is the engine switch (docs/games/xianxia/30-engine-switch.md): battle5 fights, the v0.5
     * attributes, the 11 arts. Worlds made before it can't be read by the new sheet and are refused ({@link #outdated}).
     */
    public static final String CONTENT_VER = "1.0";
    /** The first world format the game can still play. */
    static final int PLAYABLE_MAJOR = 1;

    /** A fixed seed for new worlds (tests); unset in normal use, when each world gets a random one. */
    @org.springframework.beans.factory.annotation.Value("${xianxia.world-seed:#{null}}")
    private Long fixedWorldSeed;
    private static final int MAX_EXPLORE_DAYS = 30;
    private static final int AUTO_MOVES = 40;
    private static final String HOME_REGION = "stonebrook_valley";
    private static final java.util.Set<String> FIRST_STEPS = java.util.Set.of("hard_road", "sect_way", "hunters_eye");
    private static final int MAX_REST_DAYS = 3600;
    private static final int RECENT_SCENES = 5;

    private final DtXxWorldRepository worldRepository;
    private final DtXxLifeRepository lifeRepository;
    private final DtXxSceneRepository sceneRepository;
    private final DtUserRepository userRepository;
    private final DtXxAiUsageRepository usageRepository;
    private final AiService ai;
    private final AiUsageTracker usageTracker;
    private static final Logger log = LoggerFactory.getLogger(XianxiaWorldServiceImpl.class);
    private final OriginCatalog origins = OriginCatalog.load();
    private final Bestiary bestiary = Bestiary.load();
    private final Lords lords = Lords.load();
    private final RegionCatalog baseRegions = RegionCatalog.load(bestiary);
    /** The map of the world being served: the hand-made regions plus its discoveries, set when its state is read. */
    private final ThreadLocal<RegionCatalog> worldRegions = new ThreadLocal<>();

    private RegionCatalog regions() {
        RegionCatalog r = worldRegions.get();
        return r == null ? baseRegions : r;
    }
    /** The state of the world being served (its frontier), set with the map. */
    private final ThreadLocal<WorldState> currentState = new ThreadLocal<>();
    /** The sheet of the life being served (its bound items), set when it's read. */
    private final ThreadLocal<CharacterSheet> currentSheet = new ThreadLocal<>();
    /** The world's day being served, set with its state. */
    private final ThreadLocal<Integer> currentDay = new ThreadLocal<>();
    private final EventCatalog eventCatalog = EventCatalog.load(bestiary);
    private final Names names = Names.load();
    /** The v0.5 arts (30-engine-switch.md, stage 3). */
    private final ArtCatalog arts = ArtCatalog.shared();
    private final Items items = new Items(ItemCatalog.load());
    private final ShopCatalog baseShops = ShopCatalog.load(items.catalog());
    /** The shops of the world being served: the hand-made ones and its settlements', set with its map. */
    private final ThreadLocal<ShopCatalog> worldShops = new ThreadLocal<>();

    private ShopCatalog shops() {
        ShopCatalog s = worldShops.get();
        return s == null ? baseShops : s;
    }
    private Sects baseSects;
    /** The sects of the world being served: the hand-made ones and those it found, set with its map. */
    private final ThreadLocal<Sects> worldSects = new ThreadLocal<>();

    private Sects sects() {
        Sects x = worldSects.get();
        return x == null ? baseSects() : x;
    }

    /** The written sects with their hall missions (built once, after the region catalog). */
    private Sects baseSects() {
        if (baseSects == null) baseSects = Sects.load(items).withHalls(baseRegions);
        return baseSects;
    }
    private final SecretRealms secretRealms = SecretRealms.load(items.catalog(), bestiary);
    private final com.cerouno.mythrift.games.xianxia.world.item.Crafting crafting =
            com.cerouno.mythrift.games.xianxia.world.item.Crafting.load(items);
    /** A founded sect's production chain: the fields, mine and halls (Sect v2). */
    private final SectWorks sectWorks = new SectWorks(items, crafting);
    /** Saved JSON may come from an older version, so unknown fields are ignored here. */
    private final JsonMapper json = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    public XianxiaWorldServiceImpl(DtXxWorldRepository worldRepository, DtXxLifeRepository lifeRepository,
                                   DtXxSceneRepository sceneRepository, DtUserRepository userRepository,
                                   DtXxAiUsageRepository usageRepository, AiService ai, AiUsageTracker usageTracker) {
        this.usageRepository = usageRepository;
        this.ai = ai;
        this.usageTracker = usageTracker;
        this.worldRepository = worldRepository;
        this.lifeRepository = lifeRepository;
        this.sceneRepository = sceneRepository;
        this.userRepository = userRepository;
    }

    // ---- Worlds ----

    @Override
    @Transactional(readOnly = true)
    public List<WorldSummary> list(Long userId) {
        List<WorldSummary> out = new ArrayList<>();
        for (DtXxWorld world : worldRepository.findAllByUserIdOrderByIdDesc(userId)) {
            if (outdated(world)) {
                out.add(new WorldSummary(world.getId(), world.getName(), world.getDay(), PlainText.date(world.getDay()), 0, "OUTDATED", null));
                continue;
            }
            DtXxLife life = lifeRepository.findFirstByWorldIdOrderByNumberDesc(world.getId()).orElse(null);
            String realm = null;
            if (life != null) {
                CharacterSheet sheet = sheet(life);
                realm = Realms.display(sheet.qi(), sheet.body());
            }
            out.add(new WorldSummary(world.getId(), world.getName(), world.getDay(), PlainText.date(world.getDay()),
                    life == null ? 0 : life.getNumber(), status(world, life), realm));
        }
        return out;
    }

    @Override
    @Transactional
    public WorldView create(Long userId, CreateWorldRequest request) {
        if (worldRepository.countByUserId(userId) >= MAX_WORLDS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "You can keep at most " + MAX_WORLDS + " worlds. Delete one first.");
        }
        DtUser user = userRepository.getReferenceById(userId);
        DtXxWorld world = new DtXxWorld();
        world.setUser(user);
        world.setCreatedBy(user);
        String name = request == null || request.name() == null || request.name().isBlank() ? "A world without a name" : request.name().trim();
        world.setName(name.length() > 100 ? name.substring(0, 100) : name);
        world.setSeed(fixedWorldSeed != null ? fixedWorldSeed : ThreadLocalRandom.current().nextLong());
        world.setDay(0);
        world.setContentVer(CONTENT_VER);
        WorldState state = new WorldState();
        state.pendingOptions = StartingOptions.firstLife(origins, rng(world, state));
        world.setStateJson(write(state));
        worldRepository.save(world);
        return view(world, null);
    }

    @Override
    @Transactional(readOnly = true)
    public WorldView get(Long userId, Long worldId) {
        DtXxWorld world = owned(userId, worldId);
        return view(world, lifeRepository.findFirstByWorldIdOrderByNumberDesc(worldId).orElse(null));
    }

    @Override
    @Transactional
    public void delete(Long userId, Long worldId) {
        DtXxWorld world = ownedAny(userId, worldId);
        sceneRepository.deleteAll(sceneRepository.findAllByLifeWorldId(worldId));
        lifeRepository.deleteAll(lifeRepository.findAllByWorldIdOrderByNumberAsc(worldId));
        worldRepository.delete(world);
    }

    // ---- Lives ----

    /** Roots the player chose for a start that allows it: as many as it has, each a different common element. */
    static List<com.cerouno.mythrift.games.xianxia.common.Element> chosenRoots(StartingOption option, List<String> roots) {
        if (!option.chooseRoots()) throw bad("This life's roots are the Wheel's to give.");
        List<com.cerouno.mythrift.games.xianxia.common.Element> out = new ArrayList<>();
        for (String r : roots) {
            com.cerouno.mythrift.games.xianxia.common.Element e;
            try {
                e = com.cerouno.mythrift.games.xianxia.common.Element.valueOf(r.trim().toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException | NullPointerException ex) {
                throw bad("There's no " + r + " root.");
            }
            if (!StartingOption.CHOOSABLE.contains(e)) throw bad("A " + e.name().toLowerCase(java.util.Locale.ROOT) + " root can't be chosen: rare roots come by birth or by treasure.");
            if (out.contains(e)) throw bad("Each root is a different element.");
            out.add(e);
        }
        if (out.size() != option.spiritRoots().size()) throw bad("This start has " + option.spiritRoots().size() + " roots: choose that many.");
        return out;
    }

    @Override
    @Transactional
    public WorldView startLife(Long userId, StartLifeRequest request) {
        if (request == null || request.worldId() == null) throw bad("Which world?");
        DtXxWorld world = owned(userId, request.worldId());
        WorldState state = state(world);
        StartingOption option = state.pendingOptions.stream().filter(o -> o.key().equals(request.optionKey())).findFirst()
                .orElseThrow(() -> bad("That starting option isn't on offer."));
        DtXxLife previous = lifeRepository.findFirstByWorldIdOrderByNumberDesc(world.getId()).orElse(null);
        if (previous != null && "ALIVE".equals(previous.getStatus())) throw bad("This world's life is still going.");

        // A new life after a death is born soon after it and starts at 16: 16 years pass (07-death-and-reincarnation.md).
        List<String> between = new ArrayList<>();
        if (previous != null) {
            world.setDay(world.getDay() + Cultivation.START_AGE * Cultivation.DAYS_PER_YEAR);
            Reincarnation.lootLegacies(state, rng(world, state));
            between = NpcTicks.tick(state, world.getDay(), rng(world, state));
        }
        String name = request.name() == null || request.name().isBlank() ? "Nameless" : request.name().trim();
        CharacterSheet sheet = Cultivation.newLife(option, origins, world.getDay(), name.length() > 40 ? name.substring(0, 40) : name);
        if (request.roots() != null && !request.roots().isEmpty()) sheet.spiritRoots = chosenRoots(option, request.roots());
        // The Dao companion rule reads the character's sex: chosen at the start, else rolled from the world
        String g = request.gender() == null ? null : request.gender().trim().toLowerCase(java.util.Locale.ROOT);
        sheet.life = previous == null ? 1 : previous.getNumber() + 1;
        // Rolled apart from the world's own sequence, so a fixed world seed plays the same as before
        sheet.gender = "male".equals(g) || "female".equals(g) ? g : new Rng(world.getSeed() * 31 + sheet.life).chance(0.5) ? "male" : "female";
        try {
            startingKit(sheet, request.art(), request.weapon());
        } catch (IllegalStateException e) {
            throw bad(e.getMessage());
        }
        items.equipStartingWeapon(sheet);
        plainStartingWeapon(sheet);

        DtXxLife life = new DtXxLife();
        life.setWorld(world);
        life.setNumber(previous == null ? 1 : previous.getNumber() + 1);
        life.setStatus("ALIVE");
        life.setBornDay(world.getDay());
        life.setMerit(0);
        life.setCreatedBy(world.getUser());
        save(life, sheet);
        state.pendingOptions = new ArrayList<>();
        world.setStateJson(write(state));
        scene(life, world.getDay(), "BIRTH", Map.of("option", option.key(), "origin", option.origin()),
                PlainText.birth(sheet, origins.origin(option.origin()).name()));
        try {
            Reincarnation.begin(sheet, state, request.insight());
        } catch (IllegalStateException e) {
            throw bad(e.getMessage());
        }
        for (String line : between) scene(life, world.getDay(), "NEWS", Map.of(), line.replace("News reaches you", "In the years between"));
        // Every life opens with its origin's scene; a first life also gets the First Steps chain (28-first-hour.md).
        if (previous == null && FIRST_STEPS.contains(option.key())) sheet.flags.add("first_steps." + option.key());
        String opening = "open." + sheet.origin;
        if (eventCatalog.has(opening)) {
            openEvent(world, life, state, sheet, world.getDay(), eventCatalog.event(opening), Map.of(), new ArrayList<>());
        }
        save(life, sheet);
        world.setStateJson(write(state));
        return view(world, life);
    }

    @Override
    @Transactional
    public ActionResult act(Long userId, ActionRequest request) {
        if (request == null || request.worldId() == null || request.type() == null) throw bad("Which world, and what action?");
        DtXxWorld world = owned(userId, request.worldId());
        DtXxLife life = lifeRepository.findFirstByWorldIdOrderByNumberDesc(world.getId())
                .filter(l -> "ALIVE".equals(l.getStatus()))
                .orElseThrow(() -> bad("Nobody is alive in this world. Pick a starting option first."));
        WorldState state = state(world);
        CharacterSheet sheet = sheet(life);
        int day = world.getDay();
        final int dayStart = day;
        Cultivation.heal(sheet, day);
        if (sheet.life == 0) sheet.life = life.getNumber();
        if (sheet.gender == null) sheet.gender = new Rng(world.getSeed() * 31 + life.getNumber()).chance(0.5) ? "male" : "female";
        List<DtXxScene> scenes = new ArrayList<>();
        // The day a long meditation began, for the seclusion report after it (-1: this action isn't one)
        int secludedFrom = -1;
        if (!regions().has(sheet.region)) sheet.region = HOME_REGION;
        boolean fightAction = "FIGHT".equals(request.type()) || "AUTO_FIGHT".equals(request.type());
        if (state.fight != null && !fightAction) throw bad("A fight is going on. Finish it first.");
        if (state.fight == null && fightAction) throw bad("There's no fight going on.");
        boolean chooseAction = "CHOOSE".equals(request.type());
        if (state.event != null && !chooseAction) throw bad("Something is waiting for your choice.");
        if (state.event == null && chooseAction) throw bad("There's nothing to choose.");
        if (state.auction != null && !"BID".equals(request.type())) throw bad("The bidding is on: raise, raise hard or pass.");
        if (state.realm != null && !REALM_ACTIONS.contains(request.type())) {
            throw bad("You're inside " + secretRealms.realm(state.realm.id).name() + ". Pick the way on, or leave by an exit.");
        }
        if (state.realm == null && "REALM_NODE".equals(request.type())) throw bad("You're not inside a secret realm.");

        for (String line : sects().expire(sheet, day)) scenes.add(scene(life, day, "SECT", Map.of("expired", true), line));
        // Whether the whole action is spent at the sect: then every week's stipend in it is paid, not just the banked four
        boolean wasAtSect = sects().atSect(sheet);
        for (String line : companionsLeave(state, sheet, day)) scenes.add(scene(life, day, "COMPANION", Map.of("left", true), line));
        for (String line : consignments(world, state, sheet, day)) scenes.add(scene(life, day, "AUCTION", Map.of("consigned", true), line));

        if (sheet.expedition != null && !OUT_THERE.contains(request.type())) {
            throw bad("You're out in the wilds. Press on, or turn back for home first.");
        }

        try {
            switch (request.type()) {
                case "EXPEDITION_START" -> day = expeditionStart(world, life, state, sheet, day, request.choice(), scenes);
                case "EXPEDITION_PRESS" -> day = expeditionPress(world, life, state, sheet, day, scenes);
                case "EXPEDITION_RETURN" -> day = expeditionHome(world, life, state, sheet, day, scenes);
                case "TAKE_MISSION" -> scenes.add(scene(life, day, "SECT", Map.of("took", String.valueOf(request.mission())),
                        sects().take(sheet, request.mission(), day)));
                case "HAND_IN" -> scenes.add(scene(life, day, "SECT", Map.of("handedIn", String.valueOf(request.mission())),
                        sects().handIn(sheet, request.mission(), day)));
                case "GUARD_DUTY" -> {
                    Sects.Guarded guarded = sects().guard(sheet, request.mission(), day);
                    if (day + guarded.days() >= Cultivation.deathDay(sheet)) throw bad("You don't have that many days left.");
                    day += guarded.days();
                    Cultivation.heal(sheet, day);
                    scenes.add(scene(life, day, "SECT", Map.of("guarded", String.valueOf(request.mission())), guarded.text()));
                }
                case "TREASURY_BUY" -> {
                    if (!sects().atSect(sheet)) throw bad("The treasury is at your sect.");
                    if (request.item() == null) throw bad("Which treasure?");
                    scenes.add(scene(life, day, "SECT", Map.of("bought", request.item()), sects().buy(sheet, request.item())));
                }
                case "PROMOTE" -> {
                    if (!sects().atSect(sheet)) throw bad("Ranks are given at your sect.");
                    Sects.Rank rank = sects().promote(sheet);
                    scenes.add(scene(life, day, "SECT", Map.of("rank", rank.name()), "The sect raises you to " + rank.label() + "."));
                }
                case "BUY" -> {
                    servicesOpen(state, sheet);
                    scenes.add(buy(life, sheet, day, request));
                }
                case "SELL" -> {
                    servicesOpen(state, sheet);
                    scenes.add(sell(life, sheet, day, request));
                }
                case "BID" -> {
                    if (state.auction == null) servicesOpen(state, sheet);
                    day = bid(world, life, state, sheet, day, request, scenes);
                }
                case "CONSIGN" -> {
                    servicesOpen(state, sheet);
                    scenes.add(consign(life, sheet, day, request));
                }
                case "CHALLENGE_LORD" -> day = challengeLord(world, life, state, sheet, day, scenes);
                case "SET_TOLLS" -> scenes.add(setTolls(life, sheet, day, request.choice()));
                case "USE" -> {
                    if (request.item() == null) throw bad("Use what?");
                    Items.Used used = items.use(sheet, request.item(), day, rng(world, state));
                    day += used.days();
                    Cultivation.heal(sheet, day);
                    scenes.add(scene(life, day, "ITEM", Map.of("used", request.item()), used.text()));
                }
                case "EQUIP" -> {
                    if (request.item() == null) throw bad("Equip what?");
                    String old = items.equip(sheet, request.item(), request.slot());
                    scenes.add(scene(life, day, "ITEM", Map.of("equipped", request.item()), "You equip the " + PlainText.itemName(request.item())
                            + (old == null ? "." : ", and put away the " + PlainText.itemName(old) + ".")));
                }
                case "UNEQUIP" -> {
                    if (request.slot() == null) throw bad("Which slot?");
                    String old = items.unequip(sheet, request.slot());
                    scenes.add(scene(life, day, "ITEM", Map.of("unequipped", old), "You put away the " + PlainText.itemName(old) + "."));
                }
                case "CHOOSE" -> day = choose(world, life, state, sheet, day, request.choice(), scenes);
                case "EXPLORE" -> day = explore(world, life, state, sheet, day, request.days() == null ? 1 : request.days(), scenes);
                case "TRAVEL" -> day = travel(world, life, state, sheet, day, request.to(), scenes);
                case "FIGHT" -> {
                    if (request.move() == null || request.move().type() == null) throw bad("Which move?");
                    day = fightMove(world, life, state, sheet, day, List.of(request.move()), scenes);
                }
                case "AUTO_FIGHT" -> {
                    if (state.fight.elite || state.fight.deathFight || state.fight.lethal) throw bad("Auto-battle is for normal fights. This one needs your hand.");
                    day = autoFight(world, life, state, sheet, day, scenes);
                }
                case "MEDITATE" -> {
                    String root = root(request.root());
                    Cultivation.Until until = request.until() == null ? Cultivation.Until.LAYER : Cultivation.Until.valueOf(request.until());
                    double cycles = request.cycles() == null ? 0 : request.cycles();
                    if (until == Cultivation.Until.CYCLES && (cycles <= 0 || cycles > 10_000)) throw bad("Meditate for 1 to 10,000 cycles.");
                    if (until == Cultivation.Until.DAYS) {
                        // Meditate for a set number of days, sent as days
                        if (request.days() == null || request.days() < 1 || request.days() > MAX_REST_DAYS) throw bad("Meditate for 1 to " + MAX_REST_DAYS + " days.");
                        cycles = request.days();
                    }
                    if (until == Cultivation.Until.STONES) {
                        // Meditate on a set number of spirit stones, sent as count
                        if (request.count() == null || request.count() < 1) throw bad("How many spirit stones?");
                        if (request.count() > sheet.stones) throw bad("You carry only " + sheet.stones + " spirit stones.");
                        cycles = request.count();
                    }
                    Cultivation.Meditation m = Cultivation.meditate(sheet, root, until, cycles, day, meditationPlace(sheet, state, day));
                    secludedFrom = day;
                    day += m.days();
                    Cultivation.heal(sheet, day);
                    scenes.add(scene(life, day, "MEDITATE", m, PlainText.meditation(m, sheet)));
                    if (m.stop() == Cultivation.Stop.OLD_AGE) scenes.add(die(world, life, state, sheet, day));
                }
                case "BREAKTHROUGH" -> {
                    String root = root(request.root());
                    Cultivation.Breakthrough b = Cultivation.breakthrough(sheet, root, day, rng(world, state),
                            cavePlace(sheet), protector(sheet));
                    day += 1;
                    // A life's first major breakthrough: its heart demon, written for where the life began
                    if (b.fromLevel() % 10 == 0 && sheet.flags.add("heart_demon.first")) {
                        scenes.add(scene(life, day, "HEART_DEMON", Map.of("passed", b.heartDemonPassed()),
                                PlainText.heartDemon(sheet.origin, sheet.flags.contains("hunter.father_missing"), b.heartDemonPassed())));
                    }
                    scenes.add(scene(life, day, "BREAKTHROUGH", b, PlainText.breakthrough(b)));
                    if (b.outcome() == Cultivation.Outcome.SUCCESS) {
                        for (String line : Spirits.onBreakthrough(sheet.spirits, sheet.equipped.values())) {
                            scenes.add(scene(life, day, "SPIRIT", Map.of("grew", true), line));
                        }
                    }
                    // The world's first breakthrough that holds: that night, the first Thread dream
                    if (b.outcome() == Cultivation.Outcome.SUCCESS && !Boolean.TRUE.equals(state.flags.get("thread.first_dream"))) {
                        state.flags.put("thread.first_dream", true);
                        sheet.flags.add("thread.dream_1");
                        scenes.add(scene(life, day, "DREAM", Map.of("thread", 1), PlainText.firstThreadDream()));
                    }
                    if (b.outcome() == Cultivation.Outcome.TRIBULATION) {
                        int bolts = Cultivation.tribulationBolts(Realms.realm(b.toLevel()));
                        OpenFight fight = lightning(world, state, sheet, day, bolts, b.toLevel(), "Heaven's Tribulation");
                        fight.tribulationRoot = b.root();
                        fight.tribulationLevel = b.toLevel();
                        day = startFight(world, life, state, sheet, day, fight, scenes);
                    }
                }
                case "ENTER_REALM" -> day = enterRealm(world, life, state, sheet, day, scenes);
                case "VISIT_SITE" -> day = visitSite(world, life, state, sheet, day, request.choice(), scenes);
                case "REALM_NODE" -> day = realmNode(world, life, state, sheet, day, request.choice(), scenes);
                case "ASCEND" -> {
                    String why = Cultivation.whyNotAscend(sheet, day, atGate(sheet));
                    if (why != null) throw bad("Not yet: " + why + ".");
                    scenes.add(scene(life, day, "ASCEND", Map.of("region", sheet.region), PlainText.ascensionCalled()));
                    OpenFight fight = lightning(world, state, sheet, day, Cultivation.ASCENSION_BOLTS, Realms.MAX_LEVEL,
                            "The Last Tribulation");
                    fight.ascension = true;
                    day = startFight(world, life, state, sheet, day, fight, scenes);
                }
                case "REST" -> {
                    int days = request.days() == null ? 1 : request.days();
                    if (days < 1 || days > MAX_REST_DAYS) throw bad("Rest for 1 to " + MAX_REST_DAYS + " days.");
                    int death = Cultivation.deathDay(sheet);
                    boolean dies = day + days >= death;
                    if (dies) days = death - day;
                    boolean wasInjured = sheet.injuredOn(day);
                    day += days;
                    Cultivation.heal(sheet, day);
                    scenes.add(scene(life, day, "REST", Map.of("days", days), PlainText.rest(days, wasInjured && sheet.injury == null)));
                    if (dies) scenes.add(die(world, life, state, sheet, day));
                }
                case "SET_STONES" -> {
                    if (!"ON".equals(request.choice()) && !"OFF".equals(request.choice())) throw bad("Choose ON or OFF.");
                    sheet.useStones = "ON".equals(request.choice());
                    scenes.add(scene(life, day, "FOCUS", Map.of("useStones", sheet.useStones), sheet.useStones
                            ? "You set spirit stones out before you. Meditation will draw on them."
                            : "You put the spirit stones away. Meditation will draw only on the thin Qi of the air, at a quarter of the speed."));
                }
                case "PLACE_STATS" -> {
                    Map<Attribute, Integer> add = new EnumMap<>(Attribute.class);
                    if (request.focus() != null) request.focus().forEach((stat, n) -> {
                        if (n != null && n > 0) add.put(stat, n);
                    });
                    try {
                        Cultivation.place(sheet, add);
                    } catch (IllegalStateException e) {
                        throw bad(e.getMessage());
                    }
                    scenes.add(scene(life, day, "FOCUS", add, "You place free stat points: " + add.entrySet().stream()
                            .map(e -> "+" + e.getValue() + " " + PlainText.label(e.getKey().name()))
                            .collect(java.util.stream.Collectors.joining(", ")) + "."));
                }
                case "CRAFT" -> {
                    if (request.item() == null) throw bad("Craft what?");
                    com.cerouno.mythrift.games.xianxia.world.item.Crafting.Result made;
                    try {
                        boolean room = atAbode(sheet) && seatHall(state, sheet, crafting.recipe(request.item()).art(), day);
                        made = crafting.craft(sheet, request.item(), rng(world, state), day, request.choice(), room ? 10 : 0, room ? 0.8 : 1);
                    } catch (IllegalStateException | IllegalArgumentException e) {
                        throw bad(e.getMessage());
                    }
                    int death = Cultivation.deathDay(sheet);
                    boolean dies = day + made.days() >= death;
                    day = Math.min(day + made.days(), death);
                    String where = switch (crafting.recipe(request.item()).art()) {
                        case "alchemy" -> "at the furnace";
                        case "talisman" -> "over the talisman paper";
                        default -> "at the forge";
                    };
                    String text = "You spend " + PlainText.span(made.days()) + " " + where + ". "
                            + (made.made() != null
                            ? "Out comes " + PlainText.itemName(made.made()) + (made.count() > 1 ? " ×" + made.count() : "") + "."
                            : "It fails" + (made.injury() != null ? " with a bang: a Light injury" : "") + ". The materials are gone.")
                            + " (" + made.stones() + " stones of fuel; roll " + made.roll() + " + skill " + made.score() + ".)"
                            + " " + Jobs.label(made.job()) + " +" + made.xp() + " XP"
                            + (made.levelUp() ? ": " + Jobs.label(made.job()) + " rises to Lv " + made.jobLevel() + "." : ".");
                    scenes.add(scene(life, day, "CRAFT", made, text));
                    if (dies) scenes.add(die(world, life, state, sheet, day));
                }
                case "FULFIL_COMMISSION" -> {
                    servicesOpen(state, sheet);
                    scenes.add(fulfil(life, state, sheet, day, request.choice()));
                }
                case "LEAVE_SECT" -> scenes.add(leaveSect(life, sheet, day));
                case "SECLUSION" -> scenes.add(seclusion(life, sheet, day, request.points()));
                case "ENTER_CONTEST" -> day = enterContest(world, life, state, sheet, day, scenes);
                case "DONATE" -> scenes.add(donate(life, sheet, day, request));
                case "SECT_HEAL" -> scenes.add(sectHeal(life, sheet, day));
                case "INVITE_COMPANION" -> scenes.add(invite(life, state, sheet, day, request.choice()));
                case "HIRE_GUARD" -> {
                    servicesOpen(state, sheet);
                    scenes.add(hireGuard(world, life, state, sheet, day));
                }
                case "SECT_COMPANION" -> scenes.add(request.choice() != null && sheet.foundedSect != null
                        ? ownSectCompanion(life, state, sheet, day, request.choice()) : sectCompanion(world, life, state, sheet, day));
                case "DISMISS_COMPANION" -> scenes.add(dismiss(life, state, sheet, day, request.choice()));
                case "SET_STANCE" -> scenes.add(setStance(life, state, sheet, day, request.choice(), request.slot()));
                case "GIFT" -> scenes.add(gift(life, state, sheet, day, request.choice(), request.item()));
                case "COMPANION_QUEST" -> day = companionQuest(world, life, state, sheet, day, request.choice(), scenes);
                case "BIND" -> day = bind(life, sheet, day, request.item(), scenes);
                case "UNBIND" -> day = unbind(life, sheet, day, request.item(), scenes);
                case "REFINE_BOUND" -> day = refineBound(life, sheet, day, request.item(), scenes);
                case "CHOOSE_FORK" -> scenes.add(chooseFork(life, sheet, day, request));
                case "SET_LOADOUT" -> scenes.add(setLoadout(life, sheet, day, request.skills()));
                case "CLAIM_ABODE" -> scenes.add(claimAbode(life, state, sheet, day, request.choice()));
                case "SEIZE_ABODE" -> day = seizeAbode(world, life, state, sheet, day, request.choice(), scenes);
                case "BUILD_ABODE" -> scenes.add(buildAbode(life, sheet, day, request.item()));
                case "COLLECT_ABODE" -> scenes.add(collectAbode(life, sheet, day));
                case "ABANDON_ABODE" -> scenes.add(abandonAbode(life, state, sheet, day));
                case "FOUND_SECT" -> scenes.add(foundSect(life, state, sheet, day, request.choice(), request.branch()));
                case "RECRUIT" -> scenes.add(recruit(world, life, state, sheet, day));
                case "TAKE_DISCIPLE" -> scenes.add(takeDisciple(life, state, sheet, day, request.choice()));
                case "PROMOTE_DISCIPLE" -> scenes.add(promoteDisciple(life, state, sheet, day, request.choice()));
                case "POST_MISSION" -> scenes.add(postMission(life, state, sheet, day, request.choice(), request.item(), request.mission(), request.count()));
                case "SECT_POSTS" -> scenes.add(sectPosts(life, state, sheet, day, request.item(), request.count()));
                case "SECT_HEAD" -> scenes.add(sectHead(life, state, sheet, day, request.item(), request.choice()));
                case "SECT_SPLIT" -> scenes.add(sectSplit(life, state, sheet, day, request.choice()));
                case "SECT_TRAINING_HOLD" -> scenes.add(sectTrainingHold(life, state, sheet, day, request.count()));
                case "SECT_HALL_USE" -> scenes.add(sectHallUse(life, state, sheet, day, request.item(), request.choice()));
                case "SECT_ART" -> scenes.add(sectArt(life, state, sheet, day, request.branch()));
                case "RELOCATE_SECT" -> day = relocateSect(world, life, state, sheet, day, request.choice(), scenes);
                case "SECT_BUILD" -> scenes.add(sectBuild(life, state, sheet, day, request.item()));
                case "SECT_STIPEND" -> scenes.add(sectStipend(life, state, sheet, day, request.choice()));
                case "SECT_TREASURY" -> scenes.add(sectTreasury(life, state, sheet, day, request.choice(), request.count()));
                case "DECLARE_WAR" -> {
                    // A Loyal companion of that sect won't stand for it
                    orderRefusals(life, state, sheet, day, Bonds.Order.AGAINST_ITS_SECT, request.choice(), scenes);
                    scenes.add(declareWar(life, state, sheet, day, request.choice()));
                }
                case "RETURN_TO_SECT" -> scenes.add(returnToSect(life, state, sheet, day, request.choice()));
                case "SPEND_BRANCH_POINTS" -> {
                    if (request.branch() == null) throw bad("Which branch?");
                    int points = request.points() == null ? 1 : request.points();
                    int level = Cultivation.spendBranchPoints(sheet, request.branch(), points);
                    ArtCatalog.ArtDef branch = arts.get(request.branch());
                    scenes.add(scene(life, day, "BRANCH", Map.of("branch", branch.id(), "level", level),
                            branch.name() + " rises to Lv " + level + "."));
                }
                default -> throw bad("Unknown action " + request.type() + ".");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw bad(e.getMessage());
        }

        if ("ALIVE".equals(life.getStatus()) && state.fight == null && state.event == null && state.auction == null && state.realm == null
                && LORD_STOP_ACTIONS.contains(request.type()) && day > dayStart) {
            day = lordMen(world, life, state, sheet, day, "TRAVEL".equals(request.type()) ? 1 : day - dayStart, scenes);
        }
        if (!sheet.leftBehind.isEmpty()) {
            scenes.add(scene(life, day, "ITEM", Map.of("leftBehind", new LinkedHashMap<>(sheet.leftBehind)), "Your pack is full ("
                    + sheet.carryLimit() + " stacks). You leave behind " + PlainText.items(sheet.leftBehind)
                    + ". A storage ring would hold more."));
            sheet.leftBehind.clear();
        }
        if ("ALIVE".equals(life.getStatus())) {
            // After a long meditation the world's news is gathered into one seclusion report, not scattered lines
            boolean report = secludedFrom >= 0 && day - secludedFrom >= SECLUSION_REPORT_DAYS;
            List<String> news = new ArrayList<>();
            for (String line : NpcTicks.tick(state, day, rng(world, state))) {
                if (report) news.add(line);
                else scenes.add(scene(life, day, "NEWS", Map.of(), line));
            }
            java.util.Set<Integer> keep = new java.util.HashSet<>();
            sheet.companions.forEach(c -> keep.add(c.npcId));
            NpcTicks.forget(state.npcs, keep);
            // NPCs from before personalities get theirs, the same every time
            for (Npc n : state.npcs) if (n.traits.isEmpty()) NpcTicks.personality(n, new Rng(n.id * 7919L + 13));
            for (String line : keepRivals(world, life, state, sheet, day)) {
                if (report) news.add(line);
                else scenes.add(scene(life, day, "NEWS", Map.of("rivals", true), line));
            }
            for (String line : warTick(world, state, sheet, day)) {
                if (report) news.add(line);
                else scenes.add(scene(life, day, "NEWS", Map.of("war", true), line));
            }
            for (String line : abodeTick(world, sheet, day)) {
                if (report) news.add(line);
                else scenes.add(scene(life, day, "ABODE", Map.of("raid", true), line));
            }
            for (String line : ownSectTick(world, state, sheet, day)) {
                if (report) news.add(line);
                else scenes.add(scene(life, day, "SECT", Map.of("own", true), line));
            }
            bondTick(world, life, state, sheet, day, scenes);
            bondMarks(world, life, state, sheet, day, scenes);
            for (String line : dutyTick(sheet, day)) scenes.add(scene(life, day, "SECT", Map.of("duty", true), line));
            Sects.Stipend pay = sects().stipend(sheet, day, wasAtSect);
            if (pay != null) {
                sheet.stones += pay.stones();
                scenes.add(scene(life, day, "SECT", Map.of("stipend", pay.stones(), "weeks", pay.weeks()), PlainText.stipend(pay, sects().rank(sheet).label())));
            }
            int realm = sheet.highestRealm();
            if (Cultivation.age(sheet, day) >= Cultivation.lifespanYears(sheet) * 0.9 && sheet.oldAgeWarned < Math.max(1, realm)) {
                sheet.oldAgeWarned = Math.max(1, realm);
                scenes.add(scene(life, day, "NEWS", Map.of("warning", "old_age"), PlainText.oldAgeWarning(sheet, day)));
            }
            if (report) scenes.add(scene(life, day, "NEWS", Map.of("seclusion", true), seclusionReport(life, state, sheet, secludedFrom, day, news)));
        }
        world.setDay(day);
        world.setStateJson(write(state));
        save(life, sheet);
        return new ActionResult(scenes.stream().map(this::sceneWithLog).toList(), view(world, life));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SceneView> scenes(Long userId, Long worldId, int page) {
        owned(userId, worldId);
        DtXxLife life = lifeRepository.findFirstByWorldIdOrderByNumberDesc(worldId).orElse(null);
        if (life == null) return List.of();
        return sceneRepository.findAllByLifeIdOrderByIdDesc(life.getId(), PageRequest.of(Math.max(0, page), 20))
                .map(this::sceneView).getContent();
    }

    @Override
    public MapView map(Long userId, Long worldId) {
        worldRegions.remove();
        currentState.remove();
        WorldState state = null;
        if (worldId != null) {
            DtXxWorld world = owned(userId, worldId);
            state = state(world);
        }
        List<MapSlot> slots = state == null || state.frontier == null ? List.of() : state.frontier.stream().filter(Frontier.Slot::open)
                .map(f -> new MapSlot(f.id, f.from, (f.coast ? "a sea voyage, " : "") + "tier " + f.lo + (f.hi > f.lo ? "–" + f.hi : ""), f.x, f.y, f.coast)).toList();
        if (state == null) slots = Frontier.anchors().stream()
                .map(f -> new MapSlot(f.id, f.from, "tier " + f.lo + "–" + f.hi, f.x, f.y, false)).toList();
        final List<MapSlot> uncharted = slots;
        List<MapContinent> continents = new ArrayList<>();
        continents.add(new MapContinent(RegionCatalog.Region.FIRST_CONTINENT, "The Broken Sky Continent", "Where it began."));
        if (state != null) state.continents.forEach(c -> continents.add(new MapContinent(c.id, c.name, c.line)));
        return map(uncharted, continents);
    }

    private MapView map(List<MapSlot> uncharted, List<MapContinent> continents) {
        return new MapView(
                regions().regions().stream().map(r -> new MapRegion(r.id(), r.name(), r.tier(), r.controller(), r.line(), r.x(), r.y(),
                        r.levelRange() == null ? null : r.levelRange().label(), r.continentOrFirst())).toList(),
                regions().roads().stream().map(r -> new MapRoad(r.from(), r.to(), r.days())).toList(), uncharted, continents);
    }

    // ---- Exploring, travel and fights (00-overview.md "Exploring", 12-world-map.md, 05-combat.md) ----

    /** Explores day by day: each day rolls an encounter. A fight stops the outing. Returns the day it ends on. */
    private int explore(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, int days,
                        List<DtXxScene> scenes) {
        if (days < 1 || days > MAX_EXPLORE_DAYS) throw bad("Explore for 1 to " + MAX_EXPLORE_DAYS + " days.");
        return exploreDays(world, life, state, sheet, day, days, scenes, null);
    }

    /**
     * Days in the wilds. Without an expedition, the plain explore: what's gathered goes straight into the pack. On one
     * (31-expeditions.md), each day goes a day deeper: the focus tilts what the days bring, fights come oftener and from
     * higher in the region's range, finds are more and better, and what's gathered goes into the haul.
     */
    private int exploreDays(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, int days,
                            List<DtXxScene> scenes, Expeditions.Expedition exp) {
        RegionCatalog.Region region = regions().region(sheet.region);
        Rng rng = rng(world, state);
        int death = Cultivation.deathDay(sheet);
        Map<String, Integer> gathered = new LinkedHashMap<>();
        for (int i = 1; i <= days; i++) {
            day++;
            if (exp != null) exp.depth++;
            if (day >= death) {
                stopOut(life, region, sheet, exp, day, i, gathered, scenes, true);
                scenes.add(die(world, life, state, sheet, day));
                return day;
            }
            CharacterSheet.FollowUp due = Events.dueFollowUp(sheet, day);
            if (due != null) {
                stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                openEvent(world, life, state, sheet, day, eventCatalog.event(due.event()), due.roles(), scenes);
                return day;
            }
            Encounters.Result result = exp == null ? Encounters.roll(region, rng)
                    : Encounters.roll(region, rng, r -> Expeditions.weight(exp, r));
            double siteChance = exp == null ? Sites.NEW_PLACE_CHANCE : Expeditions.discoveryChance(exp, Sites.NEW_PLACE_CHANCE);
            if (result == Encounters.Result.DISCOVERY && rng.chance(siteChance)
                    && state.sites.stream().filter(x -> x.region.equals(region.id())).count() < Sites.PER_REGION) {
                stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                findSite(world, life, state, region, day, rng, scenes);
                return day;
            }
            if (result == Encounters.Result.MEETING && state.fight == null) {
                OpenFight warParty = warAmbush(world, state, sheet, region, day, rng);
                if (warParty != null) {
                    stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                    scenes.add(scene(life, day, "WAR", Map.of("region", region.id()), "Disciples of the enemy sect spot your token, and draw. In wartime, nobody asks questions first."));
                    return startFight(world, life, state, sheet, day, warParty, scenes);
                }
                Npc old = recognises(state, life, rng);
                if (old != null) {
                    stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                    return recognised(world, life, state, sheet, day, old, scenes);
                }
            }
            if (result == Encounters.Result.MEETING && state.fight == null) {
                Npc rival = rivalChallenge(state, sheet, life, day, rng);
                if (rival != null) {
                    stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                    return rivalDuel(world, life, state, sheet, day, rival, scenes);
                }
            }
            if (result == Encounters.Result.DISCOVERY || result == Encounters.Result.MEETING || result == Encounters.Result.STORY) {
                List<EventDef> fit = Events.eligible(eventCatalog, sheet, state, region.id(), region.tier(), day);
                if (!fit.isEmpty()) {
                    stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                    openEvent(world, life, state, sheet, day, Events.pick(fit, rng), Map.of(), scenes);
                    return day;
                }
            }
            WorldState.Legacy legacy = state.legacies.stream()
                    .filter(l -> !l.found && l.region.equals(region.id()) && l.life < life.getNumber()).findFirst().orElse(null);
            if (legacy != null && rng.chance(exp == null ? 0.1 : Expeditions.discoveryChance(exp, 0.1))) {
                legacy.found = true;
                String found;
                if (legacy.looted) {
                    found = "A cave mouth you've never seen, and yet your feet knew the way. Inside, someone has been here first: nothing left but a cold hearth.";
                } else {
                    legacy.items.forEach(sheet::addItem);
                    for (String key : legacy.items.keySet()) {
                        Spirits.Spirit s = state.spiritMemory.remove(key);
                        if (s != null && Spirits.of(sheet.spirits, key) == null) sheet.spirits.add(s);
                    }
                    sheet.stones += legacy.stones;
                    found = "A cave mouth you've never seen, and yet your feet knew the way. Inside, under dust, the things a past life left behind"
                            + (legacy.items.isEmpty() ? "" : ": " + PlainText.items(legacy.items))
                            + (legacy.stones > 0 ? (legacy.items.isEmpty() ? ": " : ", and ") + legacy.stones + " spirit stones" : "") + ".";
                }
                scenes.add(scene(life, day, "LEGACY", Map.of("life", legacy.life, "looted", legacy.looted), found));
                continue;
            }
            if (result == Encounters.Result.GATHER && exp != null) {
                gathered.merge(Expeditions.gather(region, exp, rng), Expeditions.gatherCount(exp, rng), Integer::sum);
            } else if (result == Encounters.Result.GATHER) {
                gathered.merge(Encounters.gather(region, rng), 1 + rng.nextInt(2), Integer::sum);
            } else if (result == Encounters.Result.FIGHT && day + i <= sheet.concealUntil) {
                // Concealment flags: what would have found you passes by
                gathered.merge(Encounters.gather(region, rng), 1, Integer::sum);
            } else if (result == Encounters.Result.FIGHT && exp != null) {
                OpenFight fight = Encounters.open(sheet, region, Expeditions.pickFight(region, exp.depth, rng), bestiary, rng,
                        fightSeed(world, state), day, Expeditions.deeper(region.levelRange(), exp.depth));
                stopOut(life, region, sheet, exp, day, i, gathered, scenes, false);
                scenes.add(scene(life, day, "EXPEDITION", Map.of("fight", fight.label, "depth", exp.depth),
                        fight.label + (fight.elite ? " block the way: the wilds' own masters, this deep." : " find you, " + exp.depth
                                + (exp.depth == 1 ? " day" : " days") + " out.")));
                return startFight(world, life, state, sheet, day, fight, scenes);
            } else if (result == Encounters.Result.FIGHT) {
                OpenFight fight = Encounters.open(sheet, region, Encounters.pickFight(region, rng), bestiary, rng,
                        fightSeed(world, state), day);
                gathered.forEach(sheet::addItem);
                scenes.add(scene(life, day, "EXPLORE", Map.of("days", i, "gathered", gathered, "fight", fight.label),
                        PlainText.explore(region.name(), i, gathered, i, fight.label)));
                return startFight(world, life, state, sheet, day, fight, scenes);
            }
        }
        if (exp != null) {
            stopOut(life, region, sheet, exp, day, days, gathered, scenes, true);
            return day;
        }
        gathered.forEach(sheet::addItem);
        scenes.add(scene(life, day, "EXPLORE", Map.of("days", days, "gathered", gathered),
                PlainText.explore(region.name(), days, gathered, 0, "")));
        return day;
    }

    /**
     * Where the explore loop stops (an event, a fight, the leg's end): what was gathered goes into the pack, or on an
     * expedition into the haul, with a line about the days. {@code always}: the line even when nothing was gathered.
     */
    private void stopOut(DtXxLife life, RegionCatalog.Region region, CharacterSheet sheet, Expeditions.Expedition exp, int day,
                         int daysOut, Map<String, Integer> gathered, List<DtXxScene> scenes, boolean always) {
        if (exp == null) {
            if (always) {
                gathered.forEach(sheet::addItem);
                scenes.add(scene(life, day, "EXPLORE", Map.of("days", daysOut, "gathered", gathered),
                        PlainText.explore(region.name(), daysOut, gathered, 0, "")));
            } else {
                stopForEvent(life, region, sheet, day, daysOut, gathered, scenes);
            }
            return;
        }
        gathered.forEach((k, n) -> exp.haul.merge(k, n, Integer::sum));
        if (!always && gathered.isEmpty()) return;
        String found = gathered.isEmpty() ? "Nothing worth carrying." : "Into the pack: " + itemList(gathered) + ".";
        scenes.add(scene(life, day, "EXPEDITION", Map.of("depth", exp.depth, "gathered", gathered, "danger", Expeditions.danger(exp.depth)),
                exp.depth + (exp.depth == 1 ? " day" : " days") + " into " + region.name() + ". " + found + " The danger here: "
                        + Expeditions.danger(exp.depth).toLowerCase(java.util.Locale.ROOT) + "."));
    }

    /** The actions the wilds allow while on an expedition: fighting, choosing, the pack, the build, going on or home. */
    private static final java.util.Set<String> OUT_THERE = java.util.Set.of("EXPEDITION_PRESS", "EXPEDITION_RETURN", "CHOOSE", "FIGHT", "AUTO_FIGHT",
            "VISIT_SITE", "USE", "EQUIP", "UNEQUIP", "BIND", "UNBIND", "SET_STONES", "PLACE_STATS", "SET_LOADOUT",
            "SPEND_BRANCH_POINTS", "CHOOSE_FORK", "SET_STANCE", "GIFT", "DISMISS_COMPANION");

    /** Sets out with a focus, and goes the first leg. */
    private int expeditionStart(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String focus,
                                List<DtXxScene> scenes) {
        if (sheet.expedition != null) throw bad("You're already out.");
        Expeditions.Focus f;
        try {
            f = Expeditions.Focus.valueOf(focus == null ? "" : focus.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw bad("Set out to hunt, forage, delve or seek people.");
        }
        RegionCatalog.Region region = regions().region(sheet.region);
        if (region.fights().isEmpty() && region.gather().isEmpty()) throw bad("There are no wilds around " + region.name() + " to go into.");
        Expeditions.Expedition e = new Expeditions.Expedition();
        e.region = region.id();
        e.focus = f;
        e.startDay = day;
        e.wood = SpiritRoots.forager(sheet.spiritRoots);
        sheet.expedition = e;
        sheet.flags.add(Expeditions.FLAG);
        scenes.add(scene(life, day, "EXPEDITION", Map.of("focus", f.name(), "set_out", true),
                "You set out into " + region.name() + " to " + f.line.toLowerCase(java.util.Locale.ROOT) + "."));
        return exploreDays(world, life, state, sheet, day, Expeditions.LEG_DAYS, scenes, e);
    }

    /** Goes a leg deeper. */
    private int expeditionPress(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        Expeditions.Expedition e = sheet.expedition;
        if (e == null) throw bad("You're not out on an expedition.");
        if (e.returning()) throw bad("You've turned for home.");
        return exploreDays(world, life, state, sheet, day, Expeditions.LEG_DAYS, scenes, e);
    }

    /**
     * Turns for home, or goes on with the way home after a fight on it: half the days it took to come out, a fight now
     * and then (shallower the nearer home), and the haul banked at the end.
     */
    private int expeditionHome(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        Expeditions.Expedition e = sheet.expedition;
        if (e == null) throw bad("You're not out on an expedition.");
        RegionCatalog.Region region = regions().region(e.region);
        if (!e.returning()) {
            e.homeLeft = Expeditions.daysHome(e.depth);
            scenes.add(scene(life, day, "EXPEDITION", Map.of("home", e.homeLeft), "You turn for home: "
                    + e.homeLeft + (e.homeLeft == 1 ? " day" : " days") + " back the way you came."));
        }
        Rng rng = rng(world, state);
        int death = Cultivation.deathDay(sheet);
        while (e.homeLeft > 0) {
            day++;
            e.homeLeft--;
            if (day >= death) {
                scenes.add(die(world, life, state, sheet, day));
                return day;
            }
            if (!region.fights().isEmpty() && rng.chance(Expeditions.HOME_FIGHT_CHANCE)) {
                int depth = 2 * e.homeLeft;
                OpenFight fight = Encounters.open(sheet, region, Expeditions.pickFight(region, depth, rng), bestiary, rng,
                        fightSeed(world, state), day, Expeditions.deeper(region.levelRange(), depth));
                scenes.add(scene(life, day, "EXPEDITION", Map.of("fight", fight.label, "home", e.homeLeft),
                        "On the way home, " + fight.label + " cut across your path."));
                return startFight(world, life, state, sheet, day, fight, scenes);
            }
        }
        comeHome(life, sheet, day, scenes, "You come out of the wilds of " + region.name() + " after "
                + (day - e.startDay) + " days.");
        return day;
    }

    /** The expedition ends: the haul goes into the pack. */
    private void comeHome(DtXxLife life, CharacterSheet sheet, int day, List<DtXxScene> scenes, String line) {
        Expeditions.Expedition e = sheet.expedition;
        if (e == null) return;
        e.haul.forEach(sheet::addItem);
        scenes.add(scene(life, day, "EXPEDITION", Map.of("home", 0, "haul", e.haul),
                line + (e.haul.isEmpty() ? " Empty-handed." : " You bring back " + itemList(e.haul) + ".")));
        sheet.expedition = null;
        sheet.flags.remove(Expeditions.FLAG);
    }

    /** Takes a road to a neighbouring region. Each day on it may bring a fight; after the fight the road goes on. */
    private int travel(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String to,
                       List<DtXxScene> scenes) {
        if (to == null) throw bad("Where to?");
        final String target = to;
        roadsOpen(state, sheet, to);
        if (!regions().has(to) && frontier(state).stream().anyMatch(x -> x.id.equals(target))) {
            String found = discover(world, life, state, sheet, day, to, scenes);
            if (found == null) return day + Math.max(1, frontierSlot(state, to).days / 2);
            return travel(world, life, state, sheet, day, found, scenes);
        }
        RegionCatalog.Region from = regions().region(sheet.region);
        RegionCatalog.Road road = regions().road(from.id(), to)
                .orElseThrow(() -> bad("No road leads from " + from.name() + " to " + (regions().has(to) ? regions().region(to).name() : to) + "."));
        RegionCatalog.Region dest = regions().region(to);
        Rng rng = rng(world, state);
        int death = Cultivation.deathDay(sheet);
        for (int i = 1; i <= road.days(); i++) {
            day++;
            if (day >= death) {
                scenes.add(scene(life, day, "TRAVEL", Map.of("from", from.id(), "to", to), PlainText.travel(from.name(), dest.name(), i, false)));
                scenes.add(die(world, life, state, sheet, day));
                return day;
            }
            if (rng.chance(Encounters.ROAD_FIGHT_CHANCE)) {
                // The first half of the road belongs to where you left, the rest to where you're going.
                RegionCatalog.Region side = i <= (road.days() + 1) / 2 ? from : dest;
                if (side.fights().isEmpty()) side = from.fights().isEmpty() ? dest : from;
                if (side.fights().isEmpty()) continue;
                OpenFight fight = Encounters.open(sheet, side, Encounters.pickFight(side, rng), bestiary, rng,
                        fightSeed(world, state), day);
                fight.travelTo = to;
                fight.travelDaysLeft = road.days() - i;
                scenes.add(scene(life, day, "TRAVEL", Map.of("from", from.id(), "to", to, "fight", fight.label),
                        PlainText.roadFight(dest.name(), i, fight.label)));
                return startFight(world, life, state, sheet, day, fight, scenes);
            }
        }
        sheet.region = to;
        scenes.add(scene(life, day, "TRAVEL", Map.of("from", from.id(), "to", to, "days", road.days()),
                PlainText.travel(from.name(), dest.name(), road.days(), true)));
        for (String line : sects().onArrive(sheet, to, day)) scenes.add(scene(life, day, "SECT", Map.of("arrived", to), line));
        return day;
    }

    private int startFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, OpenFight fight,
                           List<DtXxScene> scenes) {
        if (fight.tribulationRoot == null && !fight.ascension) {
            for (String line : addCompanions(state, sheet, fight, day)) scenes.add(scene(life, day, "COMPANION", Map.of("refused", true), line));
        }
        String warner = ambushWarner(state, sheet, fight, day);
        if (warner != null) {
            fight.warned = true;
            if (!fight.inRealm) fight.hurt = 0;
            scenes.add(scene(life, day, "COMPANION", Map.of("warned", true), warner));
        }
        fight.player = playerSpec(sheet, day).withHp(Math.max(0.05, 1 - fight.hurt));
        fight.pack.clear();
        sheet.items.forEach((key, count) -> {
            if (count != null && count > 0 && fightItem(key) != null) fight.pack.put(key, count);
        });
        state.fight = fight;
        if (fight.lethal) {
            scenes.add(scene(life, day, "FIGHT", Map.of("label", fight.label, "lethal", true),
                    PlainText.lethal(fight.label)));
        }
        return advance(world, life, state, sheet, day, scenes);
    }

    // ---- Fights on battle5 (30-engine-switch.md, stage 4) ----

    /** The player as they come into a fight: attributes (an injury lowers them), arts within their root caps, loadout, gear. */
    private LiveFights.Spec playerSpec(CharacterSheet sheet, int day) {
        Spirits.Spirit ws = Spirits.of(sheet.spirits, sheet.equipped.get(Items.WEAPON));
        Spirits.Spirit as = Spirits.of(sheet.spirits, sheet.equipped.get(Items.ARMOUR));
        LiveFights.Spec s = LiveFights.player(sheet, day, fightLoadout(sheet), Spirits.weapon(items.weaponOf(sheet), ws),
                Spirits.armour(items.armourOf(sheet), as));
        if (ws == null && as == null) return s;
        return new LiveFights.Spec(s.name(), s.level(), Spirits.attrs(s.attrs(), ws, as), s.arts(), s.loadout(), s.weapon(), s.armour(),
                s.art(), s.family(), s.hp(), s.roots());
    }

    /** What a carried item does in a fight (battle5), or null when it isn't a fight item. */
    private com.cerouno.mythrift.games.xianxia.battle5.FightItem fightItem(String key) {
        ItemCatalog.ItemDef def = items.catalog().find(key);
        if (def == null) return null;
        int grade = ItemCatalog.gradeOf(key).ordinal();
        return LiveFights.item(key, def.id(), def.name(), def.tierOrOne(), grade);
    }

    /** The fight items an open fight knows: what the player carried in. */
    private Map<String, com.cerouno.mythrift.games.xianxia.battle5.FightItem> fightItems(OpenFight fight) {
        Map<String, com.cerouno.mythrift.games.xianxia.battle5.FightItem> out = new LinkedHashMap<>();
        for (String key : fight.pack.keySet()) {
            com.cerouno.mythrift.games.xianxia.battle5.FightItem it = fightItem(key);
            if (it != null) out.put(key, it);
        }
        return out;
    }

    /** The open fight replayed from its setup and moves (auto: the planner plays the player to the end). */
    private com.cerouno.mythrift.games.xianxia.battle5.LiveFight.State replay(OpenFight fight, boolean auto) {
        return com.cerouno.mythrift.games.xianxia.battle5.LiveFight.play(LiveFights.setup(fight, fightItems(fight)), fight.moves, auto);
    }

    /** An old-style move from the request, as battle5 takes it. */
    private static com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move liveMove(Move m) {
        int target = m.target() == null ? -1 : m.target();
        return switch (m.type()) {
            case SKILL -> com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.skill(m.skill(), target);
            case GUARD -> com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.guard();
            case ITEM -> com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.item(m.skill(), target);
            case FLEE -> com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.flee();
            case END -> com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.end();
            default -> throw new IllegalArgumentException("there's no " + m.type().name().toLowerCase() + " move in this fight");
        };
    }

    /** Checks and records the player's move, then plays the fight on; when it ends, applies the result. */
    private int fightMove(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<Move> moves,
                          List<DtXxScene> scenes) {
        OpenFight fight = state.fight;
        Move move = moves.getFirst();
        if (move.type() == Move.Type.AUTO) return autoFight(world, life, state, sheet, day, scenes);
        if (replay(fight, false).phase() != com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Phase.PLAYER_TURN) throw bad("The fight is already over.");
        List<com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move> before = fight.moves;
        List<com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move> next = new ArrayList<>(before);
        try {
            next.add(liveMove(move));
            fight.moves = next;
            replay(fight, false);
        } catch (IllegalArgumentException e) {
            fight.moves = before;
            throw bad("You can't: " + e.getMessage() + ".");
        }
        return advance(world, life, state, sheet, day, scenes);
    }

    /** AUTO_FIGHT: the planner plays the player's side to the end. */
    private int autoFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        return finishFight(world, life, state, sheet, day, replay(state.fight, true), scenes);
    }

    /** Plays the fight as far as the moves go. When it's over: the aftermath, the scene, and the rest of a road. */
    private int advance(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        com.cerouno.mythrift.games.xianxia.battle5.LiveFight.State st = replay(state.fight, false);
        if (st.phase() == com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Phase.PLAYER_TURN) return day;
        return finishFight(world, life, state, sheet, day, st, scenes);
    }

    /** The outcome as the world reads it. */
    private static Outcome outcomeOf(com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Phase phase) {
        return switch (phase) {
            case WON -> Outcome.PLAYER_WIN;
            case LOST -> Outcome.ENEMY_WIN;
            case FLED -> Outcome.PLAYER_FLED;
            default -> Outcome.DRAW;
        };
    }

    /** A finished fight: items used, the codex, companions, then the aftermath. */
    private int finishFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day,
                            com.cerouno.mythrift.games.xianxia.battle5.LiveFight.State st, List<DtXxScene> scenes) {
        OpenFight fight = state.fight;
        Outcome outcome = outcomeOf(st.phase());
        int rounds = st.fight().round;
        com.cerouno.mythrift.games.xianxia.battle5.Fighter me = st.player();
        double hpShare = me.maxHp > 0 ? Math.max(0, me.hp) / me.maxHp : 1;
        // The fight items used are gone from the pack
        fight.pack.forEach((key, n) -> {
            int used = n - me.pack.getOrDefault(key, 0);
            if (used > 0) sheet.addItem(key, -Math.min(used, sheet.itemCount(key)));
        });
        // The codex: every technique seen used (art:skill)
        // Arts' skills only: Strike, Guard and items aren't entries
        st.fight().usage.keySet().stream().filter(k -> !k.startsWith("?:") && !k.startsWith("item:") && !k.endsWith(":guard")).forEach(state.codex::add);
        companionsAfter(life, state, sheet, fight, st.fight(), outcome, day, scenes);
        List<String> fightLog = st.log() == null ? List.of() : st.log();
        List<int[][]> fightFrames = st.fight().frames == null ? List.of() : st.fight().frames;
        if ((fight.deathFight || fight.lethal) && outcome == Outcome.ENEMY_WIN) {
            state.fight = null;
            Reincarnation.Escape escape = Reincarnation.escape(sheet, day);
            if (escape == null) {
                for (Integer id : fight.eventRoles.values()) {
                    Npc killer = id == null ? null : Events.npc(state, id);
                    if (killer != null && killer.alive) killer.facts.add("killed_you");
                }
                if (fight.hunterId != null) {
                    Npc hunter = Events.npc(state, fight.hunterId);
                    if (hunter != null) hunter.facts.add("killed_you");
                }
                scenes.add(die(world, life, state, sheet, day, "DEATH_FIGHT",
                        "You go down, and this time you don't get up. " + fight.label + " made sure of it. The Wheel turns."));
                return day;
            }
            state.realm = null;
            scenes.add(scene(life, day, "FIGHT", Map.of("label", fight.label, "outcome", outcome.name(), "escape", escape.name(),
                    "log", fightLog), escape.text() + " A Crippling injury, and your progress on this layer is gone."));
            if (fight.eventId != null) day = afterEventFight(world, life, state, sheet, day, fight, outcome, scenes);
            return day;
        }
        boolean won = outcome == Outcome.PLAYER_WIN || outcome == Outcome.ENEMY_FLED;
        if (fight.inRealm && state.realm != null && outcome == Outcome.ENEMY_WIN) {
            state.fight = null;
            SecretRealms.Run run = state.realm;
            state.realm = null;
            Cultivation.injure(sheet, Injury.HEAVY, day);
            Map<String, Integer> lost = SecretRealms.loseHalf(run, sheet, rng(world, state));
            scenes.add(scene(life, day, "FIGHT", Map.of("label", fight.label, "outcome", outcome.name(), "rounds", rounds,
                    "log", fightLog, "lost", lost), "You go down, and the realm spits you out onto "
                    + secretRealms.realm(run.id).outsideOr() + ". "
                    + "A Heavy injury." + (lost.isEmpty() ? "" : " Half of what you found is gone: " + itemList(lost) + ".")));
            return day;
        }
        if (fight.ascension && won) {
            state.fight = null;
            scenes.add(scene(life, day, "FIGHT", Map.of("label", fight.label, "outcome", outcome.name(), "rounds", rounds,
                    "log", fightLog), "The lightning is spent."));
            scenes.add(die(world, life, state, sheet, day, "ASCENDED", PlainText.ascended(sheet)));
            return day;
        }
        Encounters.Aftermath aftermath = Encounters.resolve(sheet, fight, outcome, day, rng(world, state), hpShare);
        state.fight = null;
        if (fight.tribulationRoot != null) {
            String line = won ? PlainText.tribulationPassed(fight.tribulationRoot, fight.tribulationLevel,
                    Cultivation.passTribulation(sheet, fight.tribulationRoot, fight.tribulationLevel)) : PlainText.tribulationHeld();
            scenes.add(scene(life, day, "TRIBULATION", Map.of("root", fight.tribulationRoot, "passed", won,
                    "level", sheet.level(fight.tribulationRoot)), line));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("label", fight.label);
        result.put("elite", fight.elite);
        result.put("outcome", outcome.name());
        result.put("rounds", rounds);
        result.put("aftermath", aftermath);
        result.put("log", fightLog);
        result.put("frames", fightFrames);
        scenes.add(scene(life, day, "FIGHT", result, PlainText.fightEnd(fight.label, rounds, aftermath)));
        // Beaten out in the wilds: someone finds you and carries you home, and half the haul is gone
        boolean expeditionLost = sheet.expedition != null && outcome == Outcome.ENEMY_WIN;
        if (expeditionLost) {
            Map<String, Integer> lost = Expeditions.loseHalf(sheet.expedition);
            comeHome(life, sheet, day, scenes, "A woodcutter finds you where you fell and gets you out of the wilds."
                    + (lost.isEmpty() ? "" : " Half of what you gathered is gone: " + itemList(lost) + "."));
        }
        if (fight.elite && won && fight.tribulationRoot == null) {
            String loot = gearLoot(world, state, fight);
            if (loot != null) {
                sheet.addItem(loot, 1);
                if (state.realm != null && fight.inRealm) state.realm.found.merge(loot, 1, Integer::sum);
                scenes.add(scene(life, day, "LOOT", Map.of("item", loot), "Among what the alpha leaves: " + PlainText.itemName(loot)
                        + items.bonusLine(loot) + "."));
            }
        }
        if (outcome == Outcome.PLAYER_WIN || outcome == Outcome.ENEMY_FLED) {
            for (String line : sects().onFightWon(sheet, fight, day)) scenes.add(scene(life, day, "SECT", Map.of("hunt", true), line));
            for (String line : Spirits.onWin(sheet.spirits, sheet.equipped.values(), sheet.bound, owned(sheet))) {
                scenes.add(scene(life, day, "SPIRIT", Map.of("grew", true), line));
            }
        }
        if (fight.robberId != null) robberAfter(life, state, sheet, fight, won, day, scenes);
        if (fight.eventId != null) day = afterEventFight(world, life, state, sheet, day, fight, outcome, scenes);
        if (fight.rivalId != null) rivalAfter(life, state, sheet, fight.rivalId, won, day, scenes);
        if (fight.contestRound > 0) day = contestAfter(world, life, state, sheet, fight.contestRound, won, day, scenes);
        if (won && side(sheet) != null) {
            for (WorldState.War w : state.wars) {
                if (!w.involves(side(sheet))) continue;
                Sects.Sect enemy = sects().sect(w.enemyOf(side(sheet)));
                if (enemy != null && enemy.region().equals(fight.region)
                        && fight.enemies.stream().anyMatch(e -> e.template().equals("sect_elite"))) {
                    w.help.merge(side(sheet), (int) fight.enemies.stream().filter(e -> e.template().equals("sect_elite")).count(), Integer::sum);
                }
            }
        }
        if (fight.hunterId != null && won) {
            Npc hunter = Events.npc(state, fight.hunterId);
            if (hunter != null) {
                hunter.alive = false;
                hunter.diedDay = day;
                hunter.facts.add("killed_by_you");
                scenes.add(scene(life, day, "RIVAL", Map.of("hunter", hunter.id), hunter.name
                        + " falls. Whatever they carried across the Wheel for you ends here."));
            }
        }
        if (fight.siteId != null && won) day = siteTreasure(world, life, state, sheet, day, fight.siteId, scenes);
        if (fight.lordRegion != null) lordAfter(world, life, state, sheet, day, fight.lordRegion, won, scenes);
        if (fight.abodeVein != null && won && fight.relocate) sectSeizedMove(life, state, sheet, day, fight.abodeVein, scenes);
        else if (fight.abodeVein != null && won) abodeSeized(life, state, sheet, day, fight.abodeVein, scenes);
        if (fight.inRealm && state.realm != null) day = afterRealmFight(world, life, state, sheet, day, won, hpShare, aftermath, scenes);
        // A fight on the way home won or fled: the way home goes on
        if (sheet.expedition != null && sheet.expedition.returning() && state.fight == null && !expeditionLost) {
            day = expeditionHome(world, life, state, sheet, day, scenes);
        }
        if (fight.travelTo != null && state.fight == null) {
            day += fight.travelDaysLeft;
            sheet.region = fight.travelTo;
            scenes.add(scene(life, day, "TRAVEL", Map.of("to", fight.travelTo, "days", fight.travelDaysLeft),
                    PlainText.arrive(regions().region(fight.travelTo).name(), fight.travelDaysLeft)));
            for (String line : sects().onArrive(sheet, fight.travelTo, day)) scenes.add(scene(life, day, "SECT", Map.of("arrived", fight.travelTo), line));
        }
        return day;
    }

    // ---- Events (13-events-and-narrator.md) ----

    /** The outing so far, written before an event interrupts it (nothing when it's the first day and nothing was found). */
    private void stopForEvent(DtXxLife life, RegionCatalog.Region region, CharacterSheet sheet, int day, int daysOut,
                              Map<String, Integer> gathered, List<DtXxScene> scenes) {
        gathered.forEach(sheet::addItem);
        if (!gathered.isEmpty() || daysOut > 1) {
            scenes.add(scene(life, day, "EXPLORE", Map.of("days", daysOut, "gathered", gathered),
                    PlainText.explore(region.name(), daysOut, gathered, 0, "")));
        }
    }

    private void openEvent(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, EventDef def,
                           Map<String, Integer> inherit, List<DtXxScene> scenes) {
        // A chain step whose conditions don't hold is skipped (the first-life steps after an opening in a later life).
        if (!Events.holds(def.conditions(), sheet, state)) return;
        OpenEvent open = Events.open(def, sheet, state, sheet.region, day, life.getNumber(), names, rng(world, state), inherit);
        state.event = open;
        scenes.add(scene(life, day, "EVENT", Map.of("event", def.id(), "roles", open.roles),
                Events.fill(def.summary(), def, open.roles, state)));
    }

    /** Takes a choice of the open event: its check, its outcome, then a fight or the next step if it has one. */
    private int choose(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choiceId,
                       List<DtXxScene> scenes) {
        OpenEvent open = state.event;
        EventDef def = eventCatalog.event(open.id);
        EventDef.Choice choice = Events.offered(def, sheet, state).stream().filter(c -> c.id().equals(choiceId)).findFirst()
                .orElseThrow(() -> bad("That choice isn't open to you."));
        boolean success = true;
        String checkLine = "";
        if (choice.check() != null) {
            int chance = Events.chance(Cultivation.stats(sheet, day), choice.check());
            success = rng(world, state).nextInt(100) < chance;
            checkLine = " (" + PlainText.label(choice.check().stat().name()) + " check, " + chance + "%: " + (success ? "success" : "failure") + ")";
        }
        EventDef.Outcome outcome = success ? choice.success() : choice.failure();
        state.event = null;
        Events.Applied applied = Events.apply(outcome, def, open.roles, sheet, state, day);
        day += applied.days();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("event", def.id());
        result.put("choice", choice.id());
        result.put("success", success);
        result.put("roles", open.roles);
        result.put("startsFight", applied.fight() != null);
        String text = choice.label() + checkLine + "." + (applied.lines().isEmpty() ? "" : " " + String.join(" ", applied.lines()));
        scenes.add(scene(life, day, "CHOICE", result, text));
        bondsOnChoice(life, state, sheet, day, outcome, scenes);
        if (day >= Cultivation.deathDay(sheet)) {
            scenes.add(die(world, life, state, sheet, day));
            return day;
        }
        return then(world, life, state, sheet, day, def, open.roles, choice.id(), success, applied, scenes);
    }

    /** What follows an outcome: a fight it starts, or the next event of a chain. */
    private int then(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, EventDef def,
                     Map<String, Integer> roles, String choiceId, boolean success, Events.Applied applied, List<DtXxScene> scenes) {
        if (applied.fight() != null) {
            EventDef.Fight f = applied.fight();
            Bestiary.Template t = bestiary.template(f.template());
            int size = f.count() == null ? t.group().get(0) : f.count();
            // The region sets the enemies' levels, not the player (the event's own group size is kept)
            RegionCatalog.Region here = regions().region(sheet.region);
            OpenFight fight = Encounters.openGroup(sheet, sheet.region, t, size, f.name(), f.elite(),
                    here == null ? null : here.levelRange(), rng(world, state), fightSeed(world, state), day);
            fight.eventId = def.id();
            fight.choiceId = choiceId;
            fight.eventSuccess = success;
            fight.eventRoles = new LinkedHashMap<>(roles);
            fight.hurt = f.hurt() == null ? 0 : f.hurt();
            fight.deathFight = f.death();
            return startFight(world, life, state, sheet, day, fight, scenes);
        }
        if (applied.next() != null) openEvent(world, life, state, sheet, day, eventCatalog.event(applied.next()), roles, scenes);
        return day;
    }

    /** After a fight an event started: the win, loss or flee outcome of the choice that started it. */
    private int afterEventFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, OpenFight fight,
                                Outcome outcome, List<DtXxScene> scenes) {
        EventDef def = eventCatalog.event(fight.eventId);
        EventDef.Choice choice = def.choices().stream().filter(c -> c.id().equals(fight.choiceId)).findFirst().orElse(null);
        if (choice == null) return day;
        EventDef.Outcome started = fight.eventSuccess ? choice.success() : choice.failure();
        if (started == null || started.fight() == null) return day;
        EventDef.Outcome branch = switch (outcome) {
            case PLAYER_WIN, ENEMY_FLED -> started.fight().win();
            case ENEMY_WIN -> started.fight().lose();
            case PLAYER_FLED, DRAW -> started.fight().flee();
        };
        if (branch == null) return day;
        Events.Applied applied = Events.apply(branch, def, fight.eventRoles, sheet, state, day);
        day += applied.days();
        if (!applied.lines().isEmpty()) {
            scenes.add(scene(life, day, "CHOICE", Map.of("event", def.id(), "after", outcome.name(), "roles", fight.eventRoles),
                    String.join(" ", applied.lines())));
        }
        if (applied.next() != null) openEvent(world, life, state, sheet, day, eventCatalog.event(applied.next()), fight.eventRoles, scenes);
        return day;
    }

    private EventView eventView(OpenEvent open, CharacterSheet sheet, WorldState state, int day) {
        EventDef def = eventCatalog.event(open.id);
        Stats stats = Cultivation.stats(sheet, day);
        List<ChoiceView> choices = Events.offered(def, sheet, state).stream().map(c -> new ChoiceView(c.id(), c.label(),
                c.check() == null ? null : PlainText.label(c.check().stat().name()),
                c.check() == null ? null : Events.chance(stats, c.check()))).toList();
        return new EventView(def.id(), Events.fill(def.summary(), def, open.roles, state), choices);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NpcView> people(Long userId, Long worldId) {
        DtXxWorld world = owned(userId, worldId);
        WorldState state = state(world);
        CharacterSheet sheetNow = lifeRepository.findFirstByWorldIdOrderByNumberDesc(world.getId())
                .filter(l -> "ALIVE".equals(l.getStatus())).map(this::sheet).orElse(null);
        List<NpcView> out = new ArrayList<>();
        for (int i = state.npcs.size() - 1; i >= 0; i--) {
            Npc n = state.npcs.get(i);
            int asOf = n.alive ? world.getDay() : n.diedDay;
            final Npc npc = n;
            boolean companion = sheetNow != null && sheetNow.companions.stream().anyMatch(c -> c.npcId == npc.id);
            out.add(new NpcView(n.id, n.name, n.kind, n.region, n.life, n.metDay, List.copyOf(n.facts), n.alive,
                    Math.max(0, NpcTicks.age(n, Math.max(asOf, n.metDay))), Realms.stage(n.level),
                    sheetNow != null && !companion && inviteWhyNot(sheetNow, n) == null, companion, List.copyOf(n.traits), n.goal,
                    NpcTicks.affinity(n), n.gender));
        }
        return out;
    }

    /** An elite fight's chance of a piece of gear of the region's tier, with a rolled bonus (09-items-and-equipment.md, Loot). */
    static final double ELITE_GEAR_CHANCE = 0.25;
    /** A searched ruin of tier 3+ that hides an ancient teleport array to another continent. */
    static final double TELEPORT_ARRAY_CHANCE = 0.15;

    private String gearLoot(DtXxWorld world, WorldState state, OpenFight fight) {
        Rng rng = rng(world, state);
        if (!rng.chance(ELITE_GEAR_CHANCE)) return null;
        int tier = fight.region != null && regions().has(fight.region) ? regions().region(fight.region).tier() : 1;
        List<ItemCatalog.ItemDef> pool = items.catalog().items().stream().filter(d -> d.tierOrOne() == tier
                && (d.kind() == ItemCatalog.Kind.WEAPON || d.kind() == ItemCatalog.Kind.FOCUS || d.kind() == ItemCatalog.Kind.ARMOUR)).toList();
        if (pool.isEmpty()) return null;
        ItemCatalog.ItemDef def = rng.pick(pool);
        int r = rng.nextInt(100);
        String grade = r < 50 ? "LOW" : r < 85 ? "MID" : r < 98 ? "HIGH" : "PEAK";
        String bonus = items.rollBonus(def, rng);
        return def.id() + "@" + grade + (bonus == null ? "" : "~" + bonus);
    }

    // ---- Hidden sites and settlements (21-ai-discovery.md, What can be discovered) ----

    private List<ShopCatalog.Shop> settlementShops(WorldState state) {
        List<ShopCatalog.Shop> out = new ArrayList<>();
        for (Sites.Site site : state.sites) {
            ShopCatalog.Shop shop = Sites.shop(site);
            if (shop != null) out.add(shop);
        }
        return out;
    }

    /** A new place in the region: rolled by the engine, named by the AI when it can be. */
    private void findSite(DtXxWorld world, DtXxLife life, WorldState state, RegionCatalog.Region region, int day, Rng rng,
                          List<DtXxScene> scenes) {
        Sites.Site site = Sites.create("s" + state.nextSite++, region.id(), region.tier(), Sites.rollKind(rng), day, rng);
        java.util.Set<String> used = usedNames();
        String[] card = writeCard(world, Sites.prompt(site, region.name(), used), used);
        if (card != null) {
            site.name = card[0];
            site.line = card[1];
        }
        state.sites.add(site);
        worldShops.set(baseShops.with(settlementShops(state)));
        String what = switch (site.kind) {
            case VILLAGE, HIDDEN_MARKET, ROGUE_CAMP -> " Its people trade with you now: its stalls are with the region's shops.";
            case SPIRIT_VEIN -> " From now on, meditation in " + region.name() + " goes ×" + Sites.SPIRIT_VEIN + " (outside a sect).";
            case SHRINE -> " You can pray there, once a life.";
            default -> " Whatever guards it is still there. Its treasure waits for someone who can take it.";
        };
        scenes.add(scene(life, day, "DISCOVERY", Map.of("site", site.id, "kind", site.kind.name(), "named", card != null),
                "Off the path, a " + site.kind.label() + " no map shows: " + site.name + ". " + site.line + what));
    }

    static final double GENERATED_SECT_CHANCE = 0.3;

    /** A new sect for a discovered region: arts, treasury and missions by the engine; its name by the AI when it can be. */
    private Sects.Sect foundSect(DtXxWorld world, WorldState state, RegionCatalog.Region region, RegionCatalog.Region parent, Rng rng) {
        List<String> arts = new ArrayList<>(this.arts.all().stream().map(ArtCatalog.ArtDef::id).toList());
        List<String> teaches = new ArrayList<>();
        int n = 2 + rng.nextInt(2);
        for (int i = 0; i < n && !arts.isEmpty(); i++) teaches.add(arts.remove(rng.nextInt(arts.size())));
        List<String> treasure = items.catalog().items().stream().filter(d -> d.tierOrOne() == region.tier()
                && (d.kind() == ItemCatalog.Kind.CULT_PILL || d.kind() == ItemCatalog.Kind.BREAKTHROUGH)).map(d -> d.id() + "@MID").toList();
        String hunt = region.fights().isEmpty() ? null : region.fights().getFirst().template();
        String gather = region.gather().isEmpty() ? null : region.gather().getFirst().item();
        String id = "gsect_" + (state.foundSects.size() + 1);
        java.util.Set<String> used = usedNames();
        String[] card = writeCard(world, "A small sect that rules " + region.name() + " (danger tier " + region.tier() + " of 6), teaching "
                + String.join(", ", teaches.stream().map(PlainText::label).toList()) + ".\nNames already used in this world (don't repeat or echo them): "
                + String.join(", ", used) + ".\nWrite its card: its name (a sect, hall, valley or clan) and one line of what it is like.", used);
        String name = card != null ? card[0] : "The " + PlainText.label(teaches.getFirst()) + " Hall of " + region.name().replaceFirst("^The ", "");
        Sects.Sect sect = Sects.generate(id, name, region.id(), region.tier(), parent.id(), teaches, hunt, gather, treasure);
        state.foundSects.add(sect);
        state.foundSectLines.put(id, card != null ? card[1] : "A small sect that keeps to its valleys and trusts no one from the old lands.");
        List<Sects.Sect> sectsNow = new ArrayList<>(state.foundSects);
        sectsNow.addAll(warSects(state));
        worldSects.set(baseSects().with(sectsNow).withHalls(regions()));
        return sect;
    }

    private String siteAction(Sites.Site site, CharacterSheet sheet) {
        return switch (site.kind) {
            case RUIN, CAVE, CAVE_DWELLING -> site.looted ? null : "Search it";
            case SHRINE -> sheet.flags.contains("shrine:" + site.id) ? null : "Pray";
            default -> null;
        };
    }

    private int visitSite(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id,
                          List<DtXxScene> scenes) {
        if (id != null && id.startsWith("sect:")) return askToJoin(life, state, sheet, day, id.substring(5), scenes);
        Sites.Site site = state.sites.stream().filter(x -> x.id.equals(id)).findFirst().orElseThrow(() -> bad("No such place."));
        if (!site.region.equals(sheet.region)) throw bad(site.name + " isn't here.");
        Rng rng = rng(world, state);
        switch (site.kind) {
            case RUIN, CAVE, CAVE_DWELLING -> {
                if (site.looted) throw bad("There's nothing left in " + site.name + ".");
                RegionCatalog.Region region = regions().region(site.region);
                if (region.fights().isEmpty()) return siteTreasure(world, life, state, sheet, day + 1, site.id, scenes);
                Bestiary.Template t = bestiary.template(rng.pick(region.fights()).template());
                OpenFight fight = Encounters.openGroup(sheet, region.id(), t, 1, "Guardian of " + site.name, true,
                        region.levelRange(), rng, fightSeed(world, state), day + 1);
                fight.siteId = site.id;
                scenes.add(scene(life, day + 1, "SITE", Map.of("site", site.id), "You go into " + site.name + ". Something there wakes."));
                return startFight(world, life, state, sheet, day + 1, fight, scenes);
            }
            case SHRINE -> {
                if (!sheet.flags.add("shrine:" + site.id)) throw bad("You've prayed at " + site.name + " in this life already.");
                int chance = Events.chance(Cultivation.stats(sheet, day), new EventDef.Check(Attribute.DAO_HEART, 0.17));
                boolean passed = rng.nextInt(100) < chance;
                if (passed) sheet.bonusStats.merge(Attribute.DAO_HEART, 2, Integer::sum);
                scenes.add(scene(life, day + 1, "SITE", Map.of("site", site.id, "passed", passed), passed
                        ? "You kneel at " + site.name + " until the incense burns out, and something answers (Dao Heart check, " + chance + "%: success). Dao Heart +2."
                        : "You kneel at " + site.name + " until the incense burns out. Nothing answers (Dao Heart check, " + chance + "%: failure)."));
                return day + 1;
            }
            default -> throw bad("There's nothing to do at " + site.name + " but trade or meditate nearby.");
        }
    }

    /** Joining a found sect: it takes anyone at its tier's realm − 1 or above who belongs to no other. */
    private int askToJoin(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String sectId, List<DtXxScene> scenes) {
        Sects.Sect sect = state.foundSects.stream().filter(x -> x.id().equals(sectId)).findFirst().orElseThrow(() -> bad("No such sect."));
        if (!sect.region().equals(sheet.region)) throw bad("The " + sect.name() + " isn't here.");
        if (sheet.sect != null) throw bad("You already belong to a sect.");
        int tier = regions().region(sect.region()).tier();
        if (sheet.highestRealm() < tier - 1) throw bad("The " + sect.name() + " takes no one below realm " + (tier - 1) + ".");
        Sects.join(sheet, sect.id(), Sects.Rank.OUTER);
        scenes.add(scene(life, day + 1, "SECT", Map.of("joined", sect.id()), "The " + sect.name() + " looks you over for a day and lets you in: an outer disciple."));
        return day + 1;
    }

    /** A site's treasure: materials of its tier, spirit stones, and maybe a piece of gear. */
    private int siteTreasure(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id,
                             List<DtXxScene> scenes) {
        Sites.Site site = state.sites.stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
        if (site == null || site.looted) return day;
        site.looted = true;
        Rng rng = rng(world, state);
        Map<String, Integer> found = new LinkedHashMap<>();
        List<ItemCatalog.ItemDef> mats = items.catalog().items().stream()
                .filter(d -> d.kind() == ItemCatalog.Kind.MATERIAL && d.tierOrOne() == site.tier).toList();
        for (int i = 0; i < 3 && !mats.isEmpty(); i++) {
            found.merge(rng.pick(mats).id() + "@" + (rng.nextInt(100) < 60 ? "MID" : "HIGH"), 1, Integer::sum);
        }
        if (rng.chance(0.5)) {
            List<ItemCatalog.ItemDef> gear = items.catalog().items().stream().filter(d -> d.tierOrOne() == site.tier
                    && (d.kind() == ItemCatalog.Kind.WEAPON || d.kind() == ItemCatalog.Kind.FOCUS || d.kind() == ItemCatalog.Kind.ARMOUR)).toList();
            if (!gear.isEmpty()) {
                ItemCatalog.ItemDef def = rng.pick(gear);
                String bonus = items.rollBonus(def, rng);
                found.merge(def.id() + "@" + (rng.nextInt(100) < 70 ? "MID" : "HIGH") + (bonus == null ? "" : "~" + bonus), 1, Integer::sum);
            }
        }
        // A ruin sometimes kept a crafter's book, a tier past its own (10-crafting.md, Books)
        if (site.kind == Sites.Kind.RUIN && rng.chance(0.2)) {
            found.merge("book_" + rng.pick(Jobs.ALL) + "_" + Math.min(6, site.tier + 1), 1, Integer::sum);
        }
        long stones = Math.max(1, Math.round(Items.tierD(site.tier) * 3));
        found.forEach(sheet::addItem);
        sheet.stones += stones;
        scenes.add(scene(life, day, "SITE", Map.of("site", site.id, "found", found, "stones", stones),
                "Deep in " + site.name + ", what it kept: " + PlainText.items(found) + ", and " + stones + " spirit stones."));
        // An ancient teleport array: the other way across to a new continent (21-ai-discovery.md, Continents)
        if (site.kind == Sites.Kind.RUIN && site.tier >= 3 && rng.chance(TELEPORT_ARRAY_CHANCE)) {
            Frontier.Slot array = new Frontier.Slot();
            array.id = "array_" + site.id;
            array.from = site.region;
            array.lo = Math.max(1, site.tier - 1);
            array.hi = Math.min(6, site.tier + 1);
            array.days = 1;
            RegionCatalog.Region here = regions().region(site.region);
            array.x = (here.x() == null ? 50 : here.x()) + 6;
            array.y = (here.y() == null ? 50 : here.y()) - 6;
            array.coast = true;
            frontier(state).add(array);
            scenes.add(scene(life, day, "DISCOVERY", Map.of("array", array.id), "Under the rubble, a ring of runes still holds a faint charge: an ancient teleport array. "
                    + "Where it leads, nobody living knows. It's among the ways out of " + here.name() + " now."));
        }
        return day;
    }

    // ---- The frontier (21-ai-discovery.md) ----

    /** The world's uncharted exits, made from the anchors the first time they're needed. */
    private List<Frontier.Slot> frontier(WorldState state) {
        if (state.frontier == null) state.frontier = new ArrayList<>(Frontier.anchors());
        return state.frontier;
    }

    /** The open exits from a region, for the world being served. */
    private List<Frontier.Slot> frontierFrom(String region) {
        WorldState state = currentState.get();
        if (state == null) return List.of();
        return frontier(state).stream().filter(s -> s.open() && s.from.equals(region)).toList();
    }

    private Frontier.Slot frontierSlot(WorldState state, String id) {
        return frontier(state).stream().filter(s -> s.id.equals(id)).findFirst().orElseThrow(() -> bad("No such way."));
    }

    /**
     * Travels into an uncharted exit: rolls a dead end, or makes the region it leads to (its card written by the AI
     * when it can be, else generated) and opens the exits beyond. Returns the new region's id, or null for a dead end.
     */
    private String discover(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id,
                            List<DtXxScene> scenes) {
        Frontier.Slot slot = frontierSlot(state, id);
        if (slot.region != null) return slot.region;
        if (slot.deadEnd) throw bad("That way is a dead end.");
        if (!slot.from.equals(sheet.region)) throw bad("That way doesn't start here.");
        Rng rng = rng(world, state);
        if (!slot.coast && Frontier.rollDeadEnd(rng)) {
            slot.deadEnd = true;
            slot.deadEndText = Frontier.deadEndText(rng);
            scenes.add(scene(life, day, "DISCOVERY", Map.of("slot", id, "deadEnd", true), slot.deadEndText));
            return null;
        }
        if (slot.coast && slot.continent == null) return voyage(world, life, state, sheet, day, slot, rng, scenes);
        return makeRegion(world, life, state, sheet, day, slot, slot, null, rng, scenes);
    }

    /** Builds the region an exit leads to, saves it, and opens what lies beyond. Returns its id. */
    private String makeRegion(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, Frontier.Slot via,
                              Frontier.Slot slot, Frontier.Continent onto, Rng rng, List<DtXxScene> scenes) {
        String id = slot.id;
        RegionCatalog.Region parent = regions().region(via.from);
        String continentId = via.continent != null ? via.continent : parent.continentOrFirst();
        Frontier.Continent here = onto != null ? onto
                : state.continents.stream().filter(c -> c.id.equals(continentId)).findFirst().orElse(null);
        int inContinent = (int) regions().regions().stream().filter(r -> r.continentOrFirst().equals(continentId)).count();
        Frontier.Generated g = Frontier.generate(via, parent, regions(), bestiary, items.catalog(), state.discovered.size() + 1,
                inContinent, here == null ? null : here.template, rng);
        RegionCatalog.Region region = g.region();
        String[] card = writeCard(world, g, parent);
        if (card != null) {
            region = region.named(card[0], card[1]);
        }
        // A new continent's first tier 6 land is its gate to the heavens (21-ai-discovery.md, Continents)
        if (region.tier() == 6 && here != null && !here.gate) {
            here.gate = true;
            region = region.named(here.template.gateName, here.template.gateLine).ruledBy(Frontier.GATE);
            scenes.add(scene(life, day, "DISCOVERY", Map.of("gate", region.id()), "This is " + here.name
                    + "'s gate to the heavens. Ascension can be attempted here as at Heaven's Rift."));
        }
        // A discovered region of tier 2+ may hold a sect (21-ai-discovery.md, Sect or clan)
        if (region.tier() >= 2 && !Frontier.GATE.equals(region.controller()) && rng.chance(GENERATED_SECT_CHANCE)) {
            Sects.Sect sect = foundSect(world, state, region, parent, rng);
            region = region.ruledBy(sect.id());
            scenes.add(scene(life, day, "DISCOVERY", Map.of("sect", sect.id()), "Its valleys answer to a sect no one in the old lands has heard of: the "
                    + sect.name() + ". It teaches " + String.join(", ", sect.teaches().stream().map(PlainText::label).toList()) + "."));
        }
        state.discovered.add(region);
        state.discoveredRoads.addAll(g.roads());
        slot.region = region.id();
        frontier(state).addAll(g.slots());
        worldRegions.set(baseRegions.with(state.discovered, state.discoveredRoads));
        scenes.add(scene(life, day, "DISCOVERY", Map.of("slot", id, "region", region.id(), "tier", region.tier(), "named", card != null),
                "Past the last road anyone has walked, the land opens: " + region.name() + ". " + region.line()
                        + " No map has it. Yours will."));
        return region.id();
    }

    /** Sails from a coast: a new continent, and its landing region. */
    private String voyage(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, Frontier.Slot slot,
                          Rng rng, List<DtXxScene> scenes) {
        Frontier.Continent continent = Frontier.continent(state.continents.size() + 1);
        java.util.Set<String> used = usedNames();
        String[] card = writeCard(world, "A whole continent across the sea from the Broken Sky Continent: " + continent.template.line
                + "\nNames already used in this world (don't repeat or echo them): " + String.join(", ", used)
                + ".\nWrite its card: its name and one line of how it lived through the Sky War.", used);
        if (card != null) {
            continent.name = card[0];
            continent.line = card[1];
        }
        state.continents.add(continent);
        Frontier.Slot landing = new Frontier.Slot();
        landing.id = slot.id;
        landing.from = slot.from;
        landing.lo = slot.lo;
        landing.hi = slot.hi;
        boolean array = slot.id.startsWith("array_");
        landing.days = array ? 1 : Frontier.VOYAGE_DAYS;
        landing.x = 50;
        landing.y = 90 - 14 * (slot.lo - 1);
        landing.coast = !array;
        landing.continent = continent.id;
        scenes.add(scene(life, day, "DISCOVERY", Map.of("continent", continent.id),
                (slot.id.startsWith("array_") ? "The runes flare, the ground drops away, and the world comes back somewhere else: "
                        : "You buy passage on a junk with patched red sails. " + Frontier.VOYAGE_DAYS + " days of open sea, one storm, and then a coast no chart of yours has: ")
                        + continent.name + ". " + continent.line));
        return makeRegion(world, life, state, sheet, day, landing, slot, continent, rng, scenes);
    }

    /** The AI's card for a new region: its name and line, or null when it fails the rules (the generated ones stand). */
    private String[] writeCard(DtXxWorld world, Frontier.Generated g, RegionCatalog.Region parent) {
        java.util.Set<String> used = usedNames();
        List<String> enemies = g.region().fights().stream().map(f -> bestiary.template(f.template()).name()).distinct().toList();
        return writeCard(world, Frontier.prompt(g, parent.name(), used, enemies), used);
    }

    /** Every place name the world already has: regions, sites, sects. */
    private java.util.Set<String> usedNames() {
        java.util.Set<String> used = new java.util.LinkedHashSet<>();
        regions().regions().forEach(r -> used.add(r.name()));
        WorldState st = currentState.get();
        if (st != null) st.sites.forEach(x -> used.add(x.name));
        sects().all().forEach(x -> used.add(x.name()));
        return used;
    }

    /** One discovery call: a name and a line, checked against the rules, or null. */
    private String[] writeCard(DtXxWorld world, String prompt, java.util.Set<String> used) {
        usageTracker.start();
        try {
            String text = ai.write(Frontier.ROLE, Frontier.SYSTEM, prompt);
            if (text == null || text.isBlank()) return null;
            int a = text.indexOf('{');
            int b = text.lastIndexOf('}');
            if (a < 0 || b <= a) return null;
            Map<String, Object> card = readMap(text.substring(a, b + 1));
            return Frontier.validate(card.get("name") == null ? null : String.valueOf(card.get("name")),
                    card.get("line") == null ? null : String.valueOf(card.get("line")), used);
        } catch (RuntimeException e) {
            log.warn("Discovery card failed: {}", e.getMessage());
            return null;
        } finally {
            saveUsage(world, null, usageTracker.takeCalls());
        }
    }

    // ---- Secret realms (14-secret-realms.md) ----

    /** What can be done inside a secret realm: its nodes, fights and the pack; not travel, meditation or trade. */
    private static final java.util.Set<String> REALM_ACTIONS = java.util.Set.of("REALM_NODE", "FIGHT", "AUTO_FIGHT", "CHOOSE",
            "USE", "EQUIP", "UNEQUIP", "PLACE_STATS", "SPEND_BRANCH_POINTS",
            "CHOOSE_FORK", "SET_LOADOUT", "SET_STANCE");

    private int enterRealm(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        SecretRealms.Realm realm = secretRealms.inRegion(sheet.region);
        if (realm == null) throw bad("There's no secret realm here.");
        String why = SecretRealms.whyNotEnter(realm, sheet, state.flags, day);
        if (why != null) throw bad("You can't enter: " + why + ".");
        state.realm = SecretRealms.enter(realm, sheet, state.flags, day, rng(world, state), sects(), names);
        SecretRealms.Run run = state.realm;
        // Your rivals, if they're under the seal, come too: alone, racing you
        for (Npc n : rivals(state, life)) {
            if (Realms.realm(n.level) > realm.realmCap()) continue;
            SecretRealms.Rival r = new SecretRealms.Rival();
            r.name = n.name;
            r.sect = "rival";
            r.sectName = "your rivals";
            r.size = 1;
            r.speed = 0.75;
            r.progress = 0;
            r.npcId = n.id;
            r.attitude = n.facts.contains("grudge") || n.facts.contains("beaten_by_you") && n.traits.contains("vengeful")
                    ? SecretRealms.Attitude.HOSTILE : SecretRealms.Attitude.NEUTRAL;
            run.rivals.add(r);
        }
        scenes.add(scene(life, day, "REALM", Map.of("realm", realm.id(), "entered", true, "rivals", run.rivals.size()),
                (realm.enterText() == null ? "You hand your token to the gate, and it lets you through. " : realm.enterText() + " ")
                        + run.rivals.size() + " other parties are inside already. " + realm.zones().getFirst().name() + "."));
        return day;
    }

    private int realmNode(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice,
                          List<DtXxScene> scenes) {
        SecretRealms.Run run = state.realm;
        SecretRealms.Realm realm = secretRealms.realm(run.id);
        int index;
        try {
            index = Integer.parseInt(String.valueOf(choice));
        } catch (NumberFormatException e) {
            throw bad("Which way?");
        }
        if (index < 0 || index >= run.offered.size()) throw bad("That way isn't open.");
        SecretRealms.Node node = run.offered.get(index);
        SecretRealms.Zone zone = realm.zones().get(run.zone);
        Rng rng = rng(world, state);
        switch (node.type) {
            case EXIT -> {
                state.realm = null;
                scenes.add(scene(life, day, "REALM", Map.of("left", true, "found", run.found),
                        "You climb out by the " + zone.name() + "'s exit, out to " + realm.outsideOr() + ". "
                                + (run.found.isEmpty() ? "Empty-handed, but alive." : "You carry out " + itemList(run.found) + ".")));
                return day;
            }
            case REST -> {
                run.hurt = 0;
                return realmMoveOn(world, life, state, sheet, day, 2, 2,
                        "You rest two days in a quiet chamber. Your strength comes back.", scenes);
            }
            case TREASURE -> {
                if (node.guarded) return realmFight(world, life, state, sheet, day, node, rng.pick(zone.fights()), 1, false, false, null, scenes);
                int ahead = SecretRealms.rivalsAhead(run);
                String text;
                if (rng.nextInt(100) < Math.min(50, 12 * ahead)) {
                    text = "Footprints, an open chest, nothing inside. Someone got here first.";
                } else {
                    SecretRealms.find(run, sheet, node.detail, 1);
                    text = "In a side chamber, untouched: " + itemName(node.detail) + ".";
                }
                return realmMoveOn(world, life, state, sheet, day, 1, 1, text, scenes);
            }
            case TRIAL -> {
                if ("SWORD".equals(node.detail)) {
                    return realmFight(world, life, state, sheet, day, node, "sword_spirit", 1, true, false,
                            "Projection of an Old Master", scenes);
                }
                return realmMoveOn(world, life, state, sheet, day, 2, 2, trial(world, state, sheet, day, node.detail), scenes);
            }
            case RIVAL -> {
                SecretRealms.Rival rival = run.rivals.get(Integer.parseInt(node.detail));
                if (rival.attitude == SecretRealms.Attitude.FRIENDLY && !rival.holdsInheritance) {
                    rival.met = true;
                    sheet.standing.merge(rival.sect, 2, Integer::sum);
                    String key = rng.pick(zone.treasure());
                    SecretRealms.find(run, sheet, key, 1);
                    return realmMoveOn(world, life, state, sheet, day, 1, 1, rival.name + " of the " + rival.sectName
                            + " trades what they've seen for what you have, and presses " + itemName(key) + " on you.", scenes);
                }
                boolean death = rival.attitude == SecretRealms.Attitude.HOSTILE;
                int count = death || rival.holdsInheritance ? rival.size : 1;
                return realmFight(world, life, state, sheet, day, node, "sect_elite", count, false, death,
                        rival.name + "'s party", scenes);
            }
            case FIGHT -> {
                return realmFight(world, life, state, sheet, day, node, node.detail, node.count, false, false, null, scenes);
            }
            case BOSS -> {
                return realmFight(world, life, state, sheet, day, node, node.detail, 1, true, false, realm.boss().name(), scenes);
            }
        }
        return day;
    }

    /** A trial taken at once: a check of a stat share, and what it gives (14-secret-realms.md, Trials). */
    private String trial(DtXxWorld world, WorldState state, CharacterSheet sheet, int day, String kind) {
        Stats stats = Cultivation.stats(sheet, day);
        Attribute stat = switch (kind) {
            case "HEART" -> Attribute.DAO_HEART;
            case "INSIGHT" -> Attribute.COMPREHENSION;
            default -> Attribute.STRENGTH;
        };
        int chance = Events.chance(stats, new EventDef.Check(stat, 0.21));
        boolean passed = rng(world, state).nextInt(100) < chance;
        String check = " (" + PlainText.label(stat.name()) + " check, " + chance + "%: " + (passed ? "success" : "failure") + ")";
        return switch (kind) {
            case "HEART" -> {
                if (passed) {
                    sheet.bonusStats.merge(Attribute.DAO_HEART, 3, Integer::sum);
                    sheet.impurities = Math.max(0, sheet.impurities - 5);
                    yield "Your past walks out of the dark to meet you, and you don't look away" + check + ". Dao Heart +3.";
                }
                sheet.impurities += 5;
                yield "Your past walks out of the dark, and you flinch" + check + ". A heart demon: -5% on your next breakthrough.";
            }
            case "INSIGHT" -> {
                if (!passed) yield "The carving stays a carving" + check + ".";
                SecretRealms.Realm here = secretRealms.realm(state.realm.id);
                String art = here.insightArtOr();
                int water = sheet.manuals.getOrDefault(art, 0);
                if (water < here.insightMaxOr()) {
                    sheet.manuals.put(art, water + 1);
                    yield "The carving unfolds in your head" + check + ". You have the " + PlainText.label(art) + " manual, volume " + (water + 1) + ".";
                }
                Cultivation.Gain g = Cultivation.gain(sheet, Realms.QI, 40);
                yield "The stele's insight runs through your meridians" + check + ". Qi Refining Lv " + g.toLevel() + ".";
            }
            default -> {
                if (!passed) {
                    Cultivation.injure(sheet, Injury.LIGHT, day);
                    yield "The current throws you against the wall" + check + ". A Light injury.";
                }
                Cultivation.Gain g = Cultivation.gain(sheet, Realms.BODY, 40);
                yield "You stand in the crushing current until it can't move you" + check + ". Body Refining Lv " + g.toLevel() + ".";
            }
        };
    }

    private int realmFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, SecretRealms.Node node,
                           String template, int count, boolean elite, boolean death, String label, List<DtXxScene> scenes) {
        SecretRealms.Run run = state.realm;
        SecretRealms.Realm realm = secretRealms.realm(run.id);
        SecretRealms.Zone zone = realm.zones().get(run.zone);
        day += 1;
        Bestiary.Template t = bestiary.template(template);
        boolean isBoss = label != null && label.equals(realm.boss().name());
        OpenFight fight;
        if (isBoss) {
            // The realm's boss: rule (b) scaled to the party that comes (05-combat.md; 30-engine-switch.md, stage 4 part 2),
            // its followers from the zone's fights
            Rng rng = rng(world, state);
            Bestiary.Template follower = zone.fights().isEmpty() ? null : bestiary.template(rng.pick(zone.fights()));
            // The zone sets the boss, not the player who comes
            int partyLevel = zone.hi();
            fight = Encounters.openBoss(sheet, realm.region(), t, label, follower, partyLevel, fitCompanions(state, sheet, day, true), false,
                    rng, fightSeed(world, state), day);
        } else {
            fight = Encounters.openGroup(sheet, realm.region(), t, count, null, elite,
                    new RegionCatalog.LevelRange(zone.lo(), zone.hi()), rng(world, state), fightSeed(world, state), day);
        }
        if (label != null) fight.label = label;
        fight.boss = isBoss;
        fight.hurt = run.hurt;
        fight.deathFight = death;
        fight.inRealm = true;
        run.pending = node;
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    /** After a fight inside: what the node gives for a win, then the way on. */
    private int afterRealmFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, boolean won,
                                double hpShare, Encounters.Aftermath aftermath, List<DtXxScene> scenes) {
        SecretRealms.Run run = state.realm;
        SecretRealms.Realm realm = secretRealms.realm(run.id);
        SecretRealms.Zone zone = realm.zones().get(run.zone);
        SecretRealms.Node node = run.pending;
        run.pending = null;
        if (aftermath.items() != null) aftermath.items().forEach((k, n) -> run.found.merge(k, n, Integer::sum));
        run.hurt = Math.min(0.5, Math.max(0, 1 - hpShare));
        if (node == null) return realmMoveOn(world, life, state, sheet, day, 0, 1, "You go on.", scenes);
        if (!won) return realmMoveOn(world, life, state, sheet, day, 0, 1, "You break off and slip past into the next hall.", scenes);
        String text;
        boolean heart = false;
        switch (node.type) {
            case TREASURE -> {
                SecretRealms.find(run, sheet, node.detail, 1);
                text = "Behind it: " + itemName(node.detail) + ".";
            }
            case TRIAL -> {
                int sword = sheet.manuals.getOrDefault("sword", 0);
                if (sword < 3) {
                    sheet.manuals.put("sword", sword + 1);
                    text = "The projection lowers its blade and leaves its technique in your hands. You have the Sword manual, volume " + (sword + 1) + ".";
                } else {
                    Cultivation.Gain g = Cultivation.gain(sheet, Realms.QI, 40);
                    text = "The projection bows and fades. What it knew settles into you: Qi Refining Lv " + g.toLevel() + ".";
                }
            }
            case RIVAL -> {
                SecretRealms.Rival rival = run.rivals.get(Integer.parseInt(node.detail));
                rival.beaten = true;
                boolean killed = rival.attitude == SecretRealms.Attitude.HOSTILE;
                if (rival.npcId != null) {
                    Npc rn = Events.npc(state, rival.npcId);
                    if (rn != null) {
                        rn.facts.add("beaten_by_you");
                        sheet.flags.add("deed:rival:" + rn.id + ":" + day);
                        if (killed) {
                            rn.alive = false;
                            rn.diedDay = day;
                            rn.facts.add("killed_by_you");
                        }
                    }
                }
                sheet.standing.merge(rival.sect, killed ? -10 : -2, Integer::sum);
                if (rival.holdsInheritance) {
                    rival.holdsInheritance = false;
                    text = "The inheritance changes hands. " + inherit(run, sheet, realm);
                    heart = true;
                } else {
                    String key = rng(world, state).pick(zone.treasure());
                    SecretRealms.find(run, sheet, key, rival.size);
                    text = (killed ? rival.name + "'s party won't leave " + realm.name() + ". The " + rival.sectName + " will hear of it. "
                            : rival.name + " yields and pays the wager. ") + "You take " + itemName(key)
                            + (rival.size > 1 ? " x" + rival.size : "") + ".";
                }
            }
            case BOSS -> {
                run.bossBeaten = true;
                text = realm.boss().name() + " sinks back into the throne, still at last. " + inherit(run, sheet, realm);
                heart = true;
            }
            default -> text = "The way on is clear.";
        }
        if (heart) {
            state.realm = null;
            scenes.add(scene(life, day, "REALM", Map.of("heart", true, "found", run.found), text
                    + " The realm shudders and closes, and carries you out to " + realm.outsideOr() + " with everything you found: "
                    + itemList(run.found) + "."));
            return day;
        }
        return realmMoveOn(world, life, state, sheet, day, 0, 1, text, scenes);
    }

    /** The inheritance: its manuals and its treasures. */
    private String inherit(SecretRealms.Run run, CharacterSheet sheet, SecretRealms.Realm realm) {
        sheet.flags.add("deed:inheritance:" + realm.id() + ":" + run.opening);
        SecretRealms.Inheritance inh = realm.inheritance();
        List<String> manuals = new ArrayList<>();
        inh.manuals().forEach((branch, volume) -> {
            sheet.manuals.merge(branch, volume, Math::max);
            manuals.add(PlainText.label(branch) + " to volume " + sheet.manuals.get(branch));
        });
        inh.items().forEach((key, n) -> SecretRealms.find(run, sheet, key, n));
        return inh.text() + " Manuals: " + String.join(", ", manuals) + ".";
    }

    /** A node is done: days pass, the rivals move, and the next step's nodes are rolled, unless time is up. */
    private int realmMoveOn(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, int days, int rivalDays,
                            String text, List<DtXxScene> scenes) {
        day += days;
        SecretRealms.Run run = state.realm;
        SecretRealms.Realm realm = secretRealms.realm(run.id);
        String took = SecretRealms.advanceRivals(run, realm, rivalDays);
        scenes.add(scene(life, day, "REALM", Map.of("zone", run.zone, "step", run.step), text + (took == null ? "" : " " + took)));
        if (day >= run.closesDay) {
            state.realm = null;
            scenes.add(scene(life, day, "REALM", Map.of("closed", true, "found", run.found),
                    realm.closeText() == null ? "The realm's time runs out, and it throws you out to " + realm.outsideOr() + " with what you hold." : realm.closeText()));
            return day;
        }
        if (!SecretRealms.step(run, realm)) {
            state.realm = null;
            scenes.add(scene(life, day, "REALM", Map.of("left", true, "found", run.found), "The way out opens behind the throne."));
            return day;
        }
        SecretRealms.offer(run, realm, sheet, rng(world, state));
        return day;
    }

    private String itemName(String key) {
        return itemView(key, 1).name();
    }

    private String itemList(Map<String, Integer> keys) {
        List<String> parts = new ArrayList<>();
        keys.forEach((k, n) -> parts.add(itemName(k) + (n > 1 ? " x" + n : "")));
        return parts.isEmpty() ? "nothing" : String.join(", ", parts);
    }

    private SecretRealmView secretRealmView(WorldState state, CharacterSheet sheet, int day) {
        SecretRealms.Realm realm = state.realm != null ? secretRealms.realm(state.realm.id) : secretRealms.inRegion(sheet.region);
        if (realm == null) return null;
        SecretRealms.Opening next = SecretRealms.next(realm, day);
        boolean open = SecretRealms.current(realm, day) != null;
        SecretRealms.Run run = state.realm;
        if (run == null) {
            return new SecretRealmView(realm.id(), realm.name(), open, next.startDay(), PlainText.date(next.startDay()), next.endDay(),
                    open ? next.endDay() - day : 0, realm.realmCap(), itemName(realm.token()), false,
                    SecretRealms.whyNotEnter(realm, sheet, state.flags, day), null, 0, realm.zones().size(), 0, SecretRealms.STEPS,
                    0, List.of(), List.of(), List.of(), null);
        }
        List<RealmNodeView> nodes = new ArrayList<>();
        for (int i = 0; i < run.offered.size(); i++) {
            SecretRealms.Node n = run.offered.get(i);
            nodes.add(new RealmNodeView(i, n.type.name(), n.label, n.about));
        }
        List<RivalView> rivals = run.rivals.stream().map(r -> new RivalView(r.name, r.sectName, r.size, r.attitude.name(),
                (int) Math.round(100 * r.progress / realm.length()), r.beaten, r.holdsInheritance)).toList();
        return new SecretRealmView(realm.id(), realm.name(), true, next.startDay(), PlainText.date(next.startDay()), run.closesDay,
                Math.max(0, run.closesDay - day), realm.realmCap(), itemName(realm.token()), true, null,
                realm.zones().get(run.zone).name(), run.zone + 1, realm.zones().size(), run.step + 1, SecretRealms.STEPS,
                (int) Math.round(run.hurt * 100), nodes,
                run.found.entrySet().stream().map(e -> itemView(e.getKey(), e.getValue())).toList(), rivals, run.takenBy);
    }

    /** A tribulation's lightning: a death fight against bolts at a fixed level, which can't be fled or automated. */
    private OpenFight lightning(DtXxWorld world, WorldState state, CharacterSheet sheet, int day, int bolts, int level, String label) {
        Bestiary.Template t = bestiary.template("tribulation_lightning");
        OpenFight fight = Encounters.openTribulation(t, bolts, level, sheet.region, rng(world, state), fightSeed(world, state), day);
        fight.label = label;
        fight.deathFight = true;
        return fight;
    }

    private long fightSeed(DtXxWorld world, WorldState state) {
        return world.getSeed() * 7_919L + state.rolls++;
    }

    // ---- Shops and items (24-item-catalog.md, 17-economy.md) ----

    private ShopCatalog.Shop shopHere(CharacterSheet sheet, String shopId) {
        if (shopId == null) throw bad("Which shop?");
        ShopCatalog.Shop shop = shops().inRegion(sheet.region).stream().filter(s -> s.id().equals(shopId)).findFirst()
                .orElseThrow(() -> bad("That shop isn't here."));
        return shop;
    }

    private DtXxScene buy(DtXxLife life, CharacterSheet sheet, int day, ActionRequest request) {
        ShopCatalog.Shop shop = shopHere(sheet, request.shop());
        ShopCatalog.Offer offer = shops().stock(shop.id()).stream().filter(o -> o.key().equals(request.item())).findFirst()
                .orElseThrow(() -> bad(shop.name() + " doesn't sell that."));
        if (shop.id().startsWith(AUCTION_PREFIX)) {
            if (Auctions.bidding(day)) throw bad("It's the bidding days: the lots go to the highest bid (BID).");
            if (lotSold(currentState.get(), shop.id(), offer.key(), day)) throw bad("That lot is gone this season.");
        }
        int count = request.count() == null ? 1 : request.count();
        if (count < 1 || count > 99) throw bad("Buy 1 to 99.");
        if (offer.item().kind() == ItemCatalog.Kind.MANUAL) {
            String branch = offer.item().branch();
            int volume = sheet.manuals.getOrDefault(branch, 0) + 1;
            if (volume > shop.volumeCap()) {
                throw bad(shop.name() + "'s copies only go to volume " + shop.volumeCap() + ", and you have it.");
            }
            long price = shopPrice(sheet, shop.id(), items.price(offer.item(), offer.grade(), volume));
            if (sheet.stones < price) throw bad("That costs " + price + " stones; you have " + sheet.stones + ".");
            sheet.stones -= price;
            sheet.manuals.put(branch, volume);
            return scene(life, day, "ITEM", Map.of("bought", offer.key(), "price", price, "volume", volume),
                    "You buy the " + offer.item().name() + ", volume " + volume + ", for " + price + " stones. "
                            + PlainText.label(branch) + " can go to Lv " + (10 * volume) + " now.");
        }
        long price = shopPrice(sheet, shop.id(), items.price(offer.item(), offer.grade(), 1)) * count;
        if (sheet.stones < price) throw bad("That costs " + price + " stones; you have " + sheet.stones + ".");
        sheet.stones -= price;
        sheet.addItem(offer.key(), count);
        return scene(life, day, "ITEM", Map.of("bought", offer.key(), "count", count, "price", price),
                "You buy " + PlainText.itemName(offer.key()) + (count > 1 ? " ×" + count : "") + " for " + price + " stones.");
    }

    private DtXxScene sell(DtXxLife life, CharacterSheet sheet, int day, ActionRequest request) {
        if (shops().inRegion(sheet.region).isEmpty()) throw bad("There's nobody to sell to here.");
        if (request.item() == null) throw bad("Sell what?");
        int count = request.count() == null ? 1 : request.count();
        if (count < 1 || count > sheet.itemCount(request.item())) throw bad("You don't have that many.");
        long each = items.sellPrice(request.item());
        if (each <= 0) throw bad("Nobody here will buy that.");
        if (sheet.bound.contains(request.item())) throw bad("It's soul-bound to you. Unbind it first.");
        sheet.addItem(request.item(), -count);
        sheet.stones += each * count;
        return scene(life, day, "ITEM", Map.of("sold", request.item(), "count", count, "price", each * count),
                "You sell " + PlainText.itemName(request.item()) + (count > 1 ? " ×" + count : "") + " for " + each * count + " stones.");
    }

    // ---- Cave abodes (29-abodes-founding-and-lords.md, section 1) ----

    /**
     * Whether a region is open to this life: its Region Lord is down, or it's free (Stonebrook, the origin region).
     * Region Lords come later (29-abodes-founding-and-lords.md, section 5): until then every region is open.
     */
    private boolean regionOpen(WorldState state, CharacterSheet sheet, String regionId) {
        return freeBecause(state, sheet, regionId) != null;
    }

    // ---- Region Lords (29-abodes-founding-and-lords.md, section 5) ----

    /** The actions after which the lord's men may stop you in a contested region (days spent there). */
    static final java.util.Set<String> LORD_STOP_ACTIONS = java.util.Set.of("EXPLORE", "MEDITATE", "REST", "CRAFT", "TRAVEL");

    /** A region's lord: the written one, or one from the skeleton for a discovered region; null for none (Stonebrook). */
    private Lords.Lord lordOf(String regionId) {
        if (regionId == null || !regions().has(regionId)) return null;
        RegionCatalog.Region r = regions().region(regionId);
        Sects.Sect s = r.controller() == null ? null : sects().sect(r.controller());
        String art = s == null || s.teaches().isEmpty() ? null : s.teaches().getFirst();
        return lords.of(r, s == null ? null : s.name(), art, "blood_river_sect".equals(r.controller()));
    }

    /**
     * Why a region is free for this life, or null while it's contested: no lord holds it (Stonebrook), this life beat its
     * lord, the life was born there, a sect of this soul (this life's or a past life's) has its seat there, or the
     * character belongs to the sect that holds it.
     */
    private String freeBecause(WorldState state, CharacterSheet sheet, String regionId) {
        Lords.Lord lord = lordOf(regionId);
        if (lord == null) return "No lord holds it.";
        if (sheet.lordsDown.contains(regionId)) return "You beat " + lord.name() + " in this life.";
        if (sheet.origin != null) {
            try {
                if (regionId.equals(origins.origin(sheet.origin).region())) return "You were born here.";
            } catch (IllegalArgumentException ignored) {
                // an origin from an older catalog: no home region
            }
        }
        if (state != null) {
            for (OwnSect s : state.ownSects) {
                if (regionId.equals(s.region)) return "The " + s.name + "'s seat is here" + (s.founderLife == sheet.life ? ": you're its lord." : ", your past life's sect.");
            }
        }
        RegionCatalog.Region r = regions().region(regionId);
        if (sheet.sect != null && sheet.sect.equals(r.controller())) {
            Sects.Sect s = sects().sect(sheet.sect);
            return "You're one of the " + (s == null ? "sect" : s.name()) + ", which holds it.";
        }
        return null;
    }

    /** Town services (shops, auctions, commissions, guards for hire) are closed in a contested region. */
    private void servicesOpen(WorldState state, CharacterSheet sheet) {
        if (regionOpen(state, sheet, sheet.region)) return;
        Lords.Lord lord = lordOf(sheet.region);
        throw bad("Nobody here will deal with someone " + lord.name() + " hasn't accepted. Beat the lord first (CHALLENGE_LORD).");
    }

    /** From a contested region the roads to a higher tier are held by the lord's men. */
    private void roadsOpen(WorldState state, CharacterSheet sheet, String to) {
        if (!regions().has(sheet.region) || regionOpen(state, sheet, sheet.region)) return;
        RegionCatalog.Region here = regions().region(sheet.region);
        String why = roadClosed(state, sheet, here, to);
        if (why != null) throw bad(why);
    }

    /** Why the road from {@code here} to {@code to} is closed to this life, or null. */
    private String roadClosed(WorldState state, CharacterSheet sheet, RegionCatalog.Region here, String to) {
        if (state == null || regionOpen(state, sheet, here.id())) return null;
        int tier = here.tier();
        if (regions().has(to)) tier = regions().region(to).tier();
        else if (state.frontier != null) {
            for (Frontier.Slot s : state.frontier) if (s.id.equals(to)) tier = s.lo;
        }
        if (tier <= here.tier()) return null;
        Lords.Lord lord = lordOf(here.id());
        return lord.name() + "'s men hold the passes to tier " + tier + ". Beat the lord first (CHALLENGE_LORD).";
    }

    /**
     * The lord's men in a contested region: once in {@code days} days spent there they stop you. You pay the toll (2 ×
     * D(tier)) when you choose to and can, else you fight the patrol. Returns the day (a fight may be open after).
     */
    private int lordMen(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, int days, List<DtXxScene> scenes) {
        Lords.Lord lord = lordOf(sheet.region);
        if (lord == null || regionOpen(state, sheet, sheet.region)) return day;
        Rng rng = rng(world, state);
        if (!Lords.stoppedIn(days, rng)) return day;
        RegionCatalog.Region r = regions().region(sheet.region);
        long toll = Lords.toll(r.tier());
        String men = PlainText.plural(lord.follower());
        if (sheet.payTolls && sheet.stones >= toll) {
            sheet.stones -= toll;
            scenes.add(scene(life, day, "LORD", Map.of("toll", toll, "region", r.id()), "Two " + men + " of " + lord.name()
                    + " stop you and ask the lord's toll from anyone it hasn't accepted. You pay " + toll + " spirit stones."));
            return day;
        }
        OpenFight fight = Lords.patrol(lord, r, fightSeed(world, state), day);
        scenes.add(scene(life, day, "LORD", Map.of("patrol", true, "region", r.id()), "Two " + men + " of " + lord.name()
                + " bar your way" + (sheet.payTolls ? " and ask a toll of " + toll + " spirit stones you don't have." : ". You won't pay their toll.")));
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    private DtXxScene setTolls(DtXxLife life, CharacterSheet sheet, int day, String choice) {
        if (!"PAY".equals(choice) && !"FIGHT".equals(choice)) throw bad("Pay the lord's men's toll (PAY), or fight them (FIGHT)?");
        sheet.payTolls = "PAY".equals(choice);
        return scene(life, day, "LORD", Map.of("payTolls", sheet.payTolls), sheet.payTolls
                ? "When a lord's men stop you, you'll pay their toll if you can."
                : "When a lord's men stop you, you won't pay: you'll fight.");
    }

    /** CHALLENGE_LORD: the region's lord, by rule (b), with up to 3 companions. */
    private int challengeLord(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        RegionCatalog.Region r = regions().region(sheet.region);
        Lords.Lord lord = lordOf(r.id());
        if (lord == null) throw bad("No lord holds " + r.name() + ".");
        if (sheet.lordsDown.contains(r.id())) throw bad("You've beaten " + lord.name() + " in this life already.");
        OpenFight fight = Lords.challenge(lord, r, fightSeed(world, state), day);
        Sects.Sect sect = lord.sect() == null ? null : sects().sect(lord.sect());
        String text;
        if (lord.sanctioned()) {
            text = "You present yourself at the " + (sect == null ? "sect" : sect.name()) + "'s hall and ask for the warden's duel. "
                    + lord.name() + " accepts, by the sect's leave: no grudge whoever wins.";
        } else if (lord.deathFight()) {
            text = lord.name() + " hears your challenge and smiles. Nobody who challenges it walks away: this is a fight to the death.";
        } else if (lord.kind() == Lords.Kind.WARDEN) {
            text = "You walk into " + lord.name() + "'s hall and tell it the region is yours now. It draws.";
        } else {
            text = "You go looking for " + lord.name() + ". It finds you first.";
        }
        scenes.add(scene(life, day, "LORD", Map.of("challenge", r.id(), "lord", lord.name()), text + " " + lord.line()));
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    /** A lord's fight is over: beaten, the region is this life's to use; its treasure (a dormant spirit) and standing. */
    private void lordAfter(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String regionId, boolean won,
                           List<DtXxScene> scenes) {
        Lords.Lord lord = lordOf(regionId);
        if (lord == null) return;
        RegionCatalog.Region r = regions().region(regionId);
        if (!won) {
            scenes.add(scene(life, day, "LORD", Map.of("lost", regionId), lord.name() + " lets you limp away. " + r.name()
                    + " stays closed to you until you come back stronger."));
            return;
        }
        sheet.lordsDown.add(regionId);
        Rng rng = rng(world, state);
        StringBuilder s = new StringBuilder(lord.name() + " is beaten. " + r.name() + " is yours to use for the rest of this life: its shops ("
                + Math.round(Lords.DISCOUNT * 100) + "% off for you), its veins and its roads.");
        String treasure = lordTreasure(lord, r, rng);
        if (treasure != null) {
            sheet.addItem(treasure, 1);
            s.append(" Its treasure is yours: ").append(PlainText.itemName(treasure)).append(items.bonusLine(treasure)).append(".");
            if (Spirits.of(sheet.spirits, treasure) == null) {
                Spirits.Spirit sp = Spirits.create(treasure, rng);
                sheet.spirits.add(sp);
                s.append(" Something in it sleeps: a dormant spirit, ").append(sp.name).append(".");
            }
        }
        Sects.Sect sect = lord.sect() == null ? null : sects().sect(lord.sect());
        if (lord.kind() == Lords.Kind.WARDEN && sect != null) {
            int d = lord.sanctioned() ? Lords.SANCTIONED_STANDING : Lords.DEMONIC_STANDING;
            sheet.standing.merge(sect.id(), d, Integer::sum);
            s.append(lord.sanctioned() ? " The " + sect.name() + " honours the duel (+" + d + " standing)."
                    : " The " + sect.name() + " won't forget it (" + d + " standing).");
        }
        OwnSect own = founded(state, sheet);
        if (own != null) {
            own.reputation += Lords.REPUTATION;
            s.append(" The ").append(own.name).append("'s name grows (+").append(Lords.REPUTATION).append(" reputation).");
        }
        scenes.add(scene(life, day, "LORD", Map.of("down", regionId, "item", treasure == null ? "" : treasure), s.toString()));
    }

    /** A lord's signature treasure: a High (or Peak) piece of its region's tier, of the slot the lord gives. */
    private String lordTreasure(Lords.Lord lord, RegionCatalog.Region r, Rng rng) {
        ItemCatalog.Kind kind = "ARMOUR".equals(lord.drop()) ? ItemCatalog.Kind.ARMOUR : "FOCUS".equals(lord.drop()) ? ItemCatalog.Kind.FOCUS
                : ItemCatalog.Kind.WEAPON;
        List<ItemCatalog.ItemDef> pool = items.catalog().items().stream().filter(d -> d.tierOrOne() == Math.max(1, r.tier()) && d.kind() == kind).toList();
        if (pool.isEmpty()) return null;
        ItemCatalog.ItemDef def = rng.pick(pool);
        String grade = rng.chance(0.2) ? "PEAK" : "HIGH";
        String bonus = items.rollBonus(def, rng);
        return def.id() + "@" + grade + (bonus == null ? "" : "~" + bonus);
    }

    /** A shop price for this life here: −10% in a region whose lord this life beat. */
    private long shopPrice(CharacterSheet sheet, String shopId, long price) {
        if (shopId != null && shopId.startsWith(AUCTION_PREFIX)) return price;
        return sheet != null && sheet.lordsDown.contains(sheet.region) ? Math.round(price * (1 - Lords.DISCOUNT)) : price;
    }

    /** Every lord of the known map and how it stands with this life (the Map screen). */
    private List<LordView> lordViews(WorldState state, CharacterSheet sheet) {
        List<LordView> out = new ArrayList<>();
        for (RegionCatalog.Region r : regions().regions()) {
            LordView v = lordView(state, sheet, r.id());
            if (v != null) out.add(v);
        }
        return out;
    }

    private LordView lordView(WorldState state, CharacterSheet sheet, String regionId) {
        Lords.Lord lord = lordOf(regionId);
        if (lord == null || !regions().has(regionId)) return null;
        RegionCatalog.Region r = regions().region(regionId);
        int top = Lords.top(r);
        String free = freeBecause(state, sheet, regionId);
        String status = sheet.lordsDown.contains(regionId) ? "BEATEN" : free != null ? "FREE" : "CONTESTED";
        String reason = free != null ? free : "Its services, its veins and its roads to higher tiers are closed to you, and its men may stop you for a toll.";
        return new LordView(r.id(), r.name(), lord.name(), lord.kind().name(), Lords.lordLevel(lord, top), 2, Lords.followerLevel(lord, top),
                lord.follower(), status, reason, lord.sanctioned(), lord.deathFight(), lord.line(), r.id().equals(sheet.region),
                Lords.toll(r.tier()));
    }

    /** A region holds the seat of the sect this life founded (Region Lords will treat it as free). */
    private boolean seatRegion(WorldState state, CharacterSheet sheet, String regionId) {
        OwnSect s = founded(state, sheet);
        return s != null && s.region.equals(regionId);
    }

    /**
     * The room a craft at the abode gets: the abode's Alchemy or Refining Room, or at a sect's seat the sect's Pill Hall
     * or Forge (the abode's rooms merged into them).
     */
    private boolean seatHall(WorldState state, CharacterSheet sheet, String art, int day) {
        OwnSect s = founded(state, sheet);
        if (s != null && s.id.equals(sheet.abode.seatOf)) {
            OwnSects.Building hall = "alchemy".equals(art) ? OwnSects.Building.PILL_HALL : OwnSects.Building.FORGE;
            return OwnSects.isActive(s, hall, day);
        }
        return Abodes.craftRoom(sheet.abode, art, day);
    }

    private java.util.Set<String> sectIds() {
        java.util.Set<String> ids = new java.util.HashSet<>();
        sects().all().forEach(s -> ids.add(s.id()));
        return ids;
    }

    /** Who holds a vein now; a past life's empty vein goes to a rogue cultivator once its years are up. */
    private String veinHolder(Abodes.Vein vein, WorldState state, int day) {
        WorldState.OldAbode old = state.oldAbodes.get(vein.id());
        if (old != null && Abodes.EMPTY.equals(state.veinHolders.get(vein.id())) && day / Cultivation.DAYS_PER_YEAR >= old.emptyUntilYear) {
            state.veinHolders.put(vein.id(), Abodes.NPC);
            state.oldAbodes.remove(vein.id());
        }
        RegionCatalog.Region region = regions().has(vein.region()) ? regions().region(vein.region()) : null;
        return Abodes.holder(vein, state, region, sectIds());
    }

    private Abodes.Vein vein(WorldState state, String id) {
        if (id == null) return null;
        if (id.startsWith("region:")) {
            String r = id.substring(7);
            return regions().has(r) ? Abodes.regionVein(regions().region(r)) : null;
        }
        if (id.startsWith("site:")) {
            String s = id.substring(5);
            return state.sites.stream().filter(x -> x.id.equals(s)).findFirst().map(Abodes::siteVein).orElse(null);
        }
        return null;
    }

    /** The vein a claim or seizure is about: the one named, or the only one in the region. */
    private Abodes.Vein veinHere(WorldState state, CharacterSheet sheet, String id) {
        RegionCatalog.Region region = regions().region(sheet.region);
        List<Abodes.Vein> here = Abodes.veins(region, state);
        if (id == null) {
            if (here.isEmpty()) throw bad("There's no spirit vein here.");
            if (here.size() > 1) throw bad("Which vein?");
            return here.get(0);
        }
        Abodes.Vein v = vein(state, id);
        if (v == null || !v.region().equals(sheet.region)) throw bad("That vein isn't here.");
        return v;
    }

    /** Why this life can't make an abode on this vein, or null (holder aside). */
    private String whyNotAbode(CharacterSheet sheet, Abodes.Vein vein) {
        if (sheet.highestRealm() < Abodes.MIN_REALM) return "An abode needs Foundation Establishment";
        if (sheet.abode != null) return "You already have an abode (" + sheet.abode.name + ")";
        if (!regionOpen(currentState.get(), sheet, vein.region())) return "The region's lord hasn't accepted you";
        return null;
    }

    /** What claiming an empty vein costs this life: the cutting, or half for a past life's cave. */
    private long claimCost(WorldState state, Abodes.Vein vein) {
        long full = Abodes.cuttingCost(vein);
        return state.oldAbodes.containsKey(vein.id()) ? full / 2 : full;
    }

    private DtXxScene claimAbode(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id) {
        Abodes.Vein vein = veinHere(state, sheet, id);
        String why = whyNotAbode(sheet, vein);
        if (why != null) throw bad(why + ".");
        String holder = veinHolder(vein, state, day);
        if (!Abodes.EMPTY.equals(holder)) throw bad("Someone already sits on " + vein.name() + ". It would have to be taken (SEIZE_ABODE).");
        long cost = claimCost(state, vein);
        if (sheet.stones < cost) throw bad("Cutting a cave over " + vein.name() + " costs " + cost + " spirit stones.");
        sheet.stones -= cost;
        settle(state, sheet, vein, day);
        boolean reclaimed = !sheet.abode.buildings.isEmpty();
        return scene(life, day, "ABODE", Map.of("claimed", vein.id(), "cost", cost),
                reclaimed
                        ? "The cave over " + vein.name() + " is as a past life left it. Swept out and resealed for " + cost + " spirit stones, it's yours again."
                        : "Masons cut a cave into the rock over " + vein.name() + " (" + vein.grade().label + ") for " + cost
                        + " spirit stones. It's your abode: meditation here runs ×" + (vein.grade().meditation % 1 == 0 ? String.valueOf((int) vein.grade().meditation) : String.valueOf(vein.grade().meditation)) + ".");
    }

    /** Makes the vein this life's abode, with a past life's buildings if they're still there. */
    private void settle(WorldState state, CharacterSheet sheet, Abodes.Vein vein, int day) {
        sheet.abode = Abodes.open(vein, day);
        WorldState.OldAbode old = state.oldAbodes.remove(vein.id());
        if (old != null) sheet.abode.buildings.putAll(old.buildings);
        state.veinHolders.put(vein.id(), Abodes.YOU);
    }

    private int seizeAbode(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id,
                           List<DtXxScene> scenes) {
        Abodes.Vein vein = veinHere(state, sheet, id);
        String why = whyNotAbode(sheet, vein);
        if (why != null) throw bad(why + ".");
        String holder = veinHolder(vein, state, day);
        if (Abodes.EMPTY.equals(holder) || Abodes.YOU.equals(holder)) throw bad(vein.name() + " has nobody to take it from. Claim it (CLAIM_ABODE).");
        long cost = Abodes.cuttingCost(vein) / 2;
        if (sheet.stones < cost) throw bad("Taking " + vein.name() + " still means " + cost + " spirit stones of cutting and sealing.");
        if (holder.startsWith("sect:")) orderRefusals(life, state, sheet, day, Bonds.Order.AGAINST_ITS_SECT, holder.substring(5), scenes);
        OpenFight fight = seizeFight(world, life, state, sheet, day, vein, holder, scenes);
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    /** The fight for a held vein: a sect's outpost (3 elites) or the cultivator sitting on it (and a follower). */
    private OpenFight seizeFight(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, Abodes.Vein vein,
                                 String holder, List<DtXxScene> scenes) {
        RegionCatalog.Region region = regions().region(vein.region());
        Rng rng = rng(world, state);
        OpenFight fight;
        String text;
        if (holder.startsWith("sect:")) {
            Sects.Sect sect = sects().sect(holder.substring(5));
            String sectName = sect == null ? "a sect" : "the " + sect.name();
            Bestiary.Template t = bestiary.template("sect_elite");
            fight = Encounters.openGroup(sheet, region.id(), t, 3, "Outpost disciples of " + (sect == null ? "the sect" : sect.name()), true,
                    region.levelRange(), rng, fightSeed(world, state), day);
            text = "You walk up to " + sectName + "'s outpost over " + vein.name() + " and tell them it's yours now. They draw.";
        } else {
            Bestiary.Template t = bestiary.template("rogue_cultivator");
            fight = Encounters.openGroup(sheet, region.id(), t, 2, "The cultivator holding " + vein.name(), true,
                    region.levelRange(), rng, fightSeed(world, state), day);
            text = "A cultivator has sat on " + vein.name() + " for years. You tell them to leave. They don't.";
        }
        fight.abodeVein = vein.id();
        scenes.add(scene(life, day, "ABODE", Map.of("seize", vein.id()), text));
        return fight;
    }

    /** A won seizure: the vein is this life's abode for half the cutting; a sect's outpost costs standing. */
    private void abodeSeized(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String veinId, List<DtXxScene> scenes) {
        Abodes.Vein vein = vein(state, veinId);
        if (vein == null || sheet.abode != null) return;
        String holder = veinHolder(vein, state, day);
        long cost = Math.min(sheet.stones, Abodes.cuttingCost(vein) / 2);
        sheet.stones -= cost;
        settle(state, sheet, vein, day);
        String extra = "";
        if (holder.startsWith("sect:")) {
            String sectId = holder.substring(5);
            sheet.flags.add("seized_vein_from:" + sectId);
            sheet.standing.merge(sectId, -30, Integer::sum);
            Sects.Sect sect = sects().sect(sectId);
            extra = " The " + (sect == null ? "sect" : sect.name()) + " won't forget it (standing −30).";
        }
        scenes.add(scene(life, day, "ABODE", Map.of("seized", vein.id(), "cost", cost), vein.name() + " is yours. Cutting and sealing the cave costs "
                + cost + " spirit stones." + extra));
    }

    private DtXxScene buildAbode(DtXxLife life, CharacterSheet sheet, int day, String id) {
        Abode a = atAbode(sheet, "build");
        if (a.seatOf != null) throw bad(a.name + " is your sect's seat: its works are the sect's buildings (the Sect tab).");
        Abodes.Building b;
        try {
            b = Abodes.Building.valueOf(id == null ? "" : id);
        } catch (IllegalArgumentException e) {
            throw bad("Build what?");
        }
        a.rootYield = SpiritRoots.mineYield(sheet.spiritRoots);
        Abodes.accrue(a, regions().region(a.region), day);
        String why = Abodes.whyNotBuild(a, b, sheet.stones, day);
        if (why != null) throw bad(why + ".");
        long cost = Abodes.build(a, b, day);
        sheet.stones -= cost;
        int level = a.buildings.get(b.name());
        return scene(life, day, "ABODE", Map.of("built", b.name(), "level", level, "cost", cost), "Work begins on the " + b.label
                + (b.maxLevel() > 1 ? " (level " + level + ")" : "") + " for " + cost + " spirit stones. It will be ready in a month.");
    }

    private DtXxScene collectAbode(DtXxLife life, CharacterSheet sheet, int day) {
        Abode a = atAbode(sheet, "collect from");
        a.rootYield = SpiritRoots.mineYield(sheet.spiritRoots);
        Abodes.accrue(a, regions().region(a.region), day);
        Map<String, Integer> got = new LinkedHashMap<>();
        long stones = Abodes.collect(a, got);
        if (stones <= 0 && got.isEmpty()) throw bad("There's nothing to collect yet: the vein gives its stones once a month.");
        sheet.stones += stones;
        got.forEach(sheet::addItem);
        return scene(life, day, "ABODE", Map.of("collected", stones, "items", got), "You collect " + stones + " spirit stones from the vein"
                + (got.isEmpty() ? "" : ", and from the garden " + PlainText.items(got)) + ".");
    }

    private DtXxScene abandonAbode(DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        Abode a = sheet.abode;
        if (a == null) throw bad("You have no abode.");
        if (!a.region.equals(sheet.region)) throw bad("Give it up where it is: at " + a.name + ".");
        if (a.seatOf != null) throw bad(a.name + " is a sect's seat. It can't be given up.");
        Map<String, Integer> got = new LinkedHashMap<>();
        a.rootYield = SpiritRoots.mineYield(sheet.spiritRoots);
        Abodes.accrue(a, regions().region(a.region), day);
        sheet.stones += Abodes.collect(a, got);
        got.forEach(sheet::addItem);
        state.veinHolders.put(a.vein, Abodes.EMPTY);
        WorldState.OldAbode old = new WorldState.OldAbode();
        old.buildings = Abodes.buildingsOf(a);
        old.emptyUntilYear = day / Cultivation.DAYS_PER_YEAR + Abodes.EMPTY_YEARS_MIN;
        state.oldAbodes.put(a.vein, old);
        sheet.abode = null;
        return scene(life, day, "ABODE", Map.of("abandoned", a.vein), "You take what the cave holds and walk away from " + a.name
                + ". The buildings stay for whoever comes next.");
    }

    private Abode atAbode(CharacterSheet sheet, String what) {
        if (sheet.abode == null) throw bad("You have no abode.");
        if (!sheet.abode.region.equals(sheet.region)) throw bad("You can only " + what + " your abode there, at " + sheet.abode.name + ".");
        return sheet.abode;
    }

    /** At the character's abode now (its region). */
    private boolean atAbode(CharacterSheet sheet) {
        return sheet.abode != null && sheet.abode.region.equals(sheet.region);
    }

    /** The yearly tick for the abode: its yield and garden counted, and the raids rolled. */
    private List<String> abodeTick(DtXxWorld world, CharacterSheet sheet, int day) {
        Abode a = sheet.abode;
        if (a == null) return List.of();
        RegionCatalog.Region region = regions().has(a.region) ? regions().region(a.region) : null;
        a.rootYield = SpiritRoots.mineYield(sheet.spiritRoots);
        Abodes.accrue(a, region, day);
        boolean demonic = region != null && "blood_river_sect".equals(region.controller());
        return Abodes.raids(a, day, atAbode(sheet), demonic, new Rng(world.getSeed() * 4099L + a.claimedDay + day / Cultivation.DAYS_PER_YEAR));
    }

    /** On death the abode becomes a legacy site, and its vein stands empty for 10–30 years with the buildings in it. */
    private void abodeOnDeath(WorldState state, CharacterSheet sheet, int lifeNumber, int day) {
        Abode a = sheet.abode;
        if (a == null) return;
        a.rootYield = SpiritRoots.mineYield(sheet.spiritRoots);
        Abodes.accrue(a, regions().has(a.region) ? regions().region(a.region) : null, day);
        Map<String, Integer> left = new LinkedHashMap<>();
        long stones = Abodes.collect(a, left);
        if (stones > 0 || !left.isEmpty()) {
            WorldState.Legacy legacy = new WorldState.Legacy();
            legacy.life = lifeNumber;
            legacy.region = a.region;
            legacy.items = left;
            legacy.stones = stones;
            // A cave with a formation is harder to find and break into
            legacy.looted = new Rng(day * 131L + lifeNumber).chance(Abodes.level(a, Abodes.Building.DEFENSIVE_FORMATION, day) > 0 ? 0.1 : 0.2);
            state.legacies.add(legacy);
        }
        WorldState.OldAbode old = new WorldState.OldAbode();
        old.life = lifeNumber;
        old.buildings = Abodes.buildingsOf(a);
        old.emptyUntilYear = day / Cultivation.DAYS_PER_YEAR + Abodes.EMPTY_YEARS_MIN
                + new Rng(day * 17L + lifeNumber).nextInt(Abodes.EMPTY_YEARS_MAX - Abodes.EMPTY_YEARS_MIN + 1);
        state.oldAbodes.put(a.vein, old);
        state.veinHolders.put(a.vein, Abodes.EMPTY);
    }

    // ---- Founding a sect (29-abodes-founding-and-lords.md, section 2) ----

    private OwnSect ownSect(WorldState state, String id) {
        if (id == null) return null;
        for (OwnSect s : state.ownSects) if (s.id.equals(id)) return s;
        return null;
    }

    /** The sect this life founded, or null. */
    private OwnSect founded(WorldState state, CharacterSheet sheet) {
        return ownSect(state, sheet.foundedSect);
    }

    /** The world's sects found past the map's edge and those its lives founded, as the game knows them. */
    private List<Sects.Sect> extraSects(WorldState state) {
        List<Sects.Sect> out = new ArrayList<>(state.foundSects);
        for (OwnSect s : state.ownSects) out.add(OwnSects.asSect(s));
        return out;
    }

    private java.util.function.IntFunction<Npc> npcs(WorldState state) {
        Map<Integer, Npc> by = new java.util.HashMap<>();
        for (Npc n : state.npcs) by.put(n.id, n);
        return by::get;
    }

    /** The side the character fights for in a war: its sect, or the sect it founded. */
    private static String side(CharacterSheet sheet) {
        return sheet.sect != null ? sheet.sect : sheet.foundedSect;
    }

    /** The arts this character could found a sect on: branches at Lv 30+, best first. */
    private List<String> teachable(CharacterSheet sheet) {
        return sheet.levels.entrySet().stream()
                .filter(e -> arts.isArt(e.getKey()) && e.getValue() >= OwnSects.ART_LEVEL)
                .sorted((a, b) -> b.getValue() - a.getValue()).map(Map.Entry::getKey).toList();
    }

    private int bestArtLevel(CharacterSheet sheet) {
        int best = 0;
        for (Map.Entry<String, Integer> e : sheet.levels.entrySet()) {
            if (arts.isArt(e.getKey())) best = Math.max(best, e.getValue());
        }
        return best;
    }

    /** Why this life can't found a sect here and now, or null. The seat is the abode, and the founder must be at it. */
    private String whyNotFound(CharacterSheet sheet) {
        String why = OwnSects.whyNotFound(sheet.abode, Encounters.playerLevel(sheet), bestArtLevel(sheet), sheet.sect != null,
                sheet.foundedSect != null, sheet.stones);
        if (why == null && !atAbode(sheet)) why = "A sect is founded at its seat: go to " + sheet.abode.name;
        return why;
    }

    private DtXxScene foundSect(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String name, String art) {
        String why = whyNotFound(sheet);
        if (why != null) throw bad(why + ".");
        List<String> arts = teachable(sheet);
        String founding = art != null && arts.contains(art) ? art : arts.get(0);
        String sectName = name == null || name.isBlank() ? sheet.name + "'s Sect" : name.trim();
        if (sectName.length() > 40) sectName = sectName.substring(0, 40);
        Abode seat = sheet.abode;
        long cost = OwnSects.foundCost(seat.tier);
        sheet.stones -= cost;
        OwnSect s = OwnSects.found("psect_" + state.nextOwnSect++, sectName, seat, founding, sheet.karma, life.getNumber(), day);
        state.ownSects.add(s);
        sheet.foundedSect = s.id;
        seat.seatOf = s.id;
        int merged = OwnSects.mergeSeat(s, seat);
        worldSects.set(baseSects().with(extraSects(state)).withHalls(regions()));
        RegionCatalog.Region region = regions().region(s.region);
        // Founding in another sect's region makes it wary
        if (region.controller() != null && sects().sect(region.controller()) != null) sheet.standing.merge(region.controller(), -10, Integer::sum);
        return scene(life, day, "SECT", Map.of("founded", s.id, "cost", cost), "For " + cost + " spirit stones the cave over " + seat.name
                + " becomes the seat of the " + s.name + ", a Minor sect teaching " + PlainText.label(founding) + ". You are its Sect Master. Its vein now feeds the sect's treasury."
                + (merged > 0 ? " The cave's " + merged + " works become the sect's buildings." : ""));
    }

    /** The sect this life founded, with the founder at its seat. */
    private OwnSect atSeat(WorldState state, CharacterSheet sheet, String what) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        if (!s.region.equals(sheet.region)) throw bad("You can only " + what + " at the sect's seat, in " + PlainText.label(s.region) + ".");
        return s;
    }

    /** Pays from the treasury first, then from the founder's own stones. */
    private void pay(OwnSect s, CharacterSheet sheet, long cost) {
        double fromTreasury = Math.min(cost, Math.max(0, s.treasury));
        s.treasury -= fromTreasury;
        sheet.stones -= Math.round(cost - fromTreasury);
    }

    private DtXxScene recruit(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        OwnSect s = atSeat(state, sheet, "hold a recruiting rite");
        String why = OwnSects.whyNotRecruit(s, s.treasury, sheet.stones, day);
        if (why != null) throw bad(why + ".");
        pay(s, sheet, OwnSects.recruitCost(s));
        s.recruitDay = day + OwnSects.MONTH;
        Rng rng = rng(world, state);
        int cap = OwnSects.levelCap(s, Encounters.playerLevel(sheet), day);
        s.candidates.clear();
        int n = OwnSects.candidates(s, rng);
        List<String> who = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Npc npc = new Npc();
            npc.id = state.nextNpcId++;
            npc.gender = rng.chance(0.5) ? "male" : "female";
            npc.name = names.name(npc.gender, rng);
            npc.kind = "disciple";
            npc.region = s.region;
            npc.life = life.getNumber();
            npc.metDay = day;
            NpcTicks.born(npc, day, rng);
            NpcTicks.personality(npc, rng);
            npc.level = OwnSects.candidateLevel(s, cap, rng);
            npc.facts.add("met");
            state.npcs.add(npc);
            s.candidates.add(npc.id);
            who.add(npc.name + " (" + Realms.stage(npc.level) + ")");
        }
        return scene(life, day, "SECT", Map.of("candidates", s.candidates), "The rite draws " + n + " hopefuls to the gate of the "
                + s.name + ": " + String.join(", ", who) + ".");
    }

    private DtXxScene takeDisciple(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice) {
        OwnSect s = atSeat(state, sheet, "take disciples");
        int id = npcId(choice);
        if (!s.candidates.contains(id)) throw bad("That candidate isn't waiting at the gate.");
        if (s.disciples.size() >= s.grade.disciples) throw bad("A " + s.grade.label + " holds " + s.grade.disciples + " disciples.");
        Npc npc = Events.npc(state, id);
        if (npc == null || !npc.alive) throw bad("That candidate is gone.");
        OwnSects.take(s, id, day);
        npc.facts.add("your_disciple");
        if (s.arts.size() > 0) npc.art = s.arts.get(0);
        return scene(life, day, "SECT", Map.of("disciple", id), npc.name + " kneels and becomes an Outer disciple of the " + s.name + ".");
    }

    private DtXxScene promoteDisciple(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice) {
        OwnSect s = atSeat(state, sheet, "promote disciples");
        OwnSect.Disciple d = OwnSects.disciple(s, npcId(choice));
        if (d == null) throw bad("That's not one of your disciples.");
        Npc npc = Events.npc(state, d.npc);
        String why = OwnSects.whyNotPromote(d, npc);
        if (why != null) throw bad(why + ".");
        d.rank = d.rank.next();
        npc.mood += 5;
        return scene(life, day, "SECT", Map.of("promoted", d.npc, "rank", d.rank.name()), npc.name + " rises to " + d.rank.label() + ".");
    }

    private DtXxScene postMission(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String type, String danger,
                                  String disciple, Integer tier) {
        OwnSect s = atSeat(state, sheet, "post missions");
        Sects.MissionType t;
        OwnSects.Danger dg;
        try {
            t = Sects.MissionType.valueOf(type == null ? "HUNT" : type);
            dg = OwnSects.Danger.valueOf(danger == null ? "NORMAL" : danger);
        } catch (IllegalArgumentException e) {
            throw bad("No such mission.");
        }
        int tr = tier == null ? s.tier : tier;
        OwnSect.Disciple d = disciple == null || disciple.isBlank() ? OwnSects.pick(s, dg, npcs(state), day) : OwnSects.disciple(s, npcId(disciple));
        String why = OwnSects.whyNotPost(s, d, tr, day);
        if (why != null) throw bad(why + ".");
        OwnSect.Posted m = OwnSects.post(s, d, t, dg, tr, day);
        Npc npc = Events.npc(state, d.npc);
        int chance = (int) Math.round(100 * OwnSects.successChance(npc.level, m.level, dg, OwnSects.active(s, OwnSects.Building.MISSION_HALL, day)));
        OwnSects.assign(s, npcs(state), day);
        return scene(life, day, "SECT", Map.of("posted", m.id), npc.name + " sets out on a " + dg.label.toLowerCase() + " "
                + t.name().toLowerCase() + " mission (tier " + tr + ", " + chance + "% to succeed), back within " + dg.days + " days.");
    }

    private DtXxScene sectBuild(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id) {
        OwnSect s = atSeat(state, sheet, "build");
        OwnSects.Building b;
        try {
            b = OwnSects.Building.valueOf(id == null ? "" : id);
        } catch (IllegalArgumentException e) {
            throw bad("No such building.");
        }
        String why = OwnSects.whyNotBuild(s, b, s.treasury, sectWorks.hasOre(regions().region(s.region)), day);
        if (why != null) throw bad(why + ".");
        long cost = OwnSects.build(s, b, day);
        int lv = OwnSects.level(s, b);
        return scene(life, day, "SECT", Map.of("built", b.name(), "level", lv, "cost", cost), "The treasury pays " + cost + " spirit stones and work begins on the "
                + b.label + (lv > 1 ? " (level " + lv + ")" : "") + ". It will be ready in a month.");
    }

    private DtXxScene sectStipend(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        s.stipendShare = switch (choice == null ? "" : choice) {
            case "HALF", "LOW" -> 0.5;
            case "FULL", "NORMAL" -> 1;
            case "GENEROUS" -> 1.5;
            default -> throw bad("The stipend is LOW, NORMAL or GENEROUS.");
        };
        return scene(life, day, "SECT", Map.of("stipend", s.stipendShare), "The " + s.name + " now pays its disciples "
                + (s.stipendShare < 1 ? "half the usual stipend. They'll notice." : s.stipendShare > 1 ? "half again the usual stipend. They'll notice that too." : "the usual stipend."));
    }

    private DtXxScene sectTreasury(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice, Integer count) {
        OwnSect s = atSeat(state, sheet, "open the treasury");
        long amount = count == null ? 0 : Math.max(0, count);
        if ("GIVE".equals(choice)) {
            if (amount <= 0 || amount > sheet.stones) throw bad("You can give up to " + sheet.stones + " spirit stones.");
            sheet.stones -= amount;
            s.treasury += amount;
            return scene(life, day, "SECT", Map.of("gave", amount), "You put " + amount + " spirit stones into the treasury of the " + s.name + ".");
        }
        long have = (long) Math.floor(Math.max(0, s.treasury));
        if (amount <= 0) amount = have;
        if (amount > have) throw bad("The treasury holds " + have + " spirit stones.");
        s.treasury -= amount;
        sheet.stones += amount;
        return scene(life, day, "SECT", Map.of("took", amount), "You take " + amount + " spirit stones from the treasury of the " + s.name + ".");
    }

    private DtXxScene declareWar(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String target) {
        OwnSect s = atSeat(state, sheet, "declare war");
        Sects.Sect enemy = sects().sect(target);
        if (enemy == null || enemy.id().equals(s.id)) throw bad("No such sect to fight.");
        if (state.wars.stream().anyMatch(w -> w.involves(s.id))) throw bad("The " + s.name + " is at war already.");
        long cost = Math.round(OwnSects.WAR_D * Items.tierD(s.tier));
        if (s.treasury + sheet.stones < cost) throw bad("A war costs " + cost + " spirit stones.");
        pay(s, sheet, cost);
        WorldState.War w = new WorldState.War();
        int year = day / Cultivation.DAYS_PER_YEAR;
        w.a = s.id;
        w.b = enemy.id();
        w.startYear = year;
        w.endYear = year + 1 + new Rng(day * 31L + s.nextMission).nextInt(3);
        state.wars.add(w);
        sheet.standing.merge(enemy.id(), -50, Integer::sum);
        return scene(life, day, "SECT", Map.of("war", enemy.id(), "cost", cost), "The " + s.name + " declares war on the " + enemy.name()
                + " (" + cost + " spirit stones). It runs until year " + w.endYear + "; every enemy disciple you hunt tilts it.");
    }

    /** A later life comes home: recognised by the sect a past life founded, it joins at Core rank, with the old quarters as its cave. */
    private DtXxScene returnToSect(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id) {
        OwnSect s = ownSect(state, id);
        if (s == null || s.founderAlive || s.founderLife >= life.getNumber()) throw bad("No sect remembers you here.");
        if (!s.region.equals(sheet.region)) throw bad("The " + s.name + " is in " + PlainText.label(s.region) + ".");
        if (sheet.sect != null) throw bad("You belong to another sect: leave it first.");
        Sects.join(sheet, s.id, Sects.Rank.CORE);
        String cave = "";
        Abodes.Vein vein = vein(state, s.vein);
        if (sheet.abode == null && vein != null) {
            sheet.abode = Abodes.open(vein, day);
            sheet.abode.seatOf = s.id;
            cave = " Your old quarters over " + vein.name() + " are yours again.";
        }
        return scene(life, day, "SECT", Map.of("returned", s.id), "The elders of the " + s.name + " look at you a long time, then bow: their founder has come back across the Wheel."
                + " You join at Core rank." + cave);
    }

    private static int npcId(String s) {
        try {
            return Integer.parseInt(s == null ? "" : s.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Which disciple?");
        }
    }

    /** Sects that may come to war with this sect: by alignment, and those it took a vein from. */
    private Map<String, Double> hostile(OwnSect s, CharacterSheet sheet) {
        Map<String, Double> out = new LinkedHashMap<>();
        boolean strong = s.grade != OwnSects.Grade.MINOR;
        if ("righteous".equals(s.alignment) || ("neutral".equals(s.alignment) && strong)) out.put("blood_river_sect", 0.05);
        if ("demonic".equals(s.alignment) || ("neutral".equals(s.alignment) && strong)) for (String r : RIGHTEOUS) out.put(r, 0.05);
        for (String f : sheet.flags) if (f.startsWith("seized_vein_from:")) out.put(f.substring("seized_vein_from:".length()), 0.15);
        out.keySet().removeIf(id -> sects().sect(id) == null || id.equals(s.id));
        return out;
    }

    /** The founder's sect, a month and a year at a time: treasury, missions, growth, loyalty, report, and wars declared on it. */
    private List<String> ownSectTick(DtXxWorld world, WorldState state, CharacterSheet sheet, int day) {
        OwnSect s = founded(state, sheet);
        if (s == null || !s.founderAlive) return List.of();
        List<String> news = new ArrayList<>();
        if (sheet.abode != null && s.id.equals(sheet.abode.seatOf)) OwnSects.mergeSeat(s, sheet.abode);
        if (s.transitTo != null && day >= s.transitUntil) news.add(sectArrive(state, sheet, s, day));
        Abode seat = sheet.abode != null && s.id.equals(sheet.abode.seatOf) ? sheet.abode : null;
        java.util.function.IntFunction<Npc> npcs = npcs(state);
        int lvl = Encounters.playerLevel(sheet);
        Rng rng = new Rng(world.getSeed() * 6007L + s.monthDay + s.foundedDay);
        RegionCatalog.Region seatRegion = regions().has(s.region) ? regions().region(s.region) : null;
        news.addAll(OwnSects.months(s, seat, sectWorks, seatRegion, npcs, lvl, day, rng));
        // The founder's tithe of the vein comes to the founder
        long tithe = (long) Math.floor(s.titheDue);
        if (tithe > 0) {
            sheet.stones += tithe;
            s.titheDue -= tithe;
        }
        int year = day / Cultivation.DAYS_PER_YEAR;
        for (int y = s.year + 1; y <= year; y++) {
            if (state.wars.stream().anyMatch(w -> w.involves(s.id))) continue;
            Rng wr = new Rng(world.getSeed() * 9001L + y + s.foundedDay);
            for (Map.Entry<String, Double> h : hostile(s, sheet).entrySet()) {
                if (!wr.chance(h.getValue())) continue;
                WorldState.War w = new WorldState.War();
                w.a = h.getKey();
                w.b = s.id;
                w.startYear = y;
                w.endYear = y + 1 + wr.nextInt(3);
                state.wars.add(w);
                Sects.Sect e = sects().sect(h.getKey());
                news.add(OwnSects.log(s, "War: the " + (e == null ? h.getKey() : e.name()) + " has declared war on the " + s.name
                        + ". Its disciples are on your roads; every one you hunt tilts the war."));
                break;
            }
        }
        news.addAll(OwnSects.years(s, npcs, NpcTicks::affinity, day, rng));
        return news;
    }

    // ---- Sect v2: posts, split, hold, halls, arts, relocation, duels ----

    private DtXxScene sectPosts(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String post, Integer count) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        int n = count == null ? 0 : Math.max(0, count);
        if ("DUELS".equals(post)) {
            s.posts.put("DUELS", Math.max(1, Math.min(3, n)));
            return scene(life, day, "SECT", Map.of("duels", s.posts.get("DUELS")), "In a war the " + s.name + " will put forward "
                    + s.posts.get("DUELS") + " champions.");
        }
        OwnSects.Building b = OwnSects.building(post);
        if (b == null || b.staff == null) throw bad("That post takes no staff.");
        s.posts.put(b.name(), n);
        OwnSects.assign(s, npcs(state), day);
        return scene(life, day, "SECT", Map.of("post", b.name(), "count", n), "The " + b.label + " is to have " + n + " at work; "
                + OwnSects.staffed(s, b) + " are there now.");
    }

    private DtXxScene sectHead(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String building, String npc) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        OwnSects.Building b = OwnSects.building(building);
        if (b == null) throw bad("No such building.");
        if (npc == null || npc.isBlank()) {
            s.heads.remove(b.name());
            OwnSects.assign(s, npcs(state), day);
            return scene(life, day, "SECT", Map.of("head", b.name()), "Nobody heads the " + b.label + " now.");
        }
        OwnSect.Disciple d = OwnSects.disciple(s, npcId(npc));
        if (d == null || d.rank != Sects.Rank.ELDER) throw bad("Only an Elder can head a hall.");
        s.heads.values().removeIf(v -> v == d.npc);
        s.heads.put(b.name(), d.npc);
        OwnSects.assign(s, npcs(state), day);
        Npc n = Events.npc(state, d.npc);
        return scene(life, day, "SECT", Map.of("head", b.name(), "npc", d.npc), (n == null ? "The Elder" : n.name) + " now heads the " + b.label + ".");
    }

    private DtXxScene sectSplit(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        String[] parts = choice == null ? new String[0] : choice.split("/");
        if (parts.length != 3) throw bad("The split is tithe/treasury/disciples, e.g. 40/40/20.");
        int a, b, c;
        try {
            a = Integer.parseInt(parts[0].trim());
            b = Integer.parseInt(parts[1].trim());
            c = Integer.parseInt(parts[2].trim());
        } catch (NumberFormatException e) {
            throw bad("The split is three whole numbers.");
        }
        if (a < 0 || b < 0 || c < 0 || a + b + c != 100) throw bad("The three shares must add up to 100.");
        s.tithePct = a;
        s.treasuryPct = b;
        s.disciplesPct = c;
        return scene(life, day, "SECT", Map.of("split", choice), "The vein's yield is split: " + a + "% to you, " + b + "% to the treasury, "
                + c + "% to the disciples' cultivation.");
    }

    private DtXxScene sectTrainingHold(DtXxLife life, WorldState state, CharacterSheet sheet, int day, Integer count) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        int hold = count == null ? 0 : Math.max(0, Math.min(6, count));
        s.trainingHold = hold;
        int cap = OwnSects.levelCap(s, Encounters.playerLevel(sheet), day);
        return scene(life, day, "SECT", Map.of("hold", hold), hold == 0
                ? "The Training Hall trains as far as it can: disciples may grow to Lv " + cap + "."
                : "The Training Hall holds the disciples to realm " + hold + ": they grow no further than Lv " + cap + ", and their stipends with them.");
    }

    private DtXxScene sectHallUse(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String hall, String use) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        if ("PILL_HALL".equals(hall)) {
            if (!"SELL".equals(use) && !"FEED".equals(use)) throw bad("The Pill Hall's pills are SOLD or FED to the disciples.");
            s.pillUse = use;
            return scene(life, day, "SECT", Map.of("pills", use), "SELL".equals(use) ? "The Pill Hall's pills go to market." : "The Pill Hall's pills go to the disciples: they grow faster.");
        }
        if ("FORGE".equals(hall)) {
            if (!"SELL".equals(use) && !"ARM".equals(use)) throw bad("The Forge's gear is SOLD or given out (ARM).");
            s.forgeUse = use;
            return scene(life, day, "SECT", Map.of("gear", use), "SELL".equals(use) ? "The Forge's gear goes to market." : "The Forge's gear arms the disciples: the sect is stronger in war.");
        }
        throw bad("Which hall: PILL_HALL or FORGE?");
    }

    private DtXxScene sectArt(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String art) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        if (art == null || !teachable(sheet).contains(art)) throw bad("You can teach only an art you have at Lv " + OwnSects.ART_LEVEL + "+.");
        if (s.arts.contains(art)) throw bad("The sect teaches it already.");
        int pav = OwnSects.active(s, OwnSects.Building.SCRIPTURE_PAVILION, day);
        if (s.arts.size() >= 1 + Math.max(0, pav - 1)) throw bad("The Scripture Pavilion must be at level " + (s.arts.size() + 1) + " to teach another art.");
        s.arts.add(art);
        worldSects.set(baseSects().with(extraSects(state)).withHalls(regions()));
        return scene(life, day, "SECT", Map.of("art", art), "The " + s.name + " now teaches " + PlainText.label(art) + " too.");
    }

    /**
     * Moving the sect: the founder stands in the new vein's region; an empty vein is cut at once, a held one is taken in
     * a fight (the seizure). Either way the treasury (then the founder) pays the cutting and half of every building
     * rebuilt, and the sect is in transit 90 days + 60 per tier between the seats.
     */
    private int relocateSect(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id, List<DtXxScene> scenes) {
        OwnSect s = founded(state, sheet);
        if (s == null || !s.founderAlive) throw bad("You haven't founded a sect.");
        Abodes.Vein vein = veinHere(state, sheet, id);
        String why = OwnSects.whyNotRelocate(s, vein.id(), vein.grade(), day);
        if (why == null && !regionOpen(state, sheet, vein.region())) why = "The region's lord hasn't accepted you";
        if (why != null) throw bad(why + ".");
        String holder = veinHolder(vein, state, day);
        if (Abodes.YOU.equals(holder)) throw bad("That vein is yours already.");
        long rebuild = OwnSects.rebuildCost(s, vein.tier());
        // A vein the sect won in a war is its own to move to: no seizure
        boolean empty = Abodes.EMPTY.equals(holder) || ("sect:" + s.id).equals(holder);
        long cost = (empty ? claimCost(state, vein) : Abodes.cuttingCost(vein) / 2) + rebuild;
        if (Math.max(0, s.treasury) + sheet.stones < cost) throw bad("Moving the sect there costs " + cost + " spirit stones (the cutting and half of every building).");
        if (empty) {
            pay(s, sheet, cost);
            beginMove(state, s, vein, day);
            scenes.add(scene(life, day, "SECT", Map.of("relocate", vein.id(), "cost", cost), "The " + s.name + " will move to " + vein.name() + " ("
                    + vein.grade().label + ", tier " + vein.tier() + "). It costs " + cost + " spirit stones; the sect arrives on day " + s.transitUntil
                    + ". Until then there's no yield, no work and no missions, and the stipends are still paid."));
            return day;
        }
        OpenFight fight = seizeFight(world, life, state, sheet, day, vein, holder, scenes);
        fight.relocate = true;
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    /**
     * A war won (29-abodes-founding-and-lords.md, section 2): 40% of the time the beaten sect cedes one of the veins it
     * holds; it's the winner's to move its seat to (RELOCATE_SECT, no seizure). No outposts: a ceded vein yields nothing
     * until the sect moves there.
     */
    private String cededVein(WorldState state, OwnSect won, String loser, int day, Rng rng) {
        if (ownSect(state, loser) != null || !rng.chance(0.4)) return null;
        for (RegionCatalog.Region r : regions().regions()) {
            Abodes.Vein v = Abodes.regionVein(r);
            if (v == null || v.grade() == Abodes.Grade.MINOR) continue;
            if (!("sect:" + loser).equals(veinHolder(v, state, day))) continue;
            state.veinHolders.put(v.id(), "sect:" + won.id);
            Sects.Sect ls = sects().sect(loser);
            return OwnSects.log(won, "The " + (ls == null ? loser : ls.name()) + " cedes " + v.name() + " in " + r.name()
                    + " to the " + won.name + ". The sect can move its seat there without a fight (RELOCATE_SECT).");
        }
        return null;
    }

    private void beginMove(WorldState state, OwnSect s, Abodes.Vein vein, int day) {
        OwnSects.startTransit(s, vein.id(), vein.tier(), day);
        state.veinHolders.put(vein.id(), "sect:" + s.id);
    }

    /** A seizure for the sect's new seat is won: pay and set out. */
    private void sectSeizedMove(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String veinId, List<DtXxScene> scenes) {
        OwnSect s = founded(state, sheet);
        Abodes.Vein vein = vein(state, veinId);
        if (s == null || vein == null || s.transitTo != null) return;
        String holder = veinHolder(vein, state, day);
        long cost = Abodes.cuttingCost(vein) / 2 + OwnSects.rebuildCost(s, vein.tier());
        cost = Math.min(cost, Math.max(0, (long) s.treasury) + sheet.stones);
        pay(s, sheet, cost);
        if (holder.startsWith("sect:")) {
            String sectId = holder.substring(5);
            sheet.flags.add("seized_vein_from:" + sectId);
            sheet.standing.merge(sectId, -30, Integer::sum);
        }
        beginMove(state, s, vein, day);
        scenes.add(scene(life, day, "SECT", Map.of("relocate", vein.id(), "cost", cost), vein.name() + " is taken. The " + s.name
                + " pays " + cost + " spirit stones and moves; it arrives on day " + s.transitUntil + "."));
    }

    /** The move's end: the old seat's vein empties (its cave stays for whoever comes), the founder's abode is the new seat. */
    private String sectArrive(WorldState state, CharacterSheet sheet, OwnSect s, int day) {
        Abodes.Vein to = vein(state, s.transitTo);
        if (to == null) {
            s.transitTo = null;
            return OwnSects.log(s, "The move fell through.");
        }
        Abode old = sheet.abode != null && s.id.equals(sheet.abode.seatOf) ? sheet.abode : null;
        if (old != null) {
            state.veinHolders.put(old.vein, Abodes.EMPTY);
            WorldState.OldAbode oa = new WorldState.OldAbode();
            oa.buildings = Abodes.buildingsOf(old);
            oa.emptyUntilYear = day / Cultivation.DAYS_PER_YEAR + Abodes.EMPTY_YEARS_MIN;
            state.oldAbodes.put(old.vein, oa);
        }
        sheet.abode = Abodes.open(to, day);
        sheet.abode.seatOf = s.id;
        state.veinHolders.put(to.id(), Abodes.YOU);
        OwnSects.arrive(s, to.id(), to.region(), to.tier());
        worldSects.set(baseSects().with(extraSects(state)).withHalls(regions()));
        return "The " + s.name + " has arrived at " + to.name() + ". The buildings stand again at their levels.";
    }

    /**
     * A founded sect's champion duels when its war is decided: its founder (if alive) and its Core disciples and Elders,
     * strongest first, each against an enemy champion at the enemy's middle layer +3, played out on the battle engine.
     * Each won shifts the odds 15% toward the sect; returns the shift for side a.
     */
    private double duelSway(DtXxWorld world, WorldState state, CharacterSheet sheet, WorldState.War w, int day, Rng rng, List<String> news) {
        OwnSect own = ownSect(state, w.a) != null ? ownSect(state, w.a) : ownSect(state, w.b);
        if (own == null) return 0;
        boolean ownIsA = own.id.equals(w.a);
        String enemyId = ownIsA ? w.b : w.a;
        Sects.Sect enemy = sects().sect(enemyId);
        int enemyTier = sectTier(enemyId);
        java.util.function.IntFunction<Npc> npcs = npcs(state);
        int martial = OwnSects.active(own, OwnSects.Building.MARTIAL_HALL, day);
        List<LiveFights.Spec> ours = new ArrayList<>();
        if (own.founderAlive && own.id.equals(sheet.foundedSect)) ours.add(playerSpec(sheet, day));
        for (OwnSect.Disciple d : OwnSects.champions(own, npcs, day)) {
            Npc n = npcs.apply(d.npc);
            String art = n.art == null && !own.arts.isEmpty() ? own.arts.get(0) : n.art;
            ours.add(LiveFights.person(n.name, art == null ? "spear" : art, n.level + martial, n.level + martial));
        }
        String enemyArt = enemy != null && enemy.teaches() != null && !enemy.teaches().isEmpty() ? enemy.teaches().get(0) : "spear";
        int enemyLevel = Math.min(60, OwnSects.missionLevel(enemyTier) + 3);
        int duels = Math.min(OwnSects.duels(own), ours.size());
        double sway = 0;
        own.duels = new ArrayList<>();
        for (int i = 0; i < duels; i++) {
            LiveFights.Spec mine = ours.get(i);
            LiveFights.Spec theirs = LiveFights.person((enemy == null ? "Enemy" : enemy.name()) + " champion " + (i + 1), enemyArt, enemyLevel, enemyLevel);
            List<com.cerouno.mythrift.games.xianxia.battle5.Fighter> fs = new ArrayList<>();
            fs.add(LiveFights.fighter(mine, 0));
            fs.add(LiveFights.fighter(theirs, 1));
            var setup = new com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Setup(fs, 0, world.getSeed() * 131L + day * 17L + i, LiveFights.BEAM, false, Map.of());
            var end = com.cerouno.mythrift.games.xianxia.battle5.LiveFight.play(setup, List.of(), true);
            boolean won = end.phase() == com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Phase.WON;
            sway += won ? OwnSects.DUEL_SWAY : -OwnSects.DUEL_SWAY;
            String line = "Champion duel " + (i + 1) + ": " + mine.name() + " (" + Realms.stage(mine.level()) + ") " + (won ? "beat" : "lost to") + " "
                    + theirs.name() + " (" + Realms.stage(theirs.level()) + ").";
            own.duels.add(line);
            news.add(OwnSects.log(own, line));
        }
        return ownIsA ? sway : -sway;
    }

    /** Side a's odds in a war with a founded sect in it: strength against strength, tilted by the hunts. */
    private double ownWarOdds(WorldState state, CharacterSheet sheet, WorldState.War w, int day) {
        double a = sideStrength(state, sheet, w.a, day), b = sideStrength(state, sheet, w.b, day);
        double odds = a / Math.max(1, a + b) + 0.03 * (w.help.getOrDefault(w.a, 0) - w.help.getOrDefault(w.b, 0));
        return Math.max(0.1, Math.min(0.9, odds));
    }

    private double sideStrength(WorldState state, CharacterSheet sheet, String id, int day) {
        OwnSect own = ownSect(state, id);
        if (own != null) {
            int founder = own.founderAlive && id.equals(sheet.foundedSect) ? Encounters.playerLevel(sheet) : 0;
            return OwnSects.strength(own, npcs(state), founder, day);
        }
        Sects.Sect s = sects().sect(id);
        int tier = s != null && regions().has(s.region()) ? regions().region(s.region()).tier() : 2;
        return OwnSects.npcStrength(tier);
    }

    private int sectTier(String id) {
        Sects.Sect s = sects().sect(id);
        return s != null && regions().has(s.region()) ? regions().region(s.region()).tier() : 2;
    }

    private OwnSectView ownSectView(WorldState state, CharacterSheet sheet, int day) {
        OwnSect s = founded(state, sheet);
        if (s == null) return null;
        OwnSects.migrate(s);
        java.util.function.IntFunction<Npc> npcs = npcs(state);
        OwnSects.assign(s, npcs, day);
        int lvl = Encounters.playerLevel(sheet);
        double[] ld = s.lastLedger == null ? new double[10] : s.lastLedger;
        LedgerView ledger = new LedgerView(Math.round(ld[0]), Math.round(ld[1]), Math.round(ld[2]), Math.round(ld[3]), Math.round(ld[4]),
                Math.round(ld[5]), Math.round(ld[6]), Math.round(ld[7]), Math.round(ld[8]), Math.round(ld[9]));
        List<DiscipleView> disciples = new ArrayList<>();
        Map<String, Long> stipendBy = new LinkedHashMap<>();
        for (OwnSect.Disciple d : s.disciples) {
            Npc n = npcs.apply(d.npc);
            if (n == null || !n.alive) continue;
            String status = d.mission != null ? "On a mission" : day < d.injuredUntil ? "Injured until day " + d.injuredUntil : "At the seat";
            Sects.Rank next = d.rank.next();
            long st = Math.round(OwnSects.stipend(s, d, n));
            String postLabel = null;
            if (d.post != null) {
                boolean head = d.post.startsWith("HEAD:");
                OwnSects.Building pb = OwnSects.building(head ? d.post.substring(5) : d.post);
                if (pb != null) {
                    stipendBy.merge(pb.name(), st, Long::sum);
                    postLabel = head ? "Heads the " + pb.label : pb.label;
                }
            }
            disciples.add(new DiscipleView(n.id, n.name, n.level, d.rank.label(), next == null ? null : next.label(),
                    OwnSects.whyNotPromote(d, n), NpcTicks.affinity(n), status, List.copyOf(n.traits), st, postLabel,
                    com.cerouno.mythrift.games.xianxia.world.item.Jobs.npcLevel(n, com.cerouno.mythrift.games.xianxia.world.item.Jobs.ALCHEMY),
                    com.cerouno.mythrift.games.xianxia.world.item.Jobs.npcLevel(n, com.cerouno.mythrift.games.xianxia.world.item.Jobs.CRAFT)));
        }
        List<CandidateView> candidates = new ArrayList<>();
        for (int id : s.candidates) {
            Npc n = npcs.apply(id);
            if (n != null && n.alive) candidates.add(new CandidateView(n.id, n.name, n.level, List.copyOf(n.traits), n.goal));
        }
        List<PostedView> missions = new ArrayList<>();
        for (OwnSect.Posted m : s.missions) {
            Npc n = npcs.apply(m.disciple);
            double chance = n == null ? 0 : OwnSects.successChance(n.level, m.level, m.danger, OwnSects.active(s, OwnSects.Building.MISSION_HALL, day));
            missions.add(new PostedView(m.id, m.type.name(), m.danger.label, m.tier, m.level, n == null ? "?" : n.name,
                    Math.round(chance * 100), m.stones, Math.max(0, m.deadline - day)));
        }
        boolean ore = sectWorks.hasOre(regions().has(s.region) ? regions().region(s.region) : null);
        List<SectBuildingView> buildings = new ArrayList<>();
        for (OwnSects.Building b : OwnSects.Building.values()) {
            if (b == OwnSects.Building.MINE && !ore && OwnSects.level(s, b) == 0) continue;
            int lv = OwnSects.level(s, b);
            Integer ready = s.readyDay.get(b.name());
            Long output = s.lastWorks.containsKey(b.name()) ? s.lastWorks.get(b.name()) : null;
            long stip = stipendBy.getOrDefault(b.name(), 0L);
            String head = null;
            Integer h = s.heads.get(b.name());
            OwnSect.Disciple hd = h == null ? null : OwnSects.disciple(s, h);
            if (hd != null && ("HEAD:" + b.name()).equals(hd.post) && npcs.apply(h) != null) head = npcs.apply(h).name;
            int act = OwnSects.active(s, b, day);
            buildings.add(new SectBuildingView(b.name(), b.label, b.about, lv, b.maxLevel(), act, OwnSects.buildCost(s, b),
                    ready != null && ready > day ? ready : null, OwnSects.whyNotBuild(s, b, s.treasury, ore, day),
                    b.staff == null ? null : b.staff.label(), b.slots(act), OwnSects.wanted(s, b, day), OwnSects.staffed(s, b),
                    head, output, stip, output == null ? null : output - stip));
        }
        String war = null;
        for (WorldState.War w : state.wars) {
            if (!w.involves(s.id)) continue;
            Sects.Sect e = sects().sect(w.enemyOf(s.id));
            war = "At war with the " + (e == null ? w.enemyOf(s.id) : e.name()) + " until year " + w.endYear + ". You've hunted "
                    + w.help.getOrDefault(s.id, 0) + " of their disciples; the odds before the champion duels are " + Math.round(100 * (w.a.equals(s.id)
                    ? ownWarOdds(state, sheet, w, day) : 1 - ownWarOdds(state, sheet, w, day))) + "%.";
        }
        List<WarTargetView> targets = new ArrayList<>();
        if (war == null) {
            for (Sects.Sect x : sects().all()) if (!x.id().equals(s.id) && ownSect(state, x.id()) == null) targets.add(new WarTargetView(x.id(), x.name()));
        }
        List<String> champions = new ArrayList<>();
        if (s.founderAlive) champions.add(sheet.name + " (you, Lv " + lvl + ")");
        for (OwnSect.Disciple d : OwnSects.champions(s, npcs, day)) {
            Npc n = npcs.apply(d.npc);
            champions.add(n.name + " (" + d.rank.label() + ", " + Realms.stage(n.level) + ")");
        }
        String transit = null;
        if (s.transitTo != null) {
            Abodes.Vein to = vein(state, s.transitTo);
            transit = "Moving to " + (to == null ? s.transitTo : to.name()) + ": arrives on day " + s.transitUntil + ".";
        }
        int pav = OwnSects.active(s, OwnSects.Building.SCRIPTURE_PAVILION, day);
        String needs = OwnSects.nextGradeNeeds(s, npcs, lvl);
        return new OwnSectView(s.id, s.name, s.grade.label, s.region, PlainText.label(s.region), s.region.equals(sheet.region), s.reputation,
                s.alignment, (long) Math.floor(s.treasury), s.stipendShare, ledger,
                disciples, s.grade.disciples, candidates, OwnSects.whyNotRecruit(s, s.treasury, sheet.stones, day), OwnSects.recruitCost(s),
                missions, OwnSects.missionsAtOnce(s, day), buildings, s.grade.slots, OwnSects.used(s), s.grade.next() == null ? null : s.grade.next().label,
                needs, List.copyOf(s.report), List.copyOf(s.yearLog.subList(Math.max(0, s.yearLog.size() - 10), s.yearLog.size())),
                war, targets, Math.round(OwnSects.WAR_D * Items.tierD(s.tier)), List.copyOf(s.arts), OwnSects.levelCap(s, lvl, day),
                s.tithePct, s.treasuryPct, s.disciplesPct, OwnSects.trainingLevel(s, day), s.trainingHold, s.pillUse, s.forgeUse,
                OwnSects.idle(s, day), s.armoury, Math.round(OwnSects.strength(s, npcs, s.founderAlive ? lvl : 0, day)), OwnSects.duels(s),
                champions, List.copyOf(s.duels), transit, List.copyOf(s.lastMade), teachable(sheet), 1 + Math.max(0, pav - 1));
    }

    /** Founding, when this life could: the price, why not, the seat and the arts; and a past life's sect to come home to. */
    private FoundingView foundingView(WorldState state, CharacterSheet sheet, int lifeNumber) {
        String returnId = null, returnName = null;
        for (OwnSect s : state.ownSects) {
            if (!s.founderAlive && s.founderLife < lifeNumber && s.region.equals(sheet.region) && sheet.sect == null) {
                returnId = s.id;
                returnName = s.name;
            }
        }
        if (sheet.foundedSect != null && returnId == null) return null;
        if (sheet.foundedSect != null) return new FoundingView(0, "You've founded a sect in this life already", null, List.of(), returnId, returnName);
        Long cost = sheet.abode == null ? null : OwnSects.foundCost(sheet.abode.tier);
        return new FoundingView(cost == null ? 0 : cost, whyNotFound(sheet), sheet.abode == null ? null : sheet.abode.name, teachable(sheet), returnId, returnName);
    }

    private AbodeView abodeView(CharacterSheet sheet, int day) {
        Abode a = sheet.abode;
        if (a == null) return null;
        RegionCatalog.Region region = regions().has(a.region) ? regions().region(a.region) : null;
        a.rootYield = SpiritRoots.mineYield(sheet.spiritRoots);
        Abodes.accrue(a, region, day);
        List<BuildingView> buildings = new ArrayList<>();
        for (Abodes.Building b : Abodes.Building.values()) {
            int level = a.buildings.getOrDefault(b.name(), 0);
            Integer ready = a.readyDay.get(b.name());
            buildings.add(new BuildingView(b.name(), b.label, b.about, level, b.maxLevel(), Abodes.buildCost(a, b),
                    ready != null && ready > day ? ready : null, Abodes.active(a, b, day), Abodes.whyNotBuild(a, b, sheet.stones, day)));
        }
        int used = (int) a.buildings.values().stream().filter(v -> v > 0).count();
        return new AbodeView(a.vein, a.name, a.region, region == null ? a.region : region.name(), a.grade.label, a.tier,
                Abodes.meditation(a), Abodes.breakthrough(a), (long) Math.floor(a.banked), Math.round(Abodes.bankCap(a, day)),
                Math.round(Abodes.monthlyYield(a, day)), new LinkedHashMap<>(a.stock), buildings, a.grade.slots, used, atAbode(sheet),
                List.copyOf(a.log), PlainText.date(a.claimedDay), a.seatOf);
    }

    private List<VeinView> veinViews(RegionCatalog.Region region, CharacterSheet sheet, WorldState state, int day) {
        if (state == null) return List.of();
        List<VeinView> out = new ArrayList<>();
        for (Abodes.Vein v : Abodes.veins(region, state)) {
            String holder = veinHolder(v, state, day);
            String who;
            if (Abodes.YOU.equals(holder)) who = "You";
            else if (Abodes.EMPTY.equals(holder)) who = state.oldAbodes.containsKey(v.id()) ? "Empty (a past life's cave)" : "Empty";
            else if (holder.startsWith("sect:")) {
                Sects.Sect s = sects().sect(holder.substring(5));
                who = (s == null ? "A sect" : "The " + s.name()) + "'s outpost";
            } else who = "A rogue cultivator";
            String action = null;
            Long cost = null;
            String why = Abodes.YOU.equals(holder) ? null : whyNotAbode(sheet, v);
            if (!Abodes.YOU.equals(holder)) {
                if (Abodes.EMPTY.equals(holder)) {
                    action = "CLAIM_ABODE";
                    cost = claimCost(state, v);
                } else {
                    action = "SEIZE_ABODE";
                    cost = Abodes.cuttingCost(v) / 2;
                }
                if (why == null && sheet.stones < cost) why = "It costs " + cost + " spirit stones";
            }
            // A founder moves the sect instead: the vein becomes the new seat (Sect v2, relocation)
            OwnSect own = founded(state, sheet);
            if (own != null && own.founderAlive && !Abodes.YOU.equals(holder) && !v.id().equals(own.vein)) {
                action = "RELOCATE_SECT";
                cost = (Abodes.EMPTY.equals(holder) ? claimCost(state, v) : Abodes.cuttingCost(v) / 2) + OwnSects.rebuildCost(own, v.tier());
                why = OwnSects.whyNotRelocate(own, v.id(), v.grade(), day);
                if (why == null && !regionOpen(state, sheet, v.region())) why = "The region's lord hasn't accepted you";
                if (why == null && Math.max(0, own.treasury) + sheet.stones < cost) why = "Moving the sect here costs " + cost + " spirit stones";
            }
            out.add(new VeinView(v.id(), v.name(), v.grade().label, v.tier(), v.grade().meditation, v.grade().breakthrough,
                    Math.round(v.grade().yieldD * com.cerouno.mythrift.games.xianxia.world.item.Items.tierD(v.tier())), who, cost, action, why));
        }
        return out;
    }

    // ---- Sects (11-sects-and-factions.md, 27-sect-missions.md) ----

    /** A sect cave: +5% to a breakthrough taken there. */
    private int cavePlace(CharacterSheet sheet) {
        int place = sects().atSect(sheet) ? 5 : 0;
        if (atAbode(sheet)) place = Math.max(place, Abodes.breakthrough(sheet.abode));
        return place;
    }

    /** An elder guards the breakthroughs of inner disciples and above, at the sect: +5%. */
    private int protector(CharacterSheet sheet) {
        return sects().atSect(sheet) && sects().rank(sheet).ordinal() >= Sects.Rank.INNER.ordinal() ? 5 : 0;
    }

    private SectView sectView(CharacterSheet sheet, int day) {
        Sects.Sect sect = sects().sect(sheet.sect);
        if (sect == null) return null;
        boolean here = sects().atSect(sheet);
        Sects.Rank rank = sects().rank(sheet);
        // The board for your realm: the hall's missions of your tier and the one below, and the written ones not far beneath you
        int myTier = Math.max(1, com.cerouno.mythrift.games.xianxia.common.Realms.realm(Encounters.playerLevel(sheet)));
        List<MissionView> board = here ? sect.missions().stream()
                .filter(m -> {
                    int t = sects().tierOf(sect, m, regions());
                    // The hall: your tier and the one below; the written board: not more than a tier beneath you
                    return m.hall() ? t == myTier || t == myTier - 1 : t >= myTier - 1;
                })
                .map(m -> new MissionView(m.id(), m.title(), m.type().name(),
                Sects.about(m), m.reward(), m.deadline(), null, sects().takeProblem(sheet, m, day))).toList() : List.of();
        List<MissionView> active = new ArrayList<>();
        for (Sects.Active a : sheet.missions) {
            Sects.Mission m = sects().mission(sheet.sect, a.id());
            if (m == null) continue;
            String progress = switch (m.type()) {
                case HUNT -> a.progress() + " of " + m.countOrOne();
                case GATHER -> "hand in at the sect";
                case DELIVER -> "carry it to " + PlainText.label(m.region());
                case GUARD -> m.days() + " days at the sect";
            };
            active.add(new MissionView(m.id(), m.title(), m.type().name(), Sects.about(m), m.reward(), a.deadline() - day, progress, null));
        }
        List<TreasureView> treasury = here ? sects().treasury(sheet).stream()
                .map(o -> new TreasureView(o.key(), o.name(), o.price(), o.about(), o.locked())).toList() : List.of();
        Sects.Rank next = rank.next();
        return new SectView(sect.id(), sect.name(), rank.label(), sheet.contribution, sheet.contributionEarned,
                next == null ? null : next.label(), sects().promotionProblem(sheet), here, sect.cave(), board, active, treasury, healCost(sheet, day), warLine(sheet), dutyLine(sheet, day), contestLine(sheet, day),
                Math.max(1, Math.round(rank.stipendDays() * Encounters.stonesPerDay(Encounters.playerLevel(sheet)))), sheet.stipendDay);
    }

    private ItemView itemView(String key, int count) {
        ItemCatalog.ItemDef def = items.catalog().find(key);
        if (def == null) return new ItemView(key, PlainText.itemName(key), "KEY", count, 0, false, null, "", false, false);
        ItemCatalog.Grade grade = ItemCatalog.gradeOf(key);
        boolean usable = def.kind() == ItemCatalog.Kind.FLAG || def.kind() == ItemCatalog.Kind.CULT_PILL || def.kind() == ItemCatalog.Kind.HEAL_PILL
                || def.kind() == ItemCatalog.Kind.CLEANSE_PILL || def.kind() == ItemCatalog.Kind.BOOK;
        String about = items.describe(def, grade);
        String rolled = ItemCatalog.bonusOf(key);
        if (rolled != null) {
            int cut = about.indexOf(" · ", about.indexOf("tier"));
            about = (cut < 0 ? about : about.substring(0, cut)) + items.bonusLine(key);
        }
        String name = def.graded() ? def.name() + " (" + PlainText.label(grade.name()) + ")" : def.name();
        if (rolled != null) name += ", " + PlainText.label(rolled).toLowerCase(java.util.Locale.ROOT);
        boolean bound = currentSheet.get() != null && currentSheet.get().bound.contains(key);
        return new ItemView(key, name, def.kind().name(), count, bound ? 0 : items.sellPrice(key), usable, Items.slotOf(def), about,
                bound, Items.slotOf(def) != null && !bound);
    }

    /** Why the town's services are closed to this life here (a contested region), or null. */
    private String closedHere(CharacterSheet sheet) {
        WorldState state = currentState.get();
        if (state == null || regionOpen(state, sheet, sheet.region)) return null;
        Lords.Lord lord = lordOf(sheet.region);
        return "Closed to you: " + lord.name() + " hasn't accepted you. Beat the lord first.";
    }

    /** The region's shops. Shops sell only a manual's first volume, so one the character already has isn't offered. */
    private List<ShopView> shopViews(String region, CharacterSheet sheet) {
        List<ShopView> out = new ArrayList<>();
        for (ShopCatalog.Shop shop : shops().inRegion(region)) {
            List<OfferView> offers = shops().stock(shop.id()).stream()
                    .filter(o -> o.item().kind() != ItemCatalog.Kind.MANUAL || sheet.manuals.getOrDefault(o.item().branch(), 0) < shop.volumeCap())
                    .filter(o -> !shop.id().startsWith(AUCTION_PREFIX) || !lotSold(currentState.get(), shop.id(), o.key(), currentDay.get()))
                    .map(o -> {
                        int volume = o.item().kind() == ItemCatalog.Kind.MANUAL ? sheet.manuals.getOrDefault(o.item().branch(), 0) + 1 : 1;
                        return new OfferView(o.key(),
                                o.item().graded() ? o.item().name() + " (" + PlainText.label(o.grade().name()) + ")" : o.item().name() + ", volume " + volume,
                                o.item().kind().name(), shopPrice(sheet, shop.id(), items.price(o.item(), o.grade(), volume)), items.describe(o.item(), o.grade()));
                    }).toList();
            out.add(new ShopView(shop.id(), shop.name(), offers, closedHere(sheet)));
        }
        return out;
    }

    private RegionView regionView(String id, CharacterSheet sheet) {
        // (uncharted exits come from the world state read for this request)
        RegionCatalog.Region region = regions().region(regions().has(id) ? id : HOME_REGION);
        List<RoadView> roads = regions().roadsFrom(region.id()).stream().map(road -> {
            RegionCatalog.Region to = regions().region(road.to());
            RegionCatalog.LevelRange range = to.levelRange();
            return new RoadView(to.id(), to.name(), to.tier(), road.days(), range == null ? null : range.lo(),
                    range == null ? null : range.hi(), range == null ? null : range.label(), false, roadClosed(currentState.get(), sheet, region, to.id()));
        }).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        for (Frontier.Slot slot : frontierFrom(region.id())) {
            roads.add(new RoadView(slot.id, slot.id.startsWith("array_") ? "The ancient teleport array" : slot.coast ? "Across the sea" : "Uncharted lands", slot.lo,
                    slot.id.startsWith("array_") ? 1 : slot.coast ? Frontier.VOYAGE_DAYS : slot.days, null, null,
                    "unknown, tier " + slot.lo + (slot.hi > slot.lo ? "–" + slot.hi : ""), true, roadClosed(currentState.get(), sheet, region, slot.id)));
        }
        WorldState here = currentState.get();
        List<SiteView> sites = here == null ? new ArrayList<>() : here.sites.stream().filter(x -> x.region.equals(region.id()))
                .map(x -> new SiteView(x.id, x.kind.name(), x.name, (x.foundDay < sheet.bornDay ? "Remembered from a past life. " : "") + x.line, x.looted, siteAction(x, sheet)))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        if (here != null) {
            for (Sects.Sect sect : here.foundSects) {
                if (!sect.region().equals(region.id())) continue;
                boolean member = sect.id().equals(sheet.sect);
                sites.add(new SiteView("sect:" + sect.id(), "SECT", sect.name(), here.foundSectLines.getOrDefault(sect.id(), "") + " Teaches "
                        + String.join(", ", sect.teaches().stream().map(PlainText::label).toList()) + (member ? ". Your sect." : "."), false,
                        sheet.sect == null ? "Ask to join" : null));
            }
        }
        return new RegionView(region.id(), region.name(), region.tier(), region.controller(), region.line(), roads, shopViews(region.id(), sheet),
                region.levelRange() == null ? null : region.levelRange().label(), sites, commissionViews(region, sheet),
                veinViews(region, sheet, here, currentDay.get() == null ? 0 : currentDay.get()), lordView(here, sheet, region.id()));
    }

    /** The fight as the player sees it while it waits for their move (battle5: both armours, AP, statuses, art mechanics). */
    private FightView fightView(OpenFight fight) {
        com.cerouno.mythrift.games.xianxia.battle5.LiveFight.State st = replay(fight, false);
        com.cerouno.mythrift.games.xianxia.battle5.Fight battle = st.fight();
        List<FighterView> views = new ArrayList<>();
        for (com.cerouno.mythrift.games.xianxia.battle5.Fighter f : battle.fs) {
            List<StatusInfo> statuses = new ArrayList<>();
            for (com.cerouno.mythrift.games.xianxia.battle5.StatusView s : st.statuses(f)) {
                statuses.add(new StatusInfo(s.id(), s.name(), (int) Math.round(s.value()), s.turns(), s.about(), s.kind()));
            }
            views.add(new FighterView(f.id, f.name, f.side == 0 ? "PLAYER" : "ENEMY", f.alive, (int) Math.round(Math.max(0, f.hp)),
                    (int) Math.round(f.maxHp), (int) Math.round(f.pa), (int) Math.round(f.maxPa), (int) Math.round(f.sa),
                    (int) Math.round(f.maxSa), f.summon ? null : f.level, f.summon ? null : Realms.stage(f.level), f.summon, statuses));
        }
        // The options, one per move with the targets it can be aimed at
        Map<String, FightOption> grouped = new LinkedHashMap<>();
        for (com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Option o : st.options()) {
            var m = o.move();
            String id = m.kind() == com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.Kind.SKILL ? m.skill()
                    : m.kind() == com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.Kind.ITEM ? m.item() : null;
            String key = m.kind() + ":" + id;
            String name = o.label().contains(" → ") ? o.label().substring(0, o.label().indexOf(" → ")) : o.label();
            FightOption have = grouped.get(key);
            List<Integer> targets = have == null ? new ArrayList<>() : new ArrayList<>(have.targets());
            if (m.target() >= 0 && !targets.contains(m.target())) targets.add(m.target());
            String about = switch (m.kind()) {
                case SKILL -> skillAbout(id);
                case ITEM -> items.describeKey(id);
                // The label carries the chance: "Flee (40%)"
                case FLEE -> o.label().contains("(") ? o.label().substring(o.label().indexOf('(') + 1, o.label().indexOf(')'))
                        + " to get away" : null;
                default -> null;
            };
            if (m.kind() == com.cerouno.mythrift.games.xianxia.battle5.LiveFight.Move.Kind.FLEE) name = "Flee";
            grouped.put(key, new FightOption(m.kind().name(), id, name, o.ap(), targets, about));
        }
        return new FightView(fight.label, fight.elite, fight.deathFight || fight.lethal, battle.round,
                !fight.elite && !fight.deathFight && !fight.lethal, st.ap(), views, new ArrayList<>(grouped.values()),
                st.log() == null ? List.of() : st.log(), battle.frames == null ? List.of() : battle.frames,
                fightSlots(st, grouped.values()), fight.startedDay + "-" + Long.toHexString(fight.seed));
    }

    /**
     * The player's loadout in its fixed order, each skill ready or greyed with why, so the fight screen keeps every
     * skill in the same place (a skill on cooldown is shown greyed, not hidden).
     */
    private List<FightSlot> fightSlots(com.cerouno.mythrift.games.xianxia.battle5.LiveFight.State st, java.util.Collection<FightOption> options) {
        List<FightSlot> out = new ArrayList<>();
        com.cerouno.mythrift.games.xianxia.battle5.Fighter me = st.player();
        if (me == null || !(me.kit instanceof com.cerouno.mythrift.games.xianxia.battle5.MultiKit kit)) return out;
        List<com.cerouno.mythrift.games.xianxia.battle5.Skill> chosen = kit.loadout();
        if (chosen.isEmpty()) {
            chosen = new ArrayList<>();
            for (com.cerouno.mythrift.games.xianxia.battle5.Skill s : kit.skills()) {
                if (chosen.size() >= com.cerouno.mythrift.games.xianxia.battle5.MultiKit.LOADOUT) break;
                if (!"upgrade".equals(s.kind()) && me.knows(s)) chosen.add(s);
            }
        }
        java.util.Set<String> ready = new java.util.HashSet<>();
        for (FightOption o : options) if ("SKILL".equals(o.type()) && o.skill() != null) ready.add(o.skill());
        for (com.cerouno.mythrift.games.xianxia.battle5.Skill s : chosen) {
            String key = kit.artOf(s) + ":" + s.id();
            int ap = me.kit.ap(me, s);
            int cd = me.cd.getOrDefault(s.id(), 0);
            boolean ok = ready.contains(key);
            String why = ok ? null : cd > 0 ? "Cooldown: " + cd + (cd == 1 ? " turn" : " turns")
                    : ap > st.ap() ? "Needs " + ap + " Action Points" : !me.knows(s) ? "Not learned yet" : "Can't be used now";
            out.add(new FightSlot(key, s.name(), ap, ok, ok ? 0 : cd, why, skillAbout(key)));
        }
        return bySlot(out);
    }

    /** The fight slots laid out where the player put them in the loadout: an empty slot there is null here. */
    private List<FightSlot> bySlot(List<FightSlot> packed) {
        CharacterSheet sheet = currentSheet.get();
        if (sheet == null || sheet.loadout == null || !sheet.loadout.contains("")) return packed;
        List<String> keys = loadoutSlots(sheet);
        List<FightSlot> placed = new ArrayList<>(java.util.Collections.nCopies(
                Math.max(keys.size(), com.cerouno.mythrift.games.xianxia.battle5.MultiKit.LOADOUT), (FightSlot) null));
        List<FightSlot> left = new ArrayList<>();
        for (FightSlot s : packed) {
            int at = keys.indexOf(s.skill());
            if (at >= 0) placed.set(at, s);
            else left.add(s);
        }
        // A skill the fight has but the saved loadout doesn't (it changed mid-fight): the first empty slots
        for (FightSlot s : left) {
            int free = placed.indexOf(null);
            if (free < 0) placed.add(s);
            else placed.set(free, s);
        }
        while (!placed.isEmpty() && placed.getLast() == null) placed.removeLast();
        return placed;
    }

    /** A skill's effect line from its art (arts.json), for the fight screen. */
    private String skillAbout(String key) {
        if (key == null) return null;
        if (key.equals("strike")) return "A plain blow: " + Math.round(100 * com.cerouno.mythrift.games.xianxia.battle5.Fight.STRIKE_PCT) + "% of your physical attack, as physical damage; every fighter has it";
        ArtCatalog.ArtDef art = arts.artOfSkill(key);
        if (art == null) return null;
        ArtCatalog.ArtSkill sk = art.skill(key.substring(key.indexOf(':') + 1));
        return sk == null ? null : sk.effect();
    }

    // ---- Helpers ----

    private DtXxScene die(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        return die(world, life, state, sheet, day, "OLD_AGE", PlainText.death(sheet, Cultivation.age(sheet, day)));
    }

    /** The life ends: its merit, the insight it offers, the Dao Heart it passes on, its legacy site, the next options. */
    private DtXxScene die(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String cause, String text) {
        int merit = Reincarnation.merit(sheet);
        // Ascension is a life's victory: the most merit there is (07-death-and-reincarnation.md)
        if ("ASCENDED".equals(cause)) merit = Math.max(merit, Reincarnation.ASCENSION_MERIT);
        life.setStatus("DEAD");
        life.setDiedDay(day);
        life.setCause(cause);
        life.setMerit(merit);
        state.fight = null;
        state.event = null;
        state.realm = null;
        OwnSect own = founded(state, sheet);
        if (own != null) OwnSects.founderDied(own, npcs(state));
        abodeOnDeath(state, sheet, life.getNumber(), day);
        // The sect lives on, and keeps its seat
        if (own != null) {
            state.oldAbodes.remove(own.vein);
            state.veinHolders.put(own.vein, "sect:" + own.id);
        }
        for (Spirits.Spirit s : sheet.spirits) {
            if (sheet.itemCount(s.item) > 0 || sheet.equipped.containsValue(s.item)) state.spiritMemory.put(s.item, Spirits.remembered(s, sheet.bound.contains(s.item)));
        }
        pastBonds(state, life.getNumber());
        Reincarnation.onDeath(sheet, state, life.getNumber(), Cultivation.stats(sheet, day).daoHeart());
        state.pendingOptions = Reincarnation.options(origins, rng(world, state), merit);
        return scene(life, day, "DEATH", Map.of("cause", cause, "merit", merit), text);
    }

    /** The user's world, refused if it was made before the engine switch (it can only be deleted). */
    private DtXxWorld owned(Long userId, Long worldId) {
        DtXxWorld world = ownedAny(userId, worldId);
        if (outdated(world)) {
            throw new BusinessException(HttpStatus.GONE, "This world was made before the new combat system (world version "
                    + (world.getContentVer() == null ? "unknown" : world.getContentVer()) + ", now " + CONTENT_VER
                    + ") and can't be played any more. Delete it and start a new world.");
        }
        return world;
    }

    private DtXxWorld ownedAny(Long userId, Long worldId) {
        if (worldId == null) throw bad("Which world?");
        return worldRepository.findByIdAndUserId(worldId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "World not found."));
    }

    /** A world made before the engine switch (its format's major version is below {@link #PLAYABLE_MAJOR}). */
    static boolean outdated(DtXxWorld world) {
        String ver = world.getContentVer();
        if (ver == null || ver.isBlank()) return true;
        try {
            return Integer.parseInt(ver.split("\\.")[0].trim()) < PLAYABLE_MAJOR;
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private static String root(String root) {
        if ("QI".equals(root)) return Realms.QI;
        if ("BODY".equals(root)) return Realms.BODY;
        throw bad("Root must be QI or BODY.");
    }

    private Rng rng(DtXxWorld world, WorldState state) {
        return new Rng(world.getSeed() * 1_000_003L + state.rolls++);
    }

    private DtXxScene scene(DtXxLife life, int day, String kind, Object result, String text) {
        DtXxScene scene = new DtXxScene();
        scene.setLife(life);
        scene.setDay(day);
        scene.setKind(kind);
        scene.setResultJson(write(result));
        scene.setText(text);
        scene.setNarrated(false);
        scene.setCreatedBy(life.getWorld().getUser());
        return sceneRepository.save(scene);
    }

    private SceneView sceneView(DtXxScene scene) {
        return sceneView(scene, null, null);
    }

    private SceneView sceneView(DtXxScene scene, List<String> fightLog, List<int[][]> fightFrames) {
        boolean narrated = scene.getNarration() != null;
        return new SceneView(scene.getId(), scene.getDay(), PlainText.date(scene.getDay()), scene.getKind(),
                narrated ? scene.getNarration() : scene.getText(), narratable(scene), narrated, scene.getText(), fightLog, fightFrames);
    }

    /** A scene for an action's result: a finished fight carries its log, so the UI can play the last exchange. */
    private SceneView sceneWithLog(DtXxScene scene) {
        if (!"FIGHT".equals(scene.getKind()) || scene.getResultJson() == null) return sceneView(scene);
        try {
            var log = json.readTree(scene.getResultJson()).get("log");
            if (log == null || !log.isArray()) return sceneView(scene);
            List<String> lines = new ArrayList<>();
            log.forEach(n -> lines.add(n.asString()));
            List<int[][]> frames = new ArrayList<>();
            var fr = json.readTree(scene.getResultJson()).get("frames");
            if (fr != null && fr.isArray() && fr.size() == lines.size()) {
                fr.forEach(frame -> {
                    int[][] one = new int[frame.size()][];
                    for (int i = 0; i < frame.size(); i++) {
                        one[i] = new int[frame.get(i).size()];
                        for (int j = 0; j < one[i].length; j++) one[i][j] = frame.get(i).get(j).asInt();
                    }
                    frames.add(one);
                });
            }
            return sceneView(scene, lines, frames.isEmpty() ? null : frames);
        } catch (RuntimeException e) {
            return sceneView(scene);
        }
    }

    private static boolean narratable(DtXxScene scene) {
        return Narrator.narratable(scene.getKind(), scene.getResultJson() != null && scene.getResultJson().contains("\"elite\":true"));
    }

    // ---- The narrator (13-events-and-narrator.md) ----

    @Override
    public SceneView narrate(Long userId, NarrateRequest request) {
        if (request == null || request.sceneId() == null) throw bad("Which scene?");
        DtXxWorld world = owned(userId, request.worldId());
        DtXxScene scene = sceneRepository.findById(request.sceneId())
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Scene not found."));
        Long lifeId = scene.getLife().getId();
        DtXxLife life = lifeRepository.findById(lifeId).orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "Scene not found."));
        if (!life.getWorld().getId().equals(world.getId())) throw new BusinessException(HttpStatus.NOT_FOUND, "Scene not found.");
        if (scene.getNarration() != null) return sceneView(scene);
        if (!narratable(scene)) throw bad("The narrator doesn't write that kind of scene.");

        CharacterSheet sheet = sheet(life);
        WorldState state = state(world);
        CharacterSheet sheetNow = lifeRepository.findFirstByWorldIdOrderByNumberDesc(world.getId())
                .filter(l -> "ALIVE".equals(l.getStatus())).map(this::sheet).orElse(null);
        List<DtXxScene> before = sceneRepository.findTop4ByLifeIdAndIdLessThanOrderByIdDesc(lifeId, scene.getId());
        String setup = null;
        List<Npc> people = new ArrayList<>();
        Map<String, Object> result = readMap(scene.getResultJson());
        if ("CHOICE".equals(scene.getKind())) {
            // The event's own scene is the setup; its NPCs are the people in it.
            for (DtXxScene s : before) {
                if (!"EVENT".equals(s.getKind())) continue;
                Map<String, Object> ev = readMap(s.getResultJson());
                if (!String.valueOf(ev.get("event")).equals(String.valueOf(result.get("event")))) continue;
                setup = s.getText();
                if (ev.get("roles") instanceof Map<?, ?> roles) {
                    for (Object id : roles.values()) {
                        Npc npc = id instanceof Number n ? Events.npc(state, n.intValue()) : null;
                        if (npc != null) people.add(npc);
                    }
                }
                break;
            }
        }
        if (people.isEmpty() && result.get("roles") instanceof Map<?, ?> roles) {
            for (Object id : roles.values()) {
                Npc npc = id instanceof Number n ? Events.npc(state, n.intValue()) : null;
                if (npc != null) people.add(npc);
            }
        }
        final String setupText = setup;
        List<String> recent = before.stream().filter(s -> setupText == null || !s.getText().equals(setupText)).limit(2)
                .map(s -> s.getNarration() != null ? s.getNarration() : s.getText()).toList().reversed();
        RegionCatalog.Region region = regions().has(sheet.region) ? regions().region(sheet.region) : null;
        String prompt = Narrator.prompt(sheet, scene.getDay(), region == null ? null : region.name(), region == null ? null : region.line(),
                people, recent, scene.getKind(), setup, scene.getText(), Boolean.TRUE.equals(result.get("startsFight")),
                result.get("after") == null ? null : String.valueOf(result.get("after")));

        usageTracker.start();
        String text = null;
        try {
            text = ai.write(Narrator.ROLE, Narrator.SYSTEM, prompt);
        } catch (RuntimeException e) {
            log.warn("Narrator failed for scene {}: {}", scene.getId(), e.getMessage());
        } finally {
            saveUsage(world, scene, usageTracker.takeCalls());
        }
        if (text == null || text.isBlank()) return sceneView(scene);
        scene.setNarration(text.trim());
        scene.setNarrated(true);
        sceneRepository.save(scene);
        return sceneView(scene);
    }

    private void saveUsage(DtXxWorld world, DtXxScene scene, List<AiUsageTracker.Call> calls) {
        for (AiUsageTracker.Call call : calls) {
            DtXxAiUsage row = new DtXxAiUsage();
            row.setWorld(world);
            row.setScene(scene);
            row.setRole(call.role());
            row.setModel(call.model());
            row.setInputTokens(call.input());
            row.setOutputTokens(call.output());
            row.setCacheReadTokens(call.cacheRead());
            row.setCacheWriteTokens(call.cacheWrite());
            row.setCostMicroUsd(call.costMicroUsd());
            row.setDurationMs(call.durationMs());
            row.setCreatedBy(world.getUser());
            usageRepository.save(row);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UsageView usage(Long userId, Long worldId) {
        DtXxWorld world = owned(userId, worldId);
        List<DtXxAiUsage> rows = usageRepository.findAllByWorldId(worldId);
        long in = rows.stream().mapToLong(r -> r.getInputTokens() + r.getCacheReadTokens() + r.getCacheWriteTokens()).sum();
        long out = rows.stream().mapToLong(DtXxAiUsage::getOutputTokens).sum();
        double cost = rows.stream().mapToLong(DtXxAiUsage::getCostMicroUsd).sum() / 1_000_000.0;
        int scenes = (int) sceneRepository.findAllByLifeWorldId(worldId).stream().filter(s -> s.getNarration() != null).count();
        double years = world.getDay() / (double) Cultivation.DAYS_PER_YEAR;
        return new UsageView(rows.size(), scenes, in, out, cost, scenes == 0 ? 0 : cost / scenes, years, years <= 0 ? 0 : cost / years);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readMap(String jsonText) {
        try {
            Object value = json.readValue(jsonText, Object.class);
            return value instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        } catch (RuntimeException e) {
            return Map.of();
        }
    }

    private WorldView view(DtXxWorld world, DtXxLife life) {
        WorldState state = state(world);
        boolean alive = life != null && "ALIVE".equals(life.getStatus());
        CharacterSheet sheet = alive ? sheet(life) : null;
        CharacterView character = alive ? characterView(sheet, world.getDay()) : null;
        List<SceneView> recent = life == null ? List.of() : sceneRepository
                .findAllByLifeIdOrderByIdDesc(life.getId(), PageRequest.of(0, RECENT_SCENES)).map(this::sceneView).getContent();
        return new WorldView(world.getId(), world.getName(), world.getDay(), PlainText.date(world.getDay()), status(world, life),
                life == null ? 0 : life.getNumber(), alive ? List.of() : state.pendingOptions, character, recent,
                alive ? regionView(sheet.region, sheet) : null, alive && state.fight != null ? fightView(state.fight) : null,
                alive && state.event != null ? eventView(state.event, sheet, state, world.getDay()) : null,
                !alive && life != null ? pastLifeView(life, state) : null,
                alive ? secretRealmView(state, sheet, world.getDay()) : null, alive ? null : startingKit(state),
                alive ? abodeView(sheet, world.getDay()) : null,
                alive ? ownSectView(state, sheet, world.getDay()) : null,
                alive ? foundingView(state, sheet, life.getNumber()) : null,
                alive ? auctionView(state) : null, alive ? spiritViews(sheet) : List.of(), alive ? lordViews(state, sheet) : List.of());
    }

    private PastLifeView pastLifeView(DtXxLife life, WorldState state) {
        CharacterSheet sheet = sheet(life);
        int died = life.getDiedDay() == null ? sheet.bornDay : life.getDiedDay();
        java.util.function.Function<WorldState.Insight, InsightView> view = i -> i == null ? null
                : new InsightView(i.branch(), arts.find(i.branch()) == null ? PlainText.label(i.branch()) : arts.find(i.branch()).name(), i.level());
        return new PastLifeView(life.getNumber(), sheet.name, life.getCause(), Cultivation.age(sheet, died), Realms.display(sheet.qi(), sheet.body()),
                life.getMerit(), state.insightOffer.stream().map(view).toList(), view.apply(state.insight), state.daoHeartCarry);
    }

    private static String status(DtXxWorld world, DtXxLife life) {
        return life != null && "ALIVE".equals(life.getStatus()) ? "ALIVE" : "CHOOSING";
    }

    private CharacterView characterView(CharacterSheet sheet, int day) {
        Stats stats = Cultivation.stats(sheet, day);
        Map<Attribute, Integer> statMap = new EnumMap<>(Attribute.class);
        for (Attribute stat : Attribute.values()) statMap.put(stat, stats.get(stat));
        Map<String, Integer> branches = new LinkedHashMap<>();
        sheet.levels.forEach((id, level) -> {
            if (!id.equals(Realms.QI) && !id.equals(Realms.BODY) && level > 0) branches.put(id, level);
        });
        return new CharacterView(sheet.name, origins.origin(sheet.origin).name(), Cultivation.age(sheet, day),
                Cultivation.lifespanYears(sheet), sheet.spiritRoots.stream().map(Enum::name).toList(),
                sheet.rootGrade().label(), sheet.constitution.name(), sheet.perk, Realms.display(sheet.qi(), sheet.body()),
                rootView(sheet, Realms.QI, stats, day), rootView(sheet, Realms.BODY, stats, day), statMap, sheet.focus, branches,
                sheet.manuals, sheet.injuredOn(day) ? sheet.injury.label() : null, sheet.injuredOn(day) ? sheet.injuryUntil : null,
                sheet.impurities, sheet.stones, sheet.items, sheet.region, sheet.sect, sheet.karma,
                sheet.items.entrySet().stream().map(e -> itemView(e.getKey(), e.getValue())).toList(),
                sheet.equipped.entrySet().stream().collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,
                        e -> itemView(e.getValue(), 1), (a, b) -> a, LinkedHashMap::new)),
                sectView(sheet, day), resistances(sheet), baseStats(sheet, day), manualSources(sheet),
                branchInfo(sheet), true, Cultivation.unplaced(sheet), Cultivation.heldBack(sheet), craftViews(sheet, day),
                atGate(sheet), Cultivation.whyNotAscend(sheet, day, atGate(sheet)), skillbook(sheet), partyView(sheet, day), sheet.stacksCarried(), sheet.carryLimit(), Cultivation.usesStones(sheet),
                jobViews(sheet), fightNumbers(sheet, day), expeditionView(sheet));
    }

    private ExpeditionView expeditionView(CharacterSheet sheet) {
        Expeditions.Expedition e = sheet.expedition;
        if (e == null) return null;
        return new ExpeditionView(e.focus.name(), e.focus.label, e.depth, Expeditions.danger(e.depth), Expeditions.daysHome(e.depth),
                e.returning(), e.homeLeft, e.haul.entrySet().stream().map(x -> itemView(x.getKey(), x.getValue())).toList());
    }

    /** The fight numbers the Character tab shows (v0.5): attributes and the gear worn, injury included. */
    private FightNumbers fightNumbers(CharacterSheet sheet, int day) {
        com.cerouno.mythrift.games.xianxia.battle5.Profile p = items.profile(sheet, sheet.injuredOn(day));
        return new FightNumbers((int) Math.round(p.maxHp()), (int) Math.round(p.maxPa()), (int) Math.round(p.maxSa()),
                (int) Math.round(p.physAtk()), (int) Math.round(p.spellAtk()), p.pierce(), p.crit(), p.critDmg(), p.agiShare(),
                p.compShare(), p.initiative());
    }

    /** Both jobs, with their XP toward the next level. */
    private static List<JobView> jobViews(CharacterSheet sheet) {
        return Jobs.ALL.stream().map(j -> {
            int lv = Jobs.level(sheet, j);
            return new JobView(j, Jobs.label(j), lv, Jobs.xp(sheet, j), Jobs.xpAt(lv), Jobs.nextAt(lv), Jobs.maxTier(lv));
        }).toList();
    }

    /** The recipes the character's jobs reach (and the next tier), with what each needs and the chances now. */
    private List<CraftView> craftViews(CharacterSheet sheet, int day) {
        return crafting.options(sheet, day).stream().map(o -> new CraftView(o.recipe().id(), o.name(), o.recipe().art(),
                com.cerouno.mythrift.games.xianxia.world.item.Crafting.job(o.recipe()),
                o.recipe().tier(), o.batch(), o.days(), o.stones(),
                o.recipe().materials().entrySet().stream().map(m -> new MaterialNeed(m.getKey(),
                        items.catalog().item(m.getKey()).name(), m.getValue(), o.have().getOrDefault(m.getKey(), 0))).toList(),
                o.chances(), o.whyNot(),
                items.bonusPool(items.catalog().item(o.recipe().item())).stream()
                        .map(b -> new BonusChoice(b, items.bonuses(o.recipe().item() + "@HIGH~" + b).getFirst().text())).toList())).toList();
    }

    /** Each branch with a manual or levels: its root, its cap now, and why it can't be raised, in words. */
    // ---- Auctions (09-items-and-equipment.md, Where items come from) ----

    /** The cities with an auction house, and how often its lots change. */
    static final Map<String, String> AUCTION_HOUSES = Map.of("cloudrest_city", "Myriad Treasure Auction", "sunken_palace_lake", "Lake Town Auction");
    static final int AUCTION_DAYS = 90;

    /**
     * An auction house's lots this season: rare goods the shops don't carry, chosen by the city and the season: the
     * breakthrough items of the next tier, recipe scrolls and secret realm tokens, and Peak gear of the next tier.
     */
    private List<ShopCatalog.Shop> auctionHouses(int day) {
        List<ShopCatalog.Shop> out = new ArrayList<>();
        for (var e : AUCTION_HOUSES.entrySet()) {
            if (!baseRegions.has(e.getKey())) continue;
            int tier = baseRegions.region(e.getKey()).tier();
            Rng rng = new Rng(e.getKey().hashCode() * 131L + day / AUCTION_DAYS);
            List<String> rare = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            List<String> gear = new ArrayList<>();
            List<String> books = new ArrayList<>();
            for (ItemCatalog.ItemDef d : items.catalog().items()) {
                int t = d.tierOrOne();
                if (d.kind() == ItemCatalog.Kind.BREAKTHROUGH && t <= tier + 1) rare.add(d.id());
                if (d.kind() == ItemCatalog.Kind.KEY && d.price() != null && t <= tier + 2) keys.add(d.id());
                if ((d.kind() == ItemCatalog.Kind.WEAPON || d.kind() == ItemCatalog.Kind.ARMOUR) && t == tier + 1) gear.add(d.id());
                // Job books the shops don't carry: one or two tiers up
                if (d.kind() == ItemCatalog.Kind.BOOK && t > tier && t <= tier + 2) books.add(d.id());
            }
            List<ShopCatalog.Line> lines = new ArrayList<>();
            List<String> picks = new ArrayList<>();
            for (int i = 0; i < 2 && !rare.isEmpty(); i++) picks.add(rare.remove(rng.nextInt(rare.size())));
            if (!picks.isEmpty()) lines.add(new ShopCatalog.Line(picks, null, null, List.of(ItemCatalog.Grade.HIGH, ItemCatalog.Grade.PEAK)));
            List<String> keyPicks = new ArrayList<>();
            for (int i = 0; i < 2 && !keys.isEmpty(); i++) keyPicks.add(keys.remove(rng.nextInt(keys.size())));
            if (!keyPicks.isEmpty()) lines.add(new ShopCatalog.Line(keyPicks, null, null, List.of(ItemCatalog.Grade.LOW)));
            List<String> gearPicks = new ArrayList<>();
            for (int i = 0; i < 2 && !gear.isEmpty(); i++) gearPicks.add(gear.remove(rng.nextInt(gear.size())));
            if (!gearPicks.isEmpty()) lines.add(new ShopCatalog.Line(gearPicks, null, null, List.of(ItemCatalog.Grade.PEAK)));
            if (!books.isEmpty()) lines.add(new ShopCatalog.Line(List.of(books.get(rng.nextInt(books.size()))), null, null, List.of(ItemCatalog.Grade.LOW)));
            out.add(new ShopCatalog.Shop("auction_" + e.getKey(), e.getValue() + " (this season)", e.getKey(), lines, 1));
        }
        return out;
    }

    // ---- Live bidding and consigning (29-abodes-founding-and-lords.md, section 4) ----

    static final String AUCTION_PREFIX = "auction_";

    private static String soldKey(String shop, String lot, int day) {
        return Auctions.season(day) + "|" + shop + "|" + lot;
    }

    private static boolean lotSold(WorldState state, String shop, String lot, int day) {
        return state != null && state.auctionSold.contains(soldKey(shop, lot, day));
    }

    /** The items this life holds or wears (a spirit only counts while its treasure is still with you). */
    private static java.util.Set<String> owned(CharacterSheet sheet) {
        java.util.Set<String> out = new java.util.HashSet<>(sheet.equipped.values());
        for (Spirits.Spirit s : sheet.spirits) if (sheet.itemCount(s.item) > 0) out.add(s.item);
        return out;
    }

    /**
     * 2–4 named cultivators of the lot's tier bid against you: one of your rivals if one is alive, the region's other
     * cultivators, and new faces. Each gets a hidden budget by its traits.
     */
    private List<Auctions.Rival> auctionRivals(WorldState state, CharacterSheet sheet, DtXxLife life, int day, int tier, long price, Rng rng) {
        int want = 2 + rng.nextInt(3);
        List<Npc> picked = new ArrayList<>();
        List<Npc> mine = rivals(state, life);
        if (!mine.isEmpty()) picked.add(rng.pick(mine));
        java.util.Set<Integer> skip = new java.util.HashSet<>();
        sheet.companions.forEach(c -> skip.add(c.npcId));
        List<Npc> local = new ArrayList<>();
        for (Npc n : state.npcs) {
            if (n.alive && sheet.region.equals(n.region) && n.level > 0 && !skip.contains(n.id) && !picked.contains(n)
                    && !"mortal".equals(n.kind)) local.add(n);
        }
        while (picked.size() < want && !local.isEmpty()) picked.add(local.remove(rng.nextInt(local.size())));
        while (picked.size() < want) {
            Npc n = Events.npcFor(new EventDef.Role(null, null, "cultivator", null, null, null), state, sheet.region, day,
                    life.getNumber(), this.names, rng);
            n.level = Math.max(1, Math.min(Realms.MAX_LEVEL, 10 * tier - 7 + rng.nextInt(5)));
            picked.add(n);
        }
        List<Auctions.Rival> out = new ArrayList<>();
        for (Npc n : picked) {
            Auctions.Rival r = new Auctions.Rival();
            r.npcId = n.id;
            r.name = n.name;
            r.traits = new ArrayList<>(n.traits);
            r.rival = n.facts.contains("rival");
            r.budget = Auctions.budget(price, r.traits, rng);
            out.add(r);
            n.facts.add("met");
        }
        return out;
    }

    /** {@code BID}: open a lot (shop + item), then RAISE, RAISE_HARD or PASS until it's won, lost or unsold. */
    private int bid(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, ActionRequest request,
                    List<DtXxScene> scenes) {
        String choice = request.choice() == null ? "OPEN" : request.choice().toUpperCase(java.util.Locale.ROOT);
        Auctions.Open a = state.auction;
        Rng rng = rng(world, state);
        if (a == null) {
            if (!"OPEN".equals(choice)) throw bad("No lot is being bid on. Pick one at an auction house.");
            ShopCatalog.Shop shop = shopHere(sheet, request.shop());
            if (!shop.id().startsWith(AUCTION_PREFIX)) throw bad("Bidding is only at an auction house.");
            if (!Auctions.bidding(day)) {
                throw bad("The bidding days are the first " + Auctions.BID_DAYS + " of each season. The lots left sell at their price now.");
            }
            ShopCatalog.Offer offer = shops().stock(shop.id()).stream().filter(o -> o.key().equals(request.item())).findFirst()
                    .orElseThrow(() -> bad(shop.name() + " has no such lot."));
            if (lotSold(state, shop.id(), offer.key(), day)) throw bad("That lot is gone this season.");
            long price = items.price(offer.item(), offer.grade(), 1);
            int tier = offer.item().tierOrOne();
            a = Auctions.open(shop.id(), sheet.region, offer.key(), PlainText.itemName(offer.key()), tier, price,
                    auctionRivals(state, sheet, life, day, tier, price, rng));
            state.auction = a;
            List<String> who = a.rivals.stream().map(r -> r.name + (r.traits.isEmpty() ? "" : " (" + String.join(", ", r.traits) + ")")
                    + (r.rival ? ", your rival" : "")).toList();
            scenes.add(scene(life, day, "AUCTION", Map.of("lot", a.lot, "bid", a.bid), shop.name() + ". " + a.log.getFirst()
                    + " Bidding against you: " + String.join("; ", who) + "."));
            return day;
        }
        int before = a.log.size();
        Auctions.Result r;
        switch (choice) {
            case "RAISE", "RAISE_HARD" -> {
                boolean hard = "RAISE_HARD".equals(choice);
                long next = a.bid + (hard ? a.hardStep() : a.step());
                if (sheet.stones < next) throw bad("That bid is " + next + " spirit stones; you have " + sheet.stones + ".");
                r = Auctions.raise(a, hard, rng);
            }
            case "PASS" -> r = Auctions.pass(a, rng);
            default -> throw bad("Raise, raise hard or pass.");
        }
        String text = String.join(" ", a.log.subList(before, a.log.size()));
        if (r == Auctions.Result.ONGOING) {
            scenes.add(scene(life, day, "AUCTION", Map.of("bid", a.bid, "leader", a.leaderName()), text));
            return day;
        }
        state.auction = null;
        if (r == Auctions.Result.UNSOLD) {
            scenes.add(scene(life, day, "AUCTION", Map.of("unsold", a.lot), text + " It stays on the list at its price after the bidding days."));
            return day;
        }
        state.auctionSold.add(soldKey(a.shop, a.lot, day));
        if (r == Auctions.Result.LOST) {
            scenes.add(scene(life, day, "AUCTION", Map.of("lost", a.lot, "price", a.bid), text));
            return day;
        }
        sheet.stones -= a.bid;
        sheet.addItem(a.lot, 1);
        for (Auctions.Rival rv : Auctions.outbid(a)) {
            Npc n = Events.npc(state, rv.npcId);
            if (n != null) n.mood -= rv.rival ? Auctions.RIVAL_GRUDGE : Auctions.GRUDGE;
        }
        StringBuilder won = new StringBuilder(text).append(" It's yours for ").append(a.bid).append(" spirit stones.");
        ItemCatalog.ItemDef def = items.catalog().find(a.lot);
        boolean gear = def != null && (def.kind() == ItemCatalog.Kind.WEAPON || def.kind() == ItemCatalog.Kind.ARMOUR);
        if (gear && a.tier >= Spirits.LOT_MIN_TIER && rng.chance(Spirits.LOT_CHANCE) && Spirits.of(sheet.spirits, a.lot) == null) {
            Spirits.Spirit s = Spirits.create(a.lot, rng);
            sheet.spirits.add(s);
            won.append(" When you take it, something in it stirs, and goes still: a dormant spirit, ").append(s.name).append(".");
        }
        scenes.add(scene(life, day, "AUCTION", Map.of("won", a.lot, "price", a.bid), won.toString()));
        Auctions.Rival robber = Auctions.robber(a, Items.tierD(a.tier), rng);
        Npc n = robber == null ? null : Events.npc(state, robber.npcId);
        if (n != null) {
            String art = artFor(n, null, rng);
            OpenFight fight = Encounters.openDuel(sheet, sheet.region, n.name + ", who lost the lot",
                    Encounters.npcSpec(n.name, art, n.level), n.level, fightSeed(world, state), day);
            fight.robberId = n.id;
            fight.robberLot = a.lot;
            scenes.add(scene(life, day, "AUCTION", Map.of("robber", n.id), "Outside the pavilion, " + n.name
                    + " is waiting in the lane. \"That was mine.\""));
            day = startFight(world, life, state, sheet, day, fight, scenes);
        }
        return day;
    }

    /** After the robbery fight: lose it and the lot goes with them. */
    private void robberAfter(DtXxLife life, WorldState state, CharacterSheet sheet, OpenFight fight, boolean won, int day, List<DtXxScene> scenes) {
        Npc n = Events.npc(state, fight.robberId);
        if (n != null) n.facts.add(won ? "beaten_by_you" : "beat_you");
        String name = n == null ? "The robber" : n.name;
        if (won) {
            scenes.add(scene(life, day, "AUCTION", Map.of("robbed", false), name + " runs. The lot is still yours."));
            return;
        }
        boolean took = false;
        if (sheet.itemCount(fight.robberLot) > 0) {
            sheet.addItem(fight.robberLot, -1);
            took = true;
        } else if (sheet.equipped.containsValue(fight.robberLot)) {
            sheet.equipped.values().removeIf(k -> k.equals(fight.robberLot));
            took = true;
        }
        if (took && sheet.itemCount(fight.robberLot) == 0 && !sheet.equipped.containsValue(fight.robberLot)) {
            sheet.spirits.removeIf(s -> s.item.equals(fight.robberLot));
        }
        scenes.add(scene(life, day, "AUCTION", Map.of("robbed", took), took
                ? name + " takes " + PlainText.itemName(fight.robberLot) + " and is gone into the crowd."
                : name + " finds nothing worth taking and spits at your feet."));
    }

    /** {@code CONSIGN}: leave an item with the auction house for the next season's bidding, for 10% of its price now. */
    private DtXxScene consign(DtXxLife life, CharacterSheet sheet, int day, ActionRequest request) {
        ShopCatalog.Shop shop = shopHere(sheet, request.shop());
        if (!shop.id().startsWith(AUCTION_PREFIX)) throw bad("Only an auction house takes consignments.");
        String key = request.item();
        if (key == null || sheet.itemCount(key) < 1) throw bad("You don't have that (take it off first if you're wearing it).");
        if (sheet.bound.contains(key)) throw bad("It's soul-bound to you. Unbind it first.");
        ItemCatalog.ItemDef def = items.catalog().find(key);
        if (def == null || def.kind() == ItemCatalog.Kind.MANUAL || def.kind() == ItemCatalog.Kind.KEY) throw bad("The house won't take that.");
        long price = items.price(def, ItemCatalog.gradeOf(key), 1);
        long fee = Auctions.fee(price);
        if (sheet.stones < fee) throw bad("The fee is " + fee + " spirit stones; you have " + sheet.stones + ".");
        sheet.stones -= fee;
        sheet.addItem(key, -1);
        if (sheet.itemCount(key) == 0) sheet.spirits.removeIf(s -> s.item.equals(key));
        Auctions.Consigned c = new Auctions.Consigned();
        c.item = key;
        c.shop = shop.id();
        c.region = sheet.region;
        c.season = Auctions.season(day);
        c.price = price;
        sheet.consigned.add(c);
        return scene(life, day, "AUCTION", Map.of("consigned", key, "fee", fee), "You leave " + PlainText.itemName(key) + " with "
                + shop.name() + " for " + fee + " spirit stones. It goes up in next season's bidding; the stones reach you after it.");
    }

    /** Consigned items whose season has come and gone: the stones they fetched. */
    private List<String> consignments(DtXxWorld world, WorldState state, CharacterSheet sheet, int day) {
        List<String> lines = new ArrayList<>();
        if (sheet.consigned.stream().noneMatch(c -> Auctions.sold(c, day))) return lines;
        Rng rng = rng(world, state);
        for (java.util.Iterator<Auctions.Consigned> it = sheet.consigned.iterator(); it.hasNext(); ) {
            Auctions.Consigned c = it.next();
            if (!Auctions.sold(c, day)) continue;
            long sale = Auctions.sale(c, rng);
            sheet.stones += sale;
            it.remove();
            String house = AUCTION_HOUSES.getOrDefault(c.region, "The auction house");
            lines.add("Word from the " + house + ": " + PlainText.itemName(c.item) + " sold for " + sale + " spirit stones.");
        }
        return lines;
    }

    private AuctionView auctionView(WorldState state) {
        Auctions.Open a = state.auction;
        if (a == null) return null;
        List<AuctionRivalView> rivals = a.rivals.stream().map(r -> new AuctionRivalView(r.name, r.traits, r.out, r.rival,
                r.npcId == a.leader)).toList();
        return new AuctionView(a.shop, a.lot, a.name, a.price, a.bid, a.bid + a.step(), a.bid + a.hardStep(), a.leaderName(),
                a.leader == Auctions.YOU, a.round, rivals, a.log);
    }

    private List<SpiritView> spiritViews(CharacterSheet sheet) {
        List<SpiritView> out = new ArrayList<>();
        java.util.Set<String> owned = owned(sheet);
        for (Spirits.Spirit s : sheet.spirits) {
            if (!owned.contains(s.item)) continue;
            ItemCatalog.ItemDef def = items.catalog().find(s.item);
            boolean weapon = def != null && def.kind() == ItemCatalog.Kind.WEAPON;
            boolean bound = sheet.bound.contains(s.item);
            out.add(new SpiritView(s.item, PlainText.itemName(s.item), s.name, s.temper, s.stage.name(), s.wins, Spirits.toNext(s, bound),
                    s.stage == Spirits.Stage.AWARE && s.wins >= Spirits.KINDRED && !s.throughBreakthrough, Spirits.gives(s, weapon),
                    s.stage == Spirits.Stage.DORMANT ? "" : Spirits.voice(s), sheet.equipped.containsValue(s.item)));
        }
        return out;
    }

    // ---- Commissions (10-crafting.md, Selling and commissions) ----

    static final int COMMISSIONS_PER_TOWN = 3;
    static final int COMMISSION_DAYS = 60;
    static final String[] PATRONS = {"a clan steward", "the guild's buyer", "a sect deacon", "a travelling merchant", "an old physician",
            "a caravan master", "a young master with too much money"};

    /** A town's orders now: kept until they run out, then new ones from the recipes of its tier. */
    private List<WorldState.Commission> commissionsIn(WorldState state, RegionCatalog.Region region, int day) {
        if (shops().inRegion(region.id()).isEmpty()) return List.of();
        state.commissions.removeIf(c -> c.region.equals(region.id()) && day >= c.until);
        List<WorldState.Commission> here = new ArrayList<>(state.commissions.stream().filter(c -> c.region.equals(region.id())).toList());
        String period = "commissions:" + region.id() + ":" + day / COMMISSION_DAYS;
        if (!here.isEmpty() || Boolean.TRUE.equals(state.flags.get(period))) return here;
        state.flags.put(period, true);
        // Deterministic for the town and the period, so looking doesn't change them
        Rng rng = new Rng(region.id().hashCode() * 31L + day / COMMISSION_DAYS);
        List<com.cerouno.mythrift.games.xianxia.world.item.Crafting.Recipe> pool = new ArrayList<>(crafting.recipes().stream()
                .filter(r -> r.tier() <= Math.max(1, region.tier()) && !r.rare()).toList());
        for (int i = 0; i < COMMISSIONS_PER_TOWN && !pool.isEmpty(); i++) {
            var r = pool.remove(rng.nextInt(pool.size()));
            ItemCatalog.ItemDef def = items.catalog().item(r.item());
            String grade = rng.nextInt(100) < 65 ? "MID" : "HIGH";
            WorldState.Commission c = new WorldState.Commission();
            c.id = "c" + state.nextCommission++;
            c.region = region.id();
            c.item = def.id() + "@" + grade;
            c.count = crafting.batch(def);
            c.stones = Math.max(2, Math.round(items.price(def, ItemCatalog.Grade.valueOf(grade), 1) * c.count * 1.3));
            c.until = (day / COMMISSION_DAYS + 1) * COMMISSION_DAYS;
            c.from = PATRONS[rng.nextInt(PATRONS.length)];
            state.commissions.add(c);
            here.add(c);
        }
        return here;
    }

    /** How many of an item you carry at a grade or better (a rolled bonus doesn't matter). */
    private int carriedAtLeast(CharacterSheet sheet, String key) {
        String id = key.substring(0, key.indexOf('@'));
        ItemCatalog.Grade want = ItemCatalog.gradeOf(key);
        int n = 0;
        for (var e : sheet.items.entrySet()) {
            if (e.getValue() <= 0 || sheet.bound.contains(e.getKey())) continue;
            int at = e.getKey().indexOf('@');
            if (at < 0 || !e.getKey().substring(0, at).equals(id)) continue;
            if (ItemCatalog.gradeOf(e.getKey()).ordinal() >= want.ordinal()) n += e.getValue();
        }
        return n;
    }

    private List<CommissionView> commissionViews(RegionCatalog.Region region, CharacterSheet sheet) {
        WorldState state = currentState.get();
        if (state == null) return List.of();
        int day = currentDay.get() == null ? 0 : currentDay.get();
        return commissionsIn(state, region, day).stream().map(c -> new CommissionView(c.id, c.from, c.item, PlainText.itemName(c.item), c.count,
                c.stones, c.until, carriedAtLeast(sheet, c.item))).toList();
    }

    /** FULFIL_COMMISSION: hands over the goods (the lowest grades that qualify first) for the stones. */
    private DtXxScene fulfil(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id) {
        if (regions().has(sheet.region)) commissionsIn(state, regions().region(sheet.region), day);
        WorldState.Commission c = state.commissions.stream().filter(x -> x.id.equals(id) && x.region.equals(sheet.region) && day < x.until)
                .findFirst().orElseThrow(() -> bad("No such order here."));
        if (carriedAtLeast(sheet, c.item) < c.count) throw bad("The order is for " + c.count + " " + PlainText.itemName(c.item) + " or better.");
        String itemId = c.item.substring(0, c.item.indexOf('@'));
        int left = c.count;
        for (ItemCatalog.Grade g : ItemCatalog.Grade.values()) {
            if (g.ordinal() < ItemCatalog.gradeOf(c.item).ordinal()) continue;
            for (String key : List.copyOf(sheet.items.keySet())) {
                if (left <= 0) break;
                if (sheet.bound.contains(key) || !key.startsWith(itemId + "@" + g.name())) continue;
                int take = Math.min(left, sheet.itemCount(key));
                sheet.addItem(key, -take);
                left -= take;
            }
        }
        sheet.stones += c.stones;
        state.commissions.remove(c);
        return scene(life, day, "ITEM", Map.of("commission", c.id, "stones", c.stones), "You deliver " + c.count + " " + PlainText.itemName(c.item)
                + " to " + c.from + ", who counts out " + c.stones + " spirit stones without haggling.");
    }

    /** Whether the character stands at a gate to the heavens: Heaven's Rift, or a continent's own gate. */
    private boolean atGate(CharacterSheet sheet) {
        if (Cultivation.ASCENSION_REGION.equals(sheet.region)) return true;
        return regions().has(sheet.region) && Frontier.GATE.equals(regions().region(sheet.region).controller());
    }

    // ---- Sect wars (11-sects-and-factions.md) ----

    static final double WAR_CHANCE = 0.15;
    static final List<String> RIGHTEOUS = List.of("green_reed_sect", "jade_spring_sect", "azure_cloud_sect", "thousand_sword_sect",
            "oasis_furnace_hall", "hundred_beast_valley");

    /** Once a year: a war may break out (the Blood River Sect against a righteous sect), and wars at their end are decided. */
    private List<String> warTick(DtXxWorld world, WorldState state, CharacterSheet sheet, int day) {
        List<String> news = new ArrayList<>();
        int year = day / Cultivation.DAYS_PER_YEAR;
        if (state.warYear == 0) state.warYear = year;
        while (state.warYear < year) {
            state.warYear++;
            Rng rng = new Rng(world.getSeed() * 7919L + state.warYear);
            for (WorldState.War w : List.copyOf(state.wars)) {
                if (state.warYear < w.endYear) continue;
                double odds = 0.5 + 0.03 * (w.help.getOrDefault(w.a, 0) - w.help.getOrDefault(w.b, 0));
                // A founded sect fights with its strength: its disciples' levels against the enemy's
                if (ownSect(state, w.a) != null || ownSect(state, w.b) != null) {
                    odds = ownWarOdds(state, sheet, w, day);
                    double sway = duelSway(world, state, sheet, w, day, rng, news);
                    odds += sway;
                }
                String winner = rng.chance(Math.max(0.1, Math.min(0.9, odds))) ? w.a : w.b;
                String loser = winner.equals(w.a) ? w.b : w.a;
                state.wars.remove(w);
                Sects.Sect ws = sects().sect(winner);
                Sects.Sect ls = sects().sect(loser);
                news.add("The war is over: the " + (ws == null ? winner : ws.name()) + " has beaten the " + (ls == null ? loser : ls.name())
                        + "." + (winner.equals(sheet.sect) ? " Your sect remembers who fought for it." : loser.equals(sheet.sect) ? " Your sect licks its wounds." : ""));
                OwnSect ownWon = ownSect(state, winner), ownLost = ownSect(state, loser);
                if (ownWon != null) {
                    news.add(OwnSects.win(ownWon, ls == null ? loser : ls.name(), sectTier(loser)));
                    String vein = cededVein(state, ownWon, loser, day, rng);
                    if (vein != null) news.add(vein);
                }
                if (ownLost != null) news.add(OwnSects.lose(ownLost, ws == null ? winner : ws.name(), npcs(state), day, rng));
                if (winner.equals(sheet.sect) && w.help.getOrDefault(winner, 0) > 0) {
                    sheet.contribution += 100;
                    sheet.contributionEarned += 100;
                }
            }
            if (state.wars.isEmpty() && rng.chance(WAR_CHANCE)) {
                WorldState.War w = new WorldState.War();
                w.a = "blood_river_sect";
                w.b = rng.pick(RIGHTEOUS);
                // Once there are sects past the map's edge, half the wars are theirs: against each other, or a neighbour
                if (!state.foundSects.isEmpty() && rng.chance(0.5)) {
                    w.a = rng.pick(state.foundSects).id();
                    List<String> others = new ArrayList<>(state.foundSects.stream().map(Sects.Sect::id).filter(x -> !x.equals(w.a)).toList());
                    others.addAll(RIGHTEOUS);
                    others.add("blood_river_sect");
                    w.b = rng.pick(others);
                }
                w.startYear = state.warYear;
                w.endYear = state.warYear + 1 + rng.nextInt(3);
                state.wars.add(w);
                Sects.Sect a = sects().sect(w.a);
                Sects.Sect b = sects().sect(w.b);
                news.add("War: the " + (a == null ? w.a : a.name()) + " has fallen on the " + (b == null ? w.b : b.name()) + ". Its disciples are hunted on every road."
                        + (w.involves(sheet.sect) ? " Your sect is in it. Its board has a war mission." : ""));
            }
        }
        return news;
    }

    private String warLine(CharacterSheet sheet) {
        WorldState state = currentState.get();
        if (state == null || sheet.sect == null) return null;
        for (WorldState.War w : state.wars) {
            if (!w.involves(sheet.sect)) continue;
            Sects.Sect enemy = sects().sect(w.enemyOf(sheet.sect));
            return "At war with the " + (enemy == null ? w.enemyOf(sheet.sect) : enemy.name()) + " until year " + w.endYear
                    + ". You've hunted " + w.help.getOrDefault(sheet.sect, 0) + " of their disciples.";
        }
        return null;
    }

    /** A warring sect posts a war mission: hunt the enemy's disciples in the enemy's lands. */
    private List<Sects.Sect> warSects(WorldState state) {
        List<Sects.Sect> out = new ArrayList<>();
        for (WorldState.War w : state.wars) {
            Sects every = baseSects().with(extraSects(state)).withHalls(regions());
            for (String side : List.of(w.a, w.b)) {
                Sects.Sect s = every.sect(side);
                Sects.Sect enemy = every.sect(w.enemyOf(side));
                if (s == null || enemy == null) continue;
                List<Sects.Mission> missions = new ArrayList<>(s.missions());
                missions.add(new Sects.Mission(side + ".war", "War: hunt the " + enemy.name() + "'s disciples", Sects.MissionType.HUNT,
                        "sect_elite", enemy.region(), null, null, 4, null, 150, null, 120, null, null));
                out.add(new Sects.Sect(s.id(), s.name(), s.region(), s.rootGradeMin(), s.cave(), s.teaches(), s.treasury(), missions));
            }
        }
        return out;
    }

    /** In the enemy's lands in wartime, a meeting can be a war party. */
    private OpenFight warAmbush(DtXxWorld world, WorldState state, CharacterSheet sheet, RegionCatalog.Region region, int day, Rng rng) {
        if (sheet.sect == null) return null;
        for (WorldState.War w : state.wars) {
            if (!w.involves(sheet.sect)) continue;
            Sects.Sect enemy = sects().sect(w.enemyOf(sheet.sect));
            if (enemy == null || !enemy.region().equals(region.id()) || !rng.chance(0.4)) continue;
            return Encounters.openGroup(sheet, region.id(), bestiary.template("sect_elite"), 2, enemy.name() + " Disciple", false,
                    region.levelRange(), rng, fightSeed(world, state), day);
        }
        return null;
    }

    // ---- Past lives (07-death-and-reincarnation.md, Past-life enemies) ----

    static final double RECOGNITION_CHANCE = 0.2;
    static final java.util.Set<String> KIND = java.util.Set.of("friend", "owes_you", "sworn");
    static final java.util.Set<String> UNKIND = java.util.Set.of("grudge", "killed_you", "sworn_enemy");

    /**
     * Someone from a past life, strong enough to see a soul (realm 4 and up), who knew you well or hated you, and hasn't
     * recognised you yet in this life.
     */
    private Npc recognises(WorldState state, DtXxLife life, Rng rng) {
        // A Dao companion or sworn sibling of a past life comes looking for you (29-abodes-founding-and-lords.md, section 3)
        Npc bond = state.npcs.stream().filter(n -> n.alive && n.life < life.getNumber() && n.facts.contains("past_bond")
                && !n.facts.contains("recognised:" + life.getNumber())).findFirst().orElse(null);
        if (bond != null) return bond;
        if (!rng.chance(RECOGNITION_CHANCE)) return null;
        List<Npc> who = state.npcs.stream().filter(n -> n.alive && n.life < life.getNumber() && Realms.realm(n.level) >= 4
                && !n.facts.contains("recognised:" + life.getNumber())
                && n.facts.stream().anyMatch(f -> KIND.contains(f) || UNKIND.contains(f))).toList();
        return who.isEmpty() ? null : rng.pick(who);
    }

    private int recognised(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, Npc n, List<DtXxScene> scenes) {
        n.facts.add("recognised:" + life.getNumber());
        boolean enemy = n.facts.stream().anyMatch(UNKIND::contains);
        boolean pastBond = n.facts.remove("past_bond");
        if (!enemy && pastBond) {
            scenes.add(scene(life, day, "PAST_LIFE", Map.of("npc", n.id, "bond", true), n.name + " has been searching for you. \"The Wheel turned, "
                    + "and I followed it. Whatever you're called now, I walk with you.\" (Affinity " + NpcTicks.affinity(n) + ": ask them to travel with you.)"));
        }
        if (!enemy) {
            int tier = Math.max(1, Math.min(6, Realms.realm(n.level)));
            long stones = Math.max(2, Math.round(Items.tierD(Math.min(tier, Math.max(1, sheet.highestRealm()))) * 5));
            sheet.stones += stones;
            String pill = items.catalog().items().stream().filter(d -> d.kind() == ItemCatalog.Kind.CULT_PILL
                    && d.tierOrOne() == Math.max(1, Math.min(6, sheet.highestRealm()))).map(ItemCatalog.ItemDef::id).findFirst().orElse(null);
            if (pill != null) sheet.addItem(pill + "@HIGH", 2);
            scenes.add(scene(life, day, "PAST_LIFE", Map.of("npc", n.id, "kind", true), n.name + " stops in the road and stares at you for a long time. "
                    + "\"It is you. Different face, same soul.\" They press " + stones + " spirit stones" + (pill != null ? " and two " + PlainText.itemName(pill + "@HIGH") : "")
                    + " into your hands. \"For what you did for me, back then.\""));
            return day;
        }
        String art = artFor(n, null, rng(world, state));
        OpenFight fight = Encounters.openDuel(sheet, sheet.region, n.name + ", who remembers you",
                Encounters.npcSpec(n.name, art, n.level), n.level, fightSeed(world, state), day);
        fight.hunterId = n.id;
        fight.lethal = true;
        scenes.add(scene(life, day, "PAST_LIFE", Map.of("npc", n.id, "kind", false), n.name + "'s eyes find you across the road, and narrow. "
                + "\"I'd know that soul anywhere. You thought dying would be enough?\" They mean to kill you."));
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    // ---- Rivals (15-npcs.md, Rivals) ----

    static final int RIVAL_COOLDOWN = 90;
    static final double RIVAL_CHANCE = 0.3;

    private List<Npc> rivals(WorldState state, DtXxLife life) {
        return state.npcs.stream().filter(n -> n.alive && n.facts.contains("rival:" + life.getNumber())).toList();
    }

    /**
     * Two rivals a life, once the character has cultivated a little: of about the same age and realm, one kept a step
     * ahead, one a step behind, never more than 2 layers off, so they measure how you're doing.
     */
    private List<String> keepRivals(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        List<String> out = new ArrayList<>();
        int level = Encounters.playerLevel(sheet);
        if (level < 3) return out;
        List<Npc> now = rivals(state, life);
        // A life always has its rivals: when both are gone (dead, or never named), new names come up
        boolean had = state.npcs.stream().anyMatch(n -> n.facts.contains("rival:" + life.getNumber()));
        if (now.isEmpty()) {
            Rng rng = rng(world, state);
            List<String> names = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                Npc n = Events.npcFor(new EventDef.Role(null, null, i == 0 ? "disciple" : "cultivator", null, null, null), state,
                        sheet.region, day, life.getNumber(), this.names, rng);
                // The same age as you: a sheet's bornDay is the day its life began, at START_AGE
                n.bornDay = sheet.bornDay - Cultivation.START_AGE * Cultivation.DAYS_PER_YEAR;
                n.level = i == 0 ? Math.min(level + 1, realmTop(level)) : level - 1;
                n.facts.add("rival");
                n.facts.add("rival:" + life.getNumber());
                n.facts.add(i == 0 ? "ahead" : "behind");
                artFor(n, null, rng);
                names.add(n.name + " (" + PlainText.label(n.art) + ")");
            }
            out.add(had
                    ? "Your old rivals are gone, and the talk finds new ones: " + String.join(" and ", names) + ". The measuring starts again."
                    : "People have started to measure themselves against you. Two names keep coming up beside yours: "
                    + String.join(" and ", names) + ". Your rivals, whether you like it or not.");
            return out;
        }
        for (Npc n : now) {
            // The one ahead stays within your realm: at its peak (Lv 10) "ahead" was a realm-2 rival, a wall
            // (a Lv 11 Fist rival with realm 2's toughness took a Lv 10 player's 6,000 HP in two turns)
            int lo = n.facts.contains("ahead") ? Math.min(level + 1, realmTop(level)) : level - 2;
            int hi = n.facts.contains("ahead") ? Math.min(level + 2, realmTop(level)) : level - 1;
            n.level = Math.max(1, Math.min(60, Math.max(lo, Math.min(hi, n.level))));
        }
        return out;
    }

    /** The top layer of the realm this level is in (10, 20 … 60). */
    private static int realmTop(int level) {
        return Math.min(Realms.MAX_LEVEL, Realms.realm(Math.max(1, level)) * 10);
    }

    /** A rival who comes looking for you on a meeting, now and then. */
    private Npc rivalChallenge(WorldState state, CharacterSheet sheet, DtXxLife life, int day, Rng rng) {
        if (day - sheet.rivalDay < RIVAL_COOLDOWN || !rng.chance(RIVAL_CHANCE)) return null;
        List<Npc> list = rivals(state, life);
        return list.isEmpty() ? null : rng.pick(list);
    }

    private int rivalDuel(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, Npc rival,
                          List<DtXxScene> scenes) {
        sheet.rivalDay = day;
        String art = artFor(rival, null, rng(world, state));
        OpenFight fight = Encounters.openDuel(sheet, sheet.region, rival.name + ", your rival",
                Encounters.npcSpec(rival.name, art, rival.level), rival.level, fightSeed(world, state), day);
        fight.rivalId = rival.id;
        boolean ahead = rival.level > Encounters.playerLevel(sheet);
        scenes.add(scene(life, day, "RIVAL", Map.of("rival", rival.id), rival.name + " steps into the road. \""
                + (ahead ? "Still behind me, I see. Let's make sure of it." : "I've been training. Let's see who's ahead now.")
                + "\" A duel, to first blood."));
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    private void rivalAfter(DtXxLife life, WorldState state, CharacterSheet sheet, int rivalId, boolean won, int day, List<DtXxScene> scenes) {
        Npc n = Events.npc(state, rivalId);
        if (n == null) return;
        n.facts.add(won ? "beaten_by_you" : "beat_you");
        if (won) sheet.flags.add("deed:rival:" + rivalId + ":" + day);
        scenes.add(scene(life, day, "RIVAL", Map.of("rival", rivalId, "won", won), won
                ? n.name + " wipes the blood from their lip and bows, barely. \"Next time.\""
                : n.name + " sheathes their weapon. \"Come back when you're worth the walk.\""));
    }

    // ---- Sect contests (15-npcs.md, Rivals; 11-sects-and-factions.md) ----

    static final int CONTEST_EVERY = 3;
    static final int CONTEST_DAYS = 10;
    static final int CONTEST_PRIZE = 150;

    /** Whether the sect's contest is on: the first 10 days of every third year. */
    private static boolean contestOn(int day) {
        int year = day / Cultivation.DAYS_PER_YEAR;
        return year % CONTEST_EVERY == 0 && day % Cultivation.DAYS_PER_YEAR < CONTEST_DAYS;
    }

    private String contestFlag(CharacterSheet sheet, int day) {
        return "contest:" + sheet.sect + ":" + day / Cultivation.DAYS_PER_YEAR;
    }

    private String contestLine(CharacterSheet sheet, int day) {
        if (contestOn(day)) {
            return sheet.flags.contains(contestFlag(sheet, day)) ? "The sect contest is on; you've had your turn this time."
                    : "The sect contest is on for " + (CONTEST_DAYS - day % Cultivation.DAYS_PER_YEAR) + " more days: three duels, "
                    + CONTEST_PRIZE + " contribution to the winner.";
        }
        int year = day / Cultivation.DAYS_PER_YEAR;
        int next = (year / CONTEST_EVERY + 1) * CONTEST_EVERY;
        return "Next sect contest: " + PlainText.date(next * Cultivation.DAYS_PER_YEAR) + ".";
    }

    /** ENTER_CONTEST: at your sect while the contest is on, once a contest: three duels against fellow disciples. */
    private int enterContest(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        if (!sects().atSect(sheet)) throw bad("The contest is held at your own sect.");
        if (!contestOn(day)) throw bad("There's no contest on now.");
        if (!sheet.flags.add(contestFlag(sheet, day))) throw bad("You've had your turn in this contest.");
        scenes.add(scene(life, day, "SECT", Map.of("contest", 1), "The contest platform, ringed by half the sect. Your name is called."));
        return contestRound(world, life, state, sheet, day, 1, scenes);
    }

    private int contestRound(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, int round, List<DtXxScene> scenes) {
        Rng rng = rng(world, state);
        Sects.Sect sect = sects().sect(sheet.sect);
        String art = sect != null && !sect.teaches().isEmpty() ? rng.pick(sect.teaches()) : "fist";
        int level = contestLevel(sects().rank(sheet), round);
        String name = names.name(rng.chance(0.5) ? "male" : "female", rng);
        OpenFight fight = Encounters.openDuel(sheet, sheet.region, name + " (contest, round " + round + ")",
                Encounters.npcSpec(name, art, level), level, fightSeed(world, state), day);
        fight.contestRound = round;
        return startFight(world, life, state, sheet, day, fight, scenes);
    }

    /**
     * A contest opponent's level, fixed by your rank, never by your own level (user's rule, 17 November 2026): you duel
     * the disciples of your rank, so entering early is a risk and a promotion brings stronger rivals. A rank fights in its
     * realm at layers 4, 6 and 8 (Mid, Mid, Late Stage); a servant disciple at layers 2, 3 and 4 (Early, Early, Mid).
     */
    static int contestLevel(Sects.Rank rank, int round) {
        int r = Math.max(1, Math.min(3, round));
        if (rank == Sects.Rank.SERVANT) return 1 + r;
        int realm = switch (rank) {
            case INNER -> 2;
            case CORE -> 3;
            case ELDER -> 4;
            default -> 1;
        };
        return (realm - 1) * 10 + 2 + 2 * r;
    }

    private int contestAfter(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int round, boolean won, int day,
                             List<DtXxScene> scenes) {
        if (won && round < 3) {
            scenes.add(scene(life, day, "SECT", Map.of("contest", round + 1), "The crowd roars. Round " + (round + 1) + "."));
            return contestRound(world, life, state, sheet, day, round + 1, scenes);
        }
        int rounds = won ? 3 : round - 1;
        int prize = won ? CONTEST_PRIZE : rounds * 25;
        sheet.contribution += prize;
        sheet.contributionEarned += prize;
        if (won) sheet.flags.add("deed:contest:" + day);
        scenes.add(scene(life, day, "SECT", Map.of("contest", "done", "rounds", rounds), won
                ? "You win the contest. The elders write your name in the hall: +" + prize + " contribution."
                : "Out in round " + round + ". " + (rounds > 0 ? "Still, " + rounds + (rounds == 1 ? " win" : " wins") + ": +" + prize + " contribution." : "Next time.")));
        return day;
    }

    // ---- Duty and seclusion (11-sects-and-factions.md) ----

    /** Contribution an inner disciple or above must earn each world year, unless in seclusion. */
    static final int DUTY_QUOTA = 60;

    private boolean owesDuty(CharacterSheet sheet, int day) {
        return sheet.sect != null && sects().sect(sheet.sect) != null && sects().rank(sheet).ordinal() >= Sects.Rank.INNER.ordinal()
                && day >= sheet.seclusionUntil;
    }

    /** Once a world year: a member who owes duty and earned less than the quota gets a warning; twice in a row, a rank lower. */
    private List<String> dutyTick(CharacterSheet sheet, int day) {
        List<String> out = new ArrayList<>();
        int year = day / Cultivation.DAYS_PER_YEAR;
        if (sheet.dutyYear == 0 || sheet.sect == null) {
            sheet.dutyYear = year;
            sheet.dutyMark = sheet.contributionEarned;
            return out;
        }
        while (sheet.dutyYear < year) {
            sheet.dutyYear++;
            int earned = sheet.contributionEarned - sheet.dutyMark;
            sheet.dutyMark = sheet.contributionEarned;
            if (!owesDuty(sheet, sheet.dutyYear * Cultivation.DAYS_PER_YEAR)) {
                sheet.dutyStrikes = 0;
                continue;
            }
            if (earned >= DUTY_QUOTA) {
                sheet.dutyStrikes = 0;
                continue;
            }
            sheet.dutyStrikes++;
            if (sheet.dutyStrikes == 1) {
                out.add("A deacon reminds you that an " + sects().rank(sheet).label().toLowerCase(java.util.Locale.ROOT) + " owes the sect "
                        + DUTY_QUOTA + " contribution a year. You earned " + earned + ". Next year, they won't remind you.");
            } else {
                Sects.Rank down = Sects.Rank.values()[Math.max(Sects.Rank.OUTER.ordinal(), sects().rank(sheet).ordinal() - 1)];
                sheet.sectRank = down.name();
                sheet.dutyStrikes = 0;
                out.add("Two years without doing your share. The sect takes back your rank: you are a " + down.label().toLowerCase(java.util.Locale.ROOT) + " again.");
            }
        }
        return out;
    }

    private String dutyLine(CharacterSheet sheet, int day) {
        if (day < sheet.seclusionUntil) return "In seclusion until " + PlainText.date(sheet.seclusionUntil) + ": no duty owed.";
        if (!owesDuty(sheet, day)) return null;
        int earned = sheet.contributionEarned - sheet.dutyMark;
        return "Duty: " + Math.min(earned, DUTY_QUOTA) + " of " + DUTY_QUOTA + " contribution this year"
                + (sheet.dutyStrikes > 0 ? " (warned once already)" : "") + ".";
    }

    /** SECLUSION: leave from duty for 1 to 5 years, asked at the sect (for cultivating in peace). */
    private DtXxScene seclusion(DtXxLife life, CharacterSheet sheet, int day, Integer years) {
        if (!sects().atSect(sheet)) throw bad("Seclusion is asked for at your own sect.");
        int y = years == null ? 1 : years;
        if (y < 1 || y > 5) throw bad("Seclusion is 1 to 5 years.");
        sheet.seclusionUntil = day + y * Cultivation.DAYS_PER_YEAR;
        sheet.dutyStrikes = 0;
        return scene(life, day, "SECT", Map.of("seclusion", y), "The hall grants you " + y + (y == 1 ? " year" : " years")
                + " of seclusion. No one will ask for your share until " + PlainText.date(sheet.seclusionUntil) + ".");
    }

    // ---- Leaving, donating, the healer (11-sects-and-factions.md) ----

    /** LEAVE_SECT: you walk out of the gate. Rank, contribution and missions are gone, and the sect remembers. */
    private DtXxScene leaveSect(DtXxLife life, CharacterSheet sheet, int day) {
        Sects.Sect sect = sects().sect(sheet.sect);
        if (sect == null) throw bad("You belong to no sect.");
        sheet.standing.merge(sect.id(), -15, Integer::sum);
        sheet.flags.add("left:" + sect.id());
        sheet.sect = null;
        sheet.sectRank = null;
        sheet.contribution = 0;
        sheet.contributionEarned = 0;
        sheet.missions.clear();
        sheet.companions.removeIf(c -> "SECT".equals(c.source));
        return scene(life, day, "SECT", Map.of("left", sect.id()), "You hand back your token and walk out of the "
                + sect.name() + "'s gate. Nobody stops you. Some of them will remember it.");
    }

    /** DONATE: items given to your sect's stores, at your sect: contribution worth twice what a shop would pay. */
    private DtXxScene donate(DtXxLife life, CharacterSheet sheet, int day, ActionRequest request) {
        if (!sects().atSect(sheet)) throw bad("Donations are made at your own sect.");
        if (request.item() == null) throw bad("Donate what?");
        int count = request.count() == null ? 1 : request.count();
        if (count < 1 || count > sheet.itemCount(request.item())) throw bad("You don't have that many.");
        if (sheet.bound.contains(request.item())) throw bad("It's soul-bound to you.");
        long each = items.sellPrice(request.item());
        if (each <= 0) throw bad("The stores have no use for that.");
        int gained = (int) Math.max(1, each * count * 2);
        sheet.addItem(request.item(), -count);
        sheet.contribution += gained;
        sheet.contributionEarned += gained;
        return scene(life, day, "SECT", Map.of("donated", request.item(), "count", count, "contribution", gained),
                "The steward records " + PlainText.itemName(request.item()) + (count > 1 ? " ×" + count : "") + " in the stores. +" + gained + " contribution.");
    }

    /** The sect healer's price in contribution: 20 for a Light injury, 60 Heavy, 150 Crippling; null when there's nothing to heal here. */
    private Integer healCost(CharacterSheet sheet, int day) {
        if (!sects().atSect(sheet) || !sheet.injuredOn(day)) return null;
        return switch (sheet.injury) {
            case LIGHT -> 20;
            case HEAVY -> 60;
            case CRIPPLING -> 150;
        };
    }

    private DtXxScene sectHeal(DtXxLife life, CharacterSheet sheet, int day) {
        Integer cost = healCost(sheet, day);
        if (cost == null) throw bad("The healer sees disciples with injuries, at their own sect.");
        if (sheet.contribution < cost) throw bad("The healer asks " + cost + " contribution; you have " + sheet.contribution + ".");
        sheet.contribution -= cost;
        String was = sheet.injury.label();
        sheet.injury = null;
        sheet.injuryUntil = day;
        return scene(life, day, "SECT", Map.of("healed", was, "contribution", cost), "The sect healer works needles and pills into you for an afternoon. The "
                + was + " injury is gone (" + cost + " contribution).");
    }

    // ---- Companions (11-sects-and-factions.md, 15-npcs.md, 25-player-choices.md) ----

    /** Up to 3 companions (the user, 17 November 2026: lord fights were measured with a party of 4). */
    public static final int MAX_COMPANIONS = 3;
    /** Days a hired guard stays for its fee, and the injury a fallen companion carries. */
    static final int HIRE_DAYS = 60;
    static final int COMPANION_INJURY_DAYS = 30;

    /** Why an NPC won't travel with you now, or null: a living cultivator who calls you friend or owes you. */
    private String inviteWhyNot(CharacterSheet sheet, Npc n) {
        if (!n.alive) return "they're dead";
        if (n.level <= 0) return "a mortal can't keep up";
        if (!n.facts.contains("friend") && !n.facts.contains("owes_you") && !n.facts.contains("sworn") && !n.facts.contains("past_bond")) {
            return "they aren't close enough to you";
        }
        if (sheet.companions.size() >= MAX_COMPANIONS) return "you travel with " + MAX_COMPANIONS + " already";
        return null;
    }

    private Npc npcOrBad(WorldState state, String id) {
        try {
            Npc n = Events.npc(state, Integer.parseInt(String.valueOf(id)));
            if (n == null) throw bad("No such person.");
            return n;
        } catch (NumberFormatException e) {
            throw bad("Who?");
        }
    }

    /** The art an NPC fights with: its sect's, else one suited to its kind. */
    private String artFor(Npc n, String sectId, Rng rng) {
        if (n.art != null && !arts.isArt(n.art)) n.art = ArtCatalog.nearest(n.art);
        if (n.art != null) return n.art;
        Sects.Sect sect = sects().sect(sectId);
        List<String> pool = sect != null && !sect.teaches().isEmpty() ? sect.teaches()
                : "demonic".equals(n.kind) ? List.of("saber", "corpse", "shadow", "blood")
                : "monk".equals(n.kind) ? List.of("iron", "fist", "water")
                : List.of("sword", "fist", "fire", "water", "spear", "saber", "ice", "thunder", "shadow", "blood");
        n.art = rng.pick(pool);
        return n.art;
    }

    private DtXxScene invite(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id) {
        Npc n = npcOrBad(state, id);
        if (sheet.companions.stream().anyMatch(c -> c.npcId == n.id)) throw bad(n.name + " is with you already.");
        String why = inviteWhyNot(sheet, n);
        if (why != null) throw bad("Not now: " + why + ".");
        sheet.companions.add(new CompanionState(n.id, "FRIEND", 0));
        return scene(life, day, "COMPANION", Map.of("joined", n.id), "You send word to " + n.name + ". They come, and walk the road beside you.");
    }

    /** A guard for hire in a town with a market: a cultivator 1–3 layers below you, for 60 days. */
    private Long hireCost(CharacterSheet sheet) {
        if (shops().inRegion(sheet.region).isEmpty()) return null;
        int tier = regions().has(sheet.region) ? regions().region(sheet.region).tier() : 1;
        // The guard is near your level, so the price follows it: ten days of what a cultivator of its level earns, and never
        // less than the town's going rate (a Core Formation guard went for the 41 stones of a tier 1 town before).
        long byLevel = Math.round(10 * Encounters.stonesPerDay(Math.max(1, Encounters.playerLevel(sheet) - 2)));
        return Math.max(Math.max(2, Math.round(Items.tierD(tier) * 10)), byLevel);
    }

    private DtXxScene hireGuard(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        Long cost = hireCost(sheet);
        if (cost == null) throw bad("There's no one for hire here: try a town with a market.");
        if (sheet.companions.size() >= MAX_COMPANIONS) throw bad("You travel with " + MAX_COMPANIONS + " already.");
        if (sheet.stones < cost) throw bad("A guard costs " + cost + " stones for " + HIRE_DAYS + " days; you have " + sheet.stones + ".");
        Rng rng = rng(world, state);
        Npc n = Events.npcFor(new EventDef.Role(null, null, "cultivator", null, null, null), state, sheet.region, day, life.getNumber(), names, rng);
        n.level = Math.max(1, Encounters.playerLevel(sheet) - 1 - rng.nextInt(3));
        n.facts.add("hired");
        artFor(n, null, rng);
        sheet.stones -= cost;
        sheet.companions.add(new CompanionState(n.id, "HIRED", day + HIRE_DAYS));
        return scene(life, day, "COMPANION", Map.of("hired", n.id, "stones", cost), "For " + cost + " stones, " + n.name
                + " (" + Realms.stage(n.level) + ", " + PlainText.label(n.art) + ") will guard your back for " + HIRE_DAYS + " days.");
    }

    /** At your sect, an inner disciple or above can ask for a fellow disciple to travel with them. */
    private boolean canAskSect(CharacterSheet sheet) {
        return sects().atSect(sheet) && sects().rank(sheet).ordinal() >= Sects.Rank.INNER.ordinal()
                && sheet.companions.size() < MAX_COMPANIONS
                && sheet.companions.stream().noneMatch(c -> "SECT".equals(c.source));
    }

    private DtXxScene sectCompanion(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        if (!canAskSect(sheet)) throw bad("Only an inner disciple at their own sect can ask for a companion, one at a time.");
        Rng rng = rng(world, state);
        Npc n = Events.npcFor(new EventDef.Role(null, null, "disciple", null, null, null), state, sheet.region, day, life.getNumber(), names, rng);
        n.level = Math.max(1, Encounters.playerLevel(sheet) - 1 - rng.nextInt(3));
        n.facts.add("friend");
        n.facts.add("sect:" + sheet.sect);
        artFor(n, sheet.sect, rng);
        sheet.companions.add(new CompanionState(n.id, "SECT", 0));
        return scene(life, day, "COMPANION", Map.of("joined", n.id), "The hall assigns you " + n.name + ", a "
                + Realms.stage(n.level) + " disciple of " + PlainText.label(n.art) + ". \"Senior, I'll follow your lead.\"");
    }

    /** A Core disciple (or an Elder) of the sect you founded travels with you: one of your companion slots; off its posts meanwhile. */
    private DtXxScene ownSectCompanion(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String choice) {
        OwnSect s = founded(state, sheet);
        if (s == null) throw bad("You haven't founded a sect.");
        OwnSect.Disciple d = OwnSects.disciple(s, npcId(choice));
        if (d == null) throw bad("That's not one of your disciples.");
        if (d.rank.ordinal() < Sects.Rank.CORE.ordinal()) throw bad("Only a Core disciple or an Elder can leave the seat to travel with you.");
        if (d.mission != null || day < d.injuredUntil) throw bad("That disciple isn't free.");
        if (sheet.companions.size() >= MAX_COMPANIONS) throw bad("You travel with " + MAX_COMPANIONS + " already.");
        if (!s.region.equals(sheet.region)) throw bad("Fetch them at the seat, in " + PlainText.label(s.region) + ".");
        Npc n = Events.npc(state, d.npc);
        d.mission = OwnSects.TRAVELLING;
        d.post = null;
        sheet.companions.add(new CompanionState(n.id, "OWN_SECT", 0));
        return scene(life, day, "COMPANION", Map.of("joined", n.id), n.name + " sets down the sect's duties and falls in beside you.");
    }

    private DtXxScene dismiss(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id) {
        Npc n = npcOrBad(state, id);
        if (!sheet.companions.removeIf(c -> c.npcId == n.id)) throw bad(n.name + " isn't travelling with you.");
        Bonds.move(n, Bonds.DISMISSED);
        OwnSect own = founded(state, sheet);
        OwnSect.Disciple back = own == null ? null : OwnSects.disciple(own, n.id);
        if (back != null && OwnSects.TRAVELLING.equals(back.mission)) back.mission = null;
        return scene(life, day, "COMPANION", Map.of("left", n.id), n.name + " goes their own way.");
    }

    private DtXxScene setStance(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id, String stance) {
        Npc n = npcOrBad(state, id);
        CompanionState c = sheet.companions.stream().filter(x -> x.npcId == n.id).findFirst().orElseThrow(() -> bad(n.name + " isn't with you."));
        try {
            c.stance = CompanionState.Stance.valueOf(String.valueOf(stance).toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw bad("A stance is FOLLOW, PROTECT, SUPPORT or FREE.");
        }
        String what = switch (c.stance) {
            case FOLLOW -> "will strike whatever you strike";
            case PROTECT -> "will guard you first";
            case SUPPORT -> "will heal and help before attacking";
            case FREE -> "will fight their own way";
        };
        return scene(life, day, "COMPANION", Map.of("stance", c.stance.name()), n.name + " " + what + ".");
    }

    /** Hired guards whose time is up, and companions who died off-screen, leave. */
    private List<String> companionsLeave(WorldState state, CharacterSheet sheet, int day) {
        List<String> out = new ArrayList<>();
        sheet.companions.removeIf(c -> {
            Npc n = Events.npc(state, c.npcId);
            if (n == null || !n.alive) {
                if (n != null) out.add(n.name + " won't be walking with you again.");
                return true;
            }
            if (c.hiredUntil > 0 && day >= c.hiredUntil) {
                out.add(n.name + "'s hire is up. They take their leave.");
                return true;
            }
            return false;
        });
        return out;
    }

    /** How many companions would fight beside the character today (as {@link #addCompanions} picks them); in a realm, only Bonded ones. */
    private int fitCompanions(WorldState state, CharacterSheet sheet, int day, boolean realm) {
        int n = 0;
        for (CompanionState c : sheet.companions) {
            Npc npc = Events.npc(state, c.npcId);
            if (npc == null || !npc.alive || npc.level <= 0 || day < c.injuredUntil) continue;
            if (realm && NpcTicks.affinity(npc) < Bonds.BONDED) continue;
            n++;
        }
        return Math.min(n, MAX_COMPANIONS);
    }

    /**
     * The companions able to fight join the fight, built from their level and art: in a secret realm only the Bonded
     * (29-abodes-founding-and-lords.md, section 3), and a Cautious one refuses a death fight it can't win. Bonded ones
     * fight harder while you're below half HP. Returns the refusals.
     */
    private List<String> addCompanions(WorldState state, CharacterSheet sheet, OpenFight fight, int day) {
        List<String> lines = new ArrayList<>();
        int strongest = fight.enemies.stream().mapToInt(OpenFight.Enemy::level).max().orElse(0);
        for (CompanionState c : List.copyOf(sheet.companions)) {
            Npc n = Events.npc(state, c.npcId);
            if (n == null || !n.alive || n.level <= 0 || day < c.injuredUntil) continue;
            int aff = NpcTicks.affinity(n);
            if (fight.inRealm && aff < Bonds.BONDED) continue;
            if ((fight.deathFight || fight.lethal) && n.level < strongest && Bonds.refuses(n, Bonds.Order.HOPELESS_DEATH_FIGHT, null)) {
                lines.add(refuse(state, sheet, c, n, "won't throw their life away in a fight they can't win"));
                continue;
            }
            String art = n.art != null ? n.art : "fist";
            fight.companions.add(new OpenFight.Companion(n.id, n.level, Encounters.npcSpec(n.name, art, n.level), c.stance.name(),
                    aff >= Bonds.BONDED));
        }
        return lines;
    }

    /** After a fight: fallen companions are injured (or, in a death fight, die); a win together builds the bond. */
    private void companionsAfter(DtXxLife life, WorldState state, CharacterSheet sheet, OpenFight fight,
                                 com.cerouno.mythrift.games.xianxia.battle5.Fight battle, Outcome outcome, int day,
                                 List<DtXxScene> scenes) {
        boolean won = outcome == Outcome.PLAYER_WIN || outcome == Outcome.ENEMY_FLED;
        for (int i = 0; i < fight.companions.size(); i++) {
            OpenFight.Companion fc = fight.companions.get(i);
            com.cerouno.mythrift.games.xianxia.battle5.Fighter f = battle.fs.get(1 + i);
            Npc n = Events.npc(state, fc.npcId());
            CompanionState c = sheet.companions.stream().filter(x -> x.npcId == fc.npcId()).findFirst().orElse(null);
            if (n == null || c == null) continue;
            if (!f.alive) {
                if (fight.deathFight || fight.lethal) {
                    n.alive = false;
                    n.diedDay = day;
                    sheet.companions.remove(c);
                    scenes.add(scene(life, day, "COMPANION", Map.of("died", n.id), n.name + " falls, and doesn't rise. You'll carry that."));
                } else {
                    c.injuredUntil = day + COMPANION_INJURY_DAYS;
                    Bonds.move(n, Bonds.FELL);
                    scenes.add(scene(life, day, "COMPANION", Map.of("injured", n.id), n.name + " is hurt and will sit out fights for "
                            + COMPANION_INJURY_DAYS + " days."));
                }
            } else if (won) {
                c.bond++;
                Bonds.move(n, Bonds.WIN);
                if (c.bond == CompanionState.SWORN_AT) {
                    n.facts.add("sworn");
                    c.hiredUntil = 0;
                    scenes.add(scene(life, day, "COMPANION", Map.of("sworn", n.id), "After so many fights side by side, " + n.name
                            + " swears to walk with you for nothing. Brothers and sisters in the Dao."));
                }
            }
        }
        if (won && fight.questNpc != null) {
            Npc q = Events.npc(state, fight.questNpc);
            if (q != null && q.quest != null && !q.quest.done) completeQuest(life, sheet, q, day, scenes);
        }
    }

    private PartyView partyView(CharacterSheet sheet, int day) {
        WorldState state = currentState.get();
        List<CompanionView> out = new ArrayList<>();
        if (state != null) {
            for (CompanionState c : sheet.companions) {
                Npc n = Events.npc(state, c.npcId);
                if (n == null) continue;
                out.add(companionView(state, sheet, c, n, day));
            }
        }
        return new PartyView(out, MAX_COMPANIONS, sheet.companions.size() < MAX_COMPANIONS ? hireCost(sheet) : null, canAskSect(sheet));
    }

    // ---- Companion bonds (29-abodes-founding-and-lords.md, section 3) ----

    /** The NPCs travelling with the character. */
    private List<Npc> party(WorldState state, CharacterSheet sheet) {
        List<Npc> out = new ArrayList<>();
        if (state == null) return out;
        for (CompanionState c : sheet.companions) {
            Npc n = Events.npc(state, c.npcId);
            if (n != null && n.alive) out.add(n);
        }
        return out;
    }

    private CompanionView companionView(WorldState state, CharacterSheet sheet, CompanionState c, Npc n, int day) {
        int aff = NpcTicks.affinity(n);
        List<String> perks = new ArrayList<>();
        for (int m : Bonds.MARKS) if (aff >= m) perks.add(Bonds.title(m) + ": " + Bonds.perk(m));
        String status = n.facts.contains(Bonds.daoFact(sheet.life)) ? "DAO_COMPANION"
                : n.facts.contains(Bonds.siblingFact(sheet.life)) ? "SWORN_SIBLING" : null;
        String warning = n.coldStage >= 2 ? n.name + " has told you what they think of you. Mend it (gifts, its quest, fights won together) or part ways."
                : n.coldStage == 1 ? n.name + " has gone quiet around you, and watches your purse."
                : aff < 0 ? n.name + " isn't happy on the road with you." : null;
        Bonds.Quest q = openQuest(sheet, n);
        return new CompanionView(n.id, n.name, n.level, Realms.stage(n.level),
                n.art == null ? null : PlainText.label(n.art), c.stance.name(), c.source,
                c.hiredUntil > 0 ? c.hiredUntil : null, day < c.injuredUntil ? c.injuredUntil : null, c.bond, aff, Bonds.title(aff),
                perks, q == null ? null : questLine(q), q != null && questReady(sheet, q), status, warning, n.gender);
    }

    /** Its personal quest of this life, if it's still open. */
    private static Bonds.Quest openQuest(CharacterSheet sheet, Npc n) {
        return n.quest != null && n.quest.life == sheet.life && !n.quest.done ? n.quest : null;
    }

    /** A companion leaves the party (a Core disciple of your sect goes back to its posts). */
    private void leaveParty(WorldState state, CharacterSheet sheet, CompanionState c) {
        sheet.companions.remove(c);
        OwnSect own = founded(state, sheet);
        OwnSect.Disciple back = own == null ? null : OwnSects.disciple(own, c.npcId);
        if (back != null && OwnSects.TRAVELLING.equals(back.mission)) back.mission = null;
    }

    /** It refuses an order: a Bonded one argues and stays (but won't do it), anyone else leaves over it. */
    private String refuse(WorldState state, CharacterSheet sheet, CompanionState c, Npc n, String why) {
        if (NpcTicks.affinity(n) >= Bonds.BONDED) {
            Bonds.move(n, Bonds.ARGUED);
            return n.name + " " + why + ". They argue it out with you, and stay, but they won't take part.";
        }
        Bonds.move(n, Bonds.REFUSED_LEFT);
        leaveParty(state, sheet, c);
        return n.name + " " + why + ", and leaves you over it.";
    }

    /** Every companion whose traits refuse this order. */
    private void orderRefusals(DtXxLife life, WorldState state, CharacterSheet sheet, int day, Bonds.Order order, String sect,
                               List<DtXxScene> scenes) {
        for (CompanionState c : List.copyOf(sheet.companions)) {
            Npc n = Events.npc(state, c.npcId);
            if (n == null || !n.alive || !Bonds.refuses(n, order, sect)) continue;
            String why = switch (order) {
                case EVIL -> "won't have any part in that";
                case AGAINST_ITS_SECT -> "won't raise a hand against their own sect";
                case HOPELESS_DEATH_FIGHT -> "won't throw their life away";
            };
            scenes.add(scene(life, day, "COMPANION", Map.of("refused", n.id), refuse(state, sheet, c, n, why)));
        }
    }

    /** What the companions think of a choice: a cruel act or one against a companion's sect may be refused; liked choices +3. */
    private void bondsOnChoice(DtXxLife life, WorldState state, CharacterSheet sheet, int day, EventDef.Outcome outcome,
                               List<DtXxScene> scenes) {
        if (outcome == null || sheet.companions.isEmpty()) return;
        int karma = outcome.karma() == null ? 0 : outcome.karma();
        long stones = outcome.stones() == null ? 0 : Math.round(outcome.stones());
        if (karma < 0) orderRefusals(life, state, sheet, day, Bonds.Order.EVIL, null, scenes);
        if (outcome.standing() != null) {
            for (var e : outcome.standing().entrySet()) {
                if (e.getValue() < 0) orderRefusals(life, state, sheet, day, Bonds.Order.AGAINST_ITS_SECT, e.getKey(), scenes);
            }
        }
        for (Npc n : party(state, sheet)) {
            int by = Bonds.likes(n, karma, stones);
            if (by > 0) Bonds.move(n, by);
        }
    }

    /** A close companion or a Kindred spirit sees an ambush coming (the night attack, a robber, a hunter): you go in ready. */
    private String ambushWarner(WorldState state, CharacterSheet sheet, OpenFight fight, int day) {
        boolean ambush = (fight.hurt > 0 && !fight.inRealm) || fight.robberId != null || fight.hunterId != null;
        if (!ambush) return null;
        for (CompanionState c : sheet.companions) {
            Npc n = Events.npc(state, c.npcId);
            if (n != null && n.alive && day >= c.injuredUntil && NpcTicks.affinity(n) >= Bonds.CLOSE) {
                return n.name + " stops you with a hand on your arm: \"Someone's waiting for us.\" You go in ready.";
            }
        }
        String spirit = kindredSpirit(sheet);
        return spirit == null ? null : spirit + " stirs at your side: \"They're waiting for you.\" You go in ready.";
    }

    /** The name of a Kindred artifact spirit you wear, or null: it warns you like a close companion. */
    private static String kindredSpirit(CharacterSheet sheet) {
        for (String slot : List.of(Items.WEAPON, Items.ARMOUR)) {
            Spirits.Spirit s = Spirits.of(sheet.spirits, sheet.equipped.get(slot));
            if (s != null && s.stage == Spirits.Stage.KINDRED) return s.name;
        }
        return null;
    }

    /** Someone (a close companion other than the would-be betrayer, or a Kindred spirit) who warns you about it. */
    private String betrayalWarner(WorldState state, CharacterSheet sheet, Npc who, int day) {
        for (CompanionState c : sheet.companions) {
            Npc n = Events.npc(state, c.npcId);
            if (n != null && n != who && n.alive && NpcTicks.affinity(n) >= Bonds.CLOSE) {
                return n.name + " takes you aside: \"Watch " + who.name + ". I've seen that look before, just before a knife.\"";
            }
        }
        String spirit = kindredSpirit(sheet);
        return spirit == null ? null : spirit + " whispers: \"" + who.name + " counts your stones when you sleep.\"";
    }

    /** The months and years on the road: +1 a month together, the low-affinity leaving, and betrayal with its warnings. */
    private void bondTick(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        // The world's random source only when a roll is made: an action with nothing to roll leaves the sequence alone
        java.util.function.Supplier<Rng> roll = new java.util.function.Supplier<>() {
            Rng r;

            @Override
            public Rng get() {
                if (r == null) r = rng(world, state);
                return r;
            }
        };
        for (CompanionState c : List.copyOf(sheet.companions)) {
            Npc n = Events.npc(state, c.npcId);
            if (n == null || !n.alive) continue;
            if (c.monthDay == 0) c.monthDay = day;
            while (day - c.monthDay >= Bonds.MONTH) {
                c.monthDay += Bonds.MONTH;
                Bonds.move(n, Bonds.MONTH_TOGETHER);
                if (NpcTicks.affinity(n) < 0 && roll.get().chance(Bonds.LEAVE_CHANCE)) {
                    leaveParty(state, sheet, c);
                    scenes.add(scene(life, day, "COMPANION", Map.of("left", n.id), n.name + " has had enough of the road with you, and goes their own way."));
                    break;
                }
            }
        }
        int year = day / Cultivation.DAYS_PER_YEAR;
        if (sheet.bondYear == 0) sheet.bondYear = year;
        while (sheet.bondYear < year) {
            sheet.bondYear++;
            for (CompanionState c : List.copyOf(sheet.companions)) {
                Npc n = Events.npc(state, c.npcId);
                if (n == null || !n.alive || !sheet.companions.contains(c)) continue;
                int aff = NpcTicks.affinity(n);
                if (aff >= Bonds.COLD) {
                    n.coldStage = 0;
                    continue;
                }
                // Warnings first, always: a cold year, then a confrontation, and only then the roll
                if (n.coldStage == 0) {
                    n.coldStage = 1;
                    scenes.add(scene(life, day, "COMPANION", Map.of("cold", n.id), n.name + " answers you in single words now, and watches the stones you spend."));
                    continue;
                }
                if (n.coldStage == 1) {
                    n.coldStage = 2;
                    scenes.add(scene(life, day, "COMPANION", Map.of("confronted", n.id), n.name + " stops you on the road: \"I've followed you long enough "
                            + "for nothing. Things change, or I go my own way, and maybe not empty-handed.\""));
                    String w = betrayalWarner(state, sheet, n, day);
                    if (w != null) scenes.add(scene(life, day, "COMPANION", Map.of("warned", n.id), w));
                    continue;
                }
                if (roll.get().chance(Bonds.betrayalChance(n))) betray(life, state, sheet, c, n, day, scenes);
            }
        }
    }

    /** A betrayal: a Greedy one steals a fifth of your stones and flees, a Ruthless one turns on you (a rival from now on), the rest just go. */
    private void betray(DtXxLife life, WorldState state, CharacterSheet sheet, CompanionState c, Npc n, int day, List<DtXxScene> scenes) {
        leaveParty(state, sheet, c);
        n.coldStage = 0;
        n.facts.add("betrayed_you");
        switch (Bonds.betrayal(n)) {
            case STEAL -> {
                long took = Math.round(sheet.stones * Bonds.STEAL_SHARE);
                sheet.stones -= took;
                scenes.add(scene(life, day, "COMPANION", Map.of("betrayed", n.id, "stones", took), "You wake to an empty bedroll beside yours. "
                        + n.name + " is gone, and so are " + took + " of your spirit stones."));
            }
            case TURN -> {
                n.facts.add("grudge");
                n.facts.add("rival");
                n.facts.add("rival:" + life.getNumber());
                n.facts.add("behind");
                scenes.add(scene(life, day, "COMPANION", Map.of("betrayed", n.id, "turned", true), n.name + " turns on the road and draws: \"I'm done "
                        + "following you.\" They break off before it comes to blows, but they'll be back, and not as a friend. A rival now."));
            }
            case FLEE -> scenes.add(scene(life, day, "COMPANION", Map.of("betrayed", n.id), n.name + " slips away in the night without a word, "
                    + "and tells anyone who'll listen which roads you take."));
        }
    }

    /** The marks a companion reaches (25 / 50 / 75 / 100), each once a life, and what they give. */
    private void bondMarks(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, List<DtXxScene> scenes) {
        for (CompanionState c : List.copyOf(sheet.companions)) {
            Npc n = Events.npc(state, c.npcId);
            if (n == null || !n.alive) continue;
            int aff = NpcTicks.affinity(n);
            for (int m : Bonds.MARKS) {
                if (aff < m || n.facts.contains(Bonds.markFact(m, sheet.life))) continue;
                n.facts.add(Bonds.markFact(m, sheet.life));
                String text = switch (m) {
                    case Bonds.TRUSTED -> shareArt(sheet, n);
                    case Bonds.CLOSE -> {
                        if (openQuest(sheet, n) == null && !n.facts.contains("quest_done:" + sheet.life)) n.quest = makeQuest(world, state, sheet, n);
                        Bonds.Quest q = openQuest(sheet, n);
                        yield q == null ? n.name + " trusts you with their worries now, and will warn you of trouble."
                                : questStory(n, q) + " (Quest: " + questLine(q) + ") They'll warn you of ambushes and betrayers from now on.";
                    }
                    case Bonds.BONDED -> n.name + " would follow you into a secret realm now, and fights harder when you're hurt.";
                    default -> sworn(state, sheet, n);
                };
                scenes.add(scene(life, day, "COMPANION", Map.of("mark", m, "npc", n.id), text));
            }
        }
    }

    /** Trusted: it shares its art, once: the next volume of its manual (up to what its own realm knows). */
    private String shareArt(CharacterSheet sheet, Npc n) {
        if (n.art == null || !arts.isArt(n.art)) return n.name + " tells you the rumours of " + PlainText.label(n.region) + ".";
        int have = sheet.manuals.getOrDefault(n.art, 0);
        int knows = Math.max(1, Math.min(6, Realms.realm(Math.max(1, n.level))));
        String art = arts.get(n.art).name();
        if (have >= knows) return n.name + " talks " + art + " with you late into the night. You knew it all already, but the trust is new.";
        sheet.manuals.put(n.art, have + 1);
        return n.name + " trusts you with their art: you have the " + art + " manual, volume " + (have + 1) + ".";
    }

    /** Sworn: a Dao companion if of the opposite sex and willing (one at a time), else a sworn sibling. */
    private String sworn(WorldState state, CharacterSheet sheet, Npc n) {
        boolean taken = state.npcs.stream().anyMatch(x -> x != n && x.alive && x.facts.contains(Bonds.daoFact(sheet.life)));
        if (!taken && Bonds.willingDao(n, sheet.gender)) {
            n.facts.add(Bonds.daoFact(sheet.life));
            return "Under the open sky, " + n.name + " takes your hands. From today you walk the Dao together: Dao companions. "
                    + "(Meditating together: +" + Math.round(100 * Bonds.DAO_BONUS) + "% cultivation.)";
        }
        n.facts.add(Bonds.siblingFact(sheet.life));
        return n.name + " pours two cups of wine and offers you one. Sworn siblings, in this life and whatever comes after. "
                + "(Meditating together: +" + Math.round(100 * Bonds.SIBLING_BONUS) + "% cultivation.)";
    }

    /** A personal quest from its goal: materials of its tier, a journey, or a foe one level above it. */
    private Bonds.Quest makeQuest(DtXxWorld world, WorldState state, CharacterSheet sheet, Npc n) {
        Rng rng = rng(world, state);
        int tier = Math.max(1, Math.min(6, Realms.realm(Math.max(1, n.level))));
        List<String> where = regions().regions().stream().filter(r -> r.tier() <= Math.max(1, tier) && !r.id().equals(sheet.region))
                .map(RegionCatalog.Region::id).toList();
        List<String> mats = items.catalog().items().stream().filter(d -> d.kind() == ItemCatalog.Kind.MATERIAL && d.tierOrOne() == tier
                && !d.id().endsWith("beast_core")).map(ItemCatalog.ItemDef::id).toList();
        String foe = names.name(rng.chance(0.5) ? "male" : "female", rng);
        return Bonds.quest(n, sheet.life, where, mats, foe, Math.min(Realms.MAX_LEVEL, Math.max(1, n.level + 1)), rng);
    }

    private static String questLine(Bonds.Quest q) {
        return switch (q.kind) {
            case GATHER -> "bring " + q.count + " " + PlainText.itemName(q.item);
            case JOURNEY -> "travel together to " + PlainText.label(q.region);
            case HUNT -> "face " + q.foe + " in " + PlainText.label(q.region);
        };
    }

    private static String questStory(Npc n, Bonds.Quest q) {
        String goal = n.goal == null ? "find my own way" : n.goal;
        String ask = switch (q.kind) {
            case GATHER -> "For that I need " + q.count + " " + PlainText.itemName(q.item) + ". Will you help me find them?";
            case JOURNEY -> "It starts in " + PlainText.label(q.region) + ". Come with me there.";
            case HUNT -> q.foe + " stands in my way, in " + PlainText.label(q.region) + ". Help me face them.";
        };
        return n.name + " speaks of it at last: \"I've never told you why I cultivate. I mean to " + goal + ". " + ask + "\"";
    }

    private static boolean questReady(CharacterSheet sheet, Bonds.Quest q) {
        if (q.kind == Bonds.QuestKind.GATHER) return held(sheet, q.item) >= q.count;
        return q.region != null && q.region.equals(sheet.region);
    }

    /** How many of an item the character holds, any grade. */
    private static int held(CharacterSheet sheet, String id) {
        int n = 0;
        for (var e : sheet.items.entrySet()) if (e.getKey().equals(id) || e.getKey().startsWith(id + "@")) n += e.getValue();
        return n;
    }

    /** A gift to a companion: one item from your pack, +2 to +10 affinity by its worth to them. */
    private DtXxScene gift(DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id, String key) {
        Npc n = npcOrBad(state, id);
        if (sheet.companions.stream().noneMatch(c -> c.npcId == n.id)) throw bad("Give gifts to those who travel with you.");
        if (key == null) throw bad("Give what?");
        String have = sheet.items.containsKey(key) && sheet.items.get(key) > 0 ? key
                : sheet.items.keySet().stream().filter(k -> k.startsWith(key + "@") && sheet.items.get(k) > 0).findFirst().orElse(null);
        if (have == null) throw bad("You don't have that.");
        if (sheet.equipped.containsValue(have) && sheet.items.get(have) <= 1) throw bad("Take it off first.");
        ItemCatalog.ItemDef def = items.catalog().find(have);
        if (def == null) throw bad("That can't be given.");
        long price = items.price(def, ItemCatalog.gradeOf(have), 1);
        sheet.addItem(have, -1);
        int gain = Bonds.giftGain(price, Encounters.stonesPerDay(Math.max(1, n.level)));
        Bonds.move(n, gain);
        return scene(life, day, "COMPANION", Map.of("gift", n.id, "item", have, "affinity", gain), n.name + " accepts the "
                + PlainText.itemName(have) + ". (Affinity +" + gain + ", now " + NpcTicks.affinity(n) + ".)");
    }

    /** Doing a companion's personal quest: hand over the materials, finish the journey there, or face its foe. */
    private int companionQuest(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day, String id,
                               List<DtXxScene> scenes) {
        Npc n = npcOrBad(state, id);
        if (sheet.companions.stream().noneMatch(c -> c.npcId == n.id)) throw bad(n.name + " isn't travelling with you.");
        Bonds.Quest q = openQuest(sheet, n);
        if (q == null) throw bad(n.name + " hasn't asked anything of you.");
        if (!questReady(sheet, q)) throw bad("Not yet: " + questLine(q) + ".");
        switch (q.kind) {
            case GATHER -> {
                int left = q.count;
                for (String k : List.copyOf(sheet.items.keySet())) {
                    if (left <= 0) break;
                    if (!k.equals(q.item) && !k.startsWith(q.item + "@")) continue;
                    int take = Math.min(left, sheet.items.getOrDefault(k, 0));
                    sheet.addItem(k, -take);
                    left -= take;
                }
                completeQuest(life, sheet, n, day, scenes);
            }
            case JOURNEY -> {
                day += 3;
                completeQuest(life, sheet, n, day, scenes);
            }
            case HUNT -> {
                Rng rng = rng(world, state);
                String art = rng.pick(List.of("sword", "saber", "fist", "fire", "thunder", "spear", "shadow", "blood"));
                OpenFight fight = Encounters.openDuel(sheet, sheet.region, q.foe, Encounters.npcSpec(q.foe, art, q.foeLevel), q.foeLevel,
                        fightSeed(world, state), day);
                fight.questNpc = n.id;
                scenes.add(scene(life, day, "COMPANION", Map.of("questFight", n.id), "You find " + q.foe + ". " + n.name
                        + " steps up beside you: \"This is the one.\""));
                return startFight(world, life, state, sheet, day, fight, scenes);
            }
        }
        return day;
    }

    private void completeQuest(DtXxLife life, CharacterSheet sheet, Npc n, int day, List<DtXxScene> scenes) {
        n.quest.done = true;
        n.facts.add("quest_done:" + sheet.life);
        Bonds.move(n, Bonds.QUEST_DONE);
        int tier = Math.max(1, Math.min(6, Realms.realm(Math.max(1, n.level))));
        long reward = Math.round(5 * Items.tierD(tier));
        sheet.stones += reward;
        scenes.add(scene(life, day, "COMPANION", Map.of("questDone", n.id, "stones", reward), n.name + " is quiet for a long time, then bows "
                + "to you, deep. \"I won't forget this.\" They press " + reward + " spirit stones on you. (Affinity +" + Bonds.QUEST_DONE
                + ", now " + NpcTicks.affinity(n) + ".)"));
    }

    /** On death: a living Dao companion or sworn sibling becomes a past-life connection that meets the next life at affinity 50. */
    private void pastBonds(WorldState state, int life) {
        for (Npc n : state.npcs) {
            if (!n.alive || !(n.facts.contains(Bonds.daoFact(life)) || n.facts.contains(Bonds.siblingFact(life)))) continue;
            n.facts.add("past_bond");
            n.coldStage = 0;
            n.quest = null;
            Bonds.setAffinity(n, 50);
        }
    }

    // ---- Soul-binding (09-items-and-equipment.md) ----

    /** Whether the character has an item, carried or worn. */
    private static boolean holds(CharacterSheet sheet, String key) {
        return sheet.itemCount(key) > 0 || sheet.equipped.containsValue(key);
    }

    /** BIND: blood-refines a piece of gear to you, a day and 10 days' income at its tier. */
    private int bind(DtXxLife life, CharacterSheet sheet, int day, String key, List<DtXxScene> scenes) {
        if (key == null || !holds(sheet, key)) throw bad("You don't have that.");
        ItemCatalog.ItemDef def = items.catalog().item(key);
        if (Items.slotOf(def) == null) throw bad("Only gear can be soul-bound.");
        if (sheet.bound.contains(key)) throw bad("It's bound to you already.");
        long cost = Math.max(1, Math.round(10 * Items.tierD(def.tierOrOne())));
        if (sheet.stones < cost) throw bad("Binding it takes " + cost + " spirit stones; you have " + sheet.stones + ".");
        sheet.stones -= cost;
        sheet.bound.add(key);
        scenes.add(scene(life, day + 1, "ITEM", Map.of("bound", key, "stones", cost), "You cut your palm and let the blood soak into the "
                + PlainText.itemName(key) + " for a day and a night (" + cost + " stones of refining). It's part of you now: no one takes it from you."));
        return day + 1;
    }

    private int unbind(DtXxLife life, CharacterSheet sheet, int day, String key, List<DtXxScene> scenes) {
        if (key == null || !sheet.bound.remove(key)) throw bad("That isn't bound to you.");
        scenes.add(scene(life, day + 1, "ITEM", Map.of("unbound", key), "A day of quiet work draws your blood back out of the "
                + PlainText.itemName(key) + ". It's only a thing again."));
        return day + 1;
    }

    /**
     * REFINE_BOUND: a Craft crafter raises a bound piece one grade (up to Peak) with its recipe's materials
     * and fuel. Its tier stays, its bonus stays; it takes the recipe's days.
     */
    private int refineBound(DtXxLife life, CharacterSheet sheet, int day, String key, List<DtXxScene> scenes) {
        if (key == null || !sheet.bound.contains(key)) throw bad("Only soul-bound gear can be refined.");
        ItemCatalog.ItemDef def = items.catalog().item(key);
        ItemCatalog.Grade grade = ItemCatalog.gradeOf(key);
        if (grade == ItemCatalog.Grade.PEAK) throw bad("It's at Peak already.");
        if (Jobs.maxTier(Jobs.level(sheet, Jobs.CRAFT)) < def.tierOrOne()) {
            int need = def.tierOrOne() <= 4 ? 2 * def.tierOrOne() - 1 : def.tierOrOne() == 5 ? 9 : 10;
            throw bad("Raising a tier " + def.tierOrOne() + " piece takes Craft Lv " + need + ".");
        }
        var recipe = crafting.recipeFor(def.id());
        if (recipe == null) throw bad("No forge knows how to work that.");
        // The materials: the recipe's, any grade (the lowest first, so the good ones are kept)
        for (var m : recipe.materials().entrySet()) {
            int have = 0;
            for (ItemCatalog.Grade g : ItemCatalog.Grade.values()) have += sheet.itemCount(m.getKey() + "@" + g.name());
            if (have < m.getValue()) throw bad("It needs " + m.getValue() + " " + items.catalog().item(m.getKey()).name() + "; you have " + have + ".");
        }
        long fuel = Math.max(1, Math.round(Items.tierD(def.tierOrOne()) * 0.5));
        if (sheet.stones < fuel) throw bad("The forge needs " + fuel + " spirit stones of fuel.");
        for (var m : recipe.materials().entrySet()) {
            int left = m.getValue();
            for (ItemCatalog.Grade g : ItemCatalog.Grade.values()) {
                String mk = m.getKey() + "@" + g.name();
                int take = Math.min(left, sheet.itemCount(mk));
                sheet.addItem(mk, -take);
                left -= take;
            }
        }
        sheet.stones -= fuel;
        String bonus = ItemCatalog.bonusOf(key);
        String next = def.id() + "@" + ItemCatalog.Grade.values()[grade.ordinal() + 1].name() + (bonus == null ? "" : "~" + bonus);
        // Swap the piece where it is, carried or worn, and keep it bound
        if (sheet.equipped.containsValue(key)) {
            sheet.equipped.replaceAll((slot, k) -> k.equals(key) ? next : k);
        } else {
            sheet.addItem(key, -1);
            sheet.addItem(next, 1);
        }
        sheet.bound.remove(key);
        sheet.bound.add(next);
        Spirits.Spirit spirit = Spirits.of(sheet.spirits, key);
        if (spirit != null) spirit.item = next;
        if (sheet.made.containsKey(key)) {
            sheet.made.merge(key, -1, Integer::sum);
            sheet.made.merge(next, 1, Integer::sum);
        }
        int days = 2 + def.tierOrOne();
        scenes.add(scene(life, day + days, "CRAFT", Map.of("refined", next), "You work the " + PlainText.itemName(key) + " at the forge for "
                + PlainText.span(days) + ". It comes out " + PlainText.label(ItemCatalog.gradeOf(next).name()) + ", and still yours."));
        return day + days;
    }

    // ---- The loadout (30-engine-switch.md: v0.5 arts have no forks; a fight takes 8 battle skills) ----

    /** CHOOSE_FORK: the v0.5 arts have no forks (every level gives its reward). */
    private DtXxScene chooseFork(DtXxLife life, CharacterSheet sheet, int day, ActionRequest request) {
        throw bad("The arts have no forks any more: every level gives its own reward.");
    }

    /** A skill's key: {@code art:skill} (arts share skill ids: Fire and Corpse both have "palm"). */
    static String skillKey(ArtCatalog.ArtDef art, ArtCatalog.ArtSkill skill) {
        return art.id() + ":" + skill.id();
    }

    /** The battle skills the character has learned, as keys, highest level first (Grasping Dead-like upgrades aside). */
    private List<String> learnedSkills(CharacterSheet sheet) {
        List<String[]> found = new ArrayList<>();
        for (ArtCatalog.ArtDef art : arts.all()) {
            int level = sheet.level(art.id());
            if (level <= 0) continue;
            for (ArtCatalog.ArtSkill sk : art.skillsAt(level)) if (sk.battle()) found.add(new String[] {skillKey(art, sk), String.valueOf(sk.level())});
        }
        found.sort((a, b) -> Integer.compare(Integer.parseInt(b[1]), Integer.parseInt(a[1])));
        return found.stream().map(x -> x[0]).toList();
    }

    /** The skills taken into fights, packed (no gaps): the chosen loadout, or the 8 highest-level learned ones. */
    private List<String> fightLoadout(CharacterSheet sheet) {
        return loadoutSlots(sheet).stream().filter(k -> !k.isEmpty()).toList();
    }

    /**
     * The loadout by slot: slot i holds a skill key, or "" when the player left it empty (a skill no longer learned
     * leaves its slot empty too). Without a choice, the 8 highest-level learned skills fill slots 1 on.
     */
    private List<String> loadoutSlots(CharacterSheet sheet) {
        List<String> learned = learnedSkills(sheet);
        if (sheet.loadout != null) {
            List<String> kept = sheet.loadout.stream().map(k -> k != null && learned.contains(k) ? k : "").toList();
            int last = kept.size() - 1;
            while (last >= 0 && kept.get(last).isEmpty()) last--;
            if (last >= 0) return kept.subList(0, last + 1);
        }
        return learned.stream().limit(com.cerouno.mythrift.games.xianxia.battle5.MultiKit.LOADOUT).toList();
    }

    private String skillName(String key) {
        ArtCatalog.ArtDef art = arts.artOfSkill(key);
        ArtCatalog.ArtSkill sk = art == null ? null : art.skill(key.substring(key.indexOf(':') + 1));
        return sk == null ? key : sk.name();
    }

    /**
     * SET_LOADOUT: the 8 slots in order, each a learned battle skill ({@code art:skill}) or empty (null or ""), so a
     * skill can sit in slot 6 with 4 and 5 left open; none (or every slot empty) lets the game choose.
     */
    private DtXxScene setLoadout(DtXxLife life, CharacterSheet sheet, int day, List<String> skills) {
        int slots = com.cerouno.mythrift.games.xianxia.battle5.MultiKit.LOADOUT;
        List<String> wanted = new ArrayList<>();
        if (skills != null) {
            List<String> learned = learnedSkills(sheet);
            for (String key : skills) {
                if (key == null || key.isBlank() || wanted.contains(key)) {
                    wanted.add("");
                    continue;
                }
                if (!learned.contains(key)) throw bad(skillName(key) + " isn't yours to use yet.");
                wanted.add(key);
            }
        }
        while (!wanted.isEmpty() && wanted.getLast().isEmpty()) wanted.removeLast();
        if (wanted.isEmpty()) {
            sheet.loadout = null;
            return scene(life, day, "LOADOUT", Map.of("auto", true), "You'll let your instincts choose your techniques.");
        }
        if (wanted.size() > slots) throw bad("There are only " + slots + " slots for techniques.");
        sheet.loadout = wanted;
        List<String> chosen = wanted.stream().filter(k -> !k.isEmpty()).toList();
        return scene(life, day, "LOADOUT", Map.of("skills", wanted), "You settle on " + chosen.size() + " techniques: "
                + String.join(", ", chosen.stream().map(this::skillName).toList()) + ".");
    }

    private SkillView skillView(ArtCatalog.ArtDef art, ArtCatalog.ArtSkill sk, int level, java.util.Set<String> equipped) {
        String cost = sk.ap() + " AP" + (sk.cooldown() > 0 ? ", cooldown " + sk.cooldown() : "");
        return new SkillView(skillKey(art, sk), sk.name(), sk.level(), sk.kind(), cost, sk.effect(), null,
                level >= sk.level(), equipped.contains(skillKey(art, sk)));
    }

    private List<ArtLevelView> levelViews(ArtCatalog.ArtDef art, int level) {
        return art.levels().stream().map(l -> new ArtLevelView(l.level(), l.type(), l.text(), level >= l.level())).toList();
    }

    /** The character's arts, skills and loadout, for the Inventory tab. */
    private Skillbook skillbook(CharacterSheet sheet) {
        java.util.Set<String> equipped = new java.util.LinkedHashSet<>(fightLoadout(sheet));
        List<ArtSkills> list = new ArrayList<>();
        for (ArtCatalog.ArtDef art : arts.all()) {
            int level = sheet.level(art.id());
            if (level <= 0 && sheet.manuals.getOrDefault(art.id(), 0) <= 0) continue;
            List<SkillView> skills = art.skills().stream().filter(ArtCatalog.ArtSkill::battle)
                    .map(sk -> skillView(art, sk, level, equipped)).toList();
            list.add(new ArtSkills(art.id(), art.name(), level, skills, null, null, levelViews(art, level)));
        }
        WorldState st = currentState.get();
        List<CodexEntry> codex = new ArrayList<>();
        if (st != null) {
            for (String key : st.codex) {
                ArtCatalog.ArtDef art = arts.artOfSkill(key);
                ArtCatalog.ArtSkill sk = art == null ? null : art.skill(key.substring(key.indexOf(':') + 1));
                if (sk != null) codex.add(new CodexEntry(key, sk.name(), art.name(), sk.level(), null, sk.effect()));
            }
        }
        return new Skillbook(com.cerouno.mythrift.games.xianxia.battle5.MultiKit.LOADOUT, sheet.loadout == null,
                loadoutSlots(sheet), list, codex);
    }

    @Override
    public ArtPreview art(Long userId, Long worldId, String artId) {
        DtXxWorld world = owned(userId, worldId);
        ArtCatalog.ArtDef art = arts.find(artId);
        if (art == null) throw new IllegalArgumentException("There's no such art.");
        CharacterSheet sheet = lifeRepository.findFirstByWorldIdOrderByNumberDesc(world.getId())
                .filter(l -> "ALIVE".equals(l.getStatus())).map(this::sheet).orElse(null);
        int level = sheet == null ? 0 : sheet.level(artId);
        int volumes = sheet == null ? 0 : sheet.manuals.getOrDefault(artId, 0);
        java.util.Set<String> equipped = sheet == null ? java.util.Set.of() : new java.util.LinkedHashSet<>(fightLoadout(sheet));
        List<SkillView> skills = art.skills().stream().filter(ArtCatalog.ArtSkill::battle).map(sk -> skillView(art, sk, level, equipped)).toList();
        boolean qi = Realms.QI.equals(art.root());
        return new ArtPreview(artId, art.name(), qi ? "Qi" : "Body", PlainText.label(art.attack()),
                art.element() == null ? null : PlainText.label(art.element().name()), art.role(), art.mechanic(), level, volumes, skills,
                List.of(), Map.of(), levelViews(art, level));
    }

    private Map<String, BranchInfo> branchInfo(CharacterSheet sheet) {
        java.util.Set<String> ids = new java.util.LinkedHashSet<>(sheet.manuals.keySet());
        sheet.levels.keySet().stream().filter(id -> !id.equals(Realms.QI) && !id.equals(Realms.BODY)).forEach(ids::add);
        Map<String, BranchInfo> out = new LinkedHashMap<>();
        for (String id : ids) {
            ArtCatalog.ArtDef def = arts.find(id);
            if (def == null) continue;
            boolean qi = Realms.QI.equals(def.root());
            String rootName = qi ? "Qi Refining" : "Body Refining";
            int level = sheet.level(id);
            int cap = Cultivation.branchCap(sheet, def);
            int free = Cultivation.branchPoints(sheet, def.root()) - Cultivation.heldBackArts(sheet, def.root());
            String blocked = null;
            if (free <= 0) {
                blocked = "No " + (qi ? "Qi" : "Body") + " branch points: they come from " + rootName + " layers";
            } else if (level >= cap) {
                int volumeCap = 10 * sheet.manuals.getOrDefault(id, 0);
                blocked = level >= sheet.level(def.root()) ? "Can't pass " + rootName + " (Lv " + sheet.level(def.root()) + "): raise it first"
                        : level >= volumeCap ? "Needs the manual's next volume"
                        : "Lv 30 is the limit without its element's spirit root";
            }
            out.put(id, new BranchInfo(def.name(), qi ? "QI" : "BODY", level, cap, blocked));
        }
        return out;
    }

    /** The stats before the injury's penalty, while injured; null when healthy (they'd equal the stats). */
    private Map<Attribute, Integer> baseStats(CharacterSheet sheet, int day) {
        if (!sheet.injuredOn(day)) return null;
        Stats base = Cultivation.stats(sheet, false);
        Map<Attribute, Integer> out = new EnumMap<>(Attribute.class);
        for (Attribute stat : Attribute.values()) out.put(stat, base.get(stat));
        return out;
    }

    /**
     * Where a manual the character doesn't have yet can be had, anywhere on the map: shops (first volumes, for stones)
     * and sect treasuries (volume 1 free to members). "Riverbend Market, Riverbend Town: Fist Arts, Sword".
     */
    private List<String> manualSources(CharacterSheet sheet) {
        List<String> out = new ArrayList<>();
        for (ShopCatalog.Shop shop : shops().all()) {
            List<String> names = shops().stock(shop.id()).stream()
                    .filter(o -> o.item().kind() == ItemCatalog.Kind.MANUAL)
                    .filter(o -> sheet.manuals.getOrDefault(o.item().branch(), 0) < 1)
                    .filter(o -> shop.volumeCap() >= 1)
                    .map(o -> PlainText.label(o.item().branch())).distinct().toList();
            if (!names.isEmpty()) {
                out.add(shop.name() + ", " + regionName(shop.region()) + ": " + String.join(", ", names));
            }
        }
        for (Sects.Sect sect : sects().all()) {
            List<String> names = sect.treasury().stream().filter(t -> t.manual() != null)
                    .filter(t -> sheet.manuals.getOrDefault(t.manual(), 0) < 1)
                    .map(t -> PlainText.label(t.manual())).distinct().toList();
            if (names.isEmpty()) continue;
            String who = sect.id().equals(sheet.sect) ? "yours, volume 1 free" : "members only";
            out.add(sect.name() + " treasury, " + regionName(sect.region()) + " (" + who + "): " + String.join(", ", names));
        }
        return out;
    }

    private String regionName(String id) {
        return regions().has(id) ? regions().region(id).name() : PlainText.label(id);
    }

    /** Resistances in percent (02-stats.md, Resistances): what the character's arts give, by status and element. */
    private Map<String, Integer> resistances(CharacterSheet sheet) {
        com.cerouno.mythrift.games.xianxia.battle5.Fighter me = LiveFights.fighter(playerSpec(sheet, currentDay.get() == null ? 0 : currentDay.get()), 0);
        com.cerouno.mythrift.games.xianxia.battle5.Fight probe = new com.cerouno.mythrift.games.xianxia.battle5.Fight(List.of(me), 0, false);
        me.kit.setup(probe, me);
        Map<String, Integer> out = new LinkedHashMap<>();
        out.put("PARALYZE", (int) Math.round(100 * me.paralyzeRes));
        out.put("KNOCKDOWN", (int) Math.round(100 * me.knockdownRes));
        out.put("STUN", (int) Math.round(100 * me.stunRes));
        out.put("BLEED", (int) Math.round(100 * me.bleedRes));
        out.put("SLOW", (int) Math.round(100 * me.slowRes));
        me.res.forEach((type, v) -> {
            if (v != 0) out.put(type.name(), (int) Math.round(100 * v));
        });
        return out;
    }

    // ---- The starting kit: a manual and a weapon of the player's choice ----

    /** The side a starting option begins on: its origin's, but Body when a Qi origin has no spirit root (Cultivation.newLife). */
    private String startRoot(StartingOption option) {
        String root = origins.origin(option.origin()).startRoot();
        return root.equals(Realms.QI) && option.spiritRoots().isEmpty() ? Realms.BODY : root;
    }

    /** The arts a new life may take a first manual of: every art a player can learn. */
    private List<ArtCatalog.ArtDef> kitArts() {
        return arts.all();
    }

    /**
     * The weapons a new life may start with: the tier 1 weapons the 11 arts fight with (a saber, a spear, fist wraps,
     * needles as Shadow's dagger, a ring-blade) and the foci of the Qi arts (30-engine-switch.md, stage 3). Swords, staves,
     * bows and shields wait for their arts.
     */
    static final java.util.Set<String> KIT_WEAPON_TYPES = java.util.Set.of("SABER", "SPEAR", "FIST", "DAGGER", "BLADE", "FOCUS");

    private List<ItemCatalog.ItemDef> kitWeapons() {
        return items.catalog().items().stream().filter(d -> (d.kind() == ItemCatalog.Kind.WEAPON || d.kind() == ItemCatalog.Kind.FOCUS)
                && d.tierOrOne() == 1 && d.weapon() != null && KIT_WEAPON_TYPES.contains(d.weapon())).toList();
    }

    private StartingKit startingKit(WorldState state) {
        if (state.pendingOptions == null || state.pendingOptions.isEmpty()) return null;
        Map<String, String> roots = new LinkedHashMap<>();
        for (StartingOption o : state.pendingOptions) roots.put(o.key(), startRoot(o));
        return new StartingKit(roots,
                kitArts().stream().map(b -> new KitArt(b.id(), b.name(), b.root(), b.role(), b.mechanic())).toList(),
                kitWeapons().stream().map(d -> new KitWeapon(d.id(), d.name(),
                        d.adds() == null ? List.<String>of() : d.adds(), items.describe(d, ItemCatalog.Grade.LOW))).toList());
    }

    /**
     * Gives a new life the manual (volume 1) and the weapon (Low grade, in hand) the player chose. The manual's art must be
     * on the side the life starts on, so its first art point can go into it.
     */
    /**
     * A life that chose no weapon and whose origin gave none starts with a plain one of its side: a tier-1 Low focus for
     * Qi Refining, a blade for Body Refining (fix, 17 November 2026: a fresh life fought unarmed and lost nearly every
     * fight). The player still picks their own on the start screen.
     */
    private void plainStartingWeapon(CharacterSheet sheet) {
        if (sheet.equipped.containsKey(Items.WEAPON)) return;
        boolean qi = sheet.level(Realms.QI) >= sheet.level(Realms.BODY);
        String want = qi ? "FOCUS" : "BLADE";
        ItemCatalog.ItemDef def = kitWeapons().stream().filter(d -> want.equals(String.valueOf(d.weapon()))).findFirst()
                .orElse(kitWeapons().stream().filter(d -> qi == (d.kind() == ItemCatalog.Kind.FOCUS)).findFirst().orElse(null));
        if (def == null) return;
        String key = def.id() + "@" + ItemCatalog.Grade.LOW.name();
        if (items.catalog().find(key) == null) key = def.id();
        sheet.addItem(key, 1);
        items.equip(sheet, key);
    }

    private void startingKit(CharacterSheet sheet, String art, String weapon) {
        if (art != null && !art.isBlank()) {
            ArtCatalog.ArtDef def = kitArts().stream().filter(b -> b.id().equals(art)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("There's no manual of that art to start with."));
            String side = sheet.level(Realms.QI) > 0 ? Realms.QI : Realms.BODY;
            if (!def.root().equals(side)) {
                throw new IllegalStateException(def.name() + " is a " + (side.equals(Realms.QI) ? "Martial" : "Qi")
                        + " art; this life starts on the other side. Pick an art of its own side.");
            }
            sheet.manuals.merge(art, 1, Math::max);
        }
        if (weapon != null && !weapon.isBlank()) {
            ItemCatalog.ItemDef def = kitWeapons().stream().filter(d -> d.id().equals(weapon)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("That weapon isn't one to start with."));
            String key = def.id() + "@" + ItemCatalog.Grade.LOW.name();
            if (items.catalog().find(key) == null) key = def.id();
            sheet.addItem(key, 1);
            items.equip(sheet, key);
        }
    }

    private RootView rootView(CharacterSheet sheet, String root, Stats stats, int day) {
        int level = sheet.level(root);
        boolean ready = Cultivation.breakthroughReady(sheet, root);
        String item = ready ? Cultivation.bestBreakthroughItem(sheet, root) : null;
        Integer chance = ready ? Cultivation.chance(sheet, root, item, stats, cavePlace(sheet), protector(sheet)).total() : null;
        return new RootView(root, level, Realms.realm(level), PlainText.realmName(root, level), sheet.progressOf(root),
                level >= Realms.MAX_LEVEL ? 0 : Cultivation.layerCost(level + 1), Cultivation.perCycle(level),
                Cultivation.daysPerCycle(level), Cultivation.speed(sheet, root), ready, item, chance,
                Math.max(0, Cultivation.branchPoints(sheet, root) - Cultivation.heldBackArts(sheet, root)),
                ready && Realms.realm(level) >= Cultivation.HIGHEST_BREAKTHROUGH_WITHOUT_TRIBULATION
                        ? Cultivation.tribulationBolts(Realms.realm(level) + 1) : null,
                Cultivation.stonesPerDay(level) * Cultivation.daysPerCycle(level), previews(sheet, root, day));
    }

    // ---- Seclusion: what meditation costs in the world (the meditation preview and the seclusion report) ----

    /** A meditation this long or longer ends with a seclusion report. */
    static final int SECLUSION_REPORT_DAYS = 180;

    /** The place's speed for meditation here: a sect's cave, a gathering array, a spirit vein, or the open (x1). */
    private double meditationPlace(CharacterSheet sheet, WorldState state, int day) {
        double place = sects().atSect(sheet) ? sects().sect(sheet.sect).cave() : day < sheet.gatherUntil ? 1.2 : 1;
        if (!sects().atSect(sheet) && regionOpen(state, sheet, sheet.region)
                && state.sites.stream().anyMatch(x -> x.kind == Sites.Kind.SPIRIT_VEIN && x.region.equals(sheet.region))) {
            place = Math.max(place, Sites.SPIRIT_VEIN);
        }
        // Your own abode: its vein's speed, no rent (29-abodes-founding-and-lords.md)
        if (atAbode(sheet)) place = Math.max(place, Abodes.meditation(sheet.abode));
        // Meditating beside your Dao companion (+20%) or a sworn sibling (+10%)
        return place * (1 + Bonds.meditationBonus(party(state, sheet), sheet.life));
    }

    /**
     * The meditation buttons' costs: one layer, to the realm's peak, and about a year, each worked out by meditating a
     * copy of the character. None while a breakthrough waits (meditation would stop at once).
     */
    private List<MeditationPreview> previews(CharacterSheet sheet, String root, int day) {
        WorldState state = currentState.get();
        if (state == null || Cultivation.breakthroughReady(sheet, root) || sheet.level(root) >= Realms.MAX_LEVEL) return List.of();
        double place = meditationPlace(sheet, state, day);
        int yearCycles = Math.max(1, Math.round(Cultivation.DAYS_PER_YEAR / (float) Cultivation.daysPerCycle(sheet.level(root))));
        List<MeditationPreview> out = new ArrayList<>();
        for (Cultivation.Until until : List.of(Cultivation.Until.LAYER, Cultivation.Until.BREAKTHROUGH, Cultivation.Until.CYCLES)) {
            double cycles = until == Cultivation.Until.CYCLES ? yearCycles : 0;
            CharacterSheet copy = json.readValue(write(sheet), CharacterSheet.class);
            Cultivation.Meditation m;
            try {
                m = Cultivation.meditate(copy, root, until, cycles, day, place);
            } catch (RuntimeException e) {
                continue;
            }
            int to = day + m.days();
            int left = Math.max(1, Cultivation.deathDay(sheet) - day);
            List<String> other = new ArrayList<>();
            for (Sects.Active a : sheet.missions) {
                if (a.deadline() < day || a.deadline() >= to) continue;
                Sects.Mission mission = sects().mission(sheet.sect, a.id());
                other.add("Your mission" + (mission == null ? "" : " \"" + mission.title() + "\"") + " fails: it's due in "
                        + PlainText.span(Math.max(1, a.deadline() - day)) + ".");
            }
            int contests = sheet.sect == null ? 0 : contestsBetween(day, to);
            if (contests > 0) other.add(contests == 1 ? "You miss your sect's contest." : "You miss " + contests + " of your sect's contests.");
            java.util.Set<Integer> companions = new java.util.HashSet<>();
            sheet.companions.forEach(c -> companions.add(c.npcId));
            List<String> warnings = Seclusion.warnings(Seclusion.realmsClosing(secretRealms.all(), state.flags, sheet, day, to),
                    Seclusion.passings(state.npcs, companions, day, to), other, day);
            out.add(new MeditationPreview(until.name(), cycles, m.days(), m.toLevel(), Cultivation.age(sheet, to),
                    Cultivation.lifespanYears(sheet), (int) Math.round(100.0 * m.days() / left), m.stop() == Cultivation.Stop.OLD_AGE,
                    m.stonesUsed(), m.slowDays(), warnings));
        }
        return out;
    }

    /** Sect contests (the first 10 days of every third year) that end inside (from, to]. */
    private static int contestsBetween(int from, int to) {
        int count = 0;
        for (int year = from / Cultivation.DAYS_PER_YEAR; year <= to / Cultivation.DAYS_PER_YEAR; year++) {
            int end = year * Cultivation.DAYS_PER_YEAR + CONTEST_DAYS;
            if (year % CONTEST_EVERY == 0 && end > from && end <= to) count++;
        }
        return count;
    }

    /** What a long seclusion cost: the age you come out at, and what the world did while you sat. */
    private String seclusionReport(DtXxLife life, WorldState state, CharacterSheet sheet, int from, int to, List<String> news) {
        int age = Cultivation.age(sheet, to);
        int lifespan = Cultivation.lifespanYears(sheet);
        int left = Math.max(0, lifespan - age);
        StringBuilder text = new StringBuilder("After " + PlainText.span(to - from) + " in seclusion you open your eyes, "
                + age + " years old. " + (left == 1 ? "One year" : left + " years") + " of your " + lifespan + " remain.");
        List<String> lines = new ArrayList<>();
        for (String line : news) lines.add(line.replaceFirst("^News reaches you: ", ""));
        lines.addAll(Seclusion.missed(Seclusion.realmsClosing(secretRealms.all(), state.flags, sheet, from, to)));
        int contests = sheet.sect == null ? 0 : contestsBetween(from, to);
        if (contests > 0) lines.add(contests == 1 ? "Your sect held its contest without you." : "Your sect held " + contests + " contests without you.");
        int level = Encounters.playerLevel(sheet);
        for (Npc n : rivals(state, life)) {
            lines.add("Your rival " + n.name + " stands at " + Realms.stage(n.level)
                    + (n.level > level ? ", still ahead of you." : n.level < level ? ", behind you." : ", level with you."));
        }
        if (lines.isEmpty()) {
            text.append("\n\nThe world went on without you, quietly.");
        } else {
            text.append("\n\nWhile you sat:");
            for (String line : lines) text.append("\n· ").append(line);
        }
        return text.toString();
    }

    private CharacterSheet sheet(DtXxLife life) {
        CharacterSheet sheet = json.readValue(life.getCharacterJson(), CharacterSheet.class);
        // The crafting arts became jobs (17 November 2026): an old save's levels turn into job XP
        Jobs.migrate(sheet);
        currentSheet.set(sheet);
        return sheet;
    }

    /** Old worlds: NPCs, founded sects and kept insights that used a removed crafting art lose it (it became a job). */
    private static void migrateJobs(WorldState state) {
        for (Npc n : state.npcs) if (n.art != null && Jobs.OLD_ARTS.containsKey(n.art)) n.art = null;
        for (var s : state.ownSects) s.arts.removeIf(Jobs.OLD_ARTS::containsKey);
        if (state.insight != null && Jobs.OLD_ARTS.containsKey(state.insight.branch())) state.insight = null;
        state.insightOffer.removeIf(i -> Jobs.OLD_ARTS.containsKey(i.branch()));
    }

    private void save(DtXxLife life, CharacterSheet sheet) {
        life.setCharacterJson(write(sheet));
        lifeRepository.save(life);
    }

    private WorldState state(DtXxWorld world) {
        WorldState state = json.readValue(world.getStateJson(), WorldState.class);
        migrateJobs(state);
        currentDay.set(world.getDay());
        worldRegions.set(baseRegions.with(state.discovered, state.discoveredRoads));
        List<ShopCatalog.Shop> extraShops = new ArrayList<>(settlementShops(state));
        extraShops.addAll(auctionHouses(world.getDay()));
        worldShops.set(baseShops.with(extraShops));
        worldSects.set(baseSects().with(extraSects(state)).withHalls(regions()));
        currentState.set(state);
        return state;
    }

    private String write(Object value) {
        return json.writeValueAsString(value);
    }

    private static BusinessException bad(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }
}
