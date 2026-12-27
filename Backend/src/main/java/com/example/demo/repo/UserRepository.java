package com.example.demo.repo;

import com.example.demo.entity.AppUser;
import com.example.demo.entity.Enums.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
