# Item Catalog (Tiers 1–2): Draft v0.1

The real items for the first playable: gear bases, accessories, consumables, breakthrough items for every realm, materials, origin items, shop stock, basic recipes and the named items from tier 1–2 bosses. The rules (tiers, grades, slots, bonuses) are in `09-items-and-equipment.md`, prices in `17-economy.md`, crafting in `10-crafting.md`. All numbers are placeholders.

## Naming

- **The grade is shown beside the name, not in it:** "Green Steel Sword (High)".
- **Tier sets the material word**, so a player can read the tier from the name:

| Tier | Metal | Wood | Cloth / hide | Stone / jade |
|---|---|---|---|---|
| 1 | Green Steel | Pine | Hemp, wolf hide | River jade |
| 2 | Cold Iron | Spirit Bamboo | Spirit silk, iron-boar hide | Mist jade |
| 3 | Sword Iron | Blood Lotus Wood | Shadow silk | Red jade |
| 4 | Deep Silver | Ancient Pine | Serpent scale | Lake pearl |
| 5 | Star Iron | Ghostwood | Battle-spirit cloth | Ghost crystal |
| 6 | Heaven Metal | Rift Wood | Cloud silk | Heavenly jade |

- Tiers 3–6 use the same bases with their material word; their named items come with their content packs.

## Weapons and foci

One base per kind. Its attack is the tier's reference value × the grade (`09-items-and-equipment.md`, What gear gives). The **bonus pool** is what its 1 bonus (2 at Peak) is rolled from.

| Base | Slot | Adds to | Used by (`01-paths-and-branches.md`) | Bonus pool |
|---|---|---|---|---|
| **Sword** | Weapon | Sword Qi / Physical | Sword | Sword damage, crit, Qi cost |
| **Saber** | Weapon | Physical | Saber | Saber damage, crit, Bleed resistance |
| **Spear** | Weapon | Physical | Spear | Spear damage, initiative, block |
| **Fist wraps** | Weapon | Physical | Fist Arts | Fist damage, dodge, initiative |
| **Staff** | Weapon | Impact | Staff | Staff damage, block, Max HP |
| **Bow** | Weapon | Physical | Archery | Archery damage, crit, initiative |
| **Throwing needles** | Weapon | Physical | Hidden Weapons | Hidden Weapons damage, crit, Poison resistance |
| **Dagger** (planned) | Weapon | Physical | Shadow | Shadow damage, crit, initiative |
| **Shield** | Weapon | Impact | Shield | Block, Max HP, a status resistance |
| **Jade orb** | Focus | Spell | Element branches (Fire, Water, Wood, Metal, Earth…) | Any one element's damage, Qi cost, Protective Qi |
| **Spirit fan** | Focus | Spell | Wind, Sound, Illusion | Wind / Sound / Illusion damage, dodge, Qi cost |
| **Soul bell** | Focus | Soul | Ghost, Illusion, Dark | Ghost / Dark damage, a mind resistance, Qi cost |
| **Blood ring-blade** | Weapon | Physical | Blood Refining | Blood Refining damage, Max HP, Bleed resistance |
| **Furnace, forge, brush, array disc** | Tool (not a slot) | Crafting score (`10-crafting.md`) | The crafting branches | — |

**Tier 1 and 2 names:** Green Steel Sword / Cold Iron Sword, Green Steel Saber / Cold Iron Saber, Pine Spear / Spirit Bamboo Spear, Wolf-Hide Wraps / Iron-Boar Wraps, Pine Staff / Spirit Bamboo Staff, Pine Bow / Spirit Bamboo Bow, Green Steel Needles / Cold Iron Needles, Green Steel Dagger / Cold Iron Dagger (planned), Pine Shield / Iron-Boar Shield, River Jade Orb / Mist Jade Orb, Hemp Fan / Spirit Silk Fan, Green Steel Bell / Cold Iron Bell, Green Steel Ring-Blade / Cold Iron Ring-Blade.

## Robes and armour

| Base | Defense | Adds to Impact | Bonus pool | Tier 1 / Tier 2 |
|---|---|---|---|---|
| **Robe** | Spell 100%, physical 60% | No | Protective Qi, Qi cost, a status resistance | Hemp Robe / Spirit Silk Robe |
| **Inner armour** | Physical 80%, spell 80% | Half | Dodge, Max HP, initiative | Wolf-Hide Vest / Iron-Boar Vest |
| **Battle armour** | Physical 100%, spell 60% | Yes | Block, Max HP, a status resistance | Green Steel Plate / Cold Iron Plate |

## Accessories

**Removed** with the engine switch (`30-engine-switch.md`, stage 3, 17 November 2026): gear is one weapon and one armour (`09-items-and-equipment.md` v0.2). The table is kept for the history; storage rings stay, as they aren't a slot.

Accessories had no base value, only bonuses: **2 bonuses** (Peak: 3) from their pool.

| Base | Bonus pool | Tier 1 / Tier 2 |
|---|---|---|
| **Ring** | Element or branch damage, crit, Qi cost | River Jade Ring / Mist Jade Ring |
| **Pendant** | Max HP, Protective Qi, a status resistance | River Jade Pendant / Mist Jade Pendant |
| **Bracelet** | Dodge, block, initiative | Green Steel Bracelet / Cold Iron Bracelet |
| **Hairpin** | A mind resistance, Divine Sense checks +5%, heart demon resistance | Pine Hairpin / Spirit Bamboo Hairpin |
| **Storage ring** (utility, not a slot) | Carry limit (below) | Plain Storage Ring / Mist Jade Storage Ring |

**Carry limit:** without a storage ring you carry 10 item stacks; a tier 1 storage ring 30, tier 2 60, then +40 per tier. Storage rings don't roll bonuses and are bought at 20 × D(tier).

## Consumables

### Cultivation pills and baths

Qi pills for Qi Refining, baths and elixirs for Body Refining (`06-progression.md`).

| Item | Root | Tier | Days of meditation (Low / Mid / High / Peak) | Impurities (Low → Peak) |
|---|---|---|---|---|
| **Qi Gathering Pill** | Qi | 1 | 3 / 5 / 8 / 12 | 4 / 3 / 2 / 1 |
| **Blood Essence Pill** | Body | 1 | 3 / 5 / 8 / 12 | 4 / 3 / 2 / 1 |
| **Foundation Nourishing Pill** (not the breakthrough pill) | Qi | 2 | 4 / 6 / 10 / 15 | 4 / 3 / 2 / 1 |
| **Iron Bone Paste** | Body | 2 | 4 / 6 / 10 / 15 | 4 / 3 / 2 / 1 |
| **Spirit Spring Bath** | Body | 2 | 6 / 9 / 14 / 20 (takes 1 day) | 2 / 1 / 1 / 0 |

### Breakthrough items, every realm

One per major breakthrough for each root. Tier 1–2 items are sold in shops; higher ones come from sect contribution, auctions, crafting or loot (`09-items-and-equipment.md`, Money). Price 20 × D(tier).

| Breakthrough | Qi Refining | Body Refining | Tier |
|---|---|---|---|
| Realm 1 → 2 | **Foundation Pill** | **Bone Forging Elixir** | 1 |
| Realm 2 → 3 | **Golden Core Pill** | **Marrow Washing Bath** | 2 |
| Realm 3 → 4 | **Soul Infant Fruit** | **Dharma Body Essence** | 3 |
| Realm 4 → 5 | **Soul Transformation Pill** | **Saint Blood Pearl** | 4 |
| Realm 5 → 6 | **Heaven Crossing Pill** | **Immortal Bone Lotus** | 5 |
| The final tribulation | No item: Heaven's Rift itself (`12-world-map.md`) | same | — |

Grade adds to the success chance (`06-progression.md`, Breakthroughs).

### Healing, purifying and combat pills

| Item | Tier | Effect (Low / Mid / High / Peak) |
|---|---|---|
| **Blood Recovery Pill** | 1, 2 | In a fight: heal 15 / 20 / 25 / 35% of max HP. Outside: an injury's time −10 / 15 / 20 / 30% |
| **Qi Restoring Pill** | 1, 2 | In a fight: restore 15 / 20 / 25 / 35% of max Qi |
| **Antidote Pill** | 1, 2 | Removes Poison and Bleed; 2 rounds of immunity to Poison |
| **Cleansing Pill** | 1, 2 | Purges 5 / 8 / 12 / 20 impurity points |
| **Iron Skin Pill** | 1, 2 | 3 rounds: physical damage taken −10 / 15 / 20 / 25% |
| **Berserk Pill** | 1, 2 | 3 rounds: damage dealt +15 / 20 / 25 / 35%, defense −15% |
| **Swift Wind Pill** | 2 | 3 rounds: +10 / 15 / 20 / 25% dodge |
| **Clear Mind Pill** | 2 | Removes one control status; 1 round of immunity to control |

### Talismans

One-use, 1 AP, at the talisman's own power (tier and grade, not your stats).

| Item | Tier | Effect |
|---|---|---|
| **Fireball Talisman** | 1, 2 | A Fire hit with Burn |
| **Lightning Talisman** | 2 | A Lightning hit; Shock on a Wet target |
| **Water Talisman** | 1, 2 | A Water hit with Wet |
| **Earth Shield Talisman** | 1, 2 | A shield on you or an ally |
| **Binding Talisman** | 2 | Entangled for 2 rounds |
| **Divine Wind Talisman** | 1, 2 | +50% flee chance on your next flee |
| **Escape Talisman** | 2 (rare) | One escape from a lost death fight (`07-death-and-reincarnation.md`); 50 × D(tier) |
| **Concealment Talisman** | 1, 2 | Outside fights: hide your cultivation for 30 days (events treat you as one realm lower; `20-setting-and-tone.md`, Treasure brings death) |

### Formation flags

| Item | Tier | Effect |
|---|---|---|
| **Concealment Flags** | 1, 2 | Set up while meditating in the wild: no fight encounters for 10 days |
| **Spirit Gathering Flags** | 1, 2 | Meditating in the wild ×1.2 for 30 days |
| **Minor Killing Array** | 2 | Set before a fight: every enemy takes 10% of max HP at the start of rounds 1–3 |

## Materials

Every material has a tier and a grade. Tier 1–2 materials and where they come from (`22-bestiary.md`, `23-tier1-content.md`):

| Material | Tier | Kind | From | Used for |
|---|---|---|---|---|
| **Spirit Grass** | 1 | Herb | Everywhere in tier 1 (Stonebrook cliffs, Mid+) | Qi Gathering Pill, Blood Recovery Pill |
| **Mist Herb** | 1 | Herb | Misty Pine Hills | Qi Restoring Pill, Clear Mind Pill (tier 2) |
| **River Reed Root** | 1 | Herb | Riverbend Town | Antidote Pill, Cleansing Pill |
| **Pine Resin** | 1 | Herb | Misty Pine Hills | Talisman ink, Spirit Gathering Flags |
| **Monkey Fruit** | 1 | Herb | Spirit monkeys | Blood Essence Pill; eaten: Cult 2 |
| **Iron Ore** | 1 | Ore | Old Iron Mine | Green Steel gear |
| **River Jade** | 1 | Ore | Riverbend docks, river beds | Orbs, rings, pendants |
| **Spirit Stone Chips** | 1 | Ore | Old Iron Mine | Crafting fuel; 10 chips sell as 1 Low stone |
| **Wolf Pelt, Boar Tusk, Snake Venom, Bat Guano, Crab Shell** | 1 | Beast part | Their beasts | Hide armour, wraps, Antidote, Berserk Pill, Iron Skin Pill |
| **1st Order Beast Core** | 1 | Core | Tier 1 beasts | Every tier 1 recipe's catalyst; Foundation Pill and Bone Forging Elixir |
| **Bone Dust** | 1 | Undead | Mine Corpses | Blood Refining and Ghost recipes |
| **Jade Spring Water** | 2 | Herb | Jade Spring Valley | Spirit Spring Bath, Golden Core Pill |
| **Garden Lotus** | 2 | Herb | Jade Spring gardens | Golden Core Pill, Foundation Nourishing Pill |
| **Cold Iron Ore** | 2 | Ore | Old Iron Mine (Deep Tunnels), Black Wind Forest | Cold Iron gear |
| **Mist Jade** | 2 | Ore | Jade Spring Valley | Tier 2 orbs and accessories |
| **Spider Silk, Shadow Silk** | 2 | Beast part | Shadow Spiders (Mother of Shadows: shadow silk) | Spirit Silk Robe, Binding Talisman |
| **Iron-Boar Hide, Crane Feather, Ape Bone** | 2 | Beast part | Their beasts | Iron-Boar gear, Spirit Silk Fan, Cold Iron Plate |
| **2nd Order Beast Core** | 2 | Core | Tier 2 beasts | Tier 2 catalyst; Golden Core Pill and Marrow Washing Bath |
| **Ghost Crystal (lesser)** | 2 | Undead | Wandering Ghosts | Soul bells, Ghost recipes |

## Origin items

The items in `08-origins-and-roots.md`, made concrete:

| Origin | Item | What it is |
|---|---|---|
| Village orphan | **Worn Talisman** | An Escape Talisman (tier 1, Low): one escape from a lost death fight. Nobody knows who left it with you |
| Hunter | **Hunting Bow** | Pine Bow (Mid), bonus: +3% crit |
| Merchant's child | **50 spirit stones** | 50 Low stones |
| Outer sect disciple | **Sect token**, **Qi Gathering Pill (Low)** | The token gives sect entry and services (`11-sects-and-factions.md`) |
| Fallen noble clan | **Clan manual** | Volume 1 of one branch (player's choice from the clan's three: Sword, Saber, Spear), starting it at Lv 1 |
| Demonic sect slave | **Iron Collar** | Sells for D(5) × 10 = 40 stones. Wearing it hides you from the Blood River Sect's hunters for a while (they think you're still theirs) |
| Wandering monk's apprentice | **Prayer Beads** | A Pine Hairpin–type accessory (Mid): +5% heart demon resistance, +3% Dao Heart checks |
| Scholar's child | **Old Cultivation Notes** | Codex entries; +10% Comprehension checks for the first realm |
| Fisher | **Fishing Spear** | Pine Spear (Low), bonus: +4% Water damage |

## Shop stock

What tier 1 locations sell (`23-tier1-content.md`). Grades are what the shop can have; each visit rolls which are in stock.

| Shop | Sells | Grades |
|---|---|---|
| **Stonebrook Village** | Blood Recovery Pill, Antidote Pill, food, Wolf-Hide Vest, Hemp Robe | Low |
| **Hunter Bai's Lodge** | Pine Bow, Pine Spear, Green Steel Needles, wolf and boar parts, Divine Wind Talisman | Low, Mid |
| **Riverbend Market** | All tier 1 gear bases, all tier 1 pills, Fireball / Water / Earth Shield Talismans, Plain Storage Ring, tier 1 materials | Low–High |
| **Myriad Treasure Guild branch** | Foundation Pill, Bone Forging Elixir, Concealment Flags, Spirit Gathering Flags, a monthly auction (tier 1–2, any grade, rare items) | Mid, High |
| **Stillwater Temple** | Blood Recovery Pill, Cleansing Pill, Prayer-bead hairpins (karma ≥ 10) | Mid |
| **The Old Iron Mine** | No shop. A Blood River quartermaster for members: Blood Essence Pill, Blood Recovery Pill, Green Steel Ring-Blade | Low, Mid |
| **Cloudrest City** (tier 2) | All tier 1–2 items except Escape Talismans; the auction house | Low–Peak |

## Basic recipes

Each crafting branch unlocks these when it reaches the tier (`10-crafting.md`, Recipes). Every recipe also needs spirit stones as fuel: 1 × D(tier).

### Alchemy

| Recipe | Tier | Materials |
|---|---|---|
| Qi Gathering Pill | 1 | Spirit Grass ×2, a 1st Order Beast Core |
| Blood Essence Pill | 1 | Monkey Fruit, Spirit Grass, a 1st Order Beast Core |
| Blood Recovery Pill | 1 | Spirit Grass ×2 |
| Qi Restoring Pill | 1 | Mist Herb ×2 |
| Antidote Pill | 1 | River Reed Root, Snake Venom |
| Foundation Nourishing Pill | 2 | Garden Lotus ×2, a 2nd Order Beast Core |
| Iron Bone Paste | 2 | Ape Bone, Spirit Grass ×2, a 2nd Order Beast Core |
| Cleansing Pill | 2 | River Reed Root ×2, Jade Spring Water |

Breakthrough pills (Foundation Pill, Golden Core Pill and so on) and combat pills are **found recipes** (manuals, sect libraries).

### Artifact Refining

| Recipe | Tier | Materials |
|---|---|---|
| Any Green Steel weapon or plate | 1 | Iron Ore ×3 |
| Any Pine weapon | 1 | Pine Resin, Iron Ore |
| Wolf-Hide Wraps / Vest | 1 | Wolf Pelt ×2 |
| Hemp Robe | 1 | Spirit Grass, Pine Resin (as dye and binding) |
| River Jade Orb, Ring or Pendant | 1 | River Jade ×2, a 1st Order Beast Core |
| Any Cold Iron weapon or plate | 2 | Cold Iron Ore ×3, a 2nd Order Beast Core |
| Iron-Boar gear | 2 | Iron-Boar Hide ×2 |
| Spirit Silk Robe | 2 | Spider Silk ×3 |
| Mist Jade Orb, Ring or Pendant | 2 | Mist Jade ×2, a 2nd Order Beast Core |

### Talisman

| Recipe | Tier | Materials |
|---|---|---|
| Fireball / Water / Earth Shield Talisman | 1 | Pine Resin (ink), Spirit Grass (paper) |
| Divine Wind Talisman | 1 | Pine Resin, a Crane Feather or Wolf Pelt |
| Lightning / Binding Talisman | 2 | Pine Resin, Spider Silk |
| Concealment Talisman | 2 | Pine Resin, Mist Herb, a 2nd Order Beast Core |

### Formation

| Recipe | Tier | Materials |
|---|---|---|
| Concealment Flags | 1 | Pine Resin ×2, Wolf Pelt |
| Spirit Gathering Flags | 1 | River Jade, Spirit Stone Chips ×10 |
| Minor Killing Array | 2 | Cold Iron Ore ×2, Mist Jade, a 2nd Order Beast Core |

## Named items

Unique items from bosses and events. A named item is a base with a **fixed** grade and fixed bonuses (not rolled), and sometimes one small special effect that uses existing rules.

| Item | From | Base | Bonuses | Special |
|---|---|---|---|---|
| **Iron Jaw's Saber** | Bandit Chief Hu (`22-bestiary.md`) | Green Steel Saber (High) | +5% Saber damage, +3% crit | None |
| **Overseer's Blood Seal** | Overseer Gao | River Jade Ring (High) | +6% Blood Refining damage, +5% Max HP | Blood-cost skills cost 10% less HP |
| **Shadow Mother's Silk Robe** | Mother of Shadows (crafted from her silk, a found recipe) | Spirit Silk Robe (High) | +5% dodge, +10% Poison resistance | None |
| **Elder Ape's Knuckle Bones** | Elder Ape of the Deep Tunnels | Iron-Boar Wraps (Peak) | +6% Fist damage, +5% Max HP, +5% Knockdown resistance | None |
| **The Fisherman's Hook** | The old fisherman (`23-tier1-content.md`), a late follow-up | Hairpin (Peak) | +5% Divine Sense checks, +8% heart demon resistance, +5% Fortune rolls | An old monster's gift; he'll know where you are |

- AI discovery (`21-ai-discovery.md`) can name a "unique treasure", but its stats always come from the engine: a base with an engine-rolled grade and bonuses, never a special effect.

## Placeholder names in the content pack

The content pack (`23-tier1-content.md`) used these; they now mean:

| In the pack | Item |
|---|---|
| "a Low pill" | Qi Gathering Pill or Blood Essence Pill (Low), by the player's main root |
| "a healing pill" | Blood Recovery Pill |
| "an antidote" | Antidote Pill |
| "a Low grade bow" | Pine Bow (Low) |
| "Spirit Grass" | Spirit Grass |
| "a manual page" | One page of a volume 1 manual: 3 pages make the volume (`11-sects-and-factions.md`) |

## Decided

- **Concealment fools the fight read too:** an enemy reading you (Divine Sense, `05-combat.md`) sees one realm lower, unless its Divine Sense share is higher than yours. Old monsters usually see through it.
- **Gear doesn't wear out.** Replacing it every realm (`09-items-and-equipment.md`) is the sink already.

## Open questions

- Reference values per tier, still from the simulation (`09-items-and-equipment.md`).
