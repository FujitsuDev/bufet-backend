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
import ru.fujitsu.cafeteria.service.SellerShiftService;

import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class CafeteriaClientService implements CafeteriaClient {

    CafeteriaRepository repository;
    CafeteriaMapper mapper;
    SellerShiftService shifts;

    @Override
    public CafeteriaShareDto getInfoBySellerId(UUID sellerId) {
        Cafeteria cafeteria = repository.findBySellerId(sellerId)
                .orElseThrow(EntityNotFoundException::new);

        return mapper.toInfoDto(cafeteria);
    }

    @Override
    public CafeteriaShareDto getInfoById(Long id) {
        var cafeteria = repository.lockById(id).orElseThrow(EntityNotFoundException::new);
        var info = mapper.toInfoDto(cafeteria);
        info.setActive(shifts.acceptingUntil(cafeteria) != null);
        return info;
    }

    @Override
    public boolean hasSellerAccess(Long cafeteriaId, UUID sellerId) {
        return repository.lockById(cafeteriaId).isPresent()
                && repository.hasSeller(cafeteriaId, sellerId);
    }
}
