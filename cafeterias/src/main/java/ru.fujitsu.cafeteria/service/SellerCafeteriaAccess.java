package ru.fujitsu.cafeteria.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SellerCafeteriaAccess {
    private final CafeteriaRepository repository;

    @Transactional(propagation = Propagation.MANDATORY)
    public Cafeteria lockAssigned(UUID sellerId) {
        return repository.lockBySellerId(sellerId)
                .filter(cafeteria -> repository.hasSeller(cafeteria.getId(), sellerId))
                .orElseThrow(() -> new AccessDeniedException("Seller has no current cafeteria assignment"));
    }
}
