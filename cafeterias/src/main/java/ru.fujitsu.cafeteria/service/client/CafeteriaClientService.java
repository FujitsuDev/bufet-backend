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
import ru.fujitsu.cafeteria.dto.share.CafeteriaShareDto;
import ru.fujitsu.cafeteria.mapper.CafeteriaMapper;

import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CafeteriaClientService implements CafeteriaClient {

    CafeteriaRepository repository;
    CafeteriaMapper mapper;

    @Override
    public CafeteriaShareDto getInfoBySellerId(UUID sellerId) {
        Cafeteria cafeteria = repository.findBySellerId(sellerId)
                .orElseThrow(EntityNotFoundException::new);

        return mapper.toInfoDto(cafeteria);
    }

    @Override
    public CafeteriaShareDto getInfoById(Long id) {
        return mapper.toInfoDto(
                repository.findById(id).orElseThrow(EntityNotFoundException::new)
        );
    }

    @Override
    public boolean hasSellerAccess(Long cafeteriaId, UUID sellerId) {
        return repository.lockById(cafeteriaId).isPresent()
                && repository.hasSeller(cafeteriaId, sellerId);
    }
}
