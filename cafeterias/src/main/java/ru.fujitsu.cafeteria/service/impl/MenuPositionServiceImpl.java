package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.db.repository.MenuPositionRepository;
import ru.fujitsu.cafeteria.db.repository.ProductRepository;
import ru.fujitsu.cafeteria.db.specification.MenuPositionSpecification;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.CreateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.cafeteria.menuposition.UpdateMenuPositionDto;
import ru.fujitsu.cafeteria.dto.filter.MenuPositionFilter;
import ru.fujitsu.cafeteria.mapper.MenuPositionMapper;
import ru.fujitsu.cafeteria.service.MenuPositionService;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class MenuPositionServiceImpl implements MenuPositionService {

    CafeteriaRepository cafeteriaRepository;

    ProductRepository productRepository;

    MenuPositionRepository repository;
    MenuPositionMapper mapper;

    @Override
    public Page<MenuPosition> findAll(Long cafeteriaId, Pageable page, MenuPositionFilter filter) {
        return repository.findAll(MenuPositionSpecification.formSpecification(cafeteriaId, filter), page);
    }

    @Override
    public void update(Long menuPositionId, Long cafeteriaId, UpdateMenuPositionDto dto) {
        MenuPosition menuPosition = repository.findByIdAndCafeteriaId(menuPositionId, cafeteriaId)
                .orElseThrow(EntityNotFoundException::new);

        mapper.update(menuPosition, dto);

        repository.save(menuPosition);
    }

    @Override
    public void delete(Long menuPositionId, Long cafeteriaId) {
        repository.deleteByIdAndCafeteriaId(menuPositionId, cafeteriaId);
    }

    @Override
    public void create(Long cafeteriaId, CreateMenuPositionDto dto) {
        Cafeteria cafeteria = cafeteriaRepository.getReferenceById(cafeteriaId);

        Product product = productRepository.getReferenceById(dto.getProductId());

        MenuPosition position = mapper.create(cafeteria, product, dto);

        repository.save(position);
    }
}
