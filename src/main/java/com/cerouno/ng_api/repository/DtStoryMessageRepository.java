package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtStoryMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStoryMessageRepository extends JpaRepository<DtStoryMessage, Long> {

    List<DtStoryMessage> findByStoryIdOrderBySeqAsc(Long storyId);

    Optional<DtStoryMessage> findFirstByStoryIdOrderBySeqDesc(Long storyId);

    long countByStoryId(Long storyId);

    void deleteByStoryId(Long storyId);
}
