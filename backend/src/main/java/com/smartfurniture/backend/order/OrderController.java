package com.smartfurniture.backend.order;

import com.smartfurniture.backend.entity.*;
import com.smartfurniture.backend.entity.SalesOrder.Method;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.promotion.PromotionService;
import com.smartfurniture.backend.repository.ProductRepository;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.*;
import java.security.Principal;
import java.time.*;
import java.util.*;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Transactional
public class OrderController {
    private final EntityManager db;
    private final ProductRepository products;
    private final PromotionService promotions;

    record Input(@NotBlank String code, @Positive int quantity, String color, String size, BigDecimal power,
                 @NotBlank @Size(max=255) String recipient, @NotBlank @Pattern(regexp="[+]?[0-9]{9,15}") String phone,
                 @NotBlank @Size(max=500) String address, @Size(max=32) String voucher,
                 @NotNull Method method, @PositiveOrZero long total) {}
    record Quote(long subtotal, List<PromotionService.Voucher> vouchers) {}
    record Receipt(long id, long total, boolean paid, SalesOrder.Status status) {}

    private long subtotal(Product product, int units) {
        if (product.getStatus() != Product.Status.ACTIVE || units < 1 || units > product.getQuantity())
            throw new AuthException(CONFLICT, "Sản phẩm không còn đủ hàng. Vui lòng chọn lại số lượng.");
        BigDecimal amount = product.getPrice().multiply(BigDecimal.valueOf(units)).setScale(0, RoundingMode.HALF_UP);
        if (amount.signum() <= 0 || amount.precision() > 15)
            throw new AuthException(BAD_REQUEST, "Giá trị đơn hàng ngoài giới hạn.");
        return amount.longValueExact();
    }

    @GetMapping("/quote")
    public Quote quote(@RequestParam String code, @RequestParam int quantity) {
        Product product = products.findByCodeAndStatus(code, Product.Status.ACTIVE)
                .orElseThrow(() -> new AuthException(NOT_FOUND, "Sản phẩm không còn bán."));
        long amount = subtotal(product, quantity);
        return new Quote(amount, promotions.eligible(amount));
    }

    private boolean matches(List<String> options, String value) {
        return options.isEmpty() ? value == null : value != null && options.contains(value);
    }

    @PostMapping
    public Receipt place(@Valid @RequestBody Input data, Principal principal) {
        Product p = products.findLockedByCode(data.code())
                .orElseThrow(() -> new AuthException(NOT_FOUND, "Sản phẩm không còn bán."));
        long amount = subtotal(p, data.quantity());
        if (!matches(p.getColors().stream().map(ProductColor::name).toList(), data.color())
                || !matches(p.getSizes(), data.size())
                || (p.getPowers().isEmpty() ? data.power() != null : data.power() == null
                    || p.getPowers().stream().noneMatch(w -> w.compareTo(data.power()) == 0)))
            throw new AuthException(CONFLICT, "Tùy chọn sản phẩm đã thay đổi. Vui lòng chọn lại.");
        int percent = data.voucher() == null ? 0 : promotions.redeem(data.voucher(), amount);
        long total = amount - (amount * percent + 50) / 100;
        if (total != data.total()) throw new AuthException(CONFLICT, "Giá đã thay đổi. Vui lòng mở lại đơn hàng.");
        var now = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        var order = new SalesOrder(principal.getName(), data.recipient(), data.phone(), data.address(), p,
                data.color(), data.size(), data.power(), data.quantity(), amount, total, data.voucher(), data.method(), now);
        p.adjustStock(-data.quantity());
        db.persist(order);
        return new Receipt(order.getId(), total, order.getPaid(), order.getStatus());
    }
}
