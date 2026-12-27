package com.smartbuildpc.backend.modules.admin.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.admin.dto.AdminCategoryRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminCategoryResponse;
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminCategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<AdminCategoryResponse> getAllCategories() {
        Map<Long, Long> counts = productRepository.countProductsByCategory().stream()
                .collect(Collectors.toMap(
                        ProductRepository.CategoryProductCountProjection::getCategoryId,
                        ProductRepository.CategoryProductCountProjection::getProductCount
                ));

        return categoryRepository.findAll(Sort.by("id").ascending()).stream()
                .map(c -> AdminCategoryResponse.from(c, counts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminCategoryResponse getCategoryById(Long id) {
        Category category = findOrThrow(id);
        long count = productRepository.countProductsByCategory().stream()
                .filter(p -> p.getCategoryId().equals(id))
                .mapToLong(ProductRepository.CategoryProductCountProjection::getProductCount)
                .findFirst()
                .orElse(0L);
        return AdminCategoryResponse.from(category, count);
    }

    @Transactional
    public AdminCategoryResponse createCategory(AdminCategoryRequest request) {
        String code = normalizeCode(request.getCode());
        if (categoryRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Mã danh mục đã tồn tại: " + code
            );
        }

        Category category = Category.builder()
                .code(code)
                .name(request.getName().trim())
                .description(normalizeText(request.getDescription()))
                .build();

        return AdminCategoryResponse.from(categoryRepository.save(category), 0L);
    }

    @Transactional
    public AdminCategoryResponse updateCategory(Long id, AdminCategoryRequest request) {
        Category category = findOrThrow(id);
        String code = normalizeCode(request.getCode());

        if (categoryRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Mã danh mục đã tồn tại: " + code
            );
        }

        category.setCode(code);
        category.setName(request.getName().trim());
        category.setDescription(normalizeText(request.getDescription()));

        Category saved = categoryRepository.save(category);
        long count = productRepository.countProductsByCategory().stream()
                .filter(p -> p.getCategoryId().equals(id))
                .mapToLong(ProductRepository.CategoryProductCountProjection::getProductCount)
                .findFirst()
                .orElse(0L);
        return AdminCategoryResponse.from(saved, count);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = findOrThrow(id);
        if (productRepository.existsByCategoryId(id)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Không thể xóa danh mục đang chứa sản phẩm"
            );
        }
        categoryRepository.delete(category);
    }

    private Category findOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy danh mục với id: " + id
                ));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
