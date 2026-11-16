# Items and Equipment: Draft v0.2

Gear, artifacts, consumables and money. Crafting is in `10-crafting.md`. All numbers are placeholders, to be tuned in the battle simulation.

v0.2: gear for the v0.5 stats (`02-stats.md`): **one weapon slot and one armour slot**, nothing else for now. A weapon or focus adds about as much attack as a mid-realm cultivator's attributes; an armour piece adds about half their armour, split between physical and spell by its type. "As built" below still describes v0.1 until the code is reworked.

## Tiers and grades

Every item has a **tier** and a **grade**.

| Tier | Realm | Grades |
|---|---|---|
| 1 | Qi Condensation / Skin Tempering | Low, Mid, High, Peak |
| 2 | Foundation Establishment / Bone Forging | same |
| 3 | Core Formation / Marrow Washing | same |
| 4 | Nascent Soul / Dharma Body | same |
| 5 | Soul Transformation / Saint Body | same |
| 6 | Ascension / Immortal Body | same |

- **Gear and artifacts:** you can't wield an item above your **highest realm**.
- **Pills:** a pill one tier above your realm adds double impurities (`06-progression.md`); two tiers above also risks **Qi deviation** (a Heavy injury, 30% chance).

## Equipment slots

Two slots, for now:

| Slot | Items | Gives |
|---|---|---|
| **Weapon** | A weapon (sword, saber, spear, fist wraps, bow…) or a **focus**, a caster's weapon (fan, staff, orb) | A weapon adds to **physical attack**, a focus to **spell attack**: the same value at the same tier and grade |
| **Armour** | Heavy armour, light armour or a robe | **Physical and spell armour**, split by its type (below) |

- A hybrid holds one weapon or one focus, not both: its other attack goes without.
- A **storage ring** is a utility item, not a combat slot: it sets how much you can carry.
- Accessories (rings, pendants, bracelets, hairpins) and flying swords or combat artifacts are left out for now. **The 24 accessories were removed from the game** with the engine switch (`30-engine-switch.md`, stage 3).

## What gear gives

### Armour types

| Type | Physical armour | Spell armour | For |
|---|---|---|---|
| **Heavy armour** | 75% | 25% | Front-liners facing weapons |
| **Light armour** | 50% | 50% | All-rounders |
| **Robe** | 25% | 75% | Facing mages |

### Values per tier (Mid grade)

Each value is set by a typical cultivator at the **middle of its realm** (layer 5, 15, 25 …): a weapon or focus adds about as much attack as their attributes give, an armour piece about half their armour. Each tier is about ×4 the one before, the way characters grow.

| Tier | Layers | Weapon / focus | Armour total | Heavy (phys / spell) | Light (phys / spell) | Robe (phys / spell) |
|---|---|---|---|---|---|---|
| 1 | 1–10 | 8 | 40 | 30 / 10 | 20 / 20 | 10 / 30 |
| 2 | 11–20 | 40 | 200 | 150 / 50 | 100 / 100 | 50 / 150 |
| 3 | 21–30 | 160 | 840 | 630 / 210 | 420 / 420 | 210 / 630 |
| 4 | 31–40 | 660 | 3,400 | 2,550 / 850 | 1,700 / 1,700 | 850 / 2,550 |
| 5 | 41–50 | 2,700 | 14,000 | 10,500 / 3,500 | 7,000 / 7,000 | 3,500 / 10,500 |
| 6 | 51–60 | 11,000 | 57,000 | 42,750 / 14,250 | 28,500 / 28,500 | 14,250 / 42,750 |

### Grades

| Grade | Share of the Mid value |
|---|---|
| Low | 75% |
| Mid | 100% |
| High | 125% |
| Peak | 150% |

A Peak tier 1 weapon (12) is still below a Low tier 2 one (30): a new realm's gear always beats a better grade of the old.

### What it does to a fight (simulated)

Equal builds with Mid gear of their tier, no crits, 4 AP of skills a turn:

| Point in the realm | Turns, hitting the weaker armour | Turns, hitting the stronger | Without gear |
|---|---|---|---|
| Start (Lv 1, 11, 21 …) | 3 | 5 | 7 |
| Middle (Lv 5, 15, 25 …) | 4 | 6 | 7 |
| End (Lv 10, 20, 30 …) | 5 | 7 | 7 |

- Gear brings fights to **3–5 turns**, the same in every realm.
- Gear **falls behind** as you climb a realm: a weapon is about 60% of your attack at its start and 35% by its end, so next-realm gear is what you look for when you break through.
- A weapon at ×1.5 of these values made the start of a realm 2–3 turns: too fast.

### Piercing per weapon type

**Piercing only matters when it's high.** Every point of damage ends up in the same pool (armour, then HP), and armour is always stripped before HP runs out: even the stronger armour is about a third of HP. So piercing changes a fight only when the target would die with its armour still up. In the simulation, **piercing up to 50% changed nothing**; at 75% and 100% it does. A piercing weapon is therefore an **anti-armour** weapon: a little weaker in attack, better against the target's strong armour, worse against its weak one.

| Weapon | Piercing | Attack | Role |
|---|---|---|---|
| Sword, saber, fist wraps, staff, bow, shield, blood ring-blade | 0% | ×1 | Full damage; best against weak armour |
| **Spear** | **75%** | **×0.9** | Anti-armour: good against both, best against heavy armour |
| **Throwing needles** | **100%** | **×0.7** | Ignores armour entirely: the same damage against any target |
| **Dagger** (planned, for Shadow) | **100%** | **×0.7** | The same as needles in numbers; Shadow's skills give it the assassin's crits and backstabs |
| Foci (orb, fan, bell) | 0% | ×1 | Spells pierce only through skills (Metal's arts) |

Simulated turns to kill an equal build at mid-realm (Lv 15; the same at every realm):

| Weapon | Hitting the weaker armour | Hitting the stronger armour |
|---|---|---|
| No piercing | 3.4 | 5.1 |
| Spear | 3.8 | 4.3 |
| Throwing needles | 4.1 | 4.1 |

- Against an enemy wearing the armour you're weak against, a spear or needles saves about a turn. Against one whose armour you already hit on its weak side, a plain weapon is better.
- **Skills can carry piercing too** (Metal's piercing arts, a spear's thrusts); the same rule holds: below about 50% it does little.
- The weapons at 0% are alike in numbers; their identity comes from their branch's skills, and later from bonuses.

### Bonuses

Gear bonuses (crit, dodge, a branch's damage, a resistance) wait for the rework of the accessories and combat: the v0.1 list used Protective Qi, Qi costs and stat shares that v0.5 removed.

**As built (engine switch, stage 3):** one bonus by the piece's type (two at Peak), +3/4/5/6% by grade: an art's weapon gives that art's damage, crit or initiative; a ring-blade crit, damage or initiative; an orb damage, spell armour or max HP; a fan dodge, initiative or damage; a bell Stun or Paralyze resistance or max HP; a robe spell armour, max HP or Burn resistance; a vest dodge, max HP or physical armour; a plate physical armour, max HP or Knockdown resistance; a shield physical armour, max HP or Stun resistance. Qi cost and block are gone. Every weapon and armour carries its type (`weapon`: SWORD, SABER, SPEAR, FIST, STAFF, BLADE, DAGGER for needles, BOW, SHIELD, FOCUS; `armour`: ROBE, LIGHT for vests, HEAVY for plates).

## Soul-binding

- **Blood-refining** binds a weapon, focus, armour, accessory or artifact to you: it takes 1 day and spirit stones (10 × a day of cultivation at the tier, `17-economy.md`).
- A bound item **can't be lost on defeat or stolen** (`06-progression.md`, What defeat takes).
- A bound item can be **raised one grade at a time**, up to Peak, by an Artifact Refining crafter (you or someone you pay) with materials of its tier. Its tier stays fixed, so you still replace it each realm.
- Unbinding destroys nothing but takes 1 day; you can then sell or give the item away.
- Bound items don't carry over to the next life (`07-death-and-reincarnation.md`).

## Consumables

| Kind | Use | Examples |
|---|---|---|
| **Cultivation pills** | Days of meditation at once, with impurities and tolerance (`06-progression.md`) | Qi Gathering Pill, Blood Essence Pill |
| **Breakthrough items** | Needed for a major breakthrough; their grade adds to the chance (`06-progression.md`) | Foundation Pill, Core Pill, Bone Forging Elixir, Marrow Washing Bath |
| **Purifying pills** | Remove impurities | Cleansing Pill |
| **Healing pills** | In a fight: heal HP or restore Qi. Outside: shorten injuries | Blood Recovery Pill, Qi Restoring Pill |
| **Combat pills** | A buff for a few rounds | Berserk Pill (+damage, −defense), Iron Skin Pill |
| **Talismans** | A one-use skill for 1 AP, at the talisman's own power | Fireball Talisman, Shield Talisman, escape talisman (`07-death-and-reincarnation.md`) |
| **Formation flags** | Set up before a fight; give your side a field effect | Concealment flags, a minor killing array |

- **Use item** costs 1 AP (`05-combat.md`), and you can use **3 items per fight**. A rich player can't win just by spending.
- Talisman and pill power is set by tier and grade, not by your stats, so they matter most at low layers and as emergencies.

## Money

| Stone | Worth |
|---|---|
| Low spirit stone | 1 |
| Mid spirit stone | 100 Low |
| High spirit stone | 10,000 Low |

- Spirit stones are both **money** and **cultivation**: absorbing them doubles meditation speed while they last (`06-progression.md`). Spending on gear means cultivating slower.
- **Where things come from:**

| Source | What |
|---|---|
| Town and sect shops | Tier 1–2 gear and consumables, Low to High grade |
| Auctions (in cities, on a schedule) | Rare items of any tier, sold for stones |
| Sect contribution | Higher-tier items, manuals and breakthrough items, bought with contribution points earned by sect missions |
| Loot | Most tier 3+ gear: enemies drop items of their own tier |
| Crafting | Pills, talismans, artifacts and flags (`10-crafting.md`) |

Prices are in `17-economy.md`.

## As built (milestone 6)

- `items.json` holds the tier 1–2 items of `24-item-catalog.md` (and every breakthrough item); `shops.json` the shops. Items are carried as `id@GRADE`.
- **Gear:** weapon and focus add flat attack to their attack types; armour adds physical and spell defense (and Impact for vests and plate). The **reference value** is 12% of the best attack (or the defense) of a typical cultivator at the tier's middle layer, the average of a Qi and a Body Refiner with an even focus; grades take 60 / 80 / 100 / 125% of it. Gear above your highest realm can't be worn. A fight keeps the gear it started with.
- **Gear bonuses (built 14 November 2026):** fixed, not rolled, so the same item always stacks and trades the same: a piece gets one bonus by its type, +3/4/5/6% by grade (sword, saber, spear, wraps, staff, bow, needles: that art's damage; shield and vest: block; blade: crit; orb: Qi cost; fan: dodge; bell: Stun resistance; robe and plate: max HP), and Peak a second (weapons +2% crit, foci +2% dodge, armour +6% Bleed resistance). They work as passives in fights and on the character's resistances. Rolled bonuses (and a crafter's choice of 3) wait for items carried one by one.
- **Bonus pools and rolled bonuses (built 14 November 2026):** every piece has a pool of 3 bonuses by its type (an art weapon: that art's damage, crit, initiative; a ring: damage, crit, Qi cost; a pendant: max HP, Burn and Paralyze resistance; a bracelet: dodge, block, initiative; a hairpin: Stun, Seal and Slow resistance; and so on). A rolled bonus is carried in the item's key after its grade (`cold_iron_sword@HIGH~crit`), so pieces with the same roll still stack. Shop stock has the first of its pool; **loot** rolls one (an elite fight has a 25% chance of a piece of gear of its region's tier: Low 50%, Mid 35%, High 13%, Peak 2%); a **crafter picks** one of the 3 when making it.
- **Accessories (built, then removed with the engine switch, 17 November 2026):** two slots. Ring, pendant, bracelet and hairpin at every tier (River Jade, Mist Jade, Green Steel, Cold Iron, Pine and Spirit Bamboo at tiers 1–2, then Red Gold, Abyss Iron, Ancient Jade and Heaven-Fall), no base value, 2 bonuses from their pool (Peak 3), +15% per tier above 1. Made by Artifact Refining; sold beside the gear of their tier.
- **Soul-binding (built 14 November 2026):** `BIND` an item you carry or wear (1 day, 10 × D(tier) stones): it is never lost when knocked out or thrown out of a secret realm, and can't be sold. `UNBIND` takes a day. `REFINE_BOUND` raises a bound piece one grade (up to Peak) with its recipe's materials and fuel, at Artifact Refining Lv (tier − 1) × 10 + 1, keeping its tier and bonus; it takes 2 + tier days.
- **Carry limit and storage rings (built 14 November 2026):** each stack of graded goods (gear, pills, materials, fight items) takes a place in the pack; key items, scrolls and tokens take none. The pack holds **20 stacks** without a ring (the draft's 10 was too tight with this many materials); the best storage ring carried makes it 30 (Plain, tier 1), 60 (Mist Jade), 100, 140, 180 and 220 (Heaven-Fall, tier 6), at 20 × D(tier) in the markets. A new stack found with no room is left behind, and the scene says what; a stack you already carry always takes more. Unequipping needs room.
- **Auction houses (built):** Cloudrest City and Lake Town auction rare lots each 90-day season: 2 breakthrough items of up to the next tier (High, Peak), 2 recipe scrolls or secret realm tokens, and 2 pieces of Peak gear of the next tier. They are among the region's shops until the season turns.
- **Built since:** losing items when knocked out (a third of each unbound stack's chance), fight items in fights (3 a fight), flags. Nothing from this list is left.
- **Pills outside fights:** cultivation pills give their cycles at once (no calendar time; the Spirit Spring Bath takes a day), with impurities doubled one tier above your realm and a 30% Qi deviation (Heavy injury) two tiers above. **Tolerance:** the same pill on the same layer gives half as much each time, and a pill gives half as much per tier below your realm (a tier 1 pill at realm 3 gives a quarter; `26-pacing.md`, the progression simulation). **Impurities** slow both roots by 1% per point (at most −90%), and meditation purges 1 point per calendar day.

## Decided

- Gear doesn't wear out; carry limits per storage ring are in `24-item-catalog.md`.

## Open questions

- **Bonuses on gear**, and whether accessories, flying swords and combat artifacts come back as slots.
- **Consumables under v0.5:** healing pills restore HP only (there is no Qi), and talismans add the user's Essence or Strength (`02-stats.md`, Crafted items); the table above still reads as v0.1.
- Item sets or named artifacts with unique effects, and how rare they are.
