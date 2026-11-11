package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.engine.GameDefs;
import com.cerouno.mythrift.games.ng.engine.GameStore;
import com.cerouno.mythrift.games.ng.entity.DtGame;
import com.cerouno.mythrift.games.ng.entity.DtGameSlot;
import com.cerouno.mythrift.games.ng.service.SnapshotService;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves copy every row of a game as JSON and keep the original ids, so references stay valid on restore and new tables
 * only need adding to {@link #GAME_TABLES}.
 */
@Service
public class SnapshotServiceImpl implements SnapshotService {

    private static final List<String> GAME_TABLES = List.of(
            "dt_story_thread", "dt_location", "dt_monster", "dt_character", "dt_element_affinity", "dt_status_effect",
            "dt_active_status", "dt_power", "dt_character_power", "dt_item", "dt_inventory", "dt_relationship",
            "dt_npc_relationship", "dt_story_fact", "dt_npc_knowledge", "dt_faction", "dt_quest", "dt_relationship_log",
            "dt_stat_log", "dt_turn", "dt_summary", "dt_flag", "dt_encounter_enemy", "dt_booking", "dt_title");

    private static final String GAME_COLUMNS = "avatar_id, game_day, game_minute, turn_number, is_game_over, fame";

    private final JdbcTemplate jdbc;
    private final EntityManager entityManager;
    private final GameStore store;

    public SnapshotServiceImpl(JdbcTemplate jdbc, EntityManager entityManager, GameStore store) {
        this.jdbc = jdbc;
        this.entityManager = entityManager;
        this.store = store;
    }

    @Override
    public void save(DtGame game, String slotKey) {
        entityManager.flush();
        Long id = game.getId();

        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("game", normalize(jdbc.queryForMap("SELECT " + GAME_COLUMNS + " FROM dt_game WHERE id = ?", id)));
        Map<String, Object> tables = new LinkedHashMap<>();
        for (String table : GAME_TABLES) {
            List<Map<String, Object>> rows = new ArrayList<>();
            for (Map<String, Object> row : jdbc.queryForList("SELECT * FROM " + table + " WHERE game_id = ?", id)) {
                rows.add(normalize(row));
            }
            tables.put(table, rows);
        }
        snapshot.put("tables", tables);

        DtGameSlot slot = store.slots.findByGameIdAndSlotKey(id, slotKey).orElseGet(() -> {
            DtGameSlot created = new DtGameSlot();
            created.setGame(game);
            created.setSlotKey(slotKey);
            return created;
        });
        slot.setTurnNumber(game.getTurnNumber());
        slot.setGameDay(game.getGameDay());
        slot.setLocationName(game.getAvatar() != null && game.getAvatar().getLocation() != null ? game.getAvatar().getLocation().getName() : null);
        slot.setSnapshot(GameDefs.write(snapshot));
        store.slots.save(slot);
        entityManager.flush();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void restore(Long gameId, String snapshotJson) {
        entityManager.flush();
        Map<String, Object> snapshot = GameDefs.read(snapshotJson, Map.class);
        Map<String, Object> tables = (Map<String, Object>) snapshot.get("tables");
        Map<String, Object> game = (Map<String, Object>) snapshot.get("game");

        // Some game tables reference each other, so checks are off while rows are swapped; the data comes from a consistent snapshot.
        jdbc.execute("SET FOREIGN_KEY_CHECKS = 0");
        try {
            for (String table : GAME_TABLES) {
                jdbc.update("DELETE FROM " + table + " WHERE game_id = ?", gameId);
            }
            for (String table : GAME_TABLES) {
                for (Map<String, Object> row : (List<Map<String, Object>>) tables.getOrDefault(table, List.of())) {
                    insert(table, row);
                }
            }
            jdbc.update("UPDATE dt_game SET avatar_id = ?, game_day = ?, game_minute = ?, turn_number = ?, is_game_over = ?, fame = ? WHERE id = ?",
                    game.get("avatar_id"), game.get("game_day"), game.get("game_minute"), game.get("turn_number"),
                    game.get("is_game_over"), game.get("fame"), gameId);
        } finally {
            jdbc.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
        // JPA still holds the old rows; drop them so reads see the restored state.
        entityManager.clear();
    }

    @Override
    public void deleteGame(Long gameId) {
        entityManager.flush();
        jdbc.execute("SET FOREIGN_KEY_CHECKS = 0");
        try {
            for (String table : GAME_TABLES) {
                jdbc.update("DELETE FROM " + table + " WHERE game_id = ?", gameId);
            }
            jdbc.update("DELETE FROM dt_game_slot WHERE game_id = ?", gameId);
            jdbc.update("UPDATE dt_ai_usage SET game_id = NULL WHERE game_id = ?", gameId);
            jdbc.update("DELETE FROM dt_game WHERE id = ?", gameId);
        } finally {
            jdbc.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
        entityManager.clear();
    }

    private void insert(String table, Map<String, Object> row) {
        List<String> columns = new ArrayList<>(row.keySet());
        String names = String.join(", ", columns);
        String marks = String.join(", ", columns.stream().map(c -> "?").toList());
        jdbc.update("INSERT INTO " + table + " (" + names + ") VALUES (" + marks + ")", row.values().toArray());
    }

    /** Dates become strings that MySQL parses back; everything else is already JSON-safe. */
    private static Map<String, Object> normalize(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        row.forEach((column, value) -> {
            if (value instanceof Timestamp timestamp) {
                out.put(column, timestamp.toLocalDateTime().toString());
            } else if (value instanceof Temporal temporal) {
                out.put(column, temporal.toString());
            } else {
                out.put(column, value);
            }
        });
        return out;
    }
}
