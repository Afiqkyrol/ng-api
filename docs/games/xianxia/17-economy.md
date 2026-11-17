# Economy: Draft v0.1

Prices, income and where spirit stones go. Money and item sources are in `09-items-and-equipment.md`. All numbers are placeholders, to be checked with a progression simulation.

## The anchor: a cycle of cultivation

Everything is priced against **what a cultivation cycle is worth** at a layer (a cycle is what earlier drafts called a day of meditation, `26-pacing.md`):

**D(L) = 2 × 1.2^(L − 1) Low spirit stones**

| Layer | D(L) |
|---|---|
| 1 | 2 |
| 10 | 10 |
| 20 | 64 |
| 30 | 400 |
| 40 | 2,450 |
| 50 | 15,200 (1.5 High) |
| 60 | 94,000 (9.4 High) |

- It grows 20% per layer, like the cost of a layer (`06-progression.md`), so prices keep up with the player.
- **Absorbing spirit stones** while meditating (×2 speed) **uses D(L) Low stones per day**. A day of stones buys a day of cultivation.
- An item's tier uses the **middle layer of its realm**, Lv 10 × tier − 5: tier 1 uses D(5) = 4, tier 2 D(15) = 26, tier 3 D(25) = 160, tier 4 D(35) = 985, tier 5 D(45) = 6,100, tier 6 D(55) = 37,700.

## Prices

Shop prices. **Selling** to a shop gets 40%, or 50% for items you crafted; **auctions** go for 100–150% (rare items more).

| Item | Price |
|---|---|
| **Cultivation pill** | Its days of meditation × D(tier) × 1.5 (paying for speed) |
| **Breakthrough item** | 20 × D(tier) |
| **Healing, combat or purifying pill** | 2 × D(tier) |
| **Talisman** | 1 × D(tier); escape talisman 50 × D(tier) |
| **Formation flags (a set)** | 5 × D(tier) |
| **Weapon, focus, armour** | 30 × D(tier) |
| **Accessory** | 20 × D(tier) |
| **Flying sword, combat artifact** | 40 × D(tier) |
| **Manual volume** (shops: first volumes only) | 50 × D(tier) |
| **Materials** | 0.5–3 × D(tier) each |

**Grade multipliers:** Low ×0.5, Mid ×1, High ×2, Peak ×5.

Example: a tier 2 High-grade sword costs 30 × 26 × 2 = 1,560 Low stones (about 16 Mid).

## Services

| Service | Price |
|---|---|
| **Cave rent** (a city cave, ×1.5) | 0.5 × D(L) per day |
| **Spirit vein rent** (×2–3) | 2 × D(L) per day |
| **Soul-binding** (`09-items-and-equipment.md`) | 10 × D(tier) |
| **Raising a bound item one grade** (paid crafter) | Half its new grade's price, plus materials |
| **Teleport array** (`12-world-map.md`) | 25 × D(tier) of the higher region |
| **Hired guard** (`15-npcs.md`) | 1 × D(guard's layer) per day |
| **Healer** (halves an injury's time) | 3 × D(L) per injury tier |

Sect members get their sect's caves, healing and teleports free or for contribution (`11-sects-and-factions.md`).

## Income

| Source | Stones |
|---|---|
| **Fights** | Defeated cultivators drop 0.5 × D(their layer) each, beasts drop materials and cores instead; elites ×3, bosses ×10 |
| **Missions** | Paid in contribution; some (escort, commissions) also in stones: 5–20 × D(tier) |
| **Selling** | Loot, crafted goods (`10-crafting.md`), gathered materials |
| **Treasure and ruins** | Stone caches: 10–50 × D(tier) |
| **The sect stipend** | Every 7 days, by rank, in days of income at the disciple's level: Servant 0.1 × D(L), Outer 0.25×, Inner 0.3×, Core 0.5×, Elder 1.5× *(economy sim, 17 November 2026: `sim-reports/economy-v1.md`)* (was Inner 1×, Core 3×, Elder 8×: an Elder was paid 11× what meditation absorbs). A sect you found pays its own monthly table (`29-abodes-founding-and-lords.md`). Paid at the sect; up to 4 weeks bank while away, and a stretch in the sect's cave is paid in full (`11-sects-and-factions.md`) |
| **Meditation (a sink)** | Absorbs a share of D(L) a day by realm: 0.11, 0.13, 0.21, 0.58, 0.62, 1.05 *(economy sim, 17 November 2026: `sim-reports/economy-v1.md`)* (was 0.1 flat); without stones meditation goes at a quarter (`06-progression.md`). An outer disciple's stipend is about a third of it |

## The trade-off

- Stones are money and cultivation at once, so **every purchase is days of cultivation not taken**. A tier 2 High sword (1,560 stones) is about 60 days of absorbed stones at layer 15: 60 days of cultivation not gained.
- **Crafters** turn materials and time into stones (`10-crafting.md`); fighters turn risk into stones; sect members turn duty into contribution.
- **Sinks** keep prices meaningful: absorbing stones, binding and raising gear, rent, teleports, guards, healers.

## As built (milestone 6)

- Prices are computed, not stored: the table above with D(tier) = D(10 × tier − 5) and the grade multipliers (a cultivation pill's price uses its cycles instead of a grade multiplier). Selling pays 40% (crafting comes later); a few story items have their own price (the Iron Collar, 40) and the rest can't be sold.
- **Shops** sell what `24-item-catalog.md` lists, without running out (each visit's rolled stock, auctions and services come later). Shops sell first-volume manuals of Fist Arts, Sword, Fire and Water (Riverbend) and every engine branch (Cloudrest), at 50 × D(1).

## Economy sim v1 (17 November 2026)

`sim-reports/economy-v1.md`: stone coverage measured by realm through the game's own rules, then tuned toward the target curve (`29-abodes-founding-and-lords.md`) by constants only: meditation's absorption by realm, vein yields, the joined sect's stipend, and the sect halls' output and sale share. Solo coverage now runs 0.85 → 0.35 from realm 1 to 6. Still open: early-game buying power (a tier-1 weapon is about 90 explore days of realm-1 income) and realm-1 fight losses.

## Open questions

- A progression simulation to check that income keeps a normal player buying about one realm's gear set per realm.
- Price differences between regions (cheaper herbs where they grow), and merchant standing discounts.
- Whether auctions are simulated bids against NPCs or a fixed price range.
