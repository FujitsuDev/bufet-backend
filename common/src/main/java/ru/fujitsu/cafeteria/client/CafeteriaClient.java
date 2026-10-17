package ru.fujitsu.cafeteria.client;

import ru.fujitsu.cafeteria.dto.CafeteriaInfoDto;

public interface CafeteriaClient {
    CafeteriaInfoDto getInfoBySellerId(Long sellerId);

    CafeteriaInfoDto getInfoById(Long id);
}
