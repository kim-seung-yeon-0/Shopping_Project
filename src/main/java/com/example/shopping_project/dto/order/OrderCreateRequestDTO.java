package com.example.shopping_project.dto.order;

import com.example.shopping_project.entity.order.PaymentMethod;

import java.util.List;

public class OrderCreateRequestDTO {

    private String recipient;
    private String shippingAddress;
    private List<OrderItemRequestDTO> orderItems;
    private PaymentMethod paymentMethod;

    // true면 실제 결제(카카오페이) 승인 전까지 결제 대기 상태로 생성
    private boolean externalPayment;

    public boolean isExternalPayment() {
        return externalPayment;
    }

    public void setExternalPayment(boolean externalPayment) {
        this.externalPayment = externalPayment;
    }

    public OrderCreateRequestDTO() {
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(String shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public List<OrderItemRequestDTO> getOrderItems() {
        return orderItems;
    }

    public void setOrderItems(List<OrderItemRequestDTO> orderItems) {
        this.orderItems = orderItems;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
