# Cultivation Life: design

Decided with the player 2026-11-29 to 30, through several interview rounds. Nothing is built yet. Every number was confirmed by the player on 2026-11-30, to be tuned after playtest.

## 1. Why

The old Xianxia game had numbers but no story: the player gave up on life 5 because it was not fun
(`xianxia-first-life-boring`). OOC v2 has story but its numbers drift: the AI gets sums wrong and invents prices.
Cultivation Life gives each side the job it does best: **code owns every number, the AI owns the story.**

## 2. Structure: a mode, with stories inside it

- **The mode (engine)** is built once:
  - stats in the database, for the hero and for NPCs;
  - battle prowess, injuries, cultivation, crafting, the economy;
  - the **personal space** screen (the main screen) with its actions, log, guests and residents;
  - **chat**;
  - **explore**, which is the novel narration we already have (narrator, memory step, people cards, chapters, pictures).
- **Stories are presets**, data inside the mode. Each preset sets:
  - the starting point;
  - the new-game pickers;
  - the System kind (or none);
  - fixed hero or avatar;
  - the starting space.
- A new xianxia story with a different start is just a new preset; only a new System kind needs code.
- The homepage gets a new **Cultivation Life** section that lists its stories. A game opens on the personal space screen.
- The old Xianxia game stays as it is.

## 3. Stats (DB)

The hero and every carded NPC have a stat sheet. All of it is snapshotted per message (like `Ledger`), so **rewind and
branch undo everything**, space actions included. A retry rolls again.

| Group | Fields |
|---|---|
| Cultivation | realm, stage, progress % in the stage, root, physique, method (grade step), path (righteous / demonic), heart-demon marks |
| Age | age, lifespan by realm |
| Arts | name, type (attack / defence / movement / support), element, grade step, mastery (Initial / Medium / Full plus % toward the next), study hours toward Initial |
| Equipment | weapon, armour, accessory ×2 (a storage ring uses an accessory slot) |
| Items | inventory with counts, grade and quality: pills, materials, talismans, recipes, manuals. At home storage is unlimited; carried items need a storage ring (capacity by grade) |
| Injuries | wound 0–100, plus lasting injuries (a cracked meridian, a damaged dantian, a lost limb), each needing a named cure |
| Money | copper, silver, gold, spirit stones (low / mid / high / top) |
| Crafts | Alchemy, Forging, Talismans, Formations, Beast Taming: Lv 1–9 each, plus XP |
| Standing | sect, rank, contribution points; fame per region (0–100) |
| Pill toxicity | the number of cultivation pills taken in the current stage |

**Money:** 100 copper = 1 silver; 100 silver = 1 gold; 10 gold = 1 low spirit stone; 100 low = 1 mid; 100 mid = 1 high;
100 high = 1 top. Mortals use coins, cultivators use stones.

**NPC sheets:** the memory step reports what the story showed (realm and stage, root, arts and gear seen). Code fills in the
rest, fitting their realm and wealth (a method, arts and gear grades), so BP can always be computed. Code also **grows carded
NPCs as time passes**: each cultivates 8 h a day at their own rates and ages, and dies of old age at their lifespan. The
panel warns when someone close is within 5 years of it.

**Sensing:** he sees the exact realm of anyone at or below his own. Anyone higher, or hiding, shows as "unfathomable". He sees
only an **estimated** BP for others (from their realm alone), unless a sensing art or the System reveals their full sheet.

## 4. Grades

There are 4 grades × 4 steps, so 16 steps from Mortal-low to Immortal-peak. Each realm has a **norm**, the grade its
ordinary cultivators use. **Spread over all 9 realms** (confirmed 2026-11-30): earlier answers had Earth needing Foundation, Heaven needing
Golden Core and Immortal needing Nascent Soul. Here Earth still needs Foundation, but Heaven and Immortal now come later, so
the steps spread over all 9 realms.

| Realm | Norm (steps) | Needed for full effect |
|---|---|---|
| Qi Condensation | Mortal low → peak (layers 1–2 low, 3–4 mid, 5–7 high, 8–9 peak) | — |
| Foundation Establishment | Earth low–mid | Foundation |
| Golden Core | Earth high–peak | Golden Core |
| Nascent Soul | Heaven low–mid | Nascent Soul |
| Spirit Severing | Heaven high–peak | Spirit Severing |
| Void Refining | Immortal low | Void Refining |
| Body Integration | Immortal mid | Body Integration |
| Mahayana | Immortal high | Mahayana |
| Tribulation Transcendence | Immortal peak | Tribulation Transcendence |

- **Below the realm it needs,** gear gives half its bonus, and an art can be learned but stops at Medium.
- The immortal realms (later design) will add grades above Immortal.

## 5. Battle prowess (BP)

**Base BP comes from realm and stage, ×10 per realm:**
- Qi Condensation, layer k: 100 + 12.5 × (k − 1), so layer 1 is 100 and layer 9 is 200.
- From Foundation on, the four stages early / mid / late / peak are ×1.0 / ×1.3 / ×1.6 / ×2.0 of the realm's base:
  - Foundation base 1,000, Golden Core 10,000, Nascent Soul 100,000 … Tribulation Transcendence 10¹⁰.
- **Mortals:** a baby has 1, a child 5, an adult 10–20, a trained mortal warrior 30–60.

**The formula:**
```
BP = Base × Method × (1 + bestAttack + ½·secondAttack + weapon + armour + accessories + physique) × woundFactor × fightBuffs
```

**Each term:**
- **Method:** Mortal ×1.0, Earth ×1.1, Heaven ×1.25, Immortal ×1.5 (+0.02 per step within a grade).
- **Attack art value at Full** (Initial is ⅓ of it, Medium ⅔):

  | Grade | low | mid | high | peak |
  |---|---|---|---|---|
  | Mortal | +8% | +12% | +16% | +20% |
  | Earth | +25% | +30% | +35% | +40% |
  | Heaven | +50% | +60% | +70% | +80% |
  | Immortal | +100% | +115% | +130% | +150% |

- **What counts:**
  - Only the **best attack art** counts in full, the **2nd best** counts at half, and the rest add nothing.
  - **Movement, defence and support arts add 0 BP.** They give effects instead (below).
- **Gear:**
  - **Weapon:** the same values as the attack art table at its grade step.
  - **Armour:** ⅓ of that table, plus wound reduction (§6).
  - **Accessories:** effects first (cultivation %, Qi recovery, concealment, storage), with at most +10% BP from both together.
- **Physique:** a combat physique adds a flat 10–30% (§11).
- **Arts by type:**
  - **Movement arts:** when his movement art is a higher grade step than the enemy's, he can always flee or catch them. When it's lower, fleeing is a roll.
  - **Defence arts:** wound reduction by grade (Mortal 10%, Earth 20%, Heaven 30%, Immortal 40% at Full). Together with armour this caps at 70%.
  - **Support arts:** effects only (healing, sensing, hiding).

**Check:** a genius at QC6 (162.5 base) with a Heaven-low method (×1.25), a System-given Heaven-low attack art at Full (+50%)
and an Earth-mid weapon below its realm (+15%) has 162.5 × 1.25 × 1.65 ≈ 335. An ordinary QC9 (a Mortal-peak method, art
at Medium and weapon: 200 × 1.06 × 1.33 ≈ 283) is an Even fight he is favoured in, and he can only run from an ordinary
Foundation-early (≈1,560). Without the System the same art waits at Medium until Nascent Soul.

## 6. Fights and injuries

**The ratio** r = his side's BP ÷ the other side's (ratios scale the same in every realm, so differences are never used):

| r | Band | Result (code rolls inside the band) | His wound | Length |
|---|---|---|---|---|
| ≥ 2.0 | Crushing | wins | 0 | 1 reply |
| 1.3–2.0 | Superior | wins | 0–10 | 1 reply |
| 0.77–1.3 | Even | winner by a roll weighted by r | 10–40 (both sides) | 2–3 replies; trump cards shift the roll; two outcomes are given, plain and with a real plan in the player's own message (+15% to win, 1 Dec), and the code accepts either |
| 0.5–0.77 | Outclassed | loses unless a trump card turns it | 30–60 | each reply offers a chance to flee |
| < 0.5 | Hopeless | can only flee or fall | 60–100 (100 = death; a lasting injury is possible) | as above |

**Rules:**
- **Wound reduction:** armour and defence arts lower the wound he takes, capped at 70%.
- **Groups:** a side's BP = the strongest + 50% of the 2nd + 25% of each other member. Wounds are split by who fought whom.
- **Beasts:** ranks 1–9 match the nine realms, with the same BP rules. Tamed beasts fight beside him and live in his space.
- **Trump cards** multiply r for one fight:
  - a talisman ×1.2 / ×1.3 / ×1.4 / ×1.5 by grade;
  - a fight pill +20 / 30 / 50 / 80% BP, then −20% BP for 3 days.
- **When code rolls:** whenever someone hostile is in the scene, code pre-rolls **before the narrator writes**. The narrator gets the band and the outcome only, never raw numbers. It uses them only if a fight actually happens.
- **After the fight:**
  - Kill, spare or capture is **his** choice in the story.
  - Loot comes from the loser's sheet, by code (stones, items, gear).
  - Kills have consequences through the story (their sect, their kin).
- Using arts in real fights grows their mastery (§7).

**Wound levels:**

| Wound | Level | BP | Limits |
|---|---|---|---|
| 0 | Healthy | — | — |
| 1–20 | Light | −10% | — |
| 21–45 | Moderate | −25% | cultivation speed ×0.5 |
| 46–70 | Heavy | −50% | can't cultivate or craft; can rest |
| 71–99 | Crippled | −80% | bedridden; needs pills or a healer |
| 100 | Dead | | game over, rewind offered |

**Healing per hour:**
- Realm base per day ÷ 24: mortal 0.5, QC 1, Foundation 1.5, Core 2, Nascent 3, then +1 per realm.
- Resting in a space multiplies it by the space's healing factor (§9). A healing art adds +10/20/30/40% by grade.
- **Healing pills** remove 10 / 20 / 40 / 80 points by grade. Below his realm's norm they work at half.
- **Lasting injuries** don't heal on their own; each needs its named cure (a pill, a treasure, a healer).
- Example: a wound of 40 at QC heals at 0.042/h, so about 40 days outside, or 27 days resting at home.

## 7. Cultivation, arts and breakthroughs

**Progress per hour,** for an average root with a Mortal method at a tier-0 space. The rates are calibrated so an
average cultivator meditating 8 h a day matches the classic slow pace:

| Realm | Per stage | Average time for the whole realm | Lifespan |
|---|---|---|---|
| Qi Condensation | 0.0231%/h (1.5 yr per layer at 8 h/day) | ~13 yr | 120 |
| Foundation | 0.00694%/h (5 yr per stage) | ~20 yr | 200 |
| Golden Core | 0.00278%/h (12.5 yr per stage) | ~50 yr | 500 |
| Nascent Soul | 30 yr per stage | ~120 yr | 1,000 |
| Spirit Severing | 75 yr per stage | ~300 yr | 2,000 |
| Void Refining | 175 yr per stage | ~700 yr | 4,000 |
| Body Integration | 400 yr per stage | ~1,600 yr | 8,000 |
| Mahayana | 875 yr per stage | ~3,500 yr | 16,000 |
| Tribulation Transcendence | 2,000 yr per stage | ~8,000 yr | 32,000 |

A mortal's lifespan is 80. Walking the average path, a patient cultivator stays within every lifespan.

**Speed multipliers:**
- **Root:** Trash ×0.5, Average ×1, Genius ×2, Heaven variant ×3.
- **Method:** Mortal ×1, Earth ×1.5, Heaven ×2, Immortal ×3.
- **Space and helpers:** the space tier and a meditation chamber (§9); cultivating with someone close +10%; dual cultivation +30% (adults only, with a Dao companion).
- **Demonic method:** ×2.
- **Wound:** ×0.5 when Moderate.

**Hours per day:** up to 12 for ages 0–5, 16 until Foundation, and 24 from Foundation on. Longer requests are split into
days, with sleep in between. *Example:* Lin Feng with a Heaven root (×3), an Earth method (×1.5) at tier 2 (×1.5) meditating
16 h a day finishes a QC layer in 4,320 ÷ 6.75 = 640 h, which is 40 days.

**Arts:**
- **Learning to Initial** takes study hours by grade: Mortal 20 h, Earth 80, Heaven 300, Immortal 1,000 (+25% per step within a grade). System rewards arrive already at Initial.
- **Mastery:**
  - Initial → Medium takes practice hours: Mortal 40, Earth 160, Heaven 600, Immortal 2,000.
  - Medium → Full takes twice that, and the last 10% needs a real fight or an insight.
  - Each real fight that uses the art counts as 10 practice hours (20 in an Even fight). A teacher practising with him gives +25%.
- **Element arts** need the matching root to go past Medium. Variant arts (thunder, ice…) need that variant.
- **Grade gate:** see §4. There's no cap on how many arts he knows.
- **Cultivation method:** one at a time, with no grade cap. Its grade sets speed and BP. Switching method keeps the realm.

**Inside a realm,** stages break through on their own at 100%, with no risk.

**Realm gates** (entering a new major realm):
- Chance = 30% + 30% for the gate's key pill (Foundation Pill, Core Condensing Pill, Nascent Soul Pill …)
  + 10% Genius / 20% variant root + 10% for insight or a rich place − 10% per heart-demon mark. Capped at 95%.
- **Fail:** wound 30, progress back to 70%, and 3 months before the next try.

**Heavenly tribulation** comes on entering Golden Core and every realm after. Its power equals **the new realm's early base
BP** (e.g. 10,000 for Golden Core), compared with his BP **as if he had already broken through**:

| r | Result |
|---|---|
| ≥ 1.2 | He survives. |
| 0.8–1.2 | A survival roll, 50% + (r − 1) × 200%. A fail means wound 60–90 and the breakthrough is lost. |
| < 0.8 | A fail can kill him. |

This replaces the "80% of the new base" draft, which made Golden Core nearly impossible for anyone ordinary.

**Pills** (by grade step):
- **Cultivation:** +5 / 10 / 20 / 40% of the stage at his norm grade; a grade below his norm gives ¼. Each extra pill in the same stage halves the next (resets at the next stage).
- **Healing:** see §6.
- **Breakthrough:** see the realm gates above.
- **Fight:** see the trump cards in §6.

## 8. Time

- **A clock** is always shown: "Day 14, Month 3, Year 8 · 07:40". The year has 12 months of 30 days.
- **Every rate is per hour,** shown with an estimate (e.g. "+0.023%/h ≈ 69 days to the next layer").
- **Explore** moves the clock by what the reply covers (the memory step reports minutes or hours). Short travel happens in the novel ("I travel 3 days").
- **Chat** moves the clock 2–5 minutes per message.
- **No time skips.** Long stretches happen only through space actions ("meditate 2 years").
- **After a long stay inside** (7 days or more), exiting gives a "while you were inside" passage: his growth, family and people, world news, and any milestones earned.
- **Dated events** (dated chapters, auctions, root tests) **warn first** when an action would pass them.

## 9. The personal space (main screen)

**The space is a whole place, never just a room,** and he has one at a time. Each space has an **owner**:

| He is | Example | Guests | Residents | Actions |
|---|---|---|---|---|
| Dweller | the family house (owner: Father); a master's cave | ✅ | only if the **owner agrees** | ✅ |
| Tenant | a rented courtyard; a sect dorm (owner: the sect) | ✅ | ✅ up to its rooms (a dorm allows none) | ✅ |
| Owner | his own abode, a bought house | ✅ | ✅ up to its rooms | ✅ |
| Guest | a friend's cave | ❌ | ❌ | if the host allows (by feeling), with that place's tier bonus |

**Ways to get one:**
- buy or rent it (code prices by tier and place; rent is paid monthly);
- a sect assigns it by rank (outer dorm, inner courtyard, core abode, elder's peak);
- find or claim it (an abandoned cave, an ownerless abode in a hidden realm, a cleared beast lair);
- receive it as a gift or inheritance.

Moving out turns the old home into a place he can visit as a guest.

**The starting home depends on background:**
- farmer: a mortal hut, tier 0, coins;
- side branch: a small courtyard, tier 0–1, a few low stones;
- clan heir: a rich courtyard, tier 1–2, with facilities;
- sect-born: a parent's sect residence, tier 1–2.

**Tiers** come from the place's spirit vein. A Qi Gathering Formation can raise a tier by at most +1.

| Tier | Example | Cultivation | Crafting | Healing |
|---|---|---|---|---|
| 0 | mortal home, shelter | ×1.0 | +0% | ×1.5 |
| 1 | courtyard, outer dorm | ×1.2 | +5% | ×1.6 |
| 2 | small-vein cave abode | ×1.5 | +10% | ×1.8 |
| 3 | rich-vein abode | ×2.0 | +15% | ×2.0 |
| 4 | blessed land | ×3.0 | +25% | ×2.5 |

**Facilities** (levels 1–3):
- **Alchemy room / forge:** +5 / 10 / 15%. Crafting without one is allowed at −20%.
- **Herb garden / spirit field:** grows herbs up to the space's tier each month.
- **Training ground:** art practice +10 / 20 / 30%.
- **Meditation chamber:** cultivation +10 / 20 / 30%.
- **Beast pen:** room for tamed beasts.
- **Defensive formation:** BP that defends the space.
- **Concealment formation:** raid chance ×0.5.

**Actions** are all code, take no AI call and move the clock: meditate (for N hours, or until a breakthrough), study or
practise an art, refine pills, forge, draw talismans, set formations, tame and train beasts, rest, tend the herbs.

**Age gates:**
- 0–2: meditate, rest, chat (babbling until about 1).
- 3–5: also practise simple arts.
- 6 and up: also all crafts with a manual or a teacher (−10% until age 10).

**Log:** every action writes a line, e.g. "D14 05:40–07:40 Meditated 2 h: QC3 61.95% → 62.00%". The log since he entered is
passed to the narrator on exit.

**Guests and residents:**
- **Guests** come in with him or visit, and leave when he exits (with him if chosen, otherwise home). Any action over 4 hours sends them home politely, and the log notes it.
- **Residents** live there and follow a simple routine by the clock (cultivate, work, cook, sleep). Their card shows what they're doing ("cooking in the kitchen").
- **Doing things together** gives a bonus (§7).
- **Moving in** is a card field, `residentAt`. He can ask in chat or with [Ask to move in]; they answer in character by feeling and relationship (one AI call).

**Inviting from the novel:**
1. Before the narrator writes, code tells it the ownership rules (e.g. "his space is Father's house; he can't offer anyone a place to live there without Father").
2. The memory step reports `invited: X as guest/resident`, plus `ownerAgreed`.
3. Code applies it.

**Enter and exit:**
- **[🏠 Go home]** in explore. If he's elsewhere, an explore turn plays the journey first; only a **Pocket World** (a rare treasure space) opens anywhere.
- At someone's home, **[Enter X's place]** opens it in guest mode.
- **[🚪 Exit]** with chosen people, or alone. The novel opens with "Lin Feng leaves the <place> with …".
- **"Companion" is only a relationship word** (Dao companion, sworn brother…), with no party mechanic. After exiting, the story decides where each person goes.

**The world reaching him inside** (decided 2026-11-30). While he's inside, code moves the clock and checks the world at each
step, with no AI call to detect anything.

- **Interrupts** pause the action and offer [Continue] or [Stop]. Each kind has a setting:

  | Event | Default |
  |---|---|
  | a dated event's day (chapters, auctions, root tests, sect events) | on |
  | a raid | always on |
  | someone close dies or is badly hurt | on |
  | a sound transmission from someone close | on |
  | a visitor at the door ([Let in] / [Not now]) | on |

  With every setting off except raids, a long seclusion is truly undisturbed.
- **📬 Inbox**, with no pause: the outcomes of openings he ignored, new openings heard as rumours, world news, and letters from people who aren't close.
- **Through people:** residents and guests bring news up in chat. The narrator's openings note is passed to chat as well.
- **Where events come from:**
  - **Dates** of dated chapters and events.
  - **Appointments:** a new memory-step field, e.g. "Xiao Hu will come by tomorrow at noon".
  - **Visits:** close people have a small chance per day, by feeling and distance. Showing the visit is a template; there's an AI call only if he lets them in and chats.
  - **Sound transmissions:** appointments, or someone close having news. One AI call writes the message, which is rare.
  - **NPC aging** and the **daily raid roll**.
- **On exit,** whatever he skipped (visitors who left, unread news) goes to the narrator too ("Xiao Hu had come by twice while you were in seclusion…").

**Raids** are an exception to the OOC v2 rule "no danger unless sought", for this mode only:
- **Chance per day** = 0.2% × (regional fame ÷ 50) × (1 + log₁₀(stored value ÷ 1,000 low stones)).
- **Lowered by:**
  - concealment ×0.5;
  - a sect's grounds ×0.2;
  - **0%** when the defence BP is at least 1.5 × the region's typical thief BP. Defence BP is formations, plus residents and beasts added up with the group falloff.
- **While he's inside:** an alarm interrupts the action, and he fights (a code fight beside his residents) or flees.
- **While he's away:** formations and residents defend by BP, and he comes home to the result.
- **Losses:** 10–30% of the stored stones and items, never equipped gear. Facilities can be damaged. The space and its residents are never lost; residents who fight can be wounded.
- A child's family home has fame ≈ 0, so the chance is ≈ 0.

## 10. Chat

- **WhatsApp style:** 1-to-1, or a group with everyone in the space.
- **`*Asterisks*`** mark actions, for him and for them.
- **Mentions:**
  - `@Name` makes that person answer; several `@`s answer in the order named; `@all` makes everyone answer.
  - With no mention, whoever the moment fits answers (1, at most 2).
  - NPCs can `@` each other or him.
- **Pictures:** a [🖼] button on each message makes a picture (the existing picture system), and pictures have a clip button. Nothing is made automatically.
- **Threads** (decided 2026-11-30):
  - There's a 👥 **group thread** for everyone in the space, plus 🔒 **private threads** with 1 or more picked people ([+ New private chat]).
  - Others don't hear a private thread. The memory step updates only the participants' knowledge. In a small place the others may *notice* the quiet talk (the narrator can mention it on exit), but never what was said.
  - People in an open private thread don't answer in the group thread. `@all` in a private thread means everyone in that thread.
- **Sound transmission:** a transmission talisman (an item, used up) opens a 🔒 thread with someone far away. Longer range needs a higher grade.
- **Models:**
  - Each message he sends is **one AI call** on the story's own model, however many people answer.
  - On exit, **one memory-step call** saves what happened in the chat (feelings, promises, facts) to the cards.

## 11. The System (story #1: Milestones + Life Simulator)

- **Shown as** cold panel text ("[Ding! …]"). It's totally hidden: nobody can sense it, ever.
- **Only events trigger it.** Nothing builds up over time, so seclusion can't pile rewards up.
- **Milestones:**
  - **What counts:** every stage breakthrough (each QC layer, each later stage), and the first entry into each hidden realm and each new region.
  - **The reward:** a choice of **1 of 3**, drawn from arts and manuals, talent and body (root purity, comprehension, physique awakening) and knowledge and insight (craft level, mastery, insight).
  - **Strength:** 2 steps above the norm of his current stage (about one realm ahead), and System-given things ignore the realm gate.
- **Life Simulator:**
  - **When:** at birth and on entering each major realm.
  - **What it writes:** 10–15 "Age N:" lines up to his simulated death, then a choice of 1 of 3 (one step better than a milestone).
  - **Hints, not fate:** the people, places and dangers in it are real in the world, but its events happen only if things go that way.
  - **Where it's kept:** the panel stores it as "Possible future (simulated)", and the narrator is told none of it has happened.
- **Physiques (fixed list):**

  | Physique | Effect |
  |---|---|
  | Sword Body | +20% BP with swords; sword arts master 50% faster |
  | Pure Yang Body | fire arts and fire speed +30%; immune to cold |
  | Hundred Poison Body | immune to poison; pill toxicity halved |
  | Vajra Body | wound taken −20%; armour value ×1.5 |
  | Spirit Eye | senses realms 1 realm higher; sees concealment |
  | Myriad Beast Affinity | Beast Taming +2 levels; tamed beasts +20% BP |
  | Heavenly Dao Body | comprehension ×2 (study and mastery hours halved) |
  | Wind Spirit Body | movement arts count as 1 grade step higher; speed |
  | Nine Yin Body (women) / Nine Yang Body (men) | yin arts (ice, water) or yang arts (fire, light) +30%; dual cultivation between a Nine Yin and a Nine Yang body ×2 for both |
  | Thunder Body | tribulation lightning counts ×0.7 against him; thunder arts +30% |
  | Chaos Body | ultra rare: every element art can go past Medium whatever the root; cultivation ×1.3 |
  | Immortal Bone | healing ×2; lasting injuries slowly heal on their own |
  | Undying Body | once per realm he survives a death blow at wound 99 |
  | Star Body | cultivation ×2 at night under open sky; Formations +1 level |

  A physique comes from the root test, from awakening later, or from the System or the Random pick.
- **Demonic path:**
  - a demonic method cultivates ×2;
  - **devouring:** a kill gives progress equal to 5% of the stage × (foe BP ÷ his BP), capped at 20%;
  - each stage gained on demonic use adds a heart-demon mark (−10% at gates);
  - righteous people who find out turn hostile.

## 12. Economy

**Prices** come from a code table:
- **Base by grade step:** a Mortal-low pill costs 1 low stone, ×2.2 per step, so an Immortal-peak pill costs ≈ 138,000 low stones.
- **Other goods:** manuals ×10 of a pill at the same step, gear ×5, materials ×0.3.
- **Places** vary prices ±20%. Haggling moves them a little, by relationship and skill.
- **Shops buy at 60%.**
- **The narrator always gets the real prices.**

**Shops:**
- **Stock:** code rolls each shop's list from items fitting the place's tier, refreshed monthly and shown in a shop panel.
- **Buying and selling:** handled by code.

**Income:**
- **Selling:** crafts and loot.
- **Sect stipend per month**: outer 5 low stones, inner 20, core 100, elder 500.
- **Jobs and requests:** through the story and chapters, with rewards set by code by grade.
- **Family allowance as a child:** coins for a farmer's son, stones for a clan heir.

**Sects:**
- **Rank and contribution** are stats.
- **Contribution** is earned through sect jobs and spent at the sect's Exchange at 80% of shop prices (1 point is worth 1 low stone).
- **Promotion by realm**: inner at QC7, core at Foundation, elder at Golden Core.

**Auctions** are story events (chapters and openings). The lots and the rival bids are rolled by code, and the narrator writes
the drama.

**Fame** is kept per region (0–100), raised by deeds (tournament wins, kills, famous crafts). It opens doors (invitations,
discounts) and raises the raid chance.

## 13. Crafting

- **Recipes** come from a fixed code list for each grade step (pills, gear, talismans, formations), each with materials and hours. They're learned from recipe books, teachers or the System.
- **Craft level needed:** Mortal recipes Lv 1–2, Earth 3–4, Heaven 5–6, Immortal 7–9.
- **Success** = 50% + 8% × (craft level − the recipe's level) + facility (+5/10/15, or −20 with none) + the space's crafting bonus, kept between 5% and 95%.
- **Fail:** the materials are lost, and he still gains XP.
- **Quality on success:** Low 40% / Mid 35% / High 20% / Perfect 5%, moving 5% toward High for each level above the recipe's. Better quality means more pills or stronger gear.
- **Hours**: Mortal 4, Earth 24, Heaven 72, Immortal 240.
- **Materials:** bought, gathered in explore (the memory step adds them), or grown in the herb garden.

## 14. Explore (the novel)

- **The novel UI as today,** plus a **stats strip** (BP, realm, wound, money, [🏠 Go home]) and an **item bar** under the input. Tapping a pill or talisman uses it in the next message, and code applies the effect.
- **Before each reply,** code adds notes for the narrator:
  - the fight band and outcome when someone hostile is in the scene;
  - real prices;
  - the space's ownership rules;
  - who is sensed as what realm;
  - his wound limits;
  - the chapter note (as now).
- **The memory step** (the same single call as now) also reports:
  - the minutes passed;
  - arts used in a fight;
  - fights and their outcome (killed, spared or captured);
  - items gained, used and lost;
  - money spent and earned;
  - places entered (for the milestones);
  - invitations;
  - new NPCs' realm and gear;
  - deeds that build fame.
  
  Code applies all of it.
- **Chapters** (09-chosen-chapters.md) and **danger only when sought** still hold in explore. Raids are the one exception.

## 15. AI calls and cost

| What | Calls |
|---|---|
| An explore turn | 2, as now (narrator plus memory step) |
| Space actions | 0 |
| A chat message | 1 |
| Leaving after a chat | 1 |
| A milestone's 3 options | 1 |
| A Life Simulation | 1 (about 9 per game) |
| Asking someone to move in (outside chat) | 1 |

## 16. Story #1: Reborn as a Baby

- **The hero** is fixed: **Lin Feng**, male, who on Earth was a young office worker and keeps all his adult memories.
- **The opening** is the moment of birth: he wakes in a newborn body, hears his new family, and the System's first Simulation runs.
- **The pickers** need a second picker on the new-game screen, which means code; today a story has one picker.
  - **Background:** mortal farmer's son / minor clan side branch / great clan heir / sect-born child.
  - **Root:** Trash (five-element mixed) / Average (three elements) / Genius Metal, Wood, Water, Fire or Earth / Thunder / Ice / Wind / Space / Time / Darkness / Light / Random (which may also roll a physique).
- **His family:** both parents alive and loving. Everything else is generated to fit the background.
- **His baby body** can't speak words or walk before about age 1. He can cultivate freely from birth, a secret to hide.
- **The world** is generated each game, in layered regions: home tops out at Golden Core, neighbours reach Nascent Soul, the central continent goes higher, and the immortal realms lie beyond. It has spiritual roots and physiques (tested at age 6), real death, slow earned romance (adults only), a demonic path, and all five crafts.
- **The narration** is third person, novel style.

## 17. Confirmed, and still open

**Confirmed by the player on 2026-11-30:**
- the grades spread over all 9 realms (§4);
- tribulation power at the new realm's early base, against his BP as if he'd broken through (§7);
- milestone rewards 2 steps above the norm, ignoring the realm gate (§11);
- the physique list, with six added (§11);
- the price table, stipends, promotion realms, craft success and hours, and the raid formula, all as drafted and to be tuned after playtest (§9, §12, §13).

**Still open:** the **immortal realms** after Tribulation Transcendence (grades above Immortal, new space tiers, ascension),
to be designed after the 9-realm game has been played.

## 18. Phase 1 as built (2026-11-30)

- **Code:**
  - `CultivationRules`: every number above.
  - `Cultivation`: start sheet, narrator note, memory-step apply, NPC sheets and growth, `/breakthrough`, the panel view.
  - `CultivationDtos`: the state, snapshotted in `Ledger.cultivation`.
  - Tests in `CultivationTest`.
- **Turning it on:** a preset turns it on with `"cultivation": {"start": {realm, stage, ageYears, root, physique, method, methodGrade, arts, weapon, armour, accessories, items, money, clock}}`. A choice may carry its own `"cultivation"` that overrides the start.
- **The panel** shows a **Stats** tab: realm, BP, wound, rates per hour, arts, gear, things, people as sensed, log.
- **Before each reply,** the narrator gets the date and time, the real numbers, the fight already rolled for each person present, and the odds against strangers by realm. Prices are added when buying comes up.
- **After it,** the memory step reports only this exchange's changes, and code applies them.
- **Guards found in the local test** (Her Only Disciple with a start sheet, 4 games):
  - a fight that runs over replies is one fight, kept with its rolls (`CultState.fight`), and settles once;
  - cultivation hours count only when his own message asks for cultivation;
  - things count only when the newest exchange tells of them;
  - a payment or gain identical to the last one counted, with nothing in his message about paying or getting, is a copy and isn't counted;
  - the narrator gets the date, so it can't invent a new one in a status box.
- **Left for phase 2:** the item bar under the input (for now, a talisman or fight pill named in his message is used), and the stats strip above the novel (for now, the Stats tab).

## 19. Phase 2 as built so far (2026-11-30)

**Steps 1–2, the space** (`CultivationSpace`, `POST /story/space/act`, SpaceScreen.tsx):
- **The place in the stats:** a preset's start sheet may carry `"space": {name, kind, owner, holding, tier, rooms, residents (roles), facilities, startInside}`.
- **While inside,** the space screen replaces the story, and story messages are refused.
- **Actions:**
  - **meditate** for hours, or until the next stage, with sleep between days;
  - **rest**, or rest until healed, at the place's healing rate;
  - **study** a manual; **practise** an art (a training ground speeds it);
  - all with age gates, wound limits, a warning before passing a dated event, and guests going home after 4 hours.
- **`/leave`** tells the narrator what he did inside, with a "meanwhile" passage after 7 days or more; the memory step can't move the date on that turn.
- **`/home`** plays the way back and puts him inside.

**Step 3, crafting, building and the market** (`CultivationCraft`, `POST /story/shop`):
- **The recipe list** is fixed in code, generated per grade step:
  - **Alchemy:** cultivation, healing and fight pills, plus every realm gate's key pill.
  - **Forging:** sword, saber, spear, armour, ring, storage ring.
  - **Talismans** and **formations** (gathering, concealment, three defensive levels).
- **Materials:** one family per grade (Spirit Grass / Earth Lotus / Heaven Ginseng / Immortal Fruit; ores; talisman paper; beast cores).
- **Recipes** are recipe items, kept when used. Craft levels run 1–9; leaving level n takes 50 × n² XP. Quality changes the count (pills 1–4, talismans 2–5) or the gear's grade (+1 step at High or Perfect).
- **Building facilities:** alchemy room, forge, meditation chamber, training ground, herb garden and beast pen cost 50 / 500 / 5,000 low-grade stones and 7 / 30 / 90 days for levels 1 / 2 / 3. This needs a place he owns or rents.
- **The market (while out in the world):**
  - stock fits his realm's grade steps (±1), with prices ±20%;
  - the same stock all month, and what he buys runs out;
  - it buys his things at 60%;
  - change comes back as the fewest coins;
  - the narrator hears of each trade once, and the memory step's copy of it isn't counted.
- **Guards from the local test:**
  - a recipe is read as a recipe, not a pill;
  - a market trade isn't charged again;
  - the opening's mention of his starting money isn't counted.
- **Left:** the herb garden's yield.

**Step 4, guests, residents, ownership and guest mode** (`POST /story/space/visit`):
- **The memory step now also reports:**
  - `invited`: each invitation, as guest or resident, whether they accepted, and whether the owner agreed;
  - `at`: where the reply leaves him, and whose home it is.
- **Who may move in:**
  - a guest may always come;
  - a resident needs a place he owns or rents with a free room, or the owner's yes in someone else's home;
  - a move-in the rules refuse goes to the narrator as news, so the story sets it right;
  - residents' cards say "lives at …".
- **The narrator is told the rules of his place** in every note.
- **`/home with A, B`** brings them in as guests. **Ask to move out** works only where he owns or rents the place.
- **Guest mode:** when the story has him at someone's home, he can go in as a guest.
  - The place's tier follows the host's realm.
  - Actions are allowed while the host is willing: refused if their feeling is cold, and limited to 3 days, or a month for someone close.
  - He can't build there or offer anyone a place.
  - `/leave` ends the visit.
- **Guard from the local test:** the copy and opening checks had rebuilt the report and dropped `at` and `invited`.

**Step 5, the world reaching him inside** (`POST /story/space/door`, `POST /story/space/settings`):
- **Visitors:**
  - Someone close (family, master or disciple, or a warm feeling) who doesn't live there comes by about once in 50 days. The roll is fixed per story, person and day.
  - With visitors interrupting, the action stops on their day at 08:00 with 🚪 "X is at the door": **Let in** makes them a guest, **Not now** sends them away.
  - With interrupts off, the visit goes to the 📬 inbox.
- **Deaths:** someone close dying of old age (by their sheet) stops it the same way with 🕯, or goes to the inbox.
- **Dated events** keep the warning before the action starts.
- **`/leave`** passes the inbox of the stay to the narrator.
- **Guard found:** `java.util.Random`'s first draw is nearly the same for neighbouring seeds, so day-by-day rolls never fired. Seeded rolls now go through `CultivationRules.seeded`.
- **Not yet:**
  - sound transmissions (they need an AI call to write);
  - raids (phase 5);
  - copying the chapters' news into the inbox (the narrator still gets it).

**Step 6, the novel's two bars** (ng-ui CultivationBars.tsx):
- **The stats strip** above the novel: realm, progress, BP, wound, money and the clock.
- **The item bar** under the input: his pills and talismans. A tap adds "I use the …" to the message, and the existing code counts it (a talisman or fight pill in the message counts in the fight roll, and the memory step reports pills taken).
- **Phase 2 is complete except for** the herb garden yield, sound transmissions, story news in the inbox, and undoing a single space action.

## 20. Story effects: the AI describes, the code decides

Decided with the player 2026-11-30. The narrator acts freely, and the code can't hard-code every situation (a free sample
from a shopkeeper, an elder pouring Qi into him, a poison, a new home). So every mechanical change the story makes goes
through one channel with rules, and what has no rule yet is kept, not lost.

**1. One effects report.** The memory step reports each change as an effect from a fixed menu:
- **type:** progress, realm, root, physique, art, item, money, condition, home, sect, relation, lifespan or fact;
- **source:** gift, reward, found, loot, teaching, treasure, trade, barter, debt, given, stolen, lost, injury, cure or event;
- **who/where** it came from, **what** (with kind, grade and count), and **why**.

Kinds, art types and sources are fixed lists the AI picks from, never words the code guesses from. Each person also gets a
**closeness** from −3 (hostile) to +3 (family, master, Dao companion).

**2. Rules, by type and source** (values in low-grade stones from the price table):

| Source | Cap |
|---|---|
| gift | the giver's wealth (their sheet) × closeness share: −3..0 → 1%, +1 → 3%, +2 → 10%, +3 → 25% (family, master or Dao companion 50%); the giver loses it |
| reward | 5 × a pill of his realm's norm grade |
| found | his grade; up to 2 steps higher in a hidden place (realm, ruin, tomb, cave); at most 3 of a thing |
| trade | price table ±20%, a discount of up to 30% by closeness; code charges the price, not the story |
| barter | values within ±30%, else the gap is a gift |
| teaching (art) | at most one grade step above the teacher's realm norm, starting at Initial |
| treasure or teaching (progress) | at most 25% of a stage from someone a realm higher, else 10% |
| realm | stages only; a realm gate needs `/breakthrough`; losing realms is always allowed |
| root, physique | one step better at most, from a treasure or a great event; physiques from the fixed list |
| lifespan | +5 / 20 / 100 / 500 years by grade |
| given, stolen, lost | taken away, no cap |

**3. Limits before the reply.** The narrator's note says what is possible in this scene: what each person present could
give, what they could teach, what this place could hold, and what his body allows.

**4. Trim, then reconcile.** What goes over a cap is given at the cap (a lower grade, fewer, less). The next note tells the
narrator how to make the story fit ("the fruit gave less than it promised").

**5. Conditions and item effects as data.** Poisons, curses, seals, exhaustion and blessings are conditions built from
blocks:
- BP ±%, cultivation speed ±%, healing ±%;
- blocks cultivating, crafting or fighting; hides his realm; senses realms higher;
- for N days, or until cured by a named cure.

Special items carry the same blocks while held, or cure a named condition when used.

**6. Transitions with handlers:**
- **home:** a sect dorm, renting, buying, a gift, inheritance, adoption, marriage, or the home being lost;
- **sect:** joining, rank, leaving, with the monthly stipend;
- **the owner's death:** the house passes to the surviving spouse, else the eldest living child, so he owns it if that's him;
- **his death** (wound 100) and **his lifespan's end:** the game is over until a rewind.

**7. The story-facts net.** An effect no rule fits is kept as a story fact on the panel, with no effect on numbers, and
logged as unhandled. The commonest ones get rules next.

**Invitations** are permission, not promises (the player): an invited person is welcome, and comes by on a chance of their own (by closeness and their own life), maybe never.

**New arts and weapons** (the player, 2026-11-30): where they come from decides who makes them.
- **From the story, the AI names and describes them, and code sets their numbers.** Grade comes from the rules above, power from the grade tables, and an art starts at Initial. Each story art has an **element** from a fixed list. An element art goes past Medium only with a root that carries it:
  - the five elements need a mixed root or a single root of that element;
  - a variant needs that variant root;
  - yin, yang and no element suit anyone, and the Chaos Body takes every element.
- **A special art, weapon or treasure may carry a signature:** at most two blocks, held by grade. BP, speed or healing are capped at ±5 / 10 / 15 / 25% for Mortal / Earth / Heaven / Immortal. Hiding his realm needs Earth grade or above; sensing a realm higher needs Heaven or above. A signature counts while he knows the art, or carries or wears the thing, and shows as "✦" on the panel.
- **Signature rules from the 30 Nov QA:**
  - Each stat counts once: two "+10% BP" parts are one, held to the grade.
  - An art never stops anything. Only a thing he can drop, or a condition with a cure, can.
  - Per stat, only his **two best art signatures** count, plus everything he carries or wears, and the whole signature part is held to **±50%**.
  - An imitation (a gift trimmed to nothing) has no signature.
  - A signature leaves with the last thing of its name, so a plain thing bought later doesn't inherit it.
  - A second special thing with a name he already holds is saved as "Name (II)".
- **Elements are read from words:**
  - Synonyms map to the element: lightning→thunder, frost/snow→ice, shadow/dark→darkness, flame/blaze→fire, gale/storm→wind, and so on.
  - When the report gives no element, the art's name is read ("Frost Palm" is ice). A name that names no element is "none".
  - Arts saved before this keep fitting every root.
- **From the market and crafting, code makes them** from the fixed recipe list and manual names.

## 21. Build phases (playtest after each)

1. **Stats:** hero and NPC sheets, BP, fight bands, injuries, items, equipment, money, clock, NPC growth. Working inside the normal novel first.
2. **Personal space:** the screen, actions, tiers, facilities, the log, guests and residents, enter and exit, shops, crafting.
3. **Chat:** 1-to-1 and group, @mentions, asterisks, pictures, moving in.
4. **The System and story #1:** milestones, the Life Simulator, physiques, the second picker, the preset itself.
5. **Raids, auctions, sects, fame, the demonic path.**

### Keeper prompt: rules vs steps (30 Nov trial)

The player suggested writing the memory step's cultivation rules as numbered steps with forks. The two prompts (`KEEPER_CULTIVATION` and `KEEPER_CULTIVATION_STEPS`) were compared on 13 exchanges: 7 real exchanges from the local QA story and 6 written for arts, finds, a stall, a calm talk, meditation and a gift, with gemini-3-flash-preview, one run each (`CultivationKeeperLiveTest`).

- **Result:** the rules prompt did as well or better.
  - Both got the fights, pills, invitations, calm turns, meditation hours and the thunder element right.
  - The steps prompt missed two signatures (the blade's BP, the pendant's realm-hiding).
  - It also re-reported a box from the exchange before, gave a poison a fight block with no end, and logged practice hours for a lesson.
  - The rules prompt stays live. The steps prompt is kept for later trials.
- **What both did, now handled by the code** (`CultivationKeeperReplayTest`):
  - The same coins came both in money and as a money effect, so a stall was paid twice. Money effects now win.
  - The same thing came in gained and as an effect, and the dedupe dropped the copy that carried the signature. Copies are now merged field by field, effects first.
  - An art came in learned and as an effect, so learned added it first and skipped the teaching cap, element and signature. A new art now always goes through the art effect.
  - A harm came with neither days nor cure. It now wears off in 7 days.

### Browser playtest fixes (30 Nov, story 61)

- **First panel:** a new story's first panel can time out while the opening's memory is kept. The page now retries every 4 s, up to 12 times, until the space screen shows.
- **Visitors:** someone at the door stops an action at 08:00 on their day. Before, the clock stopped wherever his waking hours ran out, once at 02:15.
- **Age limits:**
  - The narrator note carries what his body can do: under 1 a baby who can't stand, walk or talk; 1–3 a toddler; 3–6 a small child.
  - Under 3, `/leave` and `/home` have him carried by someone of the household, and the button reads "Be carried out".
- **The market:** each grade's materials are listed once. Steps 0 and 1 are both Mortal, so they had come twice.
- **His parents:** the space's family match ("his father", "his mother") is shown on the screen and told to the narrator. The world had written the mother's role as "Household manager", and the opening made her his mother anyway.
- **Story facts:** the log reads "Story fact: …", without "fact:" a second time.

### Qi and the pace (30 Nov balance fix)

**Qi:**
- A stage needs its Qi: Mortal 2,160, a Qi Condensation layer 4,320, a Foundation stage 14,400, and so on (the old hours per stage).
- Meditation earns **Qi per hour = root × method × wound × body × path × the place (tier, meditation chamber, spirit vein) × age**.
- Qi left over after a stage carries into the next stage at that stage's own need. Before, a gain was a % of the current stage, so a mortal's leftover filled Qi Condensation layers twice as fast.
- Progress is still stored as a %, so saves are unchanged. The screens show "Qi 1,240 / 4,320" and "+1.0 Qi/h".
- Pills and story effects still give a % of a stage.

**Age factor:**
- ×0.1 under 3, ×0.25 from 3 to 6, ×0.5 from 6 to 12, ×0.75 from 12 to 16, whole from 16.
- A long meditation is counted bracket by bracket as he grows (`qiOver`, with `hoursFor` as its inverse).

**NPC growth:** 8 h a day under 20, 4 h from 20 to 40 (work and family), 2 h after 40. Before, everyone cultivated 8 h a day for life.

**Pace with every waking hour, no method, a plain home** (`CultivationPaceTest`; a method multiplies it, ×1 to ×3):

| Root | 3 | 6 | 12 | 16 | 20 |
|---|---|---|---|---|---|
| Trash | Mortal 15% | Mortal 53% | QC1 | QC2 | QC4 |
| Average | Mortal 30% | QC1 | QC2 | QC4 | QC7 |
| Genius | Mortal 60% | QC1 | QC5 | QC9 | peak |
| Variant | Mortal 90% | QC2 | QC7 | peak | peak |

A side-branch father of 35 goes from QC2 to QC3 in ten years (it was QC9 before).

## 22. Phase 3 as built (30 Nov): chat

**Storage:**
- `dt_story_chat` (V51) holds one row per line, by thread: `group`, `p:<card ids>` for a private talk, or `s:<id>` for a sound transmission.
- `seq` is the turn the line was said after, so a rewind deletes it. `kept_seq` is the `/leave` turn whose memory step saved it, so a rewind of that turn unsaves it.

**The endpoint** is `POST /story/space/chat {storyId, thread, text, with}`. Each message:
- takes **one AI call** on the story's model (`StoryPrompts.SPACE_CHAT`, JSON `replies` and `invited`);
- moves the clock 2 minutes, plus 1 for each person who answers, up to 5.

**Who answers** (`CultivationChat`):
- `@Name` calls on someone; any word of a name works. `@all` calls on everyone. With no mention, at most 2 people answer, whoever the moment fits.
- Answers from anyone outside the thread are dropped.
- The prompt gives each person their card (`hereCard`), what they're doing (someone asleep answers only when called on), the thread so far, and the end of the last narrator reply.

**Babies:** under 1 he babbles, from 1 to 3 he says single words, and the others answer a child.

**Private talks:**
- People in a private talk don't answer in the group thread.
- A sound-transmission talisman (an item whose name has "transmission") reaches one card that isn't here. The talisman is burned on the first message.

**Moving in:** when he asks someone to move in or stay as a guest, and they accept, `CultivationSpace.invited` applies the rules of his place.

**On `/leave`:**
- The narrator gets what was said, as background, with private talks kept private.
- The memory step gets the whole stay's talk, by thread, so each card learns only what was said in front of them. Then the lines are marked as saved.

**UI:** `SpaceChat.tsx` in the space screen has thread tabs, bubbles with *actions* in italics, @ chips, a 🔒 private-talk picker (📡 far away with a talisman), and Enter to send.

**Not yet:** pictures from chat lines. The picture system draws from narrator replies, so chat pictures need their own menu.

### Coming home and leaving with people (30 Nov, the player's wish)

**Coming home:**
- `/home` narrates the way back and **stops at the door** (`homeNote`).
- The memory step's `at` decides whether he's there (`CultivationSpace.atHome`): the host is the owner or a resident, or the place is the home's name. The day must be within one day.
- When the reply reported no place, he's put at the door (`atDoor`). When it reported somewhere else (something happened on the way), there's no door and the novel goes on.

**The door in the UI:**
- After a `/home` that ends at the door, the composer is replaced by **🏠 Enter <home>** and a "Not yet" link. "Not yet" brings the input back for that `/home`.
- While he's at the door, the header 🏠 enters instead of sending `/home`.
- A scene that only passes through his home shows no gate; the header icon is enough.

**Going in** uses `POST /story/space/visit`:
- His home comes first (`entered`, with the guests from the last `/home with …`). Otherwise it's someone else's home as a guest.

**The welcome:**
- One chat call, only when there's a reason and someone awake to notice: a wound, guests, 4 or more story turns away, or the hour (after 22:00 or before 05:00).
- Replies land in the 👥 thread, and an empty reply is fine. A failure never blocks going in.

**Leaving with people:**
- **Leave with…** prefills "*turns to X* Will you come with me?" in the chat, editable. `ChatRequest.ask` holds the ids.
- Each person answers in character, and `going` gives yes or no plus any condition. A missing answer counts as no.
- **All yes:** `/leave` with them. **Some no:** those people are unticked and a note says who refused. He can talk them round, or leave with whoever agreed.
- A condition stays in the chat transcript, which the `/leave` narrator and the memory step both read.

## 23. Phase 4 as built (30 Nov): the System and the root picker

**The root picker:**
- A preset whose start sheet has `"root": "pick"` shows "His spiritual root" at New Play, and `NewPlayRequest.root` carries the pick.
- The choices are Random, Trash, Average, Genius ×5 and Variant ×7.
- Random, or no pick, rolls the root as before, and one game in ten also rolls a physique (Chaos Body 1 in 100; never Nine Yin for him).

**The System** is on when the preset says `"system": true`. It lives in `Ledger.system`, so a story rewind takes it back; a space undo calls `CultivationSystem.undone`.

**Milestones:**
- Every stage reached for the first time gives one (`CultivationSystem.after`, called after space actions, story turns and `/breakthrough`). `highest` keeps a stage from counting twice.
- A long seclusion can bring several, picked afterwards. At most 12 wait at a time.
- The three rewards are code-drawn and seeded per story and stage, so a rewind redraws the same:
  1. an **art** (element his root carries, a typed name) or a **method**, at his stage's norm +2, as a gift past the gate;
  2. **talent or body:** root purity one step (trash→average→single element), a physique awakening when he has none, or a lasting blessing (+5% BP, +5% speed or +10% healing, one of a kind per realm);
  3. **knowledge:** +1 mastery on his best unfinished art (past the gate), +1 craft level, or a Dao Insight of +30% of a stage.

**The Life Simulator:**
- It waits at birth and on entering each realm. "Run the simulation" makes one AI call (`StoryPrompts.LIFE_SIMULATOR`) for 10–15 "Age N:" lines to his death, using his family, the people on cards and the world.
- Then 1 of 3 rewards, one step better (norm +3, insight +50%).
- The narrator only knows he has a System nobody can sense, that the simulations haven't happened, and the last three rewards.

**UI:** the ⚡ header button shows a count of what's waiting. Its drawer lists milestones, simulations (Run, the lines, then the three rewards) and the log.

**Physiques filled in:** Thunder Body thunder arts +30%. Star Body ×1.25 cultivation (×2 at night under open sky, averaged: the code can't see the sky). Hundred Poison Body shrugs off any poison, venom or toxin condition.

**Not yet:** milestones for a first entry into a hidden realm or a new region (that needs region tracking), and AI-written names for milestone arts (typed names for now).

### Region milestones and System names (30 Nov)

**First entries:**
- The memory step reports `at.region` (the wide land, never a town or building, kept the same until the story truly crosses into another) and `at.hidden` (a hidden or secret realm, a sealed small world, an inheritance ground).
- `CultivationSystem.entered` keeps the lands in `SystemState.regions` (normalised: "The Jinghe Prefecture" = "Jinghe").
- The first land is home. A new land, or any hidden realm, gives a milestone, "First entry into …", with its three rewards seeded by the land.
- The reply must name the land (its longest word is in the text), so the memory step can't farm lands the story never showed.
- A land counts once. Land milestones carry no stage index, so a space undo doesn't remove them, and a story rewind does through the ledger.

**Names:**
- An art or method reward is drawn with a typed name. A milestone's is then named in the world's style by one background call (`StoryPrompts.SYSTEM_NAMER`, "Name — what it does"), after a space action or with the story turn's memory step.
- A simulation names its rewards in its own call (`names`), at no extra cost.
- The code keeps the type, element and grade. A failure, a blank or an overlong name keeps the typed name.

## 24. Phase 5 as built (30 Nov): raids, auctions, sects, fame, the demonic path

All of it is `CultivationStanding`, with the numbers in `Ledger.standing`, so a story rewind takes it back.

**Fame** is kept by land, using the same land names as the region milestones. The first land is home.
- **Reporting:** the memory step reports a `fame` effect with the kind of deed. The code sets the amount: a tournament won 10, a famous kill or a sect honour 5, a craft or a public feat 3, a scandal −5. The total is at most ±15 an exchange, within 0–100.
- **The words:** whispered of at 10, known at 30, famous at 60, legendary at 90.
- **What it does:** the market takes 5%, 10% or 15% off at 30, 60 or 90 fame. The narrator is told how known he is where he stands.

**The sect:**
- **Contribution:** the memory step's `contribution` effect counts, at most 5 pills' worth at his level per job.
- **The Exchange:** the ⛩ button on a market offer buys it at 80% of the price in contribution points.
- **Promotion by realm,** never a demotion: inner at Qi Condensation 7, core at Foundation, elder at Golden Core. It's checked after story turns, space actions and `/breakthrough`. The stipend follows the rank, as before.

**Auctions:**
- **Opening:** the memory step's `auction` effect (he's at an auction house's sale) opens one. Five lots are drawn from his level to +3 grades, each opening at half its value, with a rival whose hidden limit is 0.8–1.6 × its value.
- **Bidding** from the Stats panel. He must top the current bid by a step (10% of the opening) and hold enough, counting what he already leads. A bid over the rival's limit leads at the limit plus a step (no more than he offered); under it, the rival answers a step higher, up to the limit.
- **The hammer:** "Leave the auction", or the next story turn without an auction, closes it. He pays for what he leads and takes it, and the narrator gets the results as news.

**Raids** (§9's formula):
- **The chance a day** = 0.2% × (home fame ÷ 50) × (1 + log₁₀(stored ÷ 1,000)), where stored is his stones plus the things he isn't wearing. ×0.5 with a concealment formation, ×0.2 on a sect's grounds, 0 when the defence (a defensive formation, half a thief per level, plus his residents with the group falloff) is at least 1.5 × the thieves (three of his realm's middle stage).
- **Inside:** a raid interrupts like a knock, always, whatever the settings, with ⚔ Fight (beside his people) or Flee.
- **Away:** one roll a day through the story turn's days, the defence alone. The result goes to his inbox and the narrator's news.
- **When raiders win:** they take 10–30% of his stones and of each stack he isn't wearing, and a 30% chance a facility loses a level. The space and the people are never lost.

**The demonic path:**
- **Entering it:** the memory step's `path` effect (a demonic method or vow; a great purification turns him back).
- **What it does:** a demonic path cultivates ×2, as before. A kill he wins devours 5% of a stage × (their BP ÷ his), at most 20%. Every stage gained on the path adds a heart-demon mark, −10% at each gate. The narrator is told that righteous people who learn it turn hostile.

**Not yet:** fame decay, invitations driven by fame, auctions announced as dated events (they open when the story has him at one), and an attack that comes while he's out in the story (raids hit his home).

### The rest of phase 5, the Vault and closed-door breakthroughs (30 Nov)

**Fame fades:** 5 a year in a land where he has done nothing worth telling (`faded`, from the day fame last grew there).

**Invitations and dated events:**
- **The chance:** each story day in a land, 0.2% + 1% × fame ÷ 100 of an invitation, 7–30 days ahead. It's an auction (40%), a banquet (30%), a tournament (20%) or a sect's recruitment (10%, without a sect). At most three wait at once.
- **Where they show:** the narrator's note ("He holds an invitation: … on Day …"), the news, and 📜 lines on the Stats tab.
- **Attending:** an auction he attends within 3 days of an invitation takes its name and answers the invitation.

**The road:**
- **The chance:** a famous man carrying riches may be waylaid. Each story day out, half a raid's chance on what he carries (stones and pouch), by the fame where he is.
- **When it comes:** an ambush event tells the next reply to stage it (three of his realm's middle stage). That fight counts although he didn't seek it: the input is marked "ambush:", which the fight filter accepts.
- **If it beats him:** robbers take 10–30% of his stones and what he carries. The ambush ends once fought, or after a day.

**Carrying and storage** (the player's ask):
- **What he carries:** a pouch of 8 stacks. A storage ring (an accessory named storage, spatial or qiankun) adds 10, 20, 40 or 80 by grade.
- **Home storage:** a chest of 10 stacks, or a **Vault** building (levels 1–3: 50, 500 or 5,000 low stones; 7, 30 or 90 days) for 30, 60 or 120.
- **The 🗄 Storage panel** in his space moves stacks both ways (`POST /story/space/store`). Leaving home, what won't fit stays in the store; out in the world, what won't fit is left behind; the market and the Exchange refuse when his pouch is full; the auction house delivers to his home what won't fit.

**Raids now** take from what's stored at home. While he's in, they also take from his stones and pouch; away, those are with him. A vault keeps a quarter of the store safe per level (at least a quarter can still go). The chance counts what's there to take.

**Closed-door breakthroughs:**
- At a realm gate, the space shows **⚡ Attempt the breakthrough**: the same code roll and tribulation as `/breakthrough`.
- The result goes to the log and the stay the narrator hears of on `/leave`.
- Milestones, heart-demon marks and promotion follow as after any action.

### His places (30 Nov, the player's ask)

**A new place is another of his.** A house, cave abode or lodging the story gives him while he has a home is kept as one of his places (`Standing.properties`, `CultivationProperty.adopted`); it doesn't replace the home. One place is his **home**: where `/home` goes and where raids are rolled.

**Each place keeps its own** buildings, storage (`Property.store`; the home's is `Standing.store`) and residents.

**Using them:** when the story has him at one of his places (by its name, or its owner's card as host), the Enter button goes in (`atOne`, `entered`).
- Inside, it's his with its own holding: he meditates, builds, uses its storage and chats with whoever lives there.
- What changes there is saved back to it after every action, chat and `/leave` (`synced`).
- Raids at home aren't rolled while he's in another place.

**🏠 His places** (Stats tab, `POST /story/property`):
- **Make home:** the old home becomes one of his places, with its store, buildings and residents. Nobody moves.
- **Sell:** owned places only. The price is 300 × 3^tier plus half of what its buildings cost. People must have moved out first, and what's stored there comes home if it fits.
- **Leave it, or end the lease:** the same checks, without money.
- If the story takes his home away, his next place becomes home.

**Moving people:**
- In a place, tick residents and pick **"Ask to move to…"** one of his other places (not a family home, which isn't his to offer). The chat request is prefilled and each person answers in character, with ties to the place and the people as reasons.
- Those who say yes move into the chosen place as its rooms allow. Whoever doesn't fit stays where they live.
- This works from the new place, or after going back to the old one in the story.
