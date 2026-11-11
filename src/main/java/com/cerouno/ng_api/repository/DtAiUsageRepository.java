package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtAiUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtAiUsageRepository extends JpaRepository<DtAiUsage, Long> {
    List<DtAiUsage> findByGameIdOrderByIdAsc(Long gameId);
}
