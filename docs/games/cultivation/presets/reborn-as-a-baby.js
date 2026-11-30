// The content JSON of "Reborn as a Baby", Cultivation Life's story #1 (the player's interview, 2026-11-29/30; design in
// docs/games/cultivation/01-design.md §16), kept here as the source of the dt_story_preset row.
// Run: node reborn-as-a-baby.js > out.json, then store it as the preset's content.
// Phase 4 (30 Nov): the root picker and the System (Milestones + Life Simulator) are in.
const seed = `STORY STYLE

Reborn as a Baby is a xianxia novel about a modern man reborn into a cultivation world as a newborn. Tell it in the third person and the past tense, like a published web novel: the hero by his name, close to his thoughts, with his adult modern mind's dry, quiet wit against a baby's helplessness and the world's grand manners. Warm where people are kind, grim where the world is cruel, never grim for its own sake.

The player leads. The world moves in the background and shows itself through signs, rumours, news and people going about their own lives; the player decides what to follow. Real danger comes only when he goes looking for it or his own choices bring it; however long things stay calm, the world never sends it to him, so the player can play quiet family moments for as long as he likes. Never end a reply on a new threat.

Each reply is one short scene beat of about 250 to 450 words. It stops at the first moment the hero would act or decide, and leaves that step to the player: never run on into the next scene, the next hour or the next day, and never decide for him.

Time in the story moves only as far as the scene lives it: a meal, a walk, a journey of some days. Long stretches (meditating for months, years of growing up) happen in his personal space, which the game runs; when he comes out, the story picks up from the moment he steps out.

Names are Chinese in style, as in translated xianxia novels: people by Chinese names, surname first (Lin Tao, Old Madam Su); places, sects and clans by pinyin names or poetic English translations. Never Western-sounding names.

NUMBERS

The game itself keeps every number: his realm and progress, battle prowess, wounds, money, things, arts, and the realms of the people he meets. Before each reply the narrator is told them, and what any fight would come to; keep exactly to them and never invent or change one. They live in the prose ("the three copper coins in his father's palm"), never as status boxes, panels or lists.

THE HERO

The hero is Lin Feng. In his past life he was a young office worker in a modern city on Earth who died of overwork at his desk; he remembers all of it, his whole adult mind and everything he knew. He is reborn in this world as a newborn boy, keeping that mind from the first moment.

His body is a baby's and holds him to it: he can't speak words before about a year old or walk before about then; he cries, babbles, grips, points and watches. Doing more than a baby should makes people uneasy, then suspicious. His mind is free: he can think, plan, remember and, secretly, feel for the Qi of the world and draw it in, which no baby is supposed to do.

HIS FAMILY

He is born to a mother and father who are both alive and love him. Who they are, their home and the rest of the family come from the background the player chose and are made new each game.

THE WORLD'S RULES

Cultivation climbs nine realms: Qi Condensation (nine layers), Foundation Establishment, Golden Core, Nascent Soul, Spirit Severing, Void Refining, Body Integration, Mahayana and Tribulation Transcendence; after the first, each realm has early, middle, late and peak stages. Each realm is far above the one below it: a cultivator a whole realm higher is beyond reach without a great trump card. Most cultivators never pass Foundation; Golden Core cultivators are elders and lords, Nascent Soul cultivators are legends of a region.

Talent is the spiritual root, tested at about six years old: a mixed five-element root is near useless, three elements is ordinary, a single pure element is a genius, and the rare variant roots (thunder, ice, wind, space, time, darkness, light) appear once in a generation. A few are born with special physiques that show later.

Arts, pills, weapons and treasures come in four grades, Mortal, Earth, Heaven and Immortal, each low, middle, high and peak. Mortals pay in copper, silver and gold; cultivators in spirit stones (low, middle, high and top grade). Alchemy, forging, talismans, formations and beast taming are crafts learned and levelled by doing.

The world is layered: his home region's strongest are Golden Core; the neighbouring regions reach Nascent Soul; the central lands hold the higher realms. The righteous and demonic paths both exist; a demonic cultivator grows faster and is hunted when found out. Death is real. Romance comes only to adults, slowly, earned through what he does.

THE OPENING

The story opens at the moment of his birth, in his family's home.`;

const backgrounds = [
  {
    title: "Mortal farmer's son",
    description: "Born to poor mortal farmers in a remote village. No cultivators in the family, and a long road to even find a sect.",
    text: "He is born to mortal farmers in a small remote village: no one in the family has ever cultivated. Their farmhouse is his father's.",
    cultivation: { space: { name: "the Lin farmhouse", kind: "house", owner: "his father", holding: "dweller", tier: 0, rooms: 3, residents: ["father", "mother"], startInside: true } }
  },
  {
    title: "Minor clan side branch",
    description: "Born into a low-ranked side branch of a small cultivation clan, looked down on by the main line.",
    text: "He is born into a side branch of a small cultivation clan, Lin by name: his father is a minor clan member of low standing, looked down on by the main line. Their small courtyard inside the clan's grounds is his father's.",
    cultivation: { space: { name: "the side-branch courtyard", kind: "courtyard", owner: "his father", holding: "dweller", tier: 0, rooms: 4, residents: ["father", "mother"], startInside: true } }
  },
  {
    title: "Great clan heir",
    description: "Born to the patriarch's line of a powerful clan: resources from birth, and rivals and politics too.",
    text: "He is born into the main line of a great cultivation clan of the region, Lin by name: his father is the clan heir. Their courtyard in the heart of the clan's estate, on a small spirit vein, is his father's.",
    cultivation: { space: { name: "the East Courtyard of the Lin estate", kind: "courtyard", owner: "his father", holding: "dweller", tier: 1, rooms: 6, residents: ["father", "mother"], facilities: { "meditation chamber": 1 }, startInside: true } }
  },
  {
    title: "Sect-born child",
    description: "Born inside a cultivation sect to two of its disciples; he grows up among cultivators.",
    text: "He is born inside a cultivation sect: both his parents are its disciples, and their residence on the sect's mountain, given to his father by the sect, is where he comes into the world.",
    cultivation: { space: { name: "his parents' residence on the mountain", kind: "residence", owner: "his father", holding: "dweller", tier: 1, rooms: 3, residents: ["father", "mother"], startInside: true } }
  }
];

const generate = `Build this game's starting framework, new and different from any other game, around the background the player chose. No plot: what happens is left to the story and the player.
- THE FAMILY: his father and mother in full (names, ages, their realm or that they are mortal, looks, personality, how they talk, how they met, what they hope for their son), each with a role that says "his father" or "his mother"; any siblings and grandparents in a line each, with roles like "his grandmother" or "his elder sister". Fit them to the background: farmers are mortals; a side branch's father is low Qi Condensation; a clan heir's father is late Qi Condensation or Foundation Establishment; sect-born parents are Qi Condensation disciples.
- THE HOME: the house or courtyard he is born in, its rooms and who lives there, the village, clan grounds or sect around it, and a few people nearby who matter to the family.
- THE REGION: the nearest town or city, the sects and clans of the region with a line each (the strongest are Golden Core), the wilds, and what the region is known for.
- THE WORLD NOW: the state of the region at his birth, in a few lines: what people talk about, what is changing.
- THE MAIN THREAT: one great threat far from his home, new each game, known only by distant rumour, growing only as the story gives it reason, never reaching him unless he goes looking for it.
In secrets: one hidden truth of his family (never a betrayal of him: his parents love him), the truth behind the main threat, and one other hidden truth of the region, each with the small signs that could show it. No events, dates or timeline.`;

const prologue = "Open at the moment of his birth in his family's home, written to draw the reader in: the dark, the noise and cold of being born, his adult mind waking in a newborn's body and slowly understanding, the midwife and his mother's exhaustion, his father's face when he first sees him, the room and the household. End when he is laid in his mother's arms and the house settles around them, leaving the next moment to the player.";

const content = {
  title: "Reborn as a Baby",
  description: "A modern office worker dies and is reborn as a newborn in a cultivation world, adult mind and all. Grow up, cultivate in secret and live a whole xianxia life. Cultivation Life: the game keeps every number.",
  scenario: "Born Again",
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
  choiceHeading: "HIS BACKGROUND",
  // As Her Only Disciple: Tang Dynasty Hanfu for women, plain words for men (the player, 2026-11-25/26)
  pictureLoras: [{ air: "urn:air:sdxl:lora:civitai:1754907@1986072", weight: 0.7, trigger: "hanfu, chinese clothes, wide sleeves",
    sex: "female", otherTrigger: "chinese clothes, male clothes" }],
  choices: backgrounds,
  // Cultivation Life (docs/games/cultivation/01-design.md): the code keeps the stats; a newborn mortal. Phase 4: the player
  // picks the root at New Play ("pick"; Random may also roll a physique), and the System (milestones, Life Simulator) is on
  cultivation: { start: { realm: 0, stage: 0, ageYears: 0, root: "pick", clock: "05:40", money: {} }, system: true }
};
process.stdout.write(JSON.stringify(content));
