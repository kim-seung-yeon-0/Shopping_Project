package com.example.shopping_project.controller.cartitem;

import com.example.shopping_project.entity.cartitem.*;
import com.example.shopping_project.service.cartitem.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartItemController {

    private final CartItemService cartItemService;

    /**
     * 장바구니 페이지 조회
     */
    @GetMapping
    public String viewCart(
            @SessionAttribute(name = "loginMemberId", required = false) Long memberId,
            HttpSession session,
            Model model) {

        //ㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡ 테스트용 id 나중에 삭제할것ㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡ
        if (memberId == null) {
            memberId = 1L;
            session.setAttribute("loginMemberId", memberId);
        }

        List<CartItemEntity> cartItems = cartItemService.getCartList(memberId);
        model.addAttribute("cartItems", cartItems);

        // 지정하신 템플릿 경로 (templates/cart/item/list.html)
        return "cart/list";
    }

    /**
     * 장바구니 담기 (AJAX 요청용)
     */
    @PostMapping("/add")
    @ResponseBody
    public ResponseEntity<String> addCart(
            @RequestParam Long productId,
            @RequestParam(defaultValue = "1") int quantity,
            @SessionAttribute(name = "loginMemberId", required = false) Long memberId,
            HttpSession session) {
//ㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡ 테스트용 id 나중에 삭제할것ㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡㅡ
        if (memberId == null) {
            memberId = 1L;
            session.setAttribute("loginMemberId", memberId);
        }

        cartItemService.addCart(memberId, productId, quantity);
        return ResponseEntity.ok("장바구니에 담겼습니다.");
    }

    /**
     * 장바구니 수량 변경
     */
    @PostMapping("/update/{cartItemId}")
    @ResponseBody
    public ResponseEntity<String> updateQuantity(
            @PathVariable Long cartItemId,
            @RequestParam int quantity) {
        cartItemService.updateQuantity(cartItemId, quantity);
        return ResponseEntity.ok("수량이 변경되었습니다.");
    }

    /**
     * 장바구니 상품 삭제
     */
    @DeleteMapping("/delete/{cartItemId}")
    @ResponseBody
    public ResponseEntity<String> deleteCartItem(@PathVariable Long cartItemId) {
        cartItemService.removeCartItem(cartItemId);
        return ResponseEntity.ok("삭제되었습니다.");
    }
}