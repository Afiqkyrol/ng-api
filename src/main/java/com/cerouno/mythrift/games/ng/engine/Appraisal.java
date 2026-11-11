package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.CombatStatsDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.CreatureSheetDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.SheetFactDto;
import com.cerouno.mythrift.games.ng.dto.custom.GameDtos.SheetSectionDto;
import com.cerouno.mythrift.games.ng.engine.GameDefs.MonsterDef;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.games.ng.entity.DtEncounterEnemy;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import com.cerouno.mythrift.games.ng.entity.DtPower;
import com.cerouno.mythrift.core.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Appraisal Eye: the sheet behind a clicked name. Opening it is free and shows only the name. Each section costs MP to reveal and then
 * stays revealed for good. Each person and each enemy has their own sheet, so reading one tells nothing about another. Facts leave the server only once revealed.
 */
@Component
public class Appraisal {

    public static final int MP_PER_SECTION = 5;
    public static final String PERSON = "person";
    public static final String ENEMY = "enemy";

    private static final int BEYOND_LEVELS = 20;
    private static final String DETAILS = "details";
    private static final String AFFINITY = "affinity";

    private record Section(String key, String label, String tab, int eyeLevel) {
    }

    private static final List<Section> SECTIONS = List.of(
            new Section("hp_level", "HP and level", "status", 1),
            new Section("attributes", "Attributes", "status", 2),
            new Section("combat", "Combat", "status", 3),
            new Section(AFFINITY, "Affinity", "status", 3),
            new Section(DETAILS, "Character details", "status", 5),
            new Section("equipment", "Equipment", "weapon", 2),
            new Section("skills", "Skills", "skills", 4));

    /** Exactly one of these is set. */
    private record Target(DtCharacter person, DtEncounterEnemy enemy) {

        String name() {
            return person != null ? person.getName() : enemy.getLabel();
        }

        int level(GameStore store) {
            return person != null ? person.getLevel() : store.levelOf(enemy);
        }

        String kind() {
            return person != null ? PERSON : ENEMY;
        }

        Long id() {
            return person != null ? person.getId() : enemy.getId();
        }

        String flagKey(String section) {
            return "appraised:" + kind() + ":" + id() + ":" + section;
        }

        MonsterDef monster(GameStore store) {
            return store.monsterDef(enemy);
        }
    }

    private final GameStore store;
    private final ActionResolver resolver;

    public Appraisal(GameStore store, ActionResolver resolver) {
        this.store = store;
        this.resolver = resolver;
    }

    public CreatureSheetDto sheet(DtGame game, String kind, Long targetId, String name) {
        return build(game, find(game, kind, targetId, name));
    }

    public CreatureSheetDto reveal(DtGame game, String kind, Long targetId, String name, String sectionKey) {
        Target target = find(game, kind, targetId, name);
        Section section = SECTIONS.stream().filter(s -> s.key().equals(sectionKey)).findFirst()
                .filter(s -> target.person() != null || !DETAILS.equals(s.key()))
                .orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "There's no such section to reveal."));
        DtCharacter avatar = game.getAvatar();
        if (store.flag(game.getId(), target.flagKey(section.key())).isPresent()) return build(game, target);

        switch (stateOf(game, target, section)) {
            case "beyond" -> throw new BusinessException(HttpStatus.BAD_REQUEST, target.name() + " is far beyond you. Your Appraisal Eye can't read them yet.");
            case "locked" -> throw new BusinessException(HttpStatus.BAD_REQUEST, section.label() + " needs Appraisal Eye level " + section.eyeLevel() + ". Yours is level " + store.appraisalLevel(avatar) + ".");
            case "empty" -> throw new BusinessException(HttpStatus.BAD_REQUEST, "There's nothing to find there.");
            default -> {
            }
        }
        if (avatar.getMp() < MP_PER_SECTION) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "You need " + MP_PER_SECTION + " MP for that, and you have " + avatar.getMp() + ".");
        }
        avatar.setMp(avatar.getMp() - MP_PER_SECTION);
        store.logStat(game, game.getTurnNumber(), avatar, "mp", -MP_PER_SECTION, "Appraised " + target.name() + ": " + section.label());
        store.setFlag(game, target.flagKey(section.key()), "1");
        // The fight rules read this to land perfect blows on a known weak point.
        if (AFFINITY.equals(section.key()) && target.enemy() != null) store.setFlag(game, "weak_points_known:" + target.enemy().getMonster().getCode(), "1");
        return build(game, target);
    }

    private Target find(DtGame game, String kind, Long targetId, String name) {
        Long gameId = game.getId();
        if (targetId != null && PERSON.equals(kind)) {
            Optional<DtCharacter> person = store.characters.findById(targetId).filter(c -> c.getGame().getId().equals(gameId) && !c.getIsPlayer());
            if (person.isPresent()) return new Target(person.get(), null);
        } else if (targetId != null && ENEMY.equals(kind)) {
            Optional<DtEncounterEnemy> enemy = store.enemies.findById(targetId).filter(e -> e.getGame().getId().equals(gameId));
            if (enemy.isPresent()) return ofEnemy(enemy.get());
        } else if (name != null && !name.isBlank()) {
            Optional<DtCharacter> person = store.findNpc(gameId, name);
            if (person.isPresent()) return new Target(person.get(), null);
            // Newest first, so a name used twice means the most recent one.
            List<DtEncounterEnemy> enemies = new ArrayList<>(store.enemies.findByGameId(gameId));
            Collections.reverse(enemies);
            for (DtEncounterEnemy enemy : enemies) {
                if (answersTo(enemy, name.trim())) return ofEnemy(enemy);
            }
        }
        throw new BusinessException(HttpStatus.NOT_FOUND, "You can't make out who that is.");
    }

    private static Target ofEnemy(DtEncounterEnemy enemy) {
        return enemy.getNpc() != null ? new Target(enemy.getNpc(), null) : new Target(null, enemy);
    }

    private static boolean answersTo(DtEncounterEnemy enemy, String name) {
        String[] words = enemy.getLabel().split(" ");
        return enemy.getLabel().equalsIgnoreCase(name) || (words[0] + " " + words[words.length - 1]).equalsIgnoreCase(name);
    }

    private CreatureSheetDto build(DtGame game, Target target) {
        DtCharacter avatar = game.getAvatar();
        List<SheetSectionDto> sections = SECTIONS.stream()
                // A nameless monster has no story of its own to read.
                .filter(section -> target.person() != null || !DETAILS.equals(section.key()))
                .map(section -> {
                    String state = stateOf(game, target, section);
                    return new SheetSectionDto(section.key(), section.label(), section.tab(), state, section.eyeLevel(),
                            "revealed".equals(state) ? facts(game, target, section.key()) : List.of());
                }).toList();
        return new CreatureSheetDto(target.kind(), target.id(), target.name(), store.appraisalLevel(avatar), MP_PER_SECTION, avatar.getMp(), sections);
    }

    private String stateOf(DtGame game, Target target, Section section) {
        DtCharacter avatar = game.getAvatar();
        if (store.flag(game.getId(), target.flagKey(section.key())).isPresent()) return "revealed";
        if (target.level(store) >= avatar.getLevel() + BEYOND_LEVELS) return "beyond";
        if (store.appraisalLevel(avatar) < section.eyeLevel()) return "locked";
        return facts(game, target, section.key()).isEmpty() ? "empty" : "hidden";
    }

    private List<SheetFactDto> facts(DtGame game, Target target, String section) {
        List<SheetFactDto> out = new ArrayList<>();
        DtCharacter person = target.person();
        switch (section) {
            case "hp_level" -> hpAndLevel(target, out);
            case "attributes" -> attributes(person != null ? store.effectiveAttrs(person) : target.monster(store).attrs(), out);
            case "combat" -> combat(person != null ? resolver.personCombatStats(person) : resolver.monsterCombatStats(target.monster(store), target.enemy().getInjuries(), store.levelOf(target.enemy())), out);
            case AFFINITY -> {
                if (person != null) personAffinity(person, out);
                else monsterAffinity(target.monster(store), out);
            }
            case DETAILS -> details(game, person, out);
            case "equipment" -> {
                if (person != null) personEquipment(person, out);
                else monsterEquipment(target.monster(store), target.enemy().getInjuries(), out);
            }
            case "skills" -> {
                skills(person != null ? store.skillsOf(person) : store.skillsOf(target.enemy()), out);
            }
            default -> {
            }
        }
        return out;
    }

    private void hpAndLevel(Target target, List<SheetFactDto> out) {
        add(out, "Level", String.valueOf(target.level(store)));
        add(out, "Rank", Ranks.of(target.level(store)));
        if (target.person() != null) {
            DtCharacter person = target.person();
            add(out, "HP", person.getHp() + " / " + store.maxHp(person));
            add(out, "Lost for good", Limbs.describe(person.getInjuries()));
            add(out, "Affected by", String.join(", ", store.activeStatuses.findByCharacterId(person.getId()).stream().map(s -> s.getStatusEffect().getName()).toList()));
            return;
        }
        DtEncounterEnemy enemy = target.enemy();
        add(out, "Role", enemy.getMonster().getRankCode());
        add(out, "HP", enemy.getHp() + " / " + enemy.getMaxHp());
        if (ActionResolver.isCrowd(enemy)) add(out, "Numbers", "About " + enemy.getHeadcount() + " of " + enemy.getStartHeadcount() + " left");
        add(out, "Lost for good", Limbs.describe(enemy.getInjuries()));
        add(out, "Affected by", SkillTemplates.describe(enemy.getStatuses()));
    }

    private static void attributes(Attrs attrs, List<SheetFactDto> out) {
        add(out, "STR", String.valueOf(attrs.str()));
        add(out, "DEX", String.valueOf(attrs.dex()));
        add(out, "VIT", String.valueOf(attrs.vit()));
        add(out, "INT", String.valueOf(attrs.intel()));
        add(out, "AGI", String.valueOf(attrs.agi()));
        add(out, "LUK", String.valueOf(attrs.luk()));
    }

    private static void combat(CombatStatsDto c, List<SheetFactDto> out) {
        add(out, "Attack", number(c.physicalAttack()));
        add(out, "Spell power", number(c.spellPower()));
        add(out, "Armor", number(c.armorRating()));
        add(out, "Blocks", number(c.physicalMitigationPercent()) + "% of physical damage");
        add(out, "Ward", number(c.wardRating()));
        add(out, "Wards off", number(c.spellMitigationPercent()) + "% of spell damage");
        add(out, "Accuracy", number(c.accuracyPercent()) + "%");
        add(out, "Evasion", number(c.evasionPercent()) + "%");
        add(out, "Crit chance", number(c.critChancePercent()) + "%");
        add(out, "Crit damage", number(c.critDamagePercent()) + "%");
        add(out, "Speed", String.valueOf(c.speed()));
    }

    private void personAffinity(DtCharacter person, List<SheetFactDto> out) {
        store.affinities.findByCharacterId(person.getId()).stream().filter(a -> a.getAffinity() > 0)
                .forEach(a -> add(out, capitalize(a.getElement()), String.valueOf(a.getAffinity())));
    }

    private static void monsterAffinity(MonsterDef monster, List<SheetFactDto> out) {
        if (monster.elements() != null) {
            for (Map.Entry<String, Integer> element : monster.elements().entrySet()) add(out, capitalize(element.getKey()), String.valueOf(element.getValue()));
        }
        add(out, "Weak to", monster.weaknesses() == null ? null : String.join(", ", monster.weaknesses()));
        add(out, "Resists", monster.resistances() == null ? null : String.join(", ", monster.resistances()));
        add(out, "Weak points", monster.weakPoints() == null ? null : String.join(", ", monster.weakPoints().stream().map(GameDefs.WeakPointDef::part).toList()));
    }

    /** What they're like, but never what they hide: their secret, wound, wants and fears stay out. */
    private void details(DtGame game, DtCharacter person, List<SheetFactDto> out) {
        add(out, "Sex", person.getSex() == null ? null : capitalize(person.getSex()));
        add(out, "Age", person.getAge() == null ? null : String.valueOf(person.getAge()));
        add(out, "Occupation", person.getOccupation());
        add(out, "Appearance", person.getAppearance());
        add(out, "Personality", person.getPersonality());
        add(out, "Likes", person.getLikes());
        add(out, "Dislikes", person.getDislikes());
        store.relationships.findByGameIdAndNpcId(game.getId(), person.getId()).ifPresent(rel -> {
            add(out, "Friendship", String.valueOf(rel.getFriendship()));
            if (rel.getAffection() != null) add(out, "Affection", String.valueOf(rel.getAffection()));
        });
    }

    private void personEquipment(DtCharacter person, List<SheetFactDto> out) {
        store.inventory.findByCharacterId(person.getId()).stream().filter(e -> e.getSlot() != null)
                .forEach(e -> add(out, capitalize(e.getSlot()), e.getItem().getName()));
        add(out, "Carries", person.getGear());
    }

    private static void monsterEquipment(MonsterDef monster, String injuries, List<SheetFactDto> out) {
        boolean dropped = Limbs.lostWeaponArm(injuries);
        add(out, "Weapon", monster.weaponName() == null || monster.weaponName().isBlank() ? null : monster.weaponName() + (dropped ? " (dropped)" : ""));
        if (monster.weaponBase() > 0) add(out, "Weapon power", String.valueOf(monster.weaponBase()));
        if (monster.armorBase() > 0) add(out, "Armor", String.valueOf(monster.armorBase()));
    }

    private static void skills(List<DtPower> powers, List<SheetFactDto> out) {
        powers.forEach(power -> add(out, power.getName(), GameDefs.read(power.getDefinition(), GameDefs.PowerDef.class).description()));
    }

    private static void add(List<SheetFactDto> out, String label, String value) {
        if (value != null && !value.isBlank()) out.add(new SheetFactDto(label, value));
    }

    private static String number(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
