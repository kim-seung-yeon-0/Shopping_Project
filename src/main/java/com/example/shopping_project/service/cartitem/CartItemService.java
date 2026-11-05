package com.example.shopping_project.service.cartitem;

import com.example.shopping_project.entity.cartitem.CartItemEntity;
import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.repository.cartitem.CartItemRepository;
import com.example.shopping_project.repository.productrepository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartItemService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    /**
     * 장바구니 담기 (이미 담긴 상품이면 수량 추가)
     */
    @Transactional
    public void addCart(Long memberId, Long productId, int quantity) {
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 상품입니다."));

        Optional<CartItemEntity> existingItem = cartItemRepository.findByMemberIdAndProduct_ProductId(memberId, productId);

        // 💡 1. 최종적으로 담게 될 총 수량 계산 (기존 장바구니 수량 + 이번에 추가할 수량)
        int currentCartQuantity = existingItem.map(CartItemEntity::getQuantity).orElse(0);
        int totalQuantity = currentCartQuantity + quantity;

        // 💡 2. 재고 초과 여부 서버 검증
        if (product.getStock() < totalQuantity) {
            throw new IllegalArgumentException("재고가 부족합니다. (현재 남은 재고: " + product.getStock() + "개)");
        }

        if (existingItem.isPresent()) {
            CartItemEntity cartItem = existingItem.get();
            cartItem.setQuantity(totalQuantity); // 계산된 총 수량 반영
        } else {
            CartItemEntity cartItem = new CartItemEntity();
            cartItem.setMemberId(memberId);
            cartItem.setProduct(product);
            cartItem.setQuantity(quantity);
            cartItemRepository.save(cartItem);
        }
    }

    /**
     * 특정 회원의 장바구니 목록 조회
     */
    public List<CartItemEntity> getCartList(Long memberId) {
        return cartItemRepository.findByMemberId(memberId);
    }

    /**
     * 장바구니 상품 수량 변경
     */
    @Transactional
    public void updateQuantity(Long cartItemId, int quantity) {
        CartItemEntity cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new IllegalArgumentException("해당 장바구니 상품이 존재하지 않습니다."));

        // 💡 연결된 상품 정보 가져오기
        ProductEntity product = cartItem.getProduct();

        // 💡 변경하려는 수량이 상품 재고보다 많을 경우 예외 발생
        if (product != null && product.getStock() < quantity) {
            throw new IllegalArgumentException("재고가 부족합니다. (현재 남은 재고: " + product.getStock() + "개)");
        }

        if (quantity > 0) {
            cartItem.setQuantity(quantity);
        }
    }

    /**
     * 장바구니 상품 개별 삭제
     */
    @Transactional
    public void removeCartItem(Long cartItemId) {
        cartItemRepository.deleteById(cartItemId);
    }
}