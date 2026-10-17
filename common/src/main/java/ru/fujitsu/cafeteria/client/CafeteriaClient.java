package ru.fujitsu.cafeteria.client;

import ru.fujitsu.cafeteria.dto.share.CafeteriaShareDto;

public interface CafeteriaClient {
    CafeteriaShareDto getInfoBySellerId(Long sellerId);

    CafeteriaShareDto getInfoById(Long id);
}
