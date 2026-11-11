# 04 — Database

Proposed: **SQLite** for a single-player browser game run locally (or via a small backend). Can move to PostgreSQL later.

Only the engine writes to the database, after validation.

```sql
-- ===== Save & story progress =====
CREATE TABLE save_slots (
  save_id        INTEGER PRIMARY KEY,
  name           TEXT,
  avatar_id      INTEGER,            -- fixed once the game starts
  game_day       INTEGER DEFAULT 1,  -- in-game calendar
  game_minute    INTEGER DEFAULT 480, -- minutes since midnight (480 = 08:00)
  turn_number    INTEGER DEFAULT 0,
  is_game_over   INTEGER DEFAULT 0,
  created_at     TEXT,
  updated_at     TEXT
);

-- Hidden story plan: long-running plot threads created by the AI
CREATE TABLE story_threads (
  thread_id      INTEGER PRIMARY KEY,
  save_id        INTEGER REFERENCES save_slots(save_id),
  title          TEXT,
  plan           TEXT,               -- where the AI intends this thread to go
  status         TEXT CHECK (status IN ('seeded','active','climax','resolved','abandoned')),
  started_turn   INTEGER,
  updated_turn   INTEGER
);

-- Places the AI creates, registered on first appearance
CREATE TABLE locations (
  location_id    INTEGER PRIMARY KEY,
  save_id        INTEGER,
  name           TEXT,
  type           TEXT,               -- region, city, village, dungeon
  parent_id      INTEGER,            -- region a city belongs to
  level_min      INTEGER,
  level_max      INTEGER,
  description    TEXT,
  discovered     INTEGER DEFAULT 1,
  has_teleport   INTEGER DEFAULT 0
);

-- Monster types (fixed XP per type, weak points)
CREATE TABLE monsters (
  monster_id     TEXT PRIMARY KEY,
  name           TEXT,
  level          INTEGER,
  rank           TEXT,               -- normal, elite, boss
  xp             INTEGER,
  definition     TEXT                -- JSON: stats, elements, weaknesses, weak_points, loot
);

-- ===== Characters =====
CREATE TABLE characters (
  character_id   INTEGER PRIMARY KEY,
  save_id        INTEGER REFERENCES save_slots(save_id),
  is_player      INTEGER DEFAULT 0,
  name           TEXT NOT NULL,
  sex            TEXT CHECK (sex IN ('male','female')),
  age            INTEGER,            -- romance requires 18+
  blood_related_to_avatar INTEGER DEFAULT 0,
  appearance     TEXT,
  likes          TEXT,               -- JSON: liked gifts/actions
  dislikes       TEXT,               -- custom avatar details
  personality    TEXT,
  romance_attitude TEXT CHECK (romance_attitude IN ('jealous','supportive','indifferent')),
  location       TEXT,
  status         TEXT DEFAULT 'alive',
  is_companion   INTEGER DEFAULT 0,
  level          INTEGER DEFAULT 1,
  xp             INTEGER DEFAULT 0
);

CREATE TABLE attributes (
  character_id   INTEGER PRIMARY KEY REFERENCES characters(character_id),
  str INTEGER, dex INTEGER, vit INTEGER,
  int INTEGER, agi INTEGER, luk INTEGER,
  unspent_points INTEGER DEFAULT 0
);

-- Current values; maximums are computed from attributes and level
CREATE TABLE resources (
  character_id   INTEGER PRIMARY KEY REFERENCES characters(character_id),
  hp INTEGER, mp INTEGER, stamina INTEGER,
  money_cp INTEGER DEFAULT 0 CHECK (money_cp >= 0)   -- stored in copper
);

CREATE TABLE element_affinity (
  character_id   INTEGER REFERENCES characters(character_id),
  element        TEXT CHECK (element IN ('dark','light','fire','earth','thunder',
                                         'water','wind','time','space')),
  affinity       INTEGER CHECK (affinity BETWEEN 0 AND 100),
  PRIMARY KEY (character_id, element)
);

-- Status effect definitions (AI-generated from template) and active effects
CREATE TABLE status_effects (
  status_id      TEXT PRIMARY KEY,
  name           TEXT,
  definition     TEXT                -- JSON, see 12-generation-rules.md
);

CREATE TABLE active_statuses (
  character_id   INTEGER REFERENCES characters(character_id),
  status_id      TEXT REFERENCES status_effects(status_id),
  turns_left     INTEGER,
  stacks         INTEGER DEFAULT 1,
  PRIMARY KEY (character_id, status_id)
);

-- ===== Powers =====
CREATE TABLE powers (
  power_id       TEXT PRIMARY KEY,
  name           TEXT,
  type           TEXT,               -- spell, physical_skill, passive
  definition     TEXT                -- JSON, see 02-resources-and-actions.md
);

-- Every spell must have 1 or 2 rows here
CREATE TABLE power_elements (
  power_id       TEXT REFERENCES powers(power_id),
  element        TEXT,
  PRIMARY KEY (power_id, element)
);

CREATE TABLE character_powers (
  character_id   INTEGER REFERENCES characters(character_id),
  power_id       TEXT REFERENCES powers(power_id),
  learned_from   TEXT,               -- story_event, training, item, level
  learned_turn   INTEGER,
  cooldown_left  INTEGER DEFAULT 0,
  PRIMARY KEY (character_id, power_id)
);

-- ===== Items =====
CREATE TABLE items (
  item_id        TEXT PRIMARY KEY,
  name           TEXT,
  type           TEXT,               -- weapon, armor, potion, artifact, spellbook, key
  price_cp       INTEGER,
  definition     TEXT                -- JSON: stats, effects, rarity
);

CREATE TABLE inventory (
  character_id   INTEGER REFERENCES characters(character_id),
  item_id        TEXT REFERENCES items(item_id),
  quantity       INTEGER CHECK (quantity >= 0),
  slot           TEXT CHECK (slot IN ('weapon','secondary','helmet','body','arms','legs',
                                      'accessory_1','accessory_2')),   -- NULL if not equipped
  durability     INTEGER,
  PRIMARY KEY (character_id, item_id)
);

-- ===== Relationships =====
-- Avatar <-> NPC
CREATE TABLE relationships (
  save_id        INTEGER REFERENCES save_slots(save_id),
  npc_id         INTEGER REFERENCES characters(character_id),
  friendship     INTEGER DEFAULT 0 CHECK (friendship BETWEEN -100 AND 100),
  affection      INTEGER CHECK (affection BETWEEN -100 AND 100), -- NULL if not eligible
  romance_status TEXT DEFAULT 'none'
                 CHECK (romance_status IN ('none','confessed','dating','engaged','married','broken_up')),
  PRIMARY KEY (save_id, npc_id)
);

-- NPC <-> NPC
CREATE TABLE npc_relationships (
  save_id        INTEGER,
  npc_a          INTEGER,
  npc_b          INTEGER,
  friendship     INTEGER DEFAULT 0 CHECK (friendship BETWEEN -100 AND 100),
  affection      INTEGER CHECK (affection BETWEEN -100 AND 100),
  label          TEXT,               -- 'siblings', 'rivals', 'married', ...
  PRIMARY KEY (save_id, npc_a, npc_b)
);

-- What each NPC knows (for jealousy, secrets, rumors)
CREATE TABLE npc_knowledge (
  save_id        INTEGER,
  npc_id         INTEGER,
  fact_id        INTEGER REFERENCES story_facts(fact_id),
  learned_turn   INTEGER,
  PRIMARY KEY (save_id, npc_id, fact_id)
);

-- ===== Factions, reputation, quests =====
CREATE TABLE factions (
  faction_id     INTEGER PRIMARY KEY,
  save_id        INTEGER,
  name           TEXT,
  type           TEXT,               -- kingdom, guild, cult, noble house, ...
  description    TEXT
);

CREATE TABLE reputation (
  save_id        INTEGER,
  faction_id     INTEGER REFERENCES factions(faction_id),
  value          INTEGER DEFAULT 0 CHECK (value BETWEEN -100 AND 100),
  PRIMARY KEY (save_id, faction_id)
);

CREATE TABLE quests (
  quest_id       INTEGER PRIMARY KEY,
  save_id        INTEGER,
  title          TEXT,
  giver_id       INTEGER,
  location_id    INTEGER,
  rank           TEXT CHECK (rank IN ('F','E','D','C','B','A','S')),
  objective      TEXT,
  reward         TEXT,               -- JSON, capped by rank
  deadline_day   INTEGER,
  status         TEXT CHECK (status IN ('available','active','completed','failed','expired'))
);

-- ===== Logs =====
CREATE TABLE relationship_log (
  log_id         INTEGER PRIMARY KEY,
  save_id        INTEGER,
  turn_number    INTEGER,
  subject_id     INTEGER,            -- avatar or NPC
  target_id      INTEGER,
  meter          TEXT CHECK (meter IN ('friendship','affection')),
  delta          INTEGER,
  reason         TEXT
);

CREATE TABLE stat_log (
  log_id         INTEGER PRIMARY KEY,
  save_id        INTEGER,
  turn_number    INTEGER,
  character_id   INTEGER,
  field          TEXT,               -- 'money_cp', 'mp', 'str', 'xp', ...
  delta          INTEGER,
  reason         TEXT
);

-- ===== Story memory =====
CREATE TABLE story_facts (
  fact_id        INTEGER PRIMARY KEY,
  save_id        INTEGER,
  turn_number    INTEGER,
  fact           TEXT,
  tags           TEXT,
  active         INTEGER DEFAULT 1
);

CREATE TABLE lore_entries (            -- world rules and setting canon
  lore_id        TEXT PRIMARY KEY,
  title          TEXT,
  content        TEXT,
  keywords       TEXT
);

CREATE TABLE turns (
  save_id        INTEGER,
  turn_number    INTEGER,
  player_input   TEXT,
  engine_result  TEXT,               -- JSON: actions, rolls, costs
  calculation    TEXT,               -- text for the "Show calculation" button
  narration      TEXT,
  PRIMARY KEY (save_id, turn_number)
);

CREATE TABLE summaries (
  save_id        INTEGER,
  up_to_turn     INTEGER,
  summary        TEXT,
  PRIMARY KEY (save_id, up_to_turn)
);

CREATE TABLE flags (
  save_id        INTEGER,
  flag_key       TEXT,
  flag_value     TEXT,
  PRIMARY KEY (save_id, flag_key)
);
```

## Notes
- `affection` is `NULL` unless the NPC is romance-eligible: opposite sex, not blood-related, adult.
- Max HP, MP and Stamina are computed, not stored, so they can't drift out of sync.
- Money is stored in copper; the UI converts to gp/sp/cp.
- Game over sets `is_game_over`; the player reloads a save (autosave every turn + 3 manual slots).
