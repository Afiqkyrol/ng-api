package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtNpcRelationship;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtNpcRelationshipRepository extends JpaRepository<DtNpcRelationship, Long> {
    List<DtNpcRelationship> findByGameId(Long gameId);
}
