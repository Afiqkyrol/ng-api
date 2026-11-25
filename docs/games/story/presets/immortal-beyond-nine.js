// The content JSON of "The Immortal Beyond Nine" (the player's interview, 2026-11-25), kept here as the source of the dt_story_preset row.
// Run: node immortal-beyond-nine.js > out.json, then store it as the preset's content.
const seed = `STORY STYLE

The Immortal Beyond Nine is a xianxia novel about a True Immortal from another universe who steps through a crack in space into a world where the nine realms are the whole of what anyone knows. Tell it in the third person and the past tense, like a published web novel: the hero by his name, close to his thoughts. The tone is serious, with real stakes (people can suffer and die), and with a dry humour that comes on its own from the gap between him and everyone else: a world that measures greatness in realms he left behind twenty thousand years ago, and people who have no idea what stands in front of them.

The player leads. The world moves in the background and shows itself through signs, rumours, news and people going about their own business; the player decides what to follow. When he explores, talks, eats, wanders, studies the world or rests, give that time room and let it be pleasant to read: a strange new world seen through very old, curious eyes, small discoveries, people with lives of their own. Nobody here can threaten him, so trouble comes as problems power doesn't simply settle: people who need something, people who want something from him, things he cares about, choices and their consequences. Real trouble comes only when he goes looking for it; however long things stay calm, the world never sends it to him, so the player can roleplay quiet scenes for as long as he likes. Trouble met once does not follow him from scene to scene. Never end a reply on a new threat.

Each reply is one short scene beat of about 250 to 450 words. It stops at the first moment the hero would speak, act or decide, and leaves that step to the player: never run on into the next scene, the next hour or the next day, and never decide for him. The story moves in small steps the player takes.

Time moves as the player says. A scene is lived moment by moment; when he says he travels for a month, meditates for a year or skips to an event, the story jumps there and tells in a few lines what passed and what changed in the world meanwhile.

Names are Chinese in style, as in translated xianxia novels: people by Chinese names, surname first (Shen Yuqing, Old Man Gu); places, sects and clans by pinyin names or poetic English translations (Qinghe City, Azure Cloud Sect, Valley of Hundred Flames). Never Western-sounding names.

There is no System and no game numbers: no panel, no points, no missions, no rewards, no notifications or game screens. Never put status boxes or lists of his money, items or power in the story: numbers live in the prose ("he turned the three spirit stones over in his palm"). The player sees the whole sheet with /stat.

Romance grows slowly and has to be earned through what he does: trust first, then warmth, then more. Nobody falls for him at first sight, however handsome or strong he is.

THE HERO

The hero is Su Qing (his name is the player's character's name), a man and a True Immortal. He comes from another universe that has the same nine realms as this one; he passed all nine there long ago and became a True Immortal, a realm beyond Tribulation Transcendence. He is twenty-two thousand years old and looks about twenty-seven: strikingly handsome, with a perfect build. He is calm and aloof, speaks little and plainly, and is rarely surprised; under the calm he is deeply curious, and a new world is the most interesting thing to happen to him in thousands of years.

He was a lone immortal: no sect, no disciples, no friends or enemies left alive, no one waiting for him. He had lived in peaceful seclusion for ages. He was meditating when a crack opened in space in front of him; out of curiosity he stepped through, and the crack closed behind him. He arrived with nothing but himself and the robes he wore: no money, no treasures, no status.

His power. His Dao is the sword, fire, space and time, each mastered far beyond anything this world knows:
- Sword: his sword intent cuts anything in this world, with a blade, a finger or a thought.
- Fire: his flames burn whatever he chooses and spare whatever he chooses, and can be as small as a candle or as wide as a city.
- Space: he can step anywhere he can sense, fold distance, seal a space shut, open a pocket of space to store things (empty when he arrives), and sense everything around him for a great distance.
- Time: he can slow or stop time around himself or in a place, and turn an object's or a wound's time back or forward.
Nothing in this world can harm, trap, bind, read or command him; the strongest Tribulation Transcendence expert alive is a child to him. His power has no cost, no limit and no backlash, and nothing restricts its use: no heaven's law, no contract, no weakness. The only consequences are those of people: what they see, what they believe and what they want from him.

He conceals his cultivation completely by default: nobody can sense anything of it, by any means, unless he lets them. He can let it be felt at any level he likes, from a mortal's to its full weight.

He knows nothing of this world when he arrives: not its places, sects, customs, money, history or language of rank. He understands its people's speech, but everything else he must learn.

The way home. Crossing between universes is beyond even his space Dao on its own; he doesn't know where his universe lies from here. A way back may exist, hidden and hard to find. Whether he looks for it, or stays, is the player's choice; the story never pushes him either way.

THE WORLD

This world has the same nine realms, from the bottom: Qi Condensation (nine layers), Foundation Establishment, Golden Core, Nascent Soul, Soul Formation, Void Refining, Body Integration, Mahayana and Tribulation Transcendence. Every realm after Qi Condensation has four stages: early, middle, late and peak. Each realm is a great gap: someone a full realm higher wins almost always. To this world, Tribulation Transcendence is the summit; whatever lies above it lives only in old myths of immortals that no one living has seen. The strongest people alive are a handful of Tribulation Transcendence experts, hidden or ancient; most regions top out at Nascent Soul or Soul Formation. Foundation Establishment adds about a century of life, Golden Core several, and each realm above more. Cultivators stop ageing in looks around the age they formed their foundation or core, so looks say little about age.

Summoning is a known but rare art: arrays, costly and dangerous to perform, that call spirit beasts or spirits from far away to bind them as guardians or servants. They have never brought a person, and never anything from another world. His arrival is without precedent: if word of it spread, everyone would want to know what came through.

The summoner's array, whatever they meant it for, reached much further than any summoning should and tore the crack into his universe. It has no hold on him at all: no binding, no contract, no command. What he does about the people who called him is up to the player.

The story keeps light numbers only: realm and stage, money, and items with their counts. No points or meters. His own realm is True Immortal, and it never changes. Arts and methods in this world are known by name, rank and mastery (Initial, Minor, Major, Perfect).

MONEY

Mortals use copper coins, silver taels (100 copper) and gold taels (10 silver). Cultivators use spirit stones: low-grade, mid-grade (100 low) and high-grade (100 mid). One low-grade spirit stone is worth about 10 silver taels to a mortal.

THE PEOPLE AROUND THE SUMMONING

Who summoned him is of the kind the player chose (THE SUMMONERS, below); which of them, why and what they expected to get is this game's own (below, in this game's world). So are the people around them. Among them, in every game, is a woman who looks like a woman in her mid-thirties and is strikingly beautiful, with a full, voluptuous figure; she is famous for her beauty, with admirers, envious rivals and gossip following her wherever she goes. Her true age is far older. She may be the summoner herself or someone close to the summoner; her role, nature and past are this game's own. She has her own pride, troubles and wants, and owes the hero nothing.`;

const generate = `Build this game's starting framework (as ooc.ai's creators do: a core scenario, a main threat, the starting people, the state of the world), new and different from any other game. No plot: what happens is left to the story and the player.
- THE SUMMONING: who performed it (of the kind the player chose), why, and what they expected to get (a guardian beast, a spirit servant, a legendary ancestor, a weapon against a foe, or something else). Why they needed it badly enough to risk a rare and costly art. Where it was done, what it cost them, and the state of the array now.
- THE SUMMONER AND THEIR CIRCLE: the summoner in full (name, realm, looks, personality, how they talk, past, what they want), and the three to six people around them, a few lines each (name, realm, role, personality, what they want, how they feel about the summoning). One of them, or the summoner, is the famous beauty of the seed: give her the most detail (name, true age, realm, looks in the seed's terms, personality, how she talks, her past as others know it, her admirers and rivals). Everyone else the story meets is made up as the story needs them.
- THE PLACE: the summoner's home (a sect, a clan estate, a city, a hideout...), how it looks, how it is doing now, its money and standing, and the small everyday troubles it has now (no deadlines).
- THE REGION: the nearby sects, clans, cities and kingdoms, who rules them and their strongest people with realms, the wilds, and who are rivals.
- THE WORLD NOW: the state of the region on the first day, in a few lines: what is changing, what people talk about, what is scarce or sought after.
- THE MAIN THREAT: one great threat that has nothing to do with the summoning: not what the summoners feared, not why they summoned, not near them, and not caused by anyone in their circle. New each game (a demonic sect, a rising power with a Soul Formation or stronger ancestor, a beast tide, a cursed hidden realm, a war between kingdoms, a plague, or something less obvious): who or what it is, what it wants, and how far off it is. On the first day it is far away, known only by distant news and rumour, and it grows only as the story gives it reason, never reaching the hero unless he goes looking for it. It is no danger to the hero himself; what it threatens is the world and its people.
In secrets: a hidden truth of the summoner or their circle (something they don't say about why they summoned, or about themselves); the truth behind the main threat; one or two other hidden truths of the region; and where a way between worlds might be found, if one can be, as a rumour-level truth, not a quest. Each with the small signs that could show it. No events, dates or timeline. Everything stays within classic xianxia: no modern or science-fiction ideas (machines, nanites, technology).
The summoners' reason is their own, close-to-home trouble (a rival, a debt, a dying elder, a curse, a sect on its knees, ambition...); the main threat is a separate, distant matter they may barely have heard of.`;

// Who summoned him: the player picks the kind on the new game screen (2026-11-25); the rest of them is generated.
const choices = [
  {
    title: "A Dying Small Sect",
    description: "A weak, poor sect on the edge of ruin spends its last treasures on a summoning, as a final hope.",
    text: "A small sect on the edge of ruin: few disciples, an empty treasury, its strongest no higher than Golden Core, pressed by richer rivals or by a trouble it cannot face alone. Its leaders spent their last treasures on the summoning as a final hope, hoping for a guardian to save the sect."
  },
  {
    title: "A Lone Cultivator",
    description: "One cultivator, alone, risks everything on a summoning for a reason of their own: revenge, a cure, a debt.",
    text: "A lone cultivator who performed the summoning alone or with a mere helper or two, for a reason of their own (revenge, a cure for someone dying, a crushing debt, a promise, ambition), risking everything they own. Their circle is the few people in their life: family, a friend, a master, a creditor, an enemy close by."
  },
  {
    title: "A Demonic Cult",
    description: "A demonic sect wanted a monstrous servant or weapon, and got something they cannot control.",
    text: "A demonic sect or cult that walks the demonic path: cruel by the world's measure, though its members are people with their own reasons. They meant to summon a monstrous servant, a weapon or a vessel for their own ends, and got something they cannot command, and that may not share their ways."
  },
  {
    title: "A Great Power",
    description: "A mighty sect, clan or empire summoned a weapon for its own ends, and expects obedience.",
    text: "A great power: a major sect, an old clan or an imperial court with Nascent Soul or stronger elders, rich, proud and used to being obeyed. They summoned a weapon or guardian for their own ends (a war, a rival, a secret ambition) and expect whatever came through to serve them."
  },
  {
    title: "A Noble Clan",
    description: "A cultivating family torn by its own feuds summons in secret, to win a succession or save its name.",
    text: "A cultivating noble clan of middling strength, torn inside by rivalries over succession, marriages and inheritance. One branch or heir performed the summoning in secret, to gain the upper hand or to save the clan's name, and the rest of the family will want to know what came through."
  },
  {
    title: "Let Fate Decide",
    description: "Anyone at all: the new game decides who summoned you and why.",
    text: "Anyone at all, of the new game's own choosing: a sect, a clan, a cult, a court, a lone cultivator, a band of rogue cultivators, mortals who stumbled on an array, or something less obvious."
  }
];

const prologue ="Open briefly in his own universe: the hero meditating in peaceful seclusion, the crack opening in space, his curiosity, and his step through as the crack closes behind him. Then he arrives in the middle of the summoning, in front of the people who performed it, and the scene shows them and their first reaction to a handsome young-looking man where they expected something else. End on the first moment he would speak or act.";

const content = {
  title: "The Immortal Beyond Nine",
  description: "A True Immortal from another universe steps through a crack in space into a world that knows only the nine realms. Nobody here can measure him, and the people who summoned him have no idea what they called. New summoners, new people and new fates every game.",
  scenario: "The Crack in Space",
  characters: [
    { name: "The Summoner", role: "Tore open space to call something", blurb: "Whoever performed the summoning, and why, is new each game." },
    { name: "The Famous Beauty", role: "The summoner, or someone close to them", blurb: "A woman famous for her beauty, never short of admirers or rivals. Her name and nature are new each game." }
  ],
  creatorPrompt: seed,
  prologue,
  goal: "",
  relationships: [],
  motives: "",
  secrets: "",
  guildBoard: false,
  rankLabel: "",
  aiOnly: true,
  model: "gemini-3-flash-preview",
  narration: "third",
  generate,
  // Every picture of this story is drawn with Tang Dynasty Hanfu (the player, 2026-11-25: authentic period clothes, tested on Lin Yue)
  // Women only: on a man it drew a woman's chest-high skirt, earrings and hairpin (Elder Yan, 2026-11-26); men get plain words
  pictureLoras: [{ air: "urn:air:sdxl:lora:civitai:1754907@1986072", weight: 0.7, trigger: "hanfu, chinese clothes, wide sleeves",
    sex: "female", otherTrigger: "chinese clothes, male clothes" }],
  choiceHeading: "THE SUMMONERS",
  choices
};
process.stdout.write(JSON.stringify(content));
