package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStoryEntryRepository extends JpaRepository<DtStoryEntry, Long> {

    List<DtStoryEntry> findByStoryIdOrderByKindAscIdAsc(Long storyId);

    List<DtStoryEntry> findByStoryIdAndKindOrderByIdAsc(Long storyId, String kind);

    void deleteByStoryId(Long storyId);

    void deleteByStoryIdAndKindNot(Long storyId, String kind);
}
