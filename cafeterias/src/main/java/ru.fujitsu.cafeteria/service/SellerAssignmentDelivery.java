package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class SellerAssignmentDelivery {
    private final SellerAssignmentOutbox outbox;
    private final JdbcTemplate jdbc;
    private final CafeteriaRepository cafeterias;
    private final KeycloakClient keycloak;
    private final UserService users;

    @Transactional
    public void deliver(UUID sellerId) {
        outbox.lockAssignments();
        Integer pending = jdbc.queryForObject("""
                SELECT count(*) FROM seller_assignment_outbox
                WHERE seller_id = ? AND next_attempt_at <= now()
                """, Integer.class, sellerId);
        if (pending == null || pending == 0) {
            return;
        }
        // Resolve current state, so retries can never replay an obsolete assignment.
        Long cafeteriaId = cafeterias.findBySellerId(sellerId).map(Cafeteria::getId).orElse(null);
        users.lockAccount(sellerId); // Serialize Keycloak attribute changes with account updates.
        try {
            keycloak.setUserCafeteriaId(sellerId, cafeteriaId);
        } catch (RuntimeException exception) {
            jdbc.update("""
                    UPDATE seller_assignment_outbox
                    SET attempts = attempts + 1, next_attempt_at = now() + interval '30 seconds'
                    WHERE seller_id = ?
                    """, sellerId);
            log.warn("Seller assignment synchronization failed for {}; retry scheduled", sellerId, exception);
            return;
        }
        // A crash or commit failure after the external update leaves an idempotent retry.
        jdbc.update("DELETE FROM seller_assignment_outbox WHERE seller_id = ?", sellerId);
    }
}
