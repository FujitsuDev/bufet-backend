package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.enumiration.Role;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.service.CafeteriaService;
import ru.fujitsu.cafeteria.service.SellerAssignmentOutbox;
import ru.fujitsu.cafeteria.service.SellerCafeteriaAccess;
import ru.fujitsu.cafeteria.service.UserService;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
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
    UserService users;

    @Override
    public List<Cafeteria> findAll() {
        return repository.findAll(Sort.by("id"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cafeteria> findAllForAdmin() {
        return repository.findAllByOrderByTitleAscIdAsc();
    }

    @Override
    public void updateActiveState(UUID sellerId, boolean newActiveState) {
        sellerAccess.lockAssigned(sellerId).setActive(newActiveState);
    }

    @Override
    public void changeSeller(Long id, ChangeSellerDto dto) {
        outbox.lockAssignments();
        Cafeteria cafeteria = lockById(id);
        requireSingleSeller(cafeteria);
        UUID sellerId = dto.getNewSellerId();
        updateSellers(cafeteria, sellerId == null ? Set.of() : Set.of(sellerId));
    }

    @Override
    public void replaceSellers(Long id, Set<UUID> sellerIds) {
        outbox.lockAssignments();
        updateSellers(lockById(id), sellerIds);
    }

    private void updateSellers(Cafeteria cafeteria, Set<UUID> sellerIds) {
        var existing = cafeteria.getSellerIds();
        var added = new TreeSet<>(sellerIds);
        added.removeAll(existing);
        var removed = new HashSet<>(existing);
        removed.removeAll(sellerIds);
        if (added.isEmpty() && removed.isEmpty()) {
            return;
        }

        for (UUID sellerId : added) {
            users.lockAccount(sellerId)
                    .filter(user -> user.isEnabled() && user.getRole() == Role.SELLER)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Продавец недоступен для назначения"));
        }

        boolean moved = false;
        for (UUID sellerId : added) {
            var previous = repository.lockBySellerId(sellerId);
            if (previous.isPresent()) {
                moved |= previous.get().getSellerIds().remove(sellerId);
            }
        }
        if (moved) {
            repository.flush();
        }
        existing.removeAll(removed);
        existing.addAll(added);
        repository.flush();
        added.forEach(outbox::enqueue);
        removed.forEach(outbox::enqueue);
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
        var sellerIds = Set.copyOf(cafeteria.getSellerIds());
        repository.delete(cafeteria);
        repository.flush();
        sellerIds.forEach(outbox::enqueue);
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
        requireSingleSeller(cafeteria);
        updateSellers(cafeteria, Set.of());
    }

    private void requireSingleSeller(Cafeteria cafeteria) {
        if (cafeteria.getSellerIds().size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Используйте изменение списка продавцов");
        }
    }

    private Cafeteria lockById(Long id) {
        return repository.lockById(id)
                .orElseThrow(EntityNotFoundException::new);
    }
}
