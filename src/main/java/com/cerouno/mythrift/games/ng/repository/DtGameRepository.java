package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtGame;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtGameRepository extends JpaRepository<DtGame, Long> {
    List<DtGame> findAllByOrderByIdDesc();
}
