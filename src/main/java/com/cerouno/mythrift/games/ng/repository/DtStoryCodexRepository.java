package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryCodex;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryCodexRepository extends JpaRepository<DtStoryCodex, Long> {

    List<DtStoryCodex> findByStoryIdOrderByPositionAscIdAsc(Long storyId);

    boolean existsByStoryId(Long storyId);

    void deleteByStoryIdAndSeqGreaterThanEqual(Long storyId, Integer seq);

    void deleteByStoryId(Long storyId);
}
