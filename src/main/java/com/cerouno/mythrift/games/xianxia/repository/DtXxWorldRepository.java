package com.cerouno.mythrift.games.xianxia.repository;

import com.cerouno.mythrift.games.xianxia.entity.DtXxWorld;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtXxWorldRepository extends JpaRepository<DtXxWorld, Long> {
    List<DtXxWorld> findAllByUserIdOrderByIdDesc(Long userId);
    Optional<DtXxWorld> findByIdAndUserId(Long id, Long userId);
    long countByUserId(Long userId);
}
