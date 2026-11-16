package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import com.cerouno.mythrift.games.xianxia.grid.legacy.model.AttackType;
import com.cerouno.mythrift.games.xianxia.common.Element;

/**
 * A reaction written as data (reactions.json): when statuses and hits meet, something more happens. Any art that puts
 * on the status, or hits with the element, sets it off, so arts combine without being named pairs.
 *
 * @param on         HIT: a hit lands on a target carrying {@code has}; APPLY: {@code applied} lands on a target
 *                   carrying {@code has}; STACKS: {@code has} reaches {@code stacks} stacks
 * @param has        the status the target carries: an engine status (WET, BURN, BLEED…) or a data status (chill…)
 * @param element    HIT: only hits of this element (null: any)
 * @param attack     HIT: only hits of this attack type (null: any)
 * @param applied    APPLY: the status that lands
 * @param consume    the {@code has} status is used up
 * @param hitDamage  HIT: extra damage, as a share of the hit's damage
 * @param maxHpDamage extra damage as a share of the target's max HP
 * @param apply      a status to put on the target afterwards (engine or data), with its stacks and rounds
 * @param spread     also put {@code apply} on every other enemy of the one who set it off
 * @param text       the fight log's line ("Shatter!")
 */
public record ReactionDef(String id, String name, Trigger on, String has, Element element, AttackType attack, String applied,
                          int stacks, boolean consume, double hitDamage, double maxHpDamage, String apply, int applyStacks,
                          int applyRounds, boolean spread, String text, String about, String special) {

    public enum Trigger { HIT, APPLY, STACKS }
}
