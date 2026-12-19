package com.smartbuildpc.backend.modules.product.specification;

import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ProductSpecification {

    private ProductSpecification() {
    }

    public static Specification<Product> filterBy(
            String category,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String socket,
            String keyword
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Chỉ hiển thị sản phẩm chưa ngừng kinh doanh (theo PLAN.md Mục 4.2.1)
            predicates.add(cb.notEqual(root.get("status"), ProductStatus.INACTIVE));

            if (category != null && !category.trim().isEmpty() && !"ALL".equalsIgnoreCase(category.trim())) {
                String normalizedCat = category.trim().toUpperCase(Locale.ROOT);
                predicates.add(cb.equal(cb.upper(root.get("category").get("code")), normalizedCat));
            }

            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            if (socket != null && !socket.trim().isEmpty()) {
                String normalizedSocket = socket.trim().toUpperCase(Locale.ROOT);
                predicates.add(cb.equal(
                        cb.upper(cb.function(
                                "jsonb_extract_path_text",
                                String.class,
                                root.get("specs"),
                                cb.literal("socket")
                        )),
                        normalizedSocket
                ));
            }

            if (keyword != null && !keyword.trim().isEmpty()) {
                String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("brand"), "")), pattern)
                ));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
