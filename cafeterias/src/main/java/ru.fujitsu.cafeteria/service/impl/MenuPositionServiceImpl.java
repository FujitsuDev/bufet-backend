package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.db.repository.MenuPositionRepository;
import ru.fujitsu.cafeteria.db.repository.ProductRepository;
import ru.fujitsu.cafeteria.db.specification.MenuPositionSpecification;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.filter.MenuPositionFilter;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;
import ru.fujitsu.cafeteria.service.MenuPositionService;
import ru.fujitsu.cafeteria.service.SellerCafeteriaAccess;

import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Validated
public class MenuPositionServiceImpl implements MenuPositionService {

    ProductRepository productRepository;

    MenuPositionRepository repository;
    MenuPositionMapper mapper;
    SellerCafeteriaAccess sellerAccess;

    @Override
    public Page<MenuPosition> findAll(Long cafeteriaId, Pageable page, MenuPositionFilter filter) {
        return repository.findAll(MenuPositionSpecification.formSpecification(cafeteriaId, filter), page);
    }

    @Override
    public void update(Long menuPositionId, UUID sellerId, UpdateMenuPositionDto dto) {
        Long cafeteriaId = sellerAccess.lockAssigned(sellerId).getId();
        MenuPosition menuPosition = repository.findByIdAndCafeteriaId(menuPositionId, cafeteriaId)
                .orElseThrow(EntityNotFoundException::new);

        if (dto.getExpectedVersion() != null && !dto.getExpectedVersion().equals(menuPosition.getVersion())) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Menu position changed; reload before editing");
        }
        mapper.update(menuPosition, dto);

        repository.save(menuPosition);
    }

    @Override
    public void delete(Long menuPositionId, UUID sellerId) {
        Long cafeteriaId = sellerAccess.lockAssigned(sellerId).getId();
        MenuPosition position = repository.findByIdAndCafeteriaId(menuPositionId, cafeteriaId)
                .orElseThrow(EntityNotFoundException::new);
        if (repository.hasActiveReservations(menuPositionId)) {
            throw new DataIntegrityViolationException("Menu position has active reservations");
        }
        repository.delete(position);
    }

    @Override
    public void create(UUID sellerId, CreateMenuPositionDto dto) {
        Cafeteria cafeteria = sellerAccess.lockAssigned(sellerId);

        Product product = productRepository.findById(dto.getProductId()).orElseThrow(EntityNotFoundException::new);

        MenuPosition position = mapper.create(cafeteria, product, dto);

        repository.save(position);
    }
}
