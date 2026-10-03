package ru.fujitsu.cafeteria.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.fujitsu.cafeteria.client.CafeteriaClient;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.repository.OrderRepository;
import ru.fujitsu.cafeteria.db.specification.OrderSpecification;
import ru.fujitsu.cafeteria.dto.CafeteriaInfoDto;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.service.OrderService;
import org.springframework.data.domain.Pageable;

@Service
@Transactional
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OrderServiceImpl implements OrderService {

    CafeteriaClient cafeteriaClient;

    OrderRepository repository;

    //todo Необходимо подтягивать OrderItems

    @Override
    public Page<Order> getWithPaginationBySeller(Pageable pageable, OrderFilter filter, Long sellerId) {
        CafeteriaInfoDto cafeteriaInfo = cafeteriaClient.getInfoBySellerId(sellerId);
        return getWithPagination(pageable, filter, null, cafeteriaInfo.getId());
    }

    @Override
    public Page<Order> getWithPaginationByClient(Pageable pageable, OrderFilter filter, Long clientId) {
        return getWithPagination(pageable, filter, clientId, null);
    }

    @Override
    public Page<Order> getWithPagination(Pageable pageable, OrderFilter filter, Long clientId, Long cafeteriaId) {
        return repository.findAll(OrderSpecification.formSpecification(filter, clientId, cafeteriaId), pageable);
    }
}
