package com.cerouno.mythrift.games.xianxia.repository;

import com.cerouno.mythrift.games.xianxia.entity.DtXxScene;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtXxSceneRepository extends JpaRepository<DtXxScene, Long> {
    Page<DtXxScene> findAllByLifeIdOrderByIdDesc(Long lifeId, Pageable pageable);
    List<DtXxScene> findAllByLifeWorldId(Long worldId);

    List<DtXxScene> findTop4ByLifeIdAndIdLessThanOrderByIdDesc(Long lifeId, Long id);
}
