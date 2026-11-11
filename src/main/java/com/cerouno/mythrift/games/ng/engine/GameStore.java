package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.GameDefs.ItemDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.StatusDef;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.entity.*;
import com.cerouno.mythrift.core.entity.*;
import com.cerouno.mythrift.games.ng.repository.*;
import com.cerouno.mythrift.core.repository.*;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shared access to game data for the engine classes, plus the small lookups they all need.
 */
@Component
public class GameStore {

    public final DtGameRepository games;
    public final DtGameSlotRepository slots;
    public final DtStoryThreadRepository threads;
    public final DtLocationRepository locations;
    public final DtMonsterRepository monsters;
    public final DtCharacterRepository characters;
    public final DtElementAffinityRepository affinities;
    public final DtStatusEffectRepository statusEffects;
    public final DtActiveStatusRepository activeStatuses;
    public final DtPowerRepository powers;
    public final DtCharacterPowerRepository characterPowers;
    public final DtItemRepository items;
    public final DtInventoryRepository inventory;
    public final DtRelationshipRepository relationships;
    public final DtNpcRelationshipRepository npcRelationships;
    public final DtStoryFactRepository facts;
    public final DtNpcKnowledgeRepository npcKnowledge;
    public final DtTitleRepository titles;
    public final DtFactionRepository factions;
    public final DtQuestRepository quests;
    public final DtRelationshipLogRepository relationshipLogs;
    public final DtStatLogRepository statLogs;
    public final DtTurnRepository turns;
    public final DtSummaryRepository summaries;
    public final DtFlagRepository flags;
    public final DtEncounterEnemyRepository enemies;
    public final DtBookingRepository bookings;

    private static final int BOOKING_END_MINUTE = 8 * 60;
    private static final int RECENTLY_ENDED_DAYS = 3;

    /** Games with a turn or a save operation in flight. A turn takes seconds, so this stops overlapping requests. */
    private final Set<Long> busyGames = ConcurrentHashMap.newKeySet();

    public GameStore(DtGameRepository games, DtGameSlotRepository slots, DtStoryThreadRepository threads,
                     DtLocationRepository locations, DtMonsterRepository monsters, DtCharacterRepository characters,
                     DtElementAffinityRepository affinities, DtStatusEffectRepository statusEffects,
                     DtActiveStatusRepository activeStatuses, DtPowerRepository powers,
                     DtCharacterPowerRepository characterPowers, DtItemRepository items, DtInventoryRepository inventory,
                     DtRelationshipRepository relationships, DtNpcRelationshipRepository npcRelationships,
                     DtStoryFactRepository facts, DtNpcKnowledgeRepository npcKnowledge, DtFactionRepository factions,
                     DtQuestRepository quests, DtRelationshipLogRepository relationshipLogs, DtStatLogRepository statLogs,
                     DtTurnRepository turns, DtSummaryRepository summaries, DtFlagRepository flags,
                     DtEncounterEnemyRepository enemies, DtBookingRepository bookings, DtTitleRepository titles) {
        this.titles = titles;
        this.games = games;
        this.slots = slots;
        this.threads = threads;
        this.locations = locations;
        this.monsters = monsters;
        this.characters = characters;
        this.affinities = affinities;
        this.statusEffects = statusEffects;
        this.activeStatuses = activeStatuses;
        this.powers = powers;
        this.characterPowers = characterPowers;
        this.items = items;
        this.inventory = inventory;
        this.relationships = relationships;
        this.npcRelationships = npcRelationships;
        this.facts = facts;
        this.npcKnowledge = npcKnowledge;
        this.factions = factions;
        this.quests = quests;
        this.relationshipLogs = relationshipLogs;
        this.statLogs = statLogs;
        this.turns = turns;
        this.summaries = summaries;
        this.flags = flags;
        this.enemies = enemies;
        this.bookings = bookings;
    }

    public boolean tryLock(Long gameId) {
        return busyGames.add(gameId);
    }

    public void unlock(Long gameId) {
        busyGames.remove(gameId);
    }

    // ----- Character values -----

    public Attrs baseAttrs(DtCharacter c) {
        return new Attrs(c.getStrStat(), c.getDexStat(), c.getVitStat(), c.getIntStat(), c.getAgiStat(), c.getLukStat());
    }

    /** Base attributes plus the bonuses of equipped items that still have durability. */
    public Attrs effectiveAttrs(DtCharacter c) {
        int[] v = {c.getStrStat(), c.getDexStat(), c.getVitStat(), c.getIntStat(), c.getAgiStat(), c.getLukStat()};
        for (DtInventory entry : inventory.findByCharacterId(c.getId())) {
            if (entry.getSlot() == null || (entry.getDurability() != null && entry.getDurability() <= 0)) continue;
            Map<String, Integer> bonuses = itemDef(entry.getItem()).statBonuses();
            if (bonuses == null) continue;
            v[0] += bonuses.getOrDefault("STR", 0);
            v[1] += bonuses.getOrDefault("DEX", 0);
            v[2] += bonuses.getOrDefault("VIT", 0);
            v[3] += bonuses.getOrDefault("INT", 0);
            v[4] += bonuses.getOrDefault("AGI", 0);
            v[5] += bonuses.getOrDefault("LUK", 0);
        }
        return new Attrs(v[0], v[1], v[2], v[3], v[4], v[5]);
    }

    public int maxHp(DtCharacter c) {
        Attrs a = effectiveAttrs(c);
        return RulesHelper.maxHp(a.str(), a.vit());
    }

    public int maxMp(DtCharacter c) {
        return RulesHelper.maxMp(effectiveAttrs(c).intel());
    }

    public int maxStamina(DtCharacter c) {
        return (int) Math.round(RulesHelper.maxStamina(c.getLevel()) * needsOf(c).staminaMultiplier());
    }

    /** Game minutes since the start of Day 1. */
    public static long nowMinute(DtGame game) {
        return (game.getGameDay() - 1) * 1440L + game.getGameMinute();
    }

    public RulesHelper.Needs needsOf(DtCharacter c) {
        return RulesHelper.needs(nowMinute(c.getGame()), c.getAwakeSinceMinute(), c.getFedUntilMinute());
    }

    public int skillLevel(DtCharacter avatar) {
        return RulesHelper.skillLevel(avatar.getLevel());
    }

    /** Everyone starts with Appraisal Eye and it grows with their level. Choosing it at creation unlocks all of it at once. */
    public int appraisalLevel(DtCharacter avatar) {
        return hasSkill(avatar, StartingSkillCatalog.APPRAISAL_EYE) ? RulesHelper.POWER_UNLOCK_LEVELS.length : skillLevel(avatar);
    }

    /** The ordinary skills someone has, which is everything on the Skills tab of their sheet. */
    public List<DtPower> skillsOf(DtCharacter person) {
        return characterPowers.findByCharacterId(person.getId()).stream().map(DtCharacterPower::getPower)
                .filter(power -> !GameDefs.read(power.getDefinition(), GameDefs.PowerDef.class).startingSkill()).toList();
    }

    public List<DtPower> skillsOf(Long gameId, GameDefs.MonsterDef monster) {
        if (monster.skills() == null) return List.of();
        return monster.skills().stream().map(name -> powers.findFirstByGameIdAndCode(gameId, ActionResolver.slug(name))).flatMap(Optional::stream).toList();
    }

    public List<DtPower> skillsOf(DtEncounterEnemy enemy) {
        return enemy.getNpc() != null ? skillsOf(enemy.getNpc()) : skillsOf(enemy.getGame().getId(), GameDefs.read(enemy.getMonster().getDefinition(), GameDefs.MonsterDef.class));
    }

    /** The kind's numbers, with this enemy's own level and stats where it rolled them. */
    public GameDefs.MonsterDef monsterDef(DtEncounterEnemy enemy) {
        GameDefs.MonsterDef def = GameDefs.read(enemy.getMonster().getDefinition(), GameDefs.MonsterDef.class);
        if (enemy.getStats() == null || enemy.getStats().isBlank()) return def;
        GameDefs.EnemyStats s = GameDefs.read(enemy.getStats(), GameDefs.EnemyStats.class);
        return new GameDefs.MonsterDef(s.str(), s.dex(), s.vit(), s.intel(), s.agi(), s.luk(), def.elements(), def.weaknesses(), def.resistances(), def.weakPoints(),
                def.weaponName(), s.weaponBase(), s.armorBase(), def.behavior(), def.intelligent(), def.skills(), def.kind());
    }

    public int levelOf(DtEncounterEnemy enemy) {
        return enemy.getLevel() != null ? enemy.getLevel() : enemy.getMonster().getLevel();
    }

    public int xpOf(DtEncounterEnemy enemy) {
        return enemy.getLevel() != null ? RulesHelper.monsterXp(enemy.getMonster().getRankCode(), enemy.getLevel()) : enemy.getMonster().getXp();
    }

    public List<String> statusCodes(DtCharacter person) {
        return activeStatuses.findByCharacterId(person.getId()).stream().map(active -> active.getStatusEffect().getCode()).toList();
    }

    /** Puts a template's status on someone, refreshing it if they already have it. Duration counts the turn it lands on, so someone who loses a turn really does. */
    public void inflict(DtGame game, DtCharacter target, SkillTemplates.Status status) {
        inflict(game, target, status, null);
    }

    public void inflict(DtGame game, DtCharacter target, SkillTemplates.Status status, Integer damagePerTurn) {
        DtStatusEffect effect = statusEffects.findFirstByGameIdAndCode(game.getId(), status.code()).orElseGet(() -> {
            DtStatusEffect created = new DtStatusEffect();
            created.setGame(game);
            created.setCode(status.code());
            created.setName(status.name());
            created.setDefinition(GameDefs.write(new StatusDef(status.category(), null, status.duration(), 0, status.blocks(), "refresh", List.of("rest"))));
            return statusEffects.save(created);
        });
        int turns = status.blocks().contains("act") ? status.duration() + 1 : status.duration();
        Optional<DtActiveStatus> existing = activeStatuses.findByCharacterId(target.getId()).stream().filter(a -> a.getStatusEffect().getId().equals(effect.getId())).findFirst();
        if (existing.isPresent()) {
            existing.get().setTurnsLeft(turns);
            existing.get().setDamagePerTurn(damagePerTurn);
            return;
        }
        DtActiveStatus active = new DtActiveStatus();
        active.setGame(game);
        active.setCharacter(target);
        active.setStatusEffect(effect);
        active.setTurnsLeft(turns);
        active.setStacks(1);
        active.setDamagePerTurn(damagePerTurn);
        activeStatuses.save(active);
    }

    public boolean hasSkill(DtCharacter avatar, String skillId) {
        return skillId.equals(avatar.getStartingSkill());
    }

    public int affinity(DtCharacter c, String element) {
        return affinities.findByCharacterIdAndElement(c.getId(), element).map(DtElementAffinity::getAffinity).orElse(0);
    }

    public void addAffinity(DtGame game, DtCharacter c, String element, int amount) {
        DtElementAffinity row = affinities.findByCharacterIdAndElement(c.getId(), element).orElseGet(() -> {
            DtElementAffinity created = new DtElementAffinity();
            created.setGame(game);
            created.setCharacter(c);
            created.setElement(element);
            created.setAffinity(0);
            return created;
        });
        row.setAffinity(RulesHelper.clamp(row.getAffinity() + amount, 0, 100));
        affinities.save(row);
    }

    public static List<String> csv(String value) {
        if (value == null || value.isBlank()) return Collections.emptyList();
        return Arrays.stream(value.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public static List<String> elementsOf(String value) {
        return csv(value).stream().map(String::toLowerCase).filter(RulesHelper.ELEMENTS::contains).toList();
    }

    public ItemDef itemDef(DtItem item) {
        if (item.getDefinition() == null || item.getDefinition().isBlank()) {
            return new ItemDef(0, null, false, 0, null, 0, 0, 0, false, null, null, 0);
        }
        return GameDefs.read(item.getDefinition(), ItemDef.class);
    }

    public StatusDef statusDef(DtStatusEffect effect) {
        return GameDefs.read(effect.getDefinition(), StatusDef.class);
    }

    public Optional<DtInventory> equippedIn(DtCharacter c, String slot) {
        return inventory.findByCharacterId(c.getId()).stream().filter(e -> slot.equals(e.getSlot())).findFirst();
    }

    /** A carried item, by case-insensitive name, preferring an exact match over a partial one. Things owned elsewhere don't count. */
    public Optional<DtInventory> findInInventory(DtCharacter c, String name) {
        return matchByName(inventory.findByCharacterId(c.getId()).stream().filter(e -> e.getStoredAt() == null).toList(), name);
    }

    /** Anything the character owns, carried or not. Something at their current location beats the same thing elsewhere. */
    public Optional<DtInventory> findOwned(DtCharacter c, String name) {
        List<DtInventory> entries = inventory.findByCharacterId(c.getId());
        Optional<DtInventory> here = matchByName(entries.stream().filter(e -> e.getStoredAt() == null || isAtCurrentLocation(c, e)).toList(), name);
        return here.isPresent() ? here : matchByName(entries, name);
    }

    public boolean isAtCurrentLocation(DtCharacter c, DtInventory entry) {
        return entry.getStoredAt() == null
                || (c.getLocation() != null && entry.getStoredAt().getId().equals(c.getLocation().getId()));
    }

    private static Optional<DtInventory> matchByName(List<DtInventory> entries, String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        String wanted = name.toLowerCase().trim();
        Optional<DtInventory> exact = entries.stream().filter(e -> e.getQuantity() > 0 && e.getItem().getName().equalsIgnoreCase(wanted)).findFirst();
        if (exact.isPresent()) return exact;
        return entries.stream().filter(e -> e.getQuantity() > 0 && e.getItem().getName().toLowerCase().contains(wanted)).findFirst();
    }

    public Optional<DtCharacterPower> findKnownPower(DtCharacter c, String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        List<DtCharacterPower> powers = characterPowers.findByCharacterId(c.getId());
        Optional<DtCharacterPower> exact = powers.stream().filter(p -> p.getPower().getName().equalsIgnoreCase(name.trim())).findFirst();
        if (exact.isPresent()) return exact;
        // "stop time" and "time-stop" mean Time Stop. People don't quote their powers word for word.
        String wanted = sortedWords(name);
        return powers.stream().filter(p -> sortedWords(p.getPower().getName()).equals(wanted)).findFirst();
    }

    private static String sortedWords(String name) {
        return java.util.Arrays.stream(name.toLowerCase().split("[^a-z0-9]+")).filter(w -> !w.isBlank() && !List.of("my", "the", "a").contains(w)).sorted().collect(java.util.stream.Collectors.joining(" "));
    }

    public Optional<DtCharacter> findNpc(Long gameId, String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        String wanted = name.trim();
        Optional<DtCharacter> exact = characters.findFirstByGameIdAndNameIgnoreCase(gameId, wanted);
        if (exact.isPresent()) return exact.filter(c -> !c.getIsPlayer());
        String lower = wanted.toLowerCase();
        return characters.findByGameIdAndIsPlayerFalse(gameId).stream()
                .filter(c -> c.getName().toLowerCase().contains(lower) || lower.contains(c.getName().toLowerCase()))
                .findFirst();
    }

    /** Companions and allies fighting at the avatar's side right now. */
    public List<DtCharacter> fightingAllies(Long gameId) {
        return characters.findByGameIdAndIsPlayerFalse(gameId).stream()
                .filter(c -> Boolean.TRUE.equals(c.getIsCompanion()) || Boolean.TRUE.equals(c.getIsTraveling()) || Boolean.TRUE.equals(c.getSceneAlly()))
                .filter(c -> !"dead".equals(c.getStatus()))
                .toList();
    }

    // ----- Bookings -----

    /** Still running until the morning of its last day. */
    public static boolean isActive(DtBooking booking, DtGame game) {
        int day = game.getGameDay();
        return day < booking.getEndDay() || (day == booking.getEndDay() && game.getGameMinute() < BOOKING_END_MINUTE);
    }

    public boolean isAtCurrentLocation(DtCharacter c, DtBooking booking) {
        if (booking.getLocation() == null || c.getLocation() == null) return booking.getLocation() == c.getLocation();
        return booking.getLocation().getId().equals(c.getLocation().getId());
    }

    public List<DtBooking> bookingsOf(DtGame game) {
        return bookings.findByGameIdOrderByIdAsc(game.getId());
    }

    /** Running bookings, and those that ended in the last few days, so a place can still bring it up. */
    public List<DtBooking> relevantBookings(DtGame game) {
        return bookingsOf(game).stream().filter(b -> game.getGameDay() - b.getEndDay() <= RECENTLY_ENDED_DAYS).toList();
    }

    // ----- Flags -----

    public Optional<String> flag(Long gameId, String key) {
        return flags.findByGameIdAndFlagKey(gameId, key).map(DtFlag::getFlagValue);
    }

    public int flagInt(Long gameId, String key) {
        return flag(gameId, key).map(v -> {
            try {
                return Integer.parseInt(v);
            } catch (NumberFormatException e) {
                return 0;
            }
        }).orElse(0);
    }

    public void setFlag(DtGame game, String key, String value) {
        DtFlag row = flags.findByGameIdAndFlagKey(game.getId(), key).orElseGet(() -> {
            DtFlag created = new DtFlag();
            created.setGame(game);
            created.setFlagKey(key);
            return created;
        });
        row.setFlagValue(value);
        flags.save(row);
    }

    public void clearFlag(DtGame game, String key) {
        flags.findByGameIdAndFlagKey(game.getId(), key).ifPresent(flags::delete);
    }

    // ----- Logs -----

    public void logStat(DtGame game, int turn, DtCharacter c, String field, long delta, String reason) {
        DtStatLog log = new DtStatLog();
        log.setGame(game);
        log.setTurnNumber(turn);
        log.setCharacter(c);
        log.setFieldName(field);
        log.setDelta(delta);
        log.setReason(reason);
        log.setGameDay(game.getGameDay());
        statLogs.save(log);
    }

    public void logRelationship(DtGame game, int turn, DtCharacter subject, DtCharacter target, String meter, int delta, String reason) {
        DtRelationshipLog log = new DtRelationshipLog();
        log.setGame(game);
        log.setTurnNumber(turn);
        log.setSubject(subject);
        log.setTarget(target);
        log.setMeter(meter);
        log.setDelta(delta);
        log.setReason(reason);
        relationshipLogs.save(log);
    }
}
