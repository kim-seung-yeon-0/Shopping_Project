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

        if (existingItem.isPresent()) {
            CartItemEntity cartItem = existingItem.get();
            cartItem.setQuantity(cartItem.getQuantity() + quantity);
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