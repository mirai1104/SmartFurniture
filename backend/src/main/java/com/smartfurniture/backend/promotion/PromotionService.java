package com.smartfurniture.backend.promotion;

import com.smartfurniture.backend.exception.AuthException;
import jakarta.validation.constraints.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import static org.springframework.http.HttpStatus.*;

@Service
@Transactional
public class PromotionService {
    private final PromotionRepository repository;

    public PromotionService(PromotionRepository repository) {
        this.repository = repository;
    }

    public record Input(
            @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{1,32}") String code,
            @NotBlank @Size(max = 120) String name,
            @Min(1) @Max(100) int discountPercent,
            @Min(0) @Max(999999999999L) long minimumOrder,
            @Positive int usageLimit,
            @NotNull LocalDate startsOn, @NotNull LocalDate expiresOn) {}

    public record View(Long id, String code, String name, int discountPercent, long minimumOrder,
                       int usageLimit, int usedCount, LocalDate startsOn, LocalDate expiresOn) {
        static View from(Promotion p) {
            return new View(p.id, p.code, p.name, p.discountPercent, p.minimumOrder,
                    p.usageLimit, p.usedCount, p.startsOn, p.expiresOn);
        }
    }

    @Transactional(readOnly = true)
    public List<View> list() {
        return repository.findAll(Sort.by("id").descending()).stream().map(View::from).toList();
    }

    private Promotion require(Long id) {
        return repository.findLockedById(id)
                .orElseThrow(() -> new AuthException(NOT_FOUND, "Không tìm thấy khuyến mãi."));
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    public View save(Long id, Input input) {
        if (input.expiresOn().isBefore(input.startsOn()) || input.expiresOn().isBefore(today())
                || input.startsOn().getYear() < 1000 || input.expiresOn().getYear() > 9999) {
            throw new AuthException(BAD_REQUEST, "Hạn sử dụng phải từ hôm nay và không trước ngày bắt đầu.");
        }
        Promotion p = id == null ? new Promotion() : require(id);
        if (input.usageLimit() < p.usedCount) {
            throw new AuthException(BAD_REQUEST, "Giới hạn không được thấp hơn số lượt đã dùng.");
        }
        p.code = input.code().toUpperCase(Locale.ROOT);
        p.name = input.name().strip();
        p.discountPercent = input.discountPercent();
        p.minimumOrder = input.minimumOrder();
        p.usageLimit = input.usageLimit();
        p.startsOn = input.startsOn();
        p.expiresOn = input.expiresOn();
        try {
            return View.from(repository.saveAndFlush(p));
        } catch (DataIntegrityViolationException ex) {
            throw new AuthException(CONFLICT, "Mã voucher đã tồn tại.");
        }
    }

    public View delete(Long id) {
        Promotion p = require(id);
        repository.delete(p);
        return View.from(p);
    }

    // Gọi trong giao dịch tạo đơn để hoàn lại lượt nếu lưu đơn thất bại.
    public record Voucher(String code, String name, int percent) {}

    public List<Voucher> eligible(long subtotal) {
        LocalDate date = today();
        return repository.findAll().stream()
                .filter(p -> p.available(date) && subtotal >= p.minimumOrder)
                .map(p -> new Voucher(p.code, p.name, p.discountPercent)).toList();
    }

    public int redeem(String code, long orderTotal) {
        Promotion p = repository.findByCode(code.strip().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new AuthException(NOT_FOUND, "Không tìm thấy voucher."));
        if (!p.available(today()) || orderTotal < p.minimumOrder) {
            throw new AuthException(CONFLICT, "Voucher không áp dụng được cho đơn hàng này.");
        }
        p.usedCount++;
        return p.discountPercent;
    }
}
