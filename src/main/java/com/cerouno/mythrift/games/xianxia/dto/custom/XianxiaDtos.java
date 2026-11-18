package com.cerouno.mythrift.games.xianxia.dto.custom;

import com.cerouno.mythrift.games.xianxia.world.explore.Move;
import com.cerouno.mythrift.games.xianxia.world.life.Attribute;
import com.cerouno.mythrift.games.xianxia.world.life.StartingOption;

import java.util.List;
import java.util.Map;

/** Request and response bodies of the xianxia API (docs/games/xianxia/api.md). */
public final class XianxiaDtos {

    private XianxiaDtos() {
    }

    // ---- Requests ----

    public record CreateWorldRequest(String name) {
    }

    public record WorldIdRequest(Long worldId) {
    }

    /** Asks the narrator to write a scene (13-events-and-narrator.md). */
    public record NarrateRequest(Long worldId, Long sceneId) {
    }

    /** Picks one of the pending starting options by its key, and names the character. */
    /**
     * @param art the starting manual's art (volume 1); @param weapon the starting weapon's item id; both optional
     * @param roots the root elements chosen, for a start that lets the player choose (StartingOption.chooseRoots): as
     *              many as it has, common elements; null keeps its own
     */
    public record StartLifeRequest(Long worldId, String optionKey, String name, String insight, String art, String weapon, String gender,
                                   List<String> roots) {
        public StartLifeRequest(Long worldId, String optionKey, String name, String insight, String art, String weapon) {
            this(worldId, optionKey, name, insight, art, weapon, null, null);
        }
    }

    /**
     * One action. {@code type}: MEDITATE (root, until, cycles), BREAKTHROUGH (root), REST (days), SET_FOCUS (focus),
     * SPEND_BRANCH_POINTS (branch, points), EXPLORE (days), TRAVEL (to), FIGHT (move), AUTO_FIGHT, CHOOSE (choice),
     * BUY (shop, item, count), SELL (item, count), USE (item), EQUIP (item), UNEQUIP (slot), TAKE_MISSION (mission),
     * HAND_IN (mission), GUARD_DUTY (mission), TREASURY_BUY (item), PROMOTE. {@code root} is QI or
     * BODY; {@code until} is CYCLES, LAYER or BREAKTHROUGH.
     */
    public record ActionRequest(Long worldId, String type, String root, String until, Double cycles, Integer days,
                                Map<Attribute, Integer> focus, String branch, Integer points, String to, Move move,
                                String choice, String shop, String item, Integer count, String slot, String mission,
                                List<String> skills) {
        public ActionRequest(Long worldId, String type, String root, String until, Double cycles, Integer days,
                             Map<Attribute, Integer> focus, String branch, Integer points, String to, Move move,
                             String choice, String shop, String item, Integer count, String slot, String mission) {
            this(worldId, type, root, until, cycles, days, focus, branch, points, to, move, choice, shop, item, count, slot, mission, null);
        }
    }

    // ---- Responses ----

    public record WorldSummary(Long id, String name, int day, String date, int lifeNumber, String status, String realm) {
    }

    /**
     * A world and its current life. {@code status}: CHOOSING (pick one of {@code options}) or ALIVE.
     */
    public record WorldView(Long id, String name, int day, String date, String status, int lifeNumber,
                            List<StartingOption> options, CharacterView character, List<SceneView> recentScenes,
                            RegionView region, FightView fight, EventView event, PastLifeView pastLife,
                            SecretRealmView secretRealm, StartingKit startingKit, AbodeView abode, OwnSectView ownSect,
                            FoundingView founding, AuctionView auction, List<SpiritView> spirits,
                            List<LordView> lords) {
    }

    /**
     * A Region Lord (29-abodes-founding-and-lords.md, section 5) and how it stands with this life: {@code status} FREE
     * (with {@code reason}), BEATEN, or CONTESTED (services, veins and roads to higher tiers closed; {@code toll} asked by
     * its men). {@code here}: the character is in its region (CHALLENGE_LORD).
     */
    public record LordView(String region, String regionName, String name, String kind, int level, int followers, int followerLevel,
                           String follower, String status, String reason, boolean sanctioned, boolean deathFight, String line,
                           boolean here, long toll) {
    }

    /**
     * A lot being bid on (29-abodes-founding-and-lords.md, section 4): {@code BID} with choice RAISE, RAISE_HARD or PASS;
     * a lot is opened with BID, the auction house's shop id and the lot's key (choice OPEN). Rivals' budgets stay hidden.
     */
    public record AuctionView(String shop, String lot, String name, long price, long bid, long raiseTo, long raiseHardTo,
                              String leader, boolean youLead, int round, List<AuctionRivalView> rivals, List<String> log) {
    }

    public record AuctionRivalView(String name, List<String> traits, boolean out, boolean rival, boolean leading) {
    }

    /** An artifact spirit in one of your treasures: its stage, fights won, fights to its next stage, and what it gives. */
    public record SpiritView(String item, String itemName, String name, String temper, String stage, int wins, int toNext,
                             boolean needsBreakthrough, String gives, String voice, boolean worn) {
    }

    /**
     * The sect this life founded (29-abodes-founding-and-lords.md, section 2). Actions at its seat: {@code RECRUIT},
     * {@code TAKE_DISCIPLE} / {@code PROMOTE_DISCIPLE} (choice = NPC id), {@code POST_MISSION} (choice = HUNT/GATHER/DELIVER/GUARD,
     * item = NORMAL/ELITE/BOSS, mission = disciple id, count = tier), {@code SECT_BUILD} (item = building), {@code SECT_TREASURY}
     * (choice = TAKE/GIVE, count = stones), {@code DECLARE_WAR} (choice = sect id); anywhere: {@code SECT_STIPEND} (HALF/FULL/GENEROUS).
     */
    public record OwnSectView(String id, String name, String grade, String region, String regionName, boolean here, int reputation,
                              String alignment, long treasury, double stipendShare, LedgerView ledger, List<DiscipleView> disciples,
                              int discipleCap, List<CandidateView> candidates, String recruitWhyNot, long recruitCost,
                              List<PostedView> missions, int missionsAtOnce, List<SectBuildingView> buildings, int slots, int used,
                              String nextGrade, String nextGradeNeeds, List<String> report, List<String> recent, String war,
                              List<WarTargetView> warTargets, long warCost, List<String> arts, int levelCap,
                              int tithePct, int treasuryPct, int disciplesPct, int trainingLevel, int trainingHold, String pillUse,
                              String forgeUse, int idle, int armoury, long strength, int duels, List<String> champions,
                              List<String> lastDuels, String transit, List<String> lastMade, List<String> teachable,
                              int artsAllowed) {
    }

    /** A month of the treasury: what comes in and goes out, and the net. */
    /** Last month's accounts (Sect v2): the vein and its split, the works, the stones bought for the halls, missions, stipends; {@code net}: the treasury's change. */
    public record LedgerView(long vein, long tithe, long toDisciples, long fields, long mine, long halls, long bought, long missions,
                             long stipends, long net) {
    }

    public record DiscipleView(int id, String name, int level, String rank, String nextRank, String promoteWhyNot, int affinity,
                               String status, List<String> traits, long stipend, String post, int alchemy, int craft) {
    }

    public record CandidateView(int id, String name, int level, List<String> traits, String goal) {
    }

    /** A posted mission: who took it, its odds (%), its pay and the days left. */
    public record PostedView(String id, String type, String danger, int tier, int level, String disciple, long chance, long stones,
                             int daysLeft) {
    }

    /**
     * A sect building (Sect v2): its level (and the top), the next level's cost and why not, its staff (the rank, slots,
     * how many the founder wants and how many work it), its head, and last month's output, its staff's stipends and the
     * difference ({@code profit}, null when it makes no stones).
     */
    public record SectBuildingView(String id, String name, String about, int level, int maxLevel, int activeLevel, Long cost,
                                   Integer readyDay, String whyNot, String staffRank, int slots, int wanted, int staffed, String head,
                                   Long output, long stipends, Long profit) {
    }

    public record WarTargetView(String id, String name) {
    }

    /**
     * Founding a sect ({@code FOUND_SECT}: choice = its name, branch = the founding art), and a past life's sect to come home
     * to here ({@code RETURN_TO_SECT}, choice = its id).
     */
    public record FoundingView(long cost, String whyNot, String seat, List<String> arts, String returnId, String returnName) {
    }

    /**
     * The life's cave abode (29-abodes-founding-and-lords.md): its vein, what it has banked and grown, its buildings
     * and the latest raid news. {@code here}: the character is at it (collect, build and meditate there).
     */
    public record AbodeView(String vein, String name, String region, String regionName, String grade, int tier,
                            double meditation, int breakthrough, long banked, long bankCap, long monthlyYield,
                            Map<String, Integer> stock, List<BuildingView> buildings, int slots, int used, boolean here,
                            List<String> log, String since, String seatOf) {
    }

    /** An abode building: its level, the next level's cost, and why it can't be built now ({@code BUILD_ABODE}, item = id). */
    public record BuildingView(String id, String name, String about, int level, int maxLevel, Long nextCost, Integer readyDay,
                               boolean active, String whyNot) {
    }

    /**
     * A spirit vein in the region: its grade, who holds it, and what it costs. {@code action}: {@code CLAIM_ABODE} or
     * {@code SEIZE_ABODE} with the vein id as {@code choice}, or null; {@code whyNot} says why not.
     */
    public record VeinView(String id, String name, String grade, int tier, double meditation, int breakthrough,
                           long monthlyYield, String holder, Long cost, String action, String whyNot) {
    }

    /** What a new life may start with: a manual of any art on its starting side, and a tier 1 weapon (by option key). */
    public record StartingKit(Map<String, String> startRoot, List<KitArt> arts, List<KitWeapon> weapons) {
    }

    public record KitArt(String id, String name, String root, String role, String about) {
    }

    /** @param about what the weapon does at the Low grade a life starts with (its type, attack and effects) */
    public record KitWeapon(String id, String name, List<String> attacks, String about) {
    }

    /**
     * The secret realm at your region, or the one you're inside (14-secret-realms.md). Outside: when it opens and why
     * you can't enter ({@code enterBlocked}). Inside: the zone, the nodes on offer, what you found and the rival parties.
     */
    public record SecretRealmView(String id, String name, boolean open, int opensDay, String opensDate, int closesDay,
                                  int daysLeft, int realmCap, String token, boolean inside, String enterBlocked,
                                  String zoneName, int zone, int zones, int step, int steps, int hurt,
                                  List<RealmNodeView> nodes, List<ItemView> found, List<RivalView> rivals, String takenBy) {
    }

    public record RealmNodeView(int index, String type, String label, String about) {
    }

    /** @param progress how far through the realm the party is, in percent */
    public record RivalView(String name, String sect, int size, String attitude, int progress, boolean beaten,
                            boolean holdsInheritance) {
    }

    /**
     * The life that just ended, shown while choosing the next (07-death-and-reincarnation.md). {@code insightOffer}:
     * branches at Lv 20+ that may become the next life's insight (send one as {@code insight} to startLife);
     * {@code insightKept}: the insight carried now, kept if none is chosen.
     */
    public record PastLifeView(int number, String name, String cause, int age, String realm, int merit, List<InsightView> insightOffer,
                               InsightView insightKept, int daoHeartCarried) {
    }

    public record InsightView(String branch, String name, int level) {
    }

    /** An event waiting for a choice (18-ui-screens.md, Event). */
    public record EventView(String id, String text, List<ChoiceView> choices) {
    }

    /** @param check the stat checked ("Divine Sense"), or null; @param chance its chance in %, or null */
    public record ChoiceView(String id, String label, String check, Integer chance) {
    }

    /** A named NPC you've met, and what they hold about you (15-npcs.md, The NPC card). */
    /** @param canInvite a friend who would travel with you; @param companion travelling with you now */
    public record NpcView(int id, String name, String kind, String region, int life, int metDay, List<String> facts, boolean alive,
                          int age, String realm, boolean canInvite, boolean companion, List<String> traits, String goal, int affinity,
                          String gender) {
    }

    /** A companion: who, how strong, its art and stance, and whether it can fight now. */
    /**
     * @param affinity what it feels for you (−100 to 100); {@code title} its mark (Companion, Trusted, Close, Bonded, Sworn, Cold)
     * @param perks    what its marks give you now
     * @param quest    its personal quest, in a line, or null; {@code questReady} whether it can be finished here and now
     * @param status   DAO_COMPANION, SWORN_SIBLING or null
     * @param warning  a cold line when it's sliding toward betrayal, or null
     */
    public record CompanionView(int npcId, String name, int level, String realm, String art, String stance, String source,
                                Integer hiredUntil, Integer injuredUntil, int bond, int affinity, String title, List<String> perks,
                                String quest, boolean questReady, String status, String warning, String gender) {
    }

    /** The party: up to 2 companions, and where more can be found now. */
    public record PartyView(List<CompanionView> companions, int max, Long hireCost, boolean canAskSect) {
    }

    /** Where the character is, and the roads out (12-world-map.md). */
    /** @param enemyLevels its enemies' levels, "Qi Condensation 1–5", or null when it sets none */
    public record RegionView(String id, String name, int tier, String controller, String line, List<RoadView> roads,
                             List<ShopView> shops, String enemyLevels, List<SiteView> sites, List<CommissionView> commissions,
                             List<VeinView> veins, LordView lord) {
    }

    /** A town's order for crafted goods: {@code have} is how many you carry at that grade or better. */
    public record CommissionView(String id, String from, String item, String name, int count, long stones, int until, int have) {
    }

    /** A place found in the region: a ruin, a shrine, a village… ({@code VISIT_SITE} with its id as {@code choice}). */
    public record SiteView(String id, String kind, String name, String line, boolean looted, String action) {
    }

    /** A shop here and its shelf (24-item-catalog.md, Shop stock). */
    /** @param closed why the shop won't deal with this life (a contested region), or null */
    public record ShopView(String id, String name, List<OfferView> offers, String closed) {
    }

    /** @param key what to send as {@code item} to BUY */
    public record OfferView(String key, String name, String kind, long price, String about) {
    }

    /**
     * Something carried. {@code sell}: what a shop pays for one (0: can't be sold); {@code usable}: USE works on it;
     * {@code slot}: where EQUIP puts it, or null.
     */
    /** @param bound soul-bound: can't be lost or sold; {@code bindable}: it can be bound */
    public record ItemView(String key, String name, String kind, int count, long sell, boolean usable, String slot, String about,
                           boolean bound, boolean bindable) {
    }

    /** @param enemyLo the lowest level of the enemies there (null when it sets none); @param enemyLevels "Qi Condensation 1–5" */
    /** @param uncharted an exit into the unknown: travelling it finds a new region (or a dead end) */
    public record RoadView(String to, String name, int tier, int days, Integer enemyLo, Integer enemyHi, String enemyLevels,
                           boolean uncharted, String closed) {
    }

    /** The whole known map, for the Map screen. */
    public record MapView(List<MapRegion> regions, List<MapRoad> roads, List<MapSlot> uncharted, List<MapContinent> continents) {
    }

    public record MapContinent(String id, String name, String line) {
    }

    /** An uncharted exit on the map: fog at x, y, reached from {@code from}. */
    public record MapSlot(String id, String from, String tiers, Integer x, Integer y, boolean coast) {
    }

    /** @param x where it sits on the map, 0–100 from the west; @param y 0–100 from the north */
    public record MapRegion(String id, String name, int tier, String controller, String line, Integer x, Integer y,
                            String enemyLevels, String continent) {
    }

    public record MapRoad(String from, String to, int days) {
    }

    /**
     * A fight waiting for the player's move (18-ui-screens.md, Fight; battle5, 30-engine-switch.md stage 4). Fighters are
     * named by {@code index}, which moves use as their target; the player is fighter 0, then companions, then enemies.
     *
     * @param death a death fight: no fleeing, and losing ends the life unless an escape saves it
     * @param ap    the player's AP left this turn
     */
    /** @param frames beside each log line, every fighter's bars as it was said (by fighter index: hp, pa, sa, max hp, max pa, max sa) */
    public record FightView(String label, boolean elite, boolean death, int round, boolean canAuto, int ap, List<FighterView> fighters,
                            List<FightOption> options, List<String> log, List<int[][]> frames, List<FightSlot> slots, String id) {
    }

    /**
     * A loadout skill in its fixed slot on the fight screen, ready or not: {@code cooldown} turns until it's back (0 when
     * ready or blocked for another reason), {@code why} it can't be used now (null when it can).
     */
    public record FightSlot(String skill, String name, int ap, boolean ready, int cooldown, String why, String about) {
    }

    /** A fighter: HP and both armours (physical, spell), its level (null for a summon) and its statuses and art mechanics. */
    public record FighterView(int index, String name, String side, boolean active, int hp, int maxHp, int physArmour,
                              int maxPhysArmour, int spellArmour, int maxSpellArmour, Integer level, String stage, boolean summon,
                              List<StatusInfo> statuses) {
    }

    /**
     * A status or an art's mechanic on a fighter, explained for the fight screen. {@code kind}: harmful, helpful or
     * mechanic; {@code stacks} its value (Charge, Heat …); {@code rounds} left (0: until used up or the fight ends).
     */
    public record StatusInfo(String key, String name, int stacks, int rounds, String about, String kind) {
    }

    /**
     * One thing the player could do now. {@code type}: SKILL, GUARD, ITEM, FLEE or END; {@code skill} the skill's
     * {@code art:skill} or the item's key; {@code targets} the fighters it can be aimed at (empty: no target needed).
     */
    public record FightOption(String type, String skill, String name, int ap, List<Integer> targets, String about) {
    }

    /**
     * @param text       the narration when there is one, else the plain text
     * @param narratable the narrator writes this kind of scene (an event's outcome, a breakthrough, a death, an elite fight)
     * @param narrated   the narration has been written
     * @param plain      the engine's plain line, always (shown under a narration, so the numbers stay visible)
     */
    /** @param fightLog a fight's whole log, on a FIGHT scene in an action's result (to play its last exchange); else null */
    public record SceneView(Long id, int day, String date, String kind, String text, boolean narratable, boolean narrated,
                            String plain, List<String> fightLog, List<int[][]> fightFrames) {
    }

    /** What the narrator has cost this world: calls, tokens, dollars, and per scene and per year of play. */
    public record UsageView(int calls, int scenesNarrated, long inputTokens, long outputTokens, double costUsd, double costPerScene,
                            double yearsPlayed, double costPerYear) {
    }

    public record RootView(String id, int level, int realm, String realmName, double progress, double nextLayerCost,
                           double perCycle, int daysPerCycle, double speed, boolean breakthroughReady,
                           String breakthroughItem, Integer breakthroughChance, int branchPoints, Integer tribulationBolts,
                           double stonesPerCycle, List<MeditationPreview> previews) {
    }

    /**
     * What a meditation button would cost, worked out by meditating a copy of the character: {@code until} is LAYER,
     * BREAKTHROUGH (to the realm's peak) or CYCLES (about a year, {@code cycles} of them).
     *
     * @param lifePercent the share of the years left it spends, in percent
     * @param warnings    what the world does meanwhile: secret realms that close, people who reach the end of their years,
     *                    missions that fail
     */
    public record MeditationPreview(String until, double cycles, int days, int toLevel, int ageAfter, int lifespan,
                                    int lifePercent, boolean outlives, long stones, int slowDays, List<String> warnings) {
    }

    public record CharacterView(String name, String origin, int age, int lifespan, List<String> spiritRoots,
                                String rootGrade, String constitution, String perk, String realm,
                                RootView qi, RootView body, Map<Attribute, Integer> stats, Map<Attribute, Integer> focus,
                                Map<String, Integer> branches, Map<String, Integer> manuals, String injury,
                                Integer injuryUntil, int impurities, long stones, Map<String, Integer> items,
                                String region, String sect, int karma, List<ItemView> inventory, Map<String, ItemView> equipped,
                                SectView sectView, Map<String, Integer> resist, Map<Attribute, Integer> baseStats,
                                List<String> manualSources, Map<String, BranchInfo> branchInfo, boolean placing,
                                int unplaced, int heldBack, List<CraftView> crafts, boolean atRift, String ascendBlocked,
                                Skillbook skillbook, PartyView party, int stacks, int carryLimit, boolean useStones,
                                List<JobView> jobs, FightNumbers fight, ExpeditionView expedition) {
    }

    /**
     * An expedition under way (31-expeditions.md): its focus, how many days out, the danger that depth reads as, the
     * days back home, whether it's on the way home already, and what's been gathered (only the player's once home).
     */
    public record ExpeditionView(String focus, String focusLabel, int depth, String danger, int daysHome, boolean returning,
                                 int homeLeft, List<ItemView> haul) {
    }

    /**
     * The character's fight numbers on the v0.5 stats (02-stats.md): from the attributes and the gear worn
     * (battle5.Gear.profile), with any injury's penalty.
     */
    public record FightNumbers(int maxHp, int physArmour, int spellArmour, int physAttack, int spellAttack, double pierce,
                               double crit, double critDamage, double dodgeShare, double accuracyShare, double initiative) {
    }

    /**
     * A job (10-crafting.md): Alchemy or Craft, Lv 1–10, grown by crafting and books.
     *
     * @param levelXp the XP its level started at
     * @param nextXp  the XP the next level starts at, or -1 at Lv 10
     * @param maxTier the highest tier it makes
     */
    public record JobView(String id, String name, int level, int xp, int levelXp, int nextXp, int maxTier) {
    }

    /**
     * Every art's skills, its forks, and the loadout (25-player-choices.md): {@code slots} skills go into a fight;
     * {@code loadout} is what goes in now, by slot ("" = a slot left empty); {@code auto} when the game picks them (the highest-level ones that fit).
     */
    public record Skillbook(int slots, boolean auto, List<String> loadout, List<ArtSkills> arts, List<CodexEntry> codex) {
    }

    /** A skill seen used in a fight, by anyone, in any life: what it does, and the art it belongs to. */
    public record CodexEntry(String id, String name, String art, int level, String fork, String about) {
    }

    /** {@code fork1}/{@code fork2} are always null on the v0.5 arts (no forks); {@code levels} is every level's reward. */
    public record ArtSkills(String art, String name, int level, List<SkillView> skills, ForkView fork1, ForkView fork2,
                            List<ArtLevelView> levels) {
    }

    /** One level of an art (30-engine-switch.md): N new battle skill, U upgrade, R resistance, P passive. */
    public record ArtLevelView(int level, String type, String text, boolean reached) {
    }

    /** @param unlocked its art's level and fork reached; @param equipped in the loadout now */
    public record SkillView(String id, String name, int level, String type, String cost, String about, String fork,
                            boolean unlocked, boolean equipped) {
    }

    /** A fork: at {@code level}, choose A or B once a life. {@code open}: it can be chosen now. */
    public record ForkView(int level, String chosen, boolean open, String why, List<ForkOption> options) {
    }

    /**
     * An art as its manual shows it, learned or not (the "what's in it" of a manual): what it does, every technique with
     * the level it opens at, and its paths. {@code level} and {@code volumes} are the character's own (0 if not learned);
     * a technique is {@code unlocked} when the character already reaches it.
     */
    public record ArtPreview(String id, String name, String side, String attack, String element, String role, String about,
                             int level, int volumes, List<SkillView> skills, List<ForkOption> fork1,
                             Map<String, List<ForkOption>> fork2, List<ArtLevelView> levels) {
    }

    public record ForkOption(String id, String name, String about) {
    }

    /**
     * A recipe the character can work on (10-crafting.md).
     *
     * @param chances percent chances of FAIL, LOW, MID, HIGH and PEAK with what they carry now
     * @param whyNot  why it can't be crafted now, or null
     */
    public record CraftView(String id, String name, String art, String job, int tier, int batch, int days, long stones,
                            List<MaterialNeed> materials, Map<String, Integer> chances, String whyNot,
                            List<BonusChoice> bonuses) {
    }

    /** A bonus a crafted piece of gear can be made with: send its id as {@code choice} with CRAFT. */
    public record BonusChoice(String id, String text) {
    }

    public record MaterialNeed(String id, String name, int need, int have) {
    }

    /**
     * A branch the character has a manual for or has raised.
     *
     * @param root     QI or BODY: whose layers' branch points it takes
     * @param cap      the highest level it can reach now (its root's level, 10 per volume, Lv 30 without its element root)
     * @param blocked  why +1 can't be pressed now, or null when it can
     */
    public record BranchInfo(String name, String root, int level, int cap, String blocked) {
    }

    /**
     * The character's sect (11-sects-and-factions.md, 27-sect-missions.md). {@code here}: at the sect, where the board,
     * the treasury, the cave (meditation ×{@code cave}) and hand-ins are.
     */
    public record SectView(String id, String name, String rank, int contribution, int earned, String nextRank, String promotion,
                           boolean here, double cave, List<MissionView> board, List<MissionView> active, List<TreasureView> treasury,
                           Integer healCost, String war, String duty, String contest, long stipend, int stipendDay) {
    }

    /** @param progress how far along an active mission is ("2 of 6"); @param whyNot why it can't be taken, or null */
    public record MissionView(String id, String title, String type, String about, int reward, int deadline, String progress,
                              String whyNot) {
    }

    public record TreasureView(String key, String name, int price, String about, String locked) {
    }

    /** What an action did: its scenes, newest last, and the world after it. */
    public record ActionResult(List<SceneView> scenes, WorldView world) {
    }
}
