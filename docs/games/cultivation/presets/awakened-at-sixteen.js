// The content JSON of "Awakened at Sixteen", Cultivation Life's story #2 (the player, 2026-12-01): as Reborn as a Baby, but
// a sixteen-year-old orphan living alone in a hut wakes to his past life on Earth. Four huts to start in, the root picked at
// New Play, the System on: it wakes with his memories and shows him his status, root included (the player, 1 Dec). Kept here as the source of the
// dt_story_preset row. Run: node awakened-at-sixteen.js > out.json, then store it as the preset's content.
const seed = `STORY STYLE

Awakened at Sixteen is a xianxia novel about a modern man whose past life on Earth wakes inside a sixteen-year-old orphan of a cultivation world. Tell it in the third person and the past tense, like a published web novel: the hero by his name, close to his thoughts, with his modern mind's dry, quiet wit against a poor orphan's hard life and the world's grand manners. Warm where people are kind, grim where the world is cruel, never grim for its own sake.

The player leads. The world moves in the background and shows itself through signs, rumours, news and people going about their own lives; the player decides what to follow. Real danger comes only when he goes looking for it or his own choices bring it; however long things stay calm, the world never sends it to him, so the player can play quiet days for as long as he likes. Never end a reply on a new threat.

Each reply is one short scene beat of about 250 to 450 words. It stops at the first moment the hero would act or decide, and leaves that step to the player: never run on into the next scene, the next hour or the next day, and never decide for him.

Time in the story moves only as far as the scene lives it: a meal, a walk, a journey of some days. Long stretches (meditating for months, years of training) happen in his personal space, which the game runs; when he comes out, the story picks up from the moment he steps out.

Names are Chinese in style, as in translated xianxia novels: people by Chinese names, surname first (Lin Tao, Old Madam Su); places, sects and clans by pinyin names or poetic English translations. Never Western-sounding names.

NUMBERS

The game itself keeps every number: his realm and progress, battle prowess, wounds, money, things, arts, and the realms of the people he meets. Before each reply the narrator is told them, and what any fight would come to; keep exactly to them and never invent or change one. They live in the prose ("the eleven copper coins in a cracked bowl"), never as status boxes, panels or lists.

THE HERO

The hero is Lin Feng, a sixteen-year-old orphan of this world. In a past life he was a young office worker in a modern city on Earth who died of overwork at his desk. Those memories lay asleep in him until now: they wake when he comes out of a fever, and from then on he is one person with two lives, his sixteen years here (every face, every hunger, every slight, as his own) and his whole adult mind from Earth.

He is a mortal: no one ever taught him to cultivate, and no one ever tested his spiritual root; the people around him think him talentless. He is thin from years of too little food, stronger than he looks from hard work, and poor: what he owns fits in his hut.

THE SYSTEM

With his memories, a System wakes in him: a cold voice and a translucent panel only he can see and hear. It shows his status (name, age, cultivation base, spiritual root) and, at milestones of his cultivation, offers him rewards; it never explains itself. The game keeps everything it shows: say only what the game's numbers give, in the panel's terse style.

HIS PAST

His parents died when he was small. Who they were, how they died and how he has lived alone since are made new each game, as are the few people around him: some kind, some not.

THE WORLD'S RULES

Cultivation climbs nine realms: Qi Condensation (nine layers), Foundation Establishment, Golden Core, Nascent Soul, Spirit Severing, Void Refining, Body Integration, Mahayana and Tribulation Transcendence; after the first, each realm has early, middle, late and peak stages. Each realm is far above the one below it: a cultivator a whole realm higher is beyond reach without a great trump card. Most cultivators never pass Foundation; Golden Core cultivators are elders and lords, Nascent Soul cultivators are legends of a region.

Talent is the spiritual root, shown by a test: a mixed five-element root is near useless, three elements is ordinary, a single pure element is a genius, and the rare variant roots (thunder, ice, wind, space, time, darkness, light) appear once in a generation. Most children are tested at about six; an orphan no one cared for may never have been. A few are born with special physiques that show later. Sects take disciples by trials, usually from the young; at sixteen he is late, and must show something to be taken.

Arts, pills, weapons and treasures come in four grades, Mortal, Earth, Heaven and Immortal, each low, middle, high and peak. Mortals pay in copper, silver and gold; cultivators in spirit stones (low, middle, high and top grade). Alchemy, forging, talismans, formations and beast taming are crafts learned and levelled by doing.

The world is layered: his home region's strongest are Golden Core; the neighbouring regions reach Nascent Soul; the central lands hold the higher realms. The righteous and demonic paths both exist; a demonic cultivator grows faster and is hunted when found out. Death is real. Romance comes slowly, earned through what he does.

THE OPENING

The story opens at dawn as he wakes from three days of fever, alone in his hut, his past life awake in him.`;

const huts = [
  {
    title: "Village edge hut",
    description: "A leaky hut at the edge of a mortal village, left to him by his parents. Odd jobs, a few neighbours, and no cultivator for miles.",
    text: "He lives alone in the hut his parents left him at the edge of a small mortal village, earning his rice with odd jobs. The hut is his own.",
    cultivation: { space: { name: "his hut at the village edge", kind: "hut", owner: null, holding: "owner", tier: 0, rooms: 1, residents: [], startInside: true },
      money: { copper: 30 } }
  },
  {
    title: "Sect servant's hut",
    description: "A menial servant of a cultivation sect, living alone in a hut on its outer mountain: cultivators all around, none who look at him.",
    text: "He is a menial servant of a cultivation sect, sweeping, hauling water and splitting firewood on its outer mountain, as his late father did before him. He lives alone in a servant's hut the sect lends him.",
    cultivation: { space: { name: "his servant's hut on the outer mountain", kind: "hut", owner: "the sect's outer steward", holding: "dweller", tier: 0, rooms: 1, residents: [], startInside: true },
      money: { copper: 50 } }
  },
  {
    title: "Town slum shack",
    description: "A shack in the slums of a busy town: thieves and beggars next door, and every opportunity a town can hold.",
    text: "He lives alone in a shack of boards and sacking in the slums of a busy town, scraping by on errands and day labour. The shack is his own, for what it is worth.",
    cultivation: { space: { name: "his shack in the slums", kind: "shack", owner: null, holding: "owner", tier: 0, rooms: 1, residents: [], startInside: true },
      money: { copper: 10 } }
  },
  {
    title: "Hunter's hut in the wilds",
    description: "His late father's hunting hut alone in the wild hills, a day from the nearest village: beasts, herbs and silence.",
    text: "He lives alone in his late father's hunting hut in the wild hills, a day's walk from the nearest village, living by trap, bow and the herbs he sells. The hut is his own.",
    cultivation: { space: { name: "his father's hunting hut", kind: "hut", owner: null, holding: "owner", tier: 0, rooms: 1, residents: [], startInside: true },
      money: { copper: 40 }, items: [{ name: "Old hunting bow", kind: "gear:weapon", grade: "Mortal-low", count: 1 }] }
  }
];

const generate = `Build this game's starting framework, new and different from any other game, around the hut the player chose. No plot: what happens is left to the story and the player.
- HIS PAST: his father and mother (names, what they were, how they met), when and how they died while he was small, and how he has lived alone since: who fed him, what he did to survive, what he owns now. Any living relative in a line each, distant or uncaring, each with a role like "his uncle". He has no one in the hut with him.
- THE PEOPLE NEAR HIM: three to five people around his hut who matter to his days, in full (name, age, their realm or that they are mortal, looks, personality, how they talk, what they think of him): at least one kind to him, at least one who cheats, bullies or looks down on him, and one of some standing.
- THE HOME: his hut, what is in it, and the village, sect mountain, slum or wilds around it.
- THE REGION: the nearest town or city, the sects and clans of the region with a line each (the strongest are Golden Core), when and how a sect next takes disciples, the wilds, and what the region is known for.
- THE WORLD NOW: the state of the region, in a few lines: what people talk about, what is changing.
- THE MAIN THREAT: one great threat far from his home, new each game, known only by distant rumour, growing only as the story gives it reason, never reaching him unless he goes looking for it.
In secrets: one hidden truth about his parents' lives or deaths (the signs that could show it), the truth behind the main threat, and one other hidden truth of the region, each with the small signs that could show it. No events, dates or timeline.`;

const prologue = "Open at dawn as he wakes from three days of fever, alone in his hut, written to draw the reader in: the weak light and cold, the thirst, then his past life on Earth flooding back (the office, the city, dying at his desk) and fusing with his sixteen years here until both are his own; him taking stock of the hut, his body, his hunger and what he owns. Then the System wakes: a cold voice, and a translucent panel showing his status exactly as the game gives it (name, age, cultivation base, spiritual root). End on his reaction to what it shows, as the first sound of the day outside reaches him, leaving the next moment to the player.";

const content = {
  title: "Awakened at Sixteen",
  description: "A sixteen-year-old orphan living alone in a hut wakes from a fever with his past life on Earth awake in him. Untested, poor and late to start: find your root, find a way in, and live a whole xianxia life. Cultivation Life: the game keeps every number.",
  scenario: "The Awakening",
  characters: [],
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
  hero: { name: "Lin Feng", sex: "male" },
  choiceHeading: "HIS HOME",
  pictureLoras: [{ air: "urn:air:sdxl:lora:civitai:1754907@1986072", weight: 0.7, trigger: "hanfu, chinese clothes, wide sleeves",
    sex: "female", otherTrigger: "chinese clothes, male clothes" }],
  choices: huts,
  // Cultivation Life: a sixteen-year-old mortal; the root picked at New Play, shown to him by the System at once (1 Dec)
  cultivation: { start: { realm: 0, stage: 0, ageYears: 16, root: "pick", clock: "05:50", money: {} }, system: true }
};
process.stdout.write(JSON.stringify(content));
