package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.Clock;

@Slf4j
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class OrderExpirationScheduler {
    private final JdbcTemplate jdbc;
    private final OrderExpiration expiration;
    private final Clock orderClock;

    @Bean
    public static Clock orderClock() { return Clock.systemUTC(); }

    @Scheduled(fixedDelayString = "${cafeteria.order-expiration.delay-ms:30000}", initialDelayString = "${cafeteria.order-expiration.delay-ms:30000}")
    public void expireOrders() {
        var ids = jdbc.queryForList("SELECT id FROM orders WHERE status = 'NOT_PAID' AND expires_at <= ? ORDER BY id LIMIT 100",
                Long.class, java.sql.Timestamp.from(orderClock.instant()));
        for (Long id : ids) {
            try { expiration.expire(id); }
            catch (RuntimeException exception) { log.warn("Could not expire order {}", id, exception); }
        }
    }
}
