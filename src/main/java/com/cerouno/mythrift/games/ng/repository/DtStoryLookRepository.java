package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryLook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryLookRepository extends JpaRepository<DtStoryLook, Long> {

    List<DtStoryLook> findByStoryIdOrderByIdAsc(Long storyId);
}
