package com.smartfurniture.backend.controller;

import com.smartfurniture.backend.entity.SalesOrder.Status;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final EntityManager db;
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public enum Period { TODAY, WEEK, MONTH, YEAR }
    public record Point(String label, BigDecimal amount) {}
    public record Report(LocalDate from, LocalDate to, long products, long customers,
                         Map<Status, Long> orders, List<Point> series, List<Point> rooms) {}

    @GetMapping
    @Transactional(readOnly = true)
    public Report report(@RequestParam Period period) {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate start = switch (period) {
            case TODAY -> today;
            case WEEK -> today.minusDays(6);
            case MONTH -> today.minusDays(29);
            case YEAR -> today.withDayOfYear(1);
        };
        LocalDateTime from = start.atStartOfDay(), until = today.plusDays(1).atStartOfDay();
        long products = db.createQuery("select count(p) from Product p where p.status = ACTIVE", Long.class)
                .getSingleResult();
        long customers = db.createQuery("""
                select count(u) from User u where u.role = :role and u.createdAt >= :from and u.createdAt < :until
                """, Long.class)
                .setParameter("role", com.smartfurniture.backend.entity.User.Role.USER)
                .setParameter("from", from.atZone(ZONE).toInstant())
                .setParameter("until", until.atZone(ZONE).toInstant()).getSingleResult();

        var orders = new EnumMap<Status, Long>(Status.class);
        for (Status status : Status.values()) orders.put(status, 0L);
        db.createQuery("""
                select o.status, count(o) from SalesOrder o
                where o.placedAt >= :from and o.placedAt < :until group by o.status
                """, Object[].class).setParameter("from", from).setParameter("until", until)
                .getResultList().forEach(row -> orders.put((Status) row[0], (Long) row[1]));

        var timeline = new LinkedHashMap<String, BigDecimal>();
        var format = DateTimeFormatter.ofPattern(switch (period) {
            case TODAY -> "HH'h'";
            case YEAR -> "'T'M";
            default -> "dd/MM";
        });
        for (var t = from; t.isBefore(until); t = switch (period) {
            case TODAY -> t.plusHours(1);
            case YEAR -> t.plusMonths(1);
            default -> t.plusDays(1);
        }) timeline.put(t.format(format), BigDecimal.ZERO);

        var rooms = new TreeMap<String, BigDecimal>();
        db.createQuery("""
                select o.placedAt, key(a), value(a) from SalesOrder o join o.amounts a
                where o.placedAt >= :from and o.placedAt < :until and o.status = :status
                """, Object[].class).setParameter("from", from).setParameter("until", until)
                .setParameter("status", Status.SUCCESS).getResultList().forEach(row -> {
                    var amount = (BigDecimal) row[2];
                    timeline.merge(((LocalDateTime) row[0]).format(format), amount, BigDecimal::add);
                    rooms.merge((String) row[1], amount, BigDecimal::add);
                });
        return new Report(start, today, products, customers, orders,
                timeline.entrySet().stream().map(e -> new Point(e.getKey(), e.getValue())).toList(),
                rooms.entrySet().stream().map(e -> new Point(e.getKey(), e.getValue()))
                        .sorted(Comparator.comparing(Point::amount).reversed()).toList());
    }
}
