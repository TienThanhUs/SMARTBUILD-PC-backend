package com.smartbuildpc.backend.modules.order.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.entity.Address;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.entity.Cart;
import com.smartbuildpc.backend.modules.cart.entity.CartItem;
import com.smartbuildpc.backend.modules.cart.repository.CartItemRepository;
import com.smartbuildpc.backend.modules.cart.repository.CartRepository;
import com.smartbuildpc.backend.modules.coupon.dto.CouponValidationResult;
import com.smartbuildpc.backend.modules.coupon.entity.Coupon;
import com.smartbuildpc.backend.modules.coupon.service.CouponService;
import com.smartbuildpc.backend.modules.order.dto.CheckoutRequest;
import com.smartbuildpc.backend.modules.order.dto.CheckoutResponse;
import com.smartbuildpc.backend.modules.order.dto.OrderItemResponse;
import com.smartbuildpc.backend.modules.order.entity.*;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import com.smartbuildpc.backend.modules.payment.dto.CreateVnPayResponse;
import com.smartbuildpc.backend.modules.payment.service.PaymentService;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;
    private final PaymentService paymentService;

    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest request, String rawIdempotencyKey, String clientIp) {
        String idempotencyKey = (rawIdempotencyKey != null && !rawIdempotencyKey.isBlank())
                ? rawIdempotencyKey.trim()
                : null;

        if (idempotencyKey != null) {
            if (idempotencyKey.length() > 100) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Idempotency-Key tối đa 100 ký tự");
            }
            Optional<Order> existing = orderRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey);
            if (existing.isPresent()) {
                return toResponse(existing.get(), null, null);
            }
        }

        PaymentMethod method = request.getPaymentMethod() != null ? request.getPaymentMethod() : PaymentMethod.COD;
        if (method != PaymentMethod.COD && method != PaymentMethod.VNPAY) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Chỉ hỗ trợ phương thức thanh toán COD hoặc VNPAY");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));

        Address address = addressRepository.findByIdAndUserId(request.getAddressId(), userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.FORBIDDEN,
                        "Địa chỉ giao hàng không tồn tại hoặc không thuộc tài khoản của bạn"
                ));

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Giỏ hàng đang trống"));

        List<CartItem> allCartItems = cartItemRepository.findAllByCartIdWithProduct(cart.getId());
        List<CartItem> itemsToCheckout = selectCartItems(allCartItems, request.getCartItemIds());
        if (itemsToCheckout.isEmpty()) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Giỏ hàng đang trống");
        }

        Order order = Order.builder()
                .user(user)
                .address(address)
                .shippingAddressSnapshot(ShippingAddressSnapshot.builder()
                        .recipientName(address.getRecipientName())
                        .phone(address.getPhone())
                        .street(address.getStreet())
                        .ward(address.getWard())
                        .district(address.getDistrict())
                        .city(address.getCity())
                        .build())
                .paymentMethod(method)
                .paymentStatus(PaymentStatus.UNPAID)
                .status(OrderStatus.PENDING)
                .idempotencyKey(idempotencyKey)
                .build();

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (CartItem cartItem : itemsToCheckout) {
            Product product = cartItem.getProduct();
            int qty = cartItem.getQuantity();

            if (product.getStatus() == ProductStatus.DISCONTINUED || product.getStatus() == ProductStatus.INACTIVE) {
                throw new BusinessException(
                        ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Sản phẩm '" + product.getName() + "' đã ngừng kinh doanh"
                );
            }
            if (product.getStockQuantity() < qty) {
                throw new BusinessException(
                        ErrorCode.CONFLICT_STATE,
                        "Sản phẩm '" + product.getName() + "' không đủ tồn kho (còn " + product.getStockQuantity() + ")"
                );
            }

            int remaining = product.getStockQuantity() - qty;
            product.setStockQuantity(remaining);
            if (remaining == 0) {
                product.setStatus(ProductStatus.OUT_OF_STOCK);
            }
            productRepository.save(product);

            BigDecimal unitPrice = product.getPrice();
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(qty));
            totalAmount = totalAmount.add(subtotal);

            order.getOrderItems().add(OrderItem.builder()
                    .order(order)
                    .product(product)
                    .productNameSnapshot(product.getName())
                    .unitPrice(unitPrice)
                    .quantity(qty)
                    .subtotal(subtotal)
                    .build());
        }

        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal finalPrice = totalAmount;
        Coupon appliedCoupon = null;

        if (request.getCouponCode() != null && !request.getCouponCode().isBlank()) {
            CouponValidationResult couponResult = couponService.validateAndCalculate(request.getCouponCode(), totalAmount);
            appliedCoupon = couponResult.coupon();
            couponService.incrementUsedCount(appliedCoupon.getId());
            discountAmount = couponResult.discountAmount();
            finalPrice = couponResult.finalPrice();
        }

        order.setCoupon(appliedCoupon);
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discountAmount);
        order.setFinalPrice(finalPrice);

        Order savedOrder = orderRepository.saveAndFlush(order);

        if (itemsToCheckout.size() == allCartItems.size()) {
            cartItemRepository.deleteAllByCartId(cart.getId());
        } else {
            cartItemRepository.deleteAll(itemsToCheckout);
        }
        cart.setUpdatedAt(Instant.now());
        cartRepository.save(cart);

        String paymentUrl = null;
        String transactionRef = null;
        if (method == PaymentMethod.VNPAY) {
            CreateVnPayResponse vnPayRes = paymentService.createVnPayPayment(savedOrder.getId(), userId, clientIp);
            paymentUrl = vnPayRes.getPaymentUrl();
            transactionRef = vnPayRes.getTransactionRef();
        }

        return toResponse(savedOrder, paymentUrl, transactionRef);
    }

    private List<CartItem> selectCartItems(List<CartItem> allItems, List<Long> requestedIds) {
        if (requestedIds == null || requestedIds.isEmpty()) {
            return allItems;
        }
        Set<Long> idSet = new HashSet<>(requestedIds);
        List<CartItem> selected = allItems.stream()
                .filter(ci -> idSet.contains(ci.getId()))
                .toList();
        if (selected.size() != idSet.size()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Một số sản phẩm không thuộc giỏ hàng của bạn");
        }
        return selected;
    }

    private CheckoutResponse toResponse(Order order, String paymentUrl, String transactionRef) {
        List<OrderItemResponse> itemResponses = order.getOrderItems().stream()
                .map(OrderItemResponse::from)
                .toList();

        return CheckoutResponse.builder()
                .id(order.getId())
                .orderId(order.getId())
                .totalAmount(order.getTotalAmount())
                .discountAmount(order.getDiscountAmount())
                .finalPrice(order.getFinalPrice())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())
                .status(order.getStatus())
                .paymentUrl(paymentUrl)
                .transactionRef(transactionRef)
                .createdAt(order.getCreatedAt())
                .items(itemResponses)
                .build();
    }
}
