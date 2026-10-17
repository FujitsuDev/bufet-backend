package ru.fujitsu.cafeteria.service.client;

import jakarta.persistence.EntityNotFoundException;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.CafeteriaClient;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.repository.CafeteriaRepository;
import ru.fujitsu.cafeteria.dto.CafeteriaInfoDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CafeteriaClientService implements CafeteriaClient {

    CafeteriaRepository repository;
    CafeteriaMapper mapper;

    @Override
    public CafeteriaInfoDto getInfoBySellerId(Long sellerId) {
        Cafeteria cafeteria = repository.findBySellerId(sellerId)
                .orElseThrow(EntityNotFoundException::new);

        return mapper.toInfoDto(cafeteria);
    }

    @Override
    public CafeteriaInfoDto getInfoById(Long id) {
        return mapper.toInfoDto(
                repository.findById(id).orElseThrow(EntityNotFoundException::new)
        );
    }
}
