package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.UUID;

@Slf4j
@Configuration
@EnableScheduling
@ConditionalOnProperty(
        name = "cafeteria.seller-sync.enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class SellerAssignmentScheduler {
    private final JdbcTemplate jdbc;
    private final SellerAssignmentDelivery delivery;

    @Scheduled(fixedDelayString = "${cafeteria.seller-sync.delay-ms:5000}",
            initialDelayString = "${cafeteria.seller-sync.delay-ms:5000}")
    public void synchronize() {
        var sellers = jdbc.queryForList("""
                SELECT seller_id FROM seller_assignment_outbox
                WHERE next_attempt_at <= now() ORDER BY next_attempt_at, seller_id LIMIT 100
                """, UUID.class);
        for (UUID seller : sellers) {
            try {
                delivery.deliver(seller);
            } catch (RuntimeException exception) {
                log.warn("Could not complete seller assignment delivery for {}", seller, exception);
            }
        }
    }
}
