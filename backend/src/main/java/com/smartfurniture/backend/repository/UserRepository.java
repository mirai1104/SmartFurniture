package com.smartfurniture.backend.repository;

import com.smartfurniture.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmailOrUsername(String email, String username);
    Optional<User> findByEmail(String email);
}
