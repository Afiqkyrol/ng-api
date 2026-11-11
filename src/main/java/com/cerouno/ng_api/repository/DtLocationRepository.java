package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtLocationRepository extends JpaRepository<DtLocation, Long> {
    List<DtLocation> findByGameId(Long gameId);
    Optional<DtLocation> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
}
