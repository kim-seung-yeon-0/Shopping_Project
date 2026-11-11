package com.example.shopping_project.service.cartitem;

import com.example.shopping_project.entity.cartitem.CartItemEntity;
import com.example.shopping_project.entity.petentity.PetEntity;
import com.example.shopping_project.entity.productentity.CategoryEntity;
import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.repository.cartitem.CartItemRepository;
import com.example.shopping_project.repository.petrepository.PetRepository;
import com.example.shopping_project.repository.productrepository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CartItemService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final PetRepository petRepository;

    @Transactional
    public String addCart(Long memberId, Long productId, int quantity, boolean force) {

        if (quantity <= 0) {
            throw new IllegalArgumentException("수량은 1개 이상이어야 합니다.");
        }

        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 상품입니다."));

        // 🐾 식품/간식 카테고리인 경우에만 반려동물 알레르기 검사 실행
        CategoryEntity categoryEntity = product.getCategory();
        String categoryName = (categoryEntity != null) ? categoryEntity.getCategoryName() : "";
        boolean isFoodOrSnack = categoryName.contains("사료") || categoryName.contains("간식") || categoryName.contains("식품");

        StringBuilder warningMsg = new StringBuilder();

        if (isFoodOrSnack) {
            List<PetEntity> pets = petRepository.findByMemberId(memberId);

            for (PetEntity pet : pets) {
                if (Boolean.TRUE.equals(pet.getHasAllergy()) && pet.getAllergyInfo() != null) {
                    String[] petAllergies = pet.getAllergyInfo().split(",");

                    for (String petAllergy : petAllergies) {
                        String trimmedPetAllergy = petAllergy.trim();
                        if (!trimmedPetAllergy.isEmpty()) {

                            String productAllergies = product.getAllergyInfo();
                            boolean isCheckedMatched = productAllergies != null && productAllergies.contains(trimmedPetAllergy);
                            boolean isNameMatched = product.getProductName() != null && product.getProductName().contains(trimmedPetAllergy);
                            boolean isDescMatched = product.getDescription() != null && product.getDescription().contains(trimmedPetAllergy);

                            if (isCheckedMatched || isNameMatched || isDescMatched) {
                                warningMsg.append(String.format("⚠️ [알레르기 경고]\n반려동물 '%s'(이)가 '%s' 알레르기가 있는데, 이 상품에 해당 성분이 포함되어 있습니다!\n\n",
                                        pet.getName(), trimmedPetAllergy));
                            }
                        }
                    }
                }
            }
        }

        // 💡 경고가 있고, 사용자가 아직 강제 담기(force)에 동의하지 않았다면 여기서 즉시 중단 (DB 저장 안 함)
        if (warningMsg.length() > 0 && !force) {
            return warningMsg.toString().trim();
        }

        // --- 여기부터는 경고가 없거나 사용자가 '그래도 담기'를 눌러 force=true가 된 경우에만 실행됨 ---
        Optional<CartItemEntity> existingItem = cartItemRepository.findByMemberIdAndProduct_ProductId(memberId, productId);

        int currentCartQuantity = existingItem.map(CartItemEntity::getQuantity).orElse(0);
        int totalQuantity = currentCartQuantity + quantity;

        if (product.getStock() < totalQuantity) {
            throw new IllegalArgumentException("재고가 부족합니다. (현재 남은 재고: " + product.getStock() + "개)");
        }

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

        return null; // 정상 완료 시 null 반환
    }

    // 특정 회원의 장바구니 목록 조회 (알레르기 경고 태그 및 툴팁 계산 포함)
    public List<CartItemEntity> getCartList(Long memberId) {
        List<CartItemEntity> cartItems = cartItemRepository.findByMemberId(memberId);
        List<PetEntity> pets = petRepository.findByMemberId(memberId);

        if (pets.isEmpty()) {
            return cartItems;
        }

        for (CartItemEntity item : cartItems) {
            ProductEntity product = item.getProduct();
            if (product == null) continue;

            // 🐾 사료/간식류(식품)가 아니면 알레르기 검사 스킵
            CategoryEntity categoryEntity = product.getCategory();
            String categoryName = (categoryEntity != null) ? categoryEntity.getCategoryName() : "";
            boolean isFoodOrSnack = categoryName.contains("사료") || categoryName.contains("간식") || categoryName.contains("식품");

            if (!isFoodOrSnack) {
                continue;
            }

            // 💡 펫 이름별로 알레르기 성분을 묶어줄 Map
            Map<String, List<String>> petAllergyMap = new LinkedHashMap<>();

            for (PetEntity pet : pets) {
                if (Boolean.TRUE.equals(pet.getHasAllergy()) && pet.getAllergyInfo() != null) {
                    String[] petAllergies = pet.getAllergyInfo().split(",");

                    for (String petAllergy : petAllergies) {
                        String trimmedPetAllergy = petAllergy.trim();
                        if (!trimmedPetAllergy.isEmpty()) {

                            String productAllergies = product.getAllergyInfo();
                            boolean isCheckedMatched = productAllergies != null && productAllergies.contains(trimmedPetAllergy);
                            boolean isNameMatched = product.getProductName() != null && product.getProductName().contains(trimmedPetAllergy);
                            boolean isDescMatched = product.getDescription() != null && product.getDescription().contains(trimmedPetAllergy);

                            if (isCheckedMatched || isNameMatched || isDescMatched) {
                                petAllergyMap.computeIfAbsent(pet.getName(), k -> new ArrayList<>()).add(trimmedPetAllergy);
                            }
                        }
                    }
                }
            }

            // 💡 펫 이름 요약 텍스트와 마우스 오버용 툴팁 텍스트 생성
            if (!petAllergyMap.isEmpty()) {
                List<String> petNames = new ArrayList<>();
                StringBuilder tooltipStr = new StringBuilder("⚠️ 알레르기 상세 정보:\n");

                petAllergyMap.forEach((petName, allergies) -> {
                    petNames.add(petName);
                    String allergyJoined = String.join(", ", allergies);
                    tooltipStr.append(String.format("- %s: %s\n", petName, allergyJoined));
                });

                String joinedNames = String.join(", ", petNames);
                item.setAllergyWarning("🚨 " + joinedNames + " 알레르기 주의!");
                item.setAllergyTooltip(tooltipStr.toString().trim());
            }
        }

        return cartItems;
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
    public List<CartItemEntity> getSelectedCartItems(Long memberId, List<Long> cartItemIds) {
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
        List<CartItemEntity> cartItems = getSelectedCartItems(memberId, cartItemIds);
        cartItemRepository.deleteAll(cartItems);
    }
}