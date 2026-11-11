package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtItemRepository extends JpaRepository<DtItem, Long> {
    List<DtItem> findByGameId(Long gameId);
    Optional<DtItem> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
    Optional<DtItem> findFirstByGameIdAndCode(Long gameId, String code);
}
