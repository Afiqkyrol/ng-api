package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStoryCharacterRepository extends JpaRepository<DtStoryCharacter, Long> {

    List<DtStoryCharacter> findByStoryIdOrderByIdAsc(Long storyId);

    void deleteByStoryId(Long storyId);
}
