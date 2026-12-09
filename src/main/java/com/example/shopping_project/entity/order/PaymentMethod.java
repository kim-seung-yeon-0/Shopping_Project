package com.example.shopping_project.entity.order;

// 결제 수단 (발표용 모의 결제)
public enum PaymentMethod {

    CARD("신용/체크카드"),
    KAKAO_PAY("카카오페이"),
    NAVER_PAY("네이버페이"),
    TOSS_PAY("토스페이");

    private final String displayName;

    PaymentMethod(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
