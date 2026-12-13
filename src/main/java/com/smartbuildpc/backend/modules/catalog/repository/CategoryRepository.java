package com.smartbuildpc.backend.modules.catalog.repository;

import com.smartbuildpc.backend.modules.catalog.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByCodeIgnoreCase(String code);

    List<Category> findAllByOrderByIdAsc();
}
