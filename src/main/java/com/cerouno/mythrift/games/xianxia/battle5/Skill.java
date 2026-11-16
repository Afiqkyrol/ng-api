package com.cerouno.mythrift.games.xianxia.battle5;

/**
 * A battle skill. {@code kind}: damage, defense, movement or utility (every art has 4 / 2 / 2 of them; the baseline
 * fighters don't). {@code level}: the art level it's learned at. {@code targetsEnemy}: aimed at an enemy, or used on
 * yourself (or what {@link Kit#targets} offers).
 */
public record Skill(String id, String name, String kind, int ap, int cooldown, int level, boolean targetsEnemy) {
}
