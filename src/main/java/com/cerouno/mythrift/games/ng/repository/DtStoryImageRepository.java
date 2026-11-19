package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryImageRepository extends JpaRepository<DtStoryImage, Long> {

    /** The newest picture of each reply in a story, as [messageId, imageId] pairs, without loading the pictures. */
    @Query("select i.messageId, max(i.id) from DtStoryImage i where i.storyId = :storyId group by i.messageId")
    List<Object[]> latestByMessage(@Param("storyId") Long storyId);

    @Modifying
    @Query("delete from DtStoryImage i where i.messageId = :messageId")
    void deleteByMessageId(@Param("messageId") Long messageId);

    @Modifying
    @Query("delete from DtStoryImage i where i.storyId = :storyId")
    void deleteByStoryId(@Param("storyId") Long storyId);
}
