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
    @Query("select v.messageId, max(v.id) from DtStoryVideo v where v.storyId = :storyId and v.messageId is not null group by v.messageId")
    List<Object[]> latestByMessage(@Param("storyId") Long storyId);

    /**
     * Every clip, newest first, as [id, storyId, messageId, imageId, createdAt, explicit] rows without loading the clips.
     * An explicit clip's negative has ", slow motion"; a safe one's ends with the not-explicit tags.
     */
    @Query("select v.id, v.storyId, v.messageId, v.imageId, v.createdAt, "
            + "case when locate(', slow motion', v.prompt) > 0 then true else false end "
            + "from DtStoryVideo v order by v.id desc")
    List<Object[]> galleryRows();

    @Modifying
    @Query("delete from DtStoryVideo v where v.messageId = :messageId")
    void deleteByMessageId(@Param("messageId") Long messageId);

    /** The newest clip of each chat line in a story, as [chatId, videoId]. */
    @Query("select v.chatId, max(v.id) from DtStoryVideo v where v.storyId = :storyId and v.chatId is not null group by v.chatId")
    List<Object[]> latestByChat(@Param("storyId") Long storyId);

    @org.springframework.data.jpa.repository.Modifying
    @Query("delete from DtStoryVideo v where v.chatId = :chatId")
    void deleteByChatId(@Param("chatId") Long chatId);
}
