package ru.fujitsu.cafeteria.client;

import ru.fujitsu.cafeteria.dto.share.CafeteriaShareDto;

import java.util.UUID;

public interface CafeteriaClient {
    CafeteriaShareDto getInfoBySellerId(UUID sellerId);

    CafeteriaShareDto getInfoById(Long id);

    boolean hasSellerAccess(Long cafeteriaId, UUID sellerId);
}
