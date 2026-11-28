package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.service.CafeteriaService;
import ru.fujitsu.cafeteria.service.SellerAssignmentOutbox;
import ru.fujitsu.cafeteria.service.SellerCafeteriaAccess;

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
    SellerAssignmentOutbox outbox;
    SellerCafeteriaAccess sellerAccess;

    @Override
    public List<Cafeteria> findAll() {
        return repository.findAllByIsActiveTrue();
    }

    @Override
    public void updateActiveState(UUID sellerId, boolean newActiveState) {
        sellerAccess.lockAssigned(sellerId).setActive(newActiveState);
    }

    @Override
    public void changeSeller(Long id, ChangeSellerDto dto) {
        outbox.lockAssignments();
        Cafeteria cafeteria = lockById(id);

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

        outbox.enqueue(newSellerId);
        outbox.enqueue(previousSellerId);
    }

    private boolean detachSellerFromPreviousCafeteria(UUID sellerId, Long cafeteriaId) {
        return repository.lockBySellerId(sellerId)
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
        Cafeteria cafeteria = lockById(id);

        mapper.update(cafeteria, dto);

        repository.save(cafeteria);
    }

    @Override
    public void deleteById(Long id) {
        outbox.lockAssignments();
        Cafeteria cafeteria = lockById(id);
        if (repository.hasActiveReservations(id)) {
            throw new DataIntegrityViolationException("Cafeteria has active reservations");
        }
        UUID sellerId = cafeteria.getSellerId();
        repository.delete(cafeteria);
        repository.flush();
        if (sellerId != null) {
            outbox.enqueue(sellerId);
        }
    }

    @Override
    public void deactivate(Long id) {
        Cafeteria cafeteria = lockById(id);

        cafeteria.setActive(false);

        repository.save(cafeteria);
    }

    @Override
    public void removeSeller(Long id) {
        outbox.lockAssignments();
        Cafeteria cafeteria = lockById(id);

        UUID sellerId = cafeteria.getSellerId();

        if (sellerId == null) {
            return;
        }

        cafeteria.setSellerId(null);

        repository.save(cafeteria);
        repository.flush();

        outbox.enqueue(sellerId);
    }

    private Cafeteria lockById(Long id) {
        return repository.lockById(id)
                .orElseThrow(EntityNotFoundException::new);
    }
}
