package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStoryRepository extends JpaRepository<DtStory, Long> {

    List<DtStory> findAllByOrderByIdDesc();

    Optional<DtStory> findFirstByPresetOrderByIdDesc(String preset);

    /** Only this column, so the background plotter never overwrites a turn's changes to the story. */
    @Modifying
    @Query("UPDATE DtStory s SET s.plannedAtSeq = :seq WHERE s.id = :id")
    int setPlannedAtSeq(@Param("id") Long id, @Param("seq") Integer seq);

    /** Read straight from the database, since a story loaded earlier in the request may be out of date. */
    @Query("SELECT s.plannedAtSeq FROM DtStory s WHERE s.id = :id")
    Integer findPlannedAtSeq(@Param("id") Long id);
}
