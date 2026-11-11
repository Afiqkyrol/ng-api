package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtTurn;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtTurnRepository extends JpaRepository<DtTurn, Long> {
    List<DtTurn> findByGameId(Long gameId);
    Optional<DtTurn> findByGameIdAndTurnNumber(Long gameId, Integer turnNumber);
    List<DtTurn> findTop5ByGameIdOrderByTurnNumberDesc(Long gameId);
    List<DtTurn> findByGameIdAndTurnNumberLessThanOrderByTurnNumberDesc(Long gameId, Integer turnNumber, Pageable pageable);
}
