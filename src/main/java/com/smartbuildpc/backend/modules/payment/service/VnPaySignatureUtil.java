package com.smartbuildpc.backend.modules.payment.service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;

public final class VnPaySignatureUtil {

    private VnPaySignatureUtil() {
    }

    public static String buildHashData(Map<String, String> params) {
        Map<String, String> sorted = new TreeMap<>(params);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (value == null || value.isEmpty()) continue;
            if ("vnp_SecureHash".equals(key) || "vnp_SecureHashType".equals(key)) continue;
            if (!sb.isEmpty()) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(key, StandardCharsets.US_ASCII));
            sb.append('=');
            sb.append(URLEncoder.encode(value, StandardCharsets.US_ASCII));
        }
        return sb.toString();
    }

    public static String buildSignedQuery(Map<String, String> params, String hashSecret) {
        String hashData = buildHashData(params);
        String secureHash = hmacSha512(hashSecret, hashData);
        return hashData + "&vnp_SecureHash=" + secureHash;
    }

    public static boolean verifySignature(Map<String, String> params, String providedHash, String hashSecret) {
        if (providedHash == null || providedHash.isBlank() || hashSecret == null || hashSecret.isBlank()) {
            return false;
        }
        String expected = hmacSha512(hashSecret, buildHashData(params));
        return MessageDigest.isEqual(
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                providedHash.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }

    public static String hmacSha512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac.init(secretKey);
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b & 0xff));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot compute HMAC-SHA512", ex);
        }
    }
}
