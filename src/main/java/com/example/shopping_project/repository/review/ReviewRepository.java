package com.example.shopping_project.repository.review;

import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.entity.Product;
import com.example.shopping_project.entity.order.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // 특정 상품의 리뷰 목록 조회
    List<Review> findByProductOrderByCreatedAtDesc(Product product);

    // 특정 회원이 작성한 리뷰 조회
    List<Review> findByMember(Member member);

    // 상품별 평균 별점 계산
    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.product = :product")
    Double findAverageRatingByProduct(@Param("product") Product product);

    // 상품별 리뷰 개수 조회
    long countByProduct(Product product);
}