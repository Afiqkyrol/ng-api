package com.cerouno.mythrift.games.ng.engine;

import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.IntentAction;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.MonsterAdditions;
import com.cerouno.mythrift.games.ng.dto.custom.AiDtos.MonsterSpec;
import com.cerouno.mythrift.games.ng.engine.GameDefs.MonsterDef;
import com.cerouno.mythrift.games.ng.engine.GameDefs.WeakPointDef;
import com.cerouno.mythrift.games.ng.engine.RulesHelper.Attrs;
import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import com.cerouno.mythrift.games.ng.entity.DtEncounterEnemy;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import com.cerouno.mythrift.games.ng.entity.DtMonster;
import com.cerouno.mythrift.core.exception.BusinessException;
import com.cerouno.mythrift.games.ng.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Makes the game's record match the story when the player acts on someone the record doesn't treat that way. Stories introduce people and
 * creatures freely, and anything without stats can't be hurt, killed, paid for or recruited, whatever kind of creature it is.
 */
@Component
public class EncounterDirector {

    private static final Logger log = LoggerFactory.getLogger(EncounterDirector.class);

    private static final int FRIENDSHIP_LOST_BY_TARGET = -40;
    private static final int FRIENDSHIP_LOST_BY_WITNESS = -15;

    private final GameStore store;
    private final WorldRegistrar registrar;
    private final ActionResolver resolver;
    private final AiService ai;

    public EncounterDirector(GameStore store, WorldRegistrar registrar, ActionResolver resolver, AiService ai) {
        this.store = store;
        this.registrar = registrar;
        this.resolver = resolver;
        this.ai = ai;
    }

    /** Readies whoever this turn's attacks are aimed at. Returns anything the scene needs to show because of it. */
    public List<String> prepareTargets(DtGame game, DtCharacter avatar, String context, List<IntentAction> actions) {
        List<String> notes = new ArrayList<>();
        for (IntentAction action : actions) {
            if (!"attack".equalsIgnoreCase(action.type()) || action.targetName() == null || action.targetName().isBlank()) continue;
            prepare(game, avatar, context, action.targetName().trim(), !action.wholeFight(), notes);
            // One new enemy a turn is enough: a plan's later steps wait to see how the first goes.
            if (!notes.isEmpty()) break;
        }
        return notes;
    }

    private void prepare(DtGame game, DtCharacter avatar, String context, String target, boolean mayAddEnemy, List<String> notes) {
        Long id = game.getId();
        List<DtEncounterEnemy> active = store.enemies.findByGameIdAndActiveTrue(id);
        if (active.stream().anyMatch(e -> ActionResolver.namesEnemy(e.getLabel(), target))) return;
        if (store.enemies.findByGameIdAndMoraleState(id, ActionResolver.SURRENDERED).stream().anyMatch(e -> ActionResolver.namesEnemy(e.getLabel(), target))) return;
        // Someone already known fights back as themselves, and hurting them means something to the people watching.
        Optional<DtCharacter> person = store.findNpc(id, target);
        if (person.isPresent()) {
            if (!"dead".equals(person.get().getStatus())) turnHostile(game, avatar, person.get(), notes);
            return;
        }
        // Going back to enemies they ran from starts that fight again.
        List<DtEncounterEnemy> leftBehind = store.enemies.findByGameIdAndMoraleState(id, ActionResolver.LEFT_BEHIND);
        if (leftBehind.stream().anyMatch(e -> ActionResolver.namesEnemy(e.getLabel(), target))) {
            leftBehind.forEach(e -> {
                e.setActive(true);
                e.setMoraleState(ActionResolver.FIGHTING);
            });
            // Whoever was fighting them when the avatar ran may well still be at it.
            for (String allyId : store.flag(id, ActionResolver.ALLIES_LEFT_BEHIND).orElse("").split(",")) {
                if (allyId.isBlank()) continue;
                store.characters.findById(Long.valueOf(allyId)).filter(c -> "alive".equals(c.getStatus())).ifPresent(c -> {
                    c.setSceneAlly(true);
                    c.setInScene(true);
                });
            }
            store.clearFlag(game, ActionResolver.ALLIES_LEFT_BEHIND);
            store.clearFlag(game, ActionResolver.LEFT_BEHIND_AT_TURN);
            notes.add("The avatar comes back to fight the enemies they ran from: " + String.join(", ", leftBehind.stream().map(DtEncounterEnemy::getLabel).toList()) + ".");
            return;
        }
        if (!mayAddEnemy) return;
        DtMonster monster = store.monsters.findFirstByGameIdAndNameIgnoreCase(id, target).orElse(null);
        if (monster == null) monster = describe(game, avatar, context, target, false);
        if (monster != null) registrar.spawnEnemies(game, monster, 1);
    }

    /** Null if the AI failed, or says this isn't someone who can fight or is someone already listed. Then the attack stays as it would have been. */
    private DtMonster describe(DtGame game, DtCharacter avatar, String context, String name, boolean joining) {
        try {
            MonsterAdditions described = ai.describeCreature(context, name, joining);
            List<MonsterSpec> specs = described == null || described.newMonsters() == null ? List.of() : described.newMonsters();
            return specs.isEmpty() ? null : registrar.registerMonster(game, avatar, specs.getFirst());
        } catch (BusinessException e) {
            log.warn("Couldn't describe {} in game {}: {}", name, game.getId(), e.getMessage());
            return null;
        }
    }

    /**
     * Anyone can be attacked, including friends. They stop being on the avatar's side at once. A registered person keeps their own stats
     * and HP, and leaves a body rather than a corpse to sell.
     */
    private void turnHostile(DtGame game, DtCharacter avatar, DtCharacter person, List<String> notes) {
        Long id = game.getId();
        String code = ActionResolver.PERSON_MONSTER_PREFIX + person.getId();
        DtMonster monster = store.monsters.findFirstByGameIdAndCode(id, code).orElseGet(() -> {
            Attrs a = new Attrs(person.getStrStat(), person.getDexStat(), person.getVitStat(), person.getIntStat(), person.getAgiStat(), person.getLukStat());
            MonsterDef def = new MonsterDef(a.str(), a.dex(), a.vit(), a.intel(), a.agi(), a.luk(), Map.of(), List.of(), List.of(),
                    List.of(new WeakPointDef("throat", "a sharp weapon or a focused spell"), new WeakPointDef("heart", "a piercing weapon or a focused spell")),
                    "their weapon", RulesHelper.commonWeapon(person.getLevel()), MonsterKinds.armorCap(person.getLevel()), "fights for their life", true, List.of(), EnemyTemplates.PEOPLE);
            return registrar.saveMonster(game, code, person.getName(), person.getLevel(), "normal", def);
        });
        int hp = Math.max(1, person.getHp());
        registrar.spawnEnemies(game, monster, 1, person);
        store.enemies.findByGameIdAndActiveTrue(id).stream().filter(e -> person.equals(e.getNpc())).forEach(e -> e.setHp(Math.min(hp, e.getMaxHp())));

        boolean wasOnSide = Boolean.TRUE.equals(person.getSceneAlly()) || Boolean.TRUE.equals(person.getIsCompanion()) || Boolean.TRUE.equals(person.getIsTraveling());
        person.setSceneAlly(false);
        person.setIsCompanion(false);
        person.setIsTraveling(false);
        person.setInScene(true);
        changeFriendship(game, avatar, person, FRIENDSHIP_LOST_BY_TARGET, "The avatar attacked them");
        for (DtCharacter witness : store.characters.findByGameIdAndIsPlayerFalse(id)) {
            if (witness.equals(person) || !"alive".equals(witness.getStatus()) || !Boolean.TRUE.equals(witness.getInScene())) continue;
            changeFriendship(game, avatar, witness, FRIENDSHIP_LOST_BY_WITNESS, "Saw the avatar attack " + person.getName());
        }
        notes.add(person.getName() + (wasOnSide ? " was on the avatar's side until this moment, and" : "") + " now has to fight the avatar for their life. "
                + "Everyone watching is shocked and reacts as themselves: some shout, some back away, and someone may step in. Nobody calmly carries on.");
    }

    private void changeFriendship(DtGame game, DtCharacter avatar, DtCharacter person, int delta, String reason) {
        store.relationships.findByGameIdAndNpcId(game.getId(), person.getId()).ifPresent(rel -> {
            int before = rel.getFriendship();
            rel.setFriendship(RulesHelper.clamp(before + delta, -100, 100));
            store.logRelationship(game, game.getTurnNumber() + 1, avatar, person, "friendship", rel.getFriendship() - before, reason);
        });
    }

    /**
     * Someone the scene says has joined the avatar but the game has no record of. They become a real comrade with stats of their own,
     * whatever kind of creature they are, so they fight, can be hurt and appear among the avatar's people.
     */
    public void recruitUnknown(DtGame game, DtCharacter avatar, String context, List<String> joined) {
        for (String name : joined == null ? List.<String>of() : joined) {
            if (name == null || name.isBlank() || store.findNpc(game.getId(), name).isPresent()) continue;
            DtMonster monster = store.monsters.findFirstByGameIdAndNameIgnoreCase(game.getId(), name.trim()).orElse(null);
            if (monster == null) monster = describe(game, avatar, context, name.trim(), true);
            if (monster != null) resolver.createComrade(game, avatar, monster, monster.getName());
        }
    }
}
