package com.example.shopping_project.entity.order;

import com.example.shopping_project.entity.memberentity.MemberEntity;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Entity
@Table(name = "orders")
public class Order {

    // Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    // 주문한 회원
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private MemberEntity member;

    // 주문 고유 번호
    @Column(name = "order_number", nullable = false, unique = true)
    private String orderNumber;

    // 총 주문 금액
    @Column(name = "total_price", nullable = false)
    private BigDecimal totalPrice;

    // 주문 상태
    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false)
    private OrderStatus orderStatus;

    // 받는 사람
    @Column(name = "recipient", nullable = false)
    private String recipient;

    // 배송 주소
    @Column(name = "shipping_address", nullable = false)
    private String shippingAddress;

    // 주문 상품 목록
    @OneToMany(mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<OrderItem> orderItems = new ArrayList<>();

    // 주문 날짜
    @Column(name = "ordered_at")
    private LocalDateTime orderedAt;

    // 수정 날짜
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // 결제 수단 (모의 결제)
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", length = 20)
    private PaymentMethod paymentMethod;

    // 외부 결제 거래 번호 (카카오페이 tid)
    @Column(name = "payment_tid", length = 50)
    private String paymentTid;

    // 결제 완료 시각
    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    // 배송 단계별 시각 (주문 상세 타임라인용)
    @Column(name = "preparing_at")
    private LocalDateTime preparingAt;

    @Column(name = "shipping_at")
    private LocalDateTime shippingAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    // 취소 정보
    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    // 취소한 주체 (USER / ADMIN)
    @Column(name = "cancelled_by", length = 10)
    private String cancelledBy;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    protected Order() {
    }

    // 주문 생성용 생성자
    public Order(MemberEntity member, String orderNumber,
                 BigDecimal totalPrice, String recipient,
                 String shippingAddress) {
        this.member = member;
        this.orderNumber = orderNumber;
        this.totalPrice = totalPrice;
        this.recipient = recipient;
        this.shippingAddress = shippingAddress;
        this.orderStatus = OrderStatus.ORDERED;
    }

    @PrePersist
    protected void onCreate() {
        orderedAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

        if (orderStatus == null) {
            orderStatus = OrderStatus.ORDERED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // 주문 상품 추가
    public void addOrderItem(OrderItem orderItem) {
        orderItems.add(orderItem);
        orderItem.setOrder(this);
    }

    // 주문 상태 변경 (단계별 시각 기록)
    public void changeOrderStatus(OrderStatus orderStatus) {
        this.orderStatus = orderStatus;

        LocalDateTime now = LocalDateTime.now();

        switch (orderStatus) {
            case PREPARING -> this.preparingAt = now;
            case SHIPPING -> this.shippingAt = now;
            case COMPLETED -> this.completedAt = now;
            case CANCELLED -> this.cancelledAt = now;
            default -> { }
        }
    }

    // 결제 완료 처리 (결제 대기 중이던 주문은 주문 완료로 변경)
    public void completePayment(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
        this.paidAt = LocalDateTime.now();
    }

    // 외부 결제(카카오페이) 승인 전 상태로 생성 (paidAt은 비워둠)
    public void waitForPayment(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    // 결제 대기 중인지 (카카오페이 결제창에서 아직 승인 안 됨)
    // 기존 주문은 paymentMethod가 없어서 해당 안 됨
    public boolean isPaymentPending() {
        return paymentMethod != null
                && paidAt == null
                && orderStatus != OrderStatus.CANCELLED;
    }

    // 카카오페이 거래 번호 저장
    public void assignPaymentTid(String paymentTid) {
        this.paymentTid = paymentTid;
    }

    // 주문 취소 (사유, 취소 주체 기록)
    public void cancel(String reason, String cancelledBy) {
        changeOrderStatus(OrderStatus.CANCELLED);
        this.cancelReason = reason;
        this.cancelledBy = cancelledBy;
    }

}