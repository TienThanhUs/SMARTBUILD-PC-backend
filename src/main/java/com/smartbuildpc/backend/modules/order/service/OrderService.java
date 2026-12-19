package com.smartbuildpc.backend.modules.order.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.catalog.entity.Product;
import com.smartbuildpc.backend.modules.catalog.entity.ProductStatus;
import com.smartbuildpc.backend.modules.catalog.repository.ProductRepository;
import com.smartbuildpc.backend.modules.coupon.service.CouponService;
import com.smartbuildpc.backend.modules.order.dto.OrderDetailResponse;
import com.smartbuildpc.backend.modules.order.dto.OrderSummaryResponse;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final CouponService couponService;

    @Transactional(readOnly = true)
    public PageResponse<OrderSummaryResponse> getMyOrders(
            Long userId,
            OrderStatus status,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Order> orderPage = (status != null)
                ? orderRepository.findByUserIdAndStatusOrderByCreatedAtDescIdDesc(userId, status, pageable)
                : orderRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);

        List<Long> orderIds = orderPage.getContent().stream()
                .map(Order::getId)
                .toList();

        Map<Long, Long> itemCounts = fetchItemCounts(orderIds);

        Page<OrderSummaryResponse> responsePage = orderPage.map(order ->
                OrderSummaryResponse.from(order, itemCounts.getOrDefault(order.getId(), 0L))
        );

        return PageResponse.from(responsePage);
    }

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrderDetail(Long userId, Long orderId) {
        Order order = findOwnedOrder(userId, orderId);
        return OrderDetailResponse.from(order);
    }

    @Transactional
    public OrderDetailResponse cancelOrder(Long userId, Long orderId) {
        Order order = findOwnedOrder(userId, orderId);

        if (order.getStatus() != OrderStatus.PENDING) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Chỉ có thể hủy đơn hàng khi đang ở trạng thái Chờ xác nhận (PENDING)"
            );
        }

        order.setStatus(OrderStatus.CANCELLED);

        for (OrderItem item : order.getOrderItems()) {
            Product product = item.getProduct();
            int restoredQuantity = product.getStockQuantity() + item.getQuantity();
            product.setStockQuantity(restoredQuantity);

            if (product.getStatus() == ProductStatus.OUT_OF_STOCK && restoredQuantity > 0) {
                product.setStatus(ProductStatus.ACTIVE);
            }
            productRepository.save(product);
        }

        if (order.getCoupon() != null) {
            couponService.decrementUsedCount(order.getCoupon().getId());
        }

        Order savedOrder = orderRepository.save(order);
        return OrderDetailResponse.from(savedOrder);
    }

    private Order findOwnedOrder(Long userId, Long orderId) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy đơn hàng với id: " + orderId
                ));

        if (!order.getUser().getId().equals(userId)) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN,
                    "Bạn không có quyền truy cập đơn hàng của người dùng khác"
            );
        }

        return order;
    }

    private Map<Long, Long> fetchItemCounts(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return orderItemRepository.countItemsByOrderIds(orderIds).stream()
                .collect(Collectors.toMap(
                        OrderItemRepository.OrderItemCountProjection::getOrderId,
                        proj -> proj.getItemCount() != null ? proj.getItemCount() : 0L
                ));
    }
}
