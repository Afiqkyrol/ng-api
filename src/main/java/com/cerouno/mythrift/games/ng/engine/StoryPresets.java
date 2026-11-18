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
     * motives are how the cast behaves because of what they hide, written without the hidden truths themselves: the narrator
     * reads them every turn. secrets are the truths, the twists and the clock: only the hidden director reads them, and it
     * releases one piece at a time to the narrator, so a fast model can't spend the whole plan in a few turns. The player sees
     * neither. guildBoard gives the story /board, /take and contracts; a pure novel has none, and everything lives in the
     * memory. rankLabel names the status card's rank row ("Rank", "Realm").
     * A new story of any genre is one more Preset: the platform prompts carry no world of their own.
     */
    public record Preset(String key, String title, String description, String scenario, List<CastMember> characters,
                         String creatorPrompt, String prologue, String goal, List<Relationship> relationships,
                         List<SceneImage> images, String motives, String secrets, boolean guildBoard, String rankLabel) {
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

            Actions have consequences, success and failure are both possible, and clever plans are rewarded. The player's \
            choices steer the story, but the world has its own plot that moves whether or not they are looking.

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
            Avoid repeating the same kind of encounter.
            The player earns their reputation through what they do.
            Big achievements change the world for good.
            Build up like a novel: each companion has a past that comes out slowly, the Reach has secrets of its own, and \
            small things noticed early matter later.""",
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
                            "The company makes camp for the night on the road for the first time.")),
            """
            Kaede never lets anyone else carry her spear, goes still at the sound of Asahiro accents, and turns any \
            question about her family into a joke or an argument.
            Hina knows every back alley and dock in the Reach better than a travelling scout should, pays a few dockhands \
            nobody else knows, and steals food out of habit, never out of need.
            Chiyo is slow to anger and frightened of her own temper. Near ruins and dungeons she grows quiet, touches the \
            bear painted on her shield, and sleeps badly.
            Yuki is always tired after healing, more than a healer should be, and hides it. She brushes off any worry about \
            herself.
            None of the four talks about why they left Asahiro.
            The System speaks like a polite clerk and is never wrong about the rules.""",
            """
            THE COMPANY'S HIDDEN PASTS

            Kaede Shirogane is not a merchant's daughter, as she tells people. She is the disowned heir of House Shirogane, \
            the spear clan that guards Asahiro's emperor. She ran from a marriage that would have paid off her father's debts \
            and took the clan's spear, Moonwake, with her. That is why she hates owing anyone. Her uncle has quietly posted \
            a bounty for the spear and "the runaway"; two Asahiro men in grey travelling cloaks are asking after a red-haired \
            spearwoman in the river towns. Clues: she never lets anyone else carry the spear, goes still at the sound of \
            Asahiro accents, and once signs a guild form with a name she crosses out.

            Hina Kosaka was a street thief and informant for the Lantern Ring, the smugglers who run the Reach's rivers, \
            before the company took her in. She still owes them. Once the player's skill becomes known, a Lantern Ring \
            contact will lean on her to report on the player, and she will be torn between the debt and her friends. Clues: \
            she knows every back alley, pays some dockhands no one else knows, and steals food out of an old habit from \
            starving years.

            Chiyo Otsuka was a guard at the Shrine of the Sleeping Bear in Asahiro, whose order watched over a sealed ruin. \
            The bear painted on her shield is a ward-seal, not decoration. Since the dungeons began reopening she has had \
            dreams that match them, and she can feel them open. She is slow to anger because, once, in a rage, the shrine's \
            blessing made her kill a man with her bare hands, and she is afraid of it happening again.

            Yuki Minase's healing is not ordinary light magic. She heals by giving away her own life, a little each time. Her \
            hair was black when she left Asahiro; it turned silver from the healing. The others think she is only tired. She \
            hides it because she would rather be useful than safe. The mage-kings' ruins hold the same kind of life-binding \
            magic, which ties her secret to the main mystery.

            Why the four left Asahiro together: Kaede's flight. The other three chose to go with her, and none of them will \
            say so to a stranger.

            THE REACH'S HIDDEN TRUTHS

            The mage-kings' towers were not only fortresses. They were prisons that bound captured monsters and their power. \
            The dungeons are reopening because someone is breaking the seals on purpose, to harvest the cores and rebuild a \
            mage-king's crown. That someone sits in Halverd, high in Corvane's own court.

            The System that brought the player is not what it says. It speaks like a kindly clerk, but it is what is left of a \
            mage-king, and the player's death was not an accident: it chose them. One day it will ask for something in \
            return. This is the story's long twist: plant it with small oddities (the System knowing things it shouldn't, \
            ruins reacting to the player) long before it is revealed.

            The Duchy of Erst's spring raids are cover: Erst's agents are hunting the same tower seals.""",
            true,
            "Rank");

    private static final List<Preset> ALL = List.of(SYSTEM_SKILL_PRESET, XianxiaPreset.PRESET);

    public static List<Preset> all() {
        return ALL;
    }

    public static Optional<Preset> find(String key) {
        if (key == null) return Optional.empty();
        String k = key.trim().toLowerCase(Locale.ROOT);
        return ALL.stream().filter(p -> p.key().equals(k)).findFirst();
    }
}
