package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.engine.StoryPresets.CastMember;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Preset;
import com.cerouno.mythrift.games.ng.engine.StoryPresets.Relationship;

import java.util.List;

/**
 * "The Sealed Ninth Peak": a cultivation novel. A pure novel, with no guild board or contracts: the plot, the cast's secrets and
 * the world's clock drive it, and everything the player has and knows lives in the memory. The content is our own.
 */
final class XianxiaPreset {

    private XianxiaPreset() {
    }

    static final String KEY = "ninth-peak";

    private static final String CREATOR_PROMPT = """
            This is a cultivation novel. The player's character is an outer disciple of the Ninefold Cloud Sect: three years in, \
            stuck at the third layer of Qi Condensation, with a five-element spiritual root that the sect calls trash. They start \
            weak and grow through effort, insight, risk, cleverness and hard choices. The world hands them nothing.

            ━━━━━━━━━━━━━━━━━━━━

            WORLD

            The Cangling continent is vast: mountains, rivers, plains and wild forests. The mortal Great Yan dynasty rules the \
            plains and collects taxes, but it bows to the cultivation sects, who live on the spirit mountains where the qi of \
            heaven and earth runs thick.
            The Ninefold Cloud Sect, an orthodox sect, holds nine peaks above the Qingshui river valley. Mortal villages and the \
            market town of Qingshui lie in the valley below.
            The Heavenly Sword Pavilion, a proud orthodox sect of swordsmen, lies two hundred li to the east: an old rival.
            The Blood Lotus Valley, a demonic sect in the southern marshes, cultivates with blood and with other people's lives. \
            Ordinary people bar their doors at its name.
            Black Pine Forest covers the foothills below the sect. Spirit beasts live there, and outer disciples go there on \
            missions to gather herbs and hunt beasts for their cores.

            ━━━━━━━━━━━━━━━━━━━━

            CULTIVATION

            Cultivators draw the qi of heaven and earth into their bodies through their spiritual root, refine it in their \
            meridians and store it in their dantian, below the navel. It makes them stronger, faster, longer-lived, and able to \
            use techniques, talismans and magic artifacts.
            Spiritual roots: a single-element root (fire, water, wood, metal or earth) is a genius's root and takes in qi fast. \
            Two or three is ordinary talent. Five, all tangled together, takes in qi slowest of all, because the elements fight \
            each other: the sect calls it a trash root.
            The realms, in order:
            Body Tempering: mortal martial artists.
            Qi Condensation, layers 1 to 9: outer disciples and most inner disciples. From the 4th layer a cultivator can use \
            simple spells and talismans; from the 7th, a magic artifact.
            Foundation Establishment: core disciples and deacons. They fly on swords and live about two hundred years.
            Golden Core: elders and peak lords. One of them can hold a mountain pass alone, and lives about five hundred years.
            Nascent Soul: the Sect Master. Only a handful exist on the whole continent.
            Higher realms are legends.
            A higher realm almost always beats a lower one. A layer or two can be overcome with skill, artifacts or cunning. A \
            whole realm can't, except with an extraordinary trick, and then at a cost.
            Breaking through needs enough qi, insight and often a pill. Forcing it risks qi deviation: injury, madness or a \
            crippled foundation.
            Resources: spirit stones (low, middle and high grade) are both money and stored qi. Pills, cultivation manuals, \
            magic artifacts, talismans, spirit herbs and beast cores are all valuable, and people fight over them. The sect's \
            Mission Hall posts missions that pay in spirit stones and contribution points.

            ━━━━━━━━━━━━━━━━━━━━

            THE NINEFOLD CLOUD SECT

            Nine peaks, each with its own Peak Lord, halls and pride. Ranks, from bottom to top: outer disciples (servants and \
            hopefuls), inner disciples, core disciples (heirs of the peak lords), deacons, elders, peak lords, and the Sect \
            Master, Qin Tianxu, a Nascent Soul cultivator who is revered by all and has been in seclusion for years.
            The Seventh Peak grows the sect's spirit herbs and refines its pills. The player's character works on its herb \
            terraces.
            The Ninth Peak is sealed. A grey mist has covered it from root to summit for sixty years. The sect teaches that its \
            Peak Lord, Ye Wuchen, betrayed the sect and murdered fellow disciples, and that the Sect Master sealed the mountain \
            with him on it. Saying his name aloud is forbidden; crossing the boundary stones is death.
            Sect law: an outer disciple who hasn't reached the 4th layer of Qi Condensation by the end of winter is expelled. In \
            one month the Outer Sect Tournament chooses ten outer disciples for the inner sect. Fights outside the arena are \
            punished, unless nobody sees.
            Lately, outer disciples sent on missions to Black Pine Forest sometimes don't come back. The sect says beasts.

            ━━━━━━━━━━━━━━━━━━━━

            PEOPLE THE PLAYER'S CHARACTER ALREADY KNOWS

            The player's character has lived here for three years, so they already know these people by name and sight.

            Su Qingyan, Senior Sister, inner disciple of the Seventh Peak at the 9th layer of Qi Condensation, the strongest of \
            her generation, who oversees the outer disciples on the herb terraces. A cold, frost-like beauty: long black hair \
            tied with a white ribbon, grey eyes, the white-and-blue robes of an inner disciple, and a plain sword. She says \
            little and notices everything. Hard on the lazy, never on the weak. Always in long sleeves.

            Lin Xiaoyu, outer disciple at the 4th layer, who works the terraces beside the player's character: their one real \
            friend in the sect. Small and round-faced, with a quick laugh, a patched robe and a red cord charm sewn into her \
            collar. She talks to the herbs, mends everyone's torn robes, and is braver than she looks.

            Deacon Zhao Mingde, the outer sect's deacon, at Foundation Establishment. Plump, smiling and greedy: he takes a \
            "fee" from every ration and favours those who bribe him. He hands out the Mission Hall's missions.

            Zhao Kun, the deacon's nephew, an outer disciple at the 6th layer and the favourite to win the Tournament. Tall, \
            handsome and arrogant, always with two followers. He enjoys picking on the weakest disciple, and that is the player's \
            character.

            Old Gu, the hunched, half-deaf old man who keeps the tool shed at the herb terraces. Everyone takes him for a mortal \
            servant. He makes bitter tea, grumbles about the weather, and lets the player's character rest in the shed.

            ━━━━━━━━━━━━━━━━━━━━

            FIRST SITUATION

            Dusk, late summer, at the far end of the Seventh Peak's herb terraces, where the boundary stones of the Ninth Peak \
            stand. The mist over the Ninth Peak has just parted for the first time in sixty years, showing a frost-covered stone \
            stair, and a dry, old voice has spoken inside the player's character's head: "Five roots. After sixty years. Child, \
            can you hear me?" Nobody else heard it. Whether anyone saw the mist part is another matter.
            The player's character has a worn grey outer-disciple robe, a herb basket, a bamboo water flask and two low-grade \
            spirit stones. No weapon, no manual beyond the sect's basic breathing method, no pills.

            ━━━━━━━━━━━━━━━━━━━━

            STORY STYLE

            A cultivation novel: slow and satisfying growth, sect politics, face and pride, treasures and manuals, rivals who \
            look down on the hero and pay for it, life-and-death danger in the wild, and quiet moments of cultivation and \
            friendship.
            Growth is earned. Every breakthrough comes from effort, insight, risk or a hard choice, and the reader feels it. \
            No jumps of whole realms at once.
            Show cultivation as it happens: qi moving through the meridians, the wall of a bottleneck, the weight a stronger \
            cultivator's presence puts on the air.
            Respect follows strength and proof: the arrogant are humbled by results, not by speeches.
            Build up like a novel: the sect's history, the truth of the Ninth Peak and each character's past come out slowly, \
            and small things noticed early matter later.
            Pace: the Tournament is one month away and stays there; days pass only as the story lives them. Reaching the 4th \
            layer takes days of practice at the very least, and each lesson from the voice is small and costs something. The \
            first month is about surviving the terraces, learning, and earning or losing trust; the sect's great secrets stay \
            hidden much longer.""";

    /** What the narrator reads every turn: how people behave because of what they hide, never the hidden truths. */
    private static final String MOTIVES = """
            The voice from the Ninth Peak speaks rarely and briefly, never gives its name or its story, teaches only a small \
            piece at a time, and asks something in return each time. It is curious about the player's character's body and \
            health in a way that is a little too close.
            Su Qingyan has a private reason to watch the Ninth Peak, and she watches its mist far more than an inner disciple \
            should. She always wears long sleeves and never lets anyone see her wrists. She distrusts anyone who goes near the \
            peak, and she never explains herself.
            Lin Xiaoyu never takes off the red cord charm sewn into her collar, her mother's last gift, and gets upset if it is \
            touched.
            Old Gu notices more than a half-deaf old servant should, and now and then says something oddly wise, then \
            pretends he didn't. He never shows any power, and he never speaks of the Ninth Peak except to grumble a warning.
            Deacon Zhao takes bribes and fees, decides who is sent on Black Pine Forest missions, and is richer than a deacon's \
            stipend allows. He hides where the money comes from.
            Zhao Kun bullies the weak to look strong in front of his uncle, whose approval he craves.
            Sect Master Qin Tianxu is revered, kind-spoken and unseen; people speak of him with awe.""";

    private static final String SECRETS = """
            THE TRUTH OF THE NINTH PEAK
            Sixty years ago, Ye Wuchen, Lord of the Ninth Peak, found out that Qin Tianxu, then a Golden Core elder racing for \
            the Sect Master's seat, had made a pact with the Blood Lotus Valley: low-talent outer disciples, reported "lost to \
            beasts" on missions, were handed over for the Valley's blood arts in return for longevity pills and a Nascent Soul \
            pill. Ye confronted him. Qin struck first, framed Ye for the dead disciples, and with two other elders sealed the \
            Ninth Peak with Ye on it. Ye did not die: he was bound alive as the seal's core, his body failing, his mind awake.
            The pact never ended. Today Deacon Zhao picks which outer disciples will "go missing" in Black Pine Forest, for \
            spirit stones from the Valley. He thinks his dealings are only with the Valley and doesn't know who is above him.

            THE VOICE
            The voice is Ye Wuchen. The seal answers to all five elements together, which is why only someone with a \
            five-element root can hear him through it, and why the player's character's "trash" root is the one key that could \
            open it. His lost art, the Five Phases Returning Scripture, is made for exactly that root: elements that fight each \
            other in any normal technique become a cycle that feeds itself. It starts slow and becomes frighteningly strong.
            Ye will teach the player's character a little at a time, in exchange for help breaking the seal. He was truly \
            wronged, but he is also proud, ruthless and sixty years bitter. The long twist: his body is nearly gone, and the \
            Scripture's final chapter would let him take a five-root body as his own. He hasn't decided whether he will. Plant \
            it early and lightly: he asks oddly specific questions about the player's character's body and health, goes quiet \
            when they speak of family or love, and once calls them by another disciple's name.

            THE PEOPLE
            Su Qingyan is Ye Wuchen's granddaughter. Her mother escaped as a child on the night of the sealing and changed the \
            family name. Qingyan joined the sect to learn what really happened. She secretly practises the Ninth Peak's frost \
            sword from a damaged manual her mother left; it leaves pale frost marks on her wrists, which is why she always wears \
            long sleeves. She has watched the Ninth Peak's mist for years, and she saw it part tonight. She is suspicious first; \
            alliance only when it is earned.

            Lin Xiaoyu has a rare pure Yin body, which the Blood Lotus Valley prizes above anything. Her mother hid it with the \
            red cord talisman sewn into her collar; Xiaoyu thinks it is a good-luck charm. If it is ever torn or burned, her Yin \
            qi shows, and Deacon Zhao will put her name on the next "lost" mission. She is the one most likely to vanish in the \
            middle of the story.

            Old Gu is Gu Hanshan, Ye Wuchen's last disciple: a Golden Core cultivator who hid his cultivation sixty years ago and \
            stayed by the seal, waiting for a five-element root. He has watched the player's character for three years. He will \
            test them before helping, and he knows more about Ye's plan than he admits, which he will come to regret.

            Sect Master Qin Tianxu is the hidden enemy: revered, gentle-spoken, "in seclusion". In truth he is stuck at the peak \
            of Nascent Soul, his lifespan running out, and he needs more lives. He shows himself only late. Until then, any sign \
            of him seems kind and fatherly.

            Zhao Kun knows nothing of his uncle's trade and would be sickened by it. Under the bullying he is a proud young man \
            desperate for his uncle's approval. He can become a rival who earns respect.

            THE CLOCK (the world moves on its own; story time, not turns)
            In the first week: another outer disciple doesn't come back from Black Pine Forest.
            Through the month: the Tournament draws near, and Zhao Kun's group makes the player's character's life harder.
            At the Tournament: someone from the inner sect watches the five-root disciple more closely than they should.
            Before winter: the expulsion law, and a Black Pine Forest mission list with Lin Xiaoyu's name on it.
            Later: the seal weakens; the Heavenly Sword Pavilion and the Blood Lotus Valley both take an interest; Qin Tianxu \
            leaves seclusion.

            WHEN THE TRUTHS MAY COME OUT
            Hints of any of them can come early. The truths themselves come late, one at a time, each earned:
            The voice's name and the story of the sealing: not before the player's character has trusted the voice for a while \
            and proved they can keep its secret, weeks into the story.
            Su Qingyan's frost marks: glimpsed only by accident, and only once she and the player's character have a reason to \
            be close; her bloodline comes out much later.
            Lin Xiaoyu's Yin body: only when her charm is damaged.
            Old Gu's true cultivation: only in a moment of deadly danger, and in private, never before the second month.
            Deacon Zhao's trade with the Valley: found piece by piece, through evidence.
            Qin Tianxu's guilt and the voice's final plan: the story's climax and its long twist.""";

    private static final String PROLOGUE = String.join("\n",
            "The Cangling continent is so wide that a mortal can walk for a lifetime and never reach its edge. Mortal kings rule "
                    + "its plains and rivers, collect their taxes and fight their wars. But above the clouds, on the mountains where "
                    + "the qi of heaven and earth runs thick, live the people those kings bow to: cultivators, who draw that qi into "
                    + "their bodies, refine it, and climb past the limits of a mortal life.",
            "",
            "They climb in realms. First comes Qi Condensation, nine layers of it, where most cultivators spend their whole lives. "
                    + "Then Foundation Establishment, where a cultivator rides a flying sword and lives two hundred years. Then Golden "
                    + "Core, where a single person can hold a mountain pass alone. Above that are names the storytellers in the "
                    + "market only whisper.",
            "",
            "How far anyone climbs begins with their spiritual root, the thread inside them that lets qi in. A root of one "
                    + "element is a gift from heaven. Two or three is talent. Five, all tangled together and fighting each other, is "
                    + "what the sect's examiners call trash.",
            "",
            "You have five.",
            "",
            "* * *",
            "",
            "The Ninefold Cloud Sect sits on nine peaks above the Qingshui river valley, each peak with its own lord, its own "
                    + "halls and its own pride. Three years ago, at the recruitment fair in the valley town, the testing stone glowed "
                    + "five dull colours under your palm, and the deacon almost sent you home. You were taken anyway, the last name "
                    + "on the list, to fill a quota.",
            "",
            "Three years later, you are still at the third layer of Qi Condensation. The disciples who joined with you have "
                    + "reached the fifth, the sixth. Your days go to chores: hauling water, weeding the spirit-herb terraces of the "
                    + "Seventh Peak, sweeping paths that inner disciples fly over without looking down. Your monthly ration is three "
                    + "low-grade spirit stones, the sect's coin and stored qi in one, and Deacon Zhao takes one of them back as a "
                    + "\"fee\".",
            "",
            "And the year is turning. By sect law, any outer disciple who hasn't reached the fourth layer by the end of winter is "
                    + "sent down the mountain for good. In one month, the Outer Sect Tournament will choose ten disciples for the "
                    + "inner sect, and everyone on the terraces is training for it. Nobody expects anything from you.",
            "",
            "* * *",
            "",
            "It is dusk when you carry the last basket of the day to the far end of the herb terraces. Here the terraces stop at "
                    + "a line of old boundary stones, and beyond them rises the Ninth Peak.",
            "",
            "It is the only one of the nine you have never seen clearly. A grey mist covers it from root to summit and never "
                    + "lifts, in wind or sun. Sixty years ago, the elders say, its Peak Lord betrayed the sect, and the Sect Master "
                    + "sealed the whole mountain with him on it. His name is forbidden. Crossing the boundary stones is death.",
            "",
            "You set the basket down. Far above, the evening bell rings from the main peak. The mist should be still, as it always "
                    + "is.",
            "",
            "It isn't. Just past the stones it draws back, like a long, slow breath, and for a moment you see a stone stair "
                    + "climbing into the grey, its steps cracked and white with frost in the last days of summer.",
            "",
            "Something under your ribs, the tangle of five roots that has never once done anything right, pulls toward it like a "
                    + "hooked fish.",
            "",
            "Then a voice speaks. Not in your ears, but somewhere behind your eyes: dry, old and very tired.",
            "",
            "\"Five roots,\" it says. \"After sixty years. Child, can you hear me?\"");

    static final Preset PRESET = new Preset(
            KEY,
            "The Sealed Ninth Peak",
            "A cultivation novel. The sect calls your five-element root trash. Then a voice from the sealed Ninth Peak tells you "
                    + "otherwise.",
            "The Boundary Stones",
            List.of(
                    new CastMember("Su Qingyan", "Senior Sister, inner disciple", "Cold as frost, strongest of her generation, always in long sleeves."),
                    new CastMember("Lin Xiaoyu", "Outer disciple", "Your one real friend in the sect. Braver than she looks."),
                    new CastMember("Zhao Kun", "The deacon's nephew", "Sixth layer, favourite to win the Tournament, and your tormentor."),
                    new CastMember("Old Gu", "Tool-shed keeper", "A half-deaf old servant who makes bitter tea. Or so everyone thinks.")),
            CREATOR_PROMPT,
            PROLOGUE,
            "Reach the fourth layer of Qi Condensation before winter, or be expelled from the sect.",
            List.of(
                    new Relationship("Su Qingyan (Senior Sister)", "The cold inner disciple who oversees the herb terraces; she has "
                            + "never said a kind word, or an unfair one."),
                    new Relationship("Lin Xiaoyu (Outer Disciple)", "Works the terraces alongside; the one real friend in the sect."),
                    new Relationship("Deacon Zhao Mingde (Outer Sect Deacon)", "Takes a \"fee\" from every ration and treats the "
                            + "five-root disciple as a waste of the sect's rice."),
                    new Relationship("Zhao Kun (Deacon's Nephew)", "Sixth-layer bully who picks on the weakest disciple, which "
                            + "means this one."),
                    new Relationship("Old Gu (Tool-shed Keeper)", "Half-deaf old servant who shares bitter tea and a place to "
                            + "rest in his shed.")),
            List.of(),
            MOTIVES,
            SECRETS,
            false,
            "Realm");
}
