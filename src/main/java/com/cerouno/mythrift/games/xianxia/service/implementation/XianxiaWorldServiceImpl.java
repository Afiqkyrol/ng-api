package com.cerouno.mythrift.games.xianxia.service.implementation;

import com.cerouno.mythrift.core.entity.DtUser;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.core.repository.DtUserRepository;
import com.cerouno.mythrift.games.xianxia.battle.content.BranchDef;
import com.cerouno.mythrift.games.xianxia.battle.content.Content;
import com.cerouno.mythrift.games.xianxia.battle.engine.Rng;
import com.cerouno.mythrift.games.xianxia.battle.model.Realms;
import com.cerouno.mythrift.games.xianxia.battle.model.Stat;
import com.cerouno.mythrift.games.xianxia.battle.model.Stats;
import com.cerouno.mythrift.games.xianxia.dto.custom.XianxiaDtos.*;
import com.cerouno.mythrift.games.xianxia.entity.DtXxLife;
import com.cerouno.mythrift.games.xianxia.entity.DtXxScene;
import com.cerouno.mythrift.games.xianxia.entity.DtXxWorld;
import com.cerouno.mythrift.games.xianxia.repository.DtXxLifeRepository;
import com.cerouno.mythrift.games.xianxia.repository.DtXxSceneRepository;
import com.cerouno.mythrift.games.xianxia.repository.DtXxWorldRepository;
import com.cerouno.mythrift.games.xianxia.service.XianxiaWorldService;
import com.cerouno.mythrift.games.xianxia.world.life.CharacterSheet;
import com.cerouno.mythrift.games.xianxia.world.life.Cultivation;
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
    public static final String CONTENT_VER = "0.2";
    private static final int MAX_REST_DAYS = 3600;
    private static final int RECENT_SCENES = 5;

    private final DtXxWorldRepository worldRepository;
    private final DtXxLifeRepository lifeRepository;
    private final DtXxSceneRepository sceneRepository;
    private final DtUserRepository userRepository;
    private final Content content = Content.load();
    private final OriginCatalog origins = OriginCatalog.load();
    /** Saved JSON may come from an older version, so unknown fields are ignored here. */
    private final JsonMapper json = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    public XianxiaWorldServiceImpl(DtXxWorldRepository worldRepository, DtXxLifeRepository lifeRepository,
                                   DtXxSceneRepository sceneRepository, DtUserRepository userRepository) {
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
        world.setSeed(ThreadLocalRandom.current().nextLong());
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
        DtXxWorld world = owned(userId, worldId);
        sceneRepository.deleteAll(sceneRepository.findAllByLifeWorldId(worldId));
        lifeRepository.deleteAll(lifeRepository.findAllByWorldIdOrderByNumberAsc(worldId));
        worldRepository.delete(world);
    }

    // ---- Lives ----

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
        if (previous != null) world.setDay(world.getDay() + Cultivation.START_AGE * Cultivation.DAYS_PER_YEAR);
        String name = request.name() == null || request.name().isBlank() ? "Nameless" : request.name().trim();
        CharacterSheet sheet = Cultivation.newLife(option, origins, world.getDay(), name.length() > 40 ? name.substring(0, 40) : name);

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
        Cultivation.heal(sheet, day);
        List<DtXxScene> scenes = new ArrayList<>();

        try {
            switch (request.type()) {
                case "MEDITATE" -> {
                    String root = root(request.root());
                    Cultivation.Until until = request.until() == null ? Cultivation.Until.LAYER : Cultivation.Until.valueOf(request.until());
                    double cycles = request.cycles() == null ? 0 : request.cycles();
                    if (until == Cultivation.Until.CYCLES && (cycles <= 0 || cycles > 10_000)) throw bad("Meditate for 1 to 10,000 cycles.");
                    Cultivation.Meditation m = Cultivation.meditate(sheet, root, until, cycles, day, 1);
                    day += m.days();
                    Cultivation.heal(sheet, day);
                    scenes.add(scene(life, day, "MEDITATE", m, PlainText.meditation(m, sheet)));
                    if (m.stop() == Cultivation.Stop.OLD_AGE) scenes.add(die(world, life, state, sheet, day));
                }
                case "BREAKTHROUGH" -> {
                    String root = root(request.root());
                    Cultivation.Breakthrough b = Cultivation.breakthrough(sheet, root, day, rng(world, state), content);
                    day += 1;
                    scenes.add(scene(life, day, "BREAKTHROUGH", b, PlainText.breakthrough(b)));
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
                case "SET_FOCUS" -> {
                    Map<Stat, Integer> focus = new EnumMap<>(Stat.class);
                    if (request.focus() != null) request.focus().forEach((stat, weight) -> {
                        if (!stat.buyable()) throw bad("Dao Heart can't be bought with free points.");
                        if (weight != null && weight > 0) focus.put(stat, Math.min(weight, 10));
                    });
                    sheet.focus = focus;
                    scenes.add(scene(life, day, "FOCUS", focus, "Your stat focus is now " + (focus.isEmpty() ? "even." : focus + ".")));
                }
                case "SPEND_BRANCH_POINTS" -> {
                    if (request.branch() == null) throw bad("Which branch?");
                    int points = request.points() == null ? 1 : request.points();
                    int level = Cultivation.spendBranchPoints(sheet, request.branch(), points, content);
                    BranchDef branch = content.branch(request.branch());
                    scenes.add(scene(life, day, "BRANCH", Map.of("branch", branch.id(), "level", level),
                            branch.name() + " rises to Lv " + level + "."));
                }
                default -> throw bad("Unknown action " + request.type() + ".");
            }
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw bad(e.getMessage());
        }

        world.setDay(day);
        world.setStateJson(write(state));
        save(life, sheet);
        return new ActionResult(scenes.stream().map(this::sceneView).toList(), view(world, life));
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

    // ---- Helpers ----

    private DtXxScene die(DtXxWorld world, DtXxLife life, WorldState state, CharacterSheet sheet, int day) {
        life.setStatus("DEAD");
        life.setDiedDay(day);
        life.setCause("OLD_AGE");
        life.setMerit(Math.max(sheet.qi(), sheet.body()));
        state.pendingOptions = StartingOptions.rolled(origins, rng(world, state));
        return scene(life, day, "DEATH", Map.of("cause", "OLD_AGE"), PlainText.death(sheet, Cultivation.age(sheet, day)));
    }

    private DtXxWorld owned(Long userId, Long worldId) {
        if (worldId == null) throw bad("Which world?");
        return worldRepository.findByIdAndUserId(worldId, userId)
                .orElseThrow(() -> new BusinessException(HttpStatus.NOT_FOUND, "World not found."));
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
        return new SceneView(scene.getId(), scene.getDay(), PlainText.date(scene.getDay()), scene.getKind(), scene.getText());
    }

    private WorldView view(DtXxWorld world, DtXxLife life) {
        WorldState state = state(world);
        boolean alive = life != null && "ALIVE".equals(life.getStatus());
        CharacterView character = alive ? characterView(sheet(life), world.getDay()) : null;
        List<SceneView> recent = life == null ? List.of() : sceneRepository
                .findAllByLifeIdOrderByIdDesc(life.getId(), PageRequest.of(0, RECENT_SCENES)).map(this::sceneView).getContent();
        return new WorldView(world.getId(), world.getName(), world.getDay(), PlainText.date(world.getDay()), status(world, life),
                life == null ? 0 : life.getNumber(), alive ? List.of() : state.pendingOptions, character, recent);
    }

    private static String status(DtXxWorld world, DtXxLife life) {
        return life != null && "ALIVE".equals(life.getStatus()) ? "ALIVE" : "CHOOSING";
    }

    private CharacterView characterView(CharacterSheet sheet, int day) {
        Stats stats = Cultivation.stats(sheet, content, day);
        Map<Stat, Integer> statMap = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) statMap.put(stat, stats.get(stat));
        Map<String, Integer> branches = new LinkedHashMap<>();
        sheet.levels.forEach((id, level) -> {
            if (!id.equals(Realms.QI) && !id.equals(Realms.BODY) && level > 0) branches.put(id, level);
        });
        return new CharacterView(sheet.name, origins.origin(sheet.origin).name(), Cultivation.age(sheet, day),
                Cultivation.lifespanYears(sheet), sheet.spiritRoots.stream().map(Enum::name).toList(),
                sheet.rootGrade().label(), sheet.constitution.name(), sheet.perk, Realms.display(sheet.qi(), sheet.body()),
                rootView(sheet, Realms.QI, stats), rootView(sheet, Realms.BODY, stats), statMap, sheet.focus, branches,
                sheet.manuals, sheet.injuredOn(day) ? sheet.injury.label() : null, sheet.injuredOn(day) ? sheet.injuryUntil : null,
                sheet.impurities, sheet.stones, sheet.items, sheet.region, sheet.sect, sheet.karma);
    }

    private RootView rootView(CharacterSheet sheet, String root, Stats stats) {
        int level = sheet.level(root);
        boolean ready = Cultivation.breakthroughReady(sheet, root);
        String item = ready ? Cultivation.bestBreakthroughItem(sheet, root) : null;
        Integer chance = ready ? Cultivation.chance(sheet, root, item, stats, 0, 0).total() : null;
        return new RootView(root, level, Realms.realm(level), PlainText.realmName(root, level), sheet.progressOf(root),
                level >= Realms.MAX_LEVEL ? 0 : Cultivation.layerCost(level + 1), Cultivation.perCycle(level),
                Cultivation.daysPerCycle(level), Cultivation.speed(sheet, root), ready, item, chance,
                Cultivation.branchPoints(sheet, root, content));
    }

    private CharacterSheet sheet(DtXxLife life) {
        return json.readValue(life.getCharacterJson(), CharacterSheet.class);
    }

    private void save(DtXxLife life, CharacterSheet sheet) {
        life.setCharacterJson(write(sheet));
        lifeRepository.save(life);
    }

    private WorldState state(DtXxWorld world) {
        return json.readValue(world.getStateJson(), WorldState.class);
    }

    private String write(Object value) {
        return json.writeValueAsString(value);
    }

    private static BusinessException bad(String message) {
        return new BusinessException(HttpStatus.BAD_REQUEST, message);
    }
}
