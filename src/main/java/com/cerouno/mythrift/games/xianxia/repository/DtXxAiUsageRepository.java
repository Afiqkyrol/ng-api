package com.cerouno.mythrift.games.xianxia.repository;

import com.cerouno.mythrift.games.xianxia.entity.DtXxAiUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtXxAiUsageRepository extends JpaRepository<DtXxAiUsage, Long> {
    List<DtXxAiUsage> findAllByWorldId(Long worldId);
}
