package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtFaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtFactionRepository extends JpaRepository<DtFaction, Long> {
    List<DtFaction> findByGameId(Long gameId);
    Optional<DtFaction> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
}
