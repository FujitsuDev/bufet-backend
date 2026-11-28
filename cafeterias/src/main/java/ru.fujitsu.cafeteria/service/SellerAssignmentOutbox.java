package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class SellerAssignmentOutbox {
    private final JdbcTemplate jdbc;

    public void lockAssignments() {
        jdbc.queryForObject("SELECT id FROM seller_assignment_lock WHERE id = 1 FOR UPDATE", Integer.class);
    }

    public void enqueue(UUID sellerId) {
        if (sellerId != null) {
            jdbc.update("""
                    INSERT INTO seller_assignment_outbox (seller_id) VALUES (?)
                    ON CONFLICT (seller_id) DO UPDATE SET next_attempt_at = now(), attempts = 0
                    """, sellerId);
        }
    }
}
