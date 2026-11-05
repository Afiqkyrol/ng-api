package com.cerouno.crm_api.repository;

import com.cerouno.crm_api.entity.LtRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LtRoleRepository extends JpaRepository<LtRole, Long> {
    Optional<LtRole> findByRole(String role);
}
