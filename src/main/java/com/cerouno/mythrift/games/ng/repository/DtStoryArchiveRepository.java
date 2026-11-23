package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryArchive;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryArchiveRepository extends JpaRepository<DtStoryArchive, Long> {

    List<DtStoryArchive> findByStoryIdOrderBySeqAscIdAsc(Long storyId);

    void deleteByStoryIdAndSeqGreaterThanEqual(Long storyId, Integer seq);

    void deleteByStoryId(Long storyId);
}
