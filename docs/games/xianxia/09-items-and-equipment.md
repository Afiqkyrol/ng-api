# Items and Equipment: Draft v0.1

Gear, artifacts, consumables and money. Crafting (recipes, materials, the crafting branches) gets its own doc. All numbers are placeholders, to be tuned in the battle simulation.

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

- **Blood-refining** binds a weapon, focus, armour, accessory or artifact to you: it takes 1 day and spirit stones (100 Low stones × tier).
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
| Crafting | Pills, talismans, artifacts and flags (crafting doc) |

## Open questions

- The reference values per tier, from the simulation (the 12% targets above).
- Item sets or named artifacts with unique effects, and how rare they are.
- Whether gear wears out or breaks.
- Carrying limits per storage ring.
- The crafting doc: recipes, materials, quality rolls, and how crafted gear compares to loot.
