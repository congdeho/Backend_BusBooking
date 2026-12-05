package com.example.busbookingmanagement.infrastructure.integration.payment;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class VnPayUtilTest {
    private static final String SECRET = "sandbox-secret-for-tests-only";

    @Test
    void generatedUrlHasVerifiableSignatureAndCanonicalEncoding() {
        Map<String, String> params = Map.of(
                "vnp_TxnRef", "BB-20261002-1-7",
                "vnp_Amount", "27000000",
                "vnp_OrderInfo", "Thanh toan booking BK 01",
                "vnp_TmnCode", "TESTCODE"
        );

        String url = VnPayUtil.buildVnpayUrl("https://sandbox.example/pay", params, SECRET);
        Map<String, String> callback = parseQuery(url);

        assertThat(url).contains("vnp_Amount=27000000")
                .contains("vnp_OrderInfo=Thanh+toan+booking+BK+01")
                .doesNotContain("vnp_SecureHashType");
        assertThat(VnPayUtil.verifySecureHash(callback, SECRET)).isTrue();
    }

    @Test
    void rejectsTamperedAmountAndMissingSignature() {
        Map<String, String> callback = parseQuery(VnPayUtil.buildVnpayUrl(
                "https://sandbox.example/pay",
                Map.of("vnp_TxnRef", "ref-1", "vnp_Amount", "10000"), SECRET));

        callback.put("vnp_Amount", "20000");

        assertThat(VnPayUtil.verifySecureHash(callback, SECRET)).isFalse();
        assertThat(VnPayUtil.verifySecureHash(Map.of("vnp_TxnRef", "ref-1"), SECRET)).isFalse();
    }

    @Test
    void ignoresNonVnPayParametersDuringVerification() {
        Map<String, String> callback = parseQuery(VnPayUtil.buildVnpayUrl(
                "https://sandbox.example/pay",
                Map.of("vnp_TxnRef", "ref-1", "vnp_Amount", "10000"), SECRET));
        callback.put("tracking_parameter", "not-signed-by-vnpay");

        assertThat(VnPayUtil.verifySecureHash(callback, SECRET)).isTrue();
    }

    private Map<String, String> parseQuery(String url) {
        return Arrays.stream(URI.create(url).getRawQuery().split("&"))
                .map(pair -> pair.split("=", 2))
                .collect(Collectors.toMap(
                        pair -> decode(pair[0]),
                        pair -> pair.length == 1 ? "" : decode(pair[1]),
                        (left, right) -> right,
                        TreeMap::new));
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
