package ru.fujitsu.cafeteria.service.impl;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.cafeteria.ChangeSellerDto;
import ru.fujitsu.cafeteria.dto.cafeteria.CreateCafeteriaDto;
import ru.fujitsu.cafeteria.dto.cafeteria.UpdateCafeteriaDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;
import ru.fujitsu.cafeteria.service.CafeteriaService;

import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CafeteriaServiceImpl implements CafeteriaService {

    CafeteriaRepository repository;
    CafeteriaMapper mapper;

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

        cafeteria.setSellerId(dto.getNewSellerId());

        repository.save(cafeteria);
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
        repository.deleteById(id);
    }

    @Override
    public void deactivate(Long id) {
        Cafeteria cafeteria = findById(id);

        cafeteria.setActive(false);

        repository.save(cafeteria);
    }

    private Cafeteria findById(Long id) {
        return repository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
    }
}
