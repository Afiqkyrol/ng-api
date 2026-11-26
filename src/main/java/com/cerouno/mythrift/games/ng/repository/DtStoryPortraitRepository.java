package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryPortrait;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryPortraitRepository extends JpaRepository<DtStoryPortrait, Long> {

    /** Each look's portrait in a story, as [lookId, portraitId] pairs, without loading the pictures. */
    @Query("select p.lookId, p.id from DtStoryPortrait p where p.storyId = :storyId")
    List<Object[]> idsByLook(@Param("storyId") Long storyId);

    /** Every portrait, as [id, storyId, lookId, createdAt] rows without loading the pictures. */
    @Query("select p.id, p.storyId, p.lookId, p.createdAt from DtStoryPortrait p order by p.id desc")
    List<Object[]> galleryRows();

    @Modifying
    @Query("delete from DtStoryPortrait p where p.lookId = :lookId")
    void deleteByLookId(@Param("lookId") Long lookId);
}
