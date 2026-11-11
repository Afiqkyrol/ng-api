package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtSummaryRepository extends JpaRepository<DtSummary, Long> {
    List<DtSummary> findByGameId(Long gameId);
    Optional<DtSummary> findFirstByGameIdOrderByUpToTurnDesc(Long gameId);
}
