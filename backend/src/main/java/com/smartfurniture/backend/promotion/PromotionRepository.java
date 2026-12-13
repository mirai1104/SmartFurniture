package com.smartfurniture.backend.promotion;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

interface PromotionRepository extends JpaRepository<Promotion, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Promotion> findLockedById(Long id);

    @org.springframework.data.jpa.repository.Query(value = "select * from promotions where code = ?1 for update", nativeQuery = true)
    Optional<Promotion> findByCode(String code);
}
