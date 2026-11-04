package com.example.shopping_project.repository.wishlist; // 본인 프로젝트 패키지 경로에 맞게 수정하세요

import com.example.shopping_project.entity.wishlist.Wishlist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WishlistRepository extends JpaRepository<Wishlist, Long> {

    // 특정 회원의 전체 위시리스트 목록 조회 (상품 정보와 함께 조인 페치 등을 고려할 수도 있습니다)
    List<Wishlist> findByMemberId(Long memberId);

    // 특정 회원이 특정 상품을 찜했는지 개별 확인 (토글 기능 및 중복 체크용)
//    Optional<Wishlist> findByMemberIdAndProductId(Long memberId, Long productId);
    Optional<Wishlist> findByMemberIdAndProductProductId(
            Long memberId,
            Long productId
    );

    // 특정 상품이 찜된 총 횟수 등을 나중에 집계하고 싶을 때 사용할 수 있는 메서드
    long countByProductProductId(Long productId);
}