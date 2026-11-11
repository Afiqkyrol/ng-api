package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStoryMemoryRepository extends JpaRepository<DtStoryMemory, Long> {

    List<DtStoryMemory> findByStoryIdOrderBySeqAscIdAsc(Long storyId);

    void deleteByStoryIdAndSeqGreaterThanEqual(Long storyId, Integer seq);

    void deleteByStoryId(Long storyId);
}
