package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtCharacterPower;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtCharacterPowerRepository extends JpaRepository<DtCharacterPower, Long> {
    List<DtCharacterPower> findByGameId(Long gameId);
    List<DtCharacterPower> findByCharacterId(Long characterId);
}
