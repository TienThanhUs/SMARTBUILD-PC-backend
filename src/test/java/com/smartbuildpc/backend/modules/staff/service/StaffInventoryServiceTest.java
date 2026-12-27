package com.smartbuildpc.backend.modules.staff.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.staff.dto.AdjustStockRequest;
import com.smartbuildpc.backend.modules.staff.dto.AdjustStockResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class StaffInventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private StaffInventoryService staffInventoryService;

    @Test
    @DisplayName("Nhập thêm hàng khi OUT_OF_STOCK tự động bật lại ACTIVE")
    void adjustStock_restockOutOfStockProduct_reactivatesProduct() {
        Product product = Product.builder()
                .id(1L).name("RTX 4070").stockQuantity(0).status(ProductStatus.OUT_OF_STOCK)
                .build();
        given(productRepository.findWithCategoryById(1L)).willReturn(Optional.of(product));
        given(productRepository.save(any(Product.class))).willAnswer(inv -> inv.getArgument(0));

        AdjustStockResponse res = staffInventoryService.adjustStock(
                1L, AdjustStockRequest.builder().change(10).reason("Nhập lô mới").build(), 2L
        );

        assertThat(res.getPreviousStock()).isZero();
        assertThat(res.getStock()).isEqualTo(10);
        assertThat(res.getStatus()).isEqualTo(ProductStatus.ACTIVE);
    }

    @Test
    @DisplayName("Giảm tồn kho về 0 tự động chuyển trạng thái OUT_OF_STOCK")
    void adjustStock_decreaseToZero_setsOutOfStock() {
        Product product = Product.builder()
                .id(1L).name("RTX 4070").stockQuantity(3).status(ProductStatus.ACTIVE)
                .build();
        given(productRepository.findWithCategoryById(1L)).willReturn(Optional.of(product));
        given(productRepository.save(any(Product.class))).willAnswer(inv -> inv.getArgument(0));

        AdjustStockResponse res = staffInventoryService.adjustStock(
                1L, AdjustStockRequest.builder().change(-3).reason("Xuất kiểm kê").build(), 2L
        );

        assertThat(res.getStock()).isZero();
        assertThat(res.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
    }

    @Test
    @DisplayName("Giảm quá tồn kho hiện tại bị BUSINESS_RULE_VIOLATION")
    void adjustStock_belowZero_throwsBusinessRuleViolation() {
        Product product = Product.builder()
                .id(1L).name("RTX 4070").stockQuantity(2).status(ProductStatus.ACTIVE)
                .build();
        given(productRepository.findWithCategoryById(1L)).willReturn(Optional.of(product));

        assertThatThrownBy(() -> staffInventoryService.adjustStock(
                1L, AdjustStockRequest.builder().change(-5).reason("Lỗi").build(), 2L
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION);
    }

    @Test
    @DisplayName("change bằng 0 bị VALIDATION_ERROR")
    void adjustStock_zeroChange_throwsValidationError() {
        assertThatThrownBy(() -> staffInventoryService.adjustStock(
                1L, AdjustStockRequest.builder().change(0).reason("Không đổi").build(), 2L
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }
}
