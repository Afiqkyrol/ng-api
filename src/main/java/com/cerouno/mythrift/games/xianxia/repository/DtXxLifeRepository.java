package com.cerouno.mythrift.games.xianxia.repository;

import com.cerouno.mythrift.games.xianxia.entity.DtXxLife;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtXxLifeRepository extends JpaRepository<DtXxLife, Long> {
    Optional<DtXxLife> findFirstByWorldIdOrderByNumberDesc(Long worldId);
    List<DtXxLife> findAllByWorldIdOrderByNumberAsc(Long worldId);
}
