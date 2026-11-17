# Origins and Roots: Draft v0.1

What a character is born with: spirit roots (Qi side), a body constitution (Body side) and an origin. New lives pick from 3 starting options (`07-death-and-reincarnation.md`), and NPCs are made with the same rules. All numbers are placeholders.

## Spirit roots (Qi side)

Each character has **0–5 element roots**. Fewer roots means a purer root and faster Qi cultivation.

| Roots | Grade | Qi cultivation speed | Chance at birth |
|---|---|---|---|
| 1 | **Heavenly root** | ×1.5 | 3% |
| 2 | **Earth root** | ×1.2 | 12% |
| 3 | **Human root** | ×1.0 | 30% |
| 4–5 | **Mixed root** ("trash root") | ×0.7 | 45% |
| 0 | **No spirit root** | Can't cultivate Qi | 10% |

- The speed applies to all cultivation put into Qi Refining: meditation, pills, stones and fights (`06-progression.md`).
- **Each root's element:** common (Metal, Wood, Water, Fire, Earth) 85%, rare (Lightning, Ice, Wind) 13%, heavenly (Light, Dark) 2%. A rare or heavenly element counts as one root, like any other.
- **No spirit root:** Qi Refining stays at 0 until a treasure awakens a root (Changing roots, below). These characters always get a better body constitution.

### Matching roots and element branches

| | With the matching root | Without it |
|---|---|---|
| Branch cap | Lv 60 | **Lv 30** |
| Damage | The root match bonus, ×1.2 on that element's skills (`05-combat.md`) | No bonus |

- This applies to the 10 element branches (`01-paths-and-branches.md`). Other branches (Sword, Ghost, Blood, the Body branches…) don't need a root.

## Body constitution (Body side)

The Body side has no elements. Instead, each character has a constitution.

| Constitution | Body cultivation speed | Perk | Chance at birth | Chance with no spirit root |
|---|---|---|---|---|
| **Ordinary** | ×1.0 | – | 75% | – |
| **Strong** | ×1.2 | – | 20% | 80% |
| **Rare** | ×1.5 | One small perk (below) | 5% | 20% |

**Rare constitutions** (examples). Each perk is small, so it never replaces a branch:

| Constitution | Perk |
|---|---|
| Vajra Bone | +5% physical defense |
| Nine Yang Body | Burn resistance +20%; Fire skills cost 10% less Qi |
| Myriad Poison Body | Poison resistance +20% |
| Heavenly Blood Body | Healing received +10% |
| Wind Spirit Body | +3% dodge |

A Rare constitution counts as a good start for past-life merit (`07-death-and-reincarnation.md`).

## Origins

An origin sets where the life starts:
- **+4 stat points**, on top of the base 5 in each stat (`02-stats.md`);
- which root starts at **Lv 1**; the other root starts at 0;
- a starting place and how factions see you;
- one starting item. A weapon (the Hunter's bow, the Fisher's spear) starts equipped: the basic attack strikes with the weapon in hand (`05-combat.md`), and bare hands are weaker.

| Origin | Stats (+4) | Starts at Lv 1 | Place, standing | Item |
|---|---|---|---|---|
| **Village orphan** | +2 Physique, +1 Agility, +1 Dao Heart | Body | A poor village; nobody knows you | Worn talisman (one escape, `07-death-and-reincarnation.md`) |
| **Hunter** | +2 Agility, +1 Physique, +1 Divine Sense | Body | A mountain village near beast lands | Hunting bow |
| **Merchant's child** | +1 Comprehension, +1 Essence, +1 Divine Sense | Qi | A market town; merchants are friendly | 50 spirit stones |
| **Outer sect disciple** | +2 Essence, +1 Comprehension | Qi | An outer court of a small sect; the sect is friendly, its rivals are not | Sect token, a Low-grade Qi pill |
| **Fallen noble clan** | 4 points of your choice | Qi | A ruined clan's estate; the clan that ruined yours is hostile | Clan manual (starts one branch, `11-sects-and-factions.md`) |
| **Demonic sect slave** | +2 Physique, +2 Dao Heart | Body | A demonic sect's mine; righteous sects distrust you, the demonic sect hunts you | Iron collar (sells for stones) |
| **Wandering monk's apprentice** | +2 Dao Heart, +1 Divine Sense, +1 Physique | Body | On the road; temples are friendly | Prayer beads (+5% heart demon resistance) |
| **Scholar's child** | +1 Comprehension, +1 Divine Sense, +1 Essence | Qi | A city; officials are friendly | Old cultivation notes (codex entries) |
| **Fisher** | +2 Physique, +1 Agility, +1 Essence | Body | A river town | Fishing spear |

- **Comprehension costs 2 of the 4 points**, as everywhere (`02-stats.md`). Dao Heart can only come from an origin or events, never from free points.
- An origin that starts Qi at Lv 1 needs a spirit root. With no spirit root, that option starts Body at Lv 1 instead.

## Changing roots

Roots and constitutions are set at birth. Only rare treasures change them, the same tier as inheritances (`06-progression.md`):

| Treasure | Effect |
|---|---|
| Root-cleansing pill | Removes one element root (purer, faster), or awakens a first root for someone without one |
| Heavenly material of an element | Adds that element's root (more elements, slower, but a new element branch opens to Lv 60) |
| Body-tempering bath of a rare beast | Ordinary → Strong constitution |
| A rare constitution's inheritance | Gives that Rare constitution |

## Affinity: what roots favour (user, 18 November 2026)

Spirit roots never limit an art (the old rule, an element art capped at Lv 30 without its root, is gone). As in the novels, a root **favours** what suits it:

- **In a fight:** an art one of your roots favours deals **+15%** damage (**+20%** from a rare or heavenly root: Lightning, Ice, Wind, Light, Dark). Lightning favours Thunder; Fire, Water and Ice their own arts; **Metal** Sword, Saber and Spear; **Earth** Iron Body; **Wind** and **Dark** Shadow; **Dark** Corpse. Metal, Wood and Earth stand in on today's arts until their own arts are made.
- **In life:** **Fire** +10 on the alchemy quality roll; **Metal** +10 on artifact refining's; **Wood** one more of each find when foraging on an expedition, and healing received +15%; **Earth** a spirit vein's yield +20%; **Water** injuries last 75% as long.
- **NPCs and nameless cultivators** have roots by the same odds as a player at birth, rolled from their name and art (the same person always has the same roots), and half the time one of them favours their art. Beasts have none. The fight affinity applies to them as to the player; the life bonuses are the player's.
- **Injuries** last 7 / 30 / 90 days (Light / Heavy / Crippling; were 3 / 10 / 30), so mending, and the Water root, matter.

`world/life/SpiritRoots`. Not simulated (the user's call): the arts were tuned without roots, so the affinity is an advantage on top for a character whose roots suit its arts.

## Sects and NPCs

- NPCs are made with the same rules, so most cultivators have Human or Mixed roots.
- **Sects take in disciples by root quality.** A big sect takes Earth roots and better, a middling one Human roots, a small sect anyone. A Mixed-root player gets turned away by the big sects and has to find another way: a small sect, a wandering master, an inheritance, the demonic path or Body cultivation.
- An NPC's element branches follow their roots.

## Open questions

- Fortune at birth (hidden) and how origins affect it.
- More origins, and whether some only appear with past-life merit.
- Whether element roots have a purity grade on top of their number.
