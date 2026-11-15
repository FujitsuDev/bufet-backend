package ru.fujitsu.cafeteria.client;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface MenuStockClient {

    // The locks must be held until the caller's transaction completes.
    List<Position> lockPositions(Long cafeteriaId, Collection<Long> productIds, Collection<Long> positionIds);

    void setAvailableCounts(Map<Long, Integer> counts);

    record Position(Long id, Long productId, String productName, BigDecimal pricePerUnit, int availableCount) {
    }
}
