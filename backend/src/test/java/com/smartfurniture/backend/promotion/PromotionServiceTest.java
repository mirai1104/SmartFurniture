package com.smartfurniture.backend.promotion;

import com.smartfurniture.backend.exception.AuthException;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PromotionServiceTest {
    private final PromotionRepository repository = mock(PromotionRepository.class);
    private final PromotionService service = new PromotionService(repository);
    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    private final Promotion p = new Promotion();

    private PromotionService.Input input(int limit) {
        return new PromotionService.Input("sofa", "Sofa", 15, 500000, limit, today, today);
    }

    @Test
    void lastUseOnExpirationDate() {
        p.startsOn = today;
        p.expiresOn = today;
        p.minimumOrder = 500000;
        p.discountPercent = 15;
        p.usageLimit = 1;
        when(repository.findByCode("SOFA")).thenReturn(Optional.of(p));
        assertFalse(p.available(today.minusDays(1)));
        assertFalse(p.available(today.plusDays(1)));
        assertThrows(AuthException.class, () -> service.redeem("sofa", 499999));
        assertEquals(15, service.redeem("sofa", 500000));
        assertThrows(AuthException.class, () -> service.redeem("SOFA", 500000));
        assertEquals(1, p.usedCount);
    }

    @Test
    void editPreservesUsage() {
        p.usedCount = 2;
        when(repository.findLockedById(1L)).thenReturn(Optional.of(p));
        when(repository.saveAndFlush(p)).thenReturn(p);
        assertThrows(AuthException.class, () -> service.save(1L, input(1)));
        var saved = service.save(1L, input(3));
        assertEquals(2, saved.usedCount());
        assertEquals("SOFA", saved.code());
    }

    @Test
    void duplicateCode() {
        when(repository.saveAndFlush(any(Promotion.class)))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("duplicate"));
        assertEquals(409, assertThrows(AuthException.class, () -> service.save(null, input(1))).getStatus().value());
    }
}
