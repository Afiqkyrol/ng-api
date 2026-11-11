package com.cerouno.mythrift.core.repository;

import com.cerouno.mythrift.core.entity.LtRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LtRoleRepository extends JpaRepository<LtRole, Long> {
    Optional<LtRole> findByRole(String role);
}
