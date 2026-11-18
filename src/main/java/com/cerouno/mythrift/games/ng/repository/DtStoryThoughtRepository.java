package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryThought;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryThoughtRepository extends JpaRepository<DtStoryThought, Long> {

    List<DtStoryThought> findByStoryIdOrderByIdAsc(Long storyId);

    void deleteByStoryId(Long storyId);
}
