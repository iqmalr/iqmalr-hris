package com.iqmalr.iqmalrhris.repository;

import com.iqmalr.iqmalrhris.constant.UserRole;
import com.iqmalr.iqmalrhris.entity.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    Optional<UserAccount> findByUsername(String username);

    Optional<UserAccount> findByIdAndTenantId(UUID id, UUID tenantId);

    Page<UserAccount> findByTenantId(UUID tenantId, Pageable pageable);

    long countByTenantIdAndRole(UUID tenantId, UserRole role);
}
