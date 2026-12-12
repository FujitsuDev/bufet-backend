package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.db.Cafeteria;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SellerShiftService {
    private final JdbcTemplate jdbc;
    private final SellerCafeteriaAccess access;
    private final CafeteriaRepository cafeterias;
    private Instant testOpenUntil;

    @Value("${cafeteria.test-open-until:}")
    void setTestOpenUntil(String value) {
        testOpenUntil = value.isBlank() ? null : Instant.parse(value);
    }

    public Instant acceptingUntil(Cafeteria cafeteria) {
        if (testOpenUntil != null && testOpenUntil.isAfter(Instant.now())) {
            return testOpenUntil;
        }
        return cafeteria.isActive() && !cafeteria.isOnBreak() ? closingTime(cafeteria.getId()) : null;
    }

    public record Shift(Instant startsAt, Instant endsAt) {}

    public Shift current(UUID sellerId, Long cafeteriaId) {
        return jdbc.query("""
                SELECT starts_at, ends_at FROM seller_shifts
                WHERE seller_id = ? AND cafeteria_id = ? AND ends_at > CURRENT_TIMESTAMP
                """, (rs, row) -> new Shift(rs.getObject(1, OffsetDateTime.class).toInstant(),
                        rs.getObject(2, OffsetDateTime.class).toInstant()), sellerId, cafeteriaId)
                .stream().findFirst().orElse(null);
    }

    public boolean running(Long cafeteriaId) {
        return closingTime(cafeteriaId) != null;
    }

    public Instant closingTime(Long cafeteriaId) {
        return jdbc.queryForObject("""
                SELECT MAX(s.ends_at)
                    FROM seller_shifts s JOIN users u ON u.id = s.seller_id
                    WHERE s.cafeteria_id = ? AND s.starts_at <= CURRENT_TIMESTAMP AND s.ends_at > CURRENT_TIMESTAMP
                        AND u.enabled AND u.role = 'SELLER'
                """, (rs, row) -> {
            var end = rs.getObject(1, OffsetDateTime.class);
            return end == null ? null : end.toInstant();
        }, cafeteriaId);
    }

    @Transactional
    public void open(UUID sellerId, Instant startsAt, Instant endsAt) {
        Instant now = Instant.now();
        if (!endsAt.isAfter(now) || !endsAt.isAfter(startsAt)
                || Duration.between(startsAt, endsAt).compareTo(Duration.ofHours(24)) > 0
                || startsAt.isAfter(now.plus(Duration.ofHours(24)))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Проверьте время начала и конца смены");
        }
        var cafeteria = access.lockAssigned(sellerId);
        jdbc.update("""
                INSERT INTO seller_shifts (seller_id, cafeteria_id, starts_at, ends_at) VALUES (?, ?, ?, ?)
                ON CONFLICT (seller_id) DO UPDATE SET cafeteria_id = EXCLUDED.cafeteria_id,
                    starts_at = EXCLUDED.starts_at, ends_at = EXCLUDED.ends_at
                """, sellerId, cafeteria.getId(), startsAt.atOffset(ZoneOffset.UTC), endsAt.atOffset(ZoneOffset.UTC));
    }

    @Transactional
    public void end(UUID sellerId) {
        cafeterias.lockBySellerId(sellerId);
        jdbc.update("DELETE FROM seller_shifts WHERE seller_id = ?", sellerId);
    }

    @Transactional
    public void setBreak(UUID sellerId, boolean onBreak) {
        access.lockAssigned(sellerId).setOnBreak(onBreak);
    }
}
