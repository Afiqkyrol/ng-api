package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtPower;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtPowerRepository extends JpaRepository<DtPower, Long> {
    List<DtPower> findByGameId(Long gameId);
    Optional<DtPower> findFirstByGameIdAndCode(Long gameId, String code);
    Optional<DtPower> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
}
