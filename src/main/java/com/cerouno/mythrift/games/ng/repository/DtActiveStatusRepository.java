package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtActiveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtActiveStatusRepository extends JpaRepository<DtActiveStatus, Long> {
    List<DtActiveStatus> findByGameId(Long gameId);
    List<DtActiveStatus> findByCharacterId(Long characterId);
}
