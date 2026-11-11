package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtRelationshipLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtRelationshipLogRepository extends JpaRepository<DtRelationshipLog, Long> {
    List<DtRelationshipLog> findByGameId(Long gameId);
}
