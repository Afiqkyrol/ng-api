package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtInventory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtInventoryRepository extends JpaRepository<DtInventory, Long> {
    List<DtInventory> findByGameId(Long gameId);
    List<DtInventory> findByCharacterId(Long characterId);
    Optional<DtInventory> findByCharacterIdAndItemId(Long characterId, Long itemId);
}
