package com.cerouno.mythrift.games.ng.dto.custom;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * JSON shapes of the game API, as agreed with ng-ui. See docs/game_api.md.
 */
public final class GameDtos {

    private GameDtos() {
    }

    // ----- Catalog -----

    public record SkillLevelDto(int level, String summary) {
    }

    public record StartingSkillDto(String skillId, String name, String element, String activation, String description,
                                   List<SkillLevelDto> levels) {
    }

    public record WeaponLevelDto(int level, int unlocksAtCharacterLevel, double damageMultiplier, String summary) {
    }

    public record StartingWeaponDto(String weaponId, String name, String mainStat, String style, String description,
                                    List<WeaponLevelDto> levels) {
    }

    public record WeaponLevelProgressDto(int level, int unlocksAtCharacterLevel, double damageMultiplier, String summary, boolean unlocked) {
    }

    /** The avatar's soul-bound weapon as it stands now, with every level so the player can see what's coming. */
    public record SoulWeaponDto(String weaponId, String name, String mainStat, String description, int level, double damageMultiplier,
                                Integer nextUnlockAtLevel, List<String> unlockedPowers, List<WeaponLevelProgressDto> levels) {
    }

    public record PowerLevelDto(int level, int unlocksAtCharacterLevel, String summary, boolean unlocked) {
    }

    /**
     * The avatar's combat numbers now. Percentages are 0-100. blockChancePercent and dodgeChancePercent are null without a
     * weapon that gives them. The weapon's level multiplier is already included in physicalAttack and spellPower.
     */
    public record CombatStatsDto(double physicalAttack, String attackStyle, boolean ignoresArmor, double spellPower, double armorRating,
                                 double physicalMitigationPercent, double accuracyPercent, double evasionPercent, double critChancePercent,
                                 double critDamagePercent, int speed, Integer blockChancePercent, Integer dodgeChancePercent,
                                 double wardRating, double spellMitigationPercent) {
    }

    // ----- Requests -----

    /** JSON name of the INT stat is "int", which isn't a legal Java identifier. */
    public record StatPointsDto(int str, int dex, int vit,
                                @com.fasterxml.jackson.annotation.JsonProperty("int") int intel,
                                int agi, int luk) {
        public int total() {
            return str + dex + vit + intel + agi + luk;
        }
    }

    /** details is the avatar's personality and appearance, in the player's own words. */
    public record CreateGameRequest(String name, String sex, String details, StatPointsDto statPoints,
                                    String startingSkillId, String startingWeaponId) {
    }

    public record GameIdRequest(Long gameId) {
    }

    public record SaveSlotRequest(Long gameId, Integer slot) {
    }

    /** slot is "auto", or 1 to 3. */
    public record LoadSlotRequest(Long gameId, Object slot) {
    }

    public record SpendPointsRequest(Long gameId, StatPointsDto points) {
    }

    public record SubmitTurnRequest(Long gameId, String input, Integer expectedTurnNumber) {
    }

    /** role is "player" or "helper". */
    public record ChatMessageDto(String role, String text) {
    }

    public record AskRequest(Long gameId, String question, List<ChatMessageDto> history) {
    }

    public record AskResponse(String answer) {
    }

    // ----- Responses -----

    public record GameSummaryDto(Long gameId, String avatarName, int level, int gameDay, int turnNumber,
                                 boolean isGameOver, LocalDateTime updatedAt) {
    }

    public record CreateGameResponse(Long gameId, int turnNumber, String narration, StatusDto state, List<String> options, List<StatChangeDto> changes,
                                     List<HighlightDto> highlights) {
    }

    /** A name to mark in a scene. side is ally, enemy or neutral. */
    /** kind and targetId say whose sheet the name opens. Turns saved before sheets existed have neither, so the name is used instead. */
    public record HighlightDto(String name, String side, String kind, Long targetId) {
    }

    public record SheetFactDto(String label, String value) {
    }

    /** state is revealed, hidden, locked (the Eye's level is too low), beyond (they're far too strong) or empty (nothing to find). Facts only come with revealed. */
    public record SheetSectionDto(String key, String label, String tab, String state, int needsEyeLevel, List<SheetFactDto> facts) {
    }

    public record CreatureSheetDto(String kind, Long targetId, String name, int eyeLevel, int mpCost, int mp, List<SheetSectionDto> sections) {
    }

    public record RevealSectionRequest(Long gameId, String kind, Long targetId, String name, String section) {
    }

    public record RevealResultDto(CreatureSheetDto sheet, StatusDto status) {
    }

    /** How one enemy stood when the turn ended. state is fighting, dead, fled, surrendered or joined; health is barely hurt, wounded, badly wounded or near death. */
    public record FightEntryDto(String name, String state, String health) {
    }

    /** One change to a stat. Money is signed copper. */
    public record StatChangeDto(String stat, long delta, String reason) {
    }

    /** gameDay is null for changes logged before days were recorded. */
    public record LedgerEntryDto(int turnNumber, String stat, long delta, String reason, Integer gameDay) {
    }

    /** slot is "auto", or 1 to 3. */
    public record SlotDto(Object slot, boolean empty, Integer turnNumber, Integer gameDay, String locationName,
                          LocalDateTime savedAt) {
    }

    public record LoadSlotResponse(int turnNumber, StatusDto state) {
    }

    public record TurnResultDto(String status, int turnNumber, String blockedReason, String narration,
                                Boolean isGameOver, StatusDto state, List<String> options, List<StatChangeDto> changes,
                                List<HighlightDto> highlights, List<FightEntryDto> fightReport) {
        public static TurnResultDto blocked(int turnNumber, String reason) {
            return new TurnResultDto("BLOCKED", turnNumber, reason, null, null, null, null, null, null, null);
        }

        public static TurnResultDto resolved(int turnNumber, String narration, boolean gameOver, StatusDto state, List<String> options, List<StatChangeDto> changes,
                                             List<HighlightDto> highlights, List<FightEntryDto> fightReport) {
            return new TurnResultDto("RESOLVED", turnNumber, null, narration, gameOver, state, options, changes, highlights, fightReport);
        }
    }

    public record TurnHistoryDto(int turnNumber, String playerInput, String narration, List<String> options, List<StatChangeDto> changes,
                                 List<HighlightDto> highlights, List<FightEntryDto> fightReport) {
    }

    public record CalculationDto(int turnNumber, String text) {
    }

    public record AiUsageTurnDto(int turnNumber, int calls, long inputTokens, long outputTokens, double costUsd) {
    }

    public record AiUsageRoleDto(String role, int calls, long inputTokens, long outputTokens, double costUsd) {
    }

    /** Estimated from listed prices. averageCostPerTurnUsd covers played turns, leaving out game creation and helper questions. */
    public record AiUsageDto(double totalCostUsd, int calls, long inputTokens, long outputTokens, double averageCostPerTurnUsd,
                             List<AiUsageRoleDto> byRole, List<AiUsageTurnDto> recentTurns) {
    }

    // ----- State panels -----

    public record AffinityDto(String element, int value) {
    }

    public record StatusEffectDto(String statusId, String name, int turnsLeft, int stacks) {
    }

    public record StatusAttributesDto(int str, int dex, int vit,
                                      @com.fasterxml.jackson.annotation.JsonProperty("int") int intel,
                                      int agi, int luk) {
    }

    public record StatusDto(String name, String sex, String details, int level, int xp, int xpToNext,
                            int hp, int maxHp, int mp, int maxMp, int stamina, int maxStamina, long moneyCp,
                            StatusAttributesDto attributes, int unspentPoints, List<AffinityDto> affinities,
                            List<StatusEffectDto> statuses, int gameDay, int gameMinute, Long locationId,
                            String locationName, int fame, String guildRank, SoulWeaponDto weapon, CombatStatsDto combat,
                            List<UnclaimedCorpseDto> unclaimedCorpsesHere, List<BookingDto> bookings, NeedsDto needs) {
    }

    /** hunger is Fine, Hungry, Very hungry or Starving; tiredness is Fine, Tired, Exhausted or Collapsing. */
    public record NeedsDto(String hunger, int hoursUntilHungry, int hoursHungry, String tiredness, int hoursAwake, List<String> effects) {
    }

    /** A running booking, or one that ended in the last few days. nightsLeft is 0 once it has ended. */
    public record BookingDto(Long bookingId, String label, Long locationId, String locationName, int startDay, int endDay, int nightsLeft, boolean active) {
    }

    /** Corpses at the avatar's current place that nobody owns yet. */
    public record UnclaimedCorpseDto(String name, int quantity, long sellValueCp) {
    }

    public record InventoryEntryDto(Long itemId, String name, String type, String rarity, int quantity, String slot,
                                    Integer durability, Integer maxDurability, String description, int weaponBase, String weaponStyle,
                                    boolean twoHanded, int armorBase, Map<String, Integer> statBonuses, int hpRestore, int mpRestore,
                                    boolean fullRestore, long sellValueCp, Long storedAtLocationId, String storedAtLocationName, int wardBase) {
    }

    public record PowerCostDto(int mp, int stamina, long money) {
    }

    public record PowerEntryDto(Long powerId, String name, String type, List<String> elements, Integer level,
                                PowerCostDto cost, int cooldownLeft, Integer usesLeftToday, String description,
                                Integer nextUnlockAtLevel, List<PowerLevelDto> levels) {
    }

    public record RelationshipEntryDto(Long npcId, String name, String friendshipTier, String affectionTier,
                                       Integer friendship, Integer affection, String romanceStatus,
                                       boolean isCompanion, boolean isTraveling, String status) {
    }

    public record TitleEntryDto(Long titleId, String name, String firstHeardFrom, String place, int gameDay, int turnNumber) {
    }

    public record QuestEntryDto(Long questId, String title, String giverName, String locationName, String rank,
                                String objective, String reward, Integer deadlineDay, String status) {
    }

    public record LocationEntryDto(Long locationId, String name, String type, Long parentId, Integer levelMin,
                                   Integer levelMax, String description, boolean hasTeleport) {
    }

    public record MapDto(Long currentLocationId, List<LocationEntryDto> locations) {
    }

    public record FactionEntryDto(Long factionId, String name, String type, String description, int reputation,
                                  String tier) {
    }
}
