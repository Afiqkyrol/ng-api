package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtMonster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtMonsterRepository extends JpaRepository<DtMonster, Long> {
    List<DtMonster> findByGameId(Long gameId);
    Optional<DtMonster> findFirstByGameIdAndCode(Long gameId, String code);
    Optional<DtMonster> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
}
