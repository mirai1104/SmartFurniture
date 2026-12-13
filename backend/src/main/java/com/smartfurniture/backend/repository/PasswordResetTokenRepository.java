package com.smartfurniture.backend.repository;

import com.smartfurniture.backend.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    // MariaDB supports FOR UPDATE without the table alias added by Hibernate's MySQL dialect.
    @Query(value = """
            SELECT * FROM password_reset_tokens
            WHERE email = :email AND otp_code = :otpCode AND used = false AND expires_at > :now
            ORDER BY id DESC LIMIT 1 FOR UPDATE
            """, nativeQuery = true)
    Optional<PasswordResetToken> findLatestValidForUpdate(
            String email, String otpCode, LocalDateTime now);
}
