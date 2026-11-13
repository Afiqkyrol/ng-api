# Tier 1 Content Pack: Draft v0.1

Everything the four tier 1 regions need for the first playable (`19-build-plan.md`): locations, encounter tables, gathering, about 40 events, 6 shared events and the first story chain. The event format is in `13-events-and-narrator.md`, enemies in `22-bestiary.md`, the map in `12-world-map.md` and the tone in `20-setting-and-tone.md`. All numbers and item names are placeholders until the item catalog is written.

Events are written here in short form. Each becomes one JSON template when built.

## Outcome shorthand

| Short | Meaning |
|---|---|
| **Cult N** | N days' worth of meditation at your current rate (`06-progression.md`) |
| **D×N** | N × D(your layer) Low spirit stones (`17-economy.md`) |
| **K±N** | Karma |
| **St(faction)±N** | Standing with a faction (`11-sects-and-factions.md`) |
| **Fact(role: fact)** | An NPC fact (`15-npcs.md`): `owes_you`, `grudge`, `fears_you`, `met` |
| **Fight(template ×N)** | A fight with templates from `22-bestiary.md`. Win / lose outcomes follow it |
| **Inj L / H** | A Light or Heavy injury |
| **Check(stat ≥ x)** | A stat-share check against target x (5–95%) |
| **Flag** | A flag set; "world flag" survives between lives |
| **→ event** | A follow-up event |

## Stonebrook Valley

Mortal farmland in a river valley. No sect cares about it, which is why bandits do.

### Locations

| Location | Kind | Actions |
|---|---|---|
| **Stonebrook Village** | Village | Rest, a small shop (food, bandages, Low pills), meet villagers |
| **Hunter Bai's Lodge** | Lodge | Sell pelts and cores, buy bows and traps, hunting events |
| **The Old Shrine** | Shrine | Meditate (wild ×1; once per life a dream event) |
| **Wolf Ridge** | Wilds | Explore (more wolves), gather |
| **The Bandit Fort** | Fort | Found by events; boss: Bandit Chief Hu |

### Encounter table

| Result | Weight | Details |
|---|---|---|
| Fight | 40 | Grey Wolves 30, Wild Boar 25, Petty Bandits 20, Green Bamboo Snakes 15, Alpha Grey Wolf pack (elite) 7, Rogue Cultivator 3 |
| Gathering | 25 | Common herbs, wolf pelt, boar tusk |
| Discovery | 10 | A herb patch, a hidden site (`21-ai-discovery.md`) |
| Meeting | 10 | Villagers, Hunter Bai, a rogue cultivator, a wandering merchant |
| Story event | 15 | The events below |

### Events

| ID | Summary | Choices → outcomes |
|---|---|---|
| `sb.wolves_at_the_pen` | At night, wolves circle a farmer's sheep pen. {farmer} stands at the gate with a pitchfork | **Fight** → Fight(Grey Wolf ×3); win: K+2, Fact(farmer: owes_you), a meal and a bed. **Scare them off with Qi** (Qi Lv 3+) → Check(Divine Sense ≥ 0.20); success as a win, failure → the fight. **Walk on** → K−1 |
| `sb.hunters_test` | Hunter Bai says he'll show you the old hunting trails if you bring him a boar tusk you took yourself | **Accept** → flag; bring a tusk → Bai's map: Wolf Ridge gives +50% gathering for this life, Fact(Bai: met), a Low grade bow. **Refuse** → nothing |
| `sb.lost_child` | A village boy went up Wolf Ridge for firewood and didn't come back. Dusk is close | **Search with your senses** → Check(Divine Sense ≥ 0.25): success K+3, Fact(mother: owes_you); failure → Fight(Grey Wolf ×2), then found anyway, K+2. **Search on foot** → Fight(Grey Wolf ×2–3); win: K+3. **It's not your problem** → K−2 |
| `sb.tax_men` | Two of the Lan Kingdom's tax men are beating a farmer who can't pay. They carry swords they barely know how to use | **Stop them** → Fight(Petty Bandit ×2, renamed "Tax Enforcer"); win: K+2, flag `sb.tax_men.beaten` (a later tax event is harsher). **Pay his tax** → −D×1, K+2, Fact(farmer: owes_you). **Walk on** → nothing |
| `sb.shrine_dream` | You fall asleep at the Old Shrine and dream of a valley of broken swords under a red sky. You wake with your face wet | **Meditate on it** → Cult 5, flag `thread.dream_1` (the Unbroken Thread's first hint, `20-setting-and-tone.md`). Once per life |
| `sb.wounded_cultivator` | A rogue cultivator lies in a ditch, a sword wound in his side. His storage pouch is still on his belt | **Heal him** (needs a healing pill or a healing skill) → K+3, Fact(cultivator: owes_you); he returns later with a manual page (→ `sb.wounded_cultivator.repay`, 30–90 days). **Take the pouch** → items (a Low pill, D×1), K−3; 50% he survives: Fact(cultivator: grudge). **Finish him and take it** → items, K−5, no grudge. **Leave** → nothing |
| `sb.bridge_toll` | Three bandits block the stone bridge and want a "toll" | **Pay** → −D×0.5. **Fight** → Fight(Petty Bandit ×3); win: D×0.5 from their pockets, flag `sb.bandits` +1. **Talk them down** → Check(Dao Heart ≥ 0.20): success they step aside and you learn where the fort is (flag `sb.fort_found`); failure → the fight. Repeatable until the fort falls |
| `sb.bandit_fort` | (Needs `sb.fort_found`, or `sb.bandits` ≥ 2.) The bandits' fort sits on a hill above the valley, behind a rotting palisade | **Attack** → Boss(Bandit Chief Hu, `22-bestiary.md`); win: his drops, K+3, St(Stonebrook) world flag `sb.fort_fallen` (no more bandit events here this life, fewer in later lives). **Sneak in for the stash** → Check(Agility ≥ 0.25): success D×5 without the fight, Fact(Hu: grudge); failure → the boss fight with you at −20% HP. **Leave it** → nothing |
| `sb.harvest_festival` | The village holds its harvest festival. The elder asks, a little afraid, whether the "immortal" would bless the fields | **Show your cultivation** → K+1, the village reveres you (cheaper prices); flag `noticed` (more rogue cultivator meetings in this region for a year, `20-setting-and-tone.md`, Treasure brings death). **Say you're just a traveller** → nothing. **Bless them quietly** (Wood branch) → K+2, no flag |
| `sb.cliff_herb` | A herb glows on a cliff face above the river | **Climb** → Check(Agility ≥ 0.25): success a Mid grade Spirit Grass; failure Inj L. **Pluck it with Qi** (Qi Lv 5+) → the herb. **Leave it** → nothing |

## Riverbend Town

A walled river town: the market, the Myriad Treasure Guild's branch, the docks and the gate of the Green Reed Sect.

### Locations

| Location | Kind | Actions |
|---|---|---|
| **The Market** | Shop | Buy and sell tier 1 goods (`17-economy.md`) |
| **Myriad Treasure Guild branch** | Guild | Commissions, appraisal, a small auction each month |
| **The Drunken Carp Inn** | Inn | Rest, rent a room (meditate ×1), rumours |
| **The Docks** | Docks | Fishing work, river crabs, boats downriver (a later travel option) |
| **Green Reed Sect gate** | Sect | The sect trial, sect services for members (`11-sects-and-factions.md`) |
| **River God Shrine** | Shrine | Offerings (small Fortune events) |

### Encounter table

Riverbend is a town: fewer fights, more meetings.

| Result | Weight | Details |
|---|---|---|
| Fight | 15 | Thugs (Petty Bandit) 50, River Crab 30, Rogue Cultivator 20 |
| Gathering | 10 | Fish, river herbs (at the docks and riverbank) |
| Discovery | 5 | A hidden site downriver |
| Meeting | 35 | Merchants, sect disciples, guild clerks, rogue cultivators, the old fisherman |
| Story event | 35 | The events below |

### Events

| ID | Summary | Choices → outcomes |
|---|---|---|
| `rb.drowning_child` | The example in `13-events-and-narrator.md` | As written there |
| `rb.green_reed_trial` | The Green Reed Sect opens its gate for its yearly trial. Anyone may try | **Test your body** → Check(Physique ≥ 0.25): join as an outer disciple. **Test your mind** → Check(Comprehension ≥ 0.20): join as an outer disciple. **Fail either** → offered a place as a **servant disciple** (chores, half the sect's benefits, can still rise, `11-sects-and-factions.md`). **Don't try** → nothing. Yearly |
| `rb.guild_commission` | The guild clerk pins up a delivery: a sealed box of herbs to Stillwater Temple | **Take it** → travel to Misty Pine Hills within 10 days: D×2, St(Guild)+1; open the box on the way → Check(Divine Sense ≥ 0.15) to reseal it: success a Low pill and nobody knows; failure St(Guild)−3. **Decline** → nothing. Repeatable with different destinations |
| `rb.pickpocket` | A girl of ten bumps into you in the market. Your pouch is lighter | **Chase her** → Check(Agility ≥ 0.20): your stones back. **Let her keep it** → −D×0.5, K+1, Fact(girl: owes_you); she becomes a town informant (better rumours). **Catch her and beat her** → stones back, K−2 |
| `rb.rigged_dice` | A dice house by the docks. The house wins too often | **Play honestly** → −D×1. **Watch the dice with your senses** → Check(Divine Sense ≥ 0.25): success D×3, Fact(owner: grudge); failure −D×1. **Expose the rig loudly** (after a success) → K+1, a fight with the owner's thugs (Petty Bandit ×3) |
| `rb.dock_crabs` | The dock master offers pay to clear river crabs from under the piers | **Accept** → Fight(River Crab ×2); win: D×1, fish. Repeatable every 30 days |
| `rb.reed_bullies` | Two Green Reed outer disciples are smashing a pottery stall because the potter "looked at them wrong" | **Stop them** → Fight(Sect Disciple ×2, Green Reed); win: Fact(potter: owes_you), St(Green Reed)−2, Fact(disciples: grudge). **Report them** (Green Reed member) → Check(Dao Heart ≥ 0.15): St(Green Reed)+1, the disciples punished, Fact(disciples: grudge). **Look away** → nothing |
| `rb.mine_rumour` | At the inn a drunk miner swears the Old Iron Mine has "red men" in it now, and miners who go in don't come out | **Buy him another drink** → −D×0.1, flag `mine.rumour` (starts the chain, below). **Ignore him** → nothing |
| `rb.old_fisherman` | An old man fishing off the pier offers you tea. You can't read his cultivation at all | **Sit with him** → he asks a riddle: Check(Comprehension ≥ 0.30): Cult 20 and flag `rb.fisherman.liked`; failure: he laughs and leaves. **Leave politely** → nothing. **Be rude** → he looks at you once; Inj L, K−1. Rare (weight 3). The fisherman is a hidden old monster; later events use the flag |
| `rb.fake_pills` | A stall sells "Foundation Pills" at a tenth of the price | **Buy one** → −D×2, a fake pill (useless). **Check it with your senses** → Check(Divine Sense ≥ 0.20): it's chalk and honey. Then **expose him** → St(Guild)+2, Fact(seller: grudge); or **say nothing** |

## Misty Pine Hills

Cold, foggy pine hills around Stillwater Temple. A weak spirit vein runs under them.

### Locations

| Location | Kind | Actions |
|---|---|---|
| **Stillwater Temple** | Temple | Lodging for work, healing (paid in karma-gated donations), Light/Fist/Iron Body teaching for good karma |
| **The Weak Spirit Vein** | Spirit vein | Meditate ×2 (open, often contested) |
| **Monkey Forest** | Wilds | Spirit monkeys, monkey fruit |
| **Mist Caves** | Caves | Explore, hidden sites |
| **The Hermit's Hut** | Hut | Found by an event |

### Encounter table

| Result | Weight | Details |
|---|---|---|
| Fight | 30 | Green Bamboo Snakes 35, Spirit Monkeys 35, Rogue Cultivator 15, Grey Wolves 15 |
| Gathering | 30 | Pine resin, mist herbs, monkey fruit |
| Discovery | 15 | Caves, a hidden site |
| Meeting | 10 | Monks, lost travellers, woodcutters |
| Story event | 15 | The events below |

### Events

| ID | Summary | Choices → outcomes |
|---|---|---|
| `mp.temple_work` | The temple's head monk offers food and a mat in exchange for 30 days of work | **Work** → 30 days pass: Cult 10 (meditating between chores), St(Stillwater)+2, K+1. **Decline** → nothing. Once per year |
| `mp.monkey_thieves` | Spirit monkeys drop from the pines and run off with your pack | **Chase them** → Fight(Spirit Monkey ×3); win: your pack back and 2 monkey fruit. **Throw food to distract them** → lose a food item, get the pack back. **Let it go** → lose one random fight item |
| `mp.mist_cave` | A cave mouth breathes cold mist. Deeper in, the Qi is thicker | **Go in** → a hidden site (`21-ai-discovery.md`): a small spirit vein that gives ×2 meditation for 30 days, then runs dry. **Mark it for later** → the site appears on your map |
| `mp.lost_travellers` | A merchant family is lost in the fog, going in circles | **Guide them** → Check(Divine Sense ≥ 0.20): success K+2, D×1 as thanks; failure 3 days lost, then out. **Rob them** → D×2, K−4, Fact(merchant: grudge). **Ignore them** → nothing |
| `mp.snake_bite` | A woodcutter lies on the path, his leg swollen black from a snake bite | **Treat him** (an antidote, Alchemy or a healing skill) → K+2, Fact(woodcutter: owes_you). **Carry him to the temple** → 2 days pass, K+2, St(Stillwater)+1. **Walk on** → K−2; he dies (world flag) |
| `mp.monk_debate` | A young monk asks you, sincerely, why you cultivate | **"To live forever"** / **"To protect someone"** / **"To defy the heavens"** → each a Dao Heart check (`03-realms-and-levels.md`) at 0.20: success Dao Heart +1. Records your answer as a flag the narrator uses later. Once per life |
| `mp.hermits_hut` | A hut in a valley the fog never leaves. A broken formation flag lies at the door | **Repair the formation** → Check(Comprehension ≥ 0.25) or Formation Lv 3+: a Formation manual page (vol 1) and the hut as a meditation spot (×1.5). Failure: Inj L. **Leave** → nothing |
| `mp.pine_ghost` | A pale figure stands among the pines at night, repeating a name | **Fight it** → Fight(Wandering Ghost, a weak tier 1 version); win: ghost crystal. **Perform rites** (St(Stillwater) ≥ 10 or monk origin) → K+2, Cult 5. **Ask whose name it is** → Check(Dao Heart ≥ 0.20): a lore fragment and a grave to visit (→ `mp.pine_ghost.grave`) |
| `mp.vein_squatter` | A rogue cultivator meditates on the spirit vein and tells you to find your own | **Share it** → he agrees; your vein meditation ×1.5 instead of ×2 for 60 days. **Duel him** → Fight(Rogue Cultivator); win: the vein, his pouch, Fact(him: grudge or dead). **Leave** → nothing |
| `mp.mist_herb_field` | A slope of mist herbs that only show in the dawn fog | **Gather at dawn** → 3–5 mist herbs (Mid grade). **Gather everything** → 8 herbs, but the field is gone for this life |

## Old Iron Mine

A worked-out iron mine the Blood River Sect quietly took. The miners are slaves now.

### Locations

| Location | Kind | Actions |
|---|---|---|
| **Mine Entrance** | Wilds | Explore the outer tunnels, gather iron ore |
| **The Slave Camp** | Camp | Hidden from the road; events only |
| **Collapsed Tunnels** | Ruin | Explore (corpses, bats), low-grade spirit stones |
| **Overseer's Hall** | Hall | The chain's end; boss: Overseer Gao |
| **The Deep Tunnels** | Ruin (tier 2) | Opens at realm 2; boss: Elder Ape of the Deep Tunnels |

### Encounter table

| Result | Weight | Details |
|---|---|---|
| Fight | 50 | Mine Corpses 30, Cave Bat Swarm 30, Demonic Guards 25, Rogue Cultivator (a prospector) 15 |
| Gathering | 25 | Iron ore, low-grade spirit stone chips, bat guano |
| Discovery | 10 | Old inscriptions, a hidden site |
| Meeting | 5 | A slave, a guard, a prospector |
| Story event | 10 | The events below |

### Events

| ID | Summary | Choices → outcomes |
|---|---|---|
| `om.escaped_slave` | A man in chains runs past you. Torchlight and shouts follow | **Hide him** → Check(Divine Sense ≥ 0.20) to mask his Qi: success K+3, Fact(slave: owes_you), flag `mine.slave_friend`; failure → Fight(Demonic Guard ×2). **Hand him over** → D×1 from the guards, K−3. **Fight the guards** → Fight(Demonic Guard ×2); win: K+2, St(Blood River)−2 |
| `om.ore_cart` | An unguarded cart of spirit stone ore waits at a tunnel mouth | **Take some** → Check(Agility ≥ 0.20): D×2; failure → Fight(Demonic Guard ×2). **Leave it** → nothing |
| `om.trapped` | Behind a rockfall, someone is tapping on stone | **Dig** → 3 days, Check(Physique ≥ 0.20) (failure: 5 days): 50% a trapped miner (K+2, Fact(miner: owes_you)), 50% a Mine Corpse that was tapping (Fight(Mine Corpse ×2)) |
| `om.corpse_pit` | A pit of dead slaves. Some of them are moving | **Fight** → Fight(Mine Corpse ×3); win: bone dust. **Burn the pit** (Fire branch) → K+1, no fight, the pit is gone. **Leave** → nothing |
| `om.recruiter` | A man in red robes watches you fight, then offers you a place in the Blood River Sect | Appears only with K ≤ 0, a demonic origin, or after `om.escaped_slave` hand-over. **Accept** → join Blood River as an outer disciple (St(Blood River)+5), flag `mine.blood_river_side`. **Refuse** → nothing. **Refuse and insult him** → Fight(Demonic Guard, veteran) |
| `om.bat_tunnel` | The tunnel ahead is black with bats | **Push through** → Fight(Cave Bat Swarm); win: guano (alchemy material). **Go around** → 1 day lost |
| `om.inscriptions` | Deep in a side tunnel, older than the mine: carvings of two armies under a breaking sky | **Study them** → Check(Comprehension ≥ 0.25): Cult 15, flag `lore.sky_war_1` (a Sky War hint, `20-setting-and-tone.md`). **Copy them to sell** → the guild buys them for D×2 |
| `om.slave_escape` | (Demonic sect slave origin only, the life's opening.) Tonight the guards are drunk, and the camp fence has a gap | **Run alone** → Check(Agility ≥ 0.15): free, in Stonebrook Valley. **Take others with you** → Fight(Demonic Guard ×2): win: free with K+3 and Fact(slaves: owes_you); lose: caught, Inj L, try again in 30 days. **Stay** → St(Blood River)+3, you're noticed as obedient (`om.recruiter` later) |
| `om.prospector` | A rogue prospector found a vein of spirit stone chips and wants a partner to guard it | **Partner** → 10 days pass: D×3; 30% he betrays you at the end (Fight(Rogue Cultivator)). **Take the vein yourself** → Fight(Rogue Cultivator): win D×4, K−2. **Decline** → nothing |
| `om.deep_tunnels` | (Realm 2+.) A sealed passage at the bottom of the mine has cracked. Something huge breathes beyond it | **Go in** → Boss(Elder Ape of the Deep Tunnels). **Seal it again** (Formation Lv 5+) → K+1, the guild pays D×3. **Leave** → it stays open |

## The first chain: The Red Ore

The demonic plot in the mine. Five steps; each step is an event with the chain's flags as conditions.

| Step | Where | Needs | Summary | Choices → outcomes |
|---|---|---|---|---|
| **1. The rumour** | Riverbend Town | — | `rb.mine_rumour`, or an escaped slave's story (`om.escaped_slave`) | Sets `mine.rumour` |
| **2. The camp** | Old Iron Mine | `mine.rumour` | You find the hidden slave camp. Slaves dig red ore that hums with blood Qi; the dead are thrown in a pit | **Watch** → Check(Divine Sense ≥ 0.20): learn the guard shifts (flag `mine.shifts`, the step 4 fight starts with one guard fewer). **Free a few now** → Fight(Demonic Guard ×2): win K+2, but `mine.alert` (step 4 has an extra guard). **Report to the Green Reed Sect** → St(Green Reed)+2, flag `mine.reported` (Green Reed disciples join step 4 as allies) |
| **3. The rebellion** | Old Iron Mine | Step 2 | The slaves' leader, {leader}, asks you to strike the hall the night they rise | **Agree** → → step 4 at night. **Betray them to the overseer** → K−6, St(Blood River)+5, the rebels die (world flag), Overseer Gao gives you a Blood River manual page; the chain ends here. **Refuse** → the rebels rise alone and fail (world flag), K−1 |
| **4. The hall** | Overseer's Hall | Step 3 agreed | The rebellion starts. Overseer Gao comes out of his hall, smiling | Boss(Overseer Gao, `22-bestiary.md`), with the flags above changing the guards. **Win** → step 5. **Lose** → Inj H, the rebellion fails (world flag). **Gao uses Blood Escape** → he becomes a rival (`22-bestiary.md`, Decided) |
| **5. The red ore** | Old Iron Mine | Step 4 won | The camp is free. The red ore is still there, worth a fortune to the right buyer | **Free the slaves and destroy the ore** → K+5, St(Green Reed)+3, St(Blood River)−10, world flag `mine.freed` (the mine becomes free to work; Blood River returns in a later life, angrier). **Free the slaves, keep the ore** → K+2, D×10 when sold, Fact(Blood River: grudge). **Keep the slaves working for yourself** → K−8, D×15 over time, the slaves' Fact(grudge). The demonic choice (`20-setting-and-tone.md`, Ruthlessness has a price) |

- The chain's world flags carry into later lives: a freed mine can become a miners' town; a failed rebellion leaves a mass grave a later life finds (`om.corpse_pit` gets a named ghost).
- The narrator gets the chain's flags so each step remembers the last (who you saved, who you betrayed).

## Shared tier 1 events

These can happen in any tier 1 region.

| ID | Summary | Choices → outcomes |
|---|---|---|
| `t1.wandering_merchant` | A merchant with a mule and too many bags | Opens a shop with 4 random tier 1–2 items, one of them overpriced and one underpriced. Repeatable |
| `t1.ambush` | Bandits on the road (normal or elite, by threat budget) | **Fight** / **Flee** (`05-combat.md`) / **Pay** −D×1. Repeatable; rarer once `sb.fort_fallen` |
| `t1.rogue_meeting` | A rogue cultivator at the same campfire. He's watching your pouch | **Trade** → opens a 2-item trade. **Share the fire** → Check(Dao Heart ≥ 0.20): he talks (a rumour or a hidden site); failure: he attacks in the night (Fight(Rogue Cultivator), you start at −10% HP). **Attack first** → Fight(Rogue Cultivator); K−2 |
| `t1.trapped_fox` | A fox kit with a strange white tail caught in a hunter's snare | **Free it** → K+1, a hidden Fortune +1; it follows you for a while (a Beast Taming hint: Beast Taming Lv 1+ can bond it). **Sell it to the hunter** → D×1. **Leave it** → nothing |
| `t1.azure_scout` | An Azure Cloud Sect scout touches your wrist and reads your roots | **Earth root or better** (`08-origins-and-roots.md`) → an invitation to the Azure Cloud Sect's trial in Cloudrest City (flag). **Worse** → "Mortal trash" and he leaves; Dao Heart check 0.15: success Dao Heart +1 (spite is a fine fuel). Once per life |
| `t1.storyteller` | A blind storyteller at a village well tells the tale of Patriarch Shen Wuya walking into Heaven's Rift | **Listen** → flag `lore.last_ascension`, the narrator now knows you know the tale. **Ask what he thinks happened** → Check(Comprehension ≥ 0.20): "Maybe he's still walking." Flag `lore.shen_hint` |

## Counts

| Pool | Events |
|---|---|
| Stonebrook Valley | 10 |
| Riverbend Town | 10 |
| Misty Pine Hills | 10 |
| Old Iron Mine | 10 |
| The Red Ore chain | 5 steps (2 shared with region events) |
| Shared tier 1 | 6 |
| **Total** | 49 templates |

Plus follow-ups named above (`sb.wounded_cultivator.repay`, `mp.pine_ghost.grave`) and the fled-boss return event, written when built.

## Lore drip

The tier 1 events seed the main story without explaining it (`20-setting-and-tone.md`, The Wheel of Samsara):

| Flag | Event | Hint |
|---|---|---|
| `thread.dream_1` | `sb.shrine_dream` | A dream of the Sword Tomb: a place on Thousand Sword Peak you've never seen |
| `lore.sky_war_1` | `om.inscriptions` | Two armies under a breaking sky; not demons, but immortals on both sides |
| `lore.last_ascension`, `lore.shen_hint` | `t1.storyteller` | Shen Wuya's walk into the Rift; maybe he's still walking |
| `rb.fisherman.liked` | `rb.old_fisherman` | An old monster who has noticed you, for reasons he won't say |

## As built (milestone 5)

All 49 templates are in `events/` except `t1.wandering_merchant` (needs shops) and `om.slave_escape` (it's the slave origin's opening, `events/openings.json`), plus the follow-ups named above and a few small new ones (`rb.green_reed_servant`, `rb.rigged_dice.expose`, `rb.fake_pills.expose`, `om.trapped.open`, `sb.hunters_test.again`). Stand-ins until their systems exist:
- **Bosses** fight as an elite of a close template: Bandit Chief Hu (Bandit Swordsman), Overseer Gao (Demonic Guard), the Elder Ape (Rock Ape). Their scripts, Blood Escape and returns come with boss scripts.
- **Sect disciples** in fights are Rogue Cultivators renamed; the pine ghost is a Demonic Guard renamed.
- **Hidden sites** (the mist cave, the hermit's hut) give cultivation over some days and a flag instead of a place on the map (`21-ai-discovery.md`).
- **Items** an event needs and nobody can have yet (healing pills, antidotes) hide their choices; items it gives (the hunter's map, a jade hairpin) are carried but do nothing yet.
- **The guild commission** is a single choice that takes 6 days; delivery quests come with sect missions.
- **The trapped fox's** hidden Fortune is a flag until Fortune exists.
- The Red Ore chain's steps are `ro.camp`, `ro.rebellion`, `ro.hall` and `ro.red_ore` (`events/red_ore.json`).

## Decided

- **Item names** are now in `24-item-catalog.md` (Placeholder names in the content pack).
- **The Lan Kingdom stays background.** Its tax men are a reskinned Petty Bandit ("Tax Enforcer") and appear in 1–2 events per tier 1 region at most; no standing, no court. The kingdom can get a content pack later if the story needs it.
- **Event weights** stay guesses until the first playtest.
