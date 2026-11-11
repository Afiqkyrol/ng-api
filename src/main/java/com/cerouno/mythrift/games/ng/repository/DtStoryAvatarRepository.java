package com.cerouno.mythrift.games.ng.repository;

import com.cerouno.mythrift.games.ng.entity.DtStoryAvatar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DtStoryAvatarRepository extends JpaRepository<DtStoryAvatar, Long> {

    List<DtStoryAvatar> findAllByOrderByIdAsc();

    Optional<DtStoryAvatar> findFirstByCurrentTrue();
}
