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

    /** Rewinding an /askai turn brings back the records it marked wrong. */
    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("update DtStoryArchive a set a.retractedSeq = null where a.story.id = :storyId and a.retractedSeq >= :seq")
    int unretractFrom(@org.springframework.data.repository.query.Param("storyId") Long storyId, @org.springframework.data.repository.query.Param("seq") Integer seq);
}
