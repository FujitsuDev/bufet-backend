package ru.fujitsu.cafeteria.guard;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Component;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OrderAccessGuard {

    OrderRepository repository;

    public void checkOwnership(Long orderId, UUID clientId) {
        if (!repository.existsByIdAndClientId(orderId, clientId)) {
            throw new EntityNotFoundException();
        }
    }

    public void checkOrderCafeteria(Long orderId, Long cafeteriaId) {
        if (!repository.existsByIdAndCafeteriaId(orderId, cafeteriaId)) {
            throw new EntityNotFoundException();
        }
    }

}
