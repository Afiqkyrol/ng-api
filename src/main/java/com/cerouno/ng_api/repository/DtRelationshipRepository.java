package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtRelationshipRepository extends JpaRepository<DtRelationship, Long> {
    List<DtRelationship> findByGameId(Long gameId);
    Optional<DtRelationship> findByGameIdAndNpcId(Long gameId, Long npcId);
}
