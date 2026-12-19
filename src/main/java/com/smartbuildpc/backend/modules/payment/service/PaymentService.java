package com.smartbuildpc.backend.modules.payment.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.payment.dto.CreateVnPayResponse;
import com.smartbuildpc.backend.modules.payment.dto.VnPayCallbackResponse;
import com.smartbuildpc.backend.modules.payment.entity.PaymentTransaction;
import com.smartbuildpc.backend.modules.payment.entity.PaymentTransactionStatus;
import com.smartbuildpc.backend.modules.payment.repository.PaymentOrderJdbcRepository;
import com.smartbuildpc.backend.modules.payment.repository.PaymentTransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Slf4j
@Service
public class PaymentService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VNPAY_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(VN_ZONE);

    private final PaymentTransactionRepository paymentTransactionRepository;
    private final PaymentOrderJdbcRepository orderJdbcRepository;
    private final String tmnCode;
    private final String hashSecret;
    private final String payUrl;
    private final String returnUrl;
    private final int timeoutMinutes;

    public PaymentService(
            PaymentTransactionRepository paymentTransactionRepository,
            PaymentOrderJdbcRepository orderJdbcRepository,
            @Value("${app.vnpay.tmn-code:}") String tmnCode,
            @Value("${app.vnpay.hash-secret:}") String hashSecret,
            @Value("${app.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}") String payUrl,
            @Value("${app.vnpay.return-url:http://localhost:5173/checkout/result}") String returnUrl,
            @Value("${app.vnpay.timeout-minutes:30}") int timeoutMinutes
    ) {
        this.paymentTransactionRepository = paymentTransactionRepository;
        this.orderJdbcRepository = orderJdbcRepository;
        this.tmnCode = tmnCode != null ? tmnCode.trim() : "";
        this.hashSecret = hashSecret != null ? hashSecret.trim() : "";
        this.payUrl = payUrl;
        this.returnUrl = returnUrl;
        this.timeoutMinutes = timeoutMinutes;
    }

    @Transactional
    public CreateVnPayResponse createVnPayPayment(Long orderId, Long currentUserId, String clientIp) {
        if (tmnCode.isEmpty() || hashSecret.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Cổng thanh toán VNPay chưa được cấu hình biến môi trường (VNPAY_TMN_CODE / VNPAY_HASH_SECRET)"
            );
        }

        PaymentOrderJdbcRepository.OrderPaymentSnapshot order = orderJdbcRepository.findOrderById(orderId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy đơn hàng"));

        if (!order.userId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Bạn không có quyền thanh toán đơn hàng này");
        }
        if (!"VNPAY".equalsIgnoreCase(order.paymentMethod())) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Đơn hàng không sử dụng phương thức VNPay");
        }
        if (!"PENDING".equalsIgnoreCase(order.status())) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Chỉ có thể thanh toán đơn hàng ở trạng thái PENDING");
        }
        if ("PAID".equalsIgnoreCase(order.paymentStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT_STATE, "Đơn hàng đã được thanh toán trước đó");
        }

        String transactionRef = "SB" + orderId + "_" + System.currentTimeMillis() + "_"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Instant now = Instant.now();
        Instant expireAt = now.plus(timeoutMinutes, ChronoUnit.MINUTES);
        long vnpAmount = order.finalPrice().multiply(BigDecimal.valueOf(100)).longValueExact();

        Map<String, String> vnpParams = new TreeMap<>();
        vnpParams.put("vnp_Version", "2.1.0");
        vnpParams.put("vnp_Command", "pay");
        vnpParams.put("vnp_TmnCode", tmnCode);
        vnpParams.put("vnp_Amount", String.valueOf(vnpAmount));
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", transactionRef);
        vnpParams.put("vnp_OrderInfo", "Thanh toan don hang #" + orderId);
        vnpParams.put("vnp_OrderType", "other");
        vnpParams.put("vnp_Locale", "vn");
        vnpParams.put("vnp_ReturnUrl", returnUrl);
        vnpParams.put("vnp_IpAddr", (clientIp == null || clientIp.isBlank()) ? "127.0.0.1" : clientIp);
        vnpParams.put("vnp_CreateDate", VNPAY_DATE_FMT.format(now));
        vnpParams.put("vnp_ExpireDate", VNPAY_DATE_FMT.format(expireAt));

        String signedUrl = payUrl + "?" + VnPaySignatureUtil.buildSignedQuery(vnpParams, hashSecret);

        PaymentTransaction tx = PaymentTransaction.builder()
                .orderId(orderId)
                .transactionRef(transactionRef)
                .amount(order.finalPrice())
                .paymentUrl(signedUrl)
                .status(PaymentTransactionStatus.PENDING)
                .build();
        paymentTransactionRepository.save(tx);

        return CreateVnPayResponse.builder()
                .orderId(orderId)
                .transactionRef(transactionRef)
                .amount(order.finalPrice())
                .paymentUrl(signedUrl)
                .build();
    }

    @Transactional
    public VnPayCallbackResponse handleVnPayCallback(Map<String, String> params) {
        String providedHash = params.get("vnp_SecureHash");
        if (!VnPaySignatureUtil.verifySignature(params, providedHash, hashSecret)) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Chữ ký VNPay không hợp lệ");
        }

        String txnRef = params.get("vnp_TxnRef");
        if (txnRef == null || txnRef.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Thiếu mã tham chiếu giao dịch vnp_TxnRef");
        }

        PaymentTransaction tx = paymentTransactionRepository.findByTransactionRef(txnRef)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy giao dịch thanh toán"));

        long providedAmount = parseVnpAmount(params.get("vnp_Amount"));
        long expectedAmount = tx.getAmount().multiply(BigDecimal.valueOf(100)).longValueExact();
        if (providedAmount != expectedAmount) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, "Số tiền giao dịch không khớp với đơn hàng");
        }

        // Idempotency: do not re-process already finalized transactions
        if (tx.getStatus() != PaymentTransactionStatus.PENDING) {
            boolean alreadySuccess = tx.getStatus() == PaymentTransactionStatus.SUCCESS;
            return VnPayCallbackResponse.builder()
                    .success(alreadySuccess)
                    .orderId(tx.getOrderId())
                    .transactionRef(tx.getTransactionRef())
                    .amount(tx.getAmount())
                    .paymentStatus(alreadySuccess ? "PAID" : "FAILED")
                    .message(alreadySuccess ? "Giao dịch đã được xác nhận trước đó" : "Giao dịch đã thất bại trước đó")
                    .build();
        }

        String responseCode = params.get("vnp_ResponseCode");
        String transactionStatus = params.get("vnp_TransactionStatus");
        boolean isSuccess = "00".equals(responseCode) && (transactionStatus == null || "00".equals(transactionStatus));

        if (isSuccess) {
            tx.setStatus(PaymentTransactionStatus.SUCCESS);
            paymentTransactionRepository.save(tx);
            orderJdbcRepository.updateOrderPaymentStatus(tx.getOrderId(), "PAID");
            return VnPayCallbackResponse.builder()
                    .success(true)
                    .orderId(tx.getOrderId())
                    .transactionRef(tx.getTransactionRef())
                    .amount(tx.getAmount())
                    .paymentStatus("PAID")
                    .message("Thanh toán VNPay thành công")
                    .build();
        } else {
            tx.setStatus(PaymentTransactionStatus.FAILED);
            paymentTransactionRepository.save(tx);
            orderJdbcRepository.updateOrderPaymentStatus(tx.getOrderId(), "FAILED");
            return VnPayCallbackResponse.builder()
                    .success(false)
                    .orderId(tx.getOrderId())
                    .transactionRef(tx.getTransactionRef())
                    .amount(tx.getAmount())
                    .paymentStatus("FAILED")
                    .message("Thanh toán VNPay không thành công (mã: " + responseCode + ")")
                    .build();
        }
    }

    @Transactional
    public VnPayCallbackResponse mockConfirmSuccess(String transactionRef) {
        PaymentTransaction tx = paymentTransactionRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy giao dịch"));

        if (tx.getStatus() != PaymentTransactionStatus.PENDING) {
            boolean alreadySuccess = tx.getStatus() == PaymentTransactionStatus.SUCCESS;
            return VnPayCallbackResponse.builder()
                    .success(alreadySuccess)
                    .orderId(tx.getOrderId())
                    .transactionRef(tx.getTransactionRef())
                    .amount(tx.getAmount())
                    .paymentStatus(alreadySuccess ? "PAID" : "FAILED")
                    .message("Giao dịch đã được xử lý trước đó")
                    .build();
        }

        tx.setStatus(PaymentTransactionStatus.SUCCESS);
        paymentTransactionRepository.save(tx);
        orderJdbcRepository.updateOrderPaymentStatus(tx.getOrderId(), "PAID");

        return VnPayCallbackResponse.builder()
                .success(true)
                .orderId(tx.getOrderId())
                .transactionRef(tx.getTransactionRef())
                .amount(tx.getAmount())
                .paymentStatus("PAID")
                .message("Mock confirm VNPay thành công (dev)")
                .build();
    }

    @Transactional
    public int cancelExpiredVnPayOrders() {
        Instant cutoff = Instant.now().minus(timeoutMinutes, ChronoUnit.MINUTES);
        List<PaymentOrderJdbcRepository.OrderPaymentSnapshot> expiredOrders =
                orderJdbcRepository.findExpiredPendingVnPayOrders(cutoff);

        int cancelledCount = 0;
        for (PaymentOrderJdbcRepository.OrderPaymentSnapshot order : expiredOrders) {
            int updated = orderJdbcRepository.cancelOrderIfStillPending(order.id());
            if (updated == 0) continue;

            paymentTransactionRepository.updateStatusByOrderIdAndStatus(
                    order.id(),
                    PaymentTransactionStatus.PENDING,
                    PaymentTransactionStatus.FAILED
            );

            List<PaymentOrderJdbcRepository.OrderItemStockRow> items = orderJdbcRepository.findOrderItems(order.id());
            for (PaymentOrderJdbcRepository.OrderItemStockRow item : items) {
                orderJdbcRepository.restoreProductStock(item.productId(), item.quantity());
            }

            if (order.couponId() != null) {
                orderJdbcRepository.decrementCouponUsedCount(order.couponId());
            }
            cancelledCount++;
            log.info("Auto-cancelled expired VNPay orderId={} and restored {} item lines.", order.id(), items.size());
        }
        return cancelledCount;
    }

    private long parseVnpAmount(String rawAmount) {
        if (rawAmount == null || rawAmount.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Thiếu số tiền vnp_Amount");
        }
        try {
            return Long.parseLong(rawAmount.trim());
        } catch (NumberFormatException ex) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Định dạng vnp_Amount không hợp lệ");
        }
    }
}
