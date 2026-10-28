package ru.fujitsu.cafeteria.db.specification;

import jakarta.persistence.criteria.*;
import lombok.experimental.UtilityClass;
import org.springframework.data.jpa.domain.Specification;
import ru.fujitsu.cafeteria.db.Cafeteria;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.db.MenuPosition;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.filter.MenuPositionFilter;
import ru.fujitsu.cafeteria.util.QueryUtils;

import java.util.LinkedList;
import java.util.List;
import java.util.Set;

@UtilityClass
public class MenuPositionSpecification {

    public Specification<MenuPosition> formSpecification(Long cafeteriaId, MenuPositionFilter filter) {
        return (root, query, criteriaBuilder) -> {
            return criteriaBuilder.and(
                    formPredicates(
                            root,
                            query,
                            criteriaBuilder,
                            cafeteriaId,
                            filter
                    )
            );
        };
    }

    private List<Predicate> formPredicates(
            Root<MenuPosition> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            Long cafeteriaId,
            MenuPositionFilter filter
    ) {
        List<Predicate> predicates = new LinkedList<>();

        formCafeteriaIdPredicate(root, query, criteriaBuilder, cafeteriaId, predicates);

        if (!QueryUtils.isCountQuery(query.getResultType())) {
            Fetch<MenuPosition, Product> productFetch = root.fetch(MenuPosition.Fields.product);
        }

        Join<MenuPosition, Product> productJoin = root.join(MenuPosition.Fields.product);

        formQueryPredicate(root, query, criteriaBuilder, filter, predicates, productJoin);

        formCategoryPredicate(root, query, criteriaBuilder, filter, predicates, productJoin);

        return predicates;
    }

    private void formCafeteriaIdPredicate(
            Root<MenuPosition> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            Long cafeteriaId,
            List<Predicate> predicates
    ) {
        predicates.add(
                criteriaBuilder.equal(root.get(MenuPosition.Fields.cafeteria).get(Cafeteria.Fields.id), cafeteriaId)
        );
    }

    private void formQueryPredicate(
            Root<MenuPosition> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            MenuPositionFilter filter,
            List<Predicate> predicates,
            Join<MenuPosition, Product> productJoin
    ) {
        String filterQuery = filter.getQuery();
        if (filterQuery != null) {
            String pattern = QueryUtils.formPattern(filterQuery);

            predicates.add(
                    criteriaBuilder.like(productJoin.get(Product.Fields.name), pattern)
            );
        }
    }

    private void formCategoryPredicate(
            Root<MenuPosition> root,
            CriteriaQuery<?> query,
            CriteriaBuilder criteriaBuilder,
            MenuPositionFilter filter,
            List<Predicate> predicates,
            Join<MenuPosition, Product> productJoin
    ) {
        Set<Long> categoryIds = filter.getCategoryIds();
        if(categoryIds != null && !categoryIds.isEmpty()) {
            predicates.add(
                    productJoin.get(Product.Fields.category).get(Category.Fields.id).in(categoryIds)
            );
        }
    }
}
