package ru.fujitsu.cafeteria.service.client;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.MenuStockClient;
import ru.fujitsu.cafeteria.db.repository.MenuPositionRepository;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class MenuStockClientService implements MenuStockClient {

    private final MenuPositionRepository repository;

    @Override
    public List<Position> lockPositions(Long cafeteriaId, Collection<Long> productIds, Collection<Long> positionIds) {
        if (productIds.isEmpty() && positionIds.isEmpty()) {
            return List.of();
        }

        return repository.lockPositions(cafeteriaId, List.copyOf(productIds), List.copyOf(positionIds))
                .stream()
                .map(position -> new Position(
                        position.getId(), position.getProduct().getId(), position.getProduct().getName(),
                        position.getPricePerUnit(), position.getAvailableCount()
                ))
                .toList();
    }

    @Override
    public void setAvailableCounts(Map<Long, Integer> counts) {
        counts.forEach((id, count) -> repository.getReferenceById(id).setAvailableCount(count));
    }
}
