package com.cerouno.mythrift.core.repository;

import com.cerouno.mythrift.core.entity.LtGeneralStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LtGeneralStatusRepository extends JpaRepository<LtGeneralStatus,Long> {

    List<LtGeneralStatus> findByActiveTrue();

    List<LtGeneralStatus> findByActiveFalse();

    LtGeneralStatus findByCode(String code);

    LtGeneralStatus findByCodeAndActive(String code, Boolean active);

    boolean existsByCode(String code);
}
