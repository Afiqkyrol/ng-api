package com.cerouno.ng_api.repository;

import com.cerouno.ng_api.entity.DtGame;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtGameRepository extends JpaRepository<DtGame, Long> {
    List<DtGame> findAllByOrderByIdDesc();
}
