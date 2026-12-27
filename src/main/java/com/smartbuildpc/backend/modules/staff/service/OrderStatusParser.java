package com.smartbuildpc.backend.modules.staff.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.order.entity.OrderStatus;

import java.util.Locale;

public final class OrderStatusParser {

    private OrderStatusParser() {
    }

    public static OrderStatus parseOptional(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return parseRequired(raw);
    }

    public static OrderStatus parseRequired(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Trạng thái đơn hàng không được để trống");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "PENDING", "CHO_XAC_NHAN" -> OrderStatus.PENDING;
            case "ASSEMBLING", "DANG_LAP_RAP", "CONFIRMED", "PROCESSING" -> OrderStatus.ASSEMBLING;
            case "SHIPPING", "DANG_GIAO" -> OrderStatus.SHIPPING;
            case "DELIVERED", "DA_GIAO", "COMPLETED", "DA_HOAN_THANH" -> OrderStatus.DELIVERED;
            case "CANCELLED", "CANCELED", "DA_HUY" -> OrderStatus.CANCELLED;
            default -> throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Trạng thái đơn hàng không hợp lệ: " + raw
            );
        };
    }
}
