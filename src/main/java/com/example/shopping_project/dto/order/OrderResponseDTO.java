package com.example.shopping_project.dto.order;

import com.example.shopping_project.entity.order.Order;
import com.example.shopping_project.entity.order.OrderStatus;
import com.example.shopping_project.entity.order.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class OrderResponseDTO {

    private Long orderId;
    private String orderNumber;
    private BigDecimal totalPrice;
    private OrderStatus orderStatus;
    private String recipient;
    private String shippingAddress;
    private LocalDateTime orderedAt;
    private List<OrderItemResponseDTO> orderItems;

    public OrderResponseDTO(Long orderId, String orderNumber,
                            BigDecimal totalPrice, OrderStatus orderStatus,
                            String recipient, String shippingAddress,
                            LocalDateTime orderedAt,
                            List<OrderItemResponseDTO> orderItems) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.totalPrice = totalPrice;
        this.orderStatus = orderStatus;
        this.recipient = recipient;
        this.shippingAddress = shippingAddress;
        this.orderedAt = orderedAt;
        this.orderItems = orderItems;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public LocalDateTime getOrderedAt() {
        return orderedAt;
    }

    public List<OrderItemResponseDTO> getOrderItems() {
        return orderItems;
    }

    // 결제 / 배송 단계 / 취소 정보
    private PaymentMethod paymentMethod;
    private LocalDateTime paidAt;
    private LocalDateTime preparingAt;
    private LocalDateTime shippingAt;
    private LocalDateTime completedAt;
    private String cancelReason;
    private String cancelledBy;
    private LocalDateTime cancelledAt;
    private boolean paymentPending;

    // Order 엔티티의 결제/배송/취소 정보 복사
    public void applyExtraInfo(Order order) {
        this.paymentMethod = order.getPaymentMethod();
        this.paidAt = order.getPaidAt();
        this.preparingAt = order.getPreparingAt();
        this.shippingAt = order.getShippingAt();
        this.completedAt = order.getCompletedAt();
        this.cancelReason = order.getCancelReason();
        this.cancelledBy = order.getCancelledBy();
        this.cancelledAt = order.getCancelledAt();
        this.paymentPending = order.isPaymentPending();
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public LocalDateTime getPreparingAt() {
        return preparingAt;
    }

    public LocalDateTime getShippingAt() {
        return shippingAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public String getCancelReason() {
        return cancelReason;
    }

    public String getCancelledBy() {
        return cancelledBy;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    // 카카오페이 결제창에서 아직 승인되지 않은 주문
    public boolean isPaymentPending() {
        return paymentPending;
    }
}
