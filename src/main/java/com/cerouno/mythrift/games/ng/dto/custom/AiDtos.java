package com.cerouno.mythrift.games.ng.dto.custom;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.util.List;

/**
 * Structured outputs of the AI roles (design doc 05). These are proposals: the engine validates and clamps
 * everything before it touches the database. Fields use "" or 0 when they don't apply.
 */
public final class AiDtos {

    private AiDtos() {
    }

    // ----- Intent parser -----

    public record IntentAction(
            @JsonPropertyDescription("One of: attack, use_power, flee, check, persuade, order_allies, use_item, equip, unequip, buy, pay, eat, sell, harvest, give, drop, claim, rest, tame, register, other")
            String type,
            @JsonPropertyDescription("For use_power: the exact name from the sheet if the player clearly means a power they have, even in other words. If they name one they don't have, what they wrote")
            String powerName,
            @JsonPropertyDescription("Who or what the action targets, as named in the scene")
            String targetName,
            @JsonPropertyDescription("Body part the player aims at, if they aim at a weak point or mean to take or ruin a limb or put out an eye. For a limb or eye, keep the side or what it holds if they said so, such as left arm, sword arm or left eye")
            String weakPoint,
            @JsonPropertyDescription("Whether this attack could really reach and affect that part, and the target really has it. A slime has no arm to cut off")
            boolean weakPointReachable,
            @JsonPropertyDescription("True only if the player clearly puts their whole body or all their strength into the blow, such as a full-strength overhead chop or slamming it down with everything they have. It costs Stamina, lands harder and is easier to dodge. False for an ordinary swing, even a fierce one")
            boolean heavyAttack,
            @JsonPropertyDescription("Item name, for use_item, equip, unequip, buy, sell, harvest, give and drop. For sell, harvest, give and drop, use the exact name of the owned item the player means")
            String itemName,
            @JsonPropertyDescription("One of: easy, normal, hard, very_hard, near_impossible")
            String difficulty,
            @JsonPropertyDescription("Stat that governs a check: STR, DEX, VIT, INT, AGI or LUK")
            String relevantStat,
            @JsonPropertyDescription("The total price in copper, for buy and pay: 1 silver = 100, 5 silver = 500, 1 gold = 10000. 3 loaves at 3 copper each is 9. The engine prefers priceSaid when it can read it")
            long moneyCostCp,
            @JsonPropertyDescription("For persuade: weak, decent, strong or excellent")
            String argumentQuality,
            @JsonPropertyDescription("True if the player describes fighting until the battle is over")
            boolean wholeFight,
            @JsonPropertyDescription("For flee: foot, spell or item")
            String fleeMethod,
            @JsonPropertyDescription("For rest: short or full. For eat, or buy when buying food to carry: how big the food is: snack, light, meal or feast. For order_allies: hold_back or attack. For persuade aimed at an enemy: surrender, leave or join, for what the player asks them to do, or empty for anything else. Empty when buying anything else")
            String restType,
            @JsonPropertyDescription("For rest: safe, camp, dangerous, hostile_magic or blessed")
            String environment,
            @JsonPropertyDescription("True only if the player explicitly unleashes their soul weapon's once-a-day ultimate attack")
            boolean weaponUltimate,
            @JsonPropertyDescription("For register: true if someone who can enroll them in the Adventurers' Guild is in the scene, such as its clerk. For sell: true if someone in the current scene would buy it, such as a merchant, clerk or trader. For give: true if the person receiving it is in the current scene. For claim, and for harvest of a corpse that isn't the avatar's yet: true if someone here could still object, such as party members or other fighters; false if no one is around or they already agreed to this in the recent scenes. For rest: true if the avatar is sleeping in a room or bed someone charges for, such as at an inn, including when they call it my room or a booking lists it, whether or not it has ended; false for camping, outdoors, their own home or a bed offered for free. For eat: true if the food is being served to them here, already paid for or freely given; false if they have neither")
            boolean recipientPresent,
            @JsonPropertyDescription("For sell, harvest, give, drop and claim: how many, where 0 means all of them. For pay: how many nights or days it covers if it is paid by time, such as a room, otherwise 0. For buy: how many items, where two days of rations is 2. For use_power Time Stop: the MP the player says to keep in reserve, otherwise 0")
            int quantity,
            @JsonPropertyDescription("Empty if this step always happens. If the player makes it depend on something: target_died, target_survived, attack_hit or attack_missed for the attack just before it; can_afford; time_stop_left; or unknown for anything else")
            String condition,
            @JsonPropertyDescription("For attack: true if the player means to keep attacking this one target until it dies, such as repeatedly until it dies. Output one attack step for it, not several")
            boolean untilDown,
            @JsonPropertyDescription("For use_item, equip, give, drop and eat: true if the thing isn't something they carry but is made or found on the spot, or is what they're wearing, such as a strip torn from their shirt, their coat, a stone off the ground, a branch, or herbs growing here. False for anything they claim to own or that would be worth having, such as a potion, a weapon or armor. For attack: true if the blow uses no real weapon, such as a thrown stone, a bite or a punch")
            boolean improvised,
            @JsonPropertyDescription("True only if the avatar spends this moment guarding, blocking, dodging or taking cover instead of attacking, such as raising a shield or ducking behind a cart. It costs Stamina")
            boolean defending,
            @JsonPropertyDescription("For buy and pay: the price exactly as it was named in the scene, in its own words and coins, such as: three copper a loaf, 1 silver a night, 2 gold 5 silver. Empty if no price has been named")
            String priceSaid) {

        public IntentAction(String type, String powerName, String targetName, String weakPoint, boolean weakPointReachable, boolean heavyAttack, String itemName,
                            String difficulty, String relevantStat, long moneyCostCp, String argumentQuality, boolean wholeFight, String fleeMethod, String restType,
                            String environment, boolean weaponUltimate, boolean recipientPresent, int quantity, String condition, boolean untilDown, boolean improvised,
                            boolean defending) {
            this(type, powerName, targetName, weakPoint, weakPointReachable, heavyAttack, itemName, difficulty, relevantStat, moneyCostCp, argumentQuality, wholeFight,
                    fleeMethod, restType, environment, weaponUltimate, recipientPresent, quantity, condition, untilDown, improvised, defending, "");
        }

        public IntentAction(String type, String powerName, String targetName, String weakPoint, boolean weakPointReachable, boolean heavyAttack, String itemName,
                            String difficulty, String relevantStat, long moneyCostCp, String argumentQuality, boolean wholeFight, String fleeMethod, String restType,
                            String environment, boolean weaponUltimate, boolean recipientPresent, int quantity, String condition, boolean untilDown, boolean improvised) {
            this(type, powerName, targetName, weakPoint, weakPointReachable, heavyAttack, itemName, difficulty, relevantStat, moneyCostCp, argumentQuality, wholeFight,
                    fleeMethod, restType, environment, weaponUltimate, recipientPresent, quantity, condition, untilDown, improvised, false);
        }

        public IntentAction(String type, String powerName, String targetName, String weakPoint, boolean weakPointReachable, boolean heavyAttack, String itemName,
                            String difficulty, String relevantStat, long moneyCostCp, String argumentQuality, boolean wholeFight, String fleeMethod, String restType,
                            String environment, boolean weaponUltimate, boolean recipientPresent, int quantity, String condition, boolean untilDown) {
            this(type, powerName, targetName, weakPoint, weakPointReachable, heavyAttack, itemName, difficulty, relevantStat, moneyCostCp, argumentQuality, wholeFight,
                    fleeMethod, restType, environment, weaponUltimate, recipientPresent, quantity, condition, untilDown, false, false);
        }

        public IntentAction(String type, String powerName, String targetName, String weakPoint, boolean weakPointReachable, boolean heavyAttack, String itemName,
                            String difficulty, String relevantStat, long moneyCostCp, String argumentQuality, boolean wholeFight, String fleeMethod, String restType,
                            String environment, boolean weaponUltimate, boolean recipientPresent, int quantity, String condition) {
            this(type, powerName, targetName, weakPoint, weakPointReachable, heavyAttack, itemName, difficulty, relevantStat, moneyCostCp, argumentQuality, wholeFight,
                    fleeMethod, restType, environment, weaponUltimate, recipientPresent, quantity, condition, false);
        }

        /** A step that always happens. */
        public IntentAction(String type, String powerName, String targetName, String weakPoint, boolean weakPointReachable, boolean heavyAttack, String itemName,
                            String difficulty, String relevantStat, long moneyCostCp, String argumentQuality, boolean wholeFight, String fleeMethod, String restType,
                            String environment, boolean weaponUltimate, boolean recipientPresent, int quantity) {
            this(type, powerName, targetName, weakPoint, weakPointReachable, heavyAttack, itemName, difficulty, relevantStat, moneyCostCp, argumentQuality, wholeFight,
                    fleeMethod, restType, environment, weaponUltimate, recipientPresent, quantity, "");
        }
    }

    public record IntentResult(List<IntentAction> actions,
                               @JsonPropertyDescription("True only if the input has no <action> tags, yet reads as the player narrating a deed in the first person rather than speaking to someone, such as: i attack the orc")
                               boolean looksLikeAction) {

        public IntentResult(List<IntentAction> actions) {
            this(actions, false);
        }
    }

    // ----- World builder -----

    public record AttrsSpec(int str, int dex, int vit, int intel, int agi, int luk) {
    }

    /** A skill for an NPC or monster. The engine sets every number from the template and tier. */
    public record SkillSpec(String name,
                            @JsonPropertyDescription("Exactly one of: strike, heavy_strike, sweep (hits everyone), bleeding_strike, stunning_strike, guard, bolt, elemental_bolt (a spell that also leaves its element's status, such as fire leaving a burn), blast (hits everyone), elemental_blast (hits everyone and leaves its element's status), heal, hex (only leaves its element's status), ward")
                            String template,
                            @JsonPropertyDescription("basic, intermediate, advanced or ultimate, fitting their level")
                            String tier,
                            @JsonPropertyDescription("One element, required for bolt, elemental_bolt, blast, elemental_blast, heal, hex and ward. Otherwise empty")
                            String element,
                            String description) {
    }

    public record NpcSpec(String name, String sex, int age, boolean bloodRelatedToAvatar, String appearance,
                          String likes, String dislikes,
                          @JsonPropertyDescription("A few words, such as warm, neutral, shy, proud, suspicious, rival")
                          String personality,
                          @JsonPropertyDescription("jealous, supportive or indifferent")
                          String romanceAttitude,
                          String occupation, int level,
                          @JsonPropertyDescription("Normal, or Elite for veterans and nobles' guards")
                          String rank,
                          AttrsSpec attributes,
                          @JsonPropertyDescription("Set only for an established bond such as a childhood friend, otherwise 0")
                          int storyFriendship,
                          @JsonPropertyDescription("Comma-separated elements this character has affinity with, at most 3")
                          String elements,
                          @JsonPropertyDescription("major for a rival, villain, love interest or anyone likely to matter long term; recurring for someone the avatar will probably deal with again, or a named bad guy; background for a passer-by")
                          String importance,
                          @JsonPropertyDescription("Comma-separated weapon, armor and notable things they really carry, such as hunting spear, leather coat")
                          String gear,
                          @JsonPropertyDescription("Fighting skills they really have, fitting their job and level, at most 3. Empty for someone who doesn't fight or has none")
                          List<SkillSpec> skills,
                          @JsonPropertyDescription("True only for a major character whose real strength is far above their job, as a secret the story can reveal, such as a retired S-rank adventurer keeping a shop. Almost always false")
                          boolean hiddenStrength) {

        public NpcSpec(String name, String sex, int age, boolean bloodRelatedToAvatar, String appearance, String likes, String dislikes, String personality,
                       String romanceAttitude, String occupation, int level, String rank, AttrsSpec attributes, int storyFriendship, String elements, String importance,
                       String gear, List<SkillSpec> skills) {
            this(name, sex, age, bloodRelatedToAvatar, appearance, likes, dislikes, personality, romanceAttitude, occupation, level, rank, attributes, storyFriendship, elements, importance, gear, skills, false);
        }

        public NpcSpec(String name, String sex, int age, boolean bloodRelatedToAvatar, String appearance, String likes, String dislikes, String personality,
                       String romanceAttitude, String occupation, int level, String rank, AttrsSpec attributes, int storyFriendship, String elements) {
            this(name, sex, age, bloodRelatedToAvatar, appearance, likes, dislikes, personality, romanceAttitude, occupation, level, rank, attributes, storyFriendship, elements, "background", null, null);
        }

        public NpcSpec(String name, String sex, int age, boolean bloodRelatedToAvatar, String appearance, String likes, String dislikes, String personality,
                       String romanceAttitude, String occupation, int level, String rank, AttrsSpec attributes, int storyFriendship, String elements, String importance) {
            this(name, sex, age, bloodRelatedToAvatar, appearance, likes, dislikes, personality, romanceAttitude, occupation, level, rank, attributes, storyFriendship, elements, importance, null, null);
        }
    }

    public record LocationSpec(String name,
                               @JsonPropertyDescription("region, city, village or dungeon")
                               String type,
                               String parentName, int levelMin, int levelMax, String description, boolean hasTeleport) {
    }

    public record FactionSpec(String name, String type, String description, int startingReputation) {
    }

    public record WeakPointSpec(String part, String requires) {
    }

    public record MonsterSpec(String name, int level,
                              @JsonPropertyDescription("weak, normal, elite or boss")
                              String rank,
                              AttrsSpec attributes,
                              @JsonPropertyDescription("Comma-separated elements")
                              String elements,
                              @JsonPropertyDescription("Comma-separated elements it is weak to")
                              String weaknesses,
                              @JsonPropertyDescription("Comma-separated elements it resists")
                              String resistances,
                              List<WeakPointSpec> weakPoints, String weaponName, int weaponBase, int armorBase,
                              String behavior, boolean intelligent,
                              @JsonPropertyDescription("people for anything that can think and talk, such as bandits, goblins or orcs; beast for animals and monsters that act on instinct; mindless for undead, constructs and swarms")
                              String kind,
                              @JsonPropertyDescription("Fighting skills it really has, at most 2. Empty if it only has plain blows")
                              List<SkillSpec> skills,
                              @JsonPropertyDescription("The lowest level this kind of creature has anywhere in the world. Weak vermin start at 1, dragons at 60")
                              int levelMin,
                              @JsonPropertyDescription("The highest level this kind of creature has anywhere, at most 10 above levelMin")
                              int levelMax) {

        public MonsterSpec(String name, int level, String rank, AttrsSpec attributes, String elements, String weaknesses, String resistances,
                           List<WeakPointSpec> weakPoints, String weaponName, int weaponBase, int armorBase, String behavior, boolean intelligent, String kind) {
            this(name, level, rank, attributes, elements, weaknesses, resistances, weakPoints, weaponName, weaponBase, armorBase, behavior, intelligent, kind, null, 0, 0);
        }

        public MonsterSpec(String name, int level, String rank, AttrsSpec attributes, String elements, String weaknesses, String resistances,
                           List<WeakPointSpec> weakPoints, String weaponName, int weaponBase, int armorBase, String behavior, boolean intelligent, String kind, List<SkillSpec> skills) {
            this(name, level, rank, attributes, elements, weaknesses, resistances, weakPoints, weaponName, weaponBase, armorBase, behavior, intelligent, kind, skills, 0, 0);
        }
    }

    public record ItemSpec(String name,
                           @JsonPropertyDescription("weapon, armor, potion, food, artifact, spellbook, key, material or other")
                           String type,
                           @JsonPropertyDescription("common, uncommon, rare, epic or legendary")
                           String rarity,
                           long priceCp, int quantity,
                           @JsonPropertyDescription("loot, purchase, quest, gift or found")
                           String source,
                           String description, int weaponBase,
                           @JsonPropertyDescription("heavy, finesse or ranged")
                           String weaponStyle,
                           boolean twoHanded, int armorBase,
                           @JsonPropertyDescription("weapon, secondary, helmet, body, arms, legs or accessory")
                           String equipSlot,
                           @JsonPropertyDescription("For potions: minor, standard, greater or elixir. For food: snack, light, meal or feast. Otherwise empty")
                           String potionTier,
                           @JsonPropertyDescription("For potions: hp or mp")
                           String potionRestores,
                           @JsonPropertyDescription("For armor: heavy (plate), medium (chain or leather), light, or cloth (robes). Empty otherwise")
                           String armorWeight) {

        public ItemSpec(String name, String type, String rarity, long priceCp, int quantity, String source, String description, int weaponBase,
                        String weaponStyle, boolean twoHanded, int armorBase, String equipSlot, String potionTier, String potionRestores) {
            this(name, type, rarity, priceCp, quantity, source, description, weaponBase, weaponStyle, twoHanded, armorBase, equipSlot, potionTier, potionRestores, "");
        }
    }

    public record QuestSpec(String title, String giverName, String locationName,
                            @JsonPropertyDescription("F, E, D, C, B, A or S")
                            String rank,
                            String objective, long rewardCp, int deadlineDay,
                            @JsonPropertyDescription("available or active")
                            String status,
                            @JsonPropertyDescription("True if the Adventurers' Guild posts it, on its board or through its clerk, so only members can take it. False for a private request someone makes themselves")
                            boolean guild) {

        public QuestSpec(String title, String giverName, String locationName, String rank, String objective, long rewardCp, int deadlineDay, String status) {
            this(title, giverName, locationName, rank, objective, rewardCp, deadlineDay, status, false);
        }
    }

    public record PowerSpec(String name,
                            @JsonPropertyDescription("Exactly one of: strike, heavy_strike, sweep (hits everyone), bleeding_strike, stunning_strike, guard, bolt, elemental_bolt (a spell that also leaves its element's status, such as fire leaving a burn), blast (hits everyone), elemental_blast (hits everyone and leaves its element's status), heal, hex (only leaves its element's status), ward")
                            String template,
                            @JsonPropertyDescription("basic, intermediate, advanced or ultimate")
                            String tier,
                            @JsonPropertyDescription("Comma-separated elements. A spell needs 1 or 2, and the first decides its status")
                            String elements,
                            String description,
                            @JsonPropertyDescription("story_event, training, item or level. Use observed if an enemy or NPC merely used it in the scene")
                            String learnedFrom) {
    }

    public record StatusSpec(
            @JsonPropertyDescription("The character it affects: avatar, or an NPC's name")
            String target,
            String name,
            @JsonPropertyDescription("damage_over_time, control, debuff or buff")
            String category,
            String element, int durationTurns, int damagePctMaxHp,
            @JsonPropertyDescription("Comma-separated: cast_spells, act")
            String blocks,
            @JsonPropertyDescription("Comma-separated ways to cure it; at least one")
            String cures) {
    }

    public record EncounterSpawn(String monsterName, int count,
                                 @JsonPropertyDescription("The registered name of a named character who fights among these enemies, such as a bandit leader. Otherwise empty")
                                 String leaderName) {

        public EncounterSpawn(String monsterName, int count) {
            this(monsterName, count, "");
        }
    }

    // ----- State extractor -----

    public record RelationshipChange(String npcName,
                                     @JsonPropertyDescription("friendship or affection")
                                     String meter,
                                     int delta,
                                     @JsonPropertyDescription("minor, moderate, major or story")
                                     String eventSize,
                                     String reason) {
    }

    public record NpcRelationshipChange(String npcA, String npcB, int friendshipDelta, String label) {
    }

    public record NpcLearns(String npcName, String fact) {
    }

    public record NameQuantity(String name, int quantity) {
    }

    public record ReputationChange(String factionName, int delta,
                                   @JsonPropertyDescription("minor, moderate, major or story")
                                   String eventSize,
                                   String reason) {
    }

    public record QuestUpdate(String title,
                              @JsonPropertyDescription("active, completed, failed or expired")
                              String status) {
    }

    public record NpcCorpseClaim(@JsonPropertyDescription("Who takes it: an NPC, or the avatar's name if those with a say agree it's the avatar's")
                                 String npcName,
                                 @JsonPropertyDescription("The unclaimed corpse they take, by name")
                                 String corpseName,
                                 int quantity) {
    }

    public record RomanceUpdate(String npcName,
                                @JsonPropertyDescription("confessed, dating, engaged, married or broken_up")
                                String status) {
    }

    /**
     * The API limits how large a structured output's schema can be, so extraction runs as up to three calls. This first one
     * is always made; its two flags decide whether the other two are needed.
     */
    public record StateChanges(
            List<RelationshipChange> relationshipChanges,
            List<NpcRelationshipChange> npcRelationshipChanges,
            List<NpcLearns> npcLearns,
            List<NameQuantity> itemsLost,
            @JsonPropertyDescription("Copper newly received in this scene only: 100 copper = 1 silver, 10000 copper = 1 gold. 0 if the avatar received none")
            long moneyGainedCp,
            @JsonPropertyDescription("loot, quest or wage; empty if no money was gained. Never sales, which the engine handles")
            String moneySource,
            int xpGain,
            @JsonPropertyDescription("quest, milestone, discovery or training; empty if none. Never for defeated enemies")
            String xpSource,
            int fameDelta,
            List<String> newFacts,
            @JsonPropertyDescription("Name of the place the avatar is now in, if they moved; otherwise empty")
            String locationChange,
            int timePassedMinutes,
            List<ReputationChange> reputationChanges,
            List<QuestUpdate> questUpdates,
            List<RomanceUpdate> romanceUpdates,
            List<EncounterSpawn> encounterStart,
            boolean encounterEnded,
            List<String> npcsJoinedParty,
            List<String> npcsLeftParty,
            List<String> npcDeaths,
            @JsonPropertyDescription("Unclaimed corpses an NPC clearly takes for themselves in this scene")
            List<NpcCorpseClaim> npcCorpseClaims,
            @JsonPropertyDescription("True if the scene names any person, place, faction or quest that isn't registered yet")
            boolean introducesPeoplePlacesOrQuests,
            @JsonPropertyDescription("True if the scene introduces an unregistered monster type, or the avatar gains an item, a status effect or a power. Anything someone hands over to the avatar counts, such as tusks from a shared kill")
            boolean introducesMonstersItemsOrPowers) {
    }

    public record WorldAdditions(List<NpcSpec> newNpcs, List<LocationSpec> newLocations, List<FactionSpec> newFactions,
                                 List<QuestSpec> newQuests) {
    }

    public record MonsterAdditions(List<MonsterSpec> newMonsters) {
    }

    public record GainAdditions(List<ItemSpec> itemsGained, List<StatusSpec> statusesApplied, List<PowerSpec> powersLearned) {
    }

    /** All the proposals of a turn, merged. */
    public record ExtractionResult(
            List<RelationshipChange> relationshipChanges,
            List<NpcRelationshipChange> npcRelationshipChanges,
            List<NpcLearns> npcLearns,
            List<ItemSpec> itemsGained,
            List<NameQuantity> itemsLost,
            long moneyGainedCp,
            @JsonPropertyDescription("loot, quest or wage; empty if no money was gained. Never sales, which the engine handles")
            String moneySource,
            int xpGain,
            @JsonPropertyDescription("quest, milestone, discovery or training; empty if none. Never for defeated enemies")
            String xpSource,
            int fameDelta,
            List<String> newFacts,
            @JsonPropertyDescription("Name of the place the avatar is now in, if they moved; otherwise empty")
            String locationChange,
            int timePassedMinutes,
            List<NpcSpec> newNpcs,
            List<LocationSpec> newLocations,
            List<FactionSpec> newFactions,
            List<ReputationChange> reputationChanges,
            List<QuestSpec> newQuests,
            List<QuestUpdate> questUpdates,
            List<RomanceUpdate> romanceUpdates,
            List<MonsterSpec> newMonsters,
            List<EncounterSpawn> encounterStart,
            boolean encounterEnded,
            List<StatusSpec> statusesApplied,
            List<PowerSpec> powersLearned,
            List<String> npcsJoinedParty,
            List<String> npcsLeftParty,
            List<String> npcDeaths,
            List<NpcCorpseClaim> npcCorpseClaims) {
    }

    // ----- Prologue and story planner -----

    public record PrologueResult(LocationSpec location, List<NpcSpec> party, List<NpcCard> cards) {

        public PrologueResult(LocationSpec location, List<NpcSpec> party) {
            this(location, party, List.of());
        }
    }

    // ----- Character cards -----

    public record Bond(String otherName,
                       @JsonPropertyDescription("How this person feels about them, in a few words")
                       String label,
                       @JsonPropertyDescription("-30 to 30")
                       int friendship) {
    }

    public record NpcCard(String name,
                          @JsonPropertyDescription("How they talk: rhythm, habits and favorite words")
                          String voice,
                          @JsonPropertyDescription("Two or three lines only this person would say")
                          List<String> sampleLines,
                          @JsonPropertyDescription("What they want, and why, concretely")
                          String want,
                          String fear,
                          @JsonPropertyDescription("Something they refuse to do, even under pressure")
                          String wontDo,
                          @JsonPropertyDescription("How they act when scared, angry or facing the unknown")
                          String underPressure,
                          @JsonPropertyDescription("What they do when a fight turns against them")
                          String whenLosing,
                          @JsonPropertyDescription("When they break in a fight: never, first_death, hurt, badly_hurt, half_down, impossible or trouble")
                          String breaksWhen,
                          @JsonPropertyDescription("What they do when they break: flee, surrender or stay")
                          String losingAction,
                          @JsonPropertyDescription("Something they hide. Empty for anyone but a major character")
                          String secret,
                          @JsonPropertyDescription("How they feel right now, and what's on their mind")
                          String mood,
                          @JsonPropertyDescription("calm, afraid, angry, proud, grateful, suspicious, shaken, curious, happy or grieving")
                          String moodTag,
                          @JsonPropertyDescription("What they call the avatar. Empty if they have no name for them yet")
                          String callsAvatar,
                          @JsonPropertyDescription("How they feel about others in the group")
                          List<Bond> bonds,
                          @JsonPropertyDescription("One specific thing that happened to them, and what it still makes them do today. Name the event, who was involved and the habit it left")
                          String wound) {

        public NpcCard(String name, String voice, List<String> sampleLines, String want, String fear, String wontDo, String underPressure, String whenLosing,
                       String breaksWhen, String losingAction, String secret, String mood, String moodTag, String callsAvatar, List<Bond> bonds) {
            this(name, voice, sampleLines, want, fear, wontDo, underPressure, whenLosing, breaksWhen, losingAction, secret, mood, moodTag, callsAvatar, bonds, "");
        }
    }

    public record NpcUpdate(String name,
                            @JsonPropertyDescription("How they feel now and what's on their mind, if the scene changed it. Otherwise empty")
                            String mood,
                            @JsonPropertyDescription("calm, afraid, angry, proud, grateful, suspicious, shaken, curious, happy or grieving. Empty if unchanged")
                            String moodTag,
                            @JsonPropertyDescription("What they now call the avatar, if the scene shows it. Otherwise empty")
                            String callsAvatar,
                            @JsonPropertyDescription("Their current guess at how the avatar does what they've seen, in a few words from their side, such as: enchanted boots. Only if the scene shows them forming or changing one. Otherwise empty")
                            String theory,
                            @JsonPropertyDescription("A new name, only if someone known by a description such as Goblin is given or tells a real name in this scene. Otherwise empty")
                            String newName,
                            @JsonPropertyDescription("Everything they now carry, comma-separated, only if the scene shows them gaining or losing a weapon or armor, or shows what they carry when their card lists nothing. Otherwise empty")
                            String gear) {

        public NpcUpdate(String name, String mood, String moodTag, String callsAvatar) {
            this(name, mood, moodTag, callsAvatar, "", "", "");
        }

        public NpcUpdate(String name, String mood, String moodTag, String callsAvatar, String theory, String newName) {
            this(name, mood, moodTag, callsAvatar, theory, newName, "");
        }

        public NpcUpdate(String name, String mood, String moodTag, String callsAvatar, String theory) {
            this(name, mood, moodTag, callsAvatar, theory, "", "");
        }
    }

    public record TitleHeard(String title,
                             @JsonPropertyDescription("Who said it")
                             String saidBy,
                             @JsonPropertyDescription("True if the name is meant to frighten, such as The Hell Demon")
                             boolean fearsome) {
    }

    /** Who is here and how they feel. Separate from StateChanges, because structured outputs have a size limit. */
    public record PeopleUpdates(
            @JsonPropertyDescription("Registered names of everyone physically in this scene at its end")
            List<String> peoplePresent,
            List<NpcUpdate> npcUpdates,
            List<TitleHeard> titlesHeard,
            @JsonPropertyDescription("People who agree in this scene, or are hired, to travel with the avatar without being sworn companions")
            List<String> travelersJoined,
            List<String> travelersLeft,
            @JsonPropertyDescription("Registered people who became clearly important to the story in this scene, such as a rival or love interest")
            List<String> becameImportant,
            @JsonPropertyDescription("True only if enemies in this scene show they've heard a frightening name or story about the avatar")
            boolean enemiesHeardFearsomeName,
            @JsonPropertyDescription("Registered names of people the avatar now knows by name, because in this scene they told him, someone introduced them to him, or he used the name himself. A name only shouted to someone else doesn't count")
            List<String> namesToldToAvatar,
            @JsonPropertyDescription("Registered names of people listed as away who this scene shows actually arriving where the avatar is: walking in, catching up on the road, being brought. Not someone who was simply already there in the recent scenes")
            List<String> arrived) {

        public PeopleUpdates(List<String> peoplePresent, List<NpcUpdate> npcUpdates, List<TitleHeard> titlesHeard, List<String> travelersJoined,
                             List<String> travelersLeft, List<String> becameImportant, boolean enemiesHeardFearsomeName, List<String> namesToldToAvatar) {
            this(peoplePresent, npcUpdates, titlesHeard, travelersJoined, travelersLeft, becameImportant, enemiesHeardFearsomeName, namesToldToAvatar, List.of());
        }

        public PeopleUpdates(List<String> peoplePresent, List<NpcUpdate> npcUpdates, List<TitleHeard> titlesHeard, List<String> travelersJoined,
                             List<String> travelersLeft, List<String> becameImportant, boolean enemiesHeardFearsomeName) {
            this(peoplePresent, npcUpdates, titlesHeard, travelersJoined, travelersLeft, becameImportant, enemiesHeardFearsomeName, List.of(), List.of());
        }
    }

    public record SceneEdit(@JsonPropertyDescription("The whole unclear sentence or line of dialogue, copied exactly from the scene")
                            String original,
                            @JsonPropertyDescription("The same thing said clearly")
                            String replacement) {
    }

    public record SceneEdits(List<SceneEdit> edits) {
    }

    public record OffscreenAction(String npcName,
                                  @JsonPropertyDescription("Something small they did while away from the avatar, such as asking around about them")
                                  String action) {
    }

    public record ThreadSpec(String title, String plan,
                             @JsonPropertyDescription("seeded, active, climax, resolved or abandoned")
                             String status) {
    }

    public record TurnOptionsResult(
            @JsonPropertyDescription("Exactly 3 different responses the player could send next, written as the player would type them")
            List<String> options) {
    }

    public record StoryPlanResult(List<ThreadSpec> threads,
                                  @JsonPropertyDescription("A short hint for the narrator on how to develop the plot next")
                                  String narratorNote,
                                  @JsonPropertyDescription("Small things major characters away from the avatar have been doing, at most 2")
                                  List<OffscreenAction> offscreen) {

        public StoryPlanResult(List<ThreadSpec> threads, String narratorNote) {
            this(threads, narratorNote, List.of());
        }
    }
}
