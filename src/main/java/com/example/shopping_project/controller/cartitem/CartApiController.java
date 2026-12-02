package com.example.shopping_project.controller.cartitem;

import com.example.shopping_project.dto.cartitem.CartAddRequestDto;
import com.example.shopping_project.dto.cartitem.CartAddResponseDto;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.service.cartitem.CartItemService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartApiController {

    private final CartItemService cartItemService;

    @PostMapping("/items")
    public ResponseEntity<CartAddResponseDto> addCartItem(
            @RequestBody CartAddRequestDto request,
            @SessionAttribute(name = "loginUser", required = false) MemberEntity loginUser
    ) {
        if (loginUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(CartAddResponseDto.success("로그인 후 이용해주세요."));
        }

        try {
            String warningMessage = cartItemService.addCart(
                    loginUser.getId(),
                    request.getProductId(),
                    request.getQuantity(),
                    request.isForce()
            );

            if (warningMessage != null && !request.isForce()) {
                return ResponseEntity.ok(CartAddResponseDto.warning(warningMessage));
            }

            return ResponseEntity.ok(
                    CartAddResponseDto.success("장바구니에 정상적으로 담겼습니다.")
            );
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(CartAddResponseDto.success(e.getMessage()));
        }
    }
}