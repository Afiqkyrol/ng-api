# Novel Game (ng) API

The contract between the API and ng-ui for Novel Game (game mode, the story helper and state). Code: `com.cerouno.mythrift.games.ng`. Base URL: `http://localhost:8080`, reached through the Next proxy.

- **Sign-in.** Every endpoint except `auth/login` needs `Authorization: Bearer <token>` (401 otherwise). Saves aren't tied to a user yet.
- **Methods.** GET and POST only.
- **Requests.** POST bodies are wrapped: `{ "body": { ... } }`.
- **Responses.** `{ message, data, detailMessage }`. On errors `data` is null and `detailMessage` is written for the player.
- **Money** is always integer copper (`moneyCp`); the UI converts it to gp/sp/cp.
- **AI.** All AI calls and keys stay on the backend. Game mode uses Gemini (`GEMINI_API_KEY`); `ANTHROPIC_API_KEY` is only needed when `app.ai.game.provider=anthropic`. Without a key, calls that need the AI answer 503.

## Errors

| Status | When |
|---|---|
| 400 | Invalid input |
| 404 | Unknown game or turn, or an empty save slot |
| 409 | Game over, a stale `expectedTurnNumber`, or a turn still in progress |
| 503 | The AI failed, declined or isn't configured. The turn is rolled back and nothing is spent |

## Catalog

`GET catalog/startingSkills` → `[{ skillId, name, element, activation, description, levels: [{ level, summary }] }]`

`skillId`: `time_stop`, `appraisal_eye`, `skill_copy`, `fate_rewrite`, `elemental_sovereign`, `devour`, `undying`, `monster_sovereign`.

`GET catalog/startingWeapons` → `[{ weaponId, name, mainStat, style, description, levels: [{ level, unlocksAtCharacterLevel, damageMultiplier, summary }] }]`

`weaponId`: `katana`, `greatsword`, `archmage_staff`, `sword_and_shield`, `demon_blade`, `rift_revolver`.

## Games

`GET games/list` → `[{ gameId, avatarName, level, gameDay, turnNumber, isGameOver, updatedAt }]`

`POST games/create` (slow: it makes AI calls)
```json
{ "body": { "name": "Kai", "sex": "male", "details": "Shy and polite. A skinny boy with messy hair.",
            "statPoints": { "str": 10, "dex": 5, "vit": 5, "int": 5, "agi": 3, "luk": 2 },
            "startingSkillId": "time_stop", "startingWeaponId": "katana" } }
```
`name` is the avatar's name. `details` is their personality and appearance, up to 2,000 characters: the narrator rephrases the player's input to fit it, and suggested options are based on it. `statPoints` are added to the base 5, must total exactly 30, and each takes 0 to 15.
→ `{ gameId, turnNumber: 0, narration, state, options, changes }`, where `narration` is the prologue and `state` matches `state/status`.

`POST games/delete` `{ body: { gameId } }` → `null`

## Saves

Each game has an autosave and manual slots 1 to 3. The autosave updates after every turn, except a fatal one, so it always loads back to before the death.

`GET games/slots?gameId=` → `[{ slot: "auto"|1|2|3, empty, turnNumber, gameDay, locationName, savedAt }]`

`POST games/saveSlot` `{ body: { gameId, slot: 1|2|3 } }` → `null`

`POST games/loadSlot` `{ body: { gameId, slot: "auto"|1|2|3 } }` → `{ turnNumber, state }`

## Turns

`POST turns/submit` `{ body: { gameId, input, expectedTurnNumber } }`

Synchronous, with no streaming, and it can take tens of seconds. Show a pending state. A blocked action is normal gameplay, so it returns HTTP 200:
```json
{ "status": "BLOCKED", "turnNumber": 4, "blockedReason": "You can't cast Lava Field — it costs 60 MP and you have 22 MP.",
  "narration": null, "isGameOver": null, "state": null, "options": null }
```
```json
{ "status": "RESOLVED", "turnNumber": 5, "blockedReason": null, "narration": "...", "isGameOver": false, "state": { },
  "options": ["*I swing at the wounded orc*", "*I fall back beside Seline* Together!", "Is that the best you can do?"] }
```
**Options:** `options` holds up to 3 suggested responses, written exactly as the player would type them, so choosing one means submitting it as `input`. A `RESOLVED` turn and `games/create` return them. `options` is empty if generating them failed or the game just ended, and null on `BLOCKED`, when the latest turn's options still apply. `turns/history` carries each turn's `options`, so the first entry's are the current ones after a reload.

**Highlights:** `highlights: [{ name, side }]` lists the names to mark in that turn's narration, longest first. `side` is `ally`, `enemy` or `neutral`. A `RESOLVED` turn, `games/create` and every `turns/history` entry have it; it's empty for older turns.

**Fight report:** `fightReport: [{ name, state, health }]` says how each enemy stood when the turn ended. `state` is `fighting`, `dead`, `fled`, `surrendered` or `joined`; `health` is `barely hurt`, `wounded`, `badly wounded` or `near death`, or a count for an army, such as `about 180 of 197 left`. A `RESOLVED` turn and every `turns/history` entry have it; it's empty when no fight is involved.

**Calculation text:** `turns/calculation` returns plain text in blocks separated by a blank line. A block's first line is its heading, and lines indented by 2 spaces are its details.

**Changes:** `changes: [{ stat, delta, reason }]` lists what the turn changed, in order, with `reason` written for the player, such as "Defeated Scarred High Orc". A `RESOLVED` turn, `games/create` and every `turns/history` entry have it; it's empty when nothing changed, and null on `BLOCKED`. A turn's entries for `hp`, `mp` or `stamina` always add up to the real change, and gains with no specific source read "Recovered". `delta` for `money_cp` is signed copper.

`stat` values: `xp`, `level`, `money_cp`, `hp`, `mp`, `stamina`, `fame`, `str`, `dex`, `vit`, `int`, `agi`, `luk`, and `reputation:{faction}`, whose name is cut to 30 characters. Treat the list as open.

Dice are entirely engine-side: the player only types free text. Refetch the other state panels after a `RESOLVED` turn.

**`input` format:** text in `*asterisks*` or `**double asterisks**` is an action; everything else is the avatar speaking aloud. Words alone can persuade someone or order allies, but can't attack, cast or do anything else. A missing closing asterisk counts as an action to the end of the input. An input with nothing but asterisks is a 400. An input with no asterisks that reads as a deed, such as `i attack the orc`, returns `BLOCKED` with a `blockedReason` suggesting the asterisks, and no turn is spent.
```
Stand back! *draw my katana and step forward* I won't ask again.
```

**Commands:** an `input` starting with `/` is a command to the game, never the avatar's words or actions. A command that runs spends a turn like any other.

| Command | What it does |
|---|---|
| `/skip` | Passes time until the nearest interesting event |
| `/skip {condition}` | Passes time until the condition is met, such as `/skip until arrived`. Something dangerous or important can stop it early, and the condition can't create results or rewards |
| `/continue` | No input from the player: the scene moves on without the avatar doing anything. This is what the Continue button sends. In a fight, the avatar holds back while enemies and allies act |

`/skip` during a fight and unknown commands return `BLOCKED`, with no turn spent. If a skip passes into a new day, it counts as a full sleep at camp: 70% recovery, and daily powers return. `turns/history` keeps the command as `playerInput`.

`GET turns/history?gameId=&beforeTurn=&limit=` → newest first: `[{ turnNumber, playerInput, narration, options, changes, highlights, fightReport }]`. Turn 0 is the prologue, with `playerInput` null. `playerInput` is exactly what was typed, asterisks included. `limit` defaults to 20, at most 100.

`GET turns/calculation?gameId=&turnNumber=` → `{ turnNumber, text }`, for the "Show calculation" button.

## Story helper

A chat about the current game, separate from the story. Asking spends no turn, changes nothing, and works after game over too. It only sees what the player has been shown, so it can't reveal the story plan or other hidden data.

`POST chat/ask` (takes a few seconds)
```json
{ "body": { "gameId": 1, "question": "Who is Oren again?",
            "history": [ { "role": "player", "text": "..." }, { "role": "helper", "text": "..." } ] } }
```
→ `{ answer }`

The conversation isn't stored on the backend. `history` is optional, oldest first, and only the last 10 messages are used. `question` can be up to 1,000 characters.

## State

All are `GET` with `?gameId=`. Story threads, what NPCs know and raw engine results are never exposed.

`state/status` → `{ name, sex, details, level, xp, xpToNext, hp, maxHp, mp, maxMp, stamina, maxStamina, moneyCp, attributes: { str, dex, vit, int, agi, luk }, unspentPoints, affinities: [{ element, value }], statuses: [{ statusId, name, turnsLeft, stacks }], gameDay, gameMinute, locationId, locationName, fame, weapon: { weaponId, name, mainStat, description, level, damageMultiplier, nextUnlockAtLevel, unlockedPowers: [string], levels: [{ level, unlocksAtCharacterLevel, damageMultiplier, summary, unlocked }] }, combat: { physicalAttack, attackStyle, ignoresArmor, spellPower, armorRating, physicalMitigationPercent, accuracyPercent, evasionPercent, critChancePercent, critDamagePercent, speed, blockChancePercent, dodgeChancePercent }, unclaimedCorpsesHere: [{ name, quantity, sellValueCp }] }`

`needs: { hunger, hoursUntilHungry, hoursHungry, tiredness, hoursAwake, effects: [string] }`, also in `state/status`, is the avatar's condition. `hunger` is `Fine`, `Hungry`, `Very hungry` or `Starving`, and `tiredness` is `Fine`, `Tired`, `Exhausted` or `Collapsing`. `effects` is ready to show, such as "Max Stamina −20%". `maxStamina` and `combat.accuracyPercent` already include the effects.

`bookings: [{ bookingId, label, locationId, locationName, startDay, endDay, nightsLeft, active }]`, also in `state/status`, lists things paid for by time, such as a room: those running, and those that ended in the last 3 days, with `active: false` and `nightsLeft: 0`. A booking runs until 08:00 on `endDay`.

`unclaimedCorpsesHere` lists corpses at the avatar's current place that nobody owns yet. They aren't in `state/inventory` until claimed through an action such as `*I claim the orc corpse*`, or until people in a scene agree they're the avatar's, and they're lost when the avatar leaves.

`combat` holds the avatar's current numbers from the same formulas combat uses. Percentages are 0 to 100. `physicalAttack` is before the enemy's armor, and `ignoresArmor` means armor won't reduce it. `spellPower` is what INT adds to a spell's base power. The weapon's level multiplier is already included in both. `blockChancePercent` and `dodgeChancePercent` are null without a weapon that gives them.

`weapon` is the avatar's soul-bound weapon. It isn't in `state/inventory`, has no durability, and can't be equipped or removed. It's null for games created before weapons existed, and `nextUnlockAtLevel` is null at weapon level 5.

`state/inventory` → `[{ itemId, name, type, rarity, quantity, slot, durability, maxDurability, description, weaponBase, weaponStyle, twoHanded, armorBase, statBonuses, hpRestore, mpRestore, fullRestore, sellValueCp, storedAtLocationId, storedAtLocationName }]`. Everything here is owned by the avatar. `storedAtLocationName` is null for carried items; otherwise the item is too big to carry and stays at that place, like a `corpse` left by a kill. `sellValueCp` is what one sells for. `statBonuses` is a map such as `{ "STR": 2 }`, or null. `maxDurability` is null for items without durability. `slot` is null if unequipped, otherwise `weapon`, `secondary`, `helmet`, `body`, `arms`, `legs`, `accessory_1` or `accessory_2`.

`state/powers` → `[{ powerId, name, type, elements, level, cost: { mp, stamina, money }, cooldownLeft, usesLeftToday, description, nextUnlockAtLevel, levels: [{ level, unlocksAtCharacterLevel, summary, unlocked }] }]`. `level`, `nextUnlockAtLevel` and `levels` are set only for the starting skill; `usesLeftToday` only for skills with a daily limit, which Time Stop no longer has.

`state/relationships` → `[{ npcId, name, friendshipTier, affectionTier, friendship, affection, romanceStatus, isCompanion, isTraveling, status }]`. Tiers are always shown (`affectionTier` is null if the NPC can't be romanced). The numbers `friendship` and `affection` are null until Appraisal Eye reaches level 5.

`state/titles?gameId=` → oldest first: `[{ titleId, name, firstHeardFrom, place, gameDay, turnNumber }]`. Names people call the avatar, in their own words. A title appears here as soon as a scene has someone use it within the avatar's hearing, so refetch after each `RESOLVED` turn. The list starts empty, and `firstHeardFrom` and `place` can be null.

`state/quests` → `[{ questId, title, giverName, locationName, rank, objective, reward, deadlineDay, status }]`

`state/map` → `{ currentLocationId, locations: [{ locationId, name, type, parentId, levelMin, levelMax, description, hasTeleport }] }`

`state/factions` → `[{ factionId, name, type, description, reputation, tier }]`

`state/aiUsage?gameId=` → `{ totalCostUsd, calls, inputTokens, outputTokens, averageCostPerTurnUsd, byRole: [{ role, calls, inputTokens, outputTokens, costUsd }], recentTurns: [{ turnNumber, calls, inputTokens, outputTokens, costUsd }] }`. Estimated from listed prices, including failed and blocked attempts, because those are billed. `byRole` is most expensive first, and `recentTurns` holds the last 20 turns, newest first. Each turn's totals also appear in the backend's console log.

`state/ledger?gameId=&stat=&beforeTurn=&limit=` → newest first: `[{ turnNumber, stat, delta, reason, gameDay }]`. `stat` and `beforeTurn` are optional filters, and `limit` defaults to 50, at most 200. `gameDay` is null for changes logged before days were recorded.

`POST state/spendPoints` `{ body: { gameId, points: { str, dex, vit, int, agi, luk } } }` → the same as `state/status`. Spends level-up points; free, and uses no turn.
