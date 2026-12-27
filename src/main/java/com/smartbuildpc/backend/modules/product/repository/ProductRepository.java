package com.smartbuildpc.backend.modules.product.repository;

import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    interface CategoryProductCountProjection {
        Long getCategoryId();
        Long getProductCount();
    }

    @EntityGraph(attributePaths = "category")
    Optional<Product> findWithCategoryById(Long id);

    @EntityGraph(attributePaths = "category")
    List<Product> findAllWithCategoryByIdIn(List<Long> ids);

    @EntityGraph(attributePaths = "category")
    @Query("SELECT p FROM Product p WHERE p.status = com.smartbuildpc.backend.modules.product.entity.ProductStatus.ACTIVE AND p.stockQuantity > 0 ORDER BY p.price ASC")
    List<Product> findAllActiveInStockWithCategory();

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    boolean existsByCategoryId(Long categoryId);

    @Query("""
            SELECT p.category.id AS categoryId, COUNT(p.id) AS productCount
            FROM Product p
            GROUP BY p.category.id
            """)
    List<CategoryProductCountProjection> countProductsByCategory();

    long countByStatusNot(ProductStatus status);

    @Query("SELECT COUNT(p.id) FROM Product p WHERE p.status IN :statuses AND p.stockQuantity <= :threshold")
    long countLowStockByStatuses(@Param("statuses") Collection<ProductStatus> statuses, @Param("threshold") int threshold);
}
