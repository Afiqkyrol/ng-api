package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtQuest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtQuestRepository extends JpaRepository<DtQuest, Long> {
    List<DtQuest> findByGameId(Long gameId);
    Optional<DtQuest> findFirstByGameIdAndTitleIgnoreCase(Long gameId, String title);
}
