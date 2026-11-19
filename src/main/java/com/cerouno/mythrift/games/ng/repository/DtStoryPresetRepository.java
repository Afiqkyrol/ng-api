package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryPreset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DtStoryPresetRepository extends JpaRepository<DtStoryPreset, Long> {

    List<DtStoryPreset> findByDeletedFalseOrderByIdAsc();
}
