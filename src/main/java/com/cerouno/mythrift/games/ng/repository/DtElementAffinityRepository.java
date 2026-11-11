package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtElementAffinity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtElementAffinityRepository extends JpaRepository<DtElementAffinity, Long> {
    List<DtElementAffinity> findByGameId(Long gameId);
    List<DtElementAffinity> findByCharacterId(Long characterId);
    Optional<DtElementAffinity> findByCharacterIdAndElement(Long characterId, String element);
}
