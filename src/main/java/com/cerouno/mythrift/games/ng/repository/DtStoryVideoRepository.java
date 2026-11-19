package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryVideo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryVideoRepository extends JpaRepository<DtStoryVideo, Long> {

    /** The newest clip of each reply in a story, as [messageId, videoId] pairs, without loading the clips. */
    @Query("select v.messageId, max(v.id) from DtStoryVideo v where v.storyId = :storyId group by v.messageId")
    List<Object[]> latestByMessage(@Param("storyId") Long storyId);

    @Modifying
    @Query("delete from DtStoryVideo v where v.messageId = :messageId")
    void deleteByMessageId(@Param("messageId") Long messageId);
}
