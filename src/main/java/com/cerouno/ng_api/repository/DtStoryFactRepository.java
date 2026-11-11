package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtStoryFact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryFactRepository extends JpaRepository<DtStoryFact, Long> {
    List<DtStoryFact> findByGameId(Long gameId);
    List<DtStoryFact> findTop30ByGameIdAndActiveTrueOrderByTurnNumberDesc(Long gameId);
}
