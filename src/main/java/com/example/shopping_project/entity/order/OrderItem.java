package com.example.shopping_project.entity.order;

import com.example.shopping_project.entity.product.Product;
import jakarta.persistence.*;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_item_id")
    private Long orderItemId;

    // 어떤 주문에 포함된 상품인지
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // 실제 상품 정보
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    // 주문 당시 상품명
    @Column(name = "product_name", nullable = false)
    private String productName;

    // 주문 당시 상품 가격
    @Column(name = "unit_price", nullable = false)
    private Long unitPrice;

    // 주문 수량
    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    protected OrderItem() {
    }

    // 주문 상품 생성용 생성자
    public OrderItem(Product product, String productName,
                     Long unitPrice, Integer quantity) {
        this.product = product;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    // 주문 연결
    public void setOrder(Order order) {
        this.order = order;
    }

    // 상품별 주문 금액
    public Long getTotalPrice() {
        return unitPrice * quantity;
    }

    // Getter
    public Long getOrderItemId() {
        return orderItemId;
    }

    public Order getOrder() {
        return order;
    }

    public Product getProduct() {
        return product;
    }

    public String getProductName() {
        return productName;
    }

    public Long getUnitPrice() {
        return unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }
}