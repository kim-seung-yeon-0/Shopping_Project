package com.example.shopping_project.repository.wishlist;

import com.example.shopping_project.entity.wishlist.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    // 🔴 수정: 페치 조인을 사용하여 위시리스트와 상품 정보를 한 번에 함께 조회
    @Query("SELECT w FROM Wishlist w JOIN FETCH w.product WHERE w.member.id = :memberId")
    List<Wishlist> findByMember_Id(@Param("memberId") Long memberId);

<<<<<<< HEAD
    // 특정 회원이 특정 상품을 찜했는지 개별 확인 (토글 기능 및 중복 체크용)
//    Optional<Wishlist> findByMemberIdAndProductId(Long memberId, Long productId);
    Optional<Wishlist> findByMemberIdAndProductProductId(
            Long memberId,
            Long productId
    );

    // 특정 상품이 찜된 총 횟수 등을 나중에 집계하고 싶을 때 사용할 수 있는 메서드
    long countByProductProductId(Long productId);
=======
    Optional<Wishlist> findByMemberIdAndProduct_ProductId(Long memberId, Long productId);

    long countByProduct_ProductId(Long productId);
>>>>>>> origin/feature/cartitem
}