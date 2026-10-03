package ru.fujitsu.cafeteria.db.specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.experimental.UtilityClass;
import org.springframework.data.jpa.domain.Specification;
import ru.fujitsu.cafeteria.db.Order;
import ru.fujitsu.cafeteria.dto.filter.OrderFilter;
import ru.fujitsu.cafeteria.enumiration.OrderStatus;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;

@UtilityClass
public class OrderSpecification {

    public static Specification<Order> formSpecification(OrderFilter filter, Long clientId, Long cafeteriaId) {
        return ((root, query, criteriaBuilder) -> {
            return criteriaBuilder.and(
                    formPredicates(
                            root,
                            query,
                            criteriaBuilder,
                            filter,
                            clientId,
                            cafeteriaId
                    )
            );
        });
    }

    private static List<Predicate> formPredicates(
            Root<Order> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            OrderFilter filter,
            Long clientId,
            Long cafeteriaId
    ) {
        List<Predicate> predicates = new LinkedList<>();

        formClientIdPredicate(root, query, criteriaBuilder, clientId, predicates);

        formCafeteriaIdPredicate(root, query, criteriaBuilder, cafeteriaId, predicates);

        formPickupTimePredicate(root, query, criteriaBuilder, filter, predicates);

        formStatusPredicate(root, query, criteriaBuilder, filter, predicates);

        formQueryPredicate(root, query, criteriaBuilder, filter, predicates);

        return predicates;
    }

    private static void formQueryPredicate(Root<Order> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder, OrderFilter filter, List<Predicate> predicates) {
        String filterQuery = filter.getQuery();
        if (filterQuery != null) {
            String pattern = getPattern(filterQuery);

            //todo Подумать над фильтрацией по тексту
        }
    }

    private String getPattern(String query) {
        return String.join("", "%", query, "%");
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
        else {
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
            Long clientId,
            List<Predicate> predicates
    ) {
        if (clientId != null) {
            predicates.add(criteriaBuilder.equal(root.get(Order.Fields.clientId), clientId));
        }
    }

}
