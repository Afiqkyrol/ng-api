package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtEncounterEnemy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtEncounterEnemyRepository extends JpaRepository<DtEncounterEnemy, Long> {
    List<DtEncounterEnemy> findByGameId(Long gameId);
    List<DtEncounterEnemy> findByGameIdAndActiveTrue(Long gameId);
    List<DtEncounterEnemy> findByGameIdAndActiveFalse(Long gameId);
    List<DtEncounterEnemy> findByGameIdAndMoraleState(Long gameId, String moraleState);
    List<DtEncounterEnemy> findByGameIdAndCorpseLocationId(Long gameId, Long corpseLocationId);
    List<DtEncounterEnemy> findByGameIdAndCorpseLocationIsNotNull(Long gameId);
}
