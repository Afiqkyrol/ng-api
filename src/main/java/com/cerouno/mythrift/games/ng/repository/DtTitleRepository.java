package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtTitle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtTitleRepository extends JpaRepository<DtTitle, Long> {
    List<DtTitle> findByGameIdOrderByIdAsc(Long gameId);
    Optional<DtTitle> findFirstByGameIdAndNameIgnoreCase(Long gameId, String name);
}
