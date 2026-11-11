package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtFlag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtFlagRepository extends JpaRepository<DtFlag, Long> {
    List<DtFlag> findByGameId(Long gameId);
    Optional<DtFlag> findByGameIdAndFlagKey(Long gameId, String flagKey);
}
