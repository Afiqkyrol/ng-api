package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtNpcKnowledge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtNpcKnowledgeRepository extends JpaRepository<DtNpcKnowledge, Long> {
    List<DtNpcKnowledge> findByGameId(Long gameId);
    List<DtNpcKnowledge> findByNpcId(Long npcId);
}
