package ru.fujitsu.cafeteria.service.client;

import ru.fujitsu.cafeteria.client.ProductClient;
import ru.fujitsu.cafeteria.db.repository.ProductRepository;
import ru.fujitsu.cafeteria.dto.share.ProductShareDto;
import ru.fujitsu.cafeteria.mapper.ProductMapper;

import java.util.List;

public class ProductClientService implements ProductClient {

    ProductRepository repository;
    ProductMapper mapper;

    @Override
    public List<ProductShareDto> getInfoByIds(List<Long> ids) {
        return mapper.toInfoDtos(repository.findAllByIdWithCategory(ids));
    }
}
