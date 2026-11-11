package com.example.shopping_project.service.cartitem;

import com.example.shopping_project.entity.cartitem.CartItemEntity;
import com.example.shopping_project.entity.petentity.PetEntity;
import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.repository.cartitem.CartItemRepository;
import com.example.shopping_project.repository.petrepository.PetRepository;
import com.example.shopping_project.repository.productrepository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartItemService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final PetRepository petRepository; // 1. 펫 리포지토리 주입 추가

    @Transactional
    public String addCart(Long memberId, Long productId, int quantity) {

        if (quantity <= 0) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다.");
        }

        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 상품입니다."));

        Optional<CartItemEntity> existingItem = cartItemRepository.findByMemberIdAndProduct_ProductId(memberId, productId);

        int currentCartQuantity = existingItem.map(CartItemEntity::getQuantity).orElse(0);
        int totalQuantity = currentCartQuantity + quantity;

        // 기존 재고 검증 로직 (그대로 유지)
        if (product.getStock() < totalQuantity) {
            throw new IllegalArgumentException("재고가 부족합니다. (현재 남은 재고: " + product.getStock() + "개)");
        }

        // ==========================================
        // 🐾 [추가된 부분] 내 정보(반려동물) 알레르기 성분 대조 로직
        // ==========================================
        List<PetEntity> pets = petRepository.findByMemberId(memberId);
        StringBuilder warningMsg = new StringBuilder();

        for (PetEntity pet : pets) {
            if (Boolean.TRUE.equals(pet.getHasAllergy()) && pet.getAllergyInfo() != null) {
                String[] allergies = pet.getAllergyInfo().split(",");
                for (String allergy : allergies) {
                    String trimmedAllergy = allergy.trim();
                    if (!trimmedAllergy.isEmpty()) {
                        boolean isNameMatched = product.getProductName() != null && product.getProductName().contains(trimmedAllergy);
                        boolean isDescMatched = product.getDescription() != null && product.getDescription().contains(trimmedAllergy);

                        if (isNameMatched || isDescMatched) {
                            warningMsg.append(String.format("⚠️ [알레르기 경고]\n반려동물 '%s'(이)가 '%s' 알레르기가 있는데, 이 상품에 해당 성분이 포함되어 있습니다!\n\n",
                                    pet.getName(), trimmedAllergy));
                        }
                    }
                }
            }
        }
        // ==========================================

        // 기존 장바구니 저장/수량증가 로직 (그대로 유지)
        if (existingItem.isPresent()) {
            CartItemEntity cartItem = existingItem.get();
            cartItem.setQuantity(totalQuantity);
        } else {
            CartItemEntity cartItem = new CartItemEntity();
            cartItem.setMemberId(memberId);
            cartItem.setProduct(product);
            cartItem.setQuantity(quantity);
            cartItemRepository.save(cartItem);
        }

        // 경고 문구가 있으면 문구 반환, 없으면 null 반환
        return warningMsg.length() > 0 ? warningMsg.toString().trim() : null;
    }

    // 특정 회원의 장바구니 목록 조회
    public List<CartItemEntity> getCartList(Long memberId) {
        return cartItemRepository.findByMemberId(memberId);
    }

    // 장바구니 상품 수량 변경
    @Transactional
    public void updateQuantity(Long cartItemId, int quantity) {

        CartItemEntity cartItem = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new IllegalArgumentException("해당 장바구니 상품이 존재하지 않습니다."));

        ProductEntity product = cartItem.getProduct();

        if (product != null && product.getStock() < quantity) {
            throw new IllegalArgumentException("재고가 부족합니다. (현재 남은 재고: " + product.getStock() + "개)");
        }

        if (quantity > 0) {
            cartItem.setQuantity(quantity);
        }
    }

    // 장바구니 상품 개별 삭제
    @Transactional
    public void removeCartItem(Long cartItemId) {
        cartItemRepository.deleteById(cartItemId);
    }

    // 주문할 장바구니 상품 조회 (회원 소유권 확인)
    public List<CartItemEntity> getSelectedCartItems(
            Long memberId, List<Long> cartItemIds) {

        if (cartItemIds == null || cartItemIds.isEmpty()) {
            throw new IllegalArgumentException("구매할 상품을 선택해주세요.");
        }

        Set<Long> selectedIds = new HashSet<>(cartItemIds);

        if (selectedIds.size() != cartItemIds.size()) {
            throw new IllegalArgumentException("중복된 장바구니 항목이 있습니다.");
        }

        List<CartItemEntity> cartItems = cartItemRepository.findAllById(selectedIds);

        if (cartItems.size() != selectedIds.size()) {
            throw new IllegalArgumentException("장바구니 상품을 찾을 수 없습니다.");
        }

        boolean hasOtherMemberItem = cartItems.stream()
                .anyMatch(item -> !item.getMemberId().equals(memberId));

        if (hasOtherMemberItem) {
            throw new IllegalArgumentException("잘못된 장바구니 접근입니다.");
        }

        return cartItems;
    }

    // 주문 완료 후 구매한 장바구니 상품 삭제
    @Transactional
    public void removeSelectedCartItems(Long memberId, List<Long> cartItemIds) {

        List<CartItemEntity> cartItems =
                getSelectedCartItems(memberId, cartItemIds);

        cartItemRepository.deleteAll(cartItems);
    }
}