package com.example.Scanner.repository;

import com.example.Scanner.entity.User;
import com.example.Scanner.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    /** Used to make sure the last enabled administrator is never demoted or disabled. */
    long countByRoleAndEnabledTrueAndIdNot(Role role, Long excludedId);
}
