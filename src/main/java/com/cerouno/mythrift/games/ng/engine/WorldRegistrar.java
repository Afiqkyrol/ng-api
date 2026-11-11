package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.*;
import com.cerouno.mythrift.games.ng.engine.ActionResolver.Resolution;
import com.cerouno.mythrift.games.ng.engine.GameDefs.ItemDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.MonsterDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.PowerDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.StatusDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.WeakPointDef;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * "The AI proposes, the engine decides": checks, clamps and saves what the state extractor and world builder
 * propose (design docs 03, 05, 09, 11, 12). Anything refused is noted in the turn's calculation text.
 */
@Component
public class WorldRegistrar {

    /** A flag for each person whose name the avatar has actually been told, not merely overheard. */
    public static final String NAME_TOLD = "name_told:";
    private static final int MAX_GROUP = 8;
    private static final int MAX_ARMY = 1000;
    private static final int LARGE_CROWD = 50;
    private static final List<String> ENEMY_MARKS = List.of("Big", "Small", "Old", "Young", "Scarred", "Lean", "Fat", "Lame", "Pale", "Dark", "Red", "Grey", "Ragged", "Tall", "Squat", "One-Eyed");

    public static final int MAX_PARTY = 4;
    private static final int MAX_MINUTES = 7 * 24 * 60;
    public static final String TIER_MAJOR = "major";
    public static final String TIER_RECURRING = "recurring";
    public static final String TIER_BACKGROUND = "background";
    private static final int MAX_CARDS_PER_TURN = 2;
    private static final int RECURRING_AFTER_SCENES = 4;
    private static final int MAX_TITLE_LENGTH = 100;
    private static final List<String> MOOD_OPTIONS = List.of("calm", "afraid", "angry", "proud", "grateful", "suspicious", "shaken", "curious", "happy", "grieving");
    private static final List<String> BREAK_OPTIONS = List.of(EnemyTemplates.NEVER, EnemyTemplates.FIRST_DEATH, EnemyTemplates.HURT, EnemyTemplates.BADLY_HURT,
            EnemyTemplates.HALF_DOWN, EnemyTemplates.IMPOSSIBLE, EnemyTemplates.TROUBLE);
    private static final List<String> LOSING_OPTIONS = List.of(EnemyTemplates.FLEE, EnemyTemplates.SURRENDER, EnemyTemplates.STAY);

    private final GameStore store;
    private final ActionResolver resolver;
    private final DiceHelper dice;

    public WorldRegistrar(GameStore store, ActionResolver resolver, DiceHelper dice) {
        this.store = store;
        this.resolver = resolver;
        this.dice = dice;
    }

    private static <T> List<T> list(List<T> value) {
        return value == null ? List.of() : value.stream().filter(Objects::nonNull).toList();
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private static String cut(String value, int max) {
        if (value == null) return null;
        return value.length() > max ? value.substring(0, max) : value;
    }

    public void apply(DtGame game, DtCharacter avatar, ExtractionResult x, Resolution res, String scene) {
        int turn = game.getTurnNumber() + 1;

        // Registration comes first, because later fields refer to what was just registered.
        list(x.newLocations()).forEach(s -> registerLocation(game, s));
        list(x.newFactions()).forEach(s -> registerFaction(game, s));
        list(x.newNpcs()).forEach(s -> registerNpc(game, avatar, s, res));
        list(x.newMonsters()).forEach(s -> registerMonster(game, avatar, s));
        list(x.newQuests()).forEach(s -> registerQuest(game, s));

        applyRelationships(game, avatar, x, turn, res);
        applyFacts(game, x, turn);
        applyItems(game, avatar, x, res);
        applyMoney(game, avatar, x, turn, res);
        applyXp(game, avatar, x, res);
        applyReputation(game, x, turn);
        applyQuests(game, x, res);
        applyRomance(game, avatar, x, res);
        list(x.statusesApplied()).forEach(s -> applyStatus(game, avatar, s));
        list(x.powersLearned()).forEach(s -> learnPower(game, avatar, s, turn, res));
        applyParty(game, x, res);
        applyDeaths(game, x, res);
        applyNpcCorpseClaims(game, avatar, x, res);
        applyEncounter(game, x, res, scene);

        int fameBefore = game.getFame();
        game.setFame(RulesHelper.clamp(fameBefore + RulesHelper.clamp(x.fameDelta(), -5, 5), 0, 100));
        if (game.getFame() != fameBefore) {
            store.logStat(game, turn, avatar, "fame", game.getFame() - fameBefore, game.getFame() > fameBefore ? "Word of your deeds spread" : "Your name lost some of its shine");
        }

        if (!blank(x.locationChange())) {
            store.locations.findFirstByGameIdAndNameIgnoreCase(game.getId(), x.locationChange().trim()).ifPresentOrElse(location -> {
                // Corpses nobody claimed are lost once the avatar moves on.
                if (avatar.getLocation() == null || !avatar.getLocation().getId().equals(location.getId())) {
                    resolver.unclaimedCorpsesHere(avatar).forEach(corpse -> corpse.setCorpseLocation(null));
                }
                if (avatar.getLocation() == null || !avatar.getLocation().getId().equals(location.getId())) {
                    resolver.releaseSurrendered(game);
                    leaveEveryoneBehind(game);
                }
                avatar.setLocation(location);
                store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                        .filter(c -> Boolean.TRUE.equals(c.getIsCompanion()) || Boolean.TRUE.equals(c.getIsTraveling()))
                        .forEach(c -> c.setLocation(location));
            }, () -> {
                // A place the scene moved to is real even if it wasn't described as new, such as an inn inside a town.
                DtLocation here = avatar.getLocation();
                int min = here == null || here.getLevelMin() == null ? 1 : here.getLevelMin();
                int max = here == null || here.getLevelMax() == null ? min : here.getLevelMax();
                leaveEveryoneBehind(game);
                avatar.setLocation(registerLocation(game, new LocationSpec(x.locationChange().trim(), "building", here == null ? "" : here.getName(), min, max, "", false)));
                store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                        .filter(c -> Boolean.TRUE.equals(c.getIsCompanion()) || Boolean.TRUE.equals(c.getIsTraveling()))
                        .forEach(c -> c.setLocation(avatar.getLocation()));
            });
        }

        int minutes = RulesHelper.clamp(x.timePassedMinutes(), 1, MAX_MINUTES);
        advanceTime(game, Math.max(minutes, res.minMinutes));
    }

    private static boolean isWithAvatar(DtCharacter npc, DtCharacter avatar) {
        return Boolean.TRUE.equals(npc.getIsCompanion()) || Boolean.TRUE.equals(npc.getIsTraveling()) || npc.getLocation() == null || avatar.getLocation() == null
                || npc.getLocation().getId().equals(avatar.getLocation().getId());
    }

    /** Moving on leaves behind everyone who isn't traveling with the avatar: they're no longer in the scene. */
    private void leaveEveryoneBehind(DtGame game) {
        store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                .filter(c -> !Boolean.TRUE.equals(c.getIsCompanion()) && !Boolean.TRUE.equals(c.getIsTraveling()))
                .forEach(c -> {
                    c.setInScene(false);
                    c.setSceneAlly(false);
                });
    }

    public void advanceTime(DtGame game, int minutes) {
        int total = game.getGameMinute() + minutes;
        game.setGameDay(game.getGameDay() + total / 1440);
        game.setGameMinute(total % 1440);
        for (DtQuest q : store.quests.findByGameId(game.getId())) {
            boolean pastDeadline = q.getDeadlineDay() != null && q.getDeadlineDay() > 0 && game.getGameDay() > q.getDeadlineDay();
            if ("active".equals(q.getStatus()) && pastDeadline) {
                q.setStatus("expired");
            } else if ("available".equals(q.getStatus())) {
                // Nobody took it: it comes down by its deadline, or after a week if it has none, as if someone else took the job.
                boolean stale = q.getPostedDay() != null && game.getGameDay() > q.getPostedDay() + QUEST_POSTED_DAYS;
                boolean hasDeadline = q.getDeadlineDay() != null && q.getDeadlineDay() > 0;
                if (hasDeadline ? pastDeadline : stale) q.setStatus(QUEST_WITHDRAWN);
            }
        }
    }

    /** How long a job with no deadline stays up if nobody takes it. */
    public static final int QUEST_POSTED_DAYS = 7;
    /** A job that came down untaken. It leaves the sheet, since the avatar never took it. */
    public static final String QUEST_WITHDRAWN = "withdrawn";

    // ----- Registration -----

    public DtLocation registerLocation(DtGame game, LocationSpec s) {
        if (blank(s.name())) return null;
        Optional<DtLocation> existing = store.locations.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.name().trim());
        if (existing.isPresent()) return existing.get();
        DtLocation location = new DtLocation();
        location.setGame(game);
        location.setName(cut(s.name().trim(), 255));
        location.setType(cut(blank(s.type()) ? "region" : s.type().toLowerCase(), 50));
        if (!blank(s.parentName())) {
            store.locations.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.parentName().trim()).ifPresent(location::setParent);
        }
        int min = RulesHelper.clamp(s.levelMin(), 1, 100);
        location.setLevelMin(min);
        location.setLevelMax(Math.max(min, RulesHelper.clamp(s.levelMax(), 1, 100)));
        location.setDescription(s.description());
        location.setHasTeleport(s.hasTeleport());
        return store.locations.save(location);
    }

    private void registerFaction(DtGame game, FactionSpec s) {
        if (blank(s.name()) || store.factions.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.name().trim()).isPresent()) return;
        DtFaction faction = new DtFaction();
        faction.setGame(game);
        faction.setName(cut(s.name().trim(), 255));
        faction.setType(cut(s.type(), 50));
        faction.setDescription(s.description());
        faction.setReputation(RulesHelper.clamp(s.startingReputation(), -100, 100));
        store.factions.save(faction);
    }

    /** Only NPCs with an age are registered, because the romance rules depend on it. */
    /** Enough affinity for an element to work at full strength. */
    private static final int SKILL_AFFINITY = 21;

    public DtCharacter registerNpc(DtGame game, DtCharacter avatar, NpcSpec s, Resolution res) {
        if (blank(s.name())) return null;
        Optional<DtCharacter> existing = store.characters.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.name().trim());
        if (existing.isPresent()) return existing.get();
        if (s.age() <= 0) {
            if (res != null) res.calc("Ignored: NPC \"%s\" has no age", s.name());
            return null;
        }
        boolean hidden = s.hiddenStrength() && "major".equalsIgnoreCase(blank(s.importance()) ? "" : s.importance().trim()) && !someoneHiddenHere(game, avatar);
        int level = fitNpcLevel(game, avatar, s.occupation(), RulesHelper.clamp(s.level(), 1, 100), hidden);
        AttrsSpec a = s.attributes() == null ? new AttrsSpec(0, 0, 0, 0, 0, 0) : s.attributes();
        Attrs attrs = RulesHelper.fitBudget(new Attrs(a.str(), a.dex(), a.vit(), a.intel(), a.agi(), a.luk()),
                RulesHelper.attributeBudget("elite".equalsIgnoreCase(s.rank()) ? "elite" : "normal", level));

        String sex = "male".equalsIgnoreCase(s.sex()) ? "male" : "female";
        String attitude = blank(s.romanceAttitude()) ? "indifferent" : s.romanceAttitude().toLowerCase();
        if (!List.of("jealous", "supportive", "indifferent").contains(attitude)) attitude = "indifferent";

        DtCharacter npc = new DtCharacter();
        npc.setGame(game);
        npc.setIsPlayer(false);
        npc.setName(cut(s.name().trim(), 255));
        npc.setSex(sex);
        npc.setAge(s.age());
        npc.setBloodRelatedToAvatar(s.bloodRelatedToAvatar());
        npc.setAppearance(s.appearance());
        npc.setLikes(s.likes());
        npc.setDislikes(s.dislikes());
        npc.setPersonality(cut(s.personality(), 100));
        npc.setRomanceAttitude(attitude);
        npc.setOccupation(cut(s.occupation(), 255));
        npc.setGear(cut(s.gear(), 255));
        npc.setHiddenStrength(hidden ? Boolean.TRUE : null);
        npc.setLocation(avatar.getLocation());
        npc.setStatus("alive");
        npc.setIsCompanion(false);
        npc.setSceneAlly(false);
        npc.setLevel(level);
        npc.setXp(0);
        npc.setStrStat(attrs.str());
        npc.setDexStat(attrs.dex());
        npc.setVitStat(attrs.vit());
        npc.setIntStat(attrs.intel());
        npc.setAgiStat(attrs.agi());
        npc.setLukStat(attrs.luk());
        npc.setUnspentPoints(0);
        npc.setHp(RulesHelper.maxHp(attrs.str(), attrs.vit()));
        npc.setMp(RulesHelper.maxMp(attrs.intel()));
        npc.setStamina(RulesHelper.maxStamina(level));
        npc.setMoneyCp(0L);
        String tier = normalizeTier(s.importance());
        npc.setCardTier(tier);
        npc.setCardWritten(TIER_BACKGROUND.equals(tier));
        npc.setInScene(true);
        store.characters.save(npc);

        GameStore.elementsOf(s.elements()).stream().limit(3).forEach(element -> store.addAffinity(game, npc, element, 30));
        list(s.skills()).stream().limit(3).forEach(skill -> {
            DtPower power = registerSkill(game, skill.name(), skill.template(), SkillTemplates.tierForLevel(skill.tier(), level), skill.element(), skill.description());
            if (power != null) {
                addPower(game, npc, power, "story_event", game.getTurnNumber());
                // A spell of an element they have no feel for would do nothing, so they have at least the affinity it needs.
                for (String element : GameStore.elementsOf(power.getElements())) {
                    int have = store.affinity(npc, element);
                    if (have < SKILL_AFFINITY) store.addAffinity(game, npc, element, SKILL_AFFINITY - have);
                }
            }
        });

        DtRelationship rel = new DtRelationship();
        rel.setGame(game);
        rel.setNpc(npc);
        int friendship = s.storyFriendship() != 0 ? s.storyFriendship() : RulesHelper.startingFriendship(s.personality());
        rel.setFriendship(RulesHelper.clamp(friendship, -100, 100));
        rel.setAffection(romanceEligible(avatar, npc) ? 0 : null);
        rel.setRomanceStatus("none");
        store.relationships.save(rel);
        return npc;
    }

    /** Opposite sex, not blood-related, and an adult (doc 03). */
    public static boolean romanceEligible(DtCharacter avatar, DtCharacter npc) {
        return npc.getAge() != null && npc.getAge() >= 18
                && !Boolean.TRUE.equals(npc.getBloodRelatedToAvatar())
                && npc.getSex() != null && avatar.getSex() != null
                && !npc.getSex().equalsIgnoreCase(avatar.getSex());
    }

    /** Stats are fit to the rank's budget, XP comes from the rank table, and the level from the area's band. */
    public DtMonster registerMonster(DtGame game, DtCharacter avatar, MonsterSpec s) {
        if (blank(s.name())) return null;
        Optional<DtMonster> existing = store.monsters.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.name().trim());
        if (existing.isPresent()) return existing.get();

        String rank = RulesHelper.normalizeRank(s.rank());
        int[] range = kindRange(s);
        int level = RulesHelper.clamp(s.level(), range[0], range[1]);
        DtLocation here = avatar.getLocation();
        // The kind decides how strong it can be, and the place only picks within that. A dragon in a meadow is still a dragon.
        if (here != null && here.getLevelMin() != null && here.getLevelMax() != null) {
            int low = Math.max(range[0], here.getLevelMin());
            int high = Math.min(range[1], here.getLevelMax());
            if (low <= high) level = RulesHelper.clamp(level, low, high);
        }
        AttrsSpec a = s.attributes() == null ? new AttrsSpec(0, 0, 0, 0, 0, 0) : s.attributes();
        Attrs attrs = RulesHelper.fitBudget(new Attrs(a.str(), a.dex(), a.vit(), a.intel(), a.agi(), a.luk()), RulesHelper.attributeBudget(rank, level));

        Map<String, Integer> elements = new HashMap<>();
        GameStore.elementsOf(s.elements()).forEach(e -> elements.put(e, 20));
        List<WeakPointDef> weakPoints = new ArrayList<>(list(s.weakPoints()).stream().map(w -> new WeakPointDef(w.part(), w.requires())).toList());
        if (weakPoints.isEmpty()) {
            weakPoints.add(new WeakPointDef("throat", "a sharp weapon or a focused spell"));
        }
        List<String> skills = new ArrayList<>();
        for (AiDtos.SkillSpec skill : list(s.skills()).stream().limit(2).toList()) {
            DtPower power = registerSkill(game, skill.name(), skill.template(), SkillTemplates.tierForLevel(skill.tier(), level), skill.element(), skill.description());
            if (power != null) skills.add(power.getName());
        }
        MonsterDef def = new MonsterDef(attrs.str(), attrs.dex(), attrs.vit(), attrs.intel(), attrs.agi(), attrs.luk(), elements,
                GameStore.elementsOf(s.weaknesses()), GameStore.elementsOf(s.resistances()), weakPoints,
                s.weaponName(), MonsterKinds.weaponCap(level), MonsterKinds.armorCap(level),
                s.behavior(), s.intelligent(), skills, EnemyTemplates.normalizeKind(s.kind(), s.intelligent()));
        return saveMonster(game, ActionResolver.slug(s.name()), s.name().trim(), level, rank, def, range[0], range[1]);
    }

    /** A kind the world knows keeps its own levels. One the AI made up gets the range it asked for, at most 10 levels wide. */
    private static int[] kindRange(MonsterSpec s) {
        Optional<MonsterKinds.Kind> known = MonsterKinds.match(s.name());
        if (known.isPresent()) return new int[]{known.get().levelMin(), known.get().levelMax()};
        int level = RulesHelper.clamp(s.level(), 1, 100);
        int min = RulesHelper.clamp(s.levelMin() > 0 ? s.levelMin() : level - 2, 1, 100);
        int max = RulesHelper.clamp(s.levelMax() > 0 ? s.levelMax() : level + 2, min, Math.min(100, min + MonsterKinds.MAX_INVENTED_WIDTH));
        return new int[]{min, max};
    }

    public DtMonster saveMonster(DtGame game, String code, String name, int level, String rank, MonsterDef def) {
        return saveMonster(game, code, name, level, rank, def, null, null);
    }

    public DtMonster saveMonster(DtGame game, String code, String name, int level, String rank, MonsterDef def, Integer levelMin, Integer levelMax) {
        DtMonster monster = new DtMonster();
        monster.setGame(game);
        monster.setCode(code);
        monster.setName(cut(name, 255));
        monster.setLevel(level);
        monster.setRankCode(rank);
        monster.setXp(RulesHelper.monsterXp(rank, level));
        monster.setDefinition(GameDefs.write(def));
        monster.setLevelMin(levelMin);
        monster.setLevelMax(levelMax);
        return store.monsters.save(monster);
    }

    public void spawnEnemies(DtGame game, DtMonster monster, int count) {
        spawnEnemies(game, monster, count, null);
    }

    /** Nameless enemies get a template from the fixed set; a named leader fights by their own card. Bosses never break. */
    public void spawnEnemies(DtGame game, DtMonster monster, int count, DtCharacter leader) {
        spawnEnemies(game, monster, count, leader, true);
    }

    /** vary: each enemy rolls its own level and stats within its kind's range. The prologue's orcs don't, so they stay exactly as written. */
    public void spawnEnemies(DtGame game, DtMonster monster, int count, DtCharacter leader, boolean vary) {
        // Each enemy of a group goes by one plain mark, in the scene and in the numbers alike, so the reader can tell them apart.
        // Anyone who surrendered is still here and can still be named, so their names stay taken too.
        List<DtEncounterEnemy> present = new ArrayList<>(store.enemies.findByGameIdAndActiveTrue(game.getId()));
        present.addAll(store.enemies.findByGameIdAndMoraleState(game.getId(), "surrendered"));
        List<String> marks = new ArrayList<>(ENEMY_MARKS);
        List<String> used = new ArrayList<>();
        boolean sameKindFighting = false;
        for (DtEncounterEnemy other : present) {
            marks.remove(other.getLabel().split(" ")[0]);
            used.add(other.getLabel());
            sameKindFighting = sameKindFighting || other.getMonster().getId().equals(monster.getId());
        }
        MonsterDef def = GameDefs.read(monster.getDefinition(), MonsterDef.class);
        int hp = (int) Math.round(RulesHelper.maxHp(def.str(), def.vit()) * RulesHelper.monsterHpMultiplier(monster.getRankCode()));
        if (count > MAX_GROUP && !"boss".equals(monster.getRankCode())) {
            spawnArmy(game, monster, def, hp, Math.min(count, MAX_ARMY), leader, marks, used);
            return;
        }
        int total = RulesHelper.clamp(count, 1, MAX_GROUP);
        List<EnemyTemplates.Template> templates = "boss".equals(monster.getRankCode()) ? List.of()
                : EnemyTemplates.forGroup(dice, EnemyTemplates.normalizeKind(def.kind(), def.intelligent()), total);
        boolean varies = vary && monster.getLevelMin() != null && monster.getLevelMax() != null;
        // Once a fight, and rarely, one of them is past what its kind can normally be.
        int anomaly = varies && dice.between(1, 100) <= MonsterKinds.ANOMALY_PERCENT ? dice.between(leader != null ? 2 : 1, Math.max(leader != null ? 2 : 1, total)) : 0;
        for (int i = 1; i <= total; i++) {
            boolean isLeader = leader != null && i == 1;
            DtEncounterEnemy enemy = new DtEncounterEnemy();
            enemy.setGame(game);
            enemy.setMonster(monster);
            String label = monster.getName();
            if (isLeader) {
                label = leader.getName();
            } else if (total > 1 || sameKindFighting) {
                label = uniqueLabel(monster.getName(), marks, used);
            }
            used.add(label);
            enemy.setLabel(cut(label, 255));
            enemy.setHp(hp);
            enemy.setMaxHp(hp);
            if (varies && !isLeader) rollOwnStats(game, monster, def, enemy, i == anomaly);
            enemy.setActive(true);
            enemy.setMoraleState("fighting");
            if (isLeader) {
                enemy.setNpc(leader);
                enemy.setInjuries(leader.getInjuries());
                leader.setInScene(true);
                promote(leader, TIER_RECURRING);
            } else if (!templates.isEmpty()) {
                enemy.setTemplateCode(templates.get(i - 1).code());
            }
            store.enemies.save(enemy);
            if (varies && i == anomaly && !isLeader) store.setFlag(game, "anomaly:" + enemy.getId(), "1");
        }
        store.setFlag(game, ActionResolver.FIGHT_SIZE, String.valueOf(store.flagInt(game.getId(), ActionResolver.FIGHT_SIZE) + total));
    }

    /** A level within the kind's range, where it meets the place's, and each stat within 10% of the kind's at that level. */
    private void rollOwnStats(DtGame game, DtMonster monster, MonsterDef def, DtEncounterEnemy enemy, boolean anomaly) {
        int min = monster.getLevelMin(), max = monster.getLevelMax();
        int low = min, high = max;
        DtLocation here = game.getAvatar() == null ? null : game.getAvatar().getLocation();
        if (here != null && here.getLevelMin() != null && here.getLevelMax() != null) {
            int a = Math.max(min, here.getLevelMin()), b = Math.min(max, here.getLevelMax());
            if (a <= b) {
                low = a;
                high = b;
            }
        }
        int level = anomaly ? Math.min(100, max + dice.between(1, MonsterKinds.anomalyOvershoot(min, max))) : dice.between(low, high);
        String role = monster.getRankCode();
        double ratio = (double) RulesHelper.attributeBudget(role, level) / RulesHelper.attributeBudget(role, monster.getLevel());
        int[] v = {def.str(), def.dex(), def.vit(), def.intel(), def.agi(), def.luk()};
        for (int k = 0; k < v.length; k++) v[k] = Math.max(1, (int) Math.round(v[k] * ratio * (90 + dice.between(0, 20)) / 100.0));
        int weapon = MonsterKinds.weaponCap(level), armor = MonsterKinds.armorCap(level);
        enemy.setLevel(level);
        enemy.setStats(GameDefs.write(new GameDefs.EnemyStats(v[0], v[1], v[2], v[3], v[4], v[5], weapon, armor)));
        int hp = (int) Math.round(RulesHelper.maxHp(v[0], v[2]) * RulesHelper.monsterHpMultiplier(role));
        enemy.setHp(hp);
        enemy.setMaxHp(hp);
    }

    /** Past the marks, the next free number. A number can't repeat, because every name in use is checked. */
    private String uniqueLabel(String base, List<String> marks, List<String> used) {
        if (!marks.isEmpty()) {
            String mark = dice.pick(marks);
            marks.remove(mark);
            return mark + " " + base;
        }
        int number = 1;
        while (used.contains(base + " " + number)) number++;
        return base + " " + number;
    }

    /**
     * Too many to track one by one: a chief and two champions the player can pick out, and everyone else as one body. It shares an HP
     * pool, one soldier's worth at a time, so the count falls as it takes damage.
     */
    private void spawnArmy(DtGame game, DtMonster monster, MonsterDef def, int soldierHp, int count, DtCharacter leader, List<String> marks, List<String> used) {
        String kind = EnemyTemplates.normalizeKind(def.kind(), def.intelligent());
        String chiefTemplate = EnemyTemplates.BEAST.equals(kind) ? "pack_hunter" : EnemyTemplates.MINDLESS.equals(kind) ? "bound_servant" : "veteran";
        String chiefLabel = leader != null ? leader.getName() : uniqueLabel(monster.getName() + " Chief", marks, used);
        used.add(chiefLabel);
        DtEncounterEnemy chief = armyMember(game, monster, chiefLabel, soldierHp, leader == null ? chiefTemplate : null);
        if (leader != null) {
            chief.setNpc(leader);
            chief.setInjuries(leader.getInjuries());
            leader.setInScene(true);
            promote(leader, TIER_RECURRING);
        }
        store.enemies.save(chief);
        List<EnemyTemplates.Template> templates = EnemyTemplates.forGroup(dice, kind, 2);
        for (EnemyTemplates.Template template : templates) {
            String label = uniqueLabel(monster.getName(), marks, used);
            used.add(label);
            store.enemies.save(armyMember(game, monster, label, soldierHp, template.code()));
        }
        int soldiers = count - 3;
        String name = monster.getName() + " " + crowdWord(kind, soldiers);
        String label = used.contains(name) ? uniqueLabel(name, marks, used) : name;
        DtEncounterEnemy crowd = armyMember(game, monster, label, soldierHp * soldiers, null);
        crowd.setHeadcount(soldiers);
        crowd.setStartHeadcount(soldiers);
        crowd.setChiefEnemyId(chief.getId());
        store.enemies.save(crowd);
        store.setFlag(game, ActionResolver.FIGHT_SIZE, String.valueOf(store.flagInt(game.getId(), ActionResolver.FIGHT_SIZE) + 4));
    }

    private DtEncounterEnemy armyMember(DtGame game, DtMonster monster, String label, int hp, String templateCode) {
        DtEncounterEnemy enemy = new DtEncounterEnemy();
        enemy.setGame(game);
        enemy.setMonster(monster);
        enemy.setLabel(cut(label, 255));
        enemy.setHp(hp);
        enemy.setMaxHp(hp);
        enemy.setActive(true);
        enemy.setMoraleState("fighting");
        enemy.setTemplateCode(templateCode);
        return enemy;
    }

    private static String crowdWord(String kind, int soldiers) {
        if (EnemyTemplates.MINDLESS.equals(kind)) return "Horde";
        if (EnemyTemplates.BEAST.equals(kind)) return soldiers < LARGE_CROWD ? "Pack" : "Horde";
        return soldiers < LARGE_CROWD ? "Warband" : "Army";
    }

    // ----- Character cards -----

    private static String normalizeTier(String tier) {
        String value = tier == null ? "" : tier.trim().toLowerCase();
        return List.of(TIER_MAJOR, TIER_RECURRING).contains(value) ? value : TIER_BACKGROUND;
    }

    private static int tierRank(String tier) {
        return TIER_MAJOR.equals(tier) ? 2 : TIER_RECURRING.equals(tier) ? 1 : 0;
    }

    /** A card only ever grows, and the AI deepens it on the next turn, keeping what's established. */
    public void promote(DtCharacter npc, String tier) {
        if (tierRank(tier) <= tierRank(npc.getCardTier())) return;
        npc.setCardTier(tier);
        npc.setCardWritten(false);
    }

    public List<DtCharacter> cardsToWrite(DtGame game) {
        return store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                .filter(c -> !Boolean.TRUE.equals(c.getCardWritten()) && !"dead".equals(c.getStatus()))
                .limit(MAX_CARDS_PER_TURN).toList();
    }

    public String woundKind() {
        return dice.pick(PartyRoller.WOUND_KINDS);
    }

    public void applyCard(DtGame game, DtCharacter npc, NpcCard card) {
        if (!blank(card.voice())) {
            List<String> lines = list(card.sampleLines()).stream().filter(l -> !blank(l)).toList();
            npc.setVoice(card.voice().trim() + (lines.isEmpty() ? "" : " Sample lines, for tone only: " + String.join(" / ", lines)));
        }
        if (!blank(card.want())) npc.setWantText(card.want().trim());
        if (!blank(card.fear())) npc.setFearText(card.fear().trim());
        if (!blank(card.wontDo())) npc.setWontDo(card.wontDo().trim());
        if (!blank(card.underPressure())) npc.setUnderPressure(card.underPressure().trim());
        if (!blank(card.whenLosing())) npc.setWhenLosing(card.whenLosing().trim());
        npc.setBreaksWhen(normalizeOption(card.breaksWhen(), BREAK_OPTIONS, EnemyTemplates.HALF_DOWN));
        npc.setLosingAction(normalizeOption(card.losingAction(), LOSING_OPTIONS, EnemyTemplates.FLEE));
        if (!blank(card.secret()) && TIER_MAJOR.equals(npc.getCardTier())) npc.setSecret(card.secret().trim());
        if (!blank(card.wound())) npc.setWound(card.wound().trim());
        if (!blank(card.mood())) npc.setMood(card.mood().trim());
        if (!blank(card.moodTag())) npc.setMoodTag(normalizeOption(card.moodTag(), MOOD_OPTIONS, "calm"));
        if (!blank(card.callsAvatar())) npc.setCallsAvatar(cut(card.callsAvatar().trim(), 255));
        for (Bond bond : list(card.bonds())) {
            Optional<DtCharacter> other = store.findNpc(game.getId(), bond.otherName());
            if (other.isEmpty() || other.get().getId().equals(npc.getId())) continue;
            boolean exists = store.npcRelationships.findByGameId(game.getId()).stream().anyMatch(r -> matches(r, npc, other.get()));
            if (exists) continue;
            DtNpcRelationship row = new DtNpcRelationship();
            row.setGame(game);
            row.setNpcA(npc);
            row.setNpcB(other.get());
            row.setFriendship(RulesHelper.clamp(bond.friendship(), -30, 30));
            row.setLabel(cut(bond.label(), 100));
            store.npcRelationships.save(row);
        }
        npc.setCardWritten(true);
    }

    private static String normalizeOption(String value, List<String> options, String fallback) {
        String wanted = value == null ? "" : value.trim().toLowerCase();
        return options.contains(wanted) ? wanted : fallback;
    }

    /** Who's here, how they feel and what they call the avatar. Empty fields change nothing, so a failed call costs only freshness. */
    public void applyPeople(DtGame game, DtCharacter avatar, PeopleUpdates people, int turn) {
        List<String> present = list(people.peoplePresent());
        if (!present.isEmpty()) {
            List<DtCharacter> arrived = list(people.arrived()).stream().map(name -> store.findNpc(game.getId(), name)).flatMap(Optional::stream).toList();
            List<DtCharacter> here = present.stream().map(name -> store.findNpc(game.getId(), name)).flatMap(Optional::stream).distinct()
                    // Someone the engine has somewhere else is here only if the scene showed them arriving. Otherwise the story slipped.
                    .filter(npc -> isWithAvatar(npc, avatar) || arrived.contains(npc)).toList();
            for (DtCharacter npc : store.characters.findByGameIdAndIsPlayerFalse(game.getId())) {
                boolean isHere = here.contains(npc);
                npc.setInScene(isHere);
                if (!isHere) continue;
                if (avatar.getLocation() != null) npc.setLocation(avatar.getLocation());
                npc.setOffscreenNote(null);
                npc.setSceneCount(npc.getSceneCount() + 1);
                if (npc.getSceneCount() >= RECURRING_AFTER_SCENES) promote(npc, TIER_RECURRING);
            }
        }
        for (NpcUpdate update : list(people.npcUpdates())) {
            store.findNpc(game.getId(), update.name()).ifPresent(npc -> {
                if (!blank(update.mood())) npc.setMood(update.mood().trim());
                if (!blank(update.theory())) npc.setAvatarTheory(cut(update.theory().trim(), 500));
                if (!blank(update.gear())) npc.setGear(cut(update.gear().trim(), 255));
                // A nameless comrade can be given a name in the story.
                if (!blank(update.newName()) && store.characters.findFirstByGameIdAndNameIgnoreCase(game.getId(), update.newName().trim()).isEmpty()) {
                    npc.setName(cut(update.newName().trim(), 255));
                }
                if (!blank(update.moodTag())) npc.setMoodTag(normalizeOption(update.moodTag(), MOOD_OPTIONS, "calm"));
                if (!blank(update.callsAvatar()) && !isAvatarName(avatar, update.callsAvatar())) {
                    npc.setCallsAvatar(cut(update.callsAvatar().trim(), 255));
                }
            });
        }
        for (String name : list(people.namesToldToAvatar())) {
            store.findNpc(game.getId(), name).ifPresent(npc -> store.setFlag(game, NAME_TOLD + npc.getId(), "1"));
        }
        for (TitleHeard heard : list(people.titlesHeard())) {
            registerTitle(game, avatar, heard, turn);
        }
        for (String name : list(people.travelersJoined())) {
            store.findNpc(game.getId(), name).ifPresent(npc -> {
                if (!"alive".equals(npc.getStatus()) || Boolean.TRUE.equals(npc.getIsCompanion()) || partySize(game) >= MAX_PARTY) return;
                npc.setIsTraveling(true);
                npc.setInScene(true);
                promote(npc, TIER_RECURRING);
            });
        }
        for (String name : list(people.travelersLeft())) {
            store.findNpc(game.getId(), name).ifPresent(npc -> npc.setIsTraveling(false));
        }
        for (String name : list(people.becameImportant())) {
            store.findNpc(game.getId(), name).ifPresent(npc -> promote(npc, TIER_MAJOR));
        }
        if (people.enemiesHeardFearsomeName() && !store.enemies.findByGameIdAndActiveTrue(game.getId()).isEmpty()) {
            store.setFlag(game, ActionResolver.ENEMIES_AFRAID, "1");
        }
    }

    /** A title exists only once the avatar has heard it, in the speaker's own words. No list of titles exists to choose from. */
    private void registerTitle(DtGame game, DtCharacter avatar, TitleHeard heard, int turn) {
        if (blank(heard.title())) return;
        String name = heard.title().trim();
        if (name.length() > MAX_TITLE_LENGTH || isAvatarName(avatar, name)) return;
        if (store.titles.findFirstByGameIdAndNameIgnoreCase(game.getId(), name).isPresent()) return;
        DtTitle title = new DtTitle();
        title.setGame(game);
        title.setName(name);
        title.setSaidBy(cut(blank(heard.saidBy()) ? null : heard.saidBy().trim(), 255));
        title.setPlaceName(avatar.getLocation() == null ? null : cut(avatar.getLocation().getName(), 255));
        title.setGameDay(game.getGameDay());
        title.setTurnNumber(turn);
        title.setFearsome(heard.fearsome());
        store.titles.save(title);
    }

    private long partySize(DtGame game) {
        return store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                .filter(c -> (Boolean.TRUE.equals(c.getIsCompanion()) || Boolean.TRUE.equals(c.getIsTraveling())) && !"tamed monster".equals(c.getOccupation())).count();
    }

    private void registerQuest(DtGame game, QuestSpec s) {
        if (blank(s.title()) || store.quests.findFirstByGameIdAndTitleIgnoreCase(game.getId(), s.title().trim()).isPresent()) return;
        String rank = blank(s.rank()) ? "F" : s.rank().toUpperCase().substring(0, 1);
        if (!List.of("F", "E", "D", "C", "B", "A", "S").contains(rank)) rank = "F";
        DtLocation where = blank(s.locationName()) ? null : store.locations.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.locationName().trim()).orElse(null);
        if (where == null && game.getAvatar() != null) where = game.getAvatar().getLocation();
        if (!questFits(game, rank, where)) return;
        // A job whose pay the scene didn't name still pays something: the least its rank pays.
        long reward = s.rewardCp() <= 0 ? RulesHelper.questRewardFloorCp(rank) : Math.min(s.rewardCp(), RulesHelper.questRewardCapCp(rank));
        DtQuest quest = new DtQuest();
        quest.setGame(game);
        quest.setTitle(cut(s.title().trim(), 255));
        store.findNpc(game.getId(), s.giverName()).ifPresent(quest::setGiver);
        if (!blank(s.locationName())) {
            store.locations.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.locationName().trim()).ifPresent(quest::setLocation);
        }
        quest.setRankCode(rank);
        quest.setObjective(s.objective());
        quest.setReward(ActionResolver.formatMoney(reward));
        quest.setDeadlineDay(s.deadlineDay() > 0 ? s.deadlineDay() : null);
        quest.setStatus("active".equalsIgnoreCase(s.status()) ? "active" : "available");
        quest.setPostedDay(game.getGameDay());
        quest.setGuild(s.guild());
        // A Guild job can't start out taken by someone who isn't a member.
        if (s.guild() && game.getGuildRank() == null) quest.setStatus("available");
        store.quests.save(quest);
    }

    /** A village board posts nothing above D, and S-rank work is posted only in a city, one job at a time across the world. */
    private boolean questFits(DtGame game, String rank, DtLocation where) {
        String type = where == null || where.getType() == null ? "region" : where.getType().toLowerCase();
        int highest = type.contains("village") ? Ranks.index("D") : type.contains("city") ? Ranks.S : Ranks.index("B");
        if (Ranks.index(rank) > highest) return false;
        if (!"S".equals(rank)) return true;
        return store.quests.findByGameId(game.getId()).stream()
                .noneMatch(q -> "S".equals(q.getRankCode()) && List.of("available", "active").contains(q.getStatus()));
    }

    /** The Guild doesn't hand a job more than one rank above someone, unless they're famous enough to be trusted with it. */
    public static final int FAME_FOR_ANY_QUEST = 80;

    // ----- Changes -----

    private void applyRelationships(DtGame game, DtCharacter avatar, ExtractionResult x, int turn, Resolution res) {
        for (RelationshipChange change : list(x.relationshipChanges())) {
            Optional<DtCharacter> npc = store.findNpc(game.getId(), change.npcName());
            if (npc.isEmpty()) continue;
            Optional<DtRelationship> found = store.relationships.findByGameIdAndNpcId(game.getId(), npc.get().getId());
            if (found.isEmpty()) continue;
            DtRelationship rel = found.get();
            int cap = RulesHelper.eventCap(change.eventSize());
            int delta = RulesHelper.clamp(change.delta(), -cap, cap);
            if ("affection".equalsIgnoreCase(change.meter())) {
                if (rel.getAffection() == null) {
                    res.calc("Ignored: affection for %s, who isn't romance-eligible", npc.get().getName());
                    continue;
                }
                int before = rel.getAffection();
                rel.setAffection(RulesHelper.clamp(before + delta, -100, 100));
                store.logRelationship(game, turn, avatar, npc.get(), "affection", rel.getAffection() - before, change.reason());
                // Crossing a romance threshold makes the next scene a big moment.
                for (int threshold : new int[]{40, 60, 80}) {
                    if (before < threshold && rel.getAffection() >= threshold) store.setFlag(game, "big_moment_next", "1");
                }
            } else {
                int before = rel.getFriendship();
                rel.setFriendship(RulesHelper.clamp(before + delta, -100, 100));
                store.logRelationship(game, turn, avatar, npc.get(), "friendship", rel.getFriendship() - before, change.reason());
            }
        }

        for (NpcRelationshipChange change : list(x.npcRelationshipChanges())) {
            Optional<DtCharacter> a = store.findNpc(game.getId(), change.npcA());
            Optional<DtCharacter> b = store.findNpc(game.getId(), change.npcB());
            if (a.isEmpty() || b.isEmpty() || a.get().getId().equals(b.get().getId())) continue;
            DtNpcRelationship row = store.npcRelationships.findByGameId(game.getId()).stream()
                    .filter(r -> matches(r, a.get(), b.get())).findFirst().orElseGet(() -> {
                        DtNpcRelationship created = new DtNpcRelationship();
                        created.setGame(game);
                        created.setNpcA(a.get());
                        created.setNpcB(b.get());
                        created.setFriendship(0);
                        return created;
                    });
            row.setFriendship(RulesHelper.clamp(row.getFriendship() + RulesHelper.clamp(change.friendshipDelta(), -30, 30), -100, 100));
            if (!blank(change.label())) row.setLabel(cut(change.label(), 100));
            store.npcRelationships.save(row);
        }
    }

    private static boolean matches(DtNpcRelationship r, DtCharacter a, DtCharacter b) {
        return (r.getNpcA().getId().equals(a.getId()) && r.getNpcB().getId().equals(b.getId()))
                || (r.getNpcA().getId().equals(b.getId()) && r.getNpcB().getId().equals(a.getId()));
    }

    private void applyFacts(DtGame game, ExtractionResult x, int turn) {
        list(x.newFacts()).stream().filter(f -> !blank(f)).forEach(f -> saveFact(game, turn, f));
        for (NpcLearns learned : list(x.npcLearns())) {
            Optional<DtCharacter> npc = store.findNpc(game.getId(), learned.npcName());
            if (npc.isEmpty() || blank(learned.fact())) continue;
            String text = learned.fact().trim();
            boolean known = store.npcKnowledge.findByNpcId(npc.get().getId()).stream().anyMatch(k -> k.getFact().getFact().equalsIgnoreCase(text));
            if (!known) addKnowledge(game, npc.get(), saveFact(game, turn, text), turn);
        }
    }

    /** Several people saw the same thing: one fact, remembered by each of them. */
    public void recordWitnessed(DtGame game, List<DtCharacter> witnesses, String text, int turn) {
        if (witnesses.isEmpty()) return;
        DtStoryFact fact = saveFact(game, turn, text);
        witnesses.forEach(npc -> addKnowledge(game, npc, fact, turn));
    }

    private void addKnowledge(DtGame game, DtCharacter npc, DtStoryFact fact, int turn) {
        DtNpcKnowledge knowledge = new DtNpcKnowledge();
        knowledge.setGame(game);
        knowledge.setNpc(npc);
        knowledge.setFact(fact);
        knowledge.setLearnedTurn(turn);
        store.npcKnowledge.save(knowledge);
    }

    private DtStoryFact saveFact(DtGame game, int turn, String text) {
        DtStoryFact fact = new DtStoryFact();
        fact.setGame(game);
        fact.setTurnNumber(turn);
        fact.setFact(text);
        fact.setActive(true);
        return store.facts.save(fact);
    }

    private boolean namesAMonster(DtGame game, String itemName) {
        String name = itemName.toLowerCase();
        return store.monsters.findByGameId(game.getId()).stream().anyMatch(m -> {
            String[] words = m.getName().toLowerCase().split(" ");
            return name.contains(words[words.length - 1]);
        });
    }

    private void applyItems(DtGame game, DtCharacter avatar, ExtractionResult x, Resolution res) {
        for (ItemSpec s : list(x.itemsGained())) {
            if (blank(s.name())) continue;
            String source = blank(s.source()) ? "" : s.source().toLowerCase();
            Optional<DtItem> existing = store.items.findFirstByGameIdAndNameIgnoreCase(game.getId(), s.name().trim());
            // Corpses and harvested parts only come from the engine, so a scene can't hand out extra ones.
            boolean engineOnly = existing.filter(i -> ActionResolver.ITEM_TYPE_CORPSE.equals(i.getType()) || ActionResolver.ITEM_TYPE_PARTS.equals(i.getType())).isPresent();
            if (engineOnly || s.name().trim().toLowerCase().endsWith(" corpse")) {
                res.calc("Ignored: \"%s\" comes only from kills and harvesting", s.name());
                continue;
            }
            DtItem item = existing.orElseGet(() -> {
                DtItem created = new DtItem();
                created.setGame(game);
                created.setCode(ActionResolver.slug(s.name()));
                created.setName(cut(s.name().trim(), 255));
                created.setRarity("common");
                created.setType("other");
                created.setPriceCp(0L);
                return created;
            });
            item.setType(cut(blank(s.type()) ? item.getType() : s.type().toLowerCase(), 30));
            // Tusks or hide from a monster are materials, whatever they were called, so they stay within the price limit for materials.
            if (List.of("other", "material").contains(item.getType()) && namesAMonster(game, s.name())) item.setType("material");
            item.setRarity(fitRarity(s.rarity(), avatar));
            // An item's price is set once, within its rarity's limit, so a later scene can't raise what it sells for.
            if (existing.isEmpty()) {
                item.setPriceCp(Math.min(Math.max(0, s.priceCp()), RulesHelper.itemPriceCapCp(item.getRarity(), item.getType())));
            }
            if (item.getDefinition() == null) {
                item.setDefinition(GameDefs.write(itemDef(s, item.getRarity(), avatar.getLevel())));
            }
            store.items.save(item);
            // A purchase was already handed over when it was paid for; this only fills in its details.
            if (!"purchase".equals(source)) {
                resolver.giveItem(game, avatar, item, s.quantity());
            } else {
                refreshDurability(avatar, item);
            }
        }
        for (NameQuantity lost : list(x.itemsLost())) {
            store.findInInventory(avatar, lost.name()).ifPresent(entry -> {
                entry.setQuantity(entry.getQuantity() - Math.max(1, lost.quantity()));
                if (entry.getQuantity() <= 0) store.inventory.delete(entry);
            });
        }
    }

    private void refreshDurability(DtCharacter avatar, DtItem item) {
        store.inventory.findByCharacterIdAndItemId(avatar.getId(), item.getId()).ifPresent(entry -> {
            int max = store.itemDef(item).maxDurability();
            if (entry.getDurability() == null && max > 0) entry.setDurability(max);
        });
    }

    /** Legendary drops are rare by rule: chance = level × 0.1%, at most 10%. Otherwise the item comes out epic. */
    private String fitRarity(String rarity, DtCharacter avatar) {
        String r = blank(rarity) ? "common" : rarity.toLowerCase();
        if (!List.of("common", "uncommon", "rare", "epic", "legendary").contains(r)) return "common";
        if ("legendary".equals(r) && !dice.chance(Math.min(10.0, avatar.getLevel() * 0.1))) return "epic";
        return r;
    }

    /** A weapon or armor piece takes its power from the standard table for its rarity and the avatar's level when it's found, not from the AI. */
    private ItemDef itemDef(ItemSpec s, String rarity, int level) {
        String type = blank(s.type()) ? "" : s.type().toLowerCase();
        boolean gear = "weapon".equals(type) || "armor".equals(type);
        int hp = 0;
        int mp = 0;
        boolean full = false;
        if ("potion".equals(type)) {
            boolean mana = "mp".equalsIgnoreCase(s.potionRestores());
            switch (blank(s.potionTier()) ? "minor" : s.potionTier().toLowerCase()) {
                case "elixir" -> full = true;
                case "greater" -> {
                    hp = mana ? 0 : 400;
                    mp = mana ? 200 : 0;
                }
                case "standard" -> {
                    hp = mana ? 0 : 150;
                    mp = mana ? 80 : 0;
                }
                default -> {
                    hp = mana ? 0 : 50;
                    mp = mana ? 30 : 0;
                }
            }
        }
        boolean isWeapon = "weapon".equals(type) || "weapon".equalsIgnoreCase(blank(s.equipSlot()) ? "" : s.equipSlot().trim());
        int weaponBase = isWeapon ? (int) Math.round(RulesHelper.commonWeapon(level) * RulesHelper.rarityMultiplier(rarity)) : 0;
        // A piece's value by slot, split between armor and ward by its weight. A charm or ring only wards.
        boolean worn = "armor".equals(type) || s.armorBase() > 0 || "accessory".equalsIgnoreCase(blank(s.equipSlot()) ? "" : s.equipSlot().trim());
        double value = RulesHelper.commonArmorSet(level) * RulesHelper.rarityMultiplier(rarity);
        boolean accessory = "accessory".equalsIgnoreCase(blank(s.equipSlot()) ? "" : s.equipSlot().trim());
        double[] shares = RulesHelper.armorWeightShares(s.armorWeight());
        int armorBase = worn && !accessory ? (int) Math.round(value * RulesHelper.armorSlotShare(s.equipSlot()) * shares[0]) : 0;
        int wardBase = !worn ? 0 : accessory ? (int) Math.round(value * 0.15) : (int) Math.round(value * RulesHelper.armorSlotShare(s.equipSlot()) * shares[1]);
        return new ItemDef(weaponBase, s.weaponStyle(), s.twoHanded(), armorBase,
                s.equipSlot(), gear ? 30 : 0, hp, mp, full, null, s.description(), "food".equals(type) ? RulesHelper.foodHours(s.potionTier()) : 0, wardBase);
    }

    /** Money has to come from a valid source and stays within that source's limit. */
    private void applyMoney(DtGame game, DtCharacter avatar, ExtractionResult x, int turn, Resolution res) {
        long proposed = x.moneyGainedCp();
        if (proposed <= 0) return;
        String source = blank(x.moneySource()) ? "" : x.moneySource().toLowerCase();
        long cap = switch (source) {
            case "loot" -> Math.max(50L * avatar.getLevel(), res.defeated.stream().mapToLong(m -> m.getLevel() * 20L).sum());
            case "wage" -> 100L;
            // Sales aren't here on purpose: the engine pays those itself, and only for things the avatar owns.
            case "quest" -> list(x.questUpdates()).stream().filter(u -> "completed".equalsIgnoreCase(u.status()))
                    .mapToLong(u -> store.quests.findFirstByGameIdAndTitleIgnoreCase(game.getId(), blank(u.title()) ? "" : u.title().trim())
                            .map(q -> RulesHelper.questRewardCapCp(q.getRankCode())).orElse(0L)).sum();
            default -> 0L;
        };
        long granted = Math.min(proposed, cap);
        if (granted < proposed) {
            res.calc("Money capped: proposed %s from \"%s\", allowed %s", ActionResolver.formatMoney(proposed), source, ActionResolver.formatMoney(granted));
        }
        if (granted > 0) {
            long before = avatar.getMoneyCp();
            avatar.setMoneyCp(before + granted);
            store.logStat(game, turn, avatar, "money_cp", granted, source);
            res.calc("Money +%s (%s): %s → %s", ActionResolver.formatMoney(granted), source, ActionResolver.formatMoney(before), ActionResolver.formatMoney(avatar.getMoneyCp()));
        }
    }

    private void applyXp(DtGame game, DtCharacter avatar, ExtractionResult x, Resolution res) {
        if (x.xpGain() <= 0) return;
        int level = avatar.getLevel();
        String source = blank(x.xpSource()) ? "" : x.xpSource().toLowerCase();
        int cap = switch (source) {
            case "discovery" -> 5 * level;
            case "training" -> 20 * level;
            case "quest" -> 50 * level;
            case "milestone" -> 100 * level;
            default -> 0;
        };
        int granted = Math.min(x.xpGain(), cap);
        if (granted < x.xpGain()) {
            res.calc("XP capped: proposed %d from \"%s\", allowed %d", x.xpGain(), source, granted);
        }
        resolver.addXp(game, avatar, granted, source, res);
    }

    private void applyReputation(DtGame game, ExtractionResult x, int turn) {
        for (ReputationChange change : list(x.reputationChanges())) {
            if (blank(change.factionName())) continue;
            store.factions.findFirstByGameIdAndNameIgnoreCase(game.getId(), change.factionName().trim()).ifPresent(faction -> {
                int cap = RulesHelper.eventCap(change.eventSize());
                int before = faction.getReputation();
                faction.setReputation(RulesHelper.clamp(before + RulesHelper.clamp(change.delta(), -cap, cap), -100, 100));
                store.logStat(game, turn, null, "reputation:" + cut(faction.getName(), 30), faction.getReputation() - before, change.reason());
            });
        }
    }

    private void applyQuests(DtGame game, ExtractionResult x, Resolution res) {
        for (QuestUpdate update : list(x.questUpdates())) {
            if (blank(update.title()) || blank(update.status())) continue;
            String status = update.status().toLowerCase();
            if (!List.of("active", "completed", "failed", "expired").contains(status)) continue;
            store.quests.findFirstByGameIdAndTitleIgnoreCase(game.getId(), update.title().trim()).ifPresent(quest -> {
                DtCharacter avatar = game.getAvatar();
                if (QUEST_WITHDRAWN.equals(quest.getStatus())) {
                    res.calc("Not taken: %s came down untaken, and is no longer on offer", quest.getTitle());
                    return;
                }
                boolean guildJob = Boolean.TRUE.equals(quest.getGuild());
                boolean taking = "active".equals(status) && !"active".equals(quest.getStatus());
                if (taking && guildJob && game.getGuildRank() == null) {
                    res.calc("Not taken: %s is a Guild job, and the avatar hasn't registered with the Guild", quest.getTitle());
                    return;
                }
                // The Guild goes by its own rank for its jobs. Anyone else judges by how strong the avatar is.
                String avatarRank = guildJob ? game.getGuildRank() : avatar == null ? "F" : Ranks.of(avatar.getLevel());
                boolean tooHigh = taking && Ranks.index(quest.getRankCode()) > Ranks.index(avatarRank) + 1 && game.getFame() < FAME_FOR_ANY_QUEST;
                if (tooHigh) {
                    res.calc("Not taken: %s is rank %s, and the avatar is %srank %s", quest.getTitle(), quest.getRankCode(), guildJob ? "Guild " : "", avatarRank);
                    return;
                }
                boolean finishing = "completed".equals(status) && !"completed".equals(quest.getStatus());
                quest.setStatus(status);
                if (finishing && guildJob && avatar != null) promote(game, avatar, turnOf(game), res);
            });
        }
    }

    private static int turnOf(DtGame game) {
        return game.getTurnNumber() + 1;
    }

    /** A finished Guild job may be enough for the next rank. */
    private void promote(DtGame game, DtCharacter avatar, int turn, Resolution res) {
        List<DtQuest> done = store.quests.findByGameId(game.getId()).stream()
                .filter(q -> Boolean.TRUE.equals(q.getGuild()) && "completed".equals(q.getStatus())).toList();
        java.util.Set<String> ranksDone = new java.util.HashSet<>(done.stream().map(DtQuest::getRankCode).toList());
        Guild.nextRank(game.getGuildRank(), done.size(), avatar.getLevel(), ranksDone, game.getFame()).ifPresent(next -> {
            res.calc("Guild rank %s → %s (%d Guild jobs done, level %d)", game.getGuildRank(), next, done.size(), avatar.getLevel());
            store.logStat(game, turn, avatar, "guild_rank", 1, "Promoted to Guild rank " + next);
            game.setGuildRank(next);
        });
    }

    private void applyRomance(DtGame game, DtCharacter avatar, ExtractionResult x, Resolution res) {
        for (RomanceUpdate update : list(x.romanceUpdates())) {
            Optional<DtCharacter> npc = store.findNpc(game.getId(), update.npcName());
            if (npc.isEmpty() || blank(update.status())) continue;
            Optional<DtRelationship> found = store.relationships.findByGameIdAndNpcId(game.getId(), npc.get().getId());
            if (found.isEmpty() || found.get().getAffection() == null) continue;
            DtRelationship rel = found.get();
            int affection = rel.getAffection();
            int friendship = rel.getFriendship();
            String status = update.status().toLowerCase();
            boolean allowed = switch (status) {
                case "confessed" -> affection >= 40 && friendship >= 30;
                case "dating" -> affection >= 60;
                case "engaged" -> affection >= 80 && friendship >= 60;
                case "married" -> "engaged".equals(rel.getRomanceStatus());
                case "broken_up" -> true;
                default -> false;
            };
            if (allowed) {
                rel.setRomanceStatus(status);
                res.bigMoment = true;
                store.setFlag(game, "big_moment_next", "1");
            } else {
                res.calc("Ignored: romance \"%s\" with %s; thresholds not met", status, npc.get().getName());
            }
        }
    }

    /** Clamped to the status rules in doc 12: duration 1-5, hard control at most 2 on the avatar, at most 5% damage. */
    private void applyStatus(DtGame game, DtCharacter avatar, StatusSpec s) {
        if (blank(s.name())) return;
        DtCharacter target = blank(s.target()) || "avatar".equalsIgnoreCase(s.target().trim()) ? avatar
                : store.findNpc(game.getId(), s.target()).orElse(null);
        if (target == null) return;
        if (target == avatar && SoulWeaponCatalog.SWORD_AND_SHIELD.equals(avatar.getSoulWeapon())
                && SoulWeaponCatalog.level(avatar.getLevel()) >= 3) {
            return;
        }

        String code = ActionResolver.slug(s.name());
        Optional<SkillTemplates.Status> known = SkillTemplates.status(code).filter(SkillTemplates.Status::hurtsOverTime);
        if (known.isPresent()) {
            store.inflict(game, target, known.get(), SkillTemplates.storyDamagePerTurn(known.get()));
            return;
        }
        List<String> blocks = GameStore.csv(s.blocks()).stream().map(String::toLowerCase).toList();
        boolean hardControl = blocks.contains("act");
        int duration = RulesHelper.clamp(s.durationTurns(), 1, 5);
        if (hardControl && target == avatar) duration = Math.min(duration, 2);

        DtStatusEffect effect = store.statusEffects.findFirstByGameIdAndCode(game.getId(), code).orElseGet(() -> {
            List<String> cures = GameStore.csv(s.cures());
            StatusDef def = new StatusDef(s.category(), s.element(), RulesHelper.clamp(s.durationTurns(), 1, 5),
                    RulesHelper.clamp(s.damagePctMaxHp(), 0, 5), blocks, "refresh", cures.isEmpty() ? List.of("rest") : cures);
            DtStatusEffect created = new DtStatusEffect();
            created.setGame(game);
            created.setCode(code);
            created.setName(cut(s.name().trim(), 255));
            created.setDefinition(GameDefs.write(def));
            return store.statusEffects.save(created);
        });

        Optional<DtActiveStatus> existing = store.activeStatuses.findByCharacterId(target.getId()).stream()
                .filter(a -> a.getStatusEffect().getId().equals(effect.getId())).findFirst();
        if (existing.isPresent()) {
            existing.get().setTurnsLeft(duration);
            return;
        }
        DtActiveStatus active = new DtActiveStatus();
        active.setGame(game);
        active.setCharacter(target);
        active.setStatusEffect(effect);
        active.setTurnsLeft(duration);
        active.setStacks(1);
        store.activeStatuses.save(active);
    }

    /**
     * Fits a learned power to its tier's numbers (doc 12). "observed" only teaches through Skill Copy, which has a slot limit
     * and can't copy starting skills.
     */
    /** Builds a skill from its template. The same name in a game is always the same skill. Null if the AI asked for something that can't exist. */
    public DtPower registerSkill(DtGame game, String name, String templateCode, String tier, String elements, String description) {
        if (blank(name) || StartingSkillCatalog.all().stream().anyMatch(k -> k.name().equalsIgnoreCase(name.trim()))) return null;
        String code = ActionResolver.slug(name);
        Optional<DtPower> existing = store.powers.findFirstByGameIdAndCode(game.getId(), code);
        if (existing.isPresent()) return existing.get();
        Optional<SkillTemplates.Template> template = SkillTemplates.find(templateCode);
        if (template.isEmpty()) return null;
        List<String> chosen = GameStore.elementsOf(elements).stream().limit(2).toList();
        PowerDef def = SkillTemplates.build(template.get(), tier, chosen, description);
        if (def == null) return null;
        DtPower power = new DtPower();
        power.setGame(game);
        power.setCode(code);
        power.setName(cut(name.trim(), 255));
        power.setType(template.get().type());
        power.setElements(String.join(",", chosen));
        power.setDefinition(GameDefs.write(def));
        return store.powers.save(power);
    }

    private boolean someoneHiddenHere(DtGame game, DtCharacter avatar) {
        DtLocation here = avatar.getLocation();
        return store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream()
                .anyMatch(c -> Boolean.TRUE.equals(c.getHiddenStrength()) && here != null && c.getLocation() != null && here.getId().equals(c.getLocation().getId()));
    }

    /**
     * A shop vendor is never S rank: the job sets the levels, unless their real strength is a secret of the story. Then each place can hold
     * only so many strong people, and the whole world only a few at S. Anyone past a limit comes down to the top of the rank below it.
     */
    private int fitNpcLevel(DtGame game, DtCharacter avatar, String occupation, int wanted, boolean hidden) {
        int[] band = Ranks.forOccupation(occupation);
        // A job caps how strong someone can be. It never raises them: a young knight-errant can still be level 10.
        int level = hidden ? wanted : Math.min(wanted, band[1]);
        DtLocation here = avatar.getLocation();
        List<DtCharacter> people = store.characters.findByGameIdAndIsPlayerFalse(game.getId()).stream().filter(c -> !"dead".equals(c.getStatus())).toList();
        long worldS = people.stream().filter(c -> c.getLevel() >= Ranks.floor("S")).count();
        if (level >= Ranks.floor("S") && worldS >= Ranks.WORLD_S_LIMIT) level = Ranks.floor("S") - 1;
        if (hidden) return level;
        List<DtCharacter> local = here == null ? List.of() : people.stream().filter(c -> c.getLocation() != null && here.getId().equals(c.getLocation().getId())).toList();
        int[] limits = Ranks.limitsFor(here == null ? null : here.getType());
        boolean sByJob = band[1] >= Ranks.floor("S");
        for (int rank = Ranks.S; rank >= Ranks.C; rank--) {
            int floor = Ranks.floor(Ranks.ORDER.get(rank));
            if (level < floor) continue;
            int limit = rank == Ranks.S ? (sByJob ? 1 : 0) : limits[rank - Ranks.C];
            long already = local.stream().filter(c -> c.getLevel() >= floor).count();
            if (already >= limit) level = floor - 1;
        }
        return level;
    }

    private boolean onSomeonesSheet(DtGame game, String power) {
        List<String> skills = new ArrayList<>();
        for (DtCharacter npc : store.characters.findByGameIdAndIsPlayerFalse(game.getId())) {
            store.skillsOf(npc).forEach(skill -> skills.add(skill.getName()));
        }
        for (DtEncounterEnemy enemy : store.enemies.findByGameId(game.getId())) {
            List<String> known = GameDefs.read(enemy.getMonster().getDefinition(), MonsterDef.class).skills();
            if (known != null) skills.addAll(known);
        }
        return skills.stream().anyMatch(skill -> skill.equalsIgnoreCase(power.trim()));
    }

    private void learnPower(DtGame game, DtCharacter avatar, PowerSpec s, int turn, Resolution res) {
        if (blank(s.name())) return;
        String source = blank(s.learnedFrom()) ? "story_event" : s.learnedFrom().toLowerCase();
        if (StartingSkillCatalog.all().stream().anyMatch(k -> k.name().equalsIgnoreCase(s.name().trim()))) return;
        if (store.findKnownPower(avatar, s.name()).isPresent()) return;

        if ("observed".equals(source)) {
            if (!store.hasSkill(avatar, StartingSkillCatalog.SKILL_COPY)) return;
            // A scene can't hand out a power by writing someone using one they don't have.
            if (!onSomeonesSheet(game, s.name())) {
                res.calc("Ignored: \"%s\" isn't on anyone's sheet, so there's nothing to copy", s.name());
                return;
            }
            long copied = store.characterPowers.findByCharacterId(avatar.getId()).stream().filter(p -> "skill_copy".equals(p.getLearnedFrom())).count();
            if (copied >= StartingSkillCatalog.copySlots(store.skillLevel(avatar))) {
                res.outcomes.add("Skill Copy has no free slot, so " + s.name() + " slips away.");
                return;
            }
            source = "skill_copy";
        } else if (!List.of("story_event", "training", "item", "level").contains(source)) {
            return;
        }

        DtPower power = registerSkill(game, s.name(), s.template(), s.tier(), s.elements(), s.description());
        if (power == null) {
            res.calc("Ignored: \"%s\" doesn't fit any skill template", s.name());
            return;
        }
        addPower(game, avatar, power, source, turn);
        res.calc("Learned %s (%s, from %s)", power.getName(), s.tier(), source);
    }

    public void grantStartingSkill(DtGame game, DtCharacter avatar, String skillId) {
        var skill = StartingSkillCatalog.find(skillId).orElseThrow();
        GameDefs.PowerDef def = new GameDefs.PowerDef("starting", "single", 0, 0, 0, 0, 0, null, 0, 0, 0, skill.description(), true);
        DtPower power = new DtPower();
        power.setGame(game);
        power.setCode(skill.skillId());
        power.setName(skill.name());
        power.setType("starting_unique");
        power.setElements(skill.element());
        power.setDefinition(GameDefs.write(def));
        store.powers.save(power);
        addPower(game, avatar, power, "starting_skill", game.getTurnNumber());
    }

    /** Everyone has Appraisal Eye, including avatars from before that was true. */
    public void ensureAppraisalEye(DtGame game, DtCharacter avatar) {
        boolean has = store.characterPowers.findByCharacterId(avatar.getId()).stream()
                .anyMatch(row -> StartingSkillCatalog.APPRAISAL_EYE.equals(row.getPower().getCode()));
        if (!has) grantStartingSkill(game, avatar, StartingSkillCatalog.APPRAISAL_EYE);
    }

    public void addPower(DtGame game, DtCharacter owner, DtPower power, String source, int turn) {
        DtCharacterPower row = new DtCharacterPower();
        row.setGame(game);
        row.setCharacter(owner);
        row.setPower(power);
        row.setLearnedFrom(source);
        row.setLearnedTurn(turn);
        row.setCooldownLeft(0);
        row.setUsesToday(0);
        store.characterPowers.save(row);
    }

    private void applyParty(DtGame game, ExtractionResult x, Resolution res) {
        for (String name : list(x.npcsJoinedParty())) {
            Optional<DtCharacter> npc = store.findNpc(game.getId(), name);
            if (npc.isEmpty() || !"alive".equals(npc.get().getStatus())) continue;
            Optional<DtRelationship> rel = store.relationships.findByGameIdAndNpcId(game.getId(), npc.get().getId());
            boolean bonded = rel.isPresent() && (rel.get().getFriendship() >= 50 || (rel.get().getAffection() != null && rel.get().getAffection() >= 60));
            // A traveler already holds a place, so becoming a companion doesn't need a free one.
            boolean hasPlace = Boolean.TRUE.equals(npc.get().getIsTraveling()) || partySize(game) < MAX_PARTY;
            if (bonded && hasPlace) {
                npc.get().setIsCompanion(true);
                npc.get().setIsTraveling(false);
                npc.get().setInScene(true);
                promote(npc.get(), TIER_MAJOR);
            } else {
                res.calc("Ignored: %s joining the party (needs Friendship 50 or Affection 60, and a free place)", npc.get().getName());
            }
        }
        for (String name : list(x.npcsLeftParty())) {
            store.findNpc(game.getId(), name).ifPresent(npc -> {
                npc.setIsCompanion(false);
                npc.setIsTraveling(false);
            });
        }
    }

    /** Named characters die only through the player's actions or a failed roll (doc 03). */
    private void applyDeaths(DtGame game, ExtractionResult x, Resolution res) {
        for (String name : list(x.npcDeaths())) {
            Optional<DtCharacter> npc = store.findNpc(game.getId(), name);
            if (npc.isEmpty()) continue;
            if (res.failedRoll || res.playerAttacked) {
                npc.get().setStatus("dead");
                npc.get().setIsCompanion(false);
                npc.get().setIsTraveling(false);
                npc.get().setSceneAlly(false);
                saveFact(game, game.getTurnNumber() + 1, npc.get().getName() + " is dead.");
            } else {
                res.calc("Ignored: death of %s; no player action or failed roll caused it", npc.get().getName());
            }
        }
    }

    /** An NPC can only take what's really unclaimed here, and only if they're alive and registered. */
    /** Scenes call the avatar by their first name, so "Afiq" means a character registered as Afiq Rahman. */
    public static boolean isAvatarName(DtCharacter avatar, String name) {
        if (name == null || name.isBlank()) return false;
        String wanted = name.trim();
        return wanted.equalsIgnoreCase(avatar.getName()) || wanted.equalsIgnoreCase(avatar.getName().split(" ")[0]);
    }

    /** Someone saying "I am Brisenna Holt" needs no AI to read, and shouldn't have to wait for a later turn to count. */
    public void noteNamesGiven(DtGame game, String scene) {
        if (scene == null) return;
        for (DtCharacter npc : store.characters.findByGameIdAndIsPlayerFalse(game.getId())) {
            String first = npc.getName().split(" ")[0];
            Pattern gives = Pattern.compile("\\b(I am|I'm|my name is|my name's|the name's|call me)\\s+" + Pattern.quote(first) + "\\b", Pattern.CASE_INSENSITIVE);
            if (gives.matcher(scene).find()) store.setFlag(game, NAME_TOLD + npc.getId(), "1");
        }
    }

    private void applyNpcCorpseClaims(DtGame game, DtCharacter avatar, ExtractionResult x, Resolution res) {
        for (NpcCorpseClaim claim : list(x.npcCorpseClaims())) {
            // People in the scene can agree that a corpse is the avatar's, and then the avatar really does own it.
            boolean forAvatar = isAvatarName(avatar, claim.npcName());
            Optional<DtCharacter> npc = forAvatar ? Optional.of(avatar) : store.findNpc(game.getId(), claim.npcName());
            if (npc.isEmpty() || "dead".equals(npc.get().getStatus())) {
                res.calc("Ignored: corpse claim by \"%s\"", claim.npcName());
                continue;
            }
            List<DtEncounterEnemy> corpses = resolver.matchUnclaimed(avatar, claim.corpseName());
            if (corpses.isEmpty()) continue;
            int quantity = claim.quantity() <= 0 ? corpses.size() : Math.min(claim.quantity(), corpses.size());
            if (forAvatar) res.calc("The others agree: %d × %s Corpse is yours", quantity, corpses.getFirst().getMonster().getName());
            resolver.claimCorpses(game, npc.get(), corpses.subList(0, quantity), res);
        }
    }

    /**
     * The extractor sometimes reports the fight already going on as a new one, which would bring more enemies out of nowhere. Those of a
     * kind already fighting only join if the scene shows them arriving.
     */
    private boolean arrivesInScene(DtGame game, DtMonster monster, String scene) {
        boolean sameKindFighting = store.enemies.findByGameIdAndActiveTrue(game.getId()).stream().anyMatch(e -> e.getMonster().getId().equals(monster.getId()));
        if (!sameKindFighting) return true;
        String[] words = monster.getName().trim().split(" ");
        String kind = Pattern.quote(words[words.length - 1]);
        return Pattern.compile("\\b(reinforcements?|(more|another|other|fresh|new|second|further)\\s+(\\w+\\s+){0,2}" + kind + "s?"
                        + "|" + kind + "s?\\s+(\\w+\\s+){0,3}(arriv\\w*|pour\\w*|emerg\\w*|appear\\w*|burst\\w*|climb\\w*|charg\\w* out|comes? out|run up))\\b", Pattern.CASE_INSENSITIVE)
                .matcher(scene == null ? "" : scene).find();
    }

    private void applyEncounter(DtGame game, ExtractionResult x, Resolution res, String scene) {
        if (x.encounterEnded()) {
            store.enemies.findByGameIdAndActiveTrue(game.getId()).forEach(e -> e.setActive(false));
            store.characters.findByGameIdAndIsPlayerFalse(game.getId()).forEach(c -> c.setSceneAlly(false));
        }
        for (EncounterSpawn spawn : list(x.encounterStart())) {
            if (blank(spawn.monsterName())) continue;
            DtCharacter leader = store.findNpc(game.getId(), spawn.leaderName()).filter(npc -> !"dead".equals(npc.getStatus())).orElse(null);
            store.monsters.findFirstByGameIdAndNameIgnoreCase(game.getId(), spawn.monsterName().trim()).ifPresent(monster -> {
                if (leader == null && !arrivesInScene(game, monster, scene)) res.calc("Ignored: %d more %s the scene doesn't show arriving", spawn.count(), monster.getName());
                else spawnEnemies(game, monster, spawn.count(), leader);
            });
        }
    }
}
