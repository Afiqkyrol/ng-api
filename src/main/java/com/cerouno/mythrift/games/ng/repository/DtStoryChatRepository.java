package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryChat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryChatRepository extends JpaRepository<DtStoryChat, Long> {

    List<DtStoryChat> findByStoryIdOrderByIdAsc(Long storyId);

    /** What is said this stay: not saved to memory yet. */
    List<DtStoryChat> findByStoryIdAndKeptSeqIsNullOrderByIdAsc(Long storyId);

    /** Every talk of stays that ended (his /leave saved them), oldest first: the history of his places. */
    List<DtStoryChat> findByStoryIdAndKeptSeqIsNotNullOrderByIdAsc(Long storyId);

    /** The ids of lines said from a turn on, so a rewind takes their pictures and clips with them. */
    @Query("select c.id from DtStoryChat c where c.story.id = :storyId and c.seq >= :seq")
    List<Long> idsFrom(@Param("storyId") Long storyId, @Param("seq") Integer seq);

    void deleteByStoryId(Long storyId);

    /** A rewind: what was said after the turn goes. */
    void deleteByStoryIdAndSeqGreaterThanEqual(Long storyId, Integer seq);

    /** A rewind of his /leave: what it saved is unsaved again. */
    @Modifying
    @Query("update DtStoryChat c set c.keptSeq = null where c.story.id = :storyId and c.keptSeq >= :seq")
    int unkeepFrom(@Param("storyId") Long storyId, @Param("seq") Integer seq);

    /** His /leave's memory step saved what was said this stay. */
    @Modifying
    @Query("update DtStoryChat c set c.keptSeq = :seq where c.story.id = :storyId and c.keptSeq is null")
    int keepAll(@Param("storyId") Long storyId, @Param("seq") Integer seq);
}
