package com.cerouno.crm_api.repository;

import com.cerouno.crm_api.entity.DtUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DtUserRepository extends JpaRepository<DtUser,Long> {

    Optional<DtUser> findByEmail(String email);

    Optional<DtUser> findByUsername(String username);

    boolean existsByEmail(String email);
}
