# Agent Task Log

This log is a chronological record of all tasks and modifications performed by the AI agent.

---

## 2026-11-17 23:00:00

**Task:** Expeditions: exploring as a trip out and back, with a focus, push-your-luck depth and wayside choices (user: exploring is too boring). Also a fight id, so a repeated opening is not taken for a fight already watched.

**Changes:**
*   world/explore/Expeditions: focus (Hunt, Forage, Delve, Seek people) tilts the encounter weights; depth raises fight odds, leans enemy levels to the top of the region range (deep wilds +1 from day 14), brings the region elites from day 8, improves finds; the way home is half the way out; a lost fight costs half the haul. Encounters.roll with a tilt and open with a given range.
*   Service: EXPEDITION_START / PRESS / RETURN; the explore loop in expedition mode; only the wilds actions while out; a fight on the way home goes on home; ExpeditionView on the character; FightView.id.
*   events/wayside.json: ten one-choice wayside events, only while out (life flag on.expedition).
*   Tuning (ExpeditionSweepTest): Hunt x1.5 fights (was x2), +3% fights a day (was 6%), range step 4 (was 3), elites from day 8 (was 6) at +3% a day (was 4%), deep wilds day 14 (was 12). A mid-range Hunt reaches day 4/8/12/16 without a loss 63/36/16/6%.
*   Docs: 31-expeditions.md. Tests: ExpeditionsTest, ExpeditionSweepTest, an API expedition test.

---

## 2026-11-18 01:00:00

**Task:** Blood Arts (Body), the ten-arts run: designed fresh on v0.5, built into the battle simulation, tuned for duels band by band against the baseline arts.

**Changes:**
*   Mechanic: the Blood Price. Blood skills cost a share of max HP (1-8%) beside AP and hit above the budget for it; Bloodlust (Lv 10) adds damage for HP missing, Blood Debt (Lv 20) for HP paid. Healing comes from drinking Bleeds (Sanguine Harvest), not from damage dealt. New status Drained (healing received halved). Coagulate delays damage: −60% now, part of it back as a Clot over 2 turns (half against spells).
*   Engine (`battle5`): Blood and Drained fields on Fighter; Drained in `Fight.heal`; Bleed with a strength multiplier; Blood Demon Form's healing Bleed ticks and Thick Blood in the tick loop. New `BloodKit` (with a `resource` valuation for Demon Form and Blood Rush); "blood" in Sim5, and `--only <art>` to run one art's duels.
*   Tuning (Blood only): prices from 3-15% down to 1-8%; Bloodlust per 4% missing up to +20% (Frenzy per 3% to +25%); Second Cut a Bleed chance, not damage; Deep Rend +15%; Gorge x1.2; Blood Debt up to +10%; Arterial x1.5; Iron Clot −80%; Heart Rupture 550% and +100% on Bleeding (+200% at Lv 47); Blood Monarch raises Bloodlust instead of cheaper prices; Demon Form puts Bloodlust at its full. Resistances: Knockdown resistance instead of Poison, and Poison the weakness instead of Fire (Corpse won 1-2% at Lv 25-35).
*   Results: vs Thunder 41-71% and Corpse 48-70% in every band; power 51-61%. Spear beats it in every band (0-23%; Spear Wall against many small cuts), outside the accepted counter below Lv 35: left for the user. Saber beats it (15-34%).
*   Docs: `branches/blood-refining.md` v0.2, `sim-reports/blood-bands.md`. Tests: a Blood test (price, drinking, Drained, Clot).

---

## 2026-11-17 23:30:00

**Task:** A maxed sect profits at any tier (only buildings that would plausibly earn money earn it), and the economy sim rerun.

**Changes:**
*   `OwnSects`: Spirit Fields and Mine produce x1 / x1.25 / x1.5 a worker by level; the Arena's yearly contest pays fees and spectators (5 x D(10 x tier) a Core entrant x the grade's weight); the Martial Hall takes tuition (0.25 x D(10 x tier) a level a month, by staffing); the ledger and the by-building lines carry them. `SectWorks`: Pill Hall and Forge +10 / +20 quality at Lv 2 / 3; hall goods sell at 18% (was 25%) to offset it.
*   Results: a fully maxed Great sect at a seat of its own realm profits +33% / +28% / +28% over its stipends at tiers 4 / 5 / 6; Middling 1.55-1.74 coverage; Minor 0.92-1.12 (a little under target).
*   Tests: `OwnSectsTest.aMaxedGreatSectProfitsAtItsOwnRealm`; `EconomySimulationTest` gains the maxed-sect table. Docs: `sim-reports/economy-v2.md`, `29-abodes-founding-and-lords.md`.

---

## 2026-11-17 23:00:00

**Task:** Fix fighting without an art (the economy sim found bots losing ~99% of fights) and make realm-1 fights fair.

**Changes:**
*   `battle5`: a universal 1-AP **Strike** (`Fight.STRIKE`, 100% of the higher attack); the player always has it, the AI only when it knows no enemy-aimed skill; `Planner.mainType`/`perTurnPct` read an artless fighter's Strike; the player's Strike mark set after ids exist (it had gone to every fighter). Band report Lv 15 identical with and without Strike.
*   `LiveFights`: an artless fighter carries Fist at level 0 (no techniques). `Encounters`: realm 1's young enemies (HP 45% at layer 1 → 100% at 16, normal fights); groups capped for low-level players (Lv 1–3 one enemy, 4–5 two), event fights included. The service gives a weaponless new life a plain tier-1 Low weapon of its side. The fight view describes Strike; the codex skips Strike, Guard and items.
*   Tests: `LiveFightTest` (Strike for the player and artless fighters, the AI's rule, the damage type), `EnemySweepTest.earlyFights`. Docs: `05-combat.md`, `30-engine-switch.md`.

---

## 2026-11-17 18:00:00

**Task:** Economy progression simulation: measure stone coverage by realm through the game's own rules and tune the economy toward the target curve.

**Changes:**
*   New opt-in `EconomySimulationTest` (`-Dxianxia.econ=true`): real encounter rolls, battle5 fights, loot at sell prices, events, the joined sect's stipend, the abode's yield, and a founded sect's month through Sect v2's `works` with real crafting. Report to `target/xianxia-sim/economy.md`.
*   Constants tuned (each overridable by system property): meditation's absorption by realm 0.11 / 0.13 / 0.21 / 0.58 / 0.62 / 1.05 × D(L) a day (was 0.1 flat); vein yields 0.9 / 1.6 / 5 × D(tier) (was 2 / 4 / 8); the joined sect's weekly stipend Inner 0.3, Core 0.5, Elder 1.5 (was 1 / 3 / 8); sect halls 1 attempt a month (was 2), goods sold at 25% (was 50%). A material sell share knob added, left at 40%.
*   Result: solo coverage 0.85 → 0.35 across the realms (was 1.0 → 3.7); abode, joined-sect and Middling/Great sect steps on target; Minor a little low.
*   Tests pointed at the constants (CultivationTest, OwnSectsTest, SectsTest); `theExampleLayoutsPay` no longer requires a Great sect to beat Middling on a tier 4 seat.
*   Docs: `sim-reports/economy-v1.md`, `17-economy.md`, `06-progression.md`, `29-abodes-founding-and-lords.md`, `11-sects-and-factions.md`.
*   Found: the service progression bots lose ~99% of fights after the engine switch (likely characters with no art or too few art levels); realm-1 fights lost ~50% by a competent player; early buying power low.

---

## 2026-11-17 18:00:00

**Task:** Region Lords in the live game (29-abodes-founding-and-lords.md, section 5).

**Changes:**
*   New `world/explore/Lords.java` and `lords.json` (13 lords; discovered regions get a warden or a beast); `CharacterSheet.lordsDown` (per life) and `payTolls`; `OpenFight.lordRegion` / `patrol`.
*   Service: `regionOpen` real (free: no lord, beaten this life, origin region, a seat of this soul's sect, membership of the controlling sect); contested regions close shops, auctions, consigning, commissions, hired guards, abode claims/seizures/relocation, a found vein's meditation bonus and roads to higher tiers; the lord's men (10%/day, toll 2 × D(tier) or a patrol); `CHALLENGE_LORD` (rule (b), up to 3 companions; Elder Xue a death fight) and `SET_TOLLS`; rewards (−10% shops, a treasure with a dormant spirit, standing, sect reputation); a war won can cede a vein (relocation without seizure).
*   DTOs: `LordView`, `RegionView.lord`, `RoadView.closed`, `ShopView.closed`, `WorldView.lords`.
*   Tuning: per-lord `edge` / `followerEdge`; lords average ~61% for a party of 4 (rule (b) 56–64%).
*   Tests: `LordsTest` (6), an API test (lock, closed shops and roads, toll, challenge won, rewards, sect-seat region free); three API tests not about lords now mark their region's lord beaten; the sweep uses the real lords.

---

## 2026-11-17 22:00:00

**Task:** Companion bonds in the live game (29-abodes-founding-and-lords.md, section 3).

**Changes:**
*   New `world/life/Bonds.java`: marks 25/50/75/100, what moves affinity (through the NPC's mood), gifts, refusals by trait, the Dao-companion rule, betrayal chance and modes, the personal quest templates, the meditation bonus.
*   Service: `GIFT` and `COMPANION_QUEST` actions; the monthly/yearly bond tick (a month together +1, low-affinity leaving, warnings then betrayal); marks with scenes (Trusted shares a manual volume, Close a quest and warnings, Bonded guardian instinct and secret realms, Sworn Dao companion or sworn sibling); refusals on evil choices, acts against its sect and hopeless death fights; ambush warnings (close companion or Kindred spirit); meditation together +20%/+10%; past bonds carried to the next life at affinity 50; the character's sex at the start (`StartLifeRequest.gender`, else rolled from the seed). Sworn-after-ten-wins is +15 on the card (was +70).
*   battle5: `Fighter.guardian` (+10% damage while the leader is below half HP); `OpenFight.warned` (your side acts first).
*   Tests: `BondsTest` (9), a guardian test in `Battle5Test`, two API tests (marks, gift, quest, Dao vow, cold warnings; the past bond after death). Full suite 648 run, 0 failures, 3 skipped.
*   Docs: section 3 "Built" in 29-abodes-founding-and-lords.md.

---

## 2026-11-17 23:55:00

**Task:** Auctions by live bidding, consigning, and artifact spirits in the live game (29-abodes-founding-and-lords.md, section 4).

**Changes:**
*   New `world/item/Auctions.java` (bidding rounds vs 2–4 named rivals with hidden budgets by trait, the deepest pocket answering each raise, Cautious drop-outs, pass, unsold lots, outbid grudges, the robbery chance, consignment fee/sale/timing) and `world/item/Spirits.java` (dormant spirits, awakening at 30 wins worn / 15 soul-bound, one awake at a time, Aware at 100, Kindred at 250 plus a breakthrough worn; a grade higher once awake, +5% attributes at Aware and Kindred; names, tempers and voice lines from a table; remembered by soul-bound treasures across death).
*   State: `WorldState.auction`, `auctionSold`, `spiritMemory`; `CharacterSheet.spirits`, `consigned`; `OpenFight.robberId` / `robberLot`.
*   Service: `BID` (OPEN / RAISE / RAISE_HARD / PASS) holding the player like an event; no fixed-price buying on the bidding days; sold lots leave the list; grudges as NPC mood; the robbery duel and its aftermath; `CONSIGN` and the payout when the next season's bidding is over; 5% of tier 4+ gear lots carry a dormant spirit; spirits count fights won, grow on breakthroughs, follow a refined item, shape the player's fight spec, and are remembered in legacies. DTOs: `AuctionView`, `AuctionRivalView`, `SpiritView` on the world view.
*   Tests: `AuctionsTest` (8), `SpiritsTest` (5), and an API test bidding a lot to the end and consigning it into the next season.
*   Docs: `29-abodes-founding-and-lords.md` Built section.

---

## 2026-11-17 22:00:00

**Task:** Sect v2: a founded sect with ranks that have jobs, staffed buildings, the real-crafting chain, the vein split, the Training Hall, relocation, champion duels; and the user's sync decisions (abode buildings merge into the sect's, the tithe paid wherever you are, job XP for hall workers, a Core disciple as a companion, relocation as the exception to one abode per life).

**Changes:**
*   `world/sect/OwnSects.java` rewritten for v2 (buildings of levels 1-3 / Training Hall 1-6 with staff slots, auto-placement, the month's works and ledger, growth under the Training Hall, war strength by rank, champions, losses, relocation, the merge, migration of v1 sects); `OwnSect.java` new fields; new `SectWorks.java` (fields and mine growing the seat region's materials, real crafting in the halls by the disciples' job levels, sales); `Crafting.npcScore` and a public `gradeFor`; `OpenFight.relocate`.
*   Service: actions SECT_POSTS, SECT_HEAD, SECT_SPLIT, SECT_TRAINING_HOLD, SECT_HALL_USE, SECT_ART, RELOCATE_SECT, SECT_COMPANION with a disciple id; the tithe paid each tick; arrival at a new seat; champion duels on battle5 swaying a founded sect's war; veins offer the move; the seat's abode building refused; crafting at the seat uses the sect's halls; a hook for Region Lords. DTOs: OwnSectView, LedgerView, DiscipleView, SectBuildingView, AbodeView.seatOf.
*   Decision from the sim: a founded sect's own monthly stipend table (1 / 2 / 4 / 8 days a month by rank): the weekly table (an Elder 8 days a week) made Middling and Great sects lose 13k-326k a month at tier 4.
*   Tests: `OwnSectsTest` rewritten (15 tests, the example layouts' profit: empty ~3,150, Minor ~38,800, Middling ~48,700, Great ~124,600 a month at tier 4); the founding API test extended (split, build, the seat's abode build refused, the tithe). Full suite passes.
*   Docs: `29-abodes-founding-and-lords.md` section 2 rewritten as Sect v2 and the Built section; `11-sects-and-factions.md` note.

---

## 2026-11-17 23:30:00

**Task:** Xianxia engine switch stage 6: reset guard, delete the old engine (keeping what the grid prototype needs), end-to-end test, docs, merge.

**Changes:**
*   Reset: worlds carry `content_ver` 1.0; older worlds show as OUTDATED in the list, are refused with HTTP 410 and can still be deleted (`XianxiaWorldServiceImpl.owned/ownedAny/outdated`). Optional SQL to clear them is in `30-engine-switch.md` (The reset); nothing deletes data automatically.
*   Deleted: `battle/engine`, `battle/sim`, `resources/games/xianxia/sim/`, the old-engine tests (`battle/**`), Items' old gear numbers and passives, `Attribute.toOld`, every `Content` parameter in the world code.
*   Moved: `Rng`, `Realms`, `Element` to `common/`, plus a new `common/Json`; the old `content` and `model` packages to `grid/legacy/` (only `grid/` uses them). New `world/explore/Move` and `Outcome`.
*   Tests: a fixed world seed for the API tests (`xianxia.world-seed`); `aLifeCultivatesToRealmTwo` now plays its first fight through the API before breaking through; a test for outdated worlds. Full suite: 617 run, 0 failures, 3 opt-in skipped.
*   Docs: engine-switch notes in `04-skills.md`, `05-combat.md`, `16-save-and-data.md`, `18-ui-screens.md`, `19-build-plan.md`; `30-engine-switch.md` stage 6 and the reset.

---

## 2026-11-17 03:15:00

**Task:** Engine switch stage 5: the UI (ng-ui) on battle5 and the v0.5 stats, and the API fixes it needed.

**Changes:**
*   ng-api d14070a: hit log lines carry the target's bars; v0.5 gear and fight item descriptions; item and flee options carry their line and chance.
*   ng-ui 398619c (branch `engine-switch`): fight view, Character tab, Arts tab and manual, loadout, glossary; forks, accessories and the element wheel removed.
*   `docs/games/xianxia/30-engine-switch.md`: Stage 5 section. Not played in a browser (no browser tools, the API needs a signed-in user).

---

## 2026-11-17 22:00:00

**Task:** Engine switch stage 4 part 2 (branch `engine-switch`): every remaining fight source on battle5, companions' stances, the Undead tune, the three fight items, and a boss and tribulation sweep.

**Changes:**
*   **Fight placement** (`Encounters`):
    *   `openBoss`: rule (b) as a set piece, or scaled to the party; always inside the party's realm.
    *   `openLord` and `lordPartyLevel`: the Region Lords hook.
    *   `openTribulation`: Heavenly Lightning bolts, inside the caller's realm.
    *   Fights without a range use part 1's placement; a beast alpha below Lv 6 stands level with the player.
*   **Engine** (`battle5`):
    *   `MonsterKit`: a LIGHTNING family (no Paralyze); Undead claws strike as Spell.
    *   `FightItem`: rage, antidote and flight items. `Fight` handles Berserk, the antidote and the flee bonus.
    *   `Planner`: stance lean. `Fighter`: stance, leader, Berserk and flee fields.
*   **Service:**
    *   Realm bosses go through `openBoss` with `fitCompanions`; tribulations through `openTribulation`.
    *   A sect's outpost is an elite.
*   **Sweep results:**
    *   Elites 43–78% (Stonebrook 24 → 68, War Puppet 100 → 58).
    *   Lords 27–69% (about 50).
    *   Realm bosses 50–63% alone, 67–90% with a full party.
    *   Tribulations 100 / 81 / 73%, Ascension 67%.
*   **Tests:** `FightSourcesTest`, `FightItemsAndStancesTest` (new); `EnemySweepTest`, `EncountersTest`, `LiveFightsTest` updated. The xianxia suite: 291 tests, 0 failures.
*   **Docs:** `30-engine-switch.md` (stage 4 part 2: built, and what's left).

---

## 2026-11-17 22:00:00

**Task:** Engine switch stage 4, part 1 (branch `engine-switch`): the fight core and wild fights on battle5.

**Changes:**
*   New `world/explore/LiveFights` (fighter specs stored in the open fight, battle5 setup, enemies on v0.5 builds, fight items, auto play); `OpenFight` on specs and battle5 moves; the service's FIGHT / AUTO_FIGHT / fight view / companions / resistances on battle5; fight DTOs reshaped (both armours, AP, statuses and mechanics, grouped options). Companions up to 3. Boss HP multiplier removed. Grasping Dead outside the loadout.
*   Enemy placement retuned for v0.5 by a sweep (`EnemySweepTest`): normal fights at most 3 enemies, at least 2 layers below the player; an elite is its alpha alone, level with the player (a beast one above). Normal 86-100%, elites 43-72% (Stonebrook 24%, War Puppet 100%).
*   Tests: `LiveFightsTest`, `EnemySweepTest` (new); `EncountersTest` and the API tests updated; old-engine probes removed. 279 xianxia tests pass.
*   Left for part 2 (listed in `30-engine-switch.md`): bosses with followers, secret realms, duels, sect fights, seizures, sites, events, tribulations, stances, the Undead family, three fight items.

---

## 2026-11-17 22:00:00

**Task:** Engine switch, stage 3 part 2 (branch `engine-switch`): the character sheet on the seven v0.5 attributes, origins and event checks rewritten, gear typed for battle5 and accessories removed.

**Changes:**
*   New `world/life/Attribute` (seven fight attributes + Dao Heart, Fortune) and `world/life/Stats` (`checkTotal`: every attribute but Vitality, plus Dao Heart); the sheet, origins, events, DTOs and service use them; `Attribute.toOld()` feeds the old fight code until stage 4.
*   `Cultivation`: free points 10 + 1.15^(L-1) per layer of both roots; root bonus 2:1:1 with the breakthrough x4 (5x in all, as the simulation); Dao Heart from breakthroughs; default focus = the simulation split; one free point per attribute; breakthrough chance on Divine Sense + Essence / Physique + Strength; `profile` via `battle5.Gear`.
*   Data: origins on the seven; 89 event checks x6/7 (Physique checks -> Strength), focus grants on the seven; weapons/foci/armour typed (`weapon`, `armour`; needles = DAGGER, new BOW and SHIELD types); 24 accessories, their recipes, shop lines and the ACCESSORY kind removed; bonus pools on v0.5 (armour bonuses, no Qi cost/block), bonuses carry id/size/art; starting weapons = the arts' weapon types and foci; a leftover `lightning` id in secret_realms.json -> thunder.
*   Character view: `fight` (FightNumbers from Gear.profile).
*   Docs: 30-engine-switch.md (stage 3 part 2 built), 02-stats.md, 09-items-and-equipment.md, 24-item-catalog.md. Tests: new AttributesTest; PlacingStatsTest, EventsTest, CultivationTest, ItemsTest, ReincarnationTest and old-engine tests moved to Attribute. All xianxia tests pass except 2 in XianxiaWorldApiIntegrationTest that already failed on part 1 (forks, manual ids), for stage 4.

---

## 2026-11-17 22:00:00

**Task:** Engine switch, stage 3 part 1 (branch `engine-switch`): the live game's arts become the 11 v0.5 arts.

**Changes:**
*   `arts.json` (generated by `docs/games/xianxia/tools/gen-arts.js` from the battle5 kits and the art docs) and `world/art/ArtCatalog` (arts, skills, every level's reward, the root rule, the nearest-new-art mapping). One id everywhere: the kits' ids (`thunder`, `iron` …).
*   World code on the catalog: art points, caps, root rule, layer loss (`Cultivation`, no `Content` argument), kept insight, Arts tab data (skillbook and art preview with every level's reward), starting kit, generated sects, NPC arts, founding. No forks (`CHOOSE_FORK` refuses). Loadout: up to 8 battle skills as `art:skill`.
*   battle5: `MultiKit` keys skills by the skill (arts share ids like `palm`) and takes `art:skill` loadouts; `LiveFight` moves name a multi-art fighter's skills `art:skill`; `Sim5.kit` public.
*   Data: 11 manuals in `items.json`; shops, sects, events' manual grants mapped to the nearest new art; first-life manual choices reworded.
*   Docs: `30-engine-switch.md` (Stage 3 part 1 built; part 2 left), `01-paths-and-branches.md`. Tests: `ArtCatalogTest`; Cultivation, Reincarnation, Jobs, Stakes and LiveFight tests updated.

---

## 2026-11-17 22:00:00

**Task:** Engine switch, stage 2: battle5 playable by a person (engine only); the user's answers to the switch's open questions recorded.

**Changes:**
*   `30-engine-switch.md`: the open questions are decided (accessories removed, a loadout of 8, items 1 AP, flee 2 AP by chance, the grid prototype kept on its own, the root rule kept, removed arts mapped to the nearest new art); a "Stage 2: built" section with notes for stage 3.
*   `battle5`: `LiveFight` (setup + the player's moves, replayed deterministically; stops at the player's choice with its options, or plays to the end; auto play), `Fight.Brain` (the planner, or the player's moves), `MultiKit` (several arts per fighter, each at its own level via `Fighter.arts`/`artCtx`, a loadout of at most 8), `Gear` (weapon and armour types, grades, `Gear.profile` from placed attributes), `FightItem` (pills and talismans, 1 AP), flee (2 AP, by chance; `fleeAllowed`), `MonsterKit` (Pack, Brute, Venomous, Flyer, Undead), `StatusView` (statuses and each art's mechanic, with explanations). `Fight`'s cross-art checks ask `learned(art, n)` / `hasArt(art)`; the planner's fighter-keyed maps are ordered.
*   Replay timing: a 30-round fight about 5 ms; a whole 6-fighter fight at Lv 55 about 60 ms (no state caching needed). The Lv 15 band report is identical before and after.
*   Tests: `LiveFightTest` (13). The xianxia suite passes except the known flaky `aLifeCultivatesToRealmTwo` (random world seed; passes alone).

---

## 2026-11-17 22:00:00

**Task:** Engine switch, stage 1: survey the live game's combat and old-stat touchpoints and plan the move to battle5 and the v0.5 rules with the 11 new arts.

**Changes:**
*   `docs/games/xianxia/30-engine-switch.md` (new): the gaps between battle5 and live play (interactive turns, replay, several arts per fighter, art level apart from the layer, profiles from the sheet and real gear, items, flee, monster kits, bosses, status views, speed), every touchpoint with file:line references (sheet, gear, fights and their 12 sources, enemies, companions, NPCs, sects, origins, events, shops, codex, old-engine code, tests, UI), the old-to-new mapping, the new sheet, enemy builds, the reset, a staged plan (2: battle5 for live play; 3: stats/arts/gear/data; 4: fights; 5: UI; 6: reset/delete/tests, stages 3-6 on a branch), risks and open questions. No code changes.

---

## 2026-11-17 22:30:00

**Task:** Crafting becomes two jobs, Alchemy and Craft (Lv 1–10, grown only by crafting and job books); the four crafting arts are removed.

**Changes:**
*   `world/item/Jobs.java` (new): the XP table (Lv 2–10 at 400 / 800 / 1,600 / 2,400 / 4,000 / 5,600 / 8,800 / 12,000 / 18,400), tier gates (Lv 1–2 tier 1 … 9 tier 5, 10 tier 6), craft XP (10 × 2^(tier−1), ×1 to ×2 by grade, a fifth on a failure, half per tier below your best), books (300 × 2^(tier−1) XP, capped at their tier's top level), old-save migration (art level to job level; the art, its manuals and fork removed; its points free again), NPC job levels (rolled once by kind, traits and realm).
*   `Crafting`: the job level gates tiers and feeds the quality roll (on the old art-level scale), each attempt gives job XP (in its result), recipes show up to one tier past the job. `CharacterSheet.jobs`, `Npc.jobs`; item kind `BOOK` (20 × D(tier), read with USE in 2 days); `REFINE_BOUND` needs the Craft level; an event's `branchMin` reads a job; ruins (20%) and auctions carry higher books; old worlds' NPCs, founded sects and kept insights drop removed arts.
*   Data: the four arts out of branches, skills (48), rewards, forks and the sim builds; their manuals out of items; 12 job books in; shops and sect treasuries carry books where they carried the manuals; Jade Spring teaches Water, the Oasis Furnace Hall Fire.
*   DTOs: `JobView` on the character, `job` on each recipe; books are usable from the inventory.
*   Docs: `10-crafting.md` v0.2 (jobs, the XP curve, books, migration, as built), `01-paths-and-branches.md` (26 arts; crafting is a job), the four art docs marked removed.
*   Tests: `JobsTest` (5), `CraftingTest` on jobs; the content count 33 → 29; the three removed-art battle tests dropped; `StatSplitDocsTest`'s floor 28 → 24.

---

## 2026-11-17 21:00:00

**Task:** Founding a sect (29-abodes-founding-and-lords.md, section 2), built on the cave abode.

**Changes:**
*   `world/sect/OwnSect.java`, `OwnSects.java` (new): grades (Minor 6 / Middling 15 / Great 40 disciples), buildings, disciples and their level cap, posted missions with simulated outcomes (60% ±8% a layer, 10-95%), the monthly treasury (vein + errands + Pill Hall against stipends and defenders), the yearly loyalty and report, war strength, losing (damage, never taken) and winning, the founder's death.
*   `XianxiaWorldServiceImpl`: FOUND_SECT, RECRUIT, TAKE_DISCIPLE, PROMOTE_DISCIPLE, POST_MISSION, SECT_BUILD, SECT_STIPEND, SECT_TREASURY, DECLARE_WAR, RETURN_TO_SECT; the monthly and yearly tick; wars with a founded sect resolved by strength; the founder's hunts count for its war; death keeps the sect and its seat; founded sects join the world's sects. `OwnSectView` / `FoundingView` on the world view.
*   `Abode.seatOf` (a seat's yield goes to the treasury), `Npc.mood` (added to affinity; also for the bonds step), `your_disciple` affinity +20, `WorldState.ownSects`, `CharacterSheet.foundedSect`.
*   Tests: `OwnSectsTest` (10), an API test founding a sect, recruiting, posting a mission and taking the treasury. Doc: the Built section notes how the build settled the draft's open points.

---

## 2026-11-17 19:00:00

**Task:** World features step 1: the design doc brought to the user's interview decisions, and cave abodes built into the live game.

**Changes:**
*   `docs/games/xianxia/29-abodes-founding-and-lords.md` v0.2: the decisions (Region Lords per life, Stonebrook + origin free, companions up to 3, holdings damaged not lost, light sect management, rounds-based auctions, the life chronicle later); a Built section for abodes.
*   `world/abode/Abodes.java`, `Abode.java` (new): vein sites and grades, who holds a vein, cutting costs, monthly yield and the bank, the Herb Garden, six buildings, the yearly raid (damage, never loss; the vault keeps stones and can't be damaged), meditation and breakthrough bonuses.
*   `XianxiaWorldServiceImpl`: `CLAIM_ABODE`, `SEIZE_ABODE` (a fight; −30 standing for a sect's vein), `BUILD_ABODE`, `COLLECT_ABODE`, `ABANDON_ABODE`; the abode in the meditation place and breakthrough chance; craft rooms; the raid tick; the legacy and empty years on death; `regionOpen` hook for Region Lords. `Crafting.craft` takes a room bonus. `CharacterSheet.abode`, `WorldState.veinHolders`/`oldAbodes`, `OpenFight.abodeVein`. DTOs: `WorldView.abode`, `RegionView.veins`.
*   Tests: `AbodesTest` (7), and an API test (claim, faster meditation, build, yield, collect).

---

## 2026-11-17 19:00:00

**Task:** Design doc for the features the user approved: cave abodes, founding a sect, companion bonds, live auctions with artifact spirits, Region Lords.

**Changes:**
*   New `docs/games/xianxia/29-abodes-founding-and-lords.md`: vein grades (x2 / x2.5 / x3, yield 2/4/8 x D(tier) a month), claiming and seizing, 6 abode buildings, yearly raids, legacy on death; founding (Nascent Soul, a Middle+ vein, a Lv 30+ branch, 200 x D(tier)), Minor/Middling/Great grades, disciples, posted missions with simulated outcomes, sect buildings, treasury income vs stipends, reputation, wars; the stone-coverage target curve; affinity sources and 25/50/75/100 unlocks, refusals, betrayal; bidding rounds against NPC rivals, consigning, artifact spirit stages; contested regions, Region Lords by rule (b), a lord per region; build order and open questions.
*   Cross-references in `00-overview.md` and `11-sects-and-factions.md`.

---

## 2026-11-17 22:00:00

**Task:** Sword Arts (Qi), the ten-arts run: designed fresh on v0.5, built into the battle simulation, tuned for duels band by band against the baseline arts.

**Changes:**
*   Mechanic: a fixed set of flying swords (3, 4 from Lv 10, 5 at Lv 60), aloft (each −2.5% damage taken, −4% from Lv 30) or embedded in an enemy (each +5% to your Sword hits on it); Recall tears them out (50% each) and brings them back. Elementless (combination skills later).
*   Engine (`battle5`): SWORD damage type; sword fields on Fighter; Sword Flight (area attacks miss). New `SwordKit`; "sword" in Sim5.
*   Tuning (Sword only): smaller guard and embed bonus, Slash 87.5%, Recall 50%, Deep Bite +7%, Storm 75%, Split Flight 55%, Severing Qi +15%, Sword Heart x1.3 (and valued by the planner, which never cast it), Sword Net 55%. The 5th and 6th swords (Lv 20/40) and Returning Guard / Myriad Return's second strike replaced by Unbroken Edge, Tempered Edge (Poison resistance), Snaring Return and a longer Exposed. Endless Rain strikes every enemy (against summoners). Poison resistance from Lv 22 (Corpse won 86-98% at Lv 35 without it).
*   Results: vs Thunder, Spear and Corpse 42-72% in every band; power 53-64%. Fire (its weakness) and Fist beat it from Lv 35; it beats Shadow.
*   Docs: `branches/sword.md` v0.2, `sim-reports/sword-bands.md`. Tests: a flying-sword test.

---

## 2026-11-17 21:00:00

**Task:** Ten-arts run: Saber (Body), designed fresh on v0.5, built into the battle simulation, tuned for duels band by band against the baseline arts.

**Changes:**
*   Engine (`battle5`): Sundered status (physical armour loses more per point it stops), `Fighter.apLeft` (AP left at turn end, set by the turn loop and by the planner's look-ahead so it can value holding AP), a SABER weapon in `Build` (x1.1 attack, no piercing). New `SaberKit`; "saber" in Sim5.
*   Mechanic: Heft, AP left unspent becomes Heft, spent by the next heavy swing (+25% each).
*   Tuning (Saber only): Heavy Cut 210%, Sunder +45%, Rattle 15%, Retreating Draw 1 Heft (Coiled Spring 1.5), Loaded Guard 0.5, Crack Armour and Sundering Weight replaced (Hilt Rhythm, Unbowed), Measured Swing +27%, Weathered -40%, Sunder Blow 230% +50%, Whirlwind 150% / Cyclone 170%, Unsheathed Heaven 1.5 Heft a round (and valued by the planner, which never cast it before), Knockdown resistance in place of Paralyze resistance.
*   Results: vs Thunder, Spear, Corpse 41-68% except Spear at Lv 35-45 (22-29%, the accepted counter); power 56-66%.
*   Docs: `branches/saber.md` v0.2, `sim-reports/saber-bands.md`. Tests: Sundered and Heft.

---

## 2026-11-17 19:30:00

**Task:** Ice Arts (Qi), the second art of the ten-arts run: designed fresh on v0.5, built into the sim, tuned for duels band by band against the baseline.

**Changes:**
*   Engine (`battle5`): ICE damage type; Chill (0-5, −2% armour regeneration each, thaws 1 a turn), Frozen (−1 AP, no dodge, no armour regeneration), Thawed (no Chill for a turn after a Freeze), Freeze resistance; reactions Shatter (physical on Frozen ×2), Melt (Fire on Frozen ×1.5), Flash Freeze (Ice on Wet: +2 Chill); the planner counts Frozen AP, no dodge and Ice Mirror. New `IceKit`; "ice" in Sim5.
*   Tuning (Ice only): Thawed added, Frozen −1 AP (Deep Freeze −2), Heavy Hail 75%, Lingering Frost = 3 Chill, Frostbite +3%, Frost Shatter 160%, Permafrost 0.75 thaw, Blizzard 220%, Polar Storm 340%, Glacial Body −20%, Absolute Zero usable at any Chill, Hall of Mirrors two attacks.
*   Results: vs Thunder/Spear/Corpse 41-72% (Thunder 71-72 at Lv 25/55), power 53-59%. Fire (its weakness), Fist and Shadow beat it.
*   Docs: `branches/ice.md` v0.3, `sim-reports/ice-bands.md`, `05-combat.md` (Melt, Flash Freeze). Tests: Freeze and Shatter.

---

## 2026-11-17 19:00:00

**Task:** Ten-arts run, art 1: Fist Arts (Body), designed fresh, built and tuned for duels band by band.

**Changes:**
*   `branches/fist-arts.md` v0.3: Combo (built inside one turn, +2 for a different skill than the last, +10% a Combo, spent by Dragon Rising, gone at the turn's end), Dazed and Sealed statuses, 8 skills, every level; no element of its own (combination skills later).
*   Engine: Dazed (−20% hit chance, no crits), Sealed (only 1-AP skills, in the planner), Daze resistance. New `FistKit`; "fist" in Sim5 with an agile build.
*   Tuning (Fist only): Jab 85%, Combo +10%, Snap Jab 95%, Unbroken Rhythm +11%, Seamless Flow +1, Body of Flow a quarter, Rising Tide +45%, Blur = Jab +1 Combo (was a free Jab each turn).
*   Results: power 58-71%; Thunder high from Lv 25 (73-84%), Corpse low at Lv 45 (21%), Spear 26-27% at Lv 15 and 35.
*   Docs: `sim-reports/fist-bands.md`. Tests: a Combo test.

---

## 2026-11-17 17:00:00

**Task:** Build Fire v0.2 into the battle simulation and tune it for duels, band by band, against the baseline arts.

**Changes:**
*   Engine (`battle5`): Burn (stacks, renewed by a new stack, Eternal Pyre ignores resistance), Steam (Fire on Wet: the Wet ends, half damage, no Burn), Overload (Lightning attack on a Burning fighter), Toxic Smoke (Fire attack on Corpse Poison), Phoenix rebirth, Ashfall hit penalty, Slow resistance (on Water's Slow chance). New `FireKit`; "fire" in Sim5.
*   Tuning (Fire only): Burn 12% a stack, Heat cools 3, Inner Furnace 2% Overheat, Searing Palm +3.5%, Burning Heart = Overheat can't kill, Ignite x0.8, Searing Heat x2 Burn, Supernova 450% +60%/Heat, Firestorm 320%, Detonation x1.3.
*   Results: against Thunder, Spear and Corpse 36-70% in every band; power 52-63%. Water beats it (Steam), it beats Iron Body (its weakness), Shadow beats it at Lv 55 (17%). Parties not checked.
*   Docs: `branches/fire.md` v0.3, `sim-reports/fire-bands.md`. Tests: a Burn and Steam test.

---

## 2026-11-17 15:00:00

**Task:** Spear kept as the counter to Shadow and Iron Body; element arts may share an effect's shape; Fire v0.2 designed.

**Changes:**
*   `01-paths-and-branches.md` (Balance baseline): Spear is the accepted counter to Shadow and Iron Body from Lv 35.
*   `branches/lightning.md` (rules): element arts may share an effect's shape when each carries its own element's status.
*   `branches/fire.md` v0.2, fresh on the v0.5 rules: Heat (stoked by Fire skills, +4% Fire damage each, burns you above 6), Burn, 8 skills (5 damage, 1 movement, 1 defense, 1 utility), every level. `05-combat.md`: Steam reaction (Fire on Wet), Overload and Toxic Smoke now with Fire v0.2.

---

## 2026-11-17 14:00:00

**Task:** Build Iron Body (the tank) into the battle simulation and tune it band by band against the baseline arts.

**Changes:**
*   Engine (`battle5`): Taunt (a taunted fighter's single-target choices are its taunter only; the planner's threat estimate follows it), Stun (loses the whole next turn, Stun resistance, Spear loses Momentum), Tempering (`Kit.taken` hook, fills from hits, not damage over time), Iron Skin's per-hit cap (the planner sees it), Diamond Body's killing-blow soak, `Kit.pierceTaken`, a FIRE damage type. New `IronKit`; "iron" in Sim5 and PartySim5 (Iron in each base seat, and Iron + Water).
*   Tuning (Iron only): iron hide (piercing x0.85, x0.62 from Lv 20 in place of Unyielding), Earth resistance in place of Poison, Tempered Fist +6%, Challenge -5%, Rebound +40% of the Tempering, Full Return 30%, Heaven-Shaking Fist 5%, Thousandfold x1.25.
*   Results: Lv 5-25 within 30-70% (two cells at 71-72%); Spear beats Iron 4-15% at Lv 35-55 (nothing in Iron's levels moved it); Thunder and Corpse ~77% at Lv 55.
*   Docs: `branches/iron-body.md` v0.4; `sim-reports/iron-bands.md`, `sim-reports/party-iron.md`. Tests: two Iron Body tests in Battle5Test.

---

## 2026-11-17 09:00:00

**Task:** Boss rules (a) placement across the realm line and (b) a retinue, measured in the party simulation.

**Changes:**
*   `battle5/PartySim5 --bosses`: (a) a party at its realm's peak -4 to the peak against a boss at the next realm's first layer; (b) a boss 3 or 5 levels up inside the realm with 2 or 3 followers at the companions' level.
*   Results: (a) 0-30% at peak -4 up to 89-99% at the peak; (b) boss +3 with 2 followers 56-64% in every band, +5 with 2 followers 25-40%, 3 followers 1-11%.
*   Docs: `05-combat.md` (Enemies: the two placements and their numbers), `11-sects-and-factions.md`; `sim-reports/bosses-v05.md`.

---

## 2026-11-17 08:00:00

**Task:** A party simulation: a party of 4 against a higher-level boss, and party against party, to measure Water where a healer matters.

**Changes:**
*   `battle5/PartySim5` (new): the player at the band's level and 3 companions 2 layers below; a single art-built boss some levels up (each of the five arts), or the base party (Thunder, Spear, Corpse, Shadow) against the same party with Water in each seat.
*   `battle5/Fight`: healing done is counted per skill (`usage[2]`).
*   Findings: a boss inside the party's realm loses 100%; one realm up (+6) it wins 70-100%; a party at its realm's peak against a boss one layer into the next realm wins ~95%. A party with Water beats the same party without it 65-100%.
*   Docs: `sim-reports/party-v05.md`.

---

## 2026-11-17 06:00:00

**Task:** Build Water (the healer) into battle5 and check it in duels against the baseline arts.

**Changes:**
*   `battle5/WaterKit` (new): every skill and upgrade; the Spring (fills from Water damage to fighters, poured by Healing Stream and Water Shield).
*   Engine: `DamageType.WATER`; Wet (-10% dodge; Lightning on it is Shock, a certain Paralyze), Slow (acts last, -15% dodge), shields before armour (Mirror Surface), Undertow Step's guard, Deep Current, `Kit.dealt`; the planner counts shields in effective HP.
*   Tuning: Water Bullet 92%, Soaking Shot spends the Wet, the Spring starts at 15%, Healing Stream 15% (band 1-5); Living Spring fills 45%, Twin Bullets skips summons (10% on the same enemy with none) (6-15); the Spring fills only from fighters, Still Water -5%, Water Shield 25% (16-25); its Lightning weakness -3% a peak (-18% at Lv 60).
*   Result (Water vs Thunder / Spear / Corpse / Shadow): Lv 5 45/70/47/64, 15 30/53/63/54, 25 31/62/75/56, 35 42/35/30/52, 45 27/50/20/32, 55 24/47/83/12.
*   Docs: `branches/water.md`; `sim-reports/water-duels.md`.

---

## 2026-11-17 04:00:00

**Task:** (A) initiative from Agility share; (B) finish tuning Shadow at Lv 35-55.

**Changes:**
*   `battle5/Build`: initiative = the root's level x (1 + Agility share) (was level + the Agility value). The baseline arts share an Agility split, so their matchups didn't move.
*   `battle5/ShadowKit`: Clearing Smoke replaces Lingering Smoke; Blink Strike 40%; Lotus in the Dark: certain crits, only the first an Ambush; Thousand Faces exposes the attacker (was: hide again); Fade restores 10% physical armour (was cooldown 1); Fang Dance's third strike 60%; Executioner +125%.
*   Result (Shadow vs Thunder / Spear / Corpse): Lv 5 46/56/24, 15 59/32/41, 25 64/40/56, 35 70/33/67, 45 55/43/68, 55 76/51/61. Two outside 30-70: Corpse at Lv 5, Thunder at Lv 55.
*   Docs: `02-stats.md` (initiative), `branches/shadow.md`; `sim-reports/shadow-bands.md`.

---

## 2026-11-17 02:00:00

**Task:** Build Shadow (the assassin) into battle5 and tune it band by band against the baseline arts, without changing them.

**Changes:**
*   `battle5/ShadowKit` (new): Backstab, Vanish, Twin Fangs, Smoke Bomb, Execution, Shadow Step, Death Lotus, Moonless Night and every upgrade; the Ambush (a certain crit, +50%), Exposed.
*   Engine: `Fighter.hidden` and the rest of Shadow's state; `HitOpts.crit`; Hidden is -50% to hit and any landed attack reveals it, Smoke and Hidden don't stack, the 25% hit floor kept; Exposed (no dodge, +20% crit damage); `Kit.ap` (Light Feet); `Kit.areaShare`; a dagger weapon (100% piercing, x0.7); Bloodletter on Bleed.
*   `Sim5`: Shadow in the field, with an Agility and Comprehension build.
*   Tuning so far: Backstab 110%; Execution never an Ambush; Patient Blade +10%; Shadow Step a certain crit without +50%, +15% dodge, cooldown 4; Shadow Flurry 50%; Bloodletter +25%. Lv 5 / 15 / 25 inside the band; Lv 35 / 45 / 55 not yet (Shadow beats Thunder and Corpse 70-97%).
*   Docs: `branches/shadow.md`; `sim-reports/shadow-in-progress.md`.

---

## 2026-11-17 00:00:00

**Task:** Balance band Lv 46-55 (checked at Lv 55), and rerun every band together.

**Changes:**
*   `battle5/CorpseKit`: realm 6 coffin 3 (was 4); Lord of Graves no longer adds a coffin corpse (the field still holds 8); Refined Corpse 40% (`REFINED_HP`). Lv 55: Thunder 74%, Spear 71%, Corpse 78%; art matchups 50/50, 51/49, 37/63.
*   Docs: `branches/corpse.md`; `sim-reports/band-55.md`; `arts-v05-full-coffin.md` and `arts-v05-empty-coffin.md` rerun at 300 fights over every band.

---

## 2026-11-16 23:30:00

**Task:** Balance band Lv 36-45 (checked at Lv 45).

**Changes:**
*   `battle5/CorpseKit`: Corpse Qi Body sends 10% of damage to the puppets (`QI_BODY`). Lv 45: Thunder 67%, Spear 72%, Corpse 80%; art matchups 42/58, 35/65, 47/53.
*   Docs: `branches/corpse.md`; `sim-reports/band-45.md`.

---

## 2026-11-16 23:00:00

**Task:** Balance band Lv 26-35 (checked at Lv 35).

**Changes:**
*   `battle5/CorpseKit`: Hardened Flesh gives puppets spell armour too (30% of yours). `battle5/SpearKit`: Weak Point +2% crit per Momentum (`WEAK_POINT`). Lv 35: Thunder 67%, Spear 73%, Corpse 72%; art matchups 32/68, 65/35, 45/55.
*   Docs: `branches/corpse.md`, `spear.md`; `sim-reports/band-35.md`.

---

## 2026-11-16 22:00:00

**Task:** Balance band Lv 16-25 (checked at Lv 25), Thunder's levels only.

**Changes:**
*   `battle5/ThunderKit`: Full Discharge 200%, and its certain Paralyze counts as the turn's Spark Paralyze; Lightning Barrier restores 25%, Paralyze 15%, strikes back once per attacker (`Fighter.barrierStruck`); Conductive +1 Charge. Lv 25 power: Thunder 83% -> 65%, Spear 60%, Corpse 64%.
*   Docs: `branches/lightning.md`; `sim-reports/band-25.md`.

---

## 2026-11-16 21:00:00

**Task:** Balance the arts band by band (Lv 5 checks levels 1-5, Lv 15 checks 6-15, ...), changing only each band's levels.

**Changes:**
*   Band 1-5: Corpse Poison Palm 90%, puppets 30% of max HP (`CorpseKit.PALM_PCT`, `PUPPET_HP`); Sweeping Spear 160% on its main target, Lv 5 Momentum's Edge (+5% per Momentum on the mark; Bleed resistance from Lv 12, cap 40%) (`SpearKit.SWEEP_MAIN`, `EDGE`). Lv 5 power: Thunder 51%, Spear 53%, Corpse 55%.
*   Band 6-15: Lightning Bolt 320% + 15% per Charge (`BOLT_PCT`, `BOLT_PER_CHARGE`), Ionised 2% per Charge; Twin Thrust's second strike 60% (`TWIN_PCT`); Coffin Bearer +1 coffin. Lv 15 power: Thunder 63%, Spear 63%, Corpse 54%.
*   `Fight.hit`: lowering or ignoring a resistance stops at 0.
*   `Sim5`: levels 5, 15, 25, 35, 45, 55.
*   Docs: `branches/lightning.md`, `spear.md`, `corpse.md`, `02-stats.md`; `sim-reports/band-05.md`, `band-15.md`.

---

## 2026-11-16 20:00:00

**Task:** Apply the first simulation's fixes and make Guard 1 AP, then rerun.

**Changes:**
*   `battle5/ThunderKit`: only the first Spark a turn on an enemy can Paralyze it (`Fighter.sparkTurn`, `Fight.turnNo`); Tribulation Domain strikes every enemy for 120% when cast.
*   `battle5/SpearKit`: Twin Thrust only on the first Thrust a turn (`Fighter.twinTurn`); Driving Thrust at Lv 2, Knockdown resistance from Lv 4; Spear Intent strikes the mark for 200% when cast.
*   `battle5/CorpseKit`: coffin 1/1/2/2/3/4 (+1 with Lord of Graves); Corpse Sea spends only the field's corpses; Puppet Rend with no puppet strikes for 160% Poison.
*   `battle5/Fight`: Guard costs 1 AP.
*   Docs: `branches/lightning.md`, `spear.md`, `corpse.md`, `02-stats.md`; `sim-reports/` rerun (the x0.5 Guard report removed).

---

## 2026-11-16 19:00:00

**Task:** Add Guard, a default skill for every fighter, teach the AI, and simulate it.

**Changes:**
*   `battle5/Fight`: `GUARD` (2 AP, no cooldown): until your next turn, hits on you deal x0.75 (`GUARD_TAKEN`); damage-over-time ticks are marked `dot` and aren't lowered.
*   `battle5/Planner`: Guard is offered to every fighter once a turn, and the threat estimate counts it.
*   `battle5/Sim5`: `--guard` sets its value to compare; the baselines' skill use is reported too.
*   Tests: `Battle5Test.guardLowersHitsButNotDamageOverTime`.
*   Docs: `02-stats.md` (Guard); `sim-reports/` rerun with Guard, and at x0.5.

---

## 2026-11-16 18:00:00

**Task:** A battle engine and simulation for the v0.5 stats and the first three arts (Thunder, Spear, Corpse), with a planning AI.

**Changes:**
*   `battle5/` (new, beside the old `battle/`): `Build` and `Profile` (the seven attributes, points by layer and root bonus, Mid gear by tier), `Fighter`, `Fight` (4 AP, cooldowns, HP and two armours regenerating 15%, piercing, resistances, Paralyze, Knockdown, Bleed, Corpse Poison, corpses, puppets, the impatience from round 16), `Kit` with `ThunderKit`, `SpearKit`, `CorpseKit` (every skill and upgrade by level), `BasicKit` (Brute and Mage on the damage budget) and `PuppetKit`.
*   `battle5/Planner`: a beam search over the turn's skill and target sequences on look-ahead copies where chances count as expected values; a state is valued by both sides' health weighted by threat, the expected damage of the next enemy round (so defense and movement are worth what they save), each art's stored mechanic (Charge, Momentum, corpses and puppets) and damage over time. It replans after each action.
*   `battle5/Sim5`: duels between the three arts and the two baselines at Lv 5, 15, 25, 35, 45, 60, groups and a boss, skill use; `--coffin` sets how full Corpse's coffin starts.
*   Tests: `Battle5Test` (profile formulas, armour and piercing, spill into HP, resistance, Bolt spending Charge, Momentum, raising from the coffin, a fight running to an end).
*   Docs: `sim-reports/arts-v05-full-coffin.md`, `sim-reports/arts-v05-empty-coffin.md`.

---

## 2026-11-16 12:00:00

**Task:** Make meditation time felt (the meditation preview and the seclusion report), and meditate on a set number of spirit stones.

**Changes:**
*   `world/event/Seclusion.java` (new): secret realm openings you could enter that close inside a window, and people who hold something about you (or companions) whose years run out in it.
*   `Cultivation.java`: `Until.STONES` meditates until a set number of stones is absorbed (whatever the stones setting); `Stop.STONES_SPENT`.
*   `XianxiaWorldServiceImpl`: `RootView.previews` work out each meditation button (one layer, to the peak, about a year) on a copy of the character: days, age after, share of the years left, stones, and warnings (secret realms closing, people dying of old age, missions failing, sect contests missed). `MEDITATE` with `until: STONES` and `count`. A meditation of 180 days or more ends with one seclusion report (age, years left, the news gathered, realms and contests missed, the rivals' levels) in place of scattered news lines. `meditationPlace` factored out.
*   `NpcTicks.lifespan` is public.
*   Tests: `SeclusionTest`, `CultivationTest.meditatingOnASetNumberOfStonesStopsWhenTheyreSpent`.
*   Docs: `06-progression.md` (the preview, the report, set stones).

---

## 2026-11-15 17:00:00

**Task:** Fix what the first browser playtest of the xianxia game found.

**Changes:**
*   Scenes carry `plain` (the engine line) beside a narration, so the numbers stay visible.
*   Gear's reference value is measured on focused characters (Essence for Qi, Physique for Body): with an even focus a High weapon added about 2%.
*   `regions.json`: `x`, `y` map positions; `MapRegion` carries them.
*   Fixed NPCs have profiles: `level` and `age` on event roles (Elder Mo Tie Lv 16 at 85, Senior Brother Zhao Wen Lv 12 at 23, the old fisherman Lv 47 at 600…).
*   First Steps wolf text fits any region; the narrator keeps past tense as a fight begins; the escape talisman says what it does.
*   Docs: `18-ui-screens.md` (the playtest and its fixes).

---

## 2026-11-15 14:00:00

**Task:** Xianxia milestone 8: death and reincarnation.

**Changes:**
*   `world/life/Reincarnation`: escapes from a lost death fight, merit, the insight offer and its faster levels, the Dao Heart carried, legacy sites and their looting, merit-improved options.
*   `world/event/NpcTicks`: NPC ages and levels, yearly ticks (growth, old age, danger), news of deaths that matter. `Npc` gains born day, level, alive and died day; new NPCs are born with them.
*   `CharacterSheet`: insight fields, escapes used, the old-age warning. `WorldState`: insight, its offer, the Dao Heart to carry, legacies, the last ticked year. `Cultivation`: insight levels in branch spending and points.
*   Death fights: `death` on event fights and `OpenFight`; no flee or auto-battle; content marks Gao's hall and the recruiter's insult, and adds `t1.demonic_ambush`.
*   Service and API: death with a cause; a lost death fight escapes or ends the life; ticks and news after every action and across the 16 years; the old-age warning; legacy sites found while exploring; `insight` on startLife; `pastLife` in the world view; NPC age, realm and death in People; `death` in the fight view. Content version 0.8.
*   `Rng`: the seed is scrambled (SplitMix64's finaliser); neighbouring seeds gave nearly the same first roll.
*   Tests: `ReincarnationTest` (6), an API test of death by old age and the next life; the bots fight death fights by hand. The progression simulation re-run.
*   Docs: `api.md`, `07-death-and-reincarnation.md`, `15-npcs.md`, `19-build-plan.md`, `26-pacing.md`.

---

## 2026-11-15 11:00:00

**Task:** Xianxia milestone 7: the narrator, and measuring what it costs.

**Changes:**
*   `V36__xx_narration.sql`: `dt_xx_scene.narration`; `dt_xx_ai_usage` (world and scene, ON DELETE SET NULL). Entity, DTO, mapper and repository for the usage table; `narration` on the scene entity, DTO and mapper.
*   ng: `AiService.write(role, system, user)` (game mode's provider and fast model, for other games' own prompts); `AiUsageTracker.takeCalls()` and a public `Call` record with its cost. The ng test stub implements `write`.
*   `world/narrate/Narrator`: which scenes are narrated, the system prompt (rules and voice), the scene prompt (character, region, NPCs and facts, context, setup, the exact result), fights inside events.
*   Service and API: `POST /xianxia/worlds/narrate`, `GET /xianxia/worlds/usage`; scenes carry `narratable` and `narrated`; choice results keep their roles and whether they start a fight; deleting a world keeps its usage rows.
*   Tests: `NarratorTest` (4), a narrator API test with a mocked AI, and `NarratorLiveTest` (real model, only with `-Dxianxia.narrate.live=true`; two runs of 12 scenes, about $0.004 each).
*   Docs: `api.md`, `13-events-and-narrator.md`, `16-save-and-data.md`, `19-build-plan.md`.

---

## 2026-11-15 08:00:00

**Task:** Xianxia milestone 3: the progression simulation, and the two rule changes it led to.

**Changes:**
*   `ProgressionSimulationTest` (runs only with `-Dxianxia.sim=true`): bots (hermit, explorer, good player) play lives from the 3 first-life starts through the real service on a scratch database (`xianxia_sim`) and write `target/xianxia-sim/progression.md`.
*   `Cultivation.breakthrough`: a failed heart demon check costs 1 Dao Heart only when the breakthrough also fails.
*   `Items`: a pill gives half as much per tier below your realm.
*   Docs: `26-pacing.md` (the simulation, its first results and the changes), `06-progression.md`, `09-items-and-equipment.md`, `19-build-plan.md`.

---

## 2026-11-15 05:00:00

**Task:** Xianxia milestone 6, part 2: sects with ranks, contribution, missions and treasuries.

**Changes:**
*   `sects.json`: the Green Reed and Jade Spring sects (teaches, cave, treasury, mission board). `events/jade_spring_valley.json`: the Jade Spring trial.
*   `world/sect/Sects`: ranks and promotion, the treasury (contribution prices, rank locks, volume 1 free), missions (take, hunt kills, gather hand-in, deliver on arrival, guard duty, deadlines).
*   `CharacterSheet`: sect rank, contribution, missions. `Cultivation.breakthrough` takes place and protector bonuses. Events: `sectRank` on `joinSect`.
*   Service and API: TAKE_MISSION, HAND_IN, GUARD_DUTY, TREASURY_BUY, PROMOTE; meditation ×1.5 and breakthroughs +5% (+5% protector from inner) at the sect; hunts count after won fights, deliveries on arrival, deadlines checked every action; `sectView` in the character view. Content version 0.7.
*   Tests: `SectsTest` (5), a sect API test.
*   Docs: `api.md`, `11-sects-and-factions.md`, `27-sect-missions.md`, `19-build-plan.md` (milestone 6 done).

---

## 2026-11-15 02:00:00

**Task:** Xianxia milestone 6, part 1: items, prices, shops, pills outside fights and gear.

**Changes:**
*   `items.json` (tier 1-2 items, every breakthrough item, every material and story item the game hands out), `shops.json` (6 shops in 4 regions). Origin items renamed to catalog ids.
*   `world/item/`: `ItemCatalog`, `ShopCatalog`, `Items` (prices, use: cultivation, healing and cleansing pills with tolerance and impurities; equip and unequip; gear values from a per-tier reference).
*   `Profile.withGear`; fights take the player's gear (`OpenFight` keeps it). `Cultivation`: impurities slow speed by 1% each and meditation purges 1 per day.
*   `CharacterSheet`: `equipped`, `pillUses`. Service and API: BUY, SELL, USE, EQUIP, UNEQUIP; shops in the region view; inventory and equipped in the character view. Content version 0.6.
*   Tests: `ItemsTest` (7), a shop API test; the breakthrough test gets more attempts (a run of failed heart demon checks can drag it out).
*   Docs: `api.md`, `09-items-and-equipment.md`, `17-economy.md` (As built).

---

## 2026-11-14 23:00:00

**Task:** Xianxia milestone 5 (most of it): events with choices and checks, named NPCs with facts, the tier 1 event pack, origin openings and First Steps.

**Changes:**
*   `world/event/`: `EventDef` (templates, conditions, choices, checks, outcomes), `EventCatalog` (loads `events/index.json`, checks references), `Events` (eligibility, roles, checks, outcomes, follow-ups), `OpenEvent`, `Npc`, `Names`.
*   Content: `events/` (openings, First Steps, Stonebrook, Riverbend, Misty Pine, Old Iron Mine, the Red Ore chain, shared tier 1), `names.json`.
*   `CharacterSheet`: life flags, counters, standing, events seen, follow-ups. `WorldState`: the open event, named NPCs. `OpenFight`: the event behind a fight, and `hurt`. `Fighter.loseHpShare`.
*   `Encounters`: `openGroup` for event fights; a player below a template's range meets a smaller, lower group.
*   Service and API: `CHOOSE`, exploring opens events and due follow-ups, an opening event at the start of every life, event fights' win/lose/flee outcomes, `event` in the world view, `GET /xianxia/worlds/people`. Content version 0.5. `PlainText` fixes.
*   Tests: `EventsTest` (8); the API tests answer events and clear worlds before each test, plus an events test.
*   Docs: `api.md`, `13`, `15`, `19`, `22`, `23`, `28` (As built sections).

---

## 2026-11-14 19:00:00

**Task:** Xianxia milestone 4: the tier 1–2 map, exploring, travel, and fights through the API.

**Changes:**
*   `regions.json`: the 7 tier 1–2 regions (encounter weights, fights, materials) and their roads. `bestiary.json`: the tier 1–2 enemy templates.
*   `skills.json`: monster skills Charge, Venom Fang, Web Spit, Screech, Coil.
*   `world/explore/`: `RegionCatalog`, `Bestiary`, `OpenFight` (kept in the world state), `Encounters` (rolls, spawning to the threat budget, the player's build and skills, the battle by replay, the aftermath).
*   `Cultivation.gain`: cultivation without calendar time. `ProfileCalculator.compute(build, content, adjust)`: stats adjusted before derived values. `Fighter.statusStacks()`, `fled()`. `Move.payWithHp` optional in JSON.
*   Service and API: actions EXPLORE, TRAVEL, FIGHT, AUTO_FIGHT; other actions refused while a fight is open; `region` and `fight` in the world view; `GET /xianxia/worlds/map`. `PlainText`: explore, travel and fight lines. Content version 0.4.
*   Tests: `EncountersTest` (6), and an API test that explores, fights and travels.
*   Docs: `api.md`, `16-save-and-data.md`, `19-build-plan.md`, `22-bestiary.md` (As built).

---

## 2026-11-14 16:00:00

**Task:** Note the first xianxia UI screens (built in ng-ui) in the build plan.

**Changes:**
*   `docs/games/xianxia/19-build-plan.md`: Worlds, Starting options, Main and Character marked done.

---

## 2026-11-14 14:00:00

**Task:** Xianxia milestone 1, the replay controller (fights through the API stop for the player's choices and resume by replay); decide where the UI lives.

**Changes:**
*   `battle/engine/Move.java`: a stored player move (SKILL, BASIC, GUARD, FLEE, END, PLAN, AUTO), targets by fighter index.
*   `battle/engine/ReplayController.java`: hands out recorded moves; throws `AwaitingInput` when they run out; AUTO turns go to a fallback AI.
*   `Battle.play()` and `Battle.Progress`: finished with a result, or waiting for the player with the current state.
*   `ReplayTest` (5 tests): one-move-at-a-time replay matches the original fight exactly.
*   Docs: `16-save-and-data.md` (replay as built, and why), `18-ui-screens.md` (UI lives in ng-ui at `/xianxia`), `19-build-plan.md` (UI built screen by screen as milestones land).

---

## 2026-11-14 12:30:00

**Task:** Close the first-hour open questions with the suggested answers; build milestone 2 (a life that cultivates).

**Changes:**
*   `V35__xx_worlds.sql`: `dt_xx_world`, `dt_xx_life`, `dt_xx_scene`.
*   `games/xianxia/entity|dto|mapper|repository`: `DtXxWorld`, `DtXxLife`, `DtXxScene` in the project style.
*   `games/xianxia/world/life/`: `Cultivation` (layer costs, meditation in cycles with calendar days per realm, major breakthroughs with the heart demon check and Qi deviation, injuries, branch points and caps, stats through `ProfileCalculator`, lifespan), `CharacterSheet`, `WorldState`, `StartingOptions` (first-life starts and rolled options), `OriginCatalog`, `RootGrade`, `Constitution`, `Injury`. `world/narrate/PlainText`: scene lines and the Decline calendar.
*   `resources/games/xianxia/origins.json`: the 9 origins and the 3 first-life starts.
*   `XianxiaWorldService` and `XianxiaWorldController` (`/xianxia/worlds/list|create|get|delete|startLife|act|scenes`), per user, max 3 worlds.
*   Tests: `CultivationTest` (14), `XianxiaWorldApiIntegrationTest` (3: a life to realm 2 through the API, refusals, ownership and delete). Full suite passes.
*   Docs: `api.md` (new), `06-progression.md` (breakthrough details as built), `16-save-and-data.md`, `19-build-plan.md`, `26-pacing.md`, `28-first-hour.md`, `docs/README.md`.

---

## 2026-11-14 11:30:00

**Task:** Close the sect missions open questions with the suggested answers; design the first hour.

**Changes:**
*   `docs/games/xianxia/27-sect-missions.md`: decided: player Elders run a board later, unseen war events listed, same templates for clans, guild and temples.
*   `docs/games/xianxia/28-first-hour.md`: the prologue, 3 fixed first-life starts, the 8-step First Steps chain with times, the first manual per start, 9 origin openings, hint chips and the codex, Paths ahead soft goals, the first breakthrough with an origin heart demon and the first Thread dream, playtest measures.
*   `19-build-plan.md`, `00-overview.md`: updated.

---

## 2026-11-14 11:00:00

**Task:** Close the pacing open questions with the suggested answers; design sect missions and wars.

**Changes:**
*   `docs/games/xianxia/26-pacing.md`: decided: yearly world tick, per 10 years in long seclusion; realm 1 stays 45–60 minutes; progression simulation planned.
*   `docs/games/xianxia/27-sect-missions.md`: the mission board, 10 mission types with deadlines and rewards, duty periods and seclusion leave per rank, treasury prices in contribution, sect wars (causes, war events, war score, results), the Green Reed and Jade Spring sects with people, boards and treasuries.
*   `11-sects-and-factions.md`: companion stances, mission quotas, decided list.
*   `19-build-plan.md`, `00-overview.md`: updated.

---

## 2026-11-14 10:30:00

**Task:** Close the player choices open questions with the suggested answers; design pacing.

**Changes:**
*   `docs/games/xianxia/26-pacing.md`: a day of meditation becomes a cultivation cycle (20 to 2,700 calendar days by realm), pills and fight rewards skip calendar time, tighter lifespans (100 to 4,000), ages for a wild meditator, a hermit and a good player, real play time targets, progress gates, outgrowing regions, the yearly world tick and seclusion summaries.
*   `06-progression.md`, `07-death-and-reincarnation.md`, `17-economy.md`: cycles, the new lifespans, the world tick.
*   `25-player-choices.md`: decided: fast auto-battle, a Qi condition in plans, respec items stay.
*   `00-overview.md`: doc index.

---

## 2026-11-14 10:00:00

**Task:** Close the item catalog open questions with the suggested answers; design player choices.

**Changes:**
*   `docs/games/xianxia/24-item-catalog.md`, `09-items-and-equipment.md`: decided: concealment fools the fight read unless the enemy has more Divine Sense; gear doesn't wear out.
*   `docs/games/xianxia/25-player-choices.md`: automatic stat focus with banking, manual branch points with an optional auto rule, forks always asked, rare respec items, 3 loadout presets and a Prepare step, the reaction plan builder (5 rules, AP reserve) and 5 templates, auto-battle limits, companion stances, long actions and what stops them.
*   `18-ui-screens.md`, `00-overview.md`: updated.

---

## 2026-11-14 09:30:00

**Task:** Close the content pack open questions with the suggested answers; write the tier 1–2 item catalog.

**Changes:**
*   `docs/games/xianxia/24-item-catalog.md`: tier material words, 13 weapon and focus bases, 3 armour bases, 5 accessory bases and carry limits, cultivation pills, breakthrough items for every realm on both roots, healing and combat pills, talismans, formation flags, 20 materials, origin items, shop stock per location, basic recipes for the 4 crafting branches, 5 named items, the content pack placeholder mapping.
*   `23-tier1-content.md`: decided list (Lan Kingdom stays background).
*   `11-sects-and-factions.md`: 3 manual pages make a volume.
*   `00-overview.md`, `19-build-plan.md`: updated.

---

## 2026-11-14 09:00:00

**Task:** Close the bestiary open questions with the suggested answers; write the tier 1 content pack.

**Changes:**
*   `docs/games/xianxia/22-bestiary.md`: decided: order 4+ beasts as companions only through Beast Taming, Petty Bandits use Fist for now, fled bosses return stronger.
*   `docs/games/xianxia/23-tier1-content.md`: locations and encounter tables for the 4 tier 1 regions, 40 region events, 6 shared events, the 5-step Red Ore chain, a lore-drip table.
*   `12-world-map.md`, `19-build-plan.md`, `00-overview.md`: updated.

---

## 2026-11-14 08:30:00

**Task:** Close the AI discovery open questions with the suggested answers; design the bestiary.

**Changes:**
*   `docs/games/xianxia/21-ai-discovery.md`: decided: no AI-made sign, three map zoom levels, far regions pay more, 2,000 places per world.
*   `docs/games/xianxia/18-ui-screens.md`: map zoom levels, fog, sea voyage.
*   `docs/games/xianxia/22-bestiary.md`: enemy kinds, beast orders (order 4 speaks, 5 takes human form), the template format, 11 new monster skills, 12 beasts, 8 people, 3 mindless templates for tiers 1–2, elite tags, 4 bosses (Bandit Chief Hu, Overseer Gao, Mother of Shadows, Elder Ape), drop tables, engine work list.
*   `00-overview.md`: doc index.

---

## 2026-11-14 08:00:00

**Task:** AI discovery decisions: the map is infinite, generated sects change between lives, the AI writes whole events later, 5 starting uncharted slots.

**Changes:**
*   `docs/games/xianxia/21-ai-discovery.md`: the infinite frontier (each generated region opens 1–3 slots, tier drift clamped to 1–6, continent size budgets and coasts, dead ends), unlimited continents, generated sects over time, AI-written events, a decided list.
*   `12-world-map.md`, `00-overview.md`: updated.

---

## 2026-11-14 07:30:00

**Task:** Design AI discovery (the user's idea): exploring can find AI-made places, sects, regions and continents.

**Changes:**
*   `docs/games/xianxia/21-ai-discovery.md`: the engine rolls a skeleton (tier, tables, branches, slots), the AI writes a card (names, history, hook), a validator and a fallback pool; uncharted map slots, continent templates, guardrails, cost limits, the `dt_xx_place` table and a build order.
*   `00-overview.md`, `12-world-map.md`, `13-events-and-narrator.md`: links to it.

---

## 2026-11-14 07:00:00

**Task:** Design the setting and tone doc (tone modelled on Renegade Immortal, with original names and lore).

**Changes:**
*   `docs/games/xianxia/20-setting-and-tone.md`: the Broken Sky Continent, a history timeline (the Sky War, the Decline, the Last Ascension), how cultivation is seen, 7 tone pillars, the Wheel of Samsara and the Unbroken Thread (why the player remembers), social rules, narrator voice with sample passages, name patterns and a glossary.
*   `docs/games/xianxia/00-overview.md`: doc index.

---

## 2026-11-14 06:00:00

**Task:** Engine work: put Water and Wood into the battle engine and simulation.

**Changes:**
*   `content/StatusType.java`: Wet, Entangled (2 rounds by default) and Slow (control, −1 AP); statuses can have a default length.
*   `engine/Fighter.java`: Wet lowers control resistance by 20 points.
*   `engine/Battle.java`: Shock (Lightning on Wet: Paralyze), Quench (Fire dries Wet), Wildfire (Fire on Entangled spreads Burn); Entangled can't dodge or flee; Slow and Riptide; Water's Slow always lands on Wet; Tide, Spring's shield, healing-done bonus, Whirlpool, Thorn aura, Iron Thorns, Bramble Armour, Strangling Vines, Rebirth Seed; zones use their skill's name and element; non-control statuses with a chance now roll it; element hybrids apply Wet and Entangled. **Bug fix:** a dodged hit no longer applies its skill's statuses.
*   `engine/DamageCalculator.java`: Water Monarch (Wet enemies deal −10%).
*   `sim/ScoringAi.java`: values for Wet, Entangled and Slow.
*   `skills.json`, `rewards.json`, `branches.json`: every Water and Wood skill and reward to Lv 60; their stat splits from the branch files.
*   `sim/builds.json`: Water and Wood builds at realms 1, 3 and 6.
*   `BattleEngineTest.java`: Shock, Water Slow on Wet, Wildfire, Entangled can't dodge, dodged hits carry no status.
*   `docs/games/xianxia/branches/water.md`: Tidal Wave 80% (Tide 100%), Great Flood 170% (200% at Lv 56), Lv 46 Whirlpool 140% (was Water Bullet hits twice), Water Monarch +15% water damage.
*   `docs/games/xianxia/05-combat.md`, `19-build-plan.md`: the dodge rule, backlog items 5 and 6, engine status.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (35). Simulation, 200 fights per matchup: power index Water 1.05 / 0.95 / 0.80 and Wood 0.97 / 0.90 / 0.88 at realms 1 / 3 / 6.

---

## 2026-11-14 04:30:00

**Task:** Branch content: write the Beast Taming, Illusion and Sound branch files (all 30 branches now written).

**Changes:**
*   `docs/games/xianxia/branches/beast-taming.md`, `illusion.md`, `sound.md`: new, every level to Lv 60 with both forks and Fork 2 (spirit beast, mind statuses, songs).
*   `docs/games/xianxia/04-skills.md`: mind statuses; branch table rows.
*   `docs/games/xianxia/01-paths-and-branches.md`, `19-build-plan.md`: all 30 branches written; hybrid files and engine work are what remain.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 03:50:00

**Task:** Branch content: write the Talisman, Formation, Alchemy and Artifact Refining branch files.

**Changes:**
*   `docs/games/xianxia/branches/talisman.md`, `formation.md`, `alchemy.md`, `artifact-refining.md`: new, every level to Lv 60 with both forks and Fork 2 (talisman uses per fight, arrays, combat pills, puppets).
*   `docs/games/xianxia/04-skills.md`: branch table rows.
*   `docs/games/xianxia/10-crafting.md`: puppet question settled by the Artifact Refining file.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 03:10:00

**Task:** Branch content: write the Hidden Weapons, Shield, Bloodline and Staff branch files (all 11 Body branches now written).

**Changes:**
*   `docs/games/xianxia/branches/hidden-weapons.md`, `shield.md`, `bloodline.md`, `staff.md`: new, every level to Lv 60 with both forks and Fork 2.
*   `docs/games/xianxia/04-skills.md`: Poison status; branch table rows.
*   `docs/games/xianxia/01-paths-and-branches.md`, `19-build-plan.md`: branch lists; branches not yet in the engine.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 02:30:00

**Task:** Branch content: write the Saber, Spear, Archery and Shadow branch files.

**Changes:**
*   `docs/games/xianxia/branches/saber.md`, `spear.md`, `archery.md`, `shadow.md`: new, every level to Lv 60 with both forks and Fork 2.
*   `docs/games/xianxia/02-stats.md`: Saber and Spear attack with Physical (open question settled).
*   `docs/games/xianxia/04-skills.md`: branch table rows.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 01:50:00

**Task:** Branch content: write the Metal, Earth, Ice, Wind, Light and Dark branch files.

**Changes:**
*   `docs/games/xianxia/branches/metal.md`, `earth.md`, `ice.md`, `wind.md`, `light.md`, `dark.md`: new, every level to Lv 60 with both forks and Fork 2.
*   `docs/games/xianxia/04-skills.md`: Chill, Frozen, Blind and Corrosion statuses; branch table rows.
*   `docs/games/xianxia/05-combat.md`: Shatter reaction with Ice.
*   `docs/games/xianxia/01-paths-and-branches.md`, `19-build-plan.md`: branch lists; element branches not yet in the engine listed.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 01:10:00

**Task:** Branch content: write the Water and Wood branch files.

**Changes:**
*   `docs/games/xianxia/branches/water.md`: new. Wet and Slow, healing; forks Tide / Spring, Fork 2, every level to Lv 60.
*   `docs/games/xianxia/branches/wood.md`: new. Entangle, life drain, regeneration; forks Verdant / Thorn, Fork 2, every level to Lv 60.
*   `docs/games/xianxia/04-skills.md`, `05-combat.md`: Slow, Wet and Entangled statuses; Shock, Quench and Wildfire reactions.
*   `docs/games/xianxia/01-paths-and-branches.md`, `19-build-plan.md`: the 7 first branches already had Fork 2 and Lv 50 titles (stale lines removed); branch list updated.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 00:35:00

**Task:** Write the build plan.

**Changes:**
*   `docs/games/xianxia/19-build-plan.md`: new. Where the project stands; 10 milestones (battle ready for play, a life that cultivates, a progression simulation, map and fights, events and NPCs, items and sects, the narrator, death and reincarnation, crafting and the Sunken Palace, the whole first continent) with done-when checks; the first playable slice; content still to write; rules while building.
*   `docs/games/xianxia/00-overview.md`: index row.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-14 00:15:00

**Task:** Write the UI screens doc.

**Changes:**
*   `docs/games/xianxia/18-ui-screens.md`: new. 15 screens (worlds, starting options, main, event, fight, map, character, skills, inventory, crafting, shop, sect, people, chronicle, secret realm) with what each shows and does; UI rules (show numbers, short big numbers, one open thing at a time, narration after the result, death screen).
*   `docs/games/xianxia/00-overview.md`: index row.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 23:55:00

**Task:** Write the economy doc.

**Changes:**
*   `docs/games/xianxia/17-economy.md`: new. Prices anchored on a day of cultivation, D(L) = 2 × 1.2^(L − 1) Low stones (also the stones absorbed per day); item prices by tier's middle layer and grade multipliers; services (rent, binding, teleport, guards, healers); income per source; the stones-versus-cultivation trade-off.
*   `docs/games/xianxia/09-items-and-equipment.md`, `12-world-map.md`, `15-npcs.md`: binding, teleport and guard costs now come from the economy doc.
*   `docs/games/xianxia/10-crafting.md`, `00-overview.md`: links, index row, settled open question removed.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 23:30:00

**Task:** Write the saves, data and API doc.

**Changes:**
*   `docs/games/xianxia/16-save-and-data.md`: new. One save per world, autosave per action, no undo, 3 worlds per user; what is stored as rows and as JSON; draft tables (`dt_xx_world`, `dt_xx_life`, `dt_xx_npc`, `dt_xx_npc_fact`, `dt_xx_fight`, `dt_xx_scene`, `dt_xx_ai_usage`); fights restored by seed and action replay; content files; the `world/` code layout; the API outline.
*   `docs/games/xianxia/00-overview.md`: index row, settled open question removed.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 23:05:00

**Task:** Write the NPCs doc.

**Changes:**
*   `docs/games/xianxia/15-npcs.md`: new. Unnamed and named NPCs (cap about 300 per world); generation with the player's rules (role, realms by tier, branches from faction lists, focus, gear, pinyin names, age, traits, goal); 10 personality traits; the NPC card with affinity and facts; monthly off-screen growth and yearly ticks between lives; 2–4 rivals who grow toward the player; companion strength 1–3 layers below.
*   `docs/games/xianxia/13-events-and-narrator.md`, `14-secret-realms.md`: links point at `15-npcs.md`.
*   `docs/games/xianxia/00-overview.md`, `11-sects-and-factions.md`: index row; companion strength settled.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 22:40:00

**Task:** Write the secret realms doc.

**Changes:**
*   `docs/games/xianxia/14-secret-realms.md`: new. Schedule, realm cap seal, entry tokens, companions; 5 zones of nodes (fight, treasure, trial, rival, rest, exit) with day costs; trials (heart, insight stele, body, sword or element); 3–6 rival parties racing through the zones; losing inside; the heart's boss and one inheritance per opening; the Sunken Palace's zones; later realms.
*   `docs/games/xianxia/00-overview.md`, `12-world-map.md`: links.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 22:15:00

**Task:** Write the events and narrator doc.

**Changes:**
*   `docs/games/xianxia/13-events-and-narrator.md`: new. Menu input only; JSON event templates (tags, conditions, weight, roles, summary, choices with checks and outcomes, chains); stat-share check formula; event counts per region; AI called only for scenes that matter; narrator inputs and a 2–4k token target; same model setup as ng game mode; narrator rules; NPC facts written by the engine, no AI extractor.
*   `docs/games/xianxia/00-overview.md`: links, index row, settled open questions removed.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 21:45:00

**Task:** Write the world map doc for the first continent.

**Changes:**
*   `docs/games/xianxia/12-world-map.md`: new. A graph of 14 regions (tiers 1–6) with 17 roads of 1–5 days and 3 teleport arrays; each region's locations, controller, encounters and materials; starting regions by origin; 10 factions with what they take and teach; region data for the engine; the Sunken Palace secret realm (every 7 years, realm 3 and below); how the map changes.
*   `docs/games/xianxia/00-overview.md`: links, index row, settled open question removed.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 21:15:00

**Task:** Write the xianxia overview doc (format, core loop, world, exploring, secret realms, goals).

**Changes:**
*   `docs/games/xianxia/00-overview.md`: new. Web game in Mythrift with game code `xianxia`; the rules engine decides and the AI only narrates; the action loop with days per action; a map of regions with danger tiers 1–6, nothing locked; exploring encounters; timed secret realms; no fixed ending, Ascension as a life's victory; an index of the design docs.
*   `docs/README.md`: xianxia row in the Games table.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 20:45:00

**Task:** Write the sects, factions and companions doc.

**Changes:**
*   `docs/games/xianxia/11-sects-and-factions.md`: new. Faction types; entrance trials, ranks (outer, inner, core, elder by realm and contribution), leaving and betrayal; contribution sources and the treasury; what a sect gives and asks; branches need a manual, one volume per realm; standing (−100 to +100) and karma (righteous to demonic); up to 2 AI companions with orders (Attack, Defend, Protect); bosses are party fights.
*   `docs/games/xianxia/01-paths-and-branches.md`: branches need a manual.
*   `docs/games/xianxia/05-combat.md`: backlog item 4 decided (bosses are party fights).
*   `docs/games/xianxia/08-origins-and-roots.md`: clan manual starts a branch.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 20:15:00

**Task:** Write the crafting doc.

**Changes:**
*   `docs/games/xianxia/10-crafting.md`: new. Alchemy, Artifact Refining, Talisman and Formation craft their own items; branch level sets the highest tier; basic recipes per tier, better ones found; materials by tier (beast cores from beasts); quality roll 1–100 + score (level within tier, lower tiers, Comprehension share, tool and material grade) with failure, Low to Peak bands and bad failures; crafted items pick 1 of 3 bonuses, self-made pills leave 1 less impurity; crafting days; own creation for Craft attack; selling and commissions.
*   `docs/games/xianxia/01-paths-and-branches.md`, `02-stats.md`, `09-items-and-equipment.md`: links.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 19:45:00

**Task:** Write the items and equipment doc.

**Changes:**
*   `docs/games/xianxia/09-items-and-equipment.md`: new. Tiers 1–6 matching realms with Low/Mid/High/Peak grades; no gear above your highest realm, pills above it add impurities or risk Qi deviation; 4 slots (weapon or focus, robe or armour, 2 accessories), artifacts limited by artifact control; base values (High grade about +12% attack or defense at layer 5 of the realm) and 1–2 small bonuses, a full set about +25% power; soul-binding and grade upgrades; consumables with 3 items per fight; spirit stone money (1 / 100 / 10,000) and item sources.
*   `docs/games/xianxia/02-stats.md`, `04-skills.md`, `05-combat.md`, `06-progression.md`: links and the 3-per-fight limit.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 19:15:00

**Task:** Write the origins and roots doc.

**Changes:**
*   `docs/games/xianxia/08-origins-and-roots.md`: new. Spirit roots (0–5 elements; Heavenly ×1.5, Earth ×1.2, Human ×1.0, Mixed ×0.7 Qi cultivation; no root can't cultivate Qi), element odds, element branches cap at Lv 30 without the matching root; Body constitutions (Ordinary, Strong ×1.2, Rare ×1.5 with a small perk); 9 origins (+4 stat points, starting root, place, item); root-changing treasures; sects recruit by root quality.
*   `docs/games/xianxia/01-paths-and-branches.md`, `02-stats.md`, `03-realms-and-levels.md`: the root cap replaces "levels faster" and the Lv 40 placeholder; origin bonuses link; settled open questions removed.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 18:45:00

**Task:** Write the death and reincarnation doc.

**Changes:**
*   `docs/games/xianxia/07-death-and-reincarnation.md`: new. One life is one run; death from lost death fights or old age; escapes (Nascent Soul Escape, Undying Body, talismans, guaranteed flee) all cost a Crippling injury and the layer's progress; past-life insight (one Lv 20+ branch gains 1 extra level per 2 points until half its old level), 25% of Dao Heart, codex memories; 16 years pass, legacy sites, past-life enemies; 3 starting options improved by past-life merit; minimal day-based time system.
*   `docs/games/xianxia/roots/body-refining.md`: Lv 31 gains Undying Body.
*   `docs/games/xianxia/roots/qi-refining.md`, `06-progression.md`, `03-realms-and-levels.md`, `02-stats.md`: links and settled open questions.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 18:15:00

**Task:** Write the progression doc (cultivation sources, cost per layer, breakthroughs, defeat and injuries).

**Changes:**
*   `docs/games/xianxia/06-progression.md`: new. Meditation baseline (25 × 1.15^(layer − 1) per day, place multipliers), spirit stones, pills with impurities and tolerance, fight cultivation scaled by threat, treasures; layer cost 100 × 1.2^(layer − 1), ×3 on breakthrough layers; breakthrough chance parts and failure results; Light/Heavy/Crippling injuries and defeat losses; death only in death fights; placeholder lifespans.
*   `docs/games/xianxia/03-realms-and-levels.md`: layer cost growth 20% (was 15%), dual cultivator about Qi 56 + Body 56, links to the progression doc.
*   `docs/games/xianxia/05-combat.md`, `02-stats.md`: link to the injury and lifespan rules.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 17:45:00

**Task:** Save the remaining balance issues for later.

**Changes:**
*   `docs/games/xianxia/05-combat.md`: new Balance backlog section (Sword and Spirit Sword weak, Ghost weak at realm 6, Iron Body and dual-build draws, boss beats solo builds).
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-13 17:30:00

**Task:** Structural balance pass: Protective Qi regeneration, Agility AP breakpoints, a damage source for tanks.

**Changes:**
*   `engine/Battle.java`: Protective Qi regains 5% of its maximum per turn (was 10%); Vengeance: hits taken store a share of their damage (max 50% of max HP), released by the next Iron Body skill, counter, thorns, burst or Basic Strike as extra raw damage.
*   `engine/Fighter.java`, `content/Passive.java`: `vengeance` state and the `VENGEANCE` passive.
*   `rewards.json`: Iron Body Lv 10 perk gains Vengeance 50%; Heaven's Wrath Lightning Bolt 160% at Lv 24 and 180% at Lv 46 (were 170% / 200%).
*   Agility AP breakpoints were tried at 15% / 30% / 45% share: it cost Sword an AP and didn't touch Lightning, so they stay at 10% / 25% / 40%.
*   `docs/games/xianxia/02-stats.md`, `branches/iron-body.md`, `branches/lightning.md`: the same values.
*   `BattleEngineTest.java`: Heaven's Wrath bolt 160%.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (30). Full simulation, 200 fights per matchup: power index spread realm 3 0.71–1.58 (was 0.61–2.47), realm 6 0.66–1.63; Lightning realm 6 duels 71% (was 78%). Still off: Sword and Spirit Sword (22–39% duels), Ghost at realm 6 (20%), Iron Body and the dual build still draw 20% at realm 6, and every build except the dual one loses to the boss.

---

## 2026-11-13 16:30:00

**Task:** Branch tuning pass from the power report (Iron Body stalling, Lightning damage, Body builds without barrier regeneration, Ghost summons).

**Changes:**
*   `skills.json`: Stone Stance heals 2% per AP (was 5%).
*   `rewards.json`: Iron Body Lv 10 perk: Iron Body skills +40%, counters +40% (was +20%); Mountain Lv 24 Stone Stance heals 3% per AP (was 8%). Lightning Lv 10 perk loses +10% lightning damage; Heaven's Wrath single-target bonus +20% (was +30%). Ghost Lv 10 soul skills +20%. Fist Lv 10 perk: Fist skills +20%.
*   `content/ProfileCalculator.java`: Body Refining regeneration 0.1 points per layer (was 0.05). `engine/Battle.java`: summon HP counts a quarter of Protective Qi (was half).
*   `docs/games/xianxia/branches/iron-body.md`, `fist-arts.md`, `ghost.md`, `lightning.md`, `roots/body-refining.md`: the same values.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (30). Full simulation, 200 fights per matchup. Realm 3 duel averages 14–75%, power index 0.61–2.47; realm 6 17–78%, power index 0.53–1.68. Still off: Iron Body, Ghost and the dual build stall at realm 6 (14–16 turns to fall, about half the typical damage, 19–30% draws); Lightning tops realm 6 (78%, 4.5M per turn); Sword, Fist and Spirit Sword fall in 3–4 turns at realm 6; Blood weak at realm 3 (14%).

---

## 2026-11-13 15:30:00

**Task:** Add a damage-per-turn ("Power") section to the xianxia simulation report.

**Changes:**
*   `sim/Simulation.java`: "Power (from duels)" table per realm: damage per own turn, effective HP, damage taken per enemy turn (net of healing and Protective Qi regeneration, hits on summons excluded), turns to fall (capped at the 30-round limit), power index against the realm's geometric mean, draw rate; short number format (1.2k, 3.4M).
*   `engine/Fighter.java`, `engine/Battle.java`: per-fighter damage taken and recovery (healing, Protective Qi regeneration); `turns()`, `barrierMax()` getters.
*   `SimulationTest.java`: the report has the Power section.
*   `docs/games/xianxia/05-combat.md`: what the simulation reports.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (30). Full simulation (200 fights per matchup, about 2.7 minutes).

---

## 2026-11-13 14:30:00

**Task:** Fix Ghost (6–9% in duels).

**Changes:**
*   `engine/Battle.java`, `engine/Fighter.java`: dodge and flee compare Agility and Divine Sense **shares** instead of log2 ratios of raw stats (a stat a build never raised stays at 5 and made 85% dodge against it); Soul Tide (Souls gained each turn); Corpse Explosion uses a corpse before your own summon; summon HP = share of owner's HP + half its Protective Qi.
*   `content/ProfileCalculator.java`: Protective Qi = (Essence + Divine Sense) × 35. `content/Passive.java`: `SOULS_PER_TURN`.
*   `rewards.json`: Ghost Lv 10 perk adds +1 Soul per turn and soul skills +10%. `sim/ScoringAi.java`: Corpse Explosion without a corpse counts the summon it destroys. `sim/builds.json`: realm-6 Ghost loadout without Army of the Dead and Corpse Golem (never used).
*   `docs/games/xianxia/02-stats.md`, `05-combat.md`, `branches/ghost.md`: the same rules.
*   `BattleEngineTest.java`: Protective Qi includes Divine Sense.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (30). Simulation, 100 fights per matchup: Ghost duel averages 78% / 80% / 31% in realms 1 / 3 / 6 (were 9% / 8% / 7%); summons now 26–37% of its damage.

---

## 2026-11-13 13:30:00

**Task:** Move the xianxia engine to the power-based model and rerun the simulation.

**Changes:**
*   `model/Realms.java`: stat points per layer (7 × 1.15^(layer − 1), doubled on breakthrough layers; growth overridable with `-Dxianxia.growth`), totals, breakthrough Dao Heart.
*   `content/ProfileCalculator.java`: 3/7 of each root's points free by focus, 4/7 down the root's branch splits weighted by branch level; share-based block, crit, AP breakpoints, summon cap, control resistance.
*   `engine/DamageCalculator.java`: realm and layer suppression removed; defense def ÷ (def + 1.5 × the hit's attack value).
*   `engine/Battle.java`: `HitSpec` without realm, level and ignore-realm; initiative Agility × (1 + 0–20%); log2-ratio dodge and flee. `content/Effect.java`: `ignoreRealm` removed. `sim/ScoringAi.java`: Agility compared as a ratio.
*   `skills.json`, `rewards.json`: Heaven-Severing Sword ignores all defense; Sword Lv 56 A Intent Release ignores 50% defense; Lightning Lv 18 initiative +10% of Agility.
*   `sim/builds.json`: dual builds at equal effort (Blood Sword Qi 25 + Body 25 and Qi 55 + Body 55); new realm-6 Fire + Iron (dual) build.
*   `BattleEngineTest.java`: stat formula, point growth, same-side hybrid points, defense, layer 9 beating two layer 4s; suppression tests removed.
*   `docs/games/xianxia/05-combat.md`: simulation run time.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (30). Layer 9 vs 3 × layer 4 in mirror fights: 65–67% in realms 3 and 6 (100% in realm 1). Full simulation (200 fights per matchup, about 2 minutes): normal encounters inside 3–6 rounds in realms 3 and 6; the dual Fire + Iron build averages 51% in duels; Blood Sword 60–70%. Outliers: Ghost 7–9%, Lightning 73–88%, Iron Body can't finish bosses (30-round draws).

---

## 2026-11-13 12:30:00

**Task:** Switch the xianxia design to power-based progression (docs only; the engine follows next).

**Changes:**
*   `docs/games/xianxia/02-stats.md` (v0.4): stat points per root layer = 7 × 1.15^(layer − 1), doubled on each realm's first layer; 3/7 free, 4/7 follow the root's branch splits weighted by branch level; Dao Heart from events sized to the layer; share-based and log2 formulas for block, dodge, crit, AP breakpoints, initiative, control and mind resistance, summon cap, artifact control, ambush.
*   `docs/games/xianxia/03-realms-and-levels.md` (v0.4): cultivation cost +15% per layer; stat points by level table; dual build Qi 55 + Body 55 for the effort of Qi 60; realm suppression removed.
*   `docs/games/xianxia/05-combat.md`: no realm gap step; defense def ÷ (def + 1.5 × the hit's attack value); share-based block, dodge, crit, initiative, flee; new Encounters section (threat budget).
*   `docs/games/xianxia/01-paths-and-branches.md`, `04-skills.md`, `branches/*.md` (stat splits shape the root's points; Sword's realm-suppression rewards now ignore defense), `roots/*.md`: aligned.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only. The uncommitted engine changes from the layer-suppression experiment (layer gap, counters on the highest level, threat-budget enemies) are still in the working tree; the layer gap is removed when the engine moves to the power-based model.

---

## 2026-11-13 11:30:00

**Task:** Balance pass (option 4): Protective Qi for Qi cultivators, less Physique from Body branches, longer fights.

**Changes:**
*   `content/ProfileCalculator.java`: HP = 200 + Physique × 40 (was 100 + × 12); Protective Qi = Essence × 35 × Qi Refining's max-Qi bonus, only with Qi Refining 1+; Physical and Impact attack Physique × 2.5 (was × 3). Tuning constants can be overridden with `-Dxianxia.hpBase`, `-Dxianxia.hpPerPhysique`, `-Dxianxia.barrierPerEssence`, `-Dxianxia.defenseScale`.
*   `engine/Fighter.java`, `engine/Battle.java`, `model/Profile.java`: the Protective Qi barrier (absorbs after shields, before HP; regains 10% of its maximum per turn).
*   `engine/DamageCalculator.java`: defense removes def ÷ (def + 20 × level) (was 100 × level).
*   `branches.json`: at most 2 Physique per level: Iron Body 2 Physique, 1 Divine Sense, 1 Dao Heart; Blood 2 Physique, 2 Agility; Saber, Shield and the Monster branch likewise.
*   `BattleEngineTest.java`: expected numbers updated.
*   `docs/games/xianxia/02-stats.md`, `05-combat.md`, `branches/iron-body.md`, `branches/blood-refining.md`: the new formulas and stat splits.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** xianxia tests pass (29). Full simulation, 200 fights per matchup (about 80 s): fights are inside the targets for normal and elite groups in realms 1–3; Qi and Body builds' duel averages are now close; remaining outliers are Ghost (6–10%), Iron Body (81–89% at realms 3 and 6, wins every group), Lightning (72–82%), and normal groups that most solo builds still can't beat.

---

## 2026-11-13 10:00:00

**Task:** Move the xianxia battle engine and simulation to the new design (stats v0.3, two cultivation bases, 30-reward branches, root tracks, resistance caps) and rerun the simulation.

**Changes:**
*   `games/xianxia/battle/model/`: `Stat` (Physique, Essence, Divine Sense, Agility, Comprehension, Dao Heart; buyable and cost), `Stats`, `AttackType` (Sword Qi; physical, spell or soul defense), `Realms` (realm per root, branch points, free stat points, skill slots, realm names and display), `Build` (no overall level; `focus` weights for free stat points), `Profile` (two realms, soul defense, crit, resistances, root modifiers, passives, upgraded skills, rewards not simulated).
*   `games/xianxia/battle/content/`: `Passive`, `Reward`, `SkillPatcher` (upgrades as JSON path edits on skills), `Content` (loads `rewards.json`, validates every upgrade), `ProfileCalculator` (free stats by focus, root modifiers and breakthrough rewards, rewards per branch and fork, Dharma Avatar root skill, per-side branch points, slots by highest realm), `Effect` (HP-scaled and missing-HP damage, shield bursts, zone damage, detonate on every enemy), `BranchDef` (forks at 20 / 40, hybrid forks 25 / 20).
*   `games/xianxia/battle/engine/`: `Fighter` (rewritten; passives, resistances capped at 75%, resource caps), `DamageCalculator` (defense by type, attacker's realm and level by the skill's root, element counter passives, damage-taken passives, crit multiplier), `Battle` (Divine Sense accuracy, crit from Comprehension, regeneration, Qi regeneration and Qi costs from Qi Refining, root side damage, about 30 reward hooks), `Fighters`.
*   `games/xianxia/battle/sim/`: `ScoringAi`, `SimData`, `Simulation` (build table with cultivation, branches and rewards not simulated yet).
*   `src/main/resources/games/xianxia/`: `branches.json` (new stat gains), `skills.json` (new levels, 13 new skills, cut skills removed, `dharma_avatar`), `rewards.json` (new: the seven first-set branches), `sim/builds.json` and `sim/enemies.json` (new build format).
*   `src/test/java/.../xianxia/battle/engine/BattleEngineTest.java`: rewritten for the new model, 27 tests.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-12 20:00:00

**Task:** Write the two root tracks (cultivation bases). Design only; engine not changed yet.

**Changes:**
*   `docs/games/xianxia/roots/qi-refining.md` (new): per-layer modifiers (max Qi, Qi regeneration, spell defense, Qi-side damage, Qi costs, breakthrough chance) and six small breakthrough rewards (Qi Sense, Spiritual Sense Unfolds, Golden Core, Nascent Soul Escape, Transformed Soul, Immortal Qi). Rule: breakthrough rewards never give immunities, ignore defense or change status durations.
*   `docs/games/xianxia/roots/body-refining.md` (new): per-layer modifiers (max HP, regeneration, physical defense, Body-side damage, Bleed and Poison resistance, control resistance, breakthrough chance) and six breakthrough rewards (Tempered Flesh, Forged Bones, Washed Marrow, Dharma Avatar, Saint Blood, Immortal Body).
*   `docs/games/xianxia/01-paths-and-branches.md`, `02-stats.md`, `03-realms-and-levels.md`: point to `roots/`.
*   Permanent immunities removed: one source gives at most 60% resistance, all sources together at most 75% (new Resistances section in `02-stats.md`, rule in `01-paths-and-branches.md`). Branch rewards changed to 60% resistance: Lightning Body, Thick Blood, Phoenix, Iron Will, Iron Bones, Immovable, Unbending Blade, Sword Heart Unmoved, Mind of the Fist. Short skill windows (Golden Bell, Diamond Body, Stone Stance, Shake Off, Asura Rampage) keep their immunity.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only.

---

## 2026-11-12 19:30:00

**Task:** Split cultivation into two bases (Qi and Body), each with its own realm; roots rise by cultivating, not by points. Design only; engine not changed yet.

**Changes:**
*   `docs/games/xianxia/03-realms-and-levels.md` (v0.3, rewritten): no overall level; one cultivation pool the player directs into Qi Refining or Body Refining; Qi and Body realm names (Mortal at 0); each layer gives 1 branch point for its side and free stat points equal to the realm number; +5 branch points per major breakthrough (85 and 210 per root); skill slots 4–8 by highest realm; caps per root; breakthroughs per root with their own items and tribulations; AP from the highest realm; realm suppression by the skill's root; example builds.
*   `docs/games/xianxia/01-paths-and-branches.md` (v0.6): roots as cultivation bases; branch points per side; odd-level root rewards and the 120-point total removed.
*   `docs/games/xianxia/02-stats.md` (v0.3): free stat points (Dao Heart not buyable, Comprehension at 2); root tracks give modifiers instead of stats; lifespan waits for a time system.
*   `docs/games/xianxia/04-skills.md`: 4–8 skill slots. `05-combat.md`: AP from the highest realm, realm gap and defense by the skill's root, Sword Qi uses physical defense, root match means spiritual root.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only; searched the xianxia docs for leftovers of the old model (cultivation level, 120 points, odd levels, realm × 10).

---

## 2026-11-12 18:45:00

**Task:** Review fixes for the six first-set branches.

**Changes:**
*   `docs/games/xianxia/branches/*.md`: AP gains reworked into other effects (Sword Riding, Intent Release, Unbroken Edge, Ignite, Phoenix Wings, Phoenix Feather, Storm Body, Frenzied Tempo, Asura Rampage, Fist Lv 30 perk); Ghost starts fights with 1 Soul from Lv 4; Vajra's Golden Bell deals damage; Heaven's Wrath gets its own Lv 46 upgrade; cheat-death effects trimmed (Undying Flame, Ghost's Soul Shelter, Blood Never Dries); Sword Lv 58 gives immunity to fear.
*   `docs/games/xianxia/02-stats.md`, `04-skills.md`: Sword Qi attack value; Dao Heart per level only from will branches (option A).
*   `docs/games/xianxia/01-paths-and-branches.md`: Lv 48 element passive weakens the countering element, for every element branch.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only.

---

## 2026-11-12 18:15:00

**Task:** Write the six first-set branches in the new 30-reward pattern. Design only; engine not changed yet.

**Changes:**
*   `docs/games/xianxia/branches/sword.md`, `lightning.md`, `ghost.md`, `iron-body.md`, `blood-refining.md`, `fist-arts.md` (new): Lv 1–60 with a reward on every even level, new stat splits, Fork 1 at Lv 20, Fork 2 at Lv 40 with options per Fork 1 choice, one fork skill at Lv 42. Proposed Sword Qi attack value ((Physique + Essence) × 1.5 + weapon) for Sword. Cut or folded skills: Riposte Stance, Clear Sword Heart, Flash, Static Field, Ghost Walk, Soul Link, Iron Will Shout, Blood Transfusion, Pressure Point Strike, Breathing Rhythm.
*   `docs/games/xianxia/04-skills.md` (v0.3): branch skill tables replaced by a table pointing to `branches/`; mix check redone.
*   `docs/games/xianxia/02-stats.md`: the Physique-per-level limit also allows HP-cost branches (Blood Refining).
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only. Every realm in all seven branch files follows the x2 skill / x4, x6 upgrade / x8 passive / x0 stage pattern.

---

## 2026-11-12 17:30:00

**Task:** Rework branch progression (a reward every 2 levels, a stage every realm, 2 points per breakthrough) and write the Fire branch in full. Design only; engine not changed yet.

**Changes:**
*   `docs/games/xianxia/branches/fire.md` (new): Fire Lv 1–60 with a reward on every even level: 9 skills + capstone, 10 upgrades, 5 passives, 6 stages; Fork 1 (Inferno / Phoenix) at Lv 20, Fork 2 at Lv 40 with options per Fork 1 choice.
*   `docs/games/xianxia/01-paths-and-branches.md` (v0.5): fixed reward pattern per realm (x2 skill, x4 and x6 upgrade, x8 passive, x0 stage; realm 1 gives four skills); stages at 10/20/30/40/50/60, forks at 20 and 40; root track rewards on odd levels (to design); hybrid milestones lowered to 15/25/35 (same-side) and 15/20/30 (cross-side); Sword example moved to the new stages.
*   `docs/games/xianxia/03-realms-and-levels.md` (v0.2): 2 points per cultivation level, 120 in total (no creation or major-breakthrough bonus); stages by realm; "What 120 points buys".
*   `docs/games/xianxia/04-skills.md`: Fire skills at the new levels (Smoke Veil and Cauterize cut, Pyroclasm and Phoenix Wings added); hybrid top skills at the new hybrid levels; mix check and to-do list updated.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only. `skills.json`, `branches.json` and the simulation builds still use the old levels and 150 points.

---

## 2026-11-12 17:00:00

**Task:** Rework the xianxia stat list (design only; engine not changed yet).

**Changes:**
*   `docs/games/xianxia/02-stats.md` (v0.2): Body and Strength merged into Physique; Sense became Divine Sense with uses for every build (accuracy, detection, reading enemies, artifact control, spell and soul defense, control resistance); crit moved to Comprehension; new Dao Heart (mind resistance, heart demon, Qi deviation and tribulation checks; grows from events); spiritual root, lifespan and cultivation base listed as non-stats; new formulas for spell def, soul def, dodge, crit, control and mind resist, artifact control; branch stat tables removed pending the path rework.
*   `docs/games/xianxia/01-paths-and-branches.md`, `04-skills.md`, `05-combat.md`: old stat names in formulas updated to match.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** Docs only. The engine and `branches.json` still use the v0.1 stats until the path rework.

---

## 2026-11-12 16:30:00

**Task:** Xianxia battle simulation, steps 6–8: simulation AI, test builds and enemies, and a main class that runs every matchup and writes a report.

**Changes:**
*   `games/xianxia/battle/sim/ScoringAi.java`: plays both sides. Values every action by expected damage plus a rough worth for statuses, buffs, shields, heals and summons, minus Qi and HP costs, per AP; keeps 1 AP (2 when hurt) for reactions unless an action is clearly better; reaction plan by build (interrupt bosses, counter for Iron Body and Fist, dodge for fast builds, block).
*   `games/xianxia/battle/sim/SimData.java`, `Simulation.java`, `SimulationMain.java`: loads the test content, runs every build against every enemy group and every other build per realm, writes `target/xianxia-sim/report.md` (win rates, rounds, HP left, fight length against the targets, duel matrix, per-skill uses, damage per AP and per Qi, reactions, unused skills) and sample logs.
*   `src/main/resources/games/xianxia/sim/builds.json`: 25 builds (7 at realm 1, 9 at realms 3 and 6, including Spirit Sword and Blood Sword). `sim/enemies.json`: wolves, bandits, an elite and a boss with a charged attack, per realm.
*   `branches.json` / `skills.json`: NPC-only `monster` branch with Bite, Stomp, Rend, Howl and the charged Crushing Palm. `BranchDef.npcOnly`.
*   Engine: `Battle` records per-fighter usage (`SkillUse`, in `BattleResult.usage`), can turn logging off, and has `estimate` / `estimateBasic` for AIs. `Fighter.scaleHp` for elites and bosses, and read-only getters. `Content.mapper` / `Content.read` shared with the simulation.
*   `src/test/java/.../xianxia/battle/sim/SimulationTest.java`: every simulation build is valid; a 1-run simulation writes the report and 6 logs.
*   `docs/games/xianxia/05-combat.md`: how to run the simulation.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** `./mvnw clean test`: all 414 tests pass. Full simulation (200 fights per matchup) runs in about 11 seconds. First findings, numbers unchanged pending decisions: Basic Strike (100% of the highest attack per AP) beats most skills; fights last 1–2 rounds against targets of 3–15 (defense removes only 2–8%); normal enemy groups beat almost every solo build; Lightning wins 73–90% of duels, Ghost 11–15%.

---

## 2026-11-12 15:00:00

**Task:** Xianxia battle simulation, steps 1–5 of the plan: character model, skill data, battle engine, reactions, tests. Plain Java, no Spring; package `games.xianxia` until the game has a code name.

**Changes:**
*   `games/xianxia/battle/model/`: `Stat`, `Stats`, `AttackType`, `Element` (matchups from 05-combat), `Realms` (caps, 150 points), `Build`, `Profile`.
*   `games/xianxia/battle/content/`: `BranchDef`, `SkillDef`, `Effect` (16 effect types, so skills are data), `StatusType`, `Tag`, `Target`, `ModStat`, `Resource`, `Content` (reads the JSON), `ProfileCalculator` (build → stats and combat values, build validation).
*   `games/xianxia/battle/engine/`: `Battle` (rounds, initiative, AP and carryover, actions, damage order, reactions and reaction plans, statuses, charged skills, summons, element reactions, perks for Sword, Blood and the three hybrids), `DamageCalculator`, `Fighter`, `Fighters`, `Action`, `ReactionPlan`, `Controller`, `Rng`, `BattleResult`.
*   `src/main/resources/games/xianxia/branches.json`: all 30 branches with stat gains, 2 roots, 3 hybrids. `skills.json`: the first battle set (86 skills).
*   `src/test/java/.../xianxia/battle/engine/BattleEngineTest.java`: 21 tests (the stats doc example, points, build rules, element matchups, the damage formula, realm gap, first-round AP, ambush, carryover, replay by seed, block, dodge on area attacks, counters, Burn, Overload, Sword Intent, Spell Blade, Blood Rush, HP costs, summons, taunt).
*   `docs/games/xianxia/05-combat.md`: AP and timed effects are per fighter turn (not per round), cooldowns count turns, damage over time skips modifiers.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** `./mvnw test`: all 412 tests pass (21 new, 391 existing).

---

## 2026-11-12 12:00:00

**Task:** Design docs for a second game: a xianxia build game (code name not chosen yet; docs in `docs/games/xianxia/`). Docs only, no code.

**Changes:**
*   `docs/games/xianxia/01-paths-and-branches.md`: Qi and Body root tracks, 30 branches (10 elements, 9 other Qi, 11 Body), levels 1–60, one perk per branch with milestones and two forks, hybrids (Element Weapon template, element pairs, others; cross-side hybrids have lower milestones), crafting branches.
*   `docs/games/xianxia/02-stats.md`: six stats plus hidden Fortune, stat gains per root and branch level, combat formulas, attack value per stat.
*   `docs/games/xianxia/03-realms-and-levels.md`: 6 realms of 10 levels, level caps per realm, 150 points per run, breakthroughs, realm effects in combat.
*   `docs/games/xianxia/04-skills.md`: skills for the first battle set (Sword, Fire, Lightning, Ghost, Iron Body, Blood, Fist, three hybrids), skill types and mix rule, statuses, 8 skill slots, list of what isn't written yet.
*   `docs/games/xianxia/05-combat.md`: rounds, AP, reactions and reaction plans, attack tags, charged skills, damage order, element matchups and reactions, enemies, ending a fight, what the simulation reports.
*   `AGENT_LOG.md`: Appended log entry.

---

## 2026-11-12 07:45:00

**Task:** Fix `GameApiIntegrationTest`, which had failed 339 of 351 since sign-in was added.

**Changes:**
*   `src/test/java/com/cerouno/mythrift/games/ng/GameApiIntegrationTest.java`:
    *   New `MockMvcBuilderCustomizer` bean signs every request with a token from `JwtSecurity`, as the UI does (the 338 401s).
    *   `costsFollowTheListedPrices`: Sonnet 5.5 cache reads are $0.10 per million (the code was right; the test assumed 0.1 × input), so 100k reads + 10k writes is 35,000 micro-dollars.
*   `AGENT_LOG.md`: Appended log entry.

**Checked:** `./mvnw test`: all 391 tests pass (351 integration, 40 unit).

---

## 2026-11-12 07:20:00

**Task:** Reorganize the code and docs so more games can sit beside Novel Game (ng). Shared code goes in `core`, each game gets its own package. No behaviour changes.

**Changes:**
*   Root package renamed `com.cerouno.ng_api` → `com.cerouno.mythrift`; `NgApiApplication` → `MythriftApplication` (tests: `MythriftApplicationTests`). File paths in older log entries below use the old layout.
*   `core/` (shared): `AuthController`; `AuthService`, `EmailService` and their impls; `DtUser`, `LtRole`, `LtGeneralStatus` with their DTOs, mappers and repositories; `RequestDto`, `ResponseDto`, `LoginDto`, `ChangePasswordDto`, `ResetPasswordDto`, `LookupDataDto`; `security/`, `exception/`, `utility/`, `constant/`.
*   `games/ng/`: everything else (game mode, story mode, `engine/` including `GeminiClient` and `AiUsageTracker`, which depend on ng's tables and settings). `utility/dtoMapper` is now `mapper/`, as the naming guideline says. Tests moved to match.
*   Unchanged: URLs, table names, migrations (applied ones can't be edited), config keys.
*   `pom.xml`: artifact `template-springboot-api` → `mythrift-api`, so the jar is `target/mythrift-api-0.0.1-SNAPSHOT.jar`. `application.properties`: `spring.application.name=mythrift-api`.
*   `deploy/README.md`: new jar name; build with `clean package`, because without `clean` a dev `application-dev.properties` left in `target/classes` was packed into the server jar.
*   Docs: guidelines moved to `docs/guidelines/`; ng design docs to `docs/games/ng/`, `game_api.md` to `docs/games/ng/api.md` (header updated: sign-in is required, game mode uses Gemini). New `docs/README.md` (layout, game table, steps for adding a game). `file_naming_guidelines.md` rewritten for modules; example packages in the controller and service guidelines updated. `AGENT.md` points to the new paths (the missing `crm_context.md` reference removed).

**Checked:** `clean test`: every unit test passes. `GameApiIntegrationTest` fails 339 of 351 the same way on the previous commit (401s since sign-in was added, plus one `45000` vs `35000`), so the reorganization didn't cause it. The server jar starts from `com.cerouno.mythrift.MythriftApplication` and leaves the dev settings out.

---

## 2026-11-12 01:30:00

- A person first listed in Relationships by a description ("Spear Woman (Leader)") is renamed when the story names them, instead of getting a second entry ("Kaede (Ashwind Company Leader)")

**Changes:**

- `src/main/java/com/cerouno/ng_api/dto/custom/StoryDtos.java`: `RelationshipUpdate` has an optional `formerly`, the entry's old name.
- `src/main/java/com/cerouno/ng_api/engine/StoryPrompts.java`: The memory keeper fills `formerly` when someone listed by a description is now named.
- `src/main/java/com/cerouno/ng_api/service/implementation/StoryServiceImpl.java`: `formerly` added to the memory schema (optional). New `renameRelationship`: the described entry takes the new name; if the named person already has an entry, the described one is deleted as the duplicate. Logged.
- `AGENT_LOG.md`: Appended log entry.

## 2026-11-11 22:30:00

**Task:** Sign-in for the whole app, and deploy it as Mythrift at https://mythrift.cerouno.dev on the Contabo server, alongside the existing production apps, without disturbing them.

**Changes (ng-api):**
*   `security/ApiTokenFilter.java` (new): every request needs a valid Bearer token except `/auth/login` and `/error`; otherwise 401 "Please sign in again."
*   `security/SecurityConfiguration.java`: registers the filter; no basic auth, form login or logout.
*   `security/JwtSecurity.java`: the signing secret comes from `app.jwt.secret` (`JWT_SECRET` by default) and must be 64+ characters; the hard-coded secret is removed.
*   `security/OwnerAccountInitializer.java` (new): creates the owner account from `app.owner.email` and `app.owner.password` (12+ characters) on start-up if it doesn't exist; never changes an existing one.
*   `controller/AuthController.java`: `/auth/register` and `/auth/resetPassword` are off unless `app.auth.open-registration=true`.
*   `pom.xml`: `server` profile (`./mvnw -Pserver -DskipTests package`) leaves `application-dev.properties` out of the jar.
*   `application-dev.properties` (gitignored): local test owner `owner@mythrift.test` with a random password.
*   `deploy/` (new): `mythrift-api.service`, `nginx-mythrift.conf` (sign-in rate limit of 5 a minute, unbuffered story stream), `ecosystem.config.js` and `README.md` with every step.

**Changes (ng-ui):** see ng-ui's AGENT_LOG (NextAuth login only, token in the encrypted cookie, `proxy.ts` sign-in redirect, sign-out, Mythrift branding, PM2 config). Committed on branch `mythrift` and fast-forwarded into `master` (`ce01f20`), at the user's request.

**Server (Contabo, ssh alias `afiq`, Ubuntu 24.04, 4 cores, 7.8 GB):**
*   Read-only checks first: msaas-api (8080), gma-pdf-api (8082), three Next.js apps under PM2 (3000, 3001, 3003), nginx, MySQL 8, Netdata, CrowdSec.
*   The user ran the sudo steps: 2 GB swap (swappiness 10), database `mythrift` with user `mythrift_admin`, `/opt/mythrift-api`, the systemd unit, the nginx site and Certbot.
*   API: `/opt/mythrift-api/mythrift-api.jar`, systemd `mythrift-api`, 127.0.0.1:8083, `-Xmx512m`, `MemoryMax=1G`, profile `server`. 34 migrations applied; owner account created.
*   UI: `/var/www/mythrift-ui` (git, master), `.env` with a session secret generated on the server, built with `nice`, PM2 `mythrift-ui` on 127.0.0.1:3004, `pm2 save` done.

**Checked:**
*   HTTPS works (Let's Encrypt, until 2026-12-18), and http redirects to https.
*   Signed out, the site redirects to /signin and the API proxy answers 401. Port 8083 isn't reachable from outside.
*   The user signed in and played a turn (3 Gemini calls; first words after 6.2 seconds).
*   Other apps unaffected; 3.4 GB of memory still available and swap unused.

---

## 2026-11-11 20:00:00

**Task:** Story mode features D (status card), E (hidden story arc), F (scene pictures), G (guild board and contracts) and H (branch from here), plus a fix for suggestions that used names the player's character hadn't heard. Tested with real AI on the free tier.

**Changes (ng-api):**
*   `db/migration/V34__story_extras.sql`, `entity/DtStory.java`: new `extras` column holding the status card, the board, the active contract, the hidden arc and its switch, as JSON.
*   `dto/custom/StoryDtos.java`:
    *   New records `StoryExtras`, `StatusFields`, `StoryStatus`, `Contract`, `Board`, `ArcPlan`, `ArcBeat`, `BranchRequest`.
    *   `MemoryUpdate` gets `status` and `contractDone`.
    *   `StoryView` gets `status` and `images`. `StorySettings` and `SettingsRequest` get `hiddenArc`.
*   `engine/StoryPresets.java`: `Preset.images` (`SceneImage`: key, file, when), with 4 for "The System's Last Offer": arrival, brackwater, guildhall, camp.
*   `engine/StoryPrompts.java`:
    *   Narrator: the player's character doesn't know a name until it's said aloud or someone introduces themselves; until then the narration describes the person.
    *   Suggester and keeper-with-suggestions: use a name only if the character has heard it.
    *   Memory keeper: `status` (money, items, injuries, rank) and `contractDone`.
    *   New `DIRECTOR`, `BOARD`, `arcNotes()` and `imageNotes()`.
*   `service/implementation/StoryServiceImpl.java`:
    *   The snapshot is taken before any command and now includes the extras, so rewind, retry and branch restore them; the arc switch is never rolled back.
    *   The memory block shows Status and Active contract to the narrator, the keeper and the board.
    *   The suggester takes "what they carry" from the status card.
    *   The narrator gets the unused scene pictures and the hidden arc's current beat, on story turns only (never `/askai`). Names of people not met yet are removed from those notes by `redactNames`.
    *   `planArc` runs after the memory keeper when the switch is on: first at seq 7, then every 30 seq (about 15 turns).
    *   `/board` is one request and shows a panel (no narrator reply, no memory change). `/take N` makes that contract active, sets the goal and plays taking it. The keeper's `contractDone` finishes it and counts it.
    *   New `status()` (waits for the memory keeper) and `branch()`, which copies messages and memory as they were at that reply, remapping snapshot memory ids so rewind works in the branch.
*   `controller/StoryController.java`: `GET /story/status`, `POST /story/branch`.
*   Tests: `StoryArcRedactTest` (new, 3 tests). All story tests pass.

**Changes (ng-ui):**
*   `interface/StoryModel.ts`, `service/StoryService.ts`: `StoryStatus`, `StoryContract`, `getStoryStatus`, `branchStory`, `hiddenArc`, `images`.
*   `useClient.ts`: status and images state, the status refresh after every turn, `branchFrom`, and `hiddenArc` in settings.
*   `client.tsx`: a branch button on every narrator reply; pictures passed to the prose.
*   `StoryText.tsx`: a `[[image:key]]` line renders the picture; unknown keys are hidden.
*   `StorySidePanel.tsx`: the status card under the title, and a "Hidden story arc" item with a switch.
*   `StoryConstant.ts`: `/board` and `/take` added.
*   `story.module.css`: styles for the card and pictures.
*   `public/story-images/system-skill/*.svg`: 4 placeholder pictures, to be replaced with real art under the same names.

**Checked with real AI (story 53, 11 turns; branch story 54):**
*   Pictures arrival, brackwater and guildhall appeared at the right moments.
*   The board offered 4 contracts in Brackwater, ranks E to B. `/take 1` set the contract and goal; the job was played; contractsDone became 1; money became "20 silver" (one turn after "done").
*   Before Kaede's name was shouted, the narration used "the tall spear-woman" and "the archer". Suggestions used "Kaede" only after that.
*   The arc was planned at seq 7. Its antagonist's name "Vane" leaked into the board ("Scholar Vane") because the board saw the notes; fixed with `redactNames` (not yet re-run live). Its first beat repeated the preset's own plan; the director prompt now forbids that.
*   The branch from seq 7 copied 7 messages, the seq-7 memory and an empty status. Rewind in the branch worked, and the original was untouched.
*   About 37 Gemini requests on the free tier.

---

## 2026-11-11 11:30:00

**Task:** Ranks in "The System's Last Offer" should depend on proven strength, and story 51 goes back to before the strength test. The user had been given B rank on day one after Time Stop let them split the guild's impact-stone "bare-handed".

**Changes:**
*   `engine/StoryPresets.java`: the POWER SYSTEM section gets a rank rule.
    *   The Guild ranks by proven strength, not time served: a strength test, monster spoils, completed contracts and witnesses (above all a ranked adventurer vouching) all count and add up, including earlier deeds.
    *   Companions who saw the player's deeds speak up for them.
    *   Power far beyond what the examiners have seen ranks high at once: B for a veteran-level feat, A for a feat or kill that would challenge a famous A-rank party, S for power beyond any known A-rank, usually confirmed by the Guildmaster or a second test. An on-the-spot rank may be provisional.
*   **Data, story 51:** the same rule was added to its stored creator prompt, after "Legends of the old wars are spoken of as SS." (script `scratchpad/rank_rule.js`).
*   **Data, story 51:** rewound three turns with `POST /story/rewind`, taking back seq 48–53 (the strength test, "So can I register now?", the name and the B-rank badge). The story now ends at seq 47, Corin demanding the strength test. The memory went back to its seq-47 batch ("DAY 2 Morning", "The Strength Test", "Next Steps"), and relationships still have one Yuki entry. No AI calls.

---

## 2026-11-11 11:00:00

**Task:** Fix a duplicate relationship in story mode: story 51 had both "Yuki (Healer)" and "Yuki Minase (Healer)".

**Cause:**
*   Relationships were matched by the exact name before the role, so once the story revealed Yuki's surname the memory keeper's new name made a second record.
*   The memory keeper's own example name was "Yuki Minase (Healer)" (changed from "Kiri Tamsin" in the cast rename), a real cast member, which the model copies.

**Changes:**
*   `service/implementation/StoryServiceImpl.java`:
    *   `saveRelationship` first matches the exact name as before. Failing that, it matches when one name is the other with more words ("Yuki" / "Yuki Minase", "Ren" / "Captain Ren").
    *   The entry keeps the fuller name with the newest role, so "Pip Fen (Scout)" updated as "Pip (Deceased)" becomes "Pip Fen (Deceased)".
    *   New helpers `baseName`, `roleOf` and `sameCharacter`.
*   `engine/StoryPrompts.java`: the example is now "Oren Vale (Blacksmith)", not a cast member. To update someone, the keeper uses the name already under Relationships, or the fuller name once more of it is revealed.
*   `src/test/.../StoryRelationshipNameTest.java` (new): 3 tests, all pass. No database or AI.
*   **Data:** in story 51, entry 270 took entry 271's name and latest line ("Yuki Minase (Healer)"), and the duplicate entry 271 was deleted. No other story has a same-name duplicate.

**Not covered:** a character first recorded by a description ("The Spearwoman (Leader)") and later by name ("Kaede Shirogane (Leader)") still makes two records, as in test story 48.

---

## 2026-11-11 10:30:00

**Task:** Story mode gets a Rewind button that takes back the last turn.

**Changes:**
*   `service/StoryService.java`, `service/implementation/StoryServiceImpl.java`: new `rewind(storyId)`.
    *   Waits for the memory keeper, then deletes the player's last message and the reply to it.
    *   Deletes memories written from that message on and restores the memory snapshot saved before it (Temporary batch, Relationships, Goal), the same restore Retry uses.
    *   Returns the story view. No AI call.
    *   Refused while the narrator is writing, and at the opening (there is no player message before it).
*   `controller/StoryController.java`: `POST /story/rewind`.
*   ng-ui:
    *   `service/StoryService.ts`: `rewindStory`.
    *   `app/(pages)/story/[storyId]/useClient.ts`: `rewind`, `canRewind` and `isRewinding`. Rewinding counts as pending, so sending is blocked meanwhile. The taken-back message goes back into the input box unless something is already typed there.
    *   `client.tsx`: a Rewind icon button next to "Rewrite this reply" on the last reply, with a "Rewinding…" status.

**Checked:** the API compiles, and the UI passes tsc, eslint and prettier. Not tested live, at the user's request, and the API needs a restart for the new endpoint.

---

## 2026-11-11 10:00:00

**Task:** Story mode goes back to 3 requests a turn, at the user's request.

**Changes:**
*   `src/main/resources/application.properties`: `app.story.keeper-suggestions=false`. Suggestions get their own request again, running alongside the memory keeper, and arrive about 1–2 seconds after the reply instead of 6–11. The combined-request code stays, so setting it back to `true` returns to 2 requests a turn. The "Next Steps" safeguard applies in both modes.

---

## 2026-11-10 21:50:00

**Task:** Story mode writes the suggestions in the same request as the memory keeper, so a turn takes 2 requests to Gemini instead of 3. A setting switches back.

**Changes:**
*   `engine/StoryPrompts.java`: new `KEEPER_WITH_SUGGESTIONS`, which is the memory keeper's prompt plus the suggester's rules. It says outright that memory is in third person with the character's name and suggestions are in first person. It also says what the character carries comes from the newest exchange and "Next Steps", including any "Next Steps" being written in the same answer.
*   `dto/custom/StoryDtos.java`: `MemoryUpdate` gets `suggestions`, which is null when memory runs alone.
*   `service/implementation/StoryServiceImpl.java`:
    *   New `MEMORY_WITH_SUGGESTIONS_SCHEMA` with memory first and suggestions last, so the suggestions know the updated memory.
    *   New setting `app.story.keeper-suggestions` (default true).
    *   `keepMemoryLater(..., withSuggestions)` records a pending suggestions future for the story. `keepMemory` adds the character's details to the request, saves the suggestions on the reply, and returns them.
    *   `keeperWithSuggestions` tries once more on a failure, except when the quota is used up.
    *   `suggestFor` waits up to 90 seconds for the pending suggestions. If none were written, it falls back to the separate suggestions request.
    *   Normal turns, Retry and Continue use the combined request. `/meanwhile` runs memory alone (its suggestions are kept). `/askai`, `/daydream` and `/reputation` are unchanged. A custom story's opening keeps the old path.
    *   Safeguard: if a new memory batch has no "Next Steps", the previous "Next Steps" stays instead of being hidden.
*   `src/main/resources/application.properties`: `app.story.keeper-suggestions=true`.

**Checked:** the same 8-turn script ran on story 48 (old setup) and story 49 (new setup):
*   **Requests:** 21 before, 15 after.
*   **Suggestions:** still first person, in the avatar's voice. After the knife was picked up, they used it.
*   **Memory:** stayed in third person, with no first person leaking in, and had fewer duplicates than before.
*   **When suggestions arrive:** 6–11 seconds after the reply is saved, against 1.3–2 seconds before. The combined request averages 7.9 seconds, against 5.3 seconds for memory alone and 2.7 seconds for suggestions alone, which used to run in parallel.
*   **One memory miss:** the final batch, after `/timeskip`, had no "Next Steps" (1 of 4 batches; 0 of 4 before). The safeguard above was added because of this, and hasn't been tested live yet.

---

## 2026-11-10 21:00:00

**Task:** Story mode preset "The System's Last Offer": Teodor becomes a woman, all four companions are described as very beautiful, and all four get Japanese names.

**Changes:**
*   `src/main/java/com/cerouno/ng_api/engine/StoryPresets.java`:
    *   In the cast list and the creator prompt: Ilsa Marrow → Kaede Shirogane, Pip Fen → Hina Kosaka, Teodor Brask → Chiyo Otsuka (now a woman: a tall, gentle shieldbearer and cook), Kiri Tamsin → Yuki Minase.
    *   Each woman has a beauty line that fits her look. The company is now "four-woman".
    *   New line saying they grew up in Asahiro, a far-eastern island country. This explains Japanese names in a world where other names are European-style, so the narrator doesn't treat them as odd.
    *   Ranks, roles, personalities and the scene are unchanged. Names used on ooc.ai (Amane, Misa) were avoided.
*   `engine/StoryPrompts.java` (memory keeper example), `StoryServiceImpl.java` (`/daydream` help), and in ng-ui `interface/StoryModel.ts` and `component/story/StoryRecordsDrawer.tsx` (examples): "Kiri Tamsin" → "Yuki Minase", "Kiri" → "Yuki".

**Note:** A story stores its own copy of the creator prompt when it's created, so only new plays get the new cast. Existing stories keep Ilsa, Pip, Teodor and Kiri. Not tested live, because both servers are stopped. The API compiles.

---

## 2026-11-10 19:45:00

**Task:** Game mode ("Begin a new chronicle") moves from Anthropic Haiku to Gemini 3.1 Flash-Lite for every AI call. 3.5 Flash-Lite is the fallback when 3.1's free quota runs out. The Anthropic code stays and can be turned back on with one setting.

**Changes:**
*   `src/main/java/com/cerouno/ng_api/service/implementation/AiServiceImpl.java`:
    *   New constructor arguments: `GeminiClient`, `app.ai.game.provider` and `app.gemini.model.game`.
    *   When the provider is `gemini`, `structuredOnce` calls `gemini.json` and `text` calls `gemini.text`. That covers all 12 call types: intent, narrator, state, world, monsters, gains, editor, people, cards, prologue, planner, summary, options and the helper.
    *   Each record's JSON schema comes from the Anthropic SDK (`schemaOf`, cached), so Gemini gets exactly the schema Anthropic did.
    *   New narrator rule: everything said aloud goes in straight double quotes. Gemini 3.1 wrote dialogue with no quote marks (0 in 2 turns); Haiku always quoted it.
*   `src/main/resources/application.properties`: `app.ai.game.provider=gemini` and `app.gemini.model.game=gemini-3.1-flash-lite`. Setting the provider to `anthropic` goes back to the Haiku settings.
*   `engine/GeminiClient.java`: the "unreadable" error now says "The AI's reply" instead of "The story keeper's reply".
*   `src/test/.../AiServiceSchemaTest.java`: updated for the new constructor.
*   `src/test/.../AiSchemaExportTest.java` (new): every game schema converts to a plain object schema and is written to `target/game-schemas.json`.

**Checked:**
*   All 11 schemas were sent to Gemini 3.1 directly, and each returned valid JSON.
*   Test chronicle game 72 (Rin) was created and played for 4 turns. Every call ran on `gemini-3.1-flash-lite`.
*   Turns took 22 to 38 seconds, against about 33 seconds on Haiku.
*   At paid prices a turn would cost about $0.010 to $0.013, close to Haiku's $0.006 to $0.014, because Haiku used prompt caching. On the free tier it costs nothing.
*   A turn uses 6 to 9 calls, so the free tier allows about 55 to 80 game turns a day, shared with story mode.

---

## 2026-11-10 19:10:00

**Task:** Let each story choose its Gemini model (3.5 Flash-Lite, the default, or 3.1 Flash-Lite). When the chosen model runs out of free quota, the other one writes instead. Also checked the free-tier limits on AI Studio: both models allow 15 requests a minute and 500 a day. One turn uses about 3 requests.

**Changes:**
*   `src/main/java/com/cerouno/ng_api/engine/GeminiClient.java`:
    *   Added `MODELS` (the two models, in fallback order) and `normalModel`.
    *   `text`, `stream` and `json` now take the story's preferred model, and `Streamed` reports the model that wrote the reply.
    *   A quota error no longer fails the call. It marks that model as blocked and moves to the other model, restarting a streamed reply with RESET.
    *   If we sent 10 or more calls to that model in the last minute, the error counts as the per-minute limit and the block lasts 65 seconds. Otherwise it counts as the daily limit and the block lasts until midnight Pacific. Google's error message doesn't say which limit was hit.
    *   A stream sends `NOTICE` plus a message when it switches models.
    *   When both models are out, the player sees "used up on both models for today" if both hit the daily limit, otherwise "wait a minute".
    *   Before, every quota error was reported as the daily limit.
*   `src/main/resources/db/migration/V33__story_ai_model.sql`, `entity/DtStory.java`: new `ai_model` column (null means the default).
*   `dto/custom/StoryDtos.java`:
    *   `SettingsRequest.model`: null keeps the current model.
    *   `StorySettings.model` and `models`, with a new `ModelOption`.
*   `service/implementation/StoryServiceImpl.java`:
    *   Every Gemini call (reply, /askai, continue, suggestions, memory, roll-up) passes the story's model.
    *   `settings` validates the model and saves it.
*   `controller/StoryController.java`: a notice becomes a `{"type":"notice","message":...}` event.
*   `src/test/java/com/cerouno/ng_api/engine/GeminiClientQuotaTest.java` (new): tests for the fallback, a daily block versus a per-minute block, both models out, and unknown models. All 4 pass.
*   ng-ui:
    *   `interface/StoryModel.ts`: `model` and `models` on `StorySettings`.
    *   `service/StoryService.ts`: shows a "Model switched" notification on a notice event.
    *   `useClient.ts`: sends the model with the settings.
    *   `component/story/StorySidePanel.tsx`: new "AI Model" item and chooser.

**Checked live:**
*   Story 46 was set to 3.1 Flash-Lite, and an unknown model was rejected.
*   The turn's reply and suggestions ran on `gemini-3.1-flash-lite`.
*   On its first try 3.1 hung for about a minute and then returned Google's "503 high demand". The retry succeeded, and the turn took 147 seconds in all.

---

## 2026-11-10 18:30:00

**Task:** Long session with a companion's death (`scratchpad/ooc_death.js`, 24 turns: a companion stays behind, a declared death, grief, the off-screen companion learning the news, addressing the dead, a grave, /meanwhile, /askai, /reputation, memory checks every 6 turns). One AskAI question with five concrete death questions for what failed, then fixes and a re-run.

**ooc.ai's answers:** a time skip ends at the arrival and lets emotional moments (a burial, telling someone) play in the scene; an off-screen companion knows only when told or sees it, though they may sense it from faces; the dead companion's Relationships entry becomes "Name (Deceased) – how they died", memories stay, and others speak of them in the past tense; a slip like "Pip, scout ahead" brings a pained reaction ("Pip's gone"); grief, closeness and subdued blame lift slowly.

**Changes:**
*   `engine/StoryPrompts.java` (NARRATOR): the dead stay dead and are spoken of in the past tense; grief, quiet distance or half-blame lift slowly; personal news is known only when told or seen; reactions are in proportion (an innocent slip gets pain and a quiet correction, threats only for real offences). MEMORY_KEEPER: a death turns the entry into "Name (Deceased)" with how and when, never alive again.
*   `service/implementation/StoryServiceImpl.java` (/timeskip): "already there" applies only when the latest scene shows it; stop exactly at the moment the player named; never skip or summarise a burial, bad news, a reunion or a decision.

**Verified:** first run (story 43): the return skip jumped 3 days and summarised the burial, Teodor already knew, and Pip's entry still described her alive. Re-run (story 44): the skip stopped at the arrival with her body, Teodor learned only when told, `Pip (Deceased)` was recorded, Pip never acted alive afterwards, and Long-term grew steadily (2, 4, 7, 9). Ilsa overreacted to the slip with a spear threat, which led to the proportionality rule; the targeted check (story 45) gave grief and "She's gone, Afiq." The mid-reply retry recovered 4 Gemini interruptions across both runs.

---

## 2026-11-10 18:15:00

**Task:** Broader test round: a 25-turn session for what only shows over many turns (names, money, romance, passivity, fights, injuries, time skips, AskAI, reputation, rewrite, memory), a third AskAI question with six concrete examples for what failed, all fixes in one pass, then both suites re-run.

**ooc.ai's answers:** strength comes only from the avatar details (Tiga wins because his say "greatest swordsman"; the OP skill gives no physical strength). "ok" during a direct threat: a proactive avatar reacts. A shy character kissed on day one blushes and pulls back. /timeskip when already there: say so in the story and continue. New Temporary batches only at big shifts (every few turns), with repeated entries replaced, not piled up. A routine journey is played but summarised.

**Changes:**
*   `engine/StoryPrompts.java`: rules for all six; personality is not combat skill and the skill gives no strength outside its use; the travelers arrive where the story said they were going; story replies never contain bracketed notes.
*   `service/implementation/StoryServiceImpl.java`: a "Fighting ability: none stated…" line in the narrator's character sheet when the avatar details mention no fighting (Flash-Lite ignored the general rule until then); at most one new Temporary batch per 3 turns unless time was skipped; the superseded "Next Steps" is marked `replaced` (hidden, but a rewrite can restore it) instead of moving to Long-term, and Long-term lists only `long` entries; /timeskip says plainly when they are already there and keeps the destination.
*   `engine/GeminiClient.java`: a used-up free quota (429 "exceeded your current quota") is not retried and gives a clear message (resets at midnight Pacific, 4 pm Malaysia). Busy errors are retried even mid-reply: the stream sends a reset so the page clears the partial text first.
*   `controller/StoryController.java`, ng-ui `service/StoryService.ts`, `app/(pages)/story/[storyId]/useClient.ts`: the `reset` stream event (send and rewrite start from empty; continue goes back to the reply as it was).

**Verified:** the 25-turn session went from 27 Long-term entries (mostly repeated "Next Steps") to 12 varied ones; time skips are played; Kiri pulls back; the name isn't used before it is given; the bought sword came from Ilsa paying (consistent). The unarmed fight now fails realistically (clumsy punch, Ilsa saves him). The 14-case suite: 13 of 14 clean, and the one failure was a mid-reply 503, which led to the mid-reply retry. The free daily quota ran out once during testing (about 200 requests) and reset at 4 pm.

---

## 2026-11-10 14:45:00

**Task:** Cover the narrator's edge cases in one pass instead of fix-and-check: a checklist of input and world situations, real evidence from the user's own 166-turn ooc.ai playthrough (read in the browser), two packed AskAI questions (10 cases each, rule plus example), then one batch test re-run after each round of fixes.

**Evidence from ooc.ai:** intent is expanded into the avatar's full lines; NPC actions written by the player are accepted when they fit; declared outcomes happen only within the skill; "..." / "ok" move the scene; parentheses are out-of-character notes; NPCs can't hear thoughts; missing items fail; multi-step messages play in order; third person is the avatar's action; off-screen characters carry on and learn news through reports; 2–3 characters act per reply; NPCs take initiative; time skips summarise the world; death is possible; money, items and wounds are tracked; player corrections become canon; romance is gradual and non-explicit; a passive player gets new events. The user's Hub commands /meanwhile and /reputation (a table with score, Why, They say).

**Changes:**
*   `engine/StoryPrompts.java` (NARRATOR): all of the above as short rules. Also: a declared result never pulls in the skill unless the message uses it, and an untrained, unarmed character loses to armed guards; characters don't know the player's name until it is said; what each character carries stays consistent; corrections continue the story without echoing the note or repeating text. MEMORY_KEEPER: Next Steps records injuries, money and items; corrections are written as true; relationships use the full name and a role in round brackets. SUGGESTER: only items the character actually has.
*   `service/implementation/StoryServiceImpl.java`: /meanwhile (cut to someone elsewhere) and /reputation commands; cut-aways keep the previous suggestions; /reputation and /daydream don't update memory; the suggester also gets the avatar's situation (Next Steps) and a "What they carry" line.
*   `engine/GeminiClient.java`: up to 3 tries with a short wait for Gemini's "high demand" (503), rate-limit (429) and server errors, only before any words have been shown.
*   ng-ui `constant/StoryConstant.ts`: /meanwhile and /reputation in the command list.

**Verified with the 14-case suite** (`scratchpad/ooc_cases.js`; stories 34, 35, 36; about US$0.07 a run). The first run found: a name the avatar never gave, the correction repeating the last reply, a bow becoming a crossbow, suggestions giving the avatar a sword, the no-skill guard kill succeeding, and suggestions placing the player in a /meanwhile scene. The second run found the narrator using Time Stop on the player's behalf to justify the kill. On the third run all 14 cases passed: a realistic halberd blow for the unarmed attack, a clean correction, no name leaks, no weapon suggestions. One Gemini 503 ("high demand") failure led to the retry.

---

## 2026-11-10 14:20:00

**Task:** Match ooc.ai's start flow and in-story side panel, read from its real UI: the story page (cast, Avatar Settings, Starting Scenario, Prologue Preview, Continue Play / New Play), New Play opening straight on the fixed prologue with no AI call and no suggestions, saved avatars (name up to 40 characters, details up to 500, one Current, Edit/Delete, add), and the Chat Settings panel (Play Guide, Avatars, User Note, Length & Depth, Writing Style, Memories, Keyboard Shortcuts, Start Settings). Also how avatar details reach the story and suggestions: ooc's leaked request sends the avatar's name and details every turn, and its suggestions follow the avatar's personality.

**Changes:**
*   `db/migration/V32__story_avatars.sql`, `entity/DtStoryAvatar.java`, `repository/DtStoryAvatarRepository.java`: saved avatars; `dt_story.preset` remembers the ready-made story (for Continue Play). Stories 31 and 32 were tagged with their preset.
*   `engine/StoryPresets.java`: preset cast cards and starting scenario ("The Choice"). The creator prompt now says naming the skill only chooses it (time runs normally on arrival) and the player arrives with no weapon or money.
*   `engine/StoryPrompts.java`: narration never names the player's character in the third person; suggestions follow the character's details.
*   `dto/custom/StoryDtos.java`, `service/StoryService.java`, `StoryServiceImpl.java`, `controller/StoryController.java`: `GET /story/preset`, `POST /story/new-play` (current avatar; no form, no AI call), `GET /story/avatars`, `POST /story/avatars/save|delete|select`, `POST /story/use-avatar` (play the story as another avatar from the next reply). The story view carries the avatar details and the scenario. Sex is optional (an ooc avatar has none). The narrator gets the avatar's name and details as "Notes", and the suggester gets them too. The seeded opening suggestions were removed.
*   ng-ui: `/story/new` is now ooc's story page (`app/(pages)/story/new/*`), with the new `AvatarsModal.tsx` and `useAvatars.ts`; new `StorySidePanel.tsx` beside the story (toggle at top right, Ctrl+0) with Play Guide, Avatars, User Note (1000), Length & Depth, Writing Style, Memories, Keyboard Shortcuts and Start Settings; working shortcuts Ctrl+0, Ctrl+Shift+U, Ctrl+Alt+R, Ctrl+1..3. The old header Memories button and settings modal were replaced by the panel.

**Verified in the browser:** the story page renders; New Play without an avatar opens Avatars; the avatar was created and marked Current; New Play opened story 32 on the prologue with the side panel. After the fixes, a fresh New Play (story 33) had no opening suggestions, and "Time Stop." gave an arrival with the world moving, no third-person naming, and commanding suggestions in Afiq's voice.

---

## 2026-11-10 14:05:00

**Task:** Streaming replies and ooc.ai's "Continue generating" for story mode.

**Changes:**
*   `engine/GeminiClient.java`: `stream(...)` uses `generateContentStream`, hands each piece to a callback, reports `cutOff` when Gemini stops with MAX_TOKENS, and logs time to first words and to finish.
*   `db/migration/V31__story_message_cut_off.sql`, `entity/DtStoryMessage.java`, `dto/custom/StoryDtos.java`: messages carry `cutOff`; new `StreamStoryRequest(storyId, mode, input)`.
*   `service/implementation/StoryServiceImpl.java`, `service/StoryService.java`: send and retry take a delta callback; new `continueReply` extends the last cut-off reply in place (same message id, joined with a space only where one is missing, memory keeper run on the continuation); suggestions moved out of the turn into `suggestFor`, written after the reply is saved (the plain /send and /retry endpoints still return them).
*   `controller/StoryController.java`: `POST /story/stream` writes newline-delimited JSON (delta, done, suggestions, error) straight to the servlet response with `flushBuffer()` after each line. The first version used StreamingResponseBody and every line arrived only at the end. If the client disconnects, writing stops but the turn still finishes and saves.
*   `application.properties`: `spring.mvc.async.request-timeout=180000`.
*   ng-ui: the proxy route passes `application/x-ndjson` responses through unbuffered; `streamStoryTurn` reads the stream (resolves on done, then delivers suggestions); the story page streams send, rewrite and continue into the message, shows the "writing" indicator only until the first words, and adds a "Continue generating" button under a cut-off reply.

**Verified:** through the UI proxy: first words at 2.9 s, turn saved (input unlocked) at 5.1 s, suggestions at 7.9 s, compared with 13 s before anything showed. Continue on story 31 (marked cut off in the database): the same message grew from 223 to 375 words with a clean join, and a second continue was refused ("That reply is already finished."). In the browser the reply streamed into the page; one Gemini call took 23 s to its first words (Google-side latency; others were 2.4 to 3.9 s).

**Note:** the UI dev server was stuck in a Fast Refresh reload loop on every page, including the home page. Clearing `ng-ui/.next/dev` (the dev build cache) and restarting fixed it.

---

## 2026-11-10 13:45:00

**Task:** Match ooc.ai's real memory rotation, read from its Memories panel and confirmed by AskAI with this story's example: Temporary holds a batch of titled 4-sentence summaries (4 in the observed batch: Next Steps, Recent Talk, The Mission, Inception); when a new batch is written after a significant change, the old batch moves into Long-term word for word (ooc's Long-term went from 60 to 64, with this morning's "Next Steps" and "Review" on top).

**Changes:**
*   `engine/StoryPrompts.java` (MEMORY_KEEPER): replaced recentTalk/nextSteps/newLongTerm with `newTemporary`, a batch of 2 to 4 titled 4-sentence summaries (topic or day-and-time titles, always one "Next Steps"), written only when something significant changed; otherwise empty.
*   `dto/custom/StoryDtos.java`: `MemoryUpdate(newTemporary, relationships, goal)` and `TitledMemory`.
*   `service/implementation/StoryServiceImpl.java`: a new batch moves every current Temporary entry into Long-term unchanged, then saves the new batch. The narrator's Summary block lists the whole Temporary batch. The retry snapshot stores the Temporary ids and moves them back from Long-term.
*   `ng-ui/.../StoryRecordsDrawer.tsx`: the Temporary tab explains the rotation.

**Verified (story 31, 3 Gemini turns, about US$0.01):** turn 1 kept the batch (mid-fight); turn 2 wrote The Wyvern Falls / Suspicious Rescuers / Next Steps and moved 2 entries to Long-term; the /timeskip wrote DAY 2 Afternoon / Arrival at Brackwater / Guild Registration / Next Steps and moved 3 more. Relationships filled with all four companions; replies took 5 to 10 s.

---

## 2026-11-10 13:30:00

**Task:** Rebuild story mode as an ooc.ai-style engine on Gemini 3.5 Flash-Lite, matching the structure read from ooc.ai's own UI and network (Memories panel, 800-token cap, creator prompt, fixed opening). The ooc story's own text and characters were not copied: the preset story and its companions are original.

**Changes:**
*   `pom.xml`: added `com.google.genai:google-genai` 2.0.0 (methods checked against the jar with javap).
*   `engine/GeminiClient.java` (new): text and JSON-schema calls to Gemini with multi-turn history, records token use and cost; 503 BusinessException on failure; logs at startup whether a key is configured (never the key).
*   `engine/AiUsageTracker.java`: Gemini prices (3.5 Flash-Lite $0.30/$2.50/$0.03; 3.1 Flash-Lite; 3.8/3.6 Flash); Sonnet cache-read corrected to $0.10.
*   `engine/StoryPresets.java` (new): "The System's Last Offer": an original creator prompt (world, power system, five skills, first situation, the Ashwind Company of four companions), a fixed hand-written opening (no AI call) and a starting goal.
*   `engine/StoryPrompts.java`: replaced with short platform narrator rules (~500 words instead of 4,748), the memory keeper, suggester and AskAI prompts, writing styles, and ooc's length multipliers (1x = 800 tokens, 1.5x, 3x, 5x; old short/standard/long/epic map onto them).
*   `db/migration/V30__story_ooc_memory.sql`, `entity/DtStoryMemory.java`: memories gain `kind` (long/temp) and `title`. Relationships and the goal are `dt_story_entry` rows of kind `relationship` / `goal`.
*   `dto/custom/StoryDtos.java`: new request/response shapes (preset on create; Memories panel: longTerm, temporary, relationships, goal; memory-keeper JSON). Removed the ledger, arcs, cards and secret records.
*   `service/implementation/StoryServiceImpl.java`: rewritten. Each turn sends rules + creator prompt + player profile + user note + memories + summary + the last 20 messages (player lines prefixed with the character name) to Gemini, capped at the length setting; suggestions after; the memory keeper runs after the reply (the next turn waits for it). Long-term memories roll up into day summaries past 40. Retry restores the memory snapshot. Commands kept: /askai, /continue, /timeskip, /progress, /luckyroll, /daydream. Removed: character cards, two-layer records, secrets, the planner and hidden arcs, abilities, /levelup, /stat, /relations.
*   `service/AiService.java`, `AiServiceImpl.java`: removed the Anthropic story methods. `StoryService`/`StoryController`: new `GET /story/presets`.
*   `application.properties`: `app.gemini.api-key`, `app.gemini.model.story=gemini-3.5-flash-lite`, `app.gemini.thinking-budget=-1` (a budget of 0 returned 400 INVALID_ARGUMENT).
*   `test/.../AiServiceSchemaTest.java`: fixed an already-outdated constructor call (5 args for a 6-arg constructor) that blocked test compilation.
*   ng-ui: `StoryModel.ts`, `StoryService.ts`, `StoryConstant.ts` (lengths, limits, commands), `StoryRecordsDrawer.tsx` rewritten as the Memories panel (Long-term, Temporary, Relationships, Goal), the new-story page has a Story picker (preset or "Write your own"), "Records" renamed "Memories", "World notes" renamed "User note".

**Verified:** backend compiles, V30 applied, tsc passes. A preset story is created with no AI call. One real Gemini turn (story 31): 460-word reply in 13 s, cost US$0.0036 (narrator $0.0021, suggestions $0.0004, memory $0.0010), memories filled correctly. Fixed afterwards: the narrator froze time without being asked, so the rules now say to use the skill only when the player does and never to invent items.

---

## 2026-11-10 10:40:00

**Task:** /levelup in story 29 gave two useless abilities (hiding his heartbeat from one stone, then a sub-trick of that), both with numbness and pain; and the abilities record lost everything but the last one.

**Changes:**
*   `service/implementation/StoryServiceImpl.java` (/levelup): the ability must be a reward he will use in many future scenes, not an answer to the current problem; good choices widen his power in general (reach, range, bringing someone along, a new effect from the same root) or add a premise-fitting ability. The situation is the trigger, not the limit. Never refine last time's ability into a sub-trick; limits are conditions (range, duration, frequency), not suffering, unless his starting ability says so. Removed "smaller if gained recently" and "price such as strain".
*   `service/implementation/StoryServiceImpl.java`: new `mergeAbilities`: the keeper's abilities update is merged line by line ("Name: ..."; a known name replaces its line, a new one is added), seeded with "Starting ability: ..." from the story, so nothing earned is dropped. Checked offline.
*   `dto/custom/StoryDtos.java`, `engine/StoryPrompts.java` (RECORD_KEEPER): the keeper writes only the new or grown ability lines, reusing the exact name for a grown one.
*   `engine/StoryPrompts.java` (NARRATOR): the price of learning a power is materials, a debt, a risk or a condition, not bodily suffering unless the starting ability says so.
*   Data: restored story 29's abilities record (starting ability, plus Stilled Beat with its Counterfeit Count growth), which the old replace-all behaviour had cut down to one line.

Compiles; not tested with AI calls (budget spent).

---

## 2026-11-10 10:10:00

**Task:** Make the /stat panel readable; it dumped the avatar's full profile and the whole world state as one block.

**Changes:**
*   `service/implementation/StoryServiceImpl.java`: `statusPanel` now splits the world state into its headings (works for both the one-paragraph and the line-per-heading formats) and shows: name and sex; Place and Time (Time flow only when time is stopped); Condition, Abilities, Goals and Open questions as bullet lists split on semicolons, with open questions capped at 6 plus "…and N more". The profile (written by the player) and "Who is where" (covered by /relations) are left out; a condition item that just restates the avatar's name is skipped. Falls back to the raw world state if it has none of the usual headings.

Checked offline against stories 27 and 28 (no AI calls). Compiles.

---

## 2026-11-10 09:50:00

**Task:** New story command /levelup that gives the avatar a new power, or a step up in his existing one, chosen from his situation so the plot makes sense.

**Changes:**
*   `service/implementation/StoryServiceImpl.java`: `/levelup` (aliases `/level`, `/lvlup`, optional hope such as `/levelup fire magic`) runs a narrator turn told to pick one ability from the story: preferably the next step of his existing power that recent scenes built toward, then an awakening from the current stress or place, then a gift or teaching from someone or something already in the story. It must tie to what the story has shown, be sized to the moment (never a second power that dwarfs the first; smaller if he gained one recently), have limits and a price, play as a discovery scene that hands control back after the first use, and end with a NEW ABILITY or ABILITY GROWN panel. The record keeper then records it in the abilities record as usual.
*   `ng-ui/src/constant/StoryConstant.ts`: `/levelup` added to the command list.

Compiles (`mvnw compile`, `tsc`); not tested with AI calls (budget spent).

---

## 2026-11-10 09:30:00

**Task:** Let the avatar and NPCs learn new powers and grow existing ones, following ooc.ai's answer for the Reincarnated With an OP Skill story (source, time, aptitude and price; gradual growth of the core skill; NPCs learn on their own; reactions to new powers).

**Changes:**
*   `service/implementation/StoryServiceImpl.java`: new "abilities" record kind, one per story like Reputation (fixed name "Abilities", shown to the player in full, snapshotted and restored with the other entries). A player save of it updates the existing record instead of making a second one. The story bible calls the creation ability the "Starting ability" and points to the abilities record; `/stat` shows the abilities record once it exists; the suggester sees it.
*   `dto/custom/StoryDtos.java`: EntryUpdate accepts kind "abilities", with the body format (one line per ability: name, what it does now, limits, how it was gained or grew; starting ability first). Card line "Knowledge and skills" is now "Knowledge, skills and abilities", including powers with their strength and limits.
*   `engine/StoryPrompts.java` (NARRATOR): new "Learning and growing powers" section (source, time, aptitude and price; pacing; a declared "I learn every spell" plays as an honest attempt; the existing power grows through practice and discovery; NPCs learn through their own arcs within their world's power system; how people react).
*   `engine/StoryPrompts.java` (RECORD_KEEPER): write the abilities entry only when the scene showed a gain or growth, at the level reached, never for a power the player only declared; NPC powers go in their card the same way.
*   `ng-ui`: `StoryEntryKind` includes "abilities"; the records drawer has an Abilities tab (the Reputation section made generic), which can also create the record.

Compiles (`mvnw compile`, `tsc`); not tested with AI calls (budget spent).

---

## 2026-11-09 20:45:00

**Task:** Apply ooc.ai's per-field change rules for character sheets (from the Reincarnated With an OP Skill story): which fields are fixed, which change rarely, gradually or constantly.

**Changes:**
*   `dto/custom/StoryDtos.java`: new Affiliation card line; Looks now keep a fixed core (attractiveness, colouring, height, face) and add lasting marks the story shows (scars, a lost limb, cut or dyed hair, a curse) instead of never changing.
*   `engine/StoryPrompts.java` (RECORD_KEEPER): replaced "keep looks exactly as first written" with a list of how often each card line may change (never, rarely on a major plot event, gradually, or whenever it happens).

Compiles; not tested with AI calls (budget spent).

---

## 2026-11-09 20:30:00

**Task:** Let characters' beliefs and morals change gradually, as ooc.ai described for the Reincarnated With an OP Skill story (it tracks belief scores that move with the avatar's actions and proof).

**Changes:**
*   `dto/custom/StoryDtos.java`: the card's Morals line is now "Morals and beliefs", recording the beliefs behind them and how far a belief has started to shift.
*   `engine/StoryPrompts.java` (NARRATOR): pressure alone never breaks morals, but repeated proof, trust in the avatar and what a character lives through shift them gradually, shown step by step; sudden change only for a life-altering moment.
*   `engine/StoryPrompts.java` (RECORD_KEEPER): rewrite the "Morals and beliefs" line one step at a time when a scene moves a belief; never jump to the opposite belief unless the scene was life-altering.

Compiles; not tested with AI calls (budget spent).

---

## 2026-11-09 20:15:00

**Task:** In story 28 the companions never respected the avatar despite rescues, proven power and arguments that turned out right, and the narrator wrote promises for him that it later held against him. Applied ooc.ai's answer for the Reincarnated With an OP Skill story.

**Changes:**
*   `engine/StoryPrompts.java` (NARRATOR): never make the avatar agree, promise or concede unless the player wrote it; end the reply on the request instead, and never hold him to a promise he didn't make.
*   `engine/StoryPrompts.java` (NARRATOR): physical strain from a power appears only when the ability or story bible says it has that cost.
*   `engine/StoryPrompts.java` (NARRATOR): respect follows the evidence and adds up; there is no endless "fair, but not yet"; people who have seen his power rarely threaten him; ruthlessness against a companion's wishes mainly causes fear mixed with respect, a moral companion may pull away, and turning against him is a major plot event.
*   `engine/StoryPrompts.java` (RECORD_KEEPER): being proven right gives +3 to +8; ruthlessness against their wishes gives -5 to -15 with fear in the feeling label; a Stranger whose life was saved leaves Stranger (usually Comrade).

Compiles; not tested with AI calls (budget spent).

---

## 2026-11-09 19:55:00

**Task:** Match the character card's appearance fields to the Amane sheet ooc.ai showed for the Reincarnated With an OP Skill story.

**Changes:**
*   `dto/custom/StoryDtos.java`: The card's Looks line now records height and build, hair, eyes and skin as fixed facts after the attractiveness judgment, and a new Attire line records what they usually wear, so a character looks the same from scene to scene.

---

## 2026-11-09 19:40:00

**Task:** Apply ooc.ai's answers on how it introduces new characters and conveys how attractive they are in the Reincarnated With an OP Skill story (the player could not tell whether a described face was beautiful, plain or ugly).

**Changes:**
*   `engine/StoryPrompts.java`: A new character's first appearance follows ooc.ai's order: who they are in the scene, looks woven into action, clothes and gear, then their first action or line. New rule to make attractiveness clear: say it outright when it matters, show it through others' reactions, or use imagery that carries the judgment; neutral description means plain; beauty named in the premise or the avatar's profile is shown in introductions and how people treat them.
*   `dto/custom/StoryDtos.java`: A card's Looks line starts with how attractive the character is, so it stays consistent.

---

## 2026-11-09 19:20:00

**Task:** Stop characters naming themselves in the third person ("Garazi has three arrows, and they all have names now."), which kept happening in openings even after the first-read rule.

**Changes:**
*   `engine/StoryPrompts.java`: The opening no longer asks for every character to be named. A name reaches the page only when someone calls them by it or they introduce themselves; anyone else stays described ("the archer") until a natural moment. The narrator gets its own rule against third-person self-introductions, split out of the first-read rule.

---

## 2026-11-09 19:05:00

**Task:** Fix an awkward opening line ("That's my last one," she says, almost cheerfully... "Naz, out of arrows. Anyone want to be sentimental?") using ooc.ai's answer on how it handles unclear lines and out-of-place emotions in the Reincarnated With an OP Skill story.

**Changes:**
*   `engine/StoryPrompts.java`: Two narrator rules beside the natural-dialogue rules. Every line must be clear on the first read (no undecodable in-jokes, no lines that could mean several things, no one naming themselves in the third person without a set-up callout), with the Naz line as the bad example. An emotion that clashes with the moment needs a visible reason (coping, bravado, madness), most of all on a character's first appearance, before their personality is known.

---

## 2026-11-09 18:40:00

**Task:** Two-layer records as ooc.ai keeps them: the narrator's full truth, and what the avatar knows (the only layer the player sees). Player edits change both layers.

**Changes:**
*   `db/migration/V29__story_known_layer.sql`: New known column on dt_story_character and dt_story_entry. NULL marks a record from before the change, which still shows in full.
*   `entity/DtStoryCharacter.java`, `entity/DtStoryEntry.java`, their DTOs and mappers: known field.
*   `dto/custom/StoryDtos.java`: CharacterUpdate and EntryUpdate gain known (what the avatar has learned; "Unknown" and "suspected" for the rest). Relationship reasons and wants, and the world state, are written from the avatar's side.
*   `engine/StoryPrompts.java`: Record keeper rule for the two layers, with a worked example, and when something moves from the truth into known.
*   `service/implementation/StoryServiceImpl.java`: Saves known from the record keeper ("Little is known yet." for a new record until it does; reputation is shown in full). The narrator, keeper and planner read both layers; /askai and the records panel read only known. Panel edits write the same text to both layers, as ooc.ai treats them as canon; a character's secret is kept apart. Snapshots for rewinds include known.
*   `ng-ui/src/component/story/StoryRecordsDrawer.tsx`: Labels read "What you know" instead of Card and Details, and the characters tab says edits become true in the story.

---

## 2026-11-09 18:10:00

**Task:** Fix the four issues found in the long story test, using ooc.ai's answers on how it handles them in the Reincarnated With an OP Skill story.

**Changes:**
*   `dto/custom/StoryDtos.java`: Suggestions moved out of the record keeper's StoryLedger into a new StorySuggestions record. CharacterUpdate gains formerName, so a labelled stranger (Gate Clerk) keeps one record when their name is revealed. Small wordless kindness is scored (+2 to +4), and a Stranger's feeling label is their immediate reaction, never the bond name.
*   `engine/StoryPrompts.java`: New SUGGESTER prompt that sees only the avatar sheet and story text. Record keeper rules for small kindness, Stranger feeling labels and one record per person. Narrator length rule gains ooc.ai's cut order (minor reactions, then scenery, keep the avatar's action and what he needs to decide) and summarising long speeches. New lengthMax().
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: suggestStoryReplies on the fast model (role story-suggest).
*   `service/implementation/StoryServiceImpl.java`: Suggestions written by the new call in parallel with the record keeper, from the story text only, so they can't leak secrets or the hidden plan. Record keeper renames a character when formerName matches. A feeling label that only repeats a bond name is dropped. The turn's length reminder warns when the last three replies averaged over the target. A word-level leak filter was tried and dropped: replayed over story 24 it removed 35 of 57 harmless suggestions.

---
## 2026-11-09 16:45:00

**Task:** Story mode iteration loop (ask ooc.ai, apply its rule, test 10 turns, repeat) over six rounds, within a $4.30 test budget.

**Changes:**
*   `engine/StoryPrompts.java`: Never let a scene stall (change it within two replies); varied endings, never "everyone waits"; three to four beats per reply and what to leave out or defer; no pet phrases and varied reply openings; natural dialogue (say what they mean, fragments and aphorisms only rarely) and full-sentence narration; openings skip the rift description and needn't be a killing; never use the avatar's power unless asked; stopped time can carry across replies with a Time flow line, and frozen people neither act nor think; stricter memory and replan criteria for the record keeper.
*   `dto/custom/StoryDtos.java`: Stricter memory and replan descriptions; suggestions are three kinds of path in first person and never repeat the previous ones; world state has a Time flow line.
*   `service/implementation/StoryServiceImpl.java`: Per-turn length reminder; avoid-phrases list built from repeated four-word phrases in recent replies plus known habits; at most one memory every two turns outside turning points; /timeskip refuses only real crises and skips low-stakes pressure; record keeper sees the previous suggestions.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: narrateStory takes a token ceiling and trims a reply that hits it to its last sentence. A tight ceiling was tried as a length control and reverted: the model can use the whole budget before writing and return no text, so the ceiling stays at 8000.

---
## 2026-11-09 14:35:00

**Task:** Story mode gaps filled from ooc.ai answers: cast size, extras vs recurring characters, time and scene pacing, tension for an overpowered avatar, shorter verbatim history and merging old memories.

**Changes:**
*   `engine/StoryPrompts.java`: Narrator rules for tension when the avatar is very powerful, cast size per reply, companions, new NPCs, time and scene cuts; record keeper makes cards only for characters who will matter again; planner adds a problem the power can't solve to each arc; MEMORY_MERGER prompt.
*   `dto/custom/StoryDtos.java`: MergedMemories.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: mergeStoryMemories (fast model).
*   `service/implementation/StoryServiceImpl.java`: Verbatim history cut from 60,000 to 30,000 characters (about 8 turns); past 60 memories the oldest 30 are merged in the background after planning.

---
## 2026-11-09 14:20:00

**Task:** Story mode fixes from a 10-turn test and ooc.ai answers: name leaks, contradicting secrets, too many memories, missing bond types, event-driven re-planning.

**Changes:**
*   `dto/custom/StoryDtos.java`: Structured Knows about the avatar (name only if learned); secrets must be layers of one truth; memories only for turning points; ArcSpec.hiddenTruth; StoryArcPlan.secretFixes; StoryLedger.replan.
*   `engine/StoryPrompts.java`: Narrator and record keeper name rules; layered secrets and always writing one on first appearance; planner writes hidden truths, reconciles or fills secrets, moves the wider world on.
*   `service/implementation/StoryServiceImpl.java`: New characters default to the Stranger bond; planner applies secret fixes and records the hidden truth; re-plans when the record keeper asks (at most every 4 turns) as well as every 10 turns.

---
## 2026-11-09 13:35:00

**Task:** Story mode NPC sheet aligned with ooc.ai after asking it to compare (its relationship system needed no changes).

**Changes:**
*   `dto/custom/StoryDtos.java`: Card adds Morals, Core motivation, Long-term goal, Short-term goal; renames With others to Key relationships and dynamics; Bonds with other characters carry bond type, rough regard, why, wants and how things stand.
*   `engine/StoryPrompts.java`: Record keeper updates NPC-to-NPC bonds by the same rules and refreshes short-term goals; narrator uses short-term goals and morals.

---
## 2026-11-09 13:27:00

**Task:** Story mode relationship points rescaled to match ooc.ai.

**Changes:**
*   `engine/StoryPrompts.java`: Record keeper scale: ordinary moments 1 to 5; deep secret +10 to +20; great risk +15 to +25; life saved or confession +15 to +30; harm -10 to -40; betrayal -20 to -40, or -50 to -70 for a deep bond. Starting points: stranger 0, companion +10 to +30, hostile -10 to -30, established enemy -50 to -80.
*   `dto/custom/StoryDtos.java`: scoreChange description follows the scale.
*   `service/implementation/StoryServiceImpl.java`: Caps changed to +/-5 per ordinary moment, +/-70 at a breakpoint, starting score -80 to +30.

---
## 2026-11-09 13:16:00

**Task:** Story mode relationship pacing, following ooc.ai: no score thresholds, events change the bond, small moments add up, personality sets the pace.

**Changes:**
*   `engine/StoryPrompts.java`: Record keeper rules that the score never decides the bond, small moments can add up to a turning point, and guarded characters warm more slowly.

---
## 2026-11-09 13:15:00

**Task:** Story mode relationships follow ooc.ai: one regard score per character plus a bond type (Comrade, Friend, Love, and so on) read from what happened, starting baselines and bigger jumps at turning points.

**Changes:**
*   `dto/custom/StoryDtos.java`: CharacterUpdate gets breakpoint and bond; scoreChange is the starting score for someone new.
*   `engine/StoryPrompts.java`: Record keeper rules for one score, bond markers, turning points, weighted moments and history; narrator plays each bond as recorded.
*   `service/implementation/StoryServiceImpl.java`: Starting score up to +/-30, normal steps +/-10, breakpoints +/-25; bond stored with the feeling label as "Friend · Growing Trust".

---
## 2026-11-09 13:05:00

**Task:** Story mode records, hidden plot planner, character secrets, settings and a records panel API, plus personality rules learned from ooc.ai.

**Changes:**
*   `src/main/resources/db/migration/V28__story_records.sql`: dt_story gets writing_style, reply_length, world_notes, planned_at_seq; dt_story_character gets secret; new dt_story_entry (faction, lore, place, reputation, arc).
*   `entity/DtStoryEntry.java`, `dto/DtStoryEntryDto.java`, `utility/dtoMapper/DtStoryEntryMapper.java`, `repository/DtStoryEntryRepository.java`: New records table.
*   `entity/DtStory.java`, `entity/DtStoryCharacter.java` (+ DTOs, mappers): New fields. planned_at_seq is read-only to JPA and written by `DtStoryRepository.setPlannedAtSeq`, so stale saves under open-session-in-view can't undo the planner.
*   `dto/custom/StoryDtos.java`: Settings, records panel and edit requests, entry and arc-note updates, character secrets, fuller cards, arc planner output.
*   `engine/StoryPrompts.java`: World (factions, lore, places, resource checks), plot (hidden plan, consequences, callbacks), secrets, fame and rumours, personality rules; PLANNER prompt; writing style and length guides.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: planStoryArcs (story model).
*   `service/StoryService.java`, `service/implementation/StoryServiceImpl.java`: Settings, records view/edit, entries and arc notes applied each turn, snapshots include entries and secrets, background arc planner every 10 turns.
*   `controller/StoryController.java`: /story/settings, /story/records, /story/records/edit.

---
## 2026-11-09 12:10:00

**Task:** Tune free story mode after Sonnet tests: time skips, record keeping, avatar inner voice, scene endings, NPC cards, names and openings.

**Changes:**
*   `src/main/resources/application.properties`: app.anthropic.model.story switched to claude-sonnet-5-5 at the user's request.
*   `engine/StoryPrompts.java`: Avatar inner voice and reputation, new-NPC setup, use of card fields, humour, no narrating other characters' thoughts, never skipping a crisis, varied endings and scene openings; record keeper keeps whereabouts current and writes dated memories.
*   `dto/custom/StoryDtos.java`: Fuller NPC card fields (knowledge, possessions, quirks, fears, bonds), whereabouts include condition and mood, dated memories, first-person suggestions.
*   `service/implementation/StoryServiceImpl.java`: /timeskip refuses to skip an unresolved crisis and never invents avatar decisions; per-story naming flavour and opening situation; "Where and how" label.

---
## 2026-11-09 11:45:00

**Task:** Add a free story mode (chat-style story with no stats, inspired by how ooc.ai plays), alongside the existing novel game.

**Changes:**
*   `src/main/resources/db/migration/V27__story_mode.sql`: New tables dt_story, dt_story_message, dt_story_character, dt_story_memory.
*   `entity/DtStory*.java`, `dto/DtStory*Dto.java`, `utility/dtoMapper/DtStory*Mapper.java`, `repository/DtStory*Repository.java`: Entity, DTO, mapper and repository for each new table.
*   `dto/custom/StoryDtos.java`: Requests, responses and the record keeper's structured output.
*   `engine/StoryPrompts.java`: Narrator, opening, record keeper and /askai instructions.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: narrateStory (multi-turn, cached system + story bible), keepStoryRecords, answerStoryQuestion; new `app.anthropic.model.story` setting.
*   `service/StoryService.java`, `service/implementation/StoryServiceImpl.java`: Story list/create/view/send/retry/delete, slash commands (/relations, /stat, /save, /askai, /continue, /timeskip, /progress, /luckyroll, /daydream), snapshots for rewriting a reply.
*   `controller/StoryController.java`: /story endpoints.
*   `src/main/resources/application.properties`: app.anthropic.model.story=claude-haiku-5-5.

---

## 2026-11-09 12:00:00

**Task:** Fix the follow-up in game 71. After the restart, Zofia and Pell were still in the scenes. The narrator kept them because the recent scenes did, the people extractor listed them present, and the new "the scene showed them here" rule moved them into Tanner's Cellar.

**Changes:**
*   `dto/custom/AiDtos.java`: `PeopleUpdates` has a new `arrived` list, for people the scene shows actually arriving where the avatar is.
*   `engine/WorldRegistrar.java`: Someone recorded at another place counts as present, and moves to the avatar, only if they're listed as arrived. Being listed present alone no longer brings them.
*   Game 71's data in `novel_game`, with the user's go-ahead: Zofia and Pell are now in Veyrand but out of the scene, with a note that they went back to the Guild hut by the gate to wait for the Lame High Orc's bounty.
*   `GameApiIntegrationTest`: `peopleLeftBehindAreNotInTheNextPlacesScenes` covers a slip in the story and a real arrival.

---

## 2026-11-09 11:00:00

**Task:** Fix game 71, where Zofia and Pell turned up in Veyrand three days after the avatar left them at Ashmere Sink. Their "in scene" flags were never cleared when the avatar moved on, and the narrator's list of people present didn't check where anyone was, so the narrator was told they were there.

**Changes:**
*   `engine/GameContextBuilder.java`: Someone is in the scene only if they travel with the avatar or are at the same place. Being flagged present or named in the last scene isn't enough on its own. People elsewhere are listed with where they were last known, under a heading that says they aren't in the scene unless it shows them arriving for a believable reason.
*   `engine/WorldRegistrar.java`: Moving to another place clears "in scene" and "fight ally" for everyone not traveling with the avatar. Anyone the scene shows present moves to the avatar's place.
*   `GameApiIntegrationTest`: New test `peopleLeftBehindAreNotInTheNextPlacesScenes`.

---

## 2026-11-09 10:00:00

**Task:** Add game 71's two missing board jobs, at the user's request, and let untaken jobs come down instead of staying on the sheet forever.

**Changes:**
*   Game 71's data in `novel_game`: Added "Guard the Carter to Lerrow Ford" and "Patch the Barn Wall", both rank E Guild jobs at Veyrand, available, paying 1 sp.
*   `src/main/resources/db/migration/V26__quest_posted_day.sql`, `entity/DtQuest.java`, `dto/DtQuestDto.java`, `utility/dtoMapper/DtQuestMapper.java`: Added `dt_quest.posted_day`. Jobs already available count as posted on their game's current day.
*   `engine/WorldRegistrar.java`: A job is stamped with the day it's posted. One nobody takes is withdrawn after 7 days, or at its deadline if it has one, and a withdrawn job can't be taken. A taken job past its deadline is expired, as before.
*   `service/implementation/StateServiceImpl.java`, `engine/GameContextBuilder.java`: Withdrawn jobs are left out of the sheet and the story helper's view.
*   `GameApiIntegrationTest`: New test `aJobNobodyTakesComesDownAfterAWeekAndLeavesTheSheet`.

---

## 2026-11-09 09:00:00

**Task:** Fix game 71's turn 15. The board showed three E jobs (rats, guarding a carter, patching a barn wall), and only the rat job, the one with named pay, became a quest.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: The extractor reports every job the scene shows on offer, on a board or asked in person, even one only mentioned in passing or with no pay named, using rewardCp 0 for that.
*   `engine/RulesHelper.java`, `engine/WorldRegistrar.java`: A job with no pay named pays the least of its rank (F 20 cp, E 1 sp, D 5 sp, C 20 sp, B 1 gp, A 5 gp, S 20 gp).
*   `GameApiIntegrationTest`: New test `aJobWhosePayIsntNamedPaysTheLeastOfItsRank`.

---

## 2026-11-09 08:00:00

**Task:** Fix game 71's turn 13. The baker guessed "Three loaves, is it?" before the avatar asked, and the narrator said the avatar had 2 sp 91 cp left when the engine had 1 sp 91 cp.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: The narrator shows what the avatar does and says before anyone answers, so nobody answers a request not yet made. It never works out the avatar's money itself.
*   `engine/ActionResolver.java`: Every buy, payment, sale and Guild registration tells the narrator the exact money left.
*   `GameApiIntegrationTest`: `theEngineReadsThePriceAsItWasSaid` also checks the money left.

---

## 2026-11-09 07:00:00

**Task:** Fix game 71, where buying three loaves at "three copper a loaf" was refused as costing 9 sp. Add Adventurers' Guild registration and Guild rank, at the user's request. Checked with stub AI only.

**Changes:**
*   `dto/custom/AiDtos.java`, `engine/ActionResolver.java`: The intent has a new `priceSaid`, the price as it was named. The engine reads the coins from it, including number words, and multiplies a price for one ("a loaf", "each", "a night") by how many. It uses the AI's `moneyCostCp` only when nothing can be read.
*   `src/main/resources/db/migration/V25__guild_membership.sql`, `entity/DtGame.java`, `entity/DtQuest.java`, `dto/DtGameDto.java`, `dto/DtQuestDto.java`, `utility/dtoMapper/DtGameMapper.java`, `utility/dtoMapper/DtQuestMapper.java`: Added `dt_game.guild_rank` (null until registered) and `dt_quest.guild`.
*   `engine/Guild.java` (new): The 10 cp fee, rank F to start, and rank-up by Guild jobs finished and level. From C up a Guild job of the new rank is the promotion test, and S also needs fame 80.
*   `engine/ActionResolver.java`: New `register` action. It needs a Guild clerk present and the fee, and is refused if already registered.
*   `engine/WorldRegistrar.java`: Quests record whether the Guild posted them. A Guild job needs membership and goes by Guild rank, while a private request goes by the avatar's level rank. Finishing a Guild job checks for a promotion.
*   `engine/GameContextBuilder.java`, `service/implementation/AiServiceImpl.java`: The narrator knows the avatar's Guild standing and what the next rank needs. The intent AI recognizes registering, in words or action.
*   `dto/custom/GameDtos.java`, `service/implementation/StateServiceImpl.java`: The status includes `guildRank`.
*   `GameApiIntegrationTest`, `RulesHelperTest`: New tests for reading prices, registering, Guild jobs and promotion.

---

## 2026-11-09 06:00:00

**Task:** Let fame decide what strangers have heard of the avatar, at the user's request, as the exception to "a stranger knows nothing about them".

**Changes:**
*   `engine/RulesHelper.java`: New `fameReach`. From 0 to 19 they're unknown, from 20 locally known as rumor, from 50 known across the region by title, and from 80 famous and often recognized on sight. Always only public deeds and titles.
*   `engine/GameContextBuilder.java`: The narrator's avatar sheet has a "How well known they are" line.
*   `service/implementation/AiServiceImpl.java`: The narrator rule on strangers allows what that line says, as rumor that can be wrong in the details, and never anything private.
*   `RulesHelperTest`: Tests for the fame tiers.

---

## 2026-11-09 05:00:00

**Task:** Fix game 71's turn 10. A gate guard who had just met the avatar knew they had "walked three days", which only the narration had said.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: The narrator rule on what people know now says it outright. A stranger knows nothing of the avatar's journey, fights or belongings until told, and only guesses vaguely from what they see. The editor also fixes a line where someone says an exact fact they couldn't know, turning it into what they could see or guess.

---

## 2026-11-09 04:00:00

**Task:** Fix game 71's turn 7, where taking the tusks claimed both whole corpses on a failed roll. The item AI then gave the tusks anyway, from the story text. Also hide numbers in the calculation that only Appraisal Eye should show. Checked with stub AI only.

**Changes:**
*   `engine/ActionResolver.java`: Taking a part such as tusks, horns or fangs from an unclaimed body is a trophy, not the corpse. No claim or roll is needed, the body stays unclaimed for the others, and each body gives its part once (marked `tusk:taken`). The part is worth 20% of the body. Cutting up a whole unclaimed corpse still claims it first.
*   `engine/Hidden.java` (new), `engine/ActionResolver.java`: Someone else's HP, level, level-gap factor, armor, ward and resistance are stored marked with the sheet section they belong to.
*   `service/implementation/TurnServiceImpl.java`: The calculation panel shows each marked number only once that section is appraised, and `?` until then. Appraising later uncovers past turns. The avatar's own numbers always show.
*   `service/implementation/AiServiceImpl.java`: The intent AI sends taking a part as a harvest that names the part and whose body. The item AI never reports parts the avatar takes from a body themselves: the engine gives or refuses those.
*   `GameApiIntegrationTest`: New tests `takingTheTusksLeavesTheBodyUnclaimed` and `theCalculationHidesWhatOnlyAppraisalShows`. The last entry's test is now `cuttingUpAnUnclaimedCorpseClaimsItFirst`. `calcOf` reads the stored calculation with every number shown.

---

## 2026-11-09 03:00:00

**Task:** Fix game 71, where the player couldn't take the tusks from an orc corpse. In turn 6 the party agreed in talk, but nothing was claimed, and the next harvest was refused because the corpse wasn't the avatar's yet. Checked with stub AI only.

**Changes:**
*   `engine/ActionResolver.java`: Harvesting a corpse nobody owns now claims it first instead of being refused. The claim follows the usual rule: free when no one could still object, such as when the party already agreed, and otherwise a claim roll. A refusal leaves the corpse where it lies, and the same turn doesn't try the claim twice.
*   `dto/custom/AiDtos.java`: `recipientPresent` covers a harvest of a corpse that isn't the avatar's yet, the same way as a claim.
*   `GameApiIntegrationTest`: New test `cuttingTheTusksFromAnUnclaimedCorpseClaimsItFirst`. `anUnclaimedCorpseCannotBeSoldHarvestedOrGiven` is now `anUnclaimedCorpseCannotBeSoldOrGiven`.

---

## 2026-11-09 02:00:00

**Task:** Give Stamina a job. The user's game 71 never spent any, since plain swings and Time Stop don't use it. Plain swings stay free, and Stamina now pays for effort. Checked with stub AI only.

**Changes:**
*   `engine/ActionResolver.java`: A heavy attack (still 20 Stamina a blow) now deals ×1.3 damage at −10 to hit, for blows and physical skills but not spells. Defending in a fight costs 10 Stamina a turn, and with less than that the guard doesn't hold. Both costs appear in the calculation.
*   `dto/custom/AiDtos.java`: The intent's `heavyAttack` is only for a blow with everything behind it, and `defending` says it costs Stamina.
*   `GameApiIntegrationTest`: New tests `defendingCostsStaminaAndTooTiredMeansNoGuard` and `aHeavyAttackLandsHarderButIsEasierToDodge`.

---

## 2026-11-09 01:00:00

**Task:** Let an eye be put out for good, like a lost limb, at the user's request. Checked with stub AI only.

**Changes:**
*   `engine/Limbs.java`: Eyes can be taken, right then left, by the same rules as a limb. One lost eye is −15 to hit for good. Both is blind for good: −30 to hit, 15 easier to be hit, and no running.
*   `engine/ActionResolver.java`: An eye is put out, or burned out by a spell. Enemies and allies who lost eyes aim worse.
*   `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: The intent parser sends eyes through `weakPoint`. The narrator keeps a lost eye blind for good, and a crit that only lands on the eyes still doesn't blind.
*   `RulesHelperTest`, `GameApiIntegrationTest`: New tests, and 2 updated.

---

## 2026-11-09 00:30:00

**Task:** Run a real-AI test of everything since the last one: 5 prologue games of 4 turns each, $0.201. Fix what it found.

**Changes:**
*   `engine/WorldRegistrar.java`: A job now only caps an NPC's level and never raises it. A "knight-errant" in the party had been raised to level 35. An NPC also gets the affinity their spells need, because without it a hex did 1 damage a turn.
*   `engine/ActionResolver.java`: The Time Stop countdown asks for the third person, after the narrator slipped into the first.
*   `service/implementation/AiServiceImpl.java`: A perfect blow leaves no lasting harm the results don't name. A crit on the eyes had been written as blinding the orc.
*   `GameApiIntegrationTest`: Restored 5 tests and their helpers (monster kinds, enemy rolls, prologue orcs, NPC ranks and quest ranks). They were deleted by mistake when the greatsword bonus was removed. Added 2 tests for the fixes.

**Worked in the real-AI test:** taking limbs, the left hand after the right arm, defending, Ward, appraisal blocked by the parser, the party using its skills, poison and bleed, every enemy acting, and surrender.

**Still open:** the prologue is very hard for low-VIT builds. The staff avatar died on turn 3 to one orc's hits of 103, 117 and 235.

---

## 2026-11-08 09:00:00

**Task:** Add Ward, which is to spells what armor is to blows, from gear, INT and LUK. Make skills grow with level, and give spells ×1.3 because they cost MP. Checked with stub AI only.

**Changes:**
*   `engine/RulesHelper.java`: New `wardRating` and `spellMitigation`, using the same curve as armor against the caster's level. New armor weight shares.
*   `engine/SkillTemplates.java`: `spellBase`, `blowMultiplier` and `healAmount` grow with the user's level. Physical skills are ×1.3, 1.6, 2.0 or 2.5 of the plain blow, and spells use a common weapon of the caster's level × 1.3 × 1.0, 1.3, 1.7 or 2.2. Older powers keep their numbers.
*   `engine/ActionResolver.java`: Every spell path is reduced by the target's ward: the avatar's, allies' and enemies'. A monster's ward is its level + INT + LUK, and an NPC with no gear of record wears middle-weight armor. Physical skills and heals use the new scaling, and the staff's own spells get the ×1.3 too.
*   `engine/GameDefs.java`, `dto/custom/AiDtos.java`, `dto/custom/GameDtos.java`, `engine/WorldRegistrar.java`, `service/implementation/StateServiceImpl.java`: New item `wardBase` and an AI `armorWeight` (heavy, medium, light or cloth). The combat numbers include ward.
*   `engine/Appraisal.java`: Sheets show ward.
*   `GameApiIntegrationTest`, `RulesHelperTest`: New and updated tests.

**Numbers check:** a mage's basic bolt lands for about 1.3 to 1.5 times a fighter's common blow against brutes, and about 1.05 times against casters, at every level.

---

## 2026-11-08 08:00:00

**Task:** Build the new balance rules, tuned in the offline fight simulator, at the user's request. The prologue stays as it is. Checked with stub AI only.

**Changes:**
*   `engine/RulesHelper.java`: Armor uses rating ÷ (rating + 40 + 4 × the attacker's level). New soft level gap: ±3 to hit and ±2% damage per level, capped at ±30 and ×0.6–1.4. Common weapon is 50 + level, and common armor is 10 + 2 × level. New rarity multipliers and armor slot shares.
*   `engine/SoulWeaponCatalog.java`: Each soul weapon is a multiple of a good weapon of the avatar's level (katana 2.2, greatsword, revolver and staff spells 2.0, shield 1.5, demon blade 3.0), growing every level. The old ×1–3 multiplier is gone. The katana and revolver cut through half of armor instead of all of it, and the shield blocks 35% and 45% instead of 75% and 90%.
*   `engine/ActionResolver.java`: Every blow and spell uses level-scaled armor and the level gap, and hit chance is capped at 5–99%. Allies and NPCs fight with their weapon or a common one for their level, and wear common armor if they have none of record. The staff's own spells grow with the avatar, and other spells cast through it deal 50% more.
*   `engine/WorldRegistrar.java`, `engine/MonsterKinds.java`, `engine/EncounterDirector.java`: Monsters carry a common weapon of their level, with armor equal to their level. Weapons and armor found take their power from the standard table for their rarity and the avatar's level, not from the AI.
*   `engine/Appraisal.java`: Sheet combat numbers use the same formulas.
*   `GameApiIntegrationTest`, `RulesHelperTest`: Updated to the new numbers, and new checks for the formulas.

**Simulated prologue win rates (level 1, 3 High Orcs, 4 allies):** katana 69%, shield 96%, staff 57%, revolver 49%, demon blade 43%, greatsword 6%.

---

## 2026-11-08 07:00:00

**Task:** Cap crit damage at 300%, chosen by the user after the fight simulator showed guaranteed crits one-shotting anything late in the game.

**Changes:**
*   `engine/RulesHelper.java`: `critDamage` is capped at 3.0, which DEX 50 reaches.
*   `RulesHelperTest`: Tests the cap.

**Still only in the simulator:** the rest of the proposed rule set (standard weapons, armor scaled by level, the soft level gap and soul weapons as a multiple of a good weapon). It waits for the prologue decision.

---

## 2026-11-08 06:30:00

**Task:** Remove the greatsword bonus of +100 HP and +40 armor, at the user's request, so every number follows the same rules.

**Changes:**
*   `engine/SoulWeaponCatalog.java`, `engine/GameStore.java`, `engine/ActionResolver.java`, `service/implementation/GameServiceImpl.java`: Removed the bonus, and restored the weapon's description.
*   `GameApiIntegrationTest`: Removed its test.

---

## 2026-11-08 06:00:00

**Task:** Add ranks F to S for everyone, monster kinds with level ranges and per-enemy variation, NPC strength by job with limits per place, and quest rank rules. Checked with stub AI only.

**Changes:**
*   `engine/Ranks.java` (new): Rank from level, levels by job, limits per place, and a world limit of 3 at S.
*   `engine/MonsterKinds.java` (new): 20 kinds with level ranges, caps on AI-made weapons and armor, and a 3% anomaly chance once a fight.
*   `engine/WorldRegistrar.java`: A monster's level is limited to its kind's range, and the place only picks within it. The old chance of ignoring the place's range is gone. Each spawned enemy rolls its own level and stats. NPC levels are fitted to their job and the place's limits, with `hiddenStrength` for a story secret. Quests are posted only where they fit, one S job at a time, and the Guild won't give a job more than one rank above the avatar unless their fame is 80 or more.
*   `engine/GameStore.java`: New `monsterDef`, `levelOf` and `xpOf`, which use an enemy's own numbers. `engine/ActionResolver.java`, `engine/Appraisal.java`, `engine/GameContextBuilder.java` read them, and the scene and sheet show rank.
*   `service/implementation/GameServiceImpl.java`: The prologue orcs are spawned exactly as written, and the party's levels are 8–12.
*   `dto/custom/AiDtos.java`, entities, DTOs and mappers, `db/migration/V24__kinds_and_ranks.sql`: New fields and columns.
*   `GameApiIntegrationTest`, `RulesHelperTest`: New tests.

**Not checked with the real AI:** whether it fills `levelMin`, `levelMax` and `hiddenStrength` sensibly.

---

## 2026-11-08 05:00:00

**Task:** Enemies hit at full strength, so they are as dangerous as their stats say. The user asked for this so players aren't confused. Checked with stub AI only.

**Changes:**
*   `engine/ActionResolver.java`: Removed the 70% enemy damage scale.
*   `GameApiIntegrationTest`: Updated the defending test, and kept the orcs from acting in 3 tests that are about something else.

**Simulated prologue at full strength:** katana 46%, staff 50%, greatsword with its bonus 42%. Making the avatar and allies sturdier is proposed but not built.

---

## 2026-11-08 04:30:00

**Task:** Make the greatsword sturdier, since its sweep makes every enemy fight back. Tuned in the offline fight simulator. Checked with stub AI only.

**Changes:**
*   `engine/SoulWeaponCatalog.java`: The greatsword gives +100 max HP and +40 armor, multiplied like its damage (×1.5 at weapon level 2, up to ×3). Its level 1 description says so.
*   `engine/GameStore.java`, `engine/ActionResolver.java`, `service/implementation/GameServiceImpl.java`: Max HP, armor and starting HP include it.
*   `GameApiIntegrationTest`: 1 new test. The near-death warning test now uses the katana.

**Simulated prologue win rate:** greatsword 21% before, 84% now. Katana 84% and staff 79%, unchanged.

---

## 2026-11-08 04:00:00

**Task:** Give every enemy a turn, decided by the situation, instead of attacking only when the avatar missed badly. Tuned in the offline fight simulator. Checked with stub AI only.

**Changes:**
*   `engine/ActionResolver.java`: New `enemiesAct`. It runs once per turn after the avatar's steps and replaces `enemyPressure` and the counter on a failed attack. Enemies go for whoever fought them this turn or last, stored in an `engaged_by:` flag. Being struck in stopped time costs an enemy its turn, and a badly hurt enemy may hang back. Enemy damage is 70% of full strength, except for crowds. Defending gives −25 to be hit and half damage.
*   `dto/custom/AiDtos.java`, `service/implementation/AiServiceImpl.java`: New intent field `defending`. New narrator rule to show every enemy's action.
*   `GameApiIntegrationTest`: 4 new tests, and 11 updated for enemies acting every turn.

**Simulated prologue win rate at 70%:** katana 84%, staff 79%, greatsword 21%. The greatsword's sweep makes all three orcs answer the avatar. This is still open with the user.

---

## 2026-11-08 03:00:00

**Task:** Make every burn, poison and bleed follow one rule, including a lost limb's and the katana's. Simulated fights offline to check balance. Checked with stub AI only.

**Changes:**
*   `engine/SkillTemplates.java`: Status damage is a share of the attack power of whatever caused it.
*   `engine/ActionResolver.java`: New `avatarAttackPower`, `othersAttackPower` and `bleed`. Taking a limb and a katana cut at weapon level 2 leave a normal Bleed status. The old bleeding by share of max HP is gone.
*   `engine/GameContextBuilder.java`: Bleeding now shows as a status rather than from the injury.
*   `GameApiIntegrationTest`, `RulesHelperTest`: Updated and new tests.

**Simulation:** Offline, with copies of the formulas, in the session scratchpad. It found that enemies only attack when the avatar misses badly, about 7% of turns, so fights are very easy. If every enemy attacked each turn, the prologue would be nearly unwinnable.

---

## 2026-11-08 02:15:00

**Task:** Make burn, poison and bleed work like the skill that caused them instead of a share of max HP, reduced by affinity. Give each enemy its own sheet. Checked with stub AI only, at the user's request.

**Changes:**
*   `engine/SkillTemplates.java`: Each damaging status takes a share of the tier's base power plus the stat bonus.
*   `engine/ActionResolver.java`: Damage is set when the status lands, using the caster's stat and affinity, then the target's affinity and any weakness. These statuses always land, and other statuses still roll against affinity.
*   `entity`, `dto` and mapper for `DtActiveStatus`, `db/migration/V23__status_damage.sql`: New `damage_per_turn`.
*   `engine/WorldRegistrar.java`: A burn, poison or bleed from the story hurts like a basic skill. Other statuses the story invents still use a share of max HP.
*   `engine/Appraisal.java`: Reveals belong to one enemy, not its whole kind.
*   `GameApiIntegrationTest`, `RulesHelperTest`: New and updated tests.

**Not changed:** bleeding from a lost limb and the katana's bleed still take a share of max HP.

---

## 2026-11-08 01:30:00

**Task:** Make every ordinary skill come from a fixed template, add status effects such as burning, and let NPCs and monsters use their skills in fights. Checked with stub AI only, at the user's request.

**Changes:**
*   `engine/SkillTemplates.java` (new): 13 templates, 4 tiers and 9 statuses. Every number comes from here.
*   `engine/GameDefs.java`, `dto/custom/AiDtos.java`: Powers record their template and status. The AI now gives a template, tier, element, name and description, and no numbers. New `SkillSpec` for NPCs and monsters.
*   `engine/WorldRegistrar.java`: New `registerSkill`. NPC and monster skills are real powers, capped by level. A skill that fits no template isn't created.
*   `engine/ActionResolver.java`: Statuses work on the avatar, allies and enemies. New `tickStatuses` runs before the scene is written. Enemies and allies have a 25% chance to use a ready skill, with a cooldown and no MP or Stamina cost.
*   `engine/GameStore.java`, `entity`, `dto` and mapper for `DtEncounterEnemy` and `DtCharacter`, `db/migration/V22__enemy_statuses.sql`: New enemy `statuses` column. The free-text NPC `skills` column is gone.
*   `engine/GameContextBuilder.java`, `engine/Appraisal.java`: The scene and the sheet list real skills and what they do, and enemies' conditions show their statuses.
*   `service/implementation/TurnServiceImpl.java`: Calls `tickStatuses`.
*   `GameApiIntegrationTest`, `RulesHelperTest`: New tests.

**Not checked with the real AI:** whether it picks sensible templates, and how the narrator writes skills and statuses. Balance hasn't been played. The prologue High Orcs have no skills, so their difficulty is unchanged.

---

## 2026-11-08 00:30:00

**Task:** Stop NPCs and enemies using weapons and skills that aren't on their sheet. Checked with stub AI only, at the user's request.

**Changes:**
*   `engine/GameContextBuilder.java`: Each enemy line now names its weapon and skills, which the narrator never saw before. NPC cards state their only skills, or that they have none.
*   `service/implementation/AiServiceImpl.java`: New narrator rule: everyone but the avatar fights only with what's listed.
*   `dto/custom/AiDtos.java`, `engine/WorldRegistrar.java`: Monsters now get `skills` from the AI, which was always empty before. `npcUpdates` can change an NPC's `gear` when the story does.
*   `engine/WorldRegistrar.java`: Skill Copy only learns what's really on someone's sheet.
*   `engine/Limbs.java`, `engine/Appraisal.java`: An enemy without its weapon arm shows its weapon as dropped.
*   `GameApiIntegrationTest`: 5 new tests.

**Not checked with the real AI:** whether the narrator keeps to the rule. The engine can't block a skill written in the prose.

---

## 2026-11-07 23:45:00

**Task:** Give every NPC and enemy a sheet opened from their name. Sections cost 5 MP each to reveal and stay revealed. Everyone starts with Appraisal Eye, and choosing it makes it max level. Typing an appraisal is refused. Also fixed 3 narration problems from the real-AI limb test. Checked with stub AI only, at the user's request.

**Changes:**
*   `engine/Appraisal.java` (new): Builds the sheet and handles reveals. Only revealed facts leave the server. A monster's reveals hold for its whole kind. Secrets, wounds, wants and fears are never shown.
*   `controller/StateController.java`, `service/GameService.java`, `service/StateService.java` and their implementations: `GET /state/sheet` and `POST /state/reveal`. A reveal takes no turn.
*   `engine/GameStore.java`, `engine/StartingSkillCatalog.java`, `engine/WorldRegistrar.java`: New `appraisalLevel`. Every avatar gets the Eye at creation, and older avatars get it on their next turn.
*   `engine/PlayerInputHelper.java`, `service/implementation/TurnServiceImpl.java`, `engine/ActionResolver.java`: Typed appraisals and `/appraise` are blocked before any AI call. The intent parser catches other wording. The old in-story appraisal is gone.
*   `engine/SceneNames.java`, `dto/custom/GameDtos.java`: Highlights say whose sheet a name opens, and now include people met earlier who aren't in the scene.
*   `entity`, `dto` and mapper for `DtCharacter`, `dto/custom/AiDtos.java`, `db/migration/V21__npc_gear_and_skills.sql`: New NPC `gear` and `skills`, written by the AI. They're shown on the sheet and don't change fights. Older NPCs have neither.
*   `engine/ActionResolver.java`, `engine/EnemyTemplates.java`, `engine/GameContextBuilder.java`, `service/implementation/AiServiceImpl.java`: A missed limb blow names its limb, a limb loss says other limbs are fine, and someone who surrendered stays in the scene.
*   `PlayerInputHelperTest`, `GameApiIntegrationTest`: New tests.

**Not checked with the real AI:** whether it fills `gear` and `skills`, whether the 3 narration fixes work, and how the parser handles other wording for appraising.

---

## 2026-11-07 22:10:00

**Task:** Let the player take a limb from a living enemy, as a real engine result with lasting effects. Enemies can't do this to the avatar or allies yet, by the user's choice. Tested with stub AI only.

**Changes:**
*   `engine/Limbs.java` (new): Which limb a blow means, what's already gone, and what each loss costs. The right arm is the weapon arm.
*   `engine/ActionResolver.java`: An aimed limb blow is 15 points harder to land, unless it can't miss. It takes the limb once blows on that limb add up to 20% of the enemy's full HP, and that blow leaves them alive. A blade cuts it off, the revolver shatters it, blunt weapons crush it and spells ruin it. Lost limbs reduce the enemy's damage, make it easier to hit, stop it running, bleed 5% a turn from the next turn, and give a 50% chance each exchange of breaking. Someone who can't run surrenders instead of fleeing, and a beast fights on. In stopped time the limb stays in place until time starts again. A surrendered prisoner can lose a limb without being executed. A sweep only maims the enemy aimed at. "Until it dies" stays a kill.
*   `engine/GameContextBuilder.java`: The lost limb shows in the enemy's condition, prisoner lists and a person's card, so the narrator can't forget it. `engine/WorldRegistrar.java`: A person who fights again keeps the loss.
*   `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: The intent parser sends limbs through `weakPoint`. New narrator rule: nobody loses a limb unless the results say so, and a lost limb stays lost.
*   `entity`, `dto` and mappers for `DtEncounterEnemy` and `DtCharacter`: New `injuries` field. `db/migration/V20__lost_limbs.sql`: New columns.
*   `GameApiIntegrationTest`, `RulesHelperTest`: 18 new tests.

**Not checked with the real AI:** whether the intent parser fills `weakPoint` for limbs reliably, and how the narrator writes it.

---

## 2026-11-07 19:40:00

**Task:** Make NPC speech sound like real people talking, and make the narrator show details the player writes about a kill, such as beheading. Tested with stub AI only, as the user asked for no real AI test.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: New narrator rule and editor example for everyday spoken English, using the user's real example of a bad line.
*   `engine/ActionResolver.java`: New `carryOutWhatThePlayerWrote` sends the player's action text to the narrator when the avatar kills something. In stopped time the cut is made but nothing comes away until time starts again. The Time Stop rule now gives an example of how witnesses react.
*   `service/implementation/TurnServiceImpl.java`: Wired it in after the actions resolve.
*   `src/test/.../GameApiIntegrationTest.java`: 3 new tests. 305 pass in total.

---

## 2026-11-07 19:15:00

**Task:** Fix enemies falling while time is stopped, reported from game 60. Deleted the test games at the user's request, and checked the fix with two short real AI games, which were then deleted too.

**Changes:**
*   `engine/ActionResolver.java`: A fatal blow in stopped time now tells the narrator the body stays on its feet. "Is dead" waits until time starts again, then a new line says who falls. The Time Stop rule now says frozen bodies don't bleed, flinch or fall until time starts.
*   `src/test/.../GameApiIntegrationTest.java`: 2 new tests. 302 pass in total.

---

## 2026-11-07 18:45:00

**Task:** Fix three problems from the wounds and countdown test, plus what the retest showed. Checked with the real AI in games 53-59, about $0.74 in total for today's tests. Game 55 was deleted because a generated wound implied sexual exploitation of a minor.

**Changes:**
*   `service/implementation/GameServiceImpl.java`: A new game checks that the AI returned 4 party members, asks once more and logs the count if not, and otherwise stops with an error and creates nothing.
*   `engine/PartyRoller.java`, `engine/WorldRegistrar.java`, `service/implementation/TurnServiceImpl.java`: The kind of wound is rolled by the engine, so party members get different kinds.
*   `service/implementation/AiServiceImpl.java`: New wound example and variety rules. A hard rule in the card, prologue and narrator prompts that wounds, secrets and histories are never sexual, and nothing sexual is ever connected with anyone under 18. The cost rule now allows strain from a Countdown line. Every Countdown line must show in the scene.
*   `engine/ActionResolver.java`: Time Stop's Countdown lines now describe the strain for each blow, and the opening count includes the katana's free first strike.
*   `engine/EncounterDirector.java`: Fighting to the end with nobody left no longer creates a new enemy.
*   `src/test/.../GameApiIntegrationTest.java`: 4 new tests. 300 pass in total.

---

## 2026-11-07 18:04:00

**Task:** Add personal wounds to characters and countdown fights. Tested with stub AI only, because the API credits have run out.

**Changes:**
*   `db/migration/V19__npc_wound.sql`, `entity/DtCharacter.java`, `dto/DtCharacterDto.java`, `utility/dtoMapper/DtCharacterMapper.java`: New `wound` column on characters.
*   `dto/custom/AiDtos.java`, `engine/WorldRegistrar.java`, `engine/GameContextBuilder.java`: Cards carry a wound, which is saved and shown to the narrator with the rest of the card. The options AI never sees it.
*   `service/implementation/AiServiceImpl.java`: The card and prologue prompts write a wound. New narrator rules say a wound shows in what people do and is spoken only when the moment earns it, and how to write a Countdown line.
*   `engine/ActionResolver.java`: Adds Countdown lines to the results: blows left in stopped time (5 or fewer), the revolver's last 2 rounds, and when the avatar or an ally is under half health and 1 or 2 hits from going down.
*   `src/test/.../GameApiIntegrationTest.java`: 4 new tests. 296 pass in total.

---

## 2026-11-07 14:45:00

**Task:** Keep improving from real AI play, with odd actions and long games, until the API credits ran out. They ran out at 14:21, at about $5.10 by the game's own tracker since last night's start. Games 36-49 are test games in the real database. Rounds after each fix were tested with the real AI, except the last one, marked below.

**Changes:**
*   `engine/ActionResolver.java`: Things made or found on the spot, the avatar's own clothes, and anything the last scene shows no longer need an inventory entry (the torn hem report), and they change no numbers. A bite, punch or thrown stone is a check that can't kill. Found food and drink is a mouthful. Worn clothes can be offered for sale. Buying with no price named gives nothing. Giving to someone unknown who isn't here means looking for them. People can't be sold. Befriending an animal isn't taming. A mage fighting to the end casts Arcane Bolt. Fighting to the end isn't refused because someone ran.
*   `engine/ActionResolver.java`, `engine/EncounterDirector.java`: Enemies the avatar ran from stay for 15 turns even if the avatar moves, and their allies come back with them. New `giveUpIfAsked`: people stop attacking an avatar who gives up, and monsters don't.
*   `engine/GameContextBuilder.java`: New "Worn out" section names phrases found in 3 of the last 5 scenes, at no AI cost. New "Move things on" section after 8 turns with no change of place, fight or skip. Direction text no longer says he or his for every avatar.
*   `engine/SecretGuard.java`: Catches more ways of pressing the avatar.
*   `service/implementation/AiServiceImpl.java`: Rules for plain speech, threats that arrive or drop, the avatar not answering for the player, searching themself, the soul weapon and options that move the story on. Editor examples from real games. A reply cut off at the limit gets one more try.
*   `service/implementation/GameServiceImpl.java`: Nobody announces their own name in the opening.
*   `src/test/.../GameApiIntegrationTest.java`: 271 tests in this class, 292 in total, all passing.

**Stub tests only, not played with the real AI (the credits ran out first):** a vague attack no longer executing a prisoner or being refused; `giveUpIfAsked`, enemies left behind and the soul weapon wording (their first real games ran out of credit before reaching these cases). The out-of-credit message was checked against the real API.

---

## 2026-11-07 06:10:00

**Task:** Overnight narrator, character and combat improvements from real AI play (games 12-35 in the real database, about $2.37). Real play stopped when the machine ran low on memory, so the last round below was found in the logs of games 32-35 and checked with stub AI only.

**Changes (last round):**
*   `engine/ActionResolver.java`: Saying you reload as an action fills the Rift Revolver. Picking up an object that reached the engine as a harvest needs no corpse and no longer cuts up one the avatar owns. A vague sale ("whatever I don't need") asks which item and lists what's sellable. A crit's outcome now says "a perfect blow" so game words don't reach the prose.
*   `engine/WorldRegistrar.java`: More enemies of a kind already fighting only join if the scene shows them arriving, or they have a named leader. `apply` now takes the scene.
*   `engine/SceneEditor.java`: `usesGameWords` finds game words outside of speech. `tidyQuotes` turns `."` before a lowercase speech tag into `,"`.
*   `engine/GameContextBuilder.java`: The narrator is told how many revolver rounds are loaded.
*   `service/implementation/TurnServiceImpl.java`: Wired the reload. A scene using game words is written once more, like one that leaks a secret.
*   `service/implementation/AiServiceImpl.java`: Rules for no game words, nameless monsters as "it", picking up not being harvest, and `encounterStart` listing only new arrivals. Not yet tried with the real AI.
*   `src/test/.../GameApiIntegrationTest.java`: 7 new tests. 274 pass.

**Changes (earlier rounds tonight):**
*   `engine/EncounterDirector.java` (new): Attacking anyone works. A registered person turns hostile and witnesses react, enemies left behind come back, and an unknown creature gets registered. Unregistered travelers who join become comrades.
*   `engine/SecretGuard.java` (new): Secrets now include the avatar's name, and people stop pressing about powers after asking once, for 25 turns.
*   `engine/ActionResolver.java`: Fights go on during non-attack turns. Fleeing leaves enemies behind alive. Persuasion has goals (surrender, leave, join). Enemies can be recruited as comrades, who have no corpse or inventory entry and can't be romanced. Killing a person is witnessed. A slap can't kill. Allies' results are grouped per exchange.
*   `engine/GameContextBuilder.java`: `sceneDirection` picks who speaks each turn and silences the rest.
*   `engine/SceneEditor.java`, `engine/GameStore.java`, `engine/TurnOptionsGenerator.java`, `engine/WorldRegistrar.java`: Quote repair, power names matched by their words ("stop time"), options aimed at the dead rejected, unregistered locations registered, renaming comrades.
*   `service/implementation/AiServiceImpl.java`: Narrator prompt rebuilt into sections, including the user's good and bad fight examples. `describeCreature` added.
*   `dto/custom/GameDtos.java`, `service/implementation/StateServiceImpl.java`, `docs/game_api.md`: Relationship entries carry `isTraveling`.
*   `ng-ui`: `GameModel.ts`, `CharacterSheet.tsx` ("Traveling with you" badge), `FightReport.tsx` (joined icon).

---

## 2026-11-07 05:40:00

**Task:** Fix two problems from game 11: killing a goblin paid no XP, and "tell her everything" revealed the avatar's powers.

**Changes:**
*   `service/implementation/TurnServiceImpl.java`: Attacking something unrecorded registers it as an enemy first. Each scene is checked for revealed secrets, and written once more if it has any.
*   `engine/SecretGuard.java`: New. Tracks what the player has chosen to reveal and checks spoken lines.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: `describeEnemy`, and a narrator rule about vague telling.
*   `GameApiIntegrationTest.java`: 5 new tests from the real game. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. The guard only reads spoken lines with listed words, so a differently worded confession or one in the narration can still get through.

---

## 2026-11-07 05:00:00

**Task:** Use Haiku for every AI call to keep the cost down, as the user decided, and fix the editor changing what people call each other.

**Changes:**
*   `application.properties`: The editor also uses Haiku.
*   `engine/SceneEditor.java`: Rejects a fix that adds the avatar's name to a line.
*   `service/implementation/AiServiceImpl.java`: The editor never changes what people call each other or adds names, and doesn't give enemies their listed names in dialogue. The rule about unclear enemy names now covers allies only.
*   `service/implementation/TurnServiceImpl.java`, `GameServiceImpl.java`: Pass the avatar's name.
*   `GameApiIntegrationTest.java`: 1 new test, from the real game. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. Haiku hasn't been run as the editor with the real API. The enemy-name rule depends on the AI following it.

---

## 2026-11-07 04:30:00

**Task:** Try Haiku for everything except the scene editor, as the user asked, so they can compare it with Sonnet over a few turns.

**Changes:**
*   `application.properties`: `app.anthropic.model.big-moment` is now Haiku, which covers the narrator, opening, major character cards and story plan. New `app.anthropic.model.editor` stays Sonnet. Setting big-moment back to Sonnet undoes this.
*   `service/implementation/AiServiceImpl.java`: The editor has its own model setting. The narrator's server-side fallback is only sent for Sonnet.
*   `AiServiceSchemaTest.java`, `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. Haiku hasn't been run on these calls with the real API. Sonnet baseline for comparison: game 10.

---

## 2026-11-07 04:10:00

**Task:** Stop the avatar's plan when Time Stop runs out of MP, as the user chose, and repair game 10's corpse deal with the user's approval.

**Changes:**
*   `engine/ActionResolver.java`: When the next blow can't be paid for, time restarts, everyone else acts, and the remaining steps don't happen.
*   `GameApiIntegrationTest.java`, `ng-ui/docs/10-starting-skills.md`, `05-ai-narrator.md`: Updated.
*   Game 10's data in `novel_game`: Added 4 High Orc Tusks to Afiq test 3 at 1 silver each, and gave the last unclaimed corpse to Dunya Varrec, who now has 3. The game's turn was checked first and hadn't moved. Its autosave isn't updated until the next turn is played.

**Checks:** Automated tests with a stand-in AI only. The repair was read back from the database.

---

## 2026-11-07 03:50:00

**Task:** Fix corpse deals from game 10: tusks handed over never reached the inventory, one corpse stayed unclaimed, and a claim under the avatar's first name was ignored.

**Changes:**
*   `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: The extractor was told never to report harvested parts, which also blocked parts someone else hands over. It now reports those, and reports a deal's corpses in full when it's agreed.
*   `engine/WorldRegistrar.java`: A first name counts as the avatar's name. Monster parts stay priced as materials. A person saying their name counts in that same turn, with no AI needed.
*   `service/implementation/TurnServiceImpl.java`: Calls the name check.
*   `GameApiIntegrationTest.java`: 3 new tests.

**Checks:** Automated tests with a stand-in AI only. Game 10's saved data was not changed.

---

## 2026-11-07 03:20:00

**Task:** Add an editing step for scenes, because the narrator can't reliably catch its own unclear lines, as the user chose.

**Changes:**
*   `engine/SceneEditor.java`: New. Applies only exact sentence swaps, and keeps the scene if the editor fails.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: `editScene` on Sonnet with a small input, returning fixes rather than a new scene.
*   `service/implementation/TurnServiceImpl.java`, `GameServiceImpl.java`: Run it after every scene, including the opening.
*   `db/migration/V18__scene_edits.sql`, `DtTurn`, `DtTurnDto`, `DtTurnMapper`: Save what changed.
*   `GameApiIntegrationTest.java`, `AiServiceSchemaTest.java`: 3 new tests and the schema check. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. Not run against the real AI, so its quality, time and cost aren't known until the user plays.

---

## 2026-11-07 02:50:00

**Task:** Fix three problems from game 8: unclear dialogue lines ("Please stop helping it", "Stone,"), corpses staying unclaimed after the party said "take them", and good suggested replies being thrown out.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: Dialogue rules: say the whole thought, no one-word or echoed lines, obvious jokes, no forced favorite subjects, and a silent reread before finishing. Card and prologue rules limit voices to one light habit. The extractor reports when people agree a corpse is the avatar's.
*   `engine/WorldRegistrar.java`: A corpse claim under the avatar's name gives it to the avatar.
*   `engine/TurnOptionsGenerator.java`: Only replies that need the dead to be alive are thrown out. The saved rejections showed it was removing replies about tusks and swords.
*   `dto/custom/AiDtos.java`, `docs/game_api.md`: Updated.
*   `GameApiIntegrationTest.java`: 2 new tests, using the real lines from game 8.

**Checks:** Automated tests with a stand-in AI only, which can't judge wording. Existing games keep their saved cards.

---

## 2026-11-07 02:20:00

**Task:** Make suggested replies clear on their own, after one in game 8 told Kestrin "don't argue with me about that arm" when she'd never argued with Afiq.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: New rule for the options AI.
*   `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only, which can't judge wording. The game can't enforce this rule, so it depends on the AI following it.

---

## 2026-11-07 02:10:00

**Task:** Fix suggested replies: game 8 turn 1 offered only one, and it spoke to a dead orc.

**Changes:**
*   `engine/TurnOptionsGenerator.java`: Tells the AI who is dead or gone, throws out replies treating the dead as alive, gets a second try when fewer than 3 are left, and saves and logs what it threw out.
*   `service/implementation/AiServiceImpl.java`: Options must respond when the scene ends on a question, and don't target the dead. The narrator makes a death plain.
*   `db/migration/V17__rejected_options.sql`, `DtTurn`, `DtTurnDto`, `DtTurnMapper`, `DtEncounterEnemyRepository`: Support for the above.
*   `GameApiIntegrationTest.java`: 3 new tests. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. The cause of game 8's missing replies was inferred, because rejected ones weren't saved then; they are now.

---

## 2026-11-07 01:40:00

**Task:** Time each AI call and each whole request, as the first step in reducing the wait. Let the narrator paraphrase the player's speech to fit the avatar's details, as the user asked.

**Changes:**
*   `db/migration/V16__ai_timing.sql`: `dt_ai_usage` gains `duration_ms` and `request_ms`. The entity, DTO and mapper follow.
*   `engine/AiUsageTracker.java`: Records each call's time, the request's total, and logs one timing line per request.
*   `service/implementation/AiServiceImpl.java`: Times each call. The speech rule now allows paraphrasing with the same meaning, intent, tone and target.
*   `service/implementation/TurnServiceImpl.java`, `GameServiceImpl.java`: Start the request timer.
*   `GameApiIntegrationTest.java`: 1 new test. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only, so no real timing data exists until the user plays.

---

## 2026-11-07 01:20:00

**Task:** Make NPCs keep their theories about how the avatar does what they've seen.

**Changes:**
*   `db/migration/V15__npc_theories.sql`: `dt_character.avatar_theory`. The entity, DTO and mapper follow.
*   `dto/custom/AiDtos.java`, `engine/WorldRegistrar.java`: The people step reports a theory, and an empty one keeps what they already hold.
*   `engine/GameContextBuilder.java`: The narrator sees it for people in the scene and away. The player view doesn't include it.
*   `service/implementation/AiServiceImpl.java`: Rules for reporting theories and for keeping them.
*   `GameApiIntegrationTest.java`: 1 new test. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. Whether the real AI reports and reuses theories isn't verified.

---

## 2026-11-07 01:00:00

**Task:** Make witnesses of Time Stop speak more clearly, and let them guess at what they saw. An earlier rule of mine stopped them guessing at all.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: People can't know the avatar's powers but can guess aloud. Added rules for naming the specific impossible thing, using when and how, finishing the thought, and guessing from each person's own background.
*   `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only, which can't test what the narrator writes. Not run against the real AI.

---

## 2026-11-07 00:45:00

**Task:** Make every blow during Time Stop a guaranteed crit, as the user chose.

**Changes:**
*   `engine/ActionResolver.java`: A strike while time is frozen always crits, with no crit roll.
*   `engine/StartingSkillCatalog.java`: Description updated.
*   `GameApiIntegrationTest.java`: Updated for the new damage.
*   `ng-ui/docs/10-starting-skills.md`, `01-core-attributes.md`: Updated.

**Checks:** Automated tests with a stand-in AI only.

---

## 2026-11-07 00:30:00

**Task:** Make critical hits depend only on crit chance, so typing a body part can't give unlimited crits. A crit lands on a weak point, and the narrator says where.

**Changes:**
*   `engine/ActionResolver.java`: Aiming no longer gives a crit or a hit penalty. Added `critSpot`, which uses the part aimed for if it's a real weak point, otherwise a random one, and "a vital spot" for an undiscovered boss weak point. The engine results say where a crit lands, or that an aimed blow missed that spot.
*   `engine/RulesHelper.java`: `hitChance` loses the aiming penalty.
*   `engine/SoulWeaponCatalog.java`: Katana text updated.
*   `service/implementation/AiServiceImpl.java`: Narrator rule for crits and non-crits.
*   `GameApiIntegrationTest.java`, `RulesHelperTest.java`: Updated, with 2 new tests.
*   `ng-ui/docs/01-core-attributes.md`, `14-soul-weapons.md`, `06-open-questions.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. Not played with the real AI, and this slows kills a lot, which the user should judge.

---

## 2026-11-06 23:50:00

**Task:** Replace Time Stop's action count with paying MP per blow, as the user chose.

**Changes:**
*   `engine/StartingSkillCatalog.java`: 40 MP to stop time, and 20, 17, 15, 12 or 10 MP per blow by skill level. New description and level text.
*   `engine/ActionResolver.java`: The freeze lasts until the plan ends or the next blow can't be paid for. A sweep is one blow, bosses cost double, the player can keep MP back, and XP waits for time to restart. Replaces the rule that halved actions against bosses.
*   `dto/custom/AiDtos.java`, `service/implementation/AiServiceImpl.java`: Intent rules for free movement, for other deeds costing a blow, and for MP to keep.
*   `GameApiIntegrationTest.java`: 4 new tests, others updated for the new costs.
*   `ng-ui/docs/10-starting-skills.md`, `06-open-questions.md`, `05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only. The costs are first guesses that haven't been played.

---

## 2026-11-06 23:30:00

**Task:** Armies attack when the player talks or waits, not only when they attack.

**Changes:**
*   `engine/ActionResolver.java`: A crowd presses at the end of any turn it hasn't already attacked in, including /continue.
*   `GameApiIntegrationTest.java`: 1 new test. `ng-ui/docs/05-ai-narrator.md`: Updated.

**Checks:** Automated tests with a stand-in AI only.

---

## 2026-11-06 23:00:00

**Task:** Fix repeated enemy names once the marks run out, and add armies.

**Changes:**
*   `db/migration/V14__enemy_crowds.sql`: `dt_encounter_enemy` gains `headcount`, `start_headcount` and `chief_enemy_id`. The entity, DTO and mapper follow.
*   `engine/WorldRegistrar.java`: Every name in use is checked, including prisoners'. A group over 8 becomes a chief, two champions and one crowd.
*   `engine/ActionResolver.java`: Crowd damage, count, attacks, morale and XP. Instant kills, bleeding and stuns don't apply to a crowd, and it leaves no corpses.
*   `engine/GameContextBuilder.java`, `engine/SceneNames.java`, `service/implementation/AiServiceImpl.java`: Crowds are shown by count, and their short names are marked. Added narrator and extractor rules.
*   `GameApiIntegrationTest.java`: 8 new tests.
*   `docs/game_api.md`, `ng-ui/docs/05-ai-narrator.md`: Documented.

**Checks:** Automated tests with a stand-in AI only. Not run against the real AI, and the balance numbers are first guesses that haven't been played.

---

## 2026-11-06 22:10:00

**Task:** Fix six problems the user found in games 6 and 7: names the avatar hasn't been told in suggested replies, hard-to-read narration, a hard-to-read calculation, enemies that can't be told apart, "repeatedly until it dies" being ignored, and a surrender the scene hid.

**Changes:**
*   `db/migration/V13__turn_highlights.sql`: `dt_turn` gains `highlights` and `fight_report`. `DtTurn`, `DtTurnDto` and `DtTurnMapper` follow.
*   `engine/SceneNames.java`: New. Works out which names in a turn are allies, enemies or others.
*   `engine/WorldRegistrar.java`: Group enemies get a mark instead of a number. Records whose names the avatar has been told.
*   `engine/ActionResolver.java`: `untilDown` attacks stay on one enemy. Nobody else acts until time restarts. A blow with no enemies left kills whoever surrendered, whatever the player called them. Added `reportFight`, plainer surrender and flee instructions, and looser enemy name matching. Reworded the calculation into blocks.
*   `engine/TurnOptionsGenerator.java`: Lists names not yet told and drops any option that uses one.
*   `engine/GameContextBuilder.java`: The player view lists who has surrendered.
*   `service/implementation/AiServiceImpl.java`: Plain-language and dialogue rules, one fixed name per enemy, every listed blow shown, intent rules for `untilDown` and exact target names, and `namesToldToAvatar`.
*   `service/implementation/TurnServiceImpl.java`, `GameServiceImpl.java`, `dto/custom/GameDtos.java`, `dto/custom/AiDtos.java`: `highlights` and `fightReport` in the API; new AI fields.
*   `GameApiIntegrationTest.java`: 6 new tests from the real games. Updated for the new calculation wording, with fixtures keeping numbered names.
*   `docs/game_api.md`, `ng-ui/docs/05-ai-narrator.md`: Documented.

**Checks:** 211 automated tests pass with a stand-in AI, and a sample calculation was read by hand. Not run against the real AI, so the writing, enemy names and name rules aren't verified in play. The UI work was requested from the ng-ui session and isn't confirmed here.

---

## 2026-11-06 20:30:00

**Task:** Give NPCs common sense, and let the player keep their powers secret without people getting angry about it.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: The narrator now silently reasons through what each person noticed, concludes, risks and wants before writing. Added common-sense rules, and a rule that people may ask once about the avatar's powers and let it go if they dodge. Removed the rules that forced a witness to speak up, repeat the question and trust the avatar less, and that made everyone respond in every scene. Sample lines are never used as dialogue, and signature words are rare. The world frame states what ordinary people believe about orcs, mercy and other people's secrets. The extractor no longer lowers friendship or affection for not explaining.
*   `engine/ActionResolver.java`: The end-of-fight instruction asks for a sensible aftermath instead of ordering everyone to question the avatar.
*   `GameApiIntegrationTest.java`: Updated for the new wording.
*   `ng-ui/docs/05-ai-narrator.md`: Documented.

**Checks:** Automated tests only. The user is testing this with the real AI themselves, as they asked, so how it reads in play isn't verified yet.

---

## 2026-11-06 19:00:00

**Task:** Make the story feel alive: Sonnet narration calling the avatar by name, full character cards, enemy templates and morale, traveling companions, NPC-given titles, and orders to allies. Fixes the problems found in the user's game 4.

**Changes:**
*   `db/migration/V12__npc_cards.sql`: Card and status columns on `dt_character`, template and morale columns on `dt_encounter_enemy`, and a new `dt_title` table. All have defaults, so older saves still restore.
*   `entity/DtTitle.java`, `dto/DtTitleDto.java`, `utility/dtoMapper/DtTitleMapper.java`, `repository/DtTitleRepository.java`: New. `DtCharacter` and `DtEncounterEnemy` and their DTOs and mappers gained the new columns.
*   `engine/EnemyTemplates.java`: New. 19 fixed short cards for nameless enemies.
*   `engine/PartyRoller.java`: New. Rolls the opening party's roles, temperaments, history and tension, and passes on earlier names to avoid.
*   `engine/ActionResolver.java`: Friendship and the aftermath scene when a fight ends; morale, fleeing, surrender and executing prisoners; orders to allies; counting Time Stop witnesses; throat and neck as one weak point; refusing attacks on anyone dead or gone.
*   `engine/WorldRegistrar.java`: Card tiers and writing, spawning with templates and named leaders, who's in the scene, moods, titles, and traveling.
*   `engine/GameContextBuilder.java`: Full cards only for people in the scene, a short line for others, enemy cards, surrendered enemies and titles.
*   `engine/RulesHelper.java`: `obedienceChance`, and the fight friendship amounts.
*   `service/implementation/AiServiceImpl.java`: Sonnet for all narration and the opening party. Third person by name, player speech kept word for word, rules for cards, invented people, names, wounds, invented costs and repetition, a style example, and two new calls (`extractPeople`, `writeCard`).
*   `service/implementation/TurnServiceImpl.java`: Asks about a deed typed without asterisks, updates people and writes cards each turn (a failure there doesn't lose the turn), and applies off-screen actions.
*   `service/implementation/GameServiceImpl.java`: Opening party from rolled ingredients, with cards.
*   `controller/StateController.java`, `service/StateService.java`, `service/implementation/StateServiceImpl.java`, `dto/custom/GameDtos.java`: `GET state/titles`.
*   `service/implementation/SnapshotServiceImpl.java`: Saves include `dt_title`.
*   `dto/custom/AiDtos.java`, `engine/GameDefs.java`: New AI reply formats, and monster `kind`.
*   `docs/game_api.md`, `ng-ui/docs/05-ai-narrator.md`, `ng-ui/docs/03-relationships.md`: Documented. The Titles menu was requested from the ng-ui session.
*   `GameApiIntegrationTest.java`, `AiServiceSchemaTest.java`: 26 new tests, and helpers so older tests see the plain rules.

**Checks:** All 205 automated tests pass. Two real playthroughs ran on the scratch database with the real AI, using the player's own game 4 inputs, plus 4 extra openings. The first found an orc surrendering on the first hit, a fled orc coming back, enemies quoting template lines word for word, and a missed plain-text action; all four were fixed, and the second run confirmed all but the fled orc, which only automated tests cover. Measured: about $0.045 per turn, $0.10 per new game, 20-45 seconds per turn, about 85 seconds for a new game. Traveling, named bad guys, off-screen actions and an order being obeyed were only tested with a stand-in AI, and no title came up naturally in either run, though detection worked on sample scenes with the real AI. No game data in `novel_game` was changed; `V12` applies to it on the next restart.

---

## 2026-11-06 16:10:00

**Task:** Make the player's "if X, then Y" plans respect the condition, instead of running every step or turning into a whole-fight loop.

**Changes:**
*   `dto/custom/AiDtos.java`: `IntentAction` gained `condition`, with a constructor for steps that always happen.
*   `engine/ActionResolver.java`: Each conditional step is checked just before it runs, against the engine's own results: `target_died`, `target_survived`, `attack_hit`, `attack_missed`, `can_afford`, `time_stop_left`. `unknown` stops the plan at that step. A conditional step no longer blocks a turn up front, and is skipped if it can't be paid for or its target is gone. The narrator is told once per stopped chain that the step doesn't happen. Plans with no conditions behave as before.
*   `service/implementation/AiServiceImpl.java`: The intent parser sets conditions, expands "repeat on the next" into one conditional attack per enemy, keeps `wholeFight` for plainly fighting to the end, and uses flee only for escaping a fight.
*   `GameApiIntegrationTest.java`: 7 new tests.
*   `ng-ui/docs/05-ai-narrator.md`: Documented the rule.

**Checks:** All automated tests pass. Temporary live checks with the real AI (since deleted): the player's own sentence parsed the same way in 6 of 6 runs, the other sample sentences got the expected conditions, and in 3 of 3 test scenes the narrator didn't move on to the skipped target.

---

## 2026-11-06 15:40:00

**Task:** Fix "You can't use Katana — you don't have one", which blocked a turn when the intent parser read drawing the soul weapon as equipping an item.

**Changes:**
*   `engine/ActionResolver.java`: Added `withSoulWeaponInHand`, applied before both the blocking check and resolving. If the parser names the avatar's own soul weapon as an item or an unknown power, drawing or sheathing it is free, and using it in a fight is one attack. Other weapons and unlearned powers are still refused, and selling, giving or dropping it is still refused.
*   `service/implementation/AiServiceImpl.java`: The intent parser is told the soul weapon is neither an item nor a power.
*   `GameApiIntegrationTest.java`: 3 new tests. `soulWeaponIsNotAnItemAndCannotBeTaken` used to expect taking off the weapon to be refused; it now expects sheathing to work and the weapon to stay bound.

**Checks:** All automated tests pass. The player's exact sentence, parsed 6 times by the real AI through a temporary test (since deleted), gave no equip action. Those runs also showed that "if that orc dies, go to the next" is read inconsistently; that isn't changed here and was reported to the user.

---

## 2026-11-06 15:10:00

**Task:** Make NPCs react to and remember extraordinary things they witness, such as Time Stop, instead of accepting them. Make saving a life count properly, and give Affection a way to move.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: Narrator rules: a person knows only what they saw, heard or were told, and the avatar's sheet is hidden from the world; witnesses react in the same scene; at least one raises it aloud in the first calm scene and again later if unexplained; people treat the avatar according to what they've seen. Extractor rules: when to use `npcLearns`; report each event once; saving a life is major for everyone in that danger; when Affection moves. Summary rules: keep what witnesses perceived apart from what only the avatar knows.
*   `engine/ActionResolver.java`: Time Stop's result says how it looks from outside, and that the freeze ends within the scene.
*   `engine/GameContextBuilder.java`: The narrator and extractor now see each NPC's likes, dislikes and attitude to romance, which were stored but never sent.
*   `engine/WorldRegistrar.java`: Added `recordWitnessed`; an NPC isn't given the same knowledge twice.
*   `service/implementation/GameServiceImpl.java`: New games record the party seeing the avatar fall from the rift.
*   `GameApiIntegrationTest.java`: 3 new tests.
*   `ng-ui/docs/05-ai-narrator.md`: Documented the rules.

**Checks:** All automated tests pass. A temporary live check with real AI calls (since deleted) showed a witness asking directly in 6 of 6 first calm scenes, up from about 1 in 3 before the rule was tightened. A clerk who wasn't present knew nothing, and all four rescued party members got friendship. Repeat questioning across many turns wasn't tested. No game data was changed.

---

## 2026-11-06 14:40:00

**Task:** Fix items bought in quantity storing the total paid as the price of one, which overstated their sell value and allowed buying and reselling for a profit.

**Changes:**
*   `engine/ActionResolver.java`: An item's price is now the price paid divided by how many were bought.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added a test.
*   Data: set Black Bread in game 3 to 3 cp, at the user's request.

---

## 2026-11-06 14:20:00

**Task:** Close the loophole that let any plain item be eaten as food.

**Changes:**
*   `engine/ActionResolver.java`, `engine/RulesHelper.java`: A carried item must be marked as food or plainly named as food; purchases with a food name count as food.
*   `service/implementation/AiServiceImpl.java`: Purchases of food always get a size.
*   `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rule.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 14:00:00

**Task:** Fix inventory failing for games saved before food existed, and stop unexpected errors showing technical text to players.

**Changes:**
*   `engine/GameDefs.java`: Fields missing from older saved definitions now read as 0 or false.
*   `exception/GlobalExceptionHandler.java`: Unexpected errors are logged, and players get a plain message.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 13:30:00

**Task:** Add hunger and tiredness, with food sizes that decide how long the avatar stays full.

**Changes:**
*   `src/main/resources/db/migration/V11__needs.sql`, `entity/DtCharacter.java`, `dto/DtCharacterDto.java`, `utility/dtoMapper/DtCharacterMapper.java`: Added the two clocks.
*   `engine/RulesHelper.java`, `engine/GameStore.java`, `engine/GameDefs.java`: Added the stages, their effects and food sizes.
*   `engine/ActionResolver.java`: Added the eat action, starving, collapsing, and eating carried food during a skip.
*   `engine/WorldRegistrar.java`, `engine/GameContextBuilder.java`, `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: Told the AI about food and the avatar's condition.
*   `service/implementation/StateServiceImpl.java`, `GameServiceImpl.java`, `TurnServiceImpl.java`, `dto/custom/GameDtos.java`: Added `needs` to the status and started the clocks for new games.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 12:50:00

**Task:** Track things paid for by time, so a room paid for 3 nights really ends after them.

**Changes:**
*   `src/main/resources/db/migration/V10__bookings.sql`, `entity/DtBooking.java`, `dto/DtBookingDto.java`, `utility/dtoMapper/DtBookingMapper.java`, `repository/DtBookingRepository.java`: Added bookings.
*   `engine/GameStore.java`, `engine/ActionResolver.java`: Paying for nights books them, and sleeping in a paid room needs a running booking.
*   `service/implementation/SnapshotServiceImpl.java`: Saves include bookings.
*   `engine/GameContextBuilder.java`, `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: Told the AI about bookings.
*   `service/implementation/StateServiceImpl.java`, `dto/custom/GameDtos.java`: Added `bookings` to the status.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 12:20:00

**Task:** Track real AI usage and estimated cost per call, turn and role.

**Changes:**
*   `src/main/resources/db/migration/V9__ai_usage.sql`, `entity/DtAiUsage.java`, `dto/DtAiUsageDto.java`, `utility/dtoMapper/DtAiUsageMapper.java`, `repository/DtAiUsageRepository.java`: Added the usage table.
*   `engine/AiUsageTracker.java`: Collects calls and saves them after the request, so rolled-back turns still count.
*   `service/implementation/AiServiceImpl.java`, `TurnServiceImpl.java`, `GameServiceImpl.java`, `ChatServiceImpl.java`, `SnapshotServiceImpl.java`: Recorded usage; deleting a game keeps its usage rows.
*   `service/StateService.java`, `service/implementation/StateServiceImpl.java`, `controller/StateController.java`, `dto/custom/GameDtos.java`: Added `state/aiUsage`.
*   `docs/game_api.md`: Documented the endpoint.
*   `src/test/`: Added usage tests.

---

## 2026-11-06 11:50:00

**Task:** Make NPCs behave like people who know their job: asking follow-up questions and listing real choices with prices, which stay the same later.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: Added the NPC behavior rule, recording of price lists as facts, and total prices for several nights or items.
*   `D:/Workspace/personal/ng-ui/docs/05-ai-narrator.md`: Documented the rule.

---

## 2026-11-06 11:30:00

**Task:** Make the world charge for goods and services: people name a price and wait for payment, and services can be paid for without adding an item.

**Changes:**
*   `service/implementation/AiServiceImpl.java`: Added typical prices and the rule to charge for things; told the intent parser about paying.
*   `engine/ActionResolver.java`, `dto/custom/AiDtos.java`: Added the pay action.
*   `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 11:00:00

**Task:** Expose what changed each turn and a full ledger, so the player can see where money and XP came from.

**Changes:**
*   `src/main/resources/db/migration/V8__stat_log_day.sql`, `entity/DtStatLog.java`, `dto/DtStatLogDto.java`, `utility/dtoMapper/DtStatLogMapper.java`, `repository/DtStatLogRepository.java`: Added the in-game day and the ledger query.
*   `engine/StatChangeHelper.java`: Added player wording for the log.
*   `engine/ActionResolver.java`, `engine/WorldRegistrar.java`, `engine/GameStore.java`: Logged level-ups and fame, and reworded damage and power costs.
*   `service/implementation/TurnServiceImpl.java`: Added `changes` to turns and history; unexplained HP, MP and Stamina changes are logged so a turn's entries add up.
*   `service/StateService.java`, `service/implementation/StateServiceImpl.java`, `service/implementation/GameServiceImpl.java`, `controller/StateController.java`, `dto/custom/GameDtos.java`: Added `state/ledger` and the new fields.
*   `docs/game_api.md`: Documented the API.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 10:30:00

**Task:** Corpses no longer become the avatar's automatically: a kill leaves them unclaimed, and they must be claimed, with party members able to object or take their own.

**Changes:**
*   `src/main/resources/db/migration/V7__unclaimed_corpses.sql`, `entity/DtEncounterEnemy.java`, `dto/DtEncounterEnemyDto.java`, `utility/dtoMapper/DtEncounterEnemyMapper.java`, `repository/DtEncounterEnemyRepository.java`: Added where an unclaimed corpse lies.
*   `engine/ActionResolver.java`: Added the claim action, with a persuasion roll when others could object.
*   `engine/WorldRegistrar.java`, `dto/custom/AiDtos.java`: NPCs can take unclaimed corpses; unclaimed corpses are lost when the avatar leaves.
*   `engine/GameContextBuilder.java`, `service/implementation/AiServiceImpl.java`, `StateServiceImpl.java`, `dto/custom/GameDtos.java`: Told the AI and the status panel about unclaimed corpses.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added claim tests and changed the owned-corpse setup to claim first.

---

## 2026-11-06 10:00:00

**Task:** Add give and drop actions, so ownership really moves and a given corpse can't be sold afterwards.

**Changes:**
*   `engine/ActionResolver.java`: Added both actions and their blocking, with a soul weapon message that also covers selling.
*   `engine/GameContextBuilder.java`: The AI sees what NPCs own.
*   `dto/custom/AiDtos.java`, `service/implementation/AiServiceImpl.java`: Added the actions to the intent parser, and told the narrator and state extractor about them.
*   `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests.

---

## 2026-11-06 09:30:00

**Task:** Replace story-only sales with owned items: the avatar can only sell what they own, the engine sets the price before the scene is written, and big things like corpses stay at a place.

**Changes:**
*   `src/main/resources/db/migration/V6__owned_items.sql`, `entity/DtInventory.java`, `dto/DtInventoryDto.java`, `utility/dtoMapper/DtInventoryMapper.java`, `repository/DtItemRepository.java`: Added where an owned item is stored.
*   `engine/ActionResolver.java`: Added the sell and harvest actions, and corpses left by kills.
*   `engine/GameStore.java`, `engine/GameContextBuilder.java`, `engine/RulesHelper.java`: Added lookups of owned items, and the values and price limits.
*   `engine/WorldRegistrar.java`: The AI can no longer report sale money, create corpses or parts, or raise an item's price.
*   The narrator now sees what owned things sell for, so quoted prices match what the engine pays.
*   `service/implementation/AiServiceImpl.java`, `StateServiceImpl.java`, `dto/custom/AiDtos.java`, `dto/custom/GameDtos.java`: Updated the prompts and the inventory panel.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added owned-item tests.
*   Data: set Afiq's money in game 3 to 350 cp, at the user's request, with a matching money log entry.

---

## 2026-11-06 09:00:00

**Task:** Fix quest and sale payments never reaching the player: the engine rejected sales of unregistered story materials, the AI repeated payments across turns, and the narrator was vague about amounts.

**Changes:**
*   `engine/WorldRegistrar.java`: Allowed sales of unregistered materials up to 200 cp × level; recorded granted money in the calculation.
*   `engine/GameContextBuilder.java`: Lists recent applied money changes for the AI.
*   `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: The narrator states exact amounts; extraction reports only newly received money.
*   `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the money rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added money tests.

---

## 2026-11-06 05:50:00

**Task:** Replace the avatar's appearance with details (personality and appearance). The narrator rephrases player input to fit them, and suggested options are based on them.

**Changes:**
*   `dto/custom/GameDtos.java`, `service/implementation/GameServiceImpl.java`: Renamed the API field to `details`.
*   `engine/GameContextBuilder.java`: Labelled the details for the AI.
*   `service/implementation/AiServiceImpl.java`: Added the rephrasing rule and based options on the details.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/00-overview.md`, `05-ai-narrator.md`, `08-progression.md`, `09-story-and-world.md`: Documented the change.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests and updated request bodies.

---

## 2026-11-06 05:30:00

**Task:** Remove Time Stop's daily limit, and give the status panels detailed combat numbers, item stats, and every level of the weapon and starting skill.

**Changes:**
*   `engine/ActionResolver.java`: Removed the Time Stop limit; added `combatStats`, using one weapon lookup shared with combat.
*   `engine/StartingSkillCatalog.java`, `engine/SoulWeaponCatalog.java`, `engine/RulesHelper.java`: Updated Time Stop's text; added level lists with what's unlocked.
*   `service/implementation/StateServiceImpl.java`, `dto/custom/GameDtos.java`: Added the new fields to the status, inventory and powers panels.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/10-starting-skills.md`: Documented the changes.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added tests and updated the Time Stop ones.

---

## 2026-11-06 05:00:00

**Task:** Suggest 3 responses after every turn, so the player can choose instead of typing.

**Changes:**
*   `src/main/resources/db/migration/V5__turn_options.sql`, `entity/DtTurn.java`, `dto/DtTurnDto.java`, `utility/dtoMapper/DtTurnMapper.java`: Added the saved options.
*   `engine/TurnOptionsGenerator.java`: Generates, checks and reads the options.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`, `dto/custom/AiDtos.java`: Added the AI call.
*   `service/implementation/TurnServiceImpl.java`, `GameServiceImpl.java`, `dto/custom/GameDtos.java`: Added options to the create, turn and history responses.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/05-ai-narrator.md`: Documented the options.
*   `src/test/`: Added option tests.

---

## 2026-11-06 04:40:00

**Task:** Add a story helper chat that answers questions about the current game without spending a turn or revealing hidden data.

**Changes:**
*   `controller/ChatController.java`, `service/ChatService.java`, `service/implementation/ChatServiceImpl.java`: Added `POST chat/ask`.
*   `engine/GameContextBuilder.java`: Added a view of the game holding only what the player has been shown.
*   `service/AiService.java`, `service/implementation/AiServiceImpl.java`: Added the helper's AI call.
*   `dto/custom/GameDtos.java`: Added the request and response shapes.
*   `docs/game_api.md`: Documented the endpoint.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added helper tests.

---

## 2026-11-06 04:20:00

**Task:** Add the /skip and /continue commands, where /continue backs a Continue button in the UI.

**Changes:**
*   `engine/PlayerInputHelper.java`: Added command parsing and the form the AI reads.
*   `engine/ActionResolver.java`: Added command blocking and resolution, and rest for a skipped night.
*   `service/implementation/TurnServiceImpl.java`: Commands bypass the intent parser.
*   `service/implementation/AiServiceImpl.java`: Told the narrator and state extractor about commands.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the commands.
*   `src/test/`: Added parsing and API tests.

---

## 2026-11-06 04:00:00

**Task:** Separate action and talk in player input: text in asterisks is an action, everything else is speech.

**Changes:**
*   `engine/PlayerInputHelper.java`: Added the parsing and the form the AI reads.
*   `service/implementation/TurnServiceImpl.java`: Words alone can now only persuade or do nothing; input without content is refused.
*   `service/implementation/AiServiceImpl.java`: Told the intent parser and narrator about the two kinds of input.
*   `docs/game_api.md`, `D:/Workspace/personal/ng-ui/docs/02-resources-and-actions.md`: Documented the format.
*   `src/test/`: Added parsing and API tests.

---

## 2026-11-06 03:40:00

**Task:** Add 6 soul-bound starting weapons, chosen at character creation, with 5 levels and 6 powers each.

**Changes:**
*   `src/main/resources/db/migration/V4__soul_weapon.sql`, `entity/DtCharacter.java`, `dto/DtCharacterDto.java`, `utility/dtoMapper/DtCharacterMapper.java`: Added the soul weapon field.
*   `engine/SoulWeaponCatalog.java`: Added the weapons, levels and their numbers.
*   `engine/ActionResolver.java`, `engine/WorldRegistrar.java`, `engine/GameContextBuilder.java`: Applied the weapon powers to combat, status effects and the AI's context.
*   `service/implementation/GameServiceImpl.java`, `StateServiceImpl.java`, `AiServiceImpl.java`, `controller/CatalogController.java`, `dto/custom/GameDtos.java`, `dto/custom/AiDtos.java`: Added the weapon to creation, the status panel, the catalog and the AI prompts.
*   `docs/game_api.md`: Documented the API changes.
*   `D:/Workspace/personal/ng-ui/docs/14-soul-weapons.md`, `00-overview.md`, `01-core-attributes.md`, `08-progression.md`, `09-story-and-world.md`: Documented the weapons and the changed rules.
*   `src/test/java/com/cerouno/ng_api/GameApiIntegrationTest.java`: Added weapon tests.

---

## 2026-11-06 03:10:00

**Task:** Add the overwhelming power rule: an attack on a non-boss 30 or more levels below the avatar always hits and kills, with no roll.

**Changes:**
*   `engine/RulesHelper.java`: Added the rule and its level gap.
*   `engine/ActionResolver.java`: Applied it to the avatar's attacks and attack powers.
*   `src/test/`: Added rule and API tests.
*   `D:/Workspace/personal/ng-ui/docs/01-core-attributes.md`: Documented the rule.

---

## 2026-11-06 02:50:00

**Task:** Fix every turn failing with "The narrator is unavailable": the API rejected the state-extraction schema as too large.

**Changes:**
*   `dto/custom/AiDtos.java`: Added smaller structured outputs for state changes, world additions, monsters and gains.
*   `service/implementation/AiServiceImpl.java`: Extraction now runs as a small state call plus follow-up calls only when a scene introduces something new. AI failures are now logged instead of hidden.
*   `src/test/java/com/cerouno/ng_api/service/AiServiceSchemaTest.java`: Checks the new outputs.

---

## 2026-11-06 02:30:00

**Task:** Build the game backend for the isekai narrative game (design docs in ng-ui/docs): schema, game and save endpoints, turn engine, AI narrator.

**Changes:**
*   `pom.xml`: Added the Anthropic Java SDK.
*   `src/main/resources/application.properties`: Added the Anthropic key and model settings.
*   `src/main/resources/db/migration/V3__game_schema.sql`: Added the 25 game tables.
*   `entity/`, `dto/`, `utility/dtoMapper/`, `repository/`: Added entity, DTO, mapper and repository for each game table.
*   `engine/`: Added rules, dice, starting skill catalog, action resolver and the validation of AI proposals.
*   `service/`, `service/implementation/`: Added game, turn, state, snapshot and AI services.
*   `controller/`: Added catalog, game, turn and state controllers.
*   `dto/custom/GameDtos.java`, `dto/custom/AiDtos.java`: Added the API and AI shapes.
*   `docs/game_api.md`: Added the API contract for ng-ui.
*   `src/test/`: Added rules, AI schema and API integration tests.

---

## 2024-07-25 10:00:00

**Task:** Change project name to `template-springboot-api` and update all documentation to be generic for a template project.

**Changes:**
*   `D:/Workspace/personal/template-springboot-api/pom.xml`: Changed `<artifactId>` and `<name>` to `template-springboot-api`.
*   `D:/Workspace/personal/template-springboot-api/docs/crm_context.md`: Rewrote content to be generic for a template project.
*   `D:/Workspace/personal/template-springboot-api/docs/entity_guidelines.md`: Removed CRM-specific examples and replaced them with generic placeholders.
*   `D:/Workspace/personal/template-springboot-api/docs/dto_mapper_guidelines.md`: Removed specific examples and hardcoded timezones, replacing them with general guidance.
*   `D:/Workspace/personal/template-springboot-api/docs/controller_guidelines.md`: Removed specific package names and made examples more generic.
*   `D:/Workspace/personal/template-springboot-api/docs/repository_guidelines.md`: Removed specific examples and replaced them with generic ones.
*   `D:/Workspace/personal/template-springboot-api/docs/file_naming_guidelines.md`: Removed specific package names and entity prefixing rules.
*   `D:/Workspace/personal/template-springboot-api/docs/service_guidelines.md`: Removed specific package names to make the document more generic.

---

## 2023-11-20 10:40:00

**Task:** Correct `LtGeneralStatus.java` to adhere to entity guidelines regarding timestamp management.

**Changes:**
*   `D:/Workspace/personal/crm-api/src/main/java/com/cerouno/crm_api/entity/LtGeneralStatus.java`: Removed `columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP"` from `createdAt` field and `columnDefinition = "TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"` from `maintainAt` field to prevent conflict with `@PrePersist` and `@PreUpdate` annotations.

---

## 2023-11-20 10:35:00

**Task:** Correct `LtRole.java` to adhere to entity guidelines regarding timestamp management.

**Changes:**
*   `D:/Workspace/personal/crm-api/src/main/java/com/cerouno/crm_api/entity/LtRole.java`: Removed `columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP"` from `createdAt` field and `columnDefinition = "TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"` from `maintainAt` field to prevent conflict with `@PrePersist` and `@PreUpdate` annotations.

---

## 2023-11-20 10:30:00

**Task:** Correct `DtUser.java` to adhere to entity guidelines regarding timestamp management.

**Changes:**
*   `D:/Workspace/personal/crm-api/src/main/java/com/cerouno/crm_api/entity/DtUser.java`: Removed `columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP"` from `createdAt` field and `columnDefinition = "TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"` from `maintainAt` field to prevent conflict with `@PrePersist` and `@PreUpdate` annotations.

---

## YYYY-MM-DD HH:MM:SS

**Task:**
*   [Brief description of the task]

**Changes:**
*   [File path]: [Description of the change]
*   [File path]: [Description of the change]
