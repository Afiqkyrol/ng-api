package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStatLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStatLogRepository extends JpaRepository<DtStatLog, Long> {
    List<DtStatLog> findByGameId(Long gameId);
    List<DtStatLog> findByGameIdAndTurnNumberOrderByIdAsc(Long gameId, Integer turnNumber);

    /** What the player sees, newest first. Spending level-up points isn't a change to report. */
    @Query("SELECT l FROM DtStatLog l WHERE l.game.id = :gameId AND l.fieldName <> 'unspent_points' "
            + "AND (:stat IS NULL OR l.fieldName = :stat) AND (:beforeTurn IS NULL OR l.turnNumber < :beforeTurn) ORDER BY l.id DESC")
    List<DtStatLog> findLedger(@Param("gameId") Long gameId, @Param("stat") String stat, @Param("beforeTurn") Integer beforeTurn, Pageable pageable);
}
