package com.smartbuildpc.backend.modules.admin.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.admin.dto.AdminCategoryRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminCouponRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminCreateUserRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductDeleteResponse;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductRequest;
import com.smartbuildpc.backend.modules.admin.dto.AdminProductResponse;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.repository.CartItemRepository;
import com.smartbuildpc.backend.modules.cart.service.CartInitializer;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.entity.DiscountType;
import com.smartbuildpc.backend.modules.coupon.repository.CouponRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.product.entity.Category;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.CategoryRepository;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.review.repository.ReviewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AdminServicesTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private ProductRepository productRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private ReviewRepository reviewRepository;
    @Mock private CouponRepository couponRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private CartInitializer cartInitializer;

    @Test
    @DisplayName("Không thể xóa danh mục còn sản phẩm")
    void deleteCategory_withProducts_throwsConflict() {
        AdminCategoryService service = new AdminCategoryService(categoryRepository, productRepository);
        given(categoryRepository.findById(1L)).willReturn(Optional.of(Category.builder().id(1L).code("CPU").build()));
        given(productRepository.existsByCategoryId(1L)).willReturn(true);

        assertThatThrownBy(() -> service.deleteCategory(1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);
    }

    @Test
    @DisplayName("Tạo danh mục trùng code bị CONFLICT_STATE")
    void createCategory_duplicateCode_throwsConflict() {
        AdminCategoryService service = new AdminCategoryService(categoryRepository, productRepository);
        given(categoryRepository.existsByCodeIgnoreCase("CPU")).willReturn(true);

        assertThatThrownBy(() -> service.createCategory(
                AdminCategoryRequest.builder().code("cpu").name("CPU").build()
        ))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);
    }

    @Test
    @DisplayName("Tạo sản phẩm tồn kho 0 tự động đặt OUT_OF_STOCK")
    void createProduct_zeroStock_setsOutOfStock() {
        AdminProductService service = new AdminProductService(
                productRepository, categoryRepository, orderItemRepository, cartItemRepository, reviewRepository
        );
        Category category = Category.builder().id(1L).code("GPU").name("Card đồ họa").build();
        given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
        given(productRepository.save(any(Product.class))).willAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        AdminProductResponse res = service.createProduct(AdminProductRequest.builder()
                .categoryId(1L)
                .name("RTX 4090")
                .price(new BigDecimal("45000000"))
                .stockQuantity(0)
                .build());

        assertThat(res.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        assertThat(res.getId()).isEqualTo(99L);
    }

    @Test
    @DisplayName("Xóa sản phẩm đã có đơn hàng sẽ soft-delete sang DISCONTINUED")
    void deleteProduct_referencedByOrder_softDeletes() {
        AdminProductService service = new AdminProductService(
                productRepository, categoryRepository, orderItemRepository, cartItemRepository, reviewRepository
        );
        Product product = Product.builder().id(5L).name("i5-13600K").status(ProductStatus.ACTIVE).build();
        given(productRepository.findWithCategoryById(5L)).willReturn(Optional.of(product));
        given(orderItemRepository.existsByProductId(5L)).willReturn(true);
        given(productRepository.save(any(Product.class))).willAnswer(inv -> inv.getArgument(0));

        AdminProductDeleteResponse res = service.deleteProduct(5L);

        assertThat(res.isSoftDeleted()).isTrue();
        assertThat(res.getStatus()).isEqualTo(ProductStatus.DISCONTINUED);
    }

    @Test
    @DisplayName("Tạo coupon phần trăm > 100% bị VALIDATION_ERROR")
    void createCoupon_percentageOver100_throwsValidationError() {
        AdminCouponService service = new AdminCouponService(couponRepository);
        Instant now = Instant.now();
        AdminCouponRequest req = AdminCouponRequest.builder()
                .code("OVER100")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("120"))
                .usageLimit(10)
                .validFrom(now)
                .validUntil(now.plus(7, ChronoUnit.DAYS))
                .build();
        given(couponRepository.existsByCodeIgnoreCase("OVER100")).willReturn(false);

        assertThatThrownBy(() -> service.createCoupon(req))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    @DisplayName("Xóa coupon đã có lượt sử dụng bị CONFLICT_STATE")
    void deleteCoupon_alreadyUsed_throwsConflict() {
        AdminCouponService service = new AdminCouponService(couponRepository);
        given(couponRepository.findById(3L)).willReturn(Optional.of(Coupon.builder().id(3L).usedCount(2).build()));

        assertThatThrownBy(() -> service.deleteCoupon(3L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);
    }

    @Test
    @DisplayName("Admin không thể tự khóa hoặc tự hạ quyền tài khoản của chính mình")
    void adminUserService_preventSelfLockAndSelfDemote() {
        AdminUserService service = new AdminUserService(userRepository, passwordEncoder, cartInitializer);
        User admin = User.builder().id(1L).role(Role.ADMIN).isActive(true).build();
        given(userRepository.findById(1L)).willReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.updateUserStatus(1L, false, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);

        assertThatThrownBy(() -> service.updateUserRole(1L, Role.STAFF, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.CONFLICT_STATE);
    }

    @Test
    @DisplayName("Tạo tài khoản CUSTOMER tự động khởi tạo giỏ hàng")
    void createUser_customer_initializesCart() {
        AdminUserService service = new AdminUserService(userRepository, passwordEncoder, cartInitializer);
        given(userRepository.existsByEmailIgnoreCase("new@smartbuildpc.vn")).willReturn(false);
        given(passwordEncoder.encode("Strong@123")).willReturn("hashed");
        given(userRepository.save(any(User.class))).willAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(50L);
            return u;
        });

        service.createUser(AdminCreateUserRequest.builder()
                .fullName("Khách Mới")
                .email("New@SmartBuildPC.vn")
                .password("Strong@123")
                .role(Role.CUSTOMER)
                .build());

        verify(cartInitializer).initializeCartForUser(any(User.class));
    }

    @Test
    @DisplayName("Cập nhật sản phẩm với ACTIVE nhưng stockQuantity = 0 tự đồng bộ sang OUT_OF_STOCK")
    void updateProduct_activeWithZeroStock_normalizesToOutOfStock() {
        AdminProductService service = new AdminProductService(
                productRepository, categoryRepository, orderItemRepository, cartItemRepository, reviewRepository
        );
        Category category = Category.builder().id(1L).code("CPU").name("Vi xử lý").build();
        Product existing = Product.builder()
                .id(10L).category(category).name("Old").price(new BigDecimal("1000000"))
                .stockQuantity(5).status(ProductStatus.ACTIVE).build();
        given(productRepository.findWithCategoryById(10L)).willReturn(Optional.of(existing));
        given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
        given(productRepository.save(any(Product.class))).willAnswer(inv -> inv.getArgument(0));

        AdminProductResponse res = service.updateProduct(10L, AdminProductRequest.builder()
                .categoryId(1L)
                .name("New")
                .price(new BigDecimal("1500000"))
                .stockQuantity(0)
                .status(ProductStatus.ACTIVE)
                .build());

        assertThat(res.getStatus()).isEqualTo(ProductStatus.OUT_OF_STOCK);
        assertThat(res.getStockQuantity()).isZero();
    }
}
