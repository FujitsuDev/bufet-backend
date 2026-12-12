package ru.fujitsu.cafeteria.service;

import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface CafeteriaService {
    List<Cafeteria> findAll();

    List<Cafeteria> findAllForAdmin();

    void updateActiveState(UUID sellerId, boolean newActiveState);

    void changeSeller(Long id, ChangeSellerDto dto);

    void replaceSellers(Long id, Set<UUID> sellerIds);

    void create(CreateCafeteriaDto dto);

    void update(Long id, UpdateCafeteriaDto dto);

    void deleteById(Long id);

    void deactivate(Long id);

    void removeSeller(Long id);
}
