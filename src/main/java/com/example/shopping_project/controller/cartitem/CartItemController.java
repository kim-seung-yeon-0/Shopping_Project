package com.example.shopping_project.controller.cartitem;

import com.example.shopping_project.entity.cartitem.CartItemEntity;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.service.cartitem.CartItemService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
            @SessionAttribute(name = "loginUser", required = false) MemberEntity loginUser,
            Model model) {

        // 1. 로그인이 되어있지 않다면(세션에 loginUser가 없다면) 로그인 페이지로 이동
        if (loginUser == null) {
            return "redirect:/login";
        }

        // 2. 로그인된 MemberEntity 객체에서 회원 PK(ID) 추출
        Long memberId = loginUser.getId();

        // 3. 해당 회원의 장바구니 목록 조회
        List<CartItemEntity> cartItems = cartItemService.getCartList(memberId);
        model.addAttribute("cartItems", cartItems);

        return "cart/list";
    }


    /**
     * 장바구니 담기 (AJAX 요청용)
     */
    @PostMapping("/add")
    @ResponseBody
    public ResponseEntity<String> addCart(
            @RequestParam("productId") Long productId,
            @RequestParam(name = "quantity", defaultValue = "1") int quantity,
            @RequestParam(name = "force", defaultValue = "false") boolean force, // 💡 알레르기 경고 무시하고 강제 담기 여부 파라미터 추가
            @SessionAttribute(name = "loginUser", required = false) MemberEntity loginUser) {

        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인 후 이용해주세요.");
        }

        try {
            // 서비스로 회원 ID, 상품 ID, 수량과 함께 force 플래그를 전달
            String warningMessage = cartItemService.addCart(loginUser.getId(), productId, quantity, force);

            // 경고 문구가 존재하면(아직 강제 담기 동의를 안 한 상태면) 경고 메시지 리턴 (DB 저장 안 됨)
            if (warningMessage != null) {
                return ResponseEntity.ok(warningMessage);
            }

            return ResponseEntity.ok("장바구니에 담겼습니다.");

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/check-allergy")
    @ResponseBody
    public ResponseEntity<String> checkAllergy(
            @RequestParam Long productId,
            @SessionAttribute(name = "loginUser", required = false)
            MemberEntity loginUser) {

        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("로그인 후 이용해주세요.");
        }

        try {
            String warning = cartItemService.checkAllergy(
                    loginUser.getId(), productId);

            return ResponseEntity.ok(warning == null ? "" : warning);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * 장바구니 수량 변경
     */
    @PostMapping("/update/{id}")
    public String updateCartCount(@PathVariable("id") Long cartItemId, @RequestParam("quantity") int quantity) {
        cartItemService.updateQuantity(cartItemId, quantity);
        return "redirect:/cart";
    }

    /**
     * 장바구니 상품 삭제
     */
    @PostMapping("/delete/{id}")
    public String deleteCartItem(@PathVariable("id") Long cartItemId) {
        cartItemService.removeCartItem(cartItemId);
        return "redirect:/cart";
    }

}