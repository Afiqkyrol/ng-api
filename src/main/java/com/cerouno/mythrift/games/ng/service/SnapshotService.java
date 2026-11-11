package com.cerouno.mythrift.games.ng.service;

import com.cerouno.mythrift.games.ng.entity.DtGame;

public interface SnapshotService {

    /** Copies the game's current state into a slot ("AUTO", "1", "2" or "3"), replacing what was there. */
    void save(DtGame game, String slotKey);

    /** Replaces the game's live state with a slot's snapshot. Must run inside a transaction. */
    void restore(Long gameId, String snapshot);

    /** Removes a game and everything that belongs to it. */
    void deleteGame(Long gameId);
}
