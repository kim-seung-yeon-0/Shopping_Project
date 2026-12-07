package com.example.shopping_project.service.order;

import com.example.shopping_project.dto.order.OrderCreateRequestDTO;
import com.example.shopping_project.dto.order.OrderItemRequestDTO;
import com.example.shopping_project.dto.order.OrderItemResponseDTO;
import com.example.shopping_project.dto.order.OrderResponseDTO;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.entity.order.Order;
import com.example.shopping_project.entity.order.OrderItem;
import com.example.shopping_project.entity.order.OrderStatus;
import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.repository.order.OrderItemRepository;
import com.example.shopping_project.repository.order.OrderRepository;
import com.example.shopping_project.repository.productrepository.ProductRepository;
import com.example.shopping_project.dto.order.AdminOrderResponseDTO;
import com.example.shopping_project.dto.order.AdminOrderDetailDTO;
import com.example.shopping_project.entity.order.PaymentMethod;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
@Transactional
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final EntityManager entityManager;
    private final KakaoPayClient kakaoPayClient;

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        ProductRepository productRepository,
                        EntityManager entityManager,
                        KakaoPayClient kakaoPayClient) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.entityManager = entityManager;
        this.kakaoPayClient = kakaoPayClient;
    }

    // 카카오페이 실결제(테스트) 사용 가능 여부 (시크릿 키 설정 여부)
    public boolean isKakaoPayEnabled() {
        return kakaoPayClient.isEnabled();
    }

    // 주문 생성
    public OrderResponseDTO createOrder(Long memberId,
                                        OrderCreateRequestDTO request) {

        if (request.getOrderItems() == null || request.getOrderItems().isEmpty()) {
            throw new IllegalArgumentException("주문 상품이 없습니다.");
        }

        if (request.getRecipient() == null || request.getRecipient().isBlank()
                || request.getShippingAddress() == null
                || request.getShippingAddress().isBlank()) {
            throw new IllegalArgumentException("배송 정보를 입력해주세요.");
        }

        // 같은 상품이 중복으로 들어오는 요청 방지
        Set<Long> productIds = new HashSet<>();

        BigDecimal totalPrice = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        MemberEntity member =
                entityManager.getReference(MemberEntity.class, memberId);

        // 여러 상품을 주문할 때 락 순서를 고정해서 데드락 방지 (상품 ID 오름차순)
        List<OrderItemRequestDTO> sortedItems = new ArrayList<>(request.getOrderItems());
        sortedItems.sort(Comparator.comparing(
                OrderItemRequestDTO::getProductId,
                Comparator.nullsFirst(Comparator.naturalOrder())));

        // 상품 조회 및 재고 확인, 금액 계산
        for (OrderItemRequestDTO itemRequest : sortedItems) {

            Long productId = itemRequest.getProductId();
            Integer quantity = itemRequest.getQuantity();

            if (productId == null || quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("잘못된 주문 상품 정보입니다.");
            }

            if (!productIds.add(productId)) {
                throw new IllegalArgumentException("동일한 상품은 한 번만 입력해주세요.");
            }

            // 비관적 락(SELECT ... FOR UPDATE)으로 상품 조회
            // → 마지막 재고를 여러 명이 동시에 주문해도 한 명만 성공
            ProductEntity product = entityManager.find(
                    ProductEntity.class, productId,
                    LockModeType.PESSIMISTIC_WRITE);

            if (product == null) {
                throw new IllegalArgumentException("상품을 찾을 수 없습니다.");
            }

            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new IllegalArgumentException("판매 중인 상품이 아닙니다.");
            }

            if (product.getStock() < quantity) {
                throw new IllegalArgumentException(
                        product.getProductName() + "의 재고가 부족합니다.");
            }

            // 상품 가격 × 수량
            BigDecimal itemPrice =
                    product.getPrice().multiply(BigDecimal.valueOf(quantity));

            totalPrice = totalPrice.add(itemPrice);

            // 주문 상품 생성
            OrderItem orderItem = new OrderItem(product, quantity);
            orderItems.add(orderItem);

            // 재고 차감
            product.setStock(product.getStock() - quantity);
        }

        // 주문 생성
        String orderNumber = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase();

        Order order = new Order(
                member,
                orderNumber,
                totalPrice,
                request.getRecipient(),
                request.getShippingAddress()
        );

        // 주문과 주문 상품 연결
        for (OrderItem orderItem : orderItems) {
            order.addOrderItem(orderItem);
        }

        // 결제 수단 미선택 시 카드 결제
        PaymentMethod paymentMethod = request.getPaymentMethod() != null
                ? request.getPaymentMethod()
                : PaymentMethod.CARD;

        if (request.isExternalPayment()) {
            // 카카오페이: 결제창 승인 후에 결제 완료 처리 (재고는 미리 확보)
            order.waitForPayment(paymentMethod);
        } else {
            // 나머지 결제수단: 모의 결제 즉시 완료
            order.completePayment(paymentMethod);
        }

        // 주문 저장 (Order의 cascade 설정으로 OrderItem도 저장)
        Order savedOrder = orderRepository.save(order);

        return convertToDTO(savedOrder);
    }

    // 회원별 주문 내역 조회
    @Transactional(readOnly = true)
    public List<OrderResponseDTO> getOrderList(Long memberId) {

        MemberEntity member =
                entityManager.getReference(MemberEntity.class, memberId);

        List<Order> orders =
                orderRepository.findByMemberOrderByOrderedAtDesc(member);

        return orders.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    // 주문 상세 조회
    @Transactional(readOnly = true)
    public OrderResponseDTO getOrderDetail(Long orderId, Long memberId) {

        MemberEntity member =
                entityManager.getReference(MemberEntity.class, memberId);

        Order order = orderRepository.findByOrderIdAndMember(orderId, member)
                .orElseThrow(() ->
                        new IllegalArgumentException("주문 내역을 찾을 수 없습니다."));

        return convertToDTO(order);
    }

    // 카카오페이 결제 준비 → 결제창 주소 반환
    public String startKakaoPay(Long orderId, Long memberId) {

        Order order = findMyPendingOrder(orderId, memberId);

        List<OrderItem> items = order.getOrderItems();

        String itemName = items.get(0).getProductName()
                + (items.size() > 1 ? " 외 " + (items.size() - 1) + "건" : "");

        int quantity = items.stream()
                .mapToInt(OrderItem::getQuantity)
                .sum();

        KakaoPayClient.ReadyResult result = kakaoPayClient.ready(
                order.getOrderId(),
                order.getOrderNumber(),
                memberId,
                itemName,
                quantity,
                order.getTotalPrice().intValue()
        );

        order.assignPaymentTid(result.tid());

        return result.redirectUrl();
    }

    // 카카오페이 결제 승인 (결제창에서 돌아온 pg_token으로 승인 요청)
    public void approveKakaoPay(Long orderId, Long memberId, String pgToken) {

        Order order = findMyPendingOrder(orderId, memberId);

        if (order.getPaymentTid() == null || pgToken == null || pgToken.isBlank()) {
            throw new IllegalArgumentException("카카오페이 결제 정보가 올바르지 않습니다.");
        }

        kakaoPayClient.approve(
                order.getPaymentTid(),
                order.getOrderNumber(),
                memberId,
                pgToken
        );

        order.completePayment(PaymentMethod.KAKAO_PAY);
    }

    // 카카오페이 결제 취소/실패 → 확보한 재고를 돌려놓고 주문 취소
    public void failKakaoPay(Long orderId, Long memberId, String reason) {

        Order order = findOrderForUpdate(orderId);

        if (!order.getMember().getId().equals(memberId)) {
            throw new IllegalArgumentException("주문 내역을 찾을 수 없습니다.");
        }

        // 이미 결제됐거나 취소된 주문은 그대로 둠
        if (!order.isPaymentPending()) {
            return;
        }

        restoreStockAndCancel(order, reason, "USER");
    }

    // 본인의 결제 대기 주문 조회 (락)
    private Order findMyPendingOrder(Long orderId, Long memberId) {

        Order order = findOrderForUpdate(orderId);

        if (!order.getMember().getId().equals(memberId)) {
            throw new IllegalArgumentException("주문 내역을 찾을 수 없습니다.");
        }

        if (!order.isPaymentPending()) {
            throw new IllegalArgumentException("이미 결제가 완료되었거나 취소된 주문입니다.");
        }

        return order;
    }

    // 주문 취소 (회원) - 주문 접수 상태에서만 가능
    public void cancelOrder(Long orderId, Long memberId, String reason) {

        Order order = findOrderForUpdate(orderId);

        // 본인의 주문인지 확인
        if (!order.getMember().getId().equals(memberId)) {
            throw new IllegalArgumentException("주문 내역을 찾을 수 없습니다.");
        }

        // 주문 상태 확인
        if (order.getOrderStatus() != OrderStatus.ORDERED) {
            throw new IllegalArgumentException(
                    "주문 접수 상태에서만 취소할 수 있습니다. 고객센터로 문의해주세요.");
        }

        restoreStockAndCancel(order, reason, "USER");
    }

    // 기존 호출 호환용
    public void cancelOrder(Long orderId, Long memberId) {
        cancelOrder(orderId, memberId, null);
    }

    // 주문 취소/환불 (관리자) - 배송 시작 전(주문 접수, 상품 준비 중)까지 가능
    public void cancelOrderByAdmin(Long orderId, String reason) {

        Order order = findOrderForUpdate(orderId);

        OrderStatus status = order.getOrderStatus();

        if (status != OrderStatus.ORDERED && status != OrderStatus.PREPARING) {
            throw new IllegalArgumentException(
                    "배송이 시작된 주문은 취소할 수 없습니다.");
        }

        restoreStockAndCancel(order, reason, "ADMIN");
    }

    // 주문 행에 락을 걸고 조회 (중복 취소 방지)
    private Order findOrderForUpdate(Long orderId) {

        Order order = entityManager.find(
                Order.class, orderId, LockModeType.PESSIMISTIC_WRITE);

        if (order == null) {
            throw new IllegalArgumentException("주문 내역을 찾을 수 없습니다.");
        }

        return order;
    }

    // 재고 복구 + 취소 처리 (모의 결제이므로 환불은 즉시 완료로 처리)
    private void restoreStockAndCancel(Order order, String reason, String cancelledBy) {

        // 카카오페이로 실제 결제된 주문이면 카카오페이 결제 취소(환불) 먼저 요청
        // → 실패하면 예외가 나서 주문 상태/재고는 그대로 유지됨
        if (order.getPaymentMethod() == PaymentMethod.KAKAO_PAY
                && order.getPaidAt() != null
                && order.getPaymentTid() != null) {

            kakaoPayClient.cancel(
                    order.getPaymentTid(),
                    order.getTotalPrice().intValue()
            );
        }

        for (OrderItem item : order.getOrderItems()) {

            ProductEntity product = item.getProduct();

            // 삭제된 상품은 재고 복구 생략
            if (product == null) {
                continue;
            }

            // 최신 재고를 락과 함께 다시 읽어서 복구
            entityManager.refresh(product, LockModeType.PESSIMISTIC_WRITE);
            product.setStock(product.getStock() + item.getQuantity());
        }

        String cancelReason = (reason == null || reason.isBlank())
                ? null
                : reason.trim();

        if (cancelReason != null && cancelReason.length() > 255) {
            cancelReason = cancelReason.substring(0, 255);
        }

        order.cancel(cancelReason, cancelledBy);
    }

    // 관리자용 전체 주문 내역 조회
    @Transactional(readOnly = true)
    public List<AdminOrderResponseDTO> getAllOrderList() {

        List<Order> orders =
                orderRepository.findAllByOrderByOrderedAtDesc();

        return orders.stream()
                .map(order -> new AdminOrderResponseDTO(
                        order.getOrderId(),
                        order.getOrderNumber(),
                        order.getMember().getName(),
                        order.getRecipient(),
                        order.getTotalPrice(),
                        order.getOrderStatus(),
                        order.getOrderedAt()
                ))
                .collect(Collectors.toList());
    }

    // 관리자용 주문 상태별 조회
    @Transactional(readOnly = true)
    public List<AdminOrderResponseDTO> getOrderListByStatus(OrderStatus status) {

        List<Order> orders =
                orderRepository.findByOrderStatusOrderByOrderedAtDesc(status);

        return orders.stream()
                .map(order -> new AdminOrderResponseDTO(
                        order.getOrderId(),
                        order.getOrderNumber(),
                        order.getMember().getName(),
                        order.getRecipient(),
                        order.getTotalPrice(),
                        order.getOrderStatus(),
                        order.getOrderedAt()
                ))
                .collect(Collectors.toList());
    }

    // 관리자용 주문번호 검색
    @Transactional(readOnly = true)
    public List<AdminOrderResponseDTO> searchOrders(
            String keyword, OrderStatus status) {

        List<Order> orders;

        if (status == null) {
            orders = orderRepository
                    .findByOrderNumberContainingIgnoreCaseOrderByOrderedAtDesc(keyword);
        } else {
            orders = orderRepository
                    .findByOrderStatusAndOrderNumberContainingIgnoreCaseOrderByOrderedAtDesc(
                            status, keyword
                    );
        }

        return orders.stream()
                .map(order -> new AdminOrderResponseDTO(
                        order.getOrderId(),
                        order.getOrderNumber(),
                        order.getMember().getName(),
                        order.getRecipient(),
                        order.getTotalPrice(),
                        order.getOrderStatus(),
                        order.getOrderedAt()
                ))
                .collect(Collectors.toList());
    }
    // Entity를 DTO로 변환
    private OrderResponseDTO convertToDTO(Order order) {

        List<OrderItemResponseDTO> itemDTOs =
                order.getOrderItems().stream()
                        .map(item -> new OrderItemResponseDTO(
                                item.getOrderItemId(),
                                item.getProduct() != null
                                        ? item.getProduct().getProductId()
                                        : null,
                                item.getProductName(),
                                item.getUnitPrice(),
                                item.getQuantity(),
                                item.getTotalPrice()
                        ))
                        .collect(Collectors.toList());

        OrderResponseDTO dto = new OrderResponseDTO(
                order.getOrderId(),
                order.getOrderNumber(),
                order.getTotalPrice(),
                order.getOrderStatus(),
                order.getRecipient(),
                order.getShippingAddress(),
                order.getOrderedAt(),
                itemDTOs
        );

        dto.applyExtraInfo(order);

        return dto;
    }

    // 관리자용 주문 상세 조회
    @Transactional(readOnly = true)
    public AdminOrderDetailDTO getAdminOrderDetail(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("주문 내역을 찾을 수 없습니다."));

        List<OrderItemResponseDTO> itemDTOs =
                order.getOrderItems().stream()
                        .map(item -> new OrderItemResponseDTO(
                                item.getOrderItemId(),
                                item.getProduct() != null
                                        ? item.getProduct().getProductId()
                                        : null,
                                item.getProductName(),
                                item.getUnitPrice(),
                                item.getQuantity(),
                                item.getTotalPrice()
                        ))
                        .collect(Collectors.toList());

        AdminOrderDetailDTO dto = new AdminOrderDetailDTO(
                order.getOrderId(),
                order.getOrderNumber(),
                order.getMember().getName(),
                order.getRecipient(),
                order.getShippingAddress(),
                order.getTotalPrice(),
                order.getOrderStatus(),
                order.getOrderedAt(),
                itemDTOs
        );

        dto.applyExtraInfo(order);

        return dto;
    }

    // 관리자용 주문 상태 변경
    public void updateOrderStatus(Long orderId, OrderStatus newStatus) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("주문 내역을 찾을 수 없습니다."));

        OrderStatus currentStatus = order.getOrderStatus();

        if (newStatus == null) {
            throw new IllegalArgumentException("변경할 주문 상태를 선택해주세요.");
        }

        if (currentStatus == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("취소된 주문은 변경할 수 없습니다.");
        }

        if (order.isPaymentPending()) {
            throw new IllegalArgumentException("결제가 완료되지 않은 주문은 배송 처리할 수 없습니다.");
        }

        if (currentStatus == OrderStatus.COMPLETED) {
            throw new IllegalArgumentException("배송 완료된 주문은 변경할 수 없습니다.");
        }

        boolean validTransition =
                (currentStatus == OrderStatus.ORDERED
                        && newStatus == OrderStatus.PREPARING)
                        ||
                        (currentStatus == OrderStatus.PREPARING
                                && newStatus == OrderStatus.SHIPPING)
                        ||
                        (currentStatus == OrderStatus.SHIPPING
                                && newStatus == OrderStatus.COMPLETED);

        if (!validTransition) {
            throw new IllegalArgumentException(
                    "현재 주문 상태에서 변경할 수 없는 상태입니다.");
        }

        order.changeOrderStatus(newStatus);
    }
    // 관리자 대시보드 - 전체 주문 건수
    @Transactional(readOnly = true)
    public long getTotalOrderCount() {
        return orderRepository.count();
    }

    // 관리자 대시보드 - 오늘 주문 건수
    @Transactional(readOnly = true)
    public long getTodayOrderCount() {

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));

        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();

        return orderRepository
                .countByOrderedAtGreaterThanEqualAndOrderedAtLessThan(start, end);
    }

    // 관리자 대시보드 - 취소 제외 총 매출
    @Transactional(readOnly = true)
    public BigDecimal getTotalSales() {
        return orderRepository
                .getTotalSalesExcludingStatus(OrderStatus.CANCELLED);
    }

    // 관리자 대시보드 - 배송 처리 전 주문 건수
    @Transactional(readOnly = true)
    public long getPendingDeliveryCount() {

        List<OrderStatus> statuses = List.of(
                OrderStatus.ORDERED,
                OrderStatus.PREPARING
        );

        return orderRepository.countByOrderStatusIn(statuses);
    }
}