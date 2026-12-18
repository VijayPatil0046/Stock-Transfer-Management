package com.zetwerk.stm.repository;

import com.zetwerk.stm.domain.AppUser;
import com.zetwerk.stm.domain.UserRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, UUID> {

    Optional<AppUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "warehouse")
    Optional<AppUser> findWithWarehouseByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "warehouse")
    Optional<AppUser> findWithWarehouseById(UUID id);

    boolean existsByRole(UserRole role);

    List<AppUser> findAllByRoleOrderByCreatedAtDesc(UserRole role);
}
