package com.smartbuildpc.backend.modules.cart.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import com.smartbuildpc.backend.modules.cart.dto.*;
import com.smartbuildpc.backend.modules.cart.entity.Cart;
import com.smartbuildpc.backend.modules.cart.entity.CartItem;
import com.smartbuildpc.backend.modules.cart.repository.CartItemRepository;
import com.smartbuildpc.backend.modules.cart.repository.CartRepository;
import com.smartbuildpc.backend.modules.product.entity.Product;
import com.smartbuildpc.backend.modules.product.entity.ProductStatus;
import com.smartbuildpc.backend.modules.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartInitializer {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public Cart initializeCartForUser(User user) {
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            Cart cart = Cart.builder().user(user).build();
            return cartRepository.save(cart);
        });
    }

    @Transactional
    public CartResponse getCart(Long userId) {
        Cart cart = getOrCreateCart(userId);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        addOrMergeProduct(cart, request.getProductId(), request.getQuantity());
        touchCart(cart);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse addBatch(Long userId, BatchAddCartItemRequest request) {
        Cart cart = getOrCreateCart(userId);
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (AddCartItemRequest itemReq : request.getItems()) {
            mergedQuantities.merge(itemReq.getProductId(), itemReq.getQuantity(), Math::addExact);
        }
        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            addOrMergeProduct(cart, entry.getKey(), entry.getValue());
        }
        touchCart(cart);
        return buildCartResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(Long userId, Long cartItemId, UpdateCartItemRequest request) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(cartItemId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"));

        Product product = item.getProduct();
        validateProductAvailable(product);

        if (request.getQuantity() > product.getStockQuantity()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Số lượng yêu cầu vượt quá tồn kho hiện tại (" + product.getStockQuantity() + ")"
            );
        }

        item.setQuantity(request.getQuantity());
        cartItemRepository.save(item);
        touchCart(item.getCart());
        return buildCartResponse(item.getCart());
    }

    @Transactional
    public CartResponse removeItem(Long userId, Long cartItemId) {
        CartItem item = cartItemRepository.findByIdAndCartUserId(cartItemId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm trong giỏ hàng"));

        Cart cart = item.getCart();
        cartItemRepository.delete(item);
        touchCart(cart);
        return buildCartResponse(cart);
    }

    private void addOrMergeProduct(Cart cart, Long productId, int quantityToAdd) {
        Product product = productRepository.findWithCategoryById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy sản phẩm ID " + productId));

        validateProductAvailable(product);

        CartItem existing = cartItemRepository.findByCartIdAndProductId(cart.getId(), product.getId())
                .orElse(null);

        int newQuantity;
        if (existing == null) {
            newQuantity = quantityToAdd;
            existing = CartItem.builder()
                    .cart(cart)
                    .product(product)
                    .quantity(newQuantity)
                    .build();
        } else {
            try {
                newQuantity = Math.addExact(existing.getQuantity(), quantityToAdd);
            } catch (ArithmeticException ex) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Số lượng sản phẩm vượt quá giới hạn cho phép");
            }
            existing.setQuantity(newQuantity);
        }

        if (newQuantity > product.getStockQuantity()) {
            throw new BusinessException(
                    ErrorCode.CONFLICT_STATE,
                    "Sản phẩm '" + product.getName() + "' chỉ còn " + product.getStockQuantity() + " trong kho"
            );
        }

        cartItemRepository.save(existing);
    }

    private Cart getOrCreateCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));
            return cartRepository.save(Cart.builder().user(user).build());
        });
    }

    private void touchCart(Cart cart) {
        cart.setUpdatedAt(Instant.now());
        cartRepository.save(cart);
    }

    private void validateProductAvailable(Product product) {
        if (product.getStatus() == ProductStatus.DISCONTINUED || product.getStatus() == ProductStatus.INACTIVE) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Sản phẩm '" + product.getName() + "' đã ngừng kinh doanh");
        }
        if (product.getStatus() == ProductStatus.OUT_OF_STOCK || product.getStockQuantity() <= 0) {
            throw new BusinessException(ErrorCode.CONFLICT_STATE, "Sản phẩm '" + product.getName() + "' hiện đã hết hàng");
        }
    }

    private CartResponse buildCartResponse(Cart cart) {
        List<CartItem> items = cartItemRepository.findAllByCartIdWithProduct(cart.getId());
        List<CartItemResponse> itemResponses = items.stream()
                .map(ci -> {
                    Product p = ci.getProduct();
                    BigDecimal subtotal = p.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity()));
                    return CartItemResponse.builder()
                            .id(ci.getId())
                            .productId(p.getId())
                            .productName(p.getName())
                            .categoryCode(p.getCategory().getCode())
                            .unitPrice(p.getPrice())
                            .imageUrl(p.getImageUrl())
                            .stockQuantity(p.getStockQuantity())
                            .productStatus(p.getStatus().name())
                            .quantity(ci.getQuantity())
                            .subtotal(subtotal)
                            .build();
                })
                .toList();

        int totalItems = items.stream().mapToInt(CartItem::getQuantity).sum();
        BigDecimal totalAmount = itemResponses.stream()
                .map(CartItemResponse::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return CartResponse.builder()
                .id(cart.getId())
                .items(itemResponses)
                .totalItems(totalItems)
                .subtotal(totalAmount)
                .totalAmount(totalAmount)
                .build();
    }
}
