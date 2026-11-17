// Builds src/main/resources/games/xianxia/arts.json from the battle5 kits (skill ids, AP, cooldowns, levels) and the
// v0.5 art docs (skill effects, every level's reward).
const fs = require("fs");
const root = require("path").resolve(__dirname, "../../../..") + "/";
const K = root + "src/main/java/com/cerouno/mythrift/games/xianxia/battle5/";
const D = root + "docs/games/xianxia/branches/";
const arts = [
  { id: "thunder", kit: "ThunderKit", doc: "lightning", name: "Thunder Arts", side: "qi_refining", element: "LIGHTNING", attack: "SPELL", role: "Burst and Paralyze", mechanic: "Charge" },
  { id: "corpse", kit: "CorpseKit", doc: "corpse", name: "Corpse Arts", side: "qi_refining", element: null, attack: "SPELL", role: "Summoner", mechanic: "Corpses and puppets" },
  { id: "water", kit: "WaterKit", doc: "water", name: "Water Arts", side: "qi_refining", element: "WATER", attack: "SPELL", role: "Healer", mechanic: "The Spring" },
  { id: "fire", kit: "FireKit", doc: "fire", name: "Fire Arts", side: "qi_refining", element: "FIRE", attack: "SPELL", role: "Damage over time", mechanic: "Heat" },
  { id: "ice", kit: "IceKit", doc: "ice", name: "Ice Arts", side: "qi_refining", element: "ICE", attack: "SPELL", role: "Control", mechanic: "Chill and Frozen" },
  { id: "sword", kit: "SwordKit", doc: "sword", name: "Sword Arts", side: "qi_refining", element: null, attack: "SPELL", role: "Flying swords", mechanic: "Flying swords" },
  { id: "spear", kit: "SpearKit", doc: "spear", name: "Spear Arts", side: "body_refining", element: null, attack: "PHYSICAL", role: "Duelist", mechanic: "Momentum" },
  { id: "shadow", kit: "ShadowKit", doc: "shadow", name: "Shadow Arts", side: "body_refining", element: null, attack: "PHYSICAL", role: "Assassin", mechanic: "Hidden" },
  { id: "iron", kit: "IronKit", doc: "iron-body", name: "Iron Body Arts", side: "body_refining", element: null, attack: "PHYSICAL", role: "Tank", mechanic: "Tempering" },
  { id: "fist", kit: "FistKit", doc: "fist-arts", name: "Fist Arts", side: "body_refining", element: null, attack: "PHYSICAL", role: "Combo fighter", mechanic: "Combo" },
  { id: "saber", kit: "SaberKit", doc: "saber", name: "Saber Arts", side: "body_refining", element: null, attack: "PHYSICAL", role: "Heavy hitter", mechanic: "Heft" },
  { id: "blood", kit: "BloodKit", doc: "blood-refining", name: "Blood Arts", side: "body_refining", element: null, attack: "PHYSICAL", role: "Berserker", mechanic: "The Blood Price" },
];
const clean = s => s.replace(/\*\(sim[^)]*\)\*/g, "").replace(/\*\(no copied[^)]*\)\*/g, "").replace(/\*\*/g, "").replace(/\s+/g, " ").trim();
const out = [];
for (const a of arts) {
  const src = fs.readFileSync(K + a.kit + ".java", "utf8");
  const re = /new Skill\("([a-z_]+)", "([^"]+)", "([a-z]+)", (\d+), (\d+), (\d+), (true|false)\)/g;
  const skills = [];
  let m;
  while ((m = re.exec(src))) skills.push({ id: m[1], name: m[2], kind: m[3], ap: +m[4], cooldown: +m[5], level: +m[6], targetsEnemy: m[7] === "true" });
  if (skills.filter(s => s.kind !== "upgrade").length !== 8) throw new Error(a.id + ": " + skills.length + " skills");
  const doc = fs.readFileSync(D + a.doc + ".md", "utf8").replace(/\r\n/g, "\n");
  // Skill effects from "The battle skills" table: | **Lv** | **Name** | Kind | AP | Cooldown | Effect |
  for (const line of doc.split("\n")) {
    const r = line.match(/^\| \*\*(\d+)\*\* \| \*\*([^*]+)\*\* \|(.*)\|\s*$/);
    if (!r) continue;
    const s = skills.find(x => x.level === +r[1] && x.kind !== "upgrade");
    if (!s) continue;
    const cells = r[3].split("|").map(c => c.trim());
    // An art whose skills cost HP (Blood) has a Price column after AP: it leads the effect text
    const price = cells.length >= 5 && /^\d+(\.\d+)?%$/.test(cells[2]) ? "Costs " + cells[2] + " of your max HP. " : "";
    if (!s.effect) s.effect = price + clean(cells[cells.length - 1] || "");
  }
  // Every level: | Lv | N/U/R/P | Reward |
  const levels = [];
  for (const line of doc.split("\n")) {
    const r = line.match(/^\| \**(\d+)\** \| ([NURP]) \| (.*) \|\s*$/);
    if (!r) continue;
    const lv = +r[1];
    if (lv < 1 || lv > 60 || levels.some(x => x.level === lv)) continue;
    levels.push({ level: lv, type: r[2], text: clean(r[3]) });
  }
  levels.sort((x, y) => x.level - y.level);
  if (levels.length !== 60) console.error("WARN " + a.id + " has " + levels.length + " levels");
  for (const s of skills) if (!s.effect && s.kind !== "upgrade") console.error("WARN " + a.id + " skill " + s.id + " has no effect text");
  out.push({ id: a.id, name: a.name, root: a.side, element: a.element, attack: a.attack, role: a.role, mechanic: a.mechanic, doc: "branches/" + a.doc + ".md", skills, levels });
}
fs.writeFileSync(root + "src/main/resources/games/xianxia/arts.json", JSON.stringify({ arts: out }, null, 1) + "\n");
console.log("arts.json: " + out.map(a => a.id + "(" + a.levels.length + ")").join(" "));
