package ru.fujitsu.cafeteria.db.specification;

import org.springframework.http.HttpStatus;
import ru.fujitsu.cafeteria.exception.OrderRequestException;
import jakarta.persistence.criteria.*;
import lombok.experimental.UtilityClass;
import org.springframework.data.jpa.domain.Specification;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.db.OrderItem;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;
import ru.fujitsu.cafeteria.util.QueryUtils;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.UUID;

@UtilityClass
public class OrderSpecification {

    public static Specification<Order> formSpecification(OrderFilter filter, UUID clientId, Long cafeteriaId) {
        return ((root, query, criteriaBuilder) -> criteriaBuilder.and(
                formPredicates(
                            root,
                            query,
                            criteriaBuilder,
                            filter,
                            clientId,
                            cafeteriaId
                )
            )
        );
    }

    private static List<Predicate> formPredicates(
            Root<Order> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            OrderFilter filter,
            UUID clientId,
            Long cafeteriaId
    ) {
        List<Predicate> predicates = new LinkedList<>();

        if (!QueryUtils.isCountQuery(query.getResultType())) {
            root.fetch(Order.Fields.items, JoinType.LEFT);
        }

        Join<Order, OrderItem> orderItemsJoin = filter.getQuery() == null ? null : root.join(Order.Fields.items);

        query.distinct(true);

        formClientIdPredicate(root, query, criteriaBuilder, clientId, predicates);

        formCafeteriaIdPredicate(root, query, criteriaBuilder, cafeteriaId, predicates);

        formPickupTimePredicate(root, query, criteriaBuilder, filter, predicates);

        formStatusPredicate(root, query, criteriaBuilder, filter, predicates);

        formQueryPredicate(orderItemsJoin, query, criteriaBuilder, filter, predicates);

        return predicates;
    }

    private static void formQueryPredicate(Join<Order, OrderItem> orderItemsJoin,
                                           CriteriaQuery<?> query,
                                           CriteriaBuilder criteriaBuilder,
                                           OrderFilter filter,
                                           List<Predicate> predicates) {
        String filterQuery = filter.getQuery();
        if (filterQuery != null) {
            predicates.add(
                    criteriaBuilder.like(orderItemsJoin.get(OrderItem.Fields.productName), QueryUtils.formPattern(filterQuery))
            );
        }
    }

    private static void formStatusPredicate(Root<Order> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder, OrderFilter filter, List<Predicate> predicates) {
        OrderStatus status = filter.getStatus();

        if (status != null) {
            predicates.add(criteriaBuilder.equal(root.get(Order.Fields.status), status));
        }
    }

    private static void formPickupTimePredicate(
            Root<Order> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            OrderFilter filter,
            List<Predicate> predicates
    ) {
        LocalDateTime pickupTimeFrom = filter.getPickupTimeFrom();
        LocalDateTime pickupTimeTo = filter.getPickupTimeTo();

        if (pickupTimeFrom != null && pickupTimeTo == null) {
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get(Order.Fields.pickupTime), pickupTimeFrom));
        }
        else if (pickupTimeFrom == null && pickupTimeTo != null) {
            predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get(Order.Fields.pickupTime), pickupTimeTo));
        }
        else if (pickupTimeFrom != null && pickupTimeTo != null) {
            if (pickupTimeFrom.isAfter(pickupTimeTo)) {
                throw new OrderRequestException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Invalid pickup time range");
            }
            predicates.add(criteriaBuilder.between(root.get(Order.Fields.pickupTime), pickupTimeFrom, pickupTimeTo));
        }
    }

    private static void formCafeteriaIdPredicate(
            Root<Order> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            Long cafeteriaId,
            List<Predicate> predicates
    ) {
        if (cafeteriaId != null) {
            predicates.add(criteriaBuilder.equal(root.get(Order.Fields.cafeteriaId), cafeteriaId));
        }
    }

    private static void formClientIdPredicate(
            Root<Order> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            UUID clientId,
            List<Predicate> predicates
    ) {
        if (clientId != null) {
            predicates.add(criteriaBuilder.equal(root.get(Order.Fields.clientId), clientId));
        }
    }

}
