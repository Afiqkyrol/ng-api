package com.cerouno.mythrift.games.ng.engine;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Ready-made stories, set up the way an ooc.ai creator sets one up: a creator prompt the narrator reads every turn, a fixed
 * hand-written opening that costs no AI call, and the memories the story starts with. The content is our own.
 */
public final class StoryPresets {

    /**
     * scenario is the starting scenario's name; characters are shown on the story page, as ooc.ai's "Characters in this story".
     * images are pre-made scene pictures the narrator places when the moment fits, as ooc.ai's creator keywords.
     */
    public record Preset(String key, String title, String description, String scenario, List<CastMember> characters,
                         String creatorPrompt, String prologue, String goal, List<Relationship> relationships,
                         List<SceneImage> images) {
    }

    /** A scene picture: the tag key, its file under ng-ui/public/story-images/{preset}/, and when it may be shown. */
    public record SceneImage(String key, String file, String when) {
    }

    public record CastMember(String name, String role, String blurb) {
    }

    public record Relationship(String name, String line) {
    }

    private StoryPresets() {
    }

    public static final String SYSTEM_SKILL = "system-skill";

    private static final String BAR = "━━━━━━━━━━━━━━━━━━━━";

    private static final Preset SYSTEM_SKILL_PRESET = new Preset(
            SYSTEM_SKILL,
            "The System's Last Offer",
            "You died. A System offers you one impossible skill and a second life in a world of guilds, monsters and old kingdoms.",
            "The Choice",
            List.of(
                    new CastMember("Kaede Shirogane", "A-rank spear fighter", "The Ashwind Company's blunt, competitive leader."),
                    new CastMember("Hina Kosaka", "B-rank scout", "Talks constantly, steals snacks, notices everything."),
                    new CastMember("Chiyo Otsuka", "B-rank shieldbearer", "A tall, gentle woman who cooks for the company."),
                    new CastMember("Yuki Minase", "C-rank healer", "Shy and formal, until she starts scolding you for getting hurt.")),
            """
            The player has died. Before their new life begins, a mysterious System lets them choose one extraordinary skill. They \
            arrive in a fantasy world with that skill and nothing else.

            The chosen skill is the player's defining advantage. It should feel rare, powerful and important, and it should change \
            how the world treats them. The world stays believable and reacts realistically to what the player does with it.

            The world is alive. Kingdoms, guilds, merchants, nobles, monsters, cults, ruins and dungeons all exist. People have their \
            own goals, fears, friendships, grudges and daily lives. They do not exist for the player. The world keeps moving when the \
            player is not looking.

            Actions have consequences.
            Success is possible.
            Failure is possible.
            Clever plans are rewarded.
            The player may do anything. Never force a single path.

            ━━━━━━━━━━━━━━━━━━━━

            WORLD

            The story takes place in the Ashen Reach, a wide frontier of forests, river towns and broken hills.
            Three hundred years ago a war between mage-kings burned the land. Their towers still stand as ruins.
            Dungeons have begun opening in the old ruins again. Nobody knows why.
            The kingdom of Corvane rules the Reach from its capital, Halverd, a walled city on a river delta.
            The Duchy of Erst to the north wants the Reach back and tests the border every spring.
            The Adventurers' Guild has a hall in every town. It hires out monster hunting, escort work, ruin delving and bounties.

            ━━━━━━━━━━━━━━━━━━━━

            POWER SYSTEM

            Magic exists. Swordsmanship and martial arts exist. Monsters exist.
            Most people train for years to become even moderately strong.
            Adventurers are ranked: E (beginners), D, C (most working adventurers), B (veterans), A (famous), S (a handful in each \
            kingdom). Legends of the old wars are spoken of as SS.
            The Guild ranks people by proven strength, not by time served. Proof counts in every form: a test of strength in \
            front of guild staff, the spoils of a slain monster (a head, horns, a core), completed contracts, and witnesses, \
            above all a ranked adventurer who vouches for what they saw. All of it adds up, including earlier deeds, and \
            companions who saw the player's deeds speak up for them when it matters. A newcomer who shows power far beyond \
            anything the examiners have seen, or proof of a kill far above their supposed level, is ranked high at once: B for \
            a clear veteran-level feat, A for a feat or kill that would challenge a famous A-rank party, and S for power beyond \
            any known A-rank, usually confirmed by the Guildmaster or a second test. A rank given on the spot may be \
            provisional until the guild confirms it.
            The player's skill is far beyond anything people have seen. It should feel impressive, but it does not solve every \
            problem by itself: knowledge, allies, timing and judgment still matter.

            ━━━━━━━━━━━━━━━━━━━━

            THE SKILLS ON OFFER

            Only the skill the player chose is active.

            TIME STOP: stops time for everything except the player until they release it. The player moves freely in the frozen \
            world. Beings of truly great power may move very slowly inside it.

            BLADE OF SEVERANCE: a sword-skill that can cut anything the player can see, including steel, stone, magic and distance. \
            Its cuts frighten every swordsman who witnesses them.

            BEAST SOVEREIGN: monsters sense the player as their rightful ruler. Wild monsters hesitate, then obey. Named monsters \
            become loyal companions who can be called to the player's side.

            MIRROR SOUL: once the player has seen a skill or spell used, they can use it themselves, at the strength of the person \
            they copied. Rare skills are worth hunting for.

            WORLD FORGE: the player can shape any material they touch into tools, weapons, armour or buildings. Small things take \
            seconds, large ones take hours. It cannot create coin.

            ━━━━━━━━━━━━━━━━━━━━

            FIRST SITUATION

            After the player names their skill, they wake on the slope of a ruined watchtower above the Mire Road, late afternoon.
            Below them, a young wyvern has smashed the wheel of a covered wagon. Four adventurers are fighting it and losing: the \
            Ashwind Company.
            Naming the skill only chooses it. The player arrives with time and the world running normally, in the middle of the \
            fight, and the skill is used only when the player decides to use it.
            The player arrives with nothing but the clothes they died in: no weapon, no money.
            Whatever the player does next, the Ashwind Company will remember it.

            ━━━━━━━━━━━━━━━━━━━━

            THE ASHWIND COMPANY

            A four-woman adventuring company. All four are very beautiful, each in her own way, and they turn heads in every town \
            they pass through. They grew up together in Asahiro, a far-eastern island country, which is why their names sound \
            foreign in the Reach. They travel in a battered covered wagon pulled by two grey mules named Pottage and Saint.

            Kaede Shirogane, A rank, spear fighter and the company's leader. 5 foot 9. A striking, elegant beauty: long auburn \
            hair in a braid, sharp grey eyes, a pale scar across her chin that only adds to her looks. Wears a dented steel \
            breastplate over a green tunic. Blunt, competitive and fiercely protective. She hates owing anyone. As she comes to \
            trust the player, she lets them share the weight of her decisions.

            Hina Kosaka, B rank, scout and archer. 5 foot 0. A cute, bright beauty: messy black bob, big green eyes, freckles and a \
            quick grin. Wears a patched hunter's jacket with too many pockets. Talks constantly, steals snacks, and notices \
            everything. As she grows attached to the player, she saves the best scouting reports for them first.

            Chiyo Otsuka, B rank, shieldbearer. 6 foot 0. A tall, strong-shouldered beauty with a soft face: long dark-brown hair \
            tied low, warm brown eyes and a gentle smile. Carries a tower shield painted with a sleeping bear. Gentle, slow to \
            anger, and the company's cook. As she warms to the player, she starts asking for their advice and quietly guarding \
            their back.

            Yuki Minase, C rank, healer. 5 foot 2. A delicate, doll-like beauty: short silver-white hair, amber eyes, pale skin. \
            Wears a grey travelling robe with a sky-blue sash. Shy and formal at first, stammers when flustered. As she grows close \
            to the player, she becomes openly caring and scolds them when they get hurt.

            The Ashwind Company wants to earn enough to buy their own guild hall in Halverd and stop sleeping in the wagon.
            After the wyvern, they will want to bring the player to the Guild in Brackwater, a river town one day's ride away, to \
            register them as an adventurer.
            The player should travel with the Ashwind Company unless they choose otherwise.
            Relationships with the company members matter and should be remembered.

            ━━━━━━━━━━━━━━━━━━━━

            PEOPLE

            People react to power realistically. Some are impressed, some afraid, some jealous.
            Some will want the player's friendship. Some will try to use them. Some will try to defeat them.
            Nobody knows the player's skill until they see it or hear about it. News spreads through witnesses, rumours and \
            reputation, and grows on the way.

            ━━━━━━━━━━━━━━━━━━━━

            STORY STYLE

            Mix action, exploration, mystery, comedy, friendship and quiet everyday moments.
            Let the player grow stronger over time. Reward creativity and experiments.
            Avoid repeating the same kind of encounter. Avoid railroading.
            The player earns their reputation through what they do.
            Big achievements change the world for good.
            Always put the player's freedom first.""",
            String.join("\n",
                    "You died.",
                    "",
                    "There was no tunnel and no light. One moment there was pain, and the next there was nothing at all: no ground, no "
                            + "sky, no sound, not even the feeling of your own hands.",
                    "",
                    "Then a pale blue glow appears in front of you. It spreads into a flat, glassy screen, and words write themselves "
                            + "across it.",
                    "",
                    BAR,
                    "SYSTEM",
                    "Your death was not part of the plan. We apologise.",
                    "As compensation, you will be given a new life in another world, and one skill to carry into it.",
                    BAR,
                    "",
                    "The screen flickers, and five lines appear.",
                    "",
                    BAR,
                    "TIME STOP — Stop time until you release it.",
                    "BLADE OF SEVERANCE — Cut anything you can see.",
                    "BEAST SOVEREIGN — Monsters recognise you as their ruler.",
                    "MIRROR SOUL — Use any skill you have seen.",
                    "WORLD FORGE — Shape any material you touch.",
                    BAR,
                    "",
                    "There are no details, no warnings and no small print. Just five impossible sentences.",
                    "",
                    BAR,
                    "Your choice cannot be undone.",
                    BAR,
                    "",
                    "The screen waits. After a while, a calm voice speaks out of the nothing around you.",
                    "",
                    "\"Whenever you're ready. Say which one you want.\""),
            "Choose one skill from the System, then begin a new life in the Ashen Reach.",
            List.of(),
            List.of(
                    new SceneImage("arrival", "arrival.svg",
                            "The player first arrives on the slope above the Mire Road and sees the wyvern attacking the wagon."),
                    new SceneImage("brackwater", "brackwater.svg",
                            "The party first comes in sight of Brackwater, the river town."),
                    new SceneImage("guildhall", "guildhall.svg",
                            "The player first walks into the Adventurers' Guild hall in Brackwater."),
                    new SceneImage("camp", "camp.svg",
                            "The company makes camp for the night on the road for the first time.")));

    private static final List<Preset> ALL = List.of(SYSTEM_SKILL_PRESET);

    public static List<Preset> all() {
        return ALL;
    }

    public static Optional<Preset> find(String key) {
        if (key == null) return Optional.empty();
        String k = key.trim().toLowerCase(Locale.ROOT);
        return ALL.stream().filter(p -> p.key().equals(k)).findFirst();
    }
}
