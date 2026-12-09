
package com.example.shopping_project.controller.order;

import com.example.shopping_project.dto.order.OrderCreateRequestDTO;
import com.example.shopping_project.dto.order.OrderItemRequestDTO;
import com.example.shopping_project.dto.order.OrderResponseDTO;
import com.example.shopping_project.entity.cartitem.CartItemEntity;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.entity.order.PaymentMethod;
import com.example.shopping_project.service.cartitem.CartItemService;
import com.example.shopping_project.service.order.OrderService;
import com.example.shopping_project.service.review.ReviewService;
import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.service.productservice.ProductService;
import com.example.shopping_project.entity.addressentity.AddressEntity;
import com.example.shopping_project.service.addressservice.AddressService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final ReviewService reviewService;
    private final CartItemService cartItemService;
    private final ProductService productService;
    private final AddressService addressService;

    // 카카오맵 JavaScript 키 (없으면 주소 검색만 되고 지도는 안 보임)
    @Value("${kakao.map.js-key:}")
    private String kakaoMapJsKey;

    public OrderController(
            OrderService orderService,
            ReviewService reviewService,
            CartItemService cartItemService,
            ProductService productService,
            AddressService addressService) {

        this.orderService = orderService;
        this.reviewService = reviewService;
        this.cartItemService = cartItemService;
        this.productService = productService;
        this.addressService = addressService;
    }

    // 기존 주문 생성
    @PostMapping("/create")
    public String createOrder(
            @ModelAttribute OrderCreateRequestDTO request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            OrderResponseDTO order =
                    orderService.createOrder(loginUser.getId(), request);

            // 새로고침 시 중복 주문 방지 (PRG 패턴)
            return "redirect:/orders/" + order.getOrderId() + "/complete";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/cart";
        }
    }

    // 주문 완료 화면 (GET이라 새로고침해도 주문이 다시 생성되지 않음)
    @GetMapping("/{orderId}/complete")
    public String orderComplete(
            @PathVariable Long orderId,
            HttpSession session,
            Model model) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        OrderResponseDTO order =
                orderService.getOrderDetail(orderId, loginUser.getId());

        model.addAttribute("order", order);

        return "order/order-complete";
    }

    // 장바구니에서 선택한 상품으로 주문서 화면 이동
    @GetMapping("/form")
    public String orderForm(
            @RequestParam List<Long> cartItemIds,
            HttpSession session,
            Model model) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        List<CartItemEntity> cartItems =
                cartItemService.getSelectedCartItems(
                        loginUser.getId(), cartItemIds);

        model.addAttribute("cartItems", cartItems);
        model.addAttribute("cartItemIds", cartItemIds);
        addDefaultAddressToModel(loginUser.getId(), model);
        addPaymentMethodsToModel(null, model);

        return "order/order-form";
    }

    // 상품 상세 페이지에서 바로구매
    @GetMapping("/buy-now")
    public String buyNowForm(
            @RequestParam Long productId,
            @RequestParam Integer quantity,
            @RequestParam(defaultValue = "false") boolean allergyConfirmed,
            HttpSession session,
            Model model) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        ProductEntity product =
                productService.getActiveProduct(productId);

        addDefaultAddressToModel(loginUser.getId(), model);

        model.addAttribute("buyNowProduct", product);
        model.addAttribute("buyNowQuantity", quantity);
        model.addAttribute("isDirectPurchase", true);
        model.addAttribute("allergyConfirmed", allergyConfirmed);
        addPaymentMethodsToModel(null, model);

        return "order/order-form";
    }

    // 장바구니 상품 주문 처리
    @PostMapping("/create-from-cart")
    public String createOrderFromCart(
            @RequestParam List<Long> cartItemIds,
            @RequestParam String recipient,
            @RequestParam String shippingAddress,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {

            // 선택한 장바구니 상품 조회 및 회원 소유권 확인
            List<CartItemEntity> cartItems =
                    cartItemService.getSelectedCartItems(
                            loginUser.getId(), cartItemIds);

            // 주문 DTO 생성
            OrderCreateRequestDTO request = new OrderCreateRequestDTO();

            request.setRecipient(recipient);
            request.setShippingAddress(shippingAddress);

            List<OrderItemRequestDTO> orderItems = cartItems.stream()
                    .map(cartItem -> {
                        OrderItemRequestDTO item = new OrderItemRequestDTO();

                        item.setProductId(
                                cartItem.getProduct().getProductId());

                        item.setQuantity(cartItem.getQuantity());

                        return item;
                    })
                    .collect(Collectors.toList());

            request.setOrderItems(orderItems);
            request.setPaymentMethod(paymentMethod);

            boolean useKakaoPay = isRealKakaoPay(paymentMethod);
            request.setExternalPayment(useKakaoPay);

            // 기존 주문 서비스로 주문 생성
            OrderResponseDTO order =
                    orderService.createOrder(loginUser.getId(), request);

            // 카카오페이: 결제창으로 이동 (장바구니는 결제 승인 후에 비움)
            if (useKakaoPay) {
                session.setAttribute(KAKAOPAY_CART_KEY + order.getOrderId(),
                        List.copyOf(cartItemIds));

                return redirectToKakaoPay(order.getOrderId(), loginUser.getId());
            }

            // 주문 성공 후 구매한 장바구니 상품만 삭제
            cartItemService.removeSelectedCartItems(
                    loginUser.getId(), cartItemIds);

            // 새로고침 시 중복 주문 방지 (PRG 패턴)
            return "redirect:/orders/" + order.getOrderId() + "/complete";

        } catch (IllegalArgumentException e) {

            // 재고 부족 등 → 주문서로 돌아가서 메시지 표시
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());

            String query = cartItemIds.stream()
                    .filter(Objects::nonNull)
                    .map(id -> "cartItemIds=" + id)
                    .collect(Collectors.joining("&"));

            return "redirect:/orders/form?" + query;
        }
    }

    // 바로구매 주문 처리
    @PostMapping("/create-direct")
    public String createDirectOrder(
            @RequestParam Long productId,
            @RequestParam Integer quantity,
            @RequestParam String recipient,
            @RequestParam String shippingAddress,
            @RequestParam(defaultValue = "false") boolean allergyConfirmed,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        // 주문 생성 직전 서버에서 알레르기 재검사
        String warning = cartItemService.checkAllergy(
                loginUser.getId(), productId);

        // 알레르기 경고가 있는데 아직 확인하지 않은 경우
        if (warning != null && !allergyConfirmed) {

            ProductEntity product =
                    productService.getActiveProduct(productId);

            addDefaultAddressToModel(loginUser.getId(), model);

            model.addAttribute("buyNowProduct", product);
            model.addAttribute("buyNowQuantity", quantity);
            model.addAttribute("isDirectPurchase", true);
            model.addAttribute("allergyConfirmed", false);
            model.addAttribute("allergyWarning", warning);
            addPaymentMethodsToModel(paymentMethod, model);

            return "order/order-form";
        }

        OrderCreateRequestDTO request = new OrderCreateRequestDTO();

        request.setRecipient(recipient);
        request.setShippingAddress(shippingAddress);

        OrderItemRequestDTO item = new OrderItemRequestDTO();
        item.setProductId(productId);
        item.setQuantity(quantity);

        request.setOrderItems(List.of(item));
        request.setPaymentMethod(paymentMethod);

        boolean useKakaoPay = isRealKakaoPay(paymentMethod);
        request.setExternalPayment(useKakaoPay);

        try {
            OrderResponseDTO order =
                    orderService.createOrder(loginUser.getId(), request);

            // 카카오페이: 결제창으로 이동
            if (useKakaoPay) {
                return redirectToKakaoPay(order.getOrderId(), loginUser.getId());
            }

            // 새로고침 시 중복 주문 방지 (PRG 패턴)
            return "redirect:/orders/" + order.getOrderId() + "/complete";

        } catch (IllegalArgumentException e) {

            // 재고 부족 등 → 주문서로 돌아가서 메시지 표시
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());

            return "redirect:/orders/buy-now?productId=" + productId
                    + "&quantity=" + quantity
                    + "&allergyConfirmed=" + allergyConfirmed;
        }
    }

    // 주문 내역
    @GetMapping
    public String orderList(HttpSession session, Model model) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        List<OrderResponseDTO> orders =
                orderService.getOrderList(loginUser.getId());

        model.addAttribute("orders", orders);

        return "order/order-list";
    }

    // 주문 상세
    @GetMapping("/{orderId}")
    public String orderDetail(
            @PathVariable Long orderId,
            HttpSession session,
            Model model) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        OrderResponseDTO order =
                orderService.getOrderDetail(orderId, loginUser.getId());

        Set<Long> reviewedProductIds = new HashSet<>();

        order.getOrderItems().forEach(item -> {
            // 삭제된 상품은 리뷰 여부 확인 생략
            if (item.getProductId() != null
                    && reviewService.hasReview(
                    loginUser.getId(), item.getProductId())) {

                reviewedProductIds.add(item.getProductId());
            }
        });

        model.addAttribute("order", order);
        model.addAttribute("reviewedProductIds", reviewedProductIds);

        return "order/order-detail";
    }

    // 주문 취소
    @PostMapping("/{orderId}/cancel")
    public String cancelOrder(@PathVariable Long orderId,
                              @RequestParam(required = false) String cancelReason,
                              @RequestParam(required = false) String cancelReasonDetail,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            orderService.cancelOrder(orderId, loginUser.getId(),
                    buildCancelReason(cancelReason, cancelReasonDetail));

            redirectAttributes.addFlashAttribute(
                    "message", "주문이 취소되었습니다. 결제 금액은 즉시 환불 처리됩니다."
            );

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage", e.getMessage()
            );
        }

        return "redirect:/orders/" + orderId;
    }

    // ===== 카카오페이 (테스트 결제) =====

    // 결제 승인 후 비울 장바구니 상품 ID를 세션에 잠깐 저장할 때 쓰는 키
    private static final String KAKAOPAY_CART_KEY = "kakaoPayCartItems_";

    // 카카오페이 실결제 사용 여부 (키가 없으면 모의 결제로 처리)
    private boolean isRealKakaoPay(PaymentMethod paymentMethod) {
        return paymentMethod == PaymentMethod.KAKAO_PAY
                && orderService.isKakaoPayEnabled();
    }

    // 결제 준비 요청 후 카카오페이 결제창으로 이동
    // 준비 실패 시 확보한 재고를 돌려놓고 예외를 그대로 던짐 (호출한 쪽에서 주문서로 돌려보냄)
    private String redirectToKakaoPay(Long orderId, Long memberId) {

        try {
            String redirectUrl = orderService.startKakaoPay(orderId, memberId);
            return "redirect:" + redirectUrl;

        } catch (IllegalArgumentException e) {
            orderService.failKakaoPay(orderId, memberId, "카카오페이 결제 준비 실패");
            throw e;
        }
    }

    // 카카오페이 결제 성공 → 승인 요청
    @GetMapping("/kakaopay/approve")
    public String kakaoPayApprove(
            @RequestParam Long orderId,
            @RequestParam("pg_token") String pgToken,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            orderService.approveKakaoPay(orderId, loginUser.getId(), pgToken);

        } catch (IllegalArgumentException e) {
            orderService.failKakaoPay(orderId, loginUser.getId(), "카카오페이 결제 승인 실패");
            session.removeAttribute(KAKAOPAY_CART_KEY + orderId);

            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/orders/" + orderId;
        }

        // 장바구니 주문이었다면 결제 완료 후 장바구니 비우기
        Object cartItemIds = session.getAttribute(KAKAOPAY_CART_KEY + orderId);

        if (cartItemIds instanceof List<?> ids) {
            List<Long> cartIds = ids.stream()
                    .filter(Long.class::isInstance)
                    .map(Long.class::cast)
                    .collect(Collectors.toList());

            if (!cartIds.isEmpty()) {
                cartItemService.removeSelectedCartItems(loginUser.getId(), cartIds);
            }

            session.removeAttribute(KAKAOPAY_CART_KEY + orderId);
        }

        return "redirect:/orders/" + orderId + "/complete";
    }

    // 카카오페이 결제창에서 사용자가 취소
    @GetMapping("/kakaopay/cancel")
    public String kakaoPayCancel(
            @RequestParam Long orderId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        return handleKakaoPayStop(orderId, session, redirectAttributes,
                "카카오페이 결제 취소", "카카오페이 결제를 취소했습니다.");
    }

    // 카카오페이 결제 실패 (시간 초과 등)
    @GetMapping("/kakaopay/fail")
    public String kakaoPayFail(
            @RequestParam Long orderId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        return handleKakaoPayStop(orderId, session, redirectAttributes,
                "카카오페이 결제 실패", "카카오페이 결제에 실패했습니다. 다시 시도해 주세요.");
    }

    private String handleKakaoPayStop(Long orderId,
                                      HttpSession session,
                                      RedirectAttributes redirectAttributes,
                                      String cancelReason,
                                      String message) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        orderService.failKakaoPay(orderId, loginUser.getId(), cancelReason);
        session.removeAttribute(KAKAOPAY_CART_KEY + orderId);

        redirectAttributes.addFlashAttribute("errorMessage", message);

        return "redirect:/orders/" + orderId;
    }

    // 취소 사유 조합 ("기타" 선택 시 직접 입력 내용 사용)
    private String buildCancelReason(String reason, String detail) {

        String trimmedDetail = detail == null ? "" : detail.trim();

        if (reason == null || reason.isBlank()) {
            return trimmedDetail.isEmpty() ? null : trimmedDetail;
        }

        if (trimmedDetail.isEmpty()) {
            return reason.trim();
        }

        return reason.trim() + " - " + trimmedDetail;
    }

    // 결제 수단 목록을 주문서에 전달
    private void addPaymentMethodsToModel(PaymentMethod selected, Model model) {
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("kakaoPayEnabled", orderService.isKakaoPayEnabled());
        model.addAttribute("kakaoMapJsKey", kakaoMapJsKey);
        model.addAttribute("selectedPaymentMethod",
                selected != null ? selected : PaymentMethod.CARD);
    }

    // 기본 배송지 정보를 주문서에 전달
    private void addDefaultAddressToModel(Long memberId, Model model) {

        AddressEntity defaultAddress =
                addressService.getDefaultAddress(memberId);

        model.addAttribute("addresses",
                addressService.getAddressList(memberId));

        String shippingAddress = "";

        String recipient = "";

        if (defaultAddress != null) {

            recipient = defaultAddress.getRecipient();

            shippingAddress =
                    (defaultAddress.getZipcode() != null
                            ? "[" + defaultAddress.getZipcode() + "] "
                            : "")
                            + defaultAddress.getAddress()
                            + (defaultAddress.getAddressDetail() != null
                            && !defaultAddress.getAddressDetail().isBlank()
                            ? " " + defaultAddress.getAddressDetail()
                            : "");
        }

        model.addAttribute("defaultAddress", defaultAddress);
        model.addAttribute("defaultRecipient", recipient);
        model.addAttribute("defaultShippingAddress", shippingAddress);
    }
}
