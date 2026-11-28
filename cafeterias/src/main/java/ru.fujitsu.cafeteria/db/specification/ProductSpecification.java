package ru.fujitsu.cafeteria.db.specification;

import jakarta.persistence.criteria.*;
import lombok.experimental.UtilityClass;
import org.springframework.data.jpa.domain.Specification;
import ru.fujitsu.cafeteria.db.Category;
import ru.fujitsu.cafeteria.db.Product;
import ru.fujitsu.cafeteria.dto.product.ProductFilter;
import ru.fujitsu.cafeteria.util.QueryUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@UtilityClass
public class ProductSpecification {

    public Specification<Product> formSpecification(ProductFilter filter) {
        return ((root, query, criteriaBuilder) -> criteriaBuilder.and(
           formPredicates(
                   root,
                   query,
                   criteriaBuilder,
                   filter
           )
        ));
    }

    private static List<Predicate> formPredicates(Root<Product> root,
                                                  CriteriaQuery<?> query,
                                                  CriteriaBuilder criteriaBuilder,
                                                  ProductFilter filter
    ) {
        List<Predicate> predicates = new ArrayList<>();

        if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
            root.fetch(Product.Fields.category);
        }

        formCategoriesIdsPredicate(root, query, criteriaBuilder, filter.getCategoriesIds(), predicates);

        formNamePredicate(root, query, criteriaBuilder, filter.getName(), predicates);

        return predicates;
    }

    private static void formNamePredicate(Root<Product> root,
                                          CriteriaQuery<?> query,
                                          CriteriaBuilder criteriaBuilder,
                                          String name,
                                          List<Predicate> predicates
    ) {
        if (name != null && !name.isEmpty()) {
            predicates.add(criteriaBuilder.like(root.get(Product.Fields.name), QueryUtils.formPattern(name)));
        }
    }

    private static void formCategoriesIdsPredicate(Root<Product> root,
                                                   CriteriaQuery<?> query,
                                                   CriteriaBuilder criteriaBuilder,
                                                   Set<Long> categoriesIds,
                                                   List<Predicate> predicates
    ) {
        if (categoriesIds != null && !categoriesIds.isEmpty()) {
            Path<Category> categoryPath = root.get(Product.Fields.category);

            predicates.add(categoryPath.get(Category.Fields.id).in(categoriesIds));
        }
    }

}
