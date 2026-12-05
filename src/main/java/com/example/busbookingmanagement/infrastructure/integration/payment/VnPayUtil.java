package com.example.busbookingmanagement.infrastructure.integration.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public final class VnPayUtil {
    private VnPayUtil() {
    }

    public static String buildVnpayUrl(String baseUrl, Map<String, String> params, String secretKey) {
        String query = canonicalData(params);
        return baseUrl + "?" + query + "&vnp_SecureHash=" + hmacSHA512(secretKey, query);
    }

    public static boolean verifySecureHash(Map<String, String> params, String secretKey) {
        if (params == null || params.isEmpty() || secretKey == null || secretKey.isBlank()) {
            return false;
        }
        String provided = params.get("vnp_SecureHash");
        if (provided == null || provided.isBlank()) {
            return false;
        }
        byte[] expected = hmacSHA512(secretKey, canonicalData(params)).getBytes(StandardCharsets.US_ASCII);
        byte[] actual = provided.toLowerCase().getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, actual);
    }

    private static String canonicalData(Map<String, String> params) {
        Map<String, String> sorted = new TreeMap<>();
        params.forEach((key, value) -> {
            if (key != null && key.startsWith("vnp_")
                    && !"vnp_SecureHash".equals(key)
                    && !"vnp_SecureHashType".equals(key)
                    && value != null && !value.isBlank()) {
                sorted.put(key, value);
            }
        });
        return sorted.entrySet().stream()
                .map(entry -> urlEncode(entry.getKey()) + "=" + urlEncode(entry.getValue()))
                .collect(Collectors.joining("&"));
    }

    private static String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.US_ASCII);
    }

    private static String hmacSHA512(String key, String data) {
        if (key == null || key.isBlank()) {
            throw new IllegalStateException("VNPAY_HASH_SECRET chưa được cấu hình");
        }
        try {
            Mac hmac = Mac.getInstance("HmacSHA512");
            hmac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte value : bytes) {
                hex.append(String.format("%02x", value & 0xff));
            }
            return hex.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Không thể tạo chữ ký VNPay", exception);
        }
    }
}
