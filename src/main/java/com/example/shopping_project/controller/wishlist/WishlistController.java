package com.example.shopping_project.controller.wishlist; // 본인 프로젝트 패키지 경로에 맞게 수정하세요

import com.example.shopping_project.entity.wishlist.Wishlist;
import com.example.shopping_project.service.wishlist.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@RequestMapping("/wishlist") // 공통 주소 설정
public class WishlistController {

    private final WishlistService wishlistService;

    // 예시: 브라우저에서 /wishlist 접속했을 때
    @GetMapping
    public String wishlistPage() {
        return "wishlist/list"; // 연결할 HTML 파일 경로
    }


    @PostMapping("/api/wishlist/{productId}")
    @ResponseBody
    public ResponseEntity<Object> toggleWishlist(@PathVariable Long productId, Principal principal) {
        // 로그인 체크
        if (principal == null) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "로그인이 필요합니다.");
            return ResponseEntity.status(401).body(response);
        }

        Long memberId = getMemberIdFromPrincipal(principal);

        boolean isWished = wishlistService.toggleWishlist(memberId, productId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("isWished", isWished);
        response.put("message", isWished ? "위시리스트에 담겼습니다." : "위시리스트에서 취소되었습니다.");

        return ResponseEntity.ok(response);
    }

    /**
     * 내 위시리스트 페이지 이동
     */
    @GetMapping("/wishlist")
    public String wishlistPage(Principal principal, Model model) {
        if (principal == null) {
            return "redirect:/members/login"; // 로그인 페이지로 리다이렉트
        }

        Long memberId = getMemberIdFromPrincipal(principal);
        List<Wishlist> wishlists = wishlistService.getWishlistByMember(memberId);

        model.addAttribute("wishlists", wishlists);
        return "wishlist/list"; // templates/wishlist/list.html 파일 경로
    }

    // 보조 메서드: 로그인 정보에서 회원 번호(Long)를 추출하는 로직 (프로젝트 구현 방식에 맞게 수정 필요)
    private Long getMemberIdFromPrincipal(Principal principal) {
        // 장바구니 기능 구현할 때 쓰셨던 회원 번호 조회 방식이 있다면 그대로 적용하시면 됩니다!
        return 1L; // 임시 반환값
    }
}