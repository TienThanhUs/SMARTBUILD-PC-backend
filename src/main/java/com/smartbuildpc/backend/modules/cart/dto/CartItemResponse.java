package com.smartbuildpc.backend.modules.cart.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CartItemResponse {

    private Long id;
    private Long productId;
    private String productName;
    private String categoryCode;
    private BigDecimal unitPrice;
    private String imageUrl;
    private int stockQuantity;
    private String productStatus;
    private int quantity;
    private BigDecimal subtotal;
}
