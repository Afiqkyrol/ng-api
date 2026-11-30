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
    @Query("select i.messageId, max(i.id) from DtStoryImage i where i.storyId = :storyId and i.messageId is not null group by i.messageId")
    List<Object[]> latestByMessage(@Param("storyId") Long storyId);

    /**
     * Every picture, newest first, as [id, storyId, messageId, createdAt, explicit, person, prompt] rows without loading
     * the pictures (the prompt finds who an older picture shows).
     * Only an explicit picture's prompt has ", nsfw, mature" (StoryPictureTest checks this stays true).
     */
    @Query("select i.id, i.storyId, i.messageId, i.createdAt, "
            + "case when locate(', nsfw, mature', i.prompt) > 0 then true else false end, i.person, i.prompt "
            + "from DtStoryImage i order by i.id desc")
    List<Object[]> galleryRows();

    /** The newest picture of each chat line in a story, as [chatId, imageId]. */
    @Query("select i.chatId, max(i.id) from DtStoryImage i where i.storyId = :storyId and i.chatId is not null group by i.chatId")
    List<Object[]> latestByChat(@Param("storyId") Long storyId);

    @Modifying
    @Query("delete from DtStoryImage i where i.chatId = :chatId")
    void deleteByChatId(@Param("chatId") Long chatId);

    @Modifying
    @Query("delete from DtStoryImage i where i.messageId = :messageId")
    void deleteByMessageId(@Param("messageId") Long messageId);

    @Modifying
    @Query("delete from DtStoryImage i where i.storyId = :storyId")
    void deleteByStoryId(@Param("storyId") Long storyId);
}
