package com.smartbuildpc.backend.modules.staff.service;

import com.smartbuildpc.backend.common.dto.PageResponse;
import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.coupon.service.CouponService;
import com.smartbuildpc.backend.modules.order.entity.Order;
import com.smartbuildpc.backend.modules.order.entity.OrderItem;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;
import com.smartbuildpc.backend.modules.order.entity.PaymentMethod;
import com.smartbuildpc.backend.modules.order.entity.PaymentStatus;
import com.smartbuildpc.backend.modules.order.repository.OrderItemRepository;
import com.smartbuildpc.backend.modules.order.repository.OrderRepository;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import com.smartbuildpc.backend.modules.staff.dto.StaffOrderDetailResponse;
import com.smartbuildpc.backend.modules.staff.dto.StaffOrderSummaryResponse;
import com.smartbuildpc.backend.modules.staff.dto.UpdateOrderStatusResponse;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StaffOrderService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "createdAt", "updatedAt", "finalPrice", "status"
    );

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(OrderStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(OrderStatus.PENDING, EnumSet.of(OrderStatus.ASSEMBLING, OrderStatus.CANCELLED));
        // Allow ASSEMBLING -> DELIVERED directly for frontends that omit SHIPPING step
        ALLOWED_TRANSITIONS.put(OrderStatus.ASSEMBLING, EnumSet.of(OrderStatus.SHIPPING, OrderStatus.DELIVERED));
        ALLOWED_TRANSITIONS.put(OrderStatus.SHIPPING, EnumSet.of(OrderStatus.DELIVERED));
        ALLOWED_TRANSITIONS.put(OrderStatus.DELIVERED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS.put(OrderStatus.CANCELLED, EnumSet.noneOf(OrderStatus.class));
    }

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final CouponService couponService;

    @Transactional(readOnly = true)
    public PageResponse<StaffOrderSummaryResponse> getOrders(
            String rawStatus,
            String keyword,
            String from,
            String to,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        OrderStatus status = OrderStatusParser.parseOptional(rawStatus);
        Instant fromInstant = parseDateBound(from, false);
        Instant toInstant = parseDateBound(to, true);

        if (fromInstant != null && toInstant != null && fromInstant.isAfter(toInstant)) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Ngày bắt đầu (from) không được lớn hơn ngày kết thúc (to)"
            );
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        String resolvedSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort sort = "id".equals(resolvedSort)
                ? Sort.by(direction, "id")
                : Sort.by(new Sort.Order(direction, resolvedSort), new Sort.Order(Sort.Direction.DESC, "id"));
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Specification<Order> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (fromInstant != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromInstant));
            }
            if (toInstant != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toInstant));
            }
            if (keyword != null && !keyword.isBlank()) {
                String trimmed = keyword.trim();
                String likePattern = "%" + trimmed.toLowerCase(Locale.ROOT) + "%";
                var userJoin = root.join("user", JoinType.LEFT);
                List<Predicate> orPredicates = new ArrayList<>();
                orPredicates.add(cb.like(cb.lower(userJoin.get("fullName")), likePattern));
                orPredicates.add(cb.like(cb.lower(userJoin.get("email")), likePattern));
                orPredicates.add(cb.like(cb.lower(cb.coalesce(userJoin.get("phone"), "")), likePattern));

                Long parsedId = tryParseOrderId(trimmed);
                if (parsedId != null) {
                    orPredicates.add(cb.equal(root.get("id"), parsedId));
                }
                predicates.add(cb.or(orPredicates.toArray(Predicate[]::new)));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Order> orderPage = orderRepository.findAll(spec, pageable);
        List<Long> orderIds = orderPage.getContent().stream().map(Order::getId).toList();
        Map<Long, Long> itemCounts = fetchItemCounts(orderIds);

        Page<StaffOrderSummaryResponse> responsePage = orderPage.map(order ->
                StaffOrderSummaryResponse.from(order, itemCounts.getOrDefault(order.getId(), 0L))
        );
        return PageResponse.from(responsePage);
    }

    @Transactional(readOnly = true)
    public StaffOrderDetailResponse getOrderDetail(Long orderId) {
        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy đơn hàng với id: " + orderId
                ));
        return StaffOrderDetailResponse.from(order);
    }

    @Transactional
    public UpdateOrderStatusResponse updateOrderStatus(Long orderId, String rawNewStatus, Long actorId) {
        OrderStatus newStatus = OrderStatusParser.parseRequired(rawNewStatus);

        Order order = orderRepository.findDetailById(orderId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy đơn hàng với id: " + orderId
                ));

        OrderStatus currentStatus = order.getStatus();
        if (currentStatus == newStatus) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Đơn hàng đã ở trạng thái " + currentStatus
            );
        }

        Set<OrderStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, EnumSet.noneOf(OrderStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Không thể chuyển trạng thái đơn hàng từ " + currentStatus + " sang " + newStatus
            );
        }

        order.setStatus(newStatus);

        if (newStatus == OrderStatus.CANCELLED) {
            restoreInventoryAndCoupon(order);
            if (order.getPaymentMethod() != PaymentMethod.COD && order.getPaymentStatus() == PaymentStatus.UNPAID) {
                order.setPaymentStatus(PaymentStatus.FAILED);
            }
        } else if (newStatus == OrderStatus.DELIVERED
                && order.getPaymentMethod() == PaymentMethod.COD
                && order.getPaymentStatus() == PaymentStatus.UNPAID) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        Order saved = orderRepository.save(order);
        log.info("Staff order status updated: orderId={}, actorId={}, {} -> {}",
                orderId, actorId, currentStatus, newStatus);

        return UpdateOrderStatusResponse.builder()
                .id(saved.getId())
                .orderId(saved.getId())
                .status(saved.getStatus())
                .paymentStatus(saved.getPaymentStatus())
                .updatedAt(saved.getUpdatedAt())
                .build();
    }

    private void restoreInventoryAndCoupon(Order order) {
        for (OrderItem item : order.getOrderItems()) {
            Product product = item.getProduct();
            int restoredQty = product.getStockQuantity() + item.getQuantity();
            product.setStockQuantity(restoredQty);
            if (product.getStatus() == ProductStatus.OUT_OF_STOCK && restoredQty > 0) {
                product.setStatus(ProductStatus.ACTIVE);
            }
            productRepository.save(product);
        }
        if (order.getCoupon() != null) {
            couponService.decrementUsedCount(order.getCoupon().getId());
        }
    }

    private Map<Long, Long> fetchItemCounts(List<Long> orderIds) {
        if (orderIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return orderItemRepository.countItemsByOrderIds(orderIds).stream()
                .collect(Collectors.toMap(
                        OrderItemRepository.OrderItemCountProjection::getOrderId,
                        proj -> proj.getItemCount() != null ? proj.getItemCount() : 0L
                ));
    }

    private Instant parseDateBound(String raw, boolean endOfDay) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException ignored) {
            try {
                LocalDate date = LocalDate.parse(trimmed);
                if (endOfDay) {
                    return date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1);
                }
                return date.atStartOfDay(ZoneOffset.UTC).toInstant();
            } catch (DateTimeParseException ex) {
                throw new BusinessException(
                        ErrorCode.VALIDATION_ERROR,
                        "Định dạng ngày không hợp lệ (dùng YYYY-MM-DD hoặc ISO-8601): " + raw
                );
            }
        }
    }

    private Long tryParseOrderId(String value) {
        String digits = value.startsWith("#") ? value.substring(1) : value;
        if (digits.isEmpty() || !digits.chars().allMatch(Character::isDigit)) {
            return null;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
