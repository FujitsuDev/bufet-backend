package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.KeycloakClient;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.service.CafeteriaService;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CafeteriaServiceImpl implements CafeteriaService {

    CafeteriaRepository repository;
    CafeteriaMapper mapper;
    KeycloakClient keycloakClient;

    @Override
    public List<Cafeteria> findAll() {
        return repository.findAll();
    }

    @Override
    public void updateActiveState(Long id, boolean newActiveState) {
        repository.updateIsActiveById(id, newActiveState);
    }

    @Override
    public void changeSeller(Long id, ChangeSellerDto dto) {
        Cafeteria cafeteria = findById(id);

        UUID previousSellerId = cafeteria.getSellerId();
        UUID newSellerId = dto.getNewSellerId();

        if (Objects.equals(previousSellerId, newSellerId)) {
            return;
        }

        if (newSellerId != null && detachSellerFromPreviousCafeteria(newSellerId, id)) {
            repository.flush();
        }

        cafeteria.setSellerId(newSellerId);

        repository.save(cafeteria);
        repository.flush();

        if (newSellerId != null) {
            keycloakClient.setUserCafeteriaId(newSellerId, cafeteria.getId());
        }
        if (previousSellerId != null) {
            keycloakClient.setUserCafeteriaId(previousSellerId, null);
        }
    }

    private boolean detachSellerFromPreviousCafeteria(UUID sellerId, Long cafeteriaId) {
        return repository.findBySellerId(sellerId)
                .filter(previousCafeteria -> !previousCafeteria.getId().equals(cafeteriaId))
                .map(previousCafeteria -> {
                    previousCafeteria.setSellerId(null);
                    return true;
                })
                .orElse(false);
    }

    @Override
    public void create(CreateCafeteriaDto dto) {
        repository.save(mapper.create(dto));
    }

    @Override
    public void update(Long id, UpdateCafeteriaDto dto) {
        Cafeteria cafeteria = findById(id);

        mapper.update(cafeteria, dto);

        repository.save(cafeteria);
    }

    @Override
    public void deleteById(Long id) {
        repository.findById(id).ifPresent(cafeteria -> {
            UUID sellerId = cafeteria.getSellerId();

            if (sellerId != null) {
                cafeteria.setSellerId(null);

                repository.save(cafeteria);
                repository.flush();

                keycloakClient.setUserCafeteriaId(sellerId, null);
            }

            repository.delete(cafeteria);
        });
    }

    @Override
    public void deactivate(Long id) {
        Cafeteria cafeteria = findById(id);

        cafeteria.setActive(false);

        repository.save(cafeteria);
    }

    @Override
    public void removeSeller(Long id) {
        Cafeteria cafeteria = findById(id);

        UUID sellerId = cafeteria.getSellerId();

        if (sellerId == null) {
            return;
        }

        cafeteria.setSellerId(null);

        repository.save(cafeteria);
        repository.flush();

        keycloakClient.setUserCafeteriaId(sellerId, null);
    }

    private Cafeteria findById(Long id) {
        return repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
    }
}
