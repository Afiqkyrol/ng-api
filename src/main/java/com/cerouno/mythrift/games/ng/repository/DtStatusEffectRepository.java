package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStatusEffect;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStatusEffectRepository extends JpaRepository<DtStatusEffect, Long> {
    List<DtStatusEffect> findByGameId(Long gameId);
    Optional<DtStatusEffect> findFirstByGameIdAndCode(Long gameId, String code);
}
