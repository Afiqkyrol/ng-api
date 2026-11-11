package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtCharacterRepository extends JpaRepository<DtCharacter, Long> {
    List<DtCharacter> findByGameId(Long gameId);
    List<DtCharacter> findByGameIdAndIsPlayerFalse(Long gameId);
    Optional<DtCharacter> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
    List<DtCharacter> findTop40ByIsPlayerFalseOrderByIdDesc();
}
