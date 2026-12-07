package com.example.shopping_project.service.order;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.HashMap;
import java.util.Map;

// 카카오페이 단건결제 API (테스트 가맹점 TC0ONETIME)
// 준비(ready) → 사용자 결제창 → 승인(approve), 취소(cancel)
@Component
public class KakaoPayClient {

    private final String secretKey;
    private final String cid;
    private final String apiUrl;
    private final String redirectBaseUrl;
    private final RestClient restClient;

    public KakaoPayClient(
            @Value("${kakaopay.secret-key:}") String secretKey,
            @Value("${kakaopay.cid:TC0ONETIME}") String cid,
            @Value("${kakaopay.api-url:https://open-api.kakaopay.com}") String apiUrl,
            @Value("${kakaopay.redirect-base-url:http://localhost:8080}") String redirectBaseUrl) {

        this.secretKey = secretKey == null ? "" : secretKey.trim();
        this.cid = cid;
        this.apiUrl = apiUrl;
        this.redirectBaseUrl = redirectBaseUrl;
        // 요청 본문을 버퍼링해서 Content-Length 헤더를 붙여 보냄
        this.restClient = RestClient.builder()
                .requestFactory(new BufferingClientHttpRequestFactory(
                        new JdkClientHttpRequestFactory()))
                .build();
    }

    // 시크릿 키가 설정돼 있을 때만 실제 카카오페이 사용
    public boolean isEnabled() {
        return !secretKey.isEmpty();
    }

    // 결제 준비 → tid와 결제창 주소 반환
    public ReadyResult ready(Long orderId, String orderNumber, Long memberId,
                             String itemName, int quantity, int totalAmount) {

        Map<String, Object> body = new HashMap<>();
        body.put("cid", cid);
        body.put("partner_order_id", orderNumber);
        body.put("partner_user_id", String.valueOf(memberId));
        body.put("item_name", itemName);
        body.put("quantity", quantity);
        body.put("total_amount", totalAmount);
        body.put("tax_free_amount", 0);
        body.put("approval_url", redirectBaseUrl + "/orders/kakaopay/approve?orderId=" + orderId);
        body.put("cancel_url", redirectBaseUrl + "/orders/kakaopay/cancel?orderId=" + orderId);
        body.put("fail_url", redirectBaseUrl + "/orders/kakaopay/fail?orderId=" + orderId);

        Map<String, Object> response = post("/online/v1/payment/ready", body);

        String tid = (String) response.get("tid");
        String redirectUrl = (String) response.get("next_redirect_pc_url");

        if (tid == null || redirectUrl == null) {
            throw new IllegalArgumentException("카카오페이 결제 준비 응답이 올바르지 않습니다.");
        }

        return new ReadyResult(tid, redirectUrl);
    }

    // 결제 승인 (결제창에서 받은 pg_token 사용)
    public void approve(String tid, String orderNumber, Long memberId, String pgToken) {

        Map<String, Object> body = new HashMap<>();
        body.put("cid", cid);
        body.put("tid", tid);
        body.put("partner_order_id", orderNumber);
        body.put("partner_user_id", String.valueOf(memberId));
        body.put("pg_token", pgToken);

        post("/online/v1/payment/approve", body);
    }

    // 결제 취소 (환불)
    public void cancel(String tid, int cancelAmount) {

        Map<String, Object> body = new HashMap<>();
        body.put("cid", cid);
        body.put("tid", tid);
        body.put("cancel_amount", cancelAmount);
        body.put("cancel_tax_free_amount", 0);

        post("/online/v1/payment/cancel", body);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> post(String path, Map<String, Object> body) {

        if (!isEnabled()) {
            throw new IllegalArgumentException("카카오페이 시크릿 키가 설정되지 않았습니다.");
        }

        try {
            Map<String, Object> response = restClient.post()
                    .uri(apiUrl + path)
                    .header(HttpHeaders.AUTHORIZATION, "SECRET_KEY " + secretKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            return response != null ? response : Map.of();

        } catch (RestClientResponseException e) {
            throw new IllegalArgumentException(
                    "카카오페이 요청에 실패했습니다. (" + e.getStatusCode().value() + ") "
                            + e.getResponseBodyAsString());
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(
                    "카카오페이 서버와 통신하지 못했습니다: " + e.getMessage());
        }
    }

    public record ReadyResult(String tid, String redirectUrl) {
    }
}
