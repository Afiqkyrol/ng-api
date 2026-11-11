package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryThread;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryThreadRepository extends JpaRepository<DtStoryThread, Long> {
    List<DtStoryThread> findByGameId(Long gameId);
}
