# Items and Equipment: Draft v0.1

Gear, artifacts, consumables and money. Crafting is in `10-crafting.md`. All numbers are placeholders, to be tuned in the battle simulation.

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

| Slot | Items | Gives |
|---|---|---|
| **Weapon or focus** | Sword, saber, spear, fist wraps, bow…; or for casters a fan, staff or orb | Flat attack added to its attack value: a weapon to Physical, Impact or Sword Qi; a focus to Spell or Soul (`02-stats.md`). Craft attack uses your own creations instead |
| **Robe or armour** | Robes, inner armour, battle armour | Physical and spell defense; armour also adds to **Impact** attack (Iron Body, Shield, Bloodline fight with their bodies) |
| **Accessory ×2** | Rings, pendants, bracelets, hairpins | Bonuses only (below) |

- A **storage ring** is a utility item, not a combat slot: it sets how much you can carry.
- **Flying swords and combat artifacts** (bells, mirrors, banners) don't use a slot. The number active at once is limited by artifact control (1 + Divine Sense share × 4, `02-stats.md`). Each one is used through skills (Sword's Flying Swords) or as its own 1 AP action.

## What gear gives

- **Base value:** a weapon or focus adds attack, armour adds defense. Both are set by tier and grade:

| Grade | Share of the tier's reference value |
|---|---|
| Low | 60% |
| Mid | 80% |
| High | 100% |
| Peak | 125% |

  The **reference value** of a tier is set so that a High-grade weapon adds about **12% to the attack** of a typical cultivator at layer 5 of that realm, and High-grade armour about **12% to their defense**. Higher layers in the same realm get less out of the same gear, so it needs replacing every realm.
- **Bonuses:** each piece has **1 small bonus** (Peak: 2), rolled from the item's type:

| Bonus | Range |
|---|---|
| Element or branch damage (Fire, Sword…) | +3–6% |
| Dodge, block or crit | +2–4% |
| Max HP or Protective Qi | +3–6% |
| A status resistance (Burn, Paralyze…) | +5–10% |
| Qi cost | −3–6% |
| Initiative | +3–6% of Agility |

- **Target:** a full set of High-grade gear of your tier is worth about **25% more power**, roughly 2 layers. Realms stay the main source of strength.
- Bonuses add to branch and root bonuses and count toward the same caps (resistance 75%, `05-combat.md`).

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
- **Accessories (built):** two slots. Ring, pendant, bracelet and hairpin at every tier (River Jade, Mist Jade, Green Steel, Cold Iron, Pine and Spirit Bamboo at tiers 1–2, then Red Gold, Abyss Iron, Ancient Jade and Heaven-Fall), no base value, 2 bonuses from their pool (Peak 3), +15% per tier above 1. Made by Artifact Refining; sold beside the gear of their tier.
- **Soul-binding (built 14 November 2026):** `BIND` an item you carry or wear (1 day, 10 × D(tier) stones): it is never lost when knocked out or thrown out of a secret realm, and can't be sold. `UNBIND` takes a day. `REFINE_BOUND` raises a bound piece one grade (up to Peak) with its recipe's materials and fuel, at Artifact Refining Lv (tier − 1) × 10 + 1, keeping its tier and bonus; it takes 2 + tier days.
- **Carry limit and storage rings (built 14 November 2026):** each stack of graded goods (gear, pills, materials, fight items) takes a place in the pack; key items, scrolls and tokens take none. The pack holds **20 stacks** without a ring (the draft's 10 was too tight with this many materials); the best storage ring carried makes it 30 (Plain, tier 1), 60 (Mist Jade), 100, 140, 180 and 220 (Heaven-Fall, tier 6), at 20 × D(tier) in the markets. A new stack found with no room is left behind, and the scene says what; a stack you already carry always takes more. Unequipping needs room.
- **Auction houses (built):** Cloudrest City and Lake Town auction rare lots each 90-day season: 2 breakthrough items of up to the next tier (High, Peak), 2 recipe scrolls or secret realm tokens, and 2 pieces of Peak gear of the next tier. They are among the region's shops until the season turns.
- **Built since:** losing items when knocked out (a third of each unbound stack's chance), fight items in fights (3 a fight), flags. Nothing from this list is left.
- **Pills outside fights:** cultivation pills give their cycles at once (no calendar time; the Spirit Spring Bath takes a day), with impurities doubled one tier above your realm and a 30% Qi deviation (Heavy injury) two tiers above. **Tolerance:** the same pill on the same layer gives half as much each time, and a pill gives half as much per tier below your realm (a tier 1 pill at realm 3 gives a quarter; `26-pacing.md`, the progression simulation). **Impurities** slow both roots by 1% per point (at most −90%), and meditation purges 1 point per calendar day.

## Decided

- Gear doesn't wear out; carry limits per storage ring are in `24-item-catalog.md`.

## Open questions

- The reference values per tier, from the simulation (the 12% targets above).
- Item sets or named artifacts with unique effects, and how rare they are.
