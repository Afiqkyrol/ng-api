package com.cerouno.mythrift.games.ng.dto.custom;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Story mode, built like ooc.ai: requests, responses, the Memories panel, and the memory keeper's JSON reply.
 */
public final class StoryDtos {

    private StoryDtos() {
    }

    // ----- Requests -----

    /**
     * preset picks a ready-made story (its creator prompt and fixed opening). Without one, premise is the creator prompt and the
     * narrator writes the opening. worldNotes is the player's User Note.
     */
    /** v2: a Cultivation Life story on the building blocks (Cultivation Life v2, build plan of 1 Dec); null or false: today's mode. */
    public record CreateStoryRequest(String preset, String name, String sex, String profile, String power, String premise,
                                     String writingStyle, String replyLength, String worldNotes, Integer choice, String root, Boolean v2) {
        public CreateStoryRequest(String preset, String name, String sex, String profile, String power, String premise,
                                  String writingStyle, String replyLength, String worldNotes, Integer choice, String root) {
            this(preset, name, sex, profile, power, premise, writingStyle, replyLength, worldNotes, choice, root, null);
        }

        public CreateStoryRequest(String preset, String name, String sex, String profile, String power, String premise,
                                  String writingStyle, String replyLength, String worldNotes, Integer choice) {
            this(preset, name, sex, profile, power, premise, writingStyle, replyLength, worldNotes, choice, null);
        }

        public CreateStoryRequest(String preset, String name, String sex, String profile, String power, String premise,
                                  String writingStyle, String replyLength, String worldNotes) {
            this(preset, name, sex, profile, power, premise, writingStyle, replyLength, worldNotes, null, null);
        }
    }

    /**
     * New Play, as on ooc.ai: starts the ready-made story with the current avatar. choice: the index of what the player picked
     * on the new game screen, for a story that offers choices (Her Only Disciple's five skills).
     */
    /** root: the root picked at New Play, for a Cultivation Life story that offers the pick (phase 4). */
    public record NewPlayRequest(String preset, Integer choice, String root, Boolean v2) {
        public NewPlayRequest(String preset) {
            this(preset, null, null, null);
        }

        public NewPlayRequest(String preset, Integer choice, String root) {
            this(preset, choice, root, null);
        }

        public NewPlayRequest(String preset, Integer choice) {
            this(preset, choice, null);
        }
    }

    /** One thing a story offers to pick before it starts: its card's title and description, and what it adds to the world. */
    public record PresetChoice(String title, String description, String text, java.util.Map<String, Object> cultivation) {
        public PresetChoice(String title, String description, String text) {
            this(title, description, text, null);
        }

    }

    /** Adds an avatar (no id) or edits one. */
    public record AvatarSaveRequest(Long avatarId, String name, String details) {
    }

    public record AvatarIdRequest(Long avatarId) {
    }

    /**
     * model: a Gemini model id from StorySettings.models; null keeps the story's current one. hiddenArc switches the hidden
     * story director on or off; null keeps it as it is.
     */
    public record SettingsRequest(Long storyId, String writingStyle, String replyLength, String worldNotes, String model,
                                  Boolean hiddenArc) {
    }

    /** "Branch from here": a new story that is a copy of this one up to and including that narrator reply. */
    public record BranchRequest(Long storyId, Long messageId) {
    }

    /**
     * One change from the Memories panel. type is memory (long-term), relationship, thread or goal; action is save or delete. A
     * save with no id adds one. For a memory, title and text; for a relationship or thread, name and text; for the goal, text.
     */
    public record RecordEditRequest(Long storyId, String type, Long id, String action, String name, String title, String text) {
    }

    public record StoryIdRequest(Long storyId) {
    }

    // ----- The v2 panel for AI-only games (docs/games/story/06-v2-panel.md) -----

    /**
     * Everything the v2 side panel shows and lets the player edit, as of the latest turn (read after the memory step).
     * people and deals are the stored cards and deals as JSON objects, so every field can be shown and edited; plot is the
     * director's hidden plan, shown only in the Secrets tab.
     */
    public record StoryPanel(Long storyId, PanelSheet sheet, List<Map<String, Object>> people, List<PanelWorld> world,
                             StoryRecords memories, List<PanelRecord> archive, List<Map<String, Object>> deals,
                             List<String> leads, List<String> known, List<String> unexplained, ArcPlan plot,
                             String worldSecrets, Chapters chapters, CultivationDtos.CultView cultivation) {
    }

    /** The character's sheet: free-form, as the AI keeps it. */
    public record PanelSheet(String date, String rank, String power, String money, List<String> items, List<String> arts,
                             List<String> injuries, List<String> places, String role, String goal) {
    }

    /** One row of the world codex: a section of the creator's world, or an entry the story or the director added. */
    public record PanelWorld(Long id, String entry, String kind, List<String> tags, String body, boolean core, String source) {
    }

    /** One archive record; wrong: marked wrong (never recalled). */
    public record PanelRecord(Long id, int seq, String date, String summary, List<String> people, List<String> places,
                              List<String> things, List<String> words, String kind, int importance, boolean wrong) {
    }

    /**
     * An edit from the v2 panel. section: sheet, person, world, record, deal, leads, known, unexplained or plot. id: the
     * row (person, world, record); index: the deal's place in the list. action: save, delete, wrong or right (records).
     * data: the fields to set, by the same names the panel shows; a new row when id and index are null.
     */
    public record PanelEditRequest(Long storyId, String section, Long id, Integer index, String action, Map<String, Object> data) {
    }

    /** A question for the avatar's inner mind. */
    public record InnerMindRequest(Long storyId, String question) {
    }

    /** One line of the inner-mind chat. role is player (the question) or avatar (the character's answer). */
    public record InnerMindLine(Long thoughtId, String role, String content, LocalDateTime createdAt) {
    }

    public record SendStoryRequest(Long storyId, String input) {
    }

    /** A streamed turn. mode is send (input needed), retry (rewrite the last reply) or continue (extend a cut-off reply). */
    public record StreamStoryRequest(Long storyId, String mode, String input) {
    }

    // ----- Responses -----

    public record StorySummary(Long storyId, String title, String avatarName, long messageCount, LocalDateTime updatedAt) {
    }

    /** cutOff: a narrator reply that stopped at the length cap; the player can continue it. */
    /** imageId: the newest picture of this reply's scene, or null. */
    public record StoryMessage(Long messageId, Integer seq, String role, String kind, String content, boolean cutOff,
                               LocalDateTime createdAt, Long imageId, Long videoId) {
    }

    /**
     * Where animating one reply's scene stands: state is "working", "done" (videoId set), "failed" (message says why) or
     * "none" (nothing asked).
     */
    public record StoryAnimation(Long messageId, String state, Long videoId, String message) {
    }

    /** Asks for a clip of one reply's scene: seconds is 3 or 5 (Civitai asked about 125 or 175 Buzz on 2026-11-20). */
    public record AnimateRequest(Long storyId, Long messageId, Integer seconds) {
    }

    /** Asks for a picture of the scene in one narrator reply. */
    /**
     * person and moment pick from the reply's picture menu (the moment's number, from 1); without them the menu's own
     * best picture is drawn (Auto).
     */
    public record PictureRequest(Long storyId, Long messageId, String person, Integer moment) {
        public PictureRequest(Long storyId, Long messageId) {
            this(storyId, messageId, null, null);
        }
    }

    /** A reply's picture menu: who is in it and, for each, the moments worth a picture; auto names the best one. */
    public record PictureMenu(Long messageId, List<MenuPerson> people, String autoPerson, int autoMoment) {
    }

    public record MenuPerson(String name, List<MenuMoment> moments) {
    }

    /** number counts from 1; withPlayer: the player's character takes part (seen through their eyes). */
    public record MenuMoment(int number, String label, boolean withPlayer, boolean explicit) {
    }

    /** Draws one person's portrait from their look. */
    public record PortraitRequest(Long storyId, Long lookId) {
    }

    public record StoryPortrait(Long lookId, Long portraitId) {
    }

    public record StoryPicture(Long messageId, Long imageId) {
    }

    /**
     * One thing in the gallery of every story, newest first: a scene picture, a clip or a portrait (kind). id is its own
     * id; imageId is the scene picture (a clip's is the picture it was made from, its thumbnail, null once that picture
     * was redrawn); person is who it shows, or null for a place or someone not known.
     */
    public record GalleryPicture(String kind, Long id, Long imageId, Long storyId, String storyTitle, Long messageId,
                                 String person, boolean explicit, LocalDateTime createdAt) {
    }

    /** model is the story's Gemini model; models lists the choices, in fallback order. hiddenArc: the hidden director is on. */
    public record StorySettings(String writingStyle, String replyLength, String worldNotes, String model, List<ModelOption> models,
                                boolean hiddenArc) {
    }

    public record ModelOption(String value, String label) {
    }

    /**
     * scenario is the starting scenario of a ready-made story (null for a custom one); avatarDetails is the player's avatar text.
     * status is the side panel's status card; images maps each scene-image tag ([[image:key]]) the story uses to its picture URL.
     */
    public record StoryView(Long storyId, String title, String avatarName, String avatarDetails, String scenario,
                            List<StoryMessage> messages, List<String> suggestions, StorySettings settings, StoryStatus status,
                            Map<String, String> images, boolean aiOnly) {
        public StoryView(Long storyId, String title, String avatarName, String avatarDetails, String scenario,
                         List<StoryMessage> messages, List<String> suggestions, StorySettings settings, StoryStatus status,
                         Map<String, String> images) {
            this(storyId, title, avatarName, avatarDetails, scenario, messages, suggestions, settings, status, images, false);
        }
    }

    // ----- Extras: status card, guild board, hidden arc -----

    /**
     * The player's character right now, kept by the memory keeper. money and rank are as the story words them. guildBoard: the
     * story has the guild board, /take and contracts; rankLabel names the rank row as the story's world measures power.
     */
    /** arts: the methods and techniques known, with rank and mastery; power: the power line (counts, requirement, rates), for the full details. */
    public record StoryStatus(String money, List<String> items, List<String> injuries, String rank, Contract contract,
                              int contractsDone, boolean guildBoard, String rankLabel, List<String> arts, String power,
                              String role) {
    }

    /** A guild contract. number is its place on the board the player saw. */
    public record Contract(Integer number, String title, String rank, String reward, String danger, String client, String details) {
    }

    /** What the guild board offers, written from the story. available is false where there is no board, with the reason. */
    public record Board(boolean available, String place, String reason, List<Contract> contracts) {
    }

    /** reveals: the piece of the plot's truth this beat shows the player plainly; the last beat's is the answer itself. */
    public record ArcBeat(String when, String clueFirst, String whatHappens, String ifPlayer, String reveals) {
        public ArcBeat(String when, String clueFirst, String whatHappens, String ifPlayer) {
            this(when, clueFirst, whatHappens, ifPlayer, null);
        }
    }

    /**
     * The hidden director's plan. The player never sees it. currentBeat is the beat the narrator works towards now (1-based);
     * notYetMet lists people whose names the narration must not use yet; offscreen is what moved while the player was elsewhere.
     * cutaway is a short scene the reader sees and the player's character doesn't; it is shown once, then cleared. mayReveal is
     * the one piece of the secrets the narrator may hint at or reveal now; secretTruth, antagonist and twist never reach it.
     */
    public record ArcPlan(String action, String title, String secretTruth, String antagonist, List<String> notYetMet,
                          List<ArcBeat> beats, Integer currentBeat, String twist, String offscreen, String cutaway,
                          String mayReveal, Integer startedSeq) {
        public ArcPlan(String action, String title, String secretTruth, String antagonist, List<String> notYetMet,
                       List<ArcBeat> beats, Integer currentBeat, String twist, String offscreen, String cutaway, String mayReveal) {
            this(action, title, secretTruth, antagonist, notYetMet, beats, currentBeat, twist, offscreen, cutaway, mayReveal, null);
        }

        /** Every beat has happened: the plot has ended and the next may be planned. */
        public boolean ended() {
            return beats == null || beats.isEmpty() || currentBeat != null && currentBeat > beats.size();
        }

        public ArcPlan withoutCutaway() {
            return new ArcPlan(action, title, secretTruth, antagonist, notYetMet, beats, currentBeat, twist, offscreen, null, mayReveal, startedSeq);
        }

        /** Beats count from 1; a director that counted from 0 still means the first one. */
        public ArcPlan withBeatFromOne() {
            if (currentBeat != null && currentBeat >= 1) return this;
            return new ArcPlan(action, title, secretTruth, antagonist, notYetMet, beats, 1, twist, offscreen, cutaway, mayReveal, startedSeq);
        }
    }

    /**
     * Everything stored in dt_story.extras. contractsDone counts finished contracts. arcSeq is the message seq the arc was last
     * planned at; boardSeq the seq of the board the player last saw. The hidden director is on unless the player turns it off.
     */
    public record StoryExtras(StatusFields status, Contract contract, int contractsDone, Board board, Integer boardSeq,
                              boolean hiddenArc, ArcPlan arc, Integer arcSeq, Ledger ledger) {
        public StoryExtras(StatusFields status, Contract contract, int contractsDone, Board board, Integer boardSeq,
                           boolean hiddenArc, ArcPlan arc, Integer arcSeq) {
            this(status, contract, contractsDone, board, boardSeq, hiddenArc, arc, arcSeq, null);
        }

        public static StoryExtras empty() {
            return new StoryExtras(null, null, 0, null, null, true, null, null, null);
        }

        public Ledger ledgerOrEmpty() {
            return ledger == null ? Ledger.EMPTY : ledger;
        }
    }

    /**
     * What the code remembers for the power beyond its counts: the System shop as last listed and the date it was listed
     * (so the same list is shown until it refreshes), the last date a training gain counted (training counts once a day),
     * and the last breakthrough: the rank reached and its date, so the world can react to how fast they grow.
     */
    public record Ledger(String shop, String shopDate, String trainedOn, String roseTo, String roseOn, Boolean castSeeded,
                         String directorDue, Integer spins, String spinDay, Integer sinceRare, Integer sinceEpic,
                         String today, String safeUntil, String safeWhy, List<String> deals, List<String> leads,
                         List<String> known, String role, List<Deal> pacts, List<String> loose, List<String> lost, Chapters chapters,
                         com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState cultivation,
                         com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState system,
                         com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing standing,
                         com.cerouno.mythrift.games.ng.world.World world) {
        public static final Ledger EMPTY = new Ledger(null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);

        public Ledger(String shop, String shopDate, String trainedOn) {
            this(shop, shopDate, trainedOn, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }

        public Ledger withShop(String list, String date) {
            return new Ledger(list, date, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        public Ledger withTrainedOn(String date) {
            return new Ledger(shop, shopDate, date, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        public Ledger withRose(String rank, String date) {
            return new Ledger(shop, shopDate, trainedOn, rank, date, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** The world's cast has been made into cards, so it isn't read again. */
        public Ledger withCastSeeded() {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, true, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** Why the director should run after this turn (a new person, a new day or place, a beat done), or null. */
        public Ledger withDirectorDue(String why) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, why, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** The daily spin (docs/games/story/02-daily-spin.md): spins saved, the day last counted, and the two pity counters. */
        public Ledger withSpins(Integer saved, String day, Integer rare, Integer epic) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, saved, day, rare, epic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** The story's date as last known: a reply may move days on without writing the date line (story 30, Day 6 to 12). */
        public Ledger withToday(String date) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, date, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** Time nothing new may threaten the player: a declared seclusion or rest, or protection someone granted. */
        public Ledger withSafe(String until, String why) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, until, why, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** Agreements in force, so the plot keeps them (story 30: Bai Wanqing's free month, broken the next day). */
        public Ledger withDeals(List<String> list) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, list, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** Open goals the player may pursue or ignore, kept by the director (the player asked, 2026-11-23). */
        public Ledger withLeads(List<String> list) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, list, known, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** What the story has shown the player of what is going on behind the events (the player asked, 2026-11-23). */
        public Ledger withKnown(List<String> list) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, list, role, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /**
         * Their place in the world now: position, group, superior, duties and pay ("Outer disciple of the Azure Mist Sect;
         * 4 hours of sect work a day; no pay", "Rogue cultivator; no sect, no pay"). The player asked (2026-11-23).
         */
        public Ledger withRole(String now) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, now, pacts, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** Deals with the player: the terms, and the director's hidden decision whether each is kept (2026-11-23). */
        public Ledger withPacts(List<Deal> list) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, null, leads, known, role, list, loose, lost, chapters, cultivation, system, standing, world);
        }

        /** Things that struck the player with no cause shown yet, for the director to answer (story 30: the broken blades). */
        public Ledger withLoose(List<String> list) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, list, lost, chapters, cultivation, system, standing, world);
        }

        /** The deals, with old saves' plain lines read as open deals with no fate yet. */
        public List<Deal> dealsNow() {
            if (pacts != null) return pacts;
            if (deals == null) return List.of();
            return deals.stream().map(d -> new Deal(null, d, null, null, Deal.OPEN, null, null, null, null, null)).toList();
        }

        /**
         * Things the player's character had and lost, each "item — Day 10: how" (the player, 2026-11-23: a stolen whetstone was
         * given away a week later), so a message that uses one is answered with the loss.
         */
        public Ledger withLost(List<String> list) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, list, chapters, cultivation, system, standing, world);
        }

        /** The chapters the player may take and the one they took (docs/games/story/09-chosen-chapters.md). */
        public Ledger withChapters(Chapters c) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, c, cultivation, system, standing, world);
        }

        /** A Cultivation Life game's stats, kept by the code (docs/games/cultivation/01-design.md). */
        public Ledger withCultivation(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState c) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, c, system, standing, world);
        }

        public Ledger withSystem(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState sys) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, sys, standing, world);
        }

        public Ledger withStanding(com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing st) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, st, world);
        }

        /** Cultivation Life v2's building blocks (docs: the build plan of 1 Dec); null for every other story. */
        public Ledger withWorld(com.cerouno.mythrift.games.ng.world.World w) {
            return new Ledger(shop, shopDate, trainedOn, roseTo, roseOn, castSeeded, directorDue, spins, spinDay, sinceRare, sinceEpic, today, safeUntil, safeWhy, deals, leads, known, role, pacts, loose, lost, chapters, cultivation, system, standing, w);
        }

        public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing standingOrEmpty() {
            return standing == null ? com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Standing.EMPTY : standing;
        }

        public com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState systemOrEmpty() {
            return system == null ? com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.SystemState.EMPTY : system;
        }

        public Chapters chaptersOrEmpty() {
            return chapters == null ? Chapters.EMPTY : chapters;
        }

        public int spinsSaved() {
            return spins == null ? 0 : spins;
        }
    }

    /**
     * An AI-only story's chapters (the player, 2026-11-29: excited "arc by arc", but never a plot that rushes in). openings:
     * what the world offers, which the player may take or leave. active: the chapter they took, which moves only on exchanges
     * they spend on it. news: one-time news of openings that passed without them. past: chapters closed, one line each.
     * chapter: the number of the next or current chapter. madeSeq: the exchange openings were last written at.
     */
    public record Chapters(List<Opening> openings, ChapterArc active, List<String> news, List<String> past, Integer chapter,
                           Integer madeSeq) {
        public static final Chapters EMPTY = new Chapters(List.of(), null, List.of(), List.of(), 1, null);

        public List<Opening> openingsOrEmpty() {
            return openings == null ? List.of() : openings;
        }

        public List<String> newsOrEmpty() {
            return news == null ? List.of() : news;
        }

        public List<String> pastOrEmpty() {
            return past == null ? List.of() : past;
        }

        public int number() {
            return chapter == null || chapter < 1 ? 1 : chapter;
        }
    }

    /**
     * Something the world offers: title; hook, how the player would hear of it (public knowledge only); date, the story date
     * it happens on when it has one ("Day 30, Month 3, Year 1"), else empty; ifIgnored, how it ends without them; told,
     * whether the story has let them hear of it.
     */
    public record Opening(String title, String hook, String date, String ifIgnored, Boolean told, Integer madeSeq) {
        public boolean toldNow() {
            return Boolean.TRUE.equals(told);
        }
    }

    /**
     * The chapter the player took, written once when they took it. truth: the hidden turn behind it, never shown to the
     * narrator before the climax. acts: in order (build-up, complication, turn, climax, aftermath). act: the one in play
     * (1-based). worked: exchanges spent on it in this act. lastSeq: the last exchange spent on it. dayCame: whether its
     * date has come.
     */
    /**
     * A chapter's hidden reward (the player, 1 Dec): what it holds for him if he sees it through, chosen by the writer to fit
     * its situation (kind: qi, manual, pill, recipe, gear, stones or blessing; name; where it comes to him), its worth set by
     * the code. Never shown; the narrator hears of it only in the last act.
     */
    public record ChapterReward(String kind, String name, String where) {
    }

    public record ChapterArc(String title, String hook, String date, String ifIgnored, String truth, List<Act> acts, Integer act,
                             Integer worked, Integer number, Integer startedSeq, Integer lastSeq, Boolean dayCame, ChapterReward reward) {
        public ChapterArc(String title, String hook, String date, String ifIgnored, String truth, List<Act> acts, Integer act,
                          Integer worked, Integer number, Integer startedSeq, Integer lastSeq, Boolean dayCame) {
            this(title, hook, date, ifIgnored, truth, acts, act, worked, number, startedSeq, lastSeq, dayCame, null);
        }

        public int actNow() {
            return act == null || act < 1 ? 1 : act;
        }

        public int workedNow() {
            return worked == null ? 0 : worked;
        }

        public int size() {
            return acts == null ? 0 : acts.size();
        }

        public Act current() {
            return acts == null || acts.isEmpty() ? null : acts.get(Math.min(actNow(), acts.size()) - 1);
        }
    }

    /** One act of a chapter: its name, what happens in it, what may come out in it, and what closes it. */
    public record Act(String name, String about, String reveal, String endsWhen) {
    }

    /** What the memory step saw of the chapters in the newest exchange. */
    public record ChapterUpdate(List<String> heard, String took, Boolean worked, Boolean actDone, Boolean dropped) {
    }

    /**
     * A deal someone made with the player (the player, 2026-11-23: Bai Wanqing's promise was broken with no sign and no
     * reason until asked). by: who promised; terms: what each side promised; due: by when; made: the date. lasting: service
     * with no end ("serves as his secretary from now on"), which never drops off the list and ends only when the story ends
     * it. status is open, kept or broken, with how it ended and when. The director decides whether it will be kept (fate keep
     * or break, on decidedOn); a break names its cause (want, hand, player or offer), why (hidden, the truth behind it), the
     * sign the player can catch first, and when and how the break shows. strains and mends count what the story has shown
     * since that decision (the player broke his side or mistreated them, someone bribed or threatened them; or he won them
     * over), the only grounds on which a lasting deal's fate may change; events keeps the last few in words.
     */
    public record Deal(String by, String terms, String due, String made, String status, String fate, String why,
                       String sign, String breaks, String how, Boolean lasting, String cause, String decidedOn,
                       String endedOn, Integer strains, Integer mends, List<String> events) {
        public static final String OPEN = "open";
        public static final String KEPT = "kept";
        public static final String BROKEN = "broken";

        public Deal(String by, String terms, String due, String made, String status, String fate, String why,
                    String sign, String breaks, String how) {
            this(by, terms, due, made, status, fate, why, sign, breaks, how, null, null, null, null, null, null, null);
        }

        public boolean open() {
            return status == null || OPEN.equals(status);
        }

        public boolean willBreak() {
            return "break".equals(fate);
        }

        public boolean lastingDeal() {
            return Boolean.TRUE.equals(lasting);
        }

        public int strainsSince() {
            return strains == null ? 0 : strains;
        }

        public int mendsSince() {
            return mends == null ? 0 : mends;
        }

        /** A fate decided (or changed) on a date: what the story showed before it no longer counts towards changing it. */
        public Deal withFate(String decided, String reasonCause, String reason, String first, String when, String on) {
            return new Deal(by, terms, due, made, status, decided, reason, first, when, how, lasting, reasonCause, on, endedOn, 0, 0, events);
        }

        public Deal withFate(String decided, String reason, String first, String when) {
            return withFate(decided, null, reason, first, when, decidedOn);
        }

        public Deal ended(String outcome, String shown, String on) {
            return new Deal(by, terms, due, made, outcome, fate, why, sign, breaks, shown, lasting, cause, decidedOn, on, strains, mends, events);
        }

        public Deal ended(String outcome, String shown) {
            return ended(outcome, shown, null);
        }

        /** Something the story showed that pulls the one who promised away from it ("strain") or back ("mend"). */
        public Deal withEvent(boolean strain, String what) {
            List<String> list = new java.util.ArrayList<>(events == null ? List.of() : events);
            list.add((strain ? "strain: " : "mend: ") + what);
            while (list.size() > 4) list.remove(0);
            return new Deal(by, terms, due, made, status, fate, why, sign, breaks, how, lasting, cause, decidedOn, endedOn,
                    strainsSince() + (strain ? 1 : 0), mendsSince() + (strain ? 0 : 1), list);
        }
    }

    /** The memory step's new deal: who promised, the terms, by when, and whether it is lasting service with no end. */
    public record DealUpdate(String by, String terms, String due, Boolean lasting) {
        public DealUpdate(String by, String terms, String due) {
            this(by, terms, due, null);
        }
    }

    /**
     * The memory step's word that a listed deal (by its number) was kept or broken in the newest exchange, and how. failed:
     * for a break, who failed it, "them" (the one who promised) or "player" (he broke his own side).
     */
    public record DealEnd(Integer number, String outcome, String how, String failed) {
        public DealEnd(Integer number, String outcome, String how) {
            this(number, outcome, how, null);
        }
    }

    /**
     * The memory step's word that the newest exchange showed something about a listed deal (by its number): kind "strain"
     * (the player broke his side or mistreated the one who promised; someone bribed, threatened or pressured them) or
     * "mend" (the player won them over: saved them, protected them, dealt with whoever pressured them).
     */
    public record DealEvent(Integer number, String kind, String what) {
    }

    /**
     * The director's decision for a listed deal (by its number): keep or break. A break names its cause, one of "want"
     * (their own want or secret, on their card), "hand" (a stronger hand over them), "player" (he broke his side or
     * mistreated them, as shown) or "offer" (a bribe or threat made to them, as shown), with why, the first sign and when.
     */
    public record DealFate(Integer number, String fate, String cause, String why, String sign, String breaks) {
        public DealFate(Integer number, String fate, String why, String sign, String breaks) {
            this(number, fate, null, why, sign, breaks);
        }
    }


    /**
     * The memory keeper's view of the status card. places: every place they have been to or learned the way to, with
     * where it lies, kept for /map; a map they get adds its places. arts: the player's character's methods and techniques with their rank,
     * mastery and practice days, as the story gave them ("Azure Mist Breathing Art (cultivation method, Mortal high, ×1,
     * up to the 3rd layer)", "Azure Mist Swordplay (Mortal high sword art): Minor, 14 practice days").
     */
    public record StatusFields(String money, List<String> items, List<String> injuries, String rank, String power,
                               List<String> arts, List<String> places) {
        public StatusFields(String money, List<String> items, List<String> injuries, String rank, String power,
                            List<String> arts) {
            this(money, items, injuries, rank, power, arts, null);
        }

        public StatusFields(String money, List<String> items, List<String> injuries, String rank, String power) {
            this(money, items, injuries, rank, power, null, null);
        }

        public StatusFields(String money, List<String> items, List<String> injuries, String rank) {
            this(money, items, injuries, rank, null, null, null);
        }

        public StatusFields withPower(String counted) {
            return new StatusFields(money, items, injuries, rank, counted, arts, places);
        }

        public StatusFields withArts(List<String> list) {
            return new StatusFields(money, items, injuries, rank, power, list, places);
        }

        public StatusFields withPlaces(List<String> list) {
            return new StatusFields(money, items, injuries, rank, power, arts, list);
        }
    }

    /** Switches the avatar this story is played with (and makes it current), as ooc.ai's Avatars panel does. */
    public record UseAvatarRequest(Long storyId, Long avatarId) {
    }

    public record StoryTurn(List<StoryMessage> messages, List<String> suggestions) {
    }

    /** custom: a story the player wrote with the story writer, which they can edit or delete. */
    /** aiOnly: run by the AI and the database only; these are listed in the OOC v2 section. */
    /** rootPicker: a Cultivation Life story whose root the player picks at New Play (phase 4). */
    public record StoryPresetSummary(String key, String title, String description, boolean custom, boolean aiOnly, boolean cultivation,
                                     boolean rootPicker) {
        public StoryPresetSummary(String key, String title, String description, boolean custom, boolean aiOnly) {
            this(key, title, description, custom, aiOnly, false, false);
        }

        public StoryPresetSummary(String key, String title, String description, boolean custom, boolean aiOnly, boolean cultivation) {
            this(key, title, description, custom, aiOnly, cultivation, false);
        }
    }

    // ----- The story writer: the player's own ready-made stories -----

    /** A starting relationship: "Name (Role)" and one line on who they are to the player's character. */
    public record PresetRelationship(String name, String line) {
    }

    /**
     * Everything a ready-made story is made of, as the story writer drafts it and the player edits it. presetId is null for a
     * draft that hasn't been saved. motives and secrets are the hidden plot: the narrator sees the motives, only the director
     * sees the secrets.
     */
    public record StoryDraft(Long presetId, String idea, List<WriterAnswer> answers, String title, String description,
                             String scenario, List<CastCard> characters, String creatorPrompt, String prologue, String goal,
                             List<PresetRelationship> relationships, String motives, String secrets, Boolean guildBoard,
                             String rankLabel) {
    }

    /** A question the writer asks about the idea before writing, with a few suggested answers. */
    public record WriterQuestion(String question, List<String> options) {
    }

    /** The player's answer to one of the writer's questions. */
    public record WriterAnswer(String question, String answer) {
    }

    public record WriterQuestionsRequest(String idea) {
    }

    /**
     * answers: the player's answers to the writer's questions, if any. presetId: write a new draft for an existing story,
     * replacing nothing until it is saved.
     */
    public record GenerateStoryRequest(String idea, List<WriterAnswer> answers, Long presetId) {
    }

    public record PresetIdRequest(Long presetId) {
    }

    public record CastCard(String name, String role, String blurb) {
    }

    /** ooc.ai's story page: description, cast, starting scenario, prologue preview, and the latest play to continue. */
    /**
     * choices: what the player picks before starting (title and description only; what each adds stays hidden). generated:
     * the world, its people and the opening are made new for every game, so there is no fixed prologue to preview.
     */
    public record StoryPresetDetail(String key, String title, String description, List<CastCard> characters, String scenario,
                                    String prologue, Long latestStoryId, List<PresetChoice> choices, boolean generated,
                                    String hero) {
    }

    public record StoryAvatar(Long avatarId, String name, String details, boolean current) {
    }

    // ----- Memories panel, as on ooc.ai: Long-term, Temporary, Relationships, Goal -----

    public record MemoryItem(Long memoryId, Integer seq, String title, String entry) {
    }

    public record RelationshipItem(Long relationshipId, String name, String line) {
    }

    /** An open thread: a mystery, danger, promise or setup that hasn't paid off yet. */
    public record ThreadItem(Long threadId, String name, String line) {
    }

    public record StoryRecords(List<MemoryItem> longTerm, List<MemoryItem> temporary, List<RelationshipItem> relationships, String goal,
                               List<ThreadItem> threads) {
    }

    // ----- The memory keeper's and suggester's JSON replies -----

    /** formerly: the entry's old name when someone listed by a description ("Spear Woman (Leader)") is now named. */
    public record RelationshipUpdate(String name, String line, String formerly) {
    }

    public record TitledMemory(String title, String summary) {
    }

    /** resolved: the thread was answered or ended, so it leaves the list. */
    public record ThreadUpdate(String name, String line, Boolean resolved) {
    }

    /**
     * newTemporary is empty unless something significant changed; a new batch moves the old one into Long-term. suggestions is
     * filled only when the same request also writes the reply's suggestions (StoryPrompts.KEEPER_WITH_SUGGESTIONS).
     */
    public record MemoryUpdate(List<TitledMemory> newTemporary, List<RelationshipUpdate> relationships, List<ThreadUpdate> threads,
                               String goal, List<String> suggestions, StatusFields status, Boolean contractDone,
                               List<PowerChange> powerChanges, List<StoryCastPerson> people, Boolean movedPlace,
                               Boolean beatHappened, String upset, String today, String safeUntil, String safeWhy,
                               List<DealUpdate> deals, List<String> plotKnown, String role, List<DealEnd> dealsEnded,
                               List<String> unexplained, List<Integer> explained, List<DealEvent> dealEvents,
                               List<ArchiveRecord> records, List<WorldEntry> world, List<AwayBeat> away,
                               ChapterUpdate chapter, CultivationDtos.CultUpdate cultivation,
                               List<com.cerouno.mythrift.games.ng.world.ChangeForm.Item> changes) {
    }

    /**
     * A piece of the world the memory step or the director adds to the codex (docs/games/story/04-world-codex.md): its name
     * ("Azure Mist Sect", "Mistfoot"), kind (place, group, custom, lore, item, creature...), tags to find it by, and the
     * text: what it is, its structure and details, as the story established or the director set down.
     */
    public record WorldEntry(String entry, String kind, List<String> tags, String text) {
    }

    /**
     * /askai's answer (the player, 2026-11-23: ask why, and have wrong memory fixed through the AI, not fix-deploy cycles):
     * the answer shown, the corrections to apply (empty for a plain question), and whether the last scene is rewritten with
     * a correction.
     */
    public record AskAiReply(String answer, AskAiFixes fixes, Boolean rewriteLastReply, String rewriteHow) {
    }

    /**
     * Corrections to the saved state. money, power, rank, goal, role: the corrected value, or empty to leave it. Lists add or
     * remove entries. people: corrections to someone's card (never their name or sex). retractRecords: archive record ids that
     * are wrong; addRecords: corrected records. dealsEnded: by their number among the open deals.
     */
    public record AskAiFixes(String money, String power, String rank, List<String> itemsAdd, List<String> itemsRemove,
                             List<String> artsAdd, List<String> artsRemove, List<String> injuriesAdd, List<String> injuriesRemove,
                             String goal, String role, List<PersonFix> people, List<Long> retractRecords,
                             List<ArchiveRecord> addRecords, List<DealEnd> dealsEnded) {
    }

    /** A correction to a person's card: how they feel, their mood, what they know or wrongly know. */
    public record PersonFix(String name, String feeling, String mood, List<String> knowsAdd, List<String> knowsRemove) {
    }

    /**
     * One record for the story's archive, written by the memory step about the newest exchange: what happened in detail,
     * who was involved, where, the things in it (items, groups, techniques), plain words someone might later use for it,
     * a kind and an importance (1 small to 5 life-changing). See docs/games/story/03-archive.md.
     */
    public record ArchiveRecord(String summary, List<String> people, List<String> places, List<String> things,
                                List<String> words, String kind, Integer importance) {
    }

    /** The memory step's answer for one person (docs/games/story/01-npc-registry.md); card is an id or "new". */
    public record StoryCastPerson(String card, String label, String name, Boolean nameHeard, String role, String looks,
                                  String level, String mood, String callsPlayer, String theory, String feeling, String seen,
                                  String whereabouts, Boolean died, List<StoryCastKnow> learned, List<StoryCastBond> bonds,
                                  List<String> arts, PersonLife life, String personality, String want, String nature,
                                  String natureWhy) {
        /**
         * personality and want: written by the memory step only in an AI-only story, which has no director to give them.
         * nature and natureWhy: a known person's manner changed by something big the story showed, and that event; a
         * change without one isn't made (the player, 2026-11-27).
         */
        public StoryCastPerson(String card, String label, String name, Boolean nameHeard, String role, String looks, String level,
                               String mood, String callsPlayer, String theory, String feeling, String seen, String whereabouts,
                               Boolean died, List<StoryCastKnow> learned, List<StoryCastBond> bonds, List<String> arts, PersonLife life,
                               String personality, String want) {
            this(card, label, name, nameHeard, role, looks, level, mood, callsPlayer, theory, feeling, seen, whereabouts, died, learned,
                    bonds, arts, life, personality, want, null, null);
        }

        public StoryCastPerson(String card, String label, String name, Boolean nameHeard, String role, String looks, String level,
                               String mood, String callsPlayer, String theory, String feeling, String seen, String whereabouts,
                               Boolean died, List<StoryCastKnow> learned, List<StoryCastBond> bonds, List<String> arts, PersonLife life) {
            this(card, label, name, nameHeard, role, looks, level, mood, callsPlayer, theory, feeling, seen, whereabouts, died, learned,
                    bonds, arts, life, null, null);
        }

        public StoryCastPerson(String card, String label, String name, Boolean nameHeard, String role, String looks, String level,
                               String mood, String callsPlayer, String theory, String feeling, String seen, String whereabouts,
                               Boolean died, List<StoryCastKnow> learned, List<StoryCastBond> bonds, List<String> arts) {
            this(card, label, name, nameHeard, role, looks, level, mood, callsPlayer, theory, feeling, seen, whereabouts, died, learned,
                    bonds, arts, null);
        }
    }

    /**
     * What makes someone feel alive (the player, 2026-11-23): sex, age and origin are fixed once set; voice is how they
     * talk; habits, interests, likes and dislikes grow and change with the story (a new like replaces an old dislike of the
     * same thing). Given in full for a new person; for someone known, only what a scene showed new.
     */
    public record PersonLife(String sex, String age, String origin, String voice, List<String> habits, List<String> interests,
                             List<String> likes, List<String> dislikes, String why) {
        /** why: the event behind a change of something they had (a dislike turned to a like); none, and it isn't made. */
        public PersonLife(String sex, String age, String origin, String voice, List<String> habits, List<String> interests,
                          List<String> likes, List<String> dislikes) {
            this(sex, age, origin, voice, habits, interests, likes, dislikes, null);
        }
    }

    /** Something a close person did while away from the scene, for the narrator to bring in when it fits (2026-11-27). */
    public record AwayBeat(String card, String did) {
    }

    public record StoryCastKnow(String fact, String how) {
    }

    public record StoryCastBond(String with, String bond, String why) {
    }

    public record StoryCastStranger(String label, String is, String why, String purpose, String name, String role,
                                    String level, String looks, String personality, String want, List<String> arts, PersonLife life) {
        public StoryCastStranger(String label, String is, String why, String purpose, String name, String role, String level,
                                 String looks, String personality, String want, List<String> arts) {
            this(label, is, why, purpose, name, role, level, looks, personality, want, arts, null);
        }
    }

    public record StoryCastSpread(String from, String to, String fact, String how) {
    }

    public record StoryCastNote(String card, String purpose, String offscreen, String level, String why, String want,
                                String fear, String secret, String tier, List<StoryCastBond> bonds, List<String> arts, PersonLife life) {
        public StoryCastNote(String card, String purpose, String offscreen, String level, String why, String want, String fear,
                             String secret, String tier, List<StoryCastBond> bonds, List<String> arts) {
            this(card, purpose, offscreen, level, why, want, fear, secret, tier, bonds, arts, null);
        }
    }

    /** The director's whole answer: the arc, and with cards its strangers, spread knowledge and notes. */
    public record DirectorReply(String action, String title, String secretTruth, String antagonist, List<String> notYetMet,
                                List<ArcBeat> beats, Integer currentBeat, String twist, String offscreen, String cutaway,
                                String mayReveal, List<StoryCastStranger> strangers, List<StoryCastSpread> spread,
                                List<StoryCastNote> people, List<String> leads, String parkedLead, List<DealFate> dealFates,
                                List<WorldEntry> world) {
        public ArcPlan arc() {
            return new ArcPlan(action, title, secretTruth, antagonist, notYetMet, beats, currentBeat, twist, offscreen, cutaway, mayReveal);
        }
    }

    /**
     * One change to the power's numbers in an exchange: the words of the newest exchange that show it, the counter as the
     * Power line names it, the amount, and why.
     */
    public record PowerChange(String quote, String counter, Integer change, String why) {
        public PowerChange(String counter, Integer change, String why) {
            this(null, counter, change, why);
        }
    }

    public record MergedMemory(String title, String summary) {
    }

    public record MergedMemories(List<MergedMemory> memories) {
    }

    public record Suggestions(List<String> suggestions) {
    }
}
