package com.cerouno.mythrift.games.xianxia.grid.legacy.content;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Applies skill upgrades by editing the skill's JSON form, so upgrades are data like the skills themselves. */
final class SkillPatcher {

    private static final Pattern SEGMENT = Pattern.compile("([A-Za-z]+)(?:\\[(\\d+)])?");

    private final JsonMapper mapper;

    SkillPatcher(JsonMapper mapper) {
        this.mapper = mapper;
    }

    SkillDef apply(SkillDef skill, List<Reward.Upgrade> upgrades) {
        if (upgrades.isEmpty()) return skill;
        ObjectNode tree = mapper.valueToTree(skill);
        for (Reward.Upgrade upgrade : upgrades) {
            for (Map.Entry<String, JsonNode> e : upgrade.set().entrySet()) set(tree, e.getKey(), e.getValue(), skill.id());
            ArrayNode effects = (ArrayNode) tree.get("effects");
            for (Effect effect : upgrade.add()) effects.add((JsonNode) mapper.valueToTree(effect));
        }
        return mapper.treeToValue(tree, SkillDef.class);
    }

    private static void set(ObjectNode root, String path, JsonNode value, String skill) {
        String[] parts = path.split("\\.");
        JsonNode node = root;
        for (int i = 0; i < parts.length; i++) {
            Matcher m = SEGMENT.matcher(parts[i]);
            if (!m.matches()) throw new IllegalArgumentException(skill + ": bad upgrade path " + path);
            String field = m.group(1);
            boolean last = i == parts.length - 1;
            if (m.group(2) == null) {
                if (!(node instanceof ObjectNode obj)) throw new IllegalArgumentException(skill + ": bad upgrade path " + path);
                if (last) {
                    if (value == null || value.isNull()) obj.remove(field);
                    else obj.set(field, value);
                    return;
                }
                JsonNode next = obj.get(field);
                if (next == null || next.isNull()) {
                    next = obj.putObject(field);
                }
                node = next;
            } else {
                JsonNode array = node.get(field);
                int index = Integer.parseInt(m.group(2));
                if (array == null || !array.isArray() || index >= array.size()) {
                    throw new IllegalArgumentException(skill + ": no " + field + "[" + index + "] for upgrade path " + path);
                }
                if (last) throw new IllegalArgumentException(skill + ": upgrade path " + path + " ends on an array element");
                node = array.get(index);
            }
        }
    }
}
