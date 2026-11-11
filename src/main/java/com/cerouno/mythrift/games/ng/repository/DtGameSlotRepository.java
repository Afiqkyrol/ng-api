package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtGameSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtGameSlotRepository extends JpaRepository<DtGameSlot, Long> {
    List<DtGameSlot> findByGameId(Long gameId);
    Optional<DtGameSlot> findByGameIdAndSlotKey(Long gameId, String slotKey);
}
