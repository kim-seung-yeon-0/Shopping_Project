package com.example.shopping_project.dto.review;

import java.time.LocalDateTime;

public class ReviewResponseDTO {

    private Long reviewId;
    private String memberName;
    private String productName;
    private Integer rating;
    private String content;
    private LocalDateTime createdAt;
    private Long productId;
    private String imageUrl;

    public ReviewResponseDTO(Long reviewId, String memberName,
                             String productName, Integer rating,
                             String content, LocalDateTime createdAt) {
        this.reviewId = reviewId;
        this.memberName = memberName;
        this.productName = productName;
        this.rating = rating;
        this.content = content;
        this.createdAt = createdAt;
    }

    public Long getReviewId() {
        return reviewId;
    }

    public String getMemberName() {
        return memberName;
    }

    public String getProductName() {
        return productName;
    }

    public Integer getRating() {
        return rating;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // 상품 ID, 리뷰 사진 포함 생성자
    public ReviewResponseDTO(Long reviewId, String memberName,
                             String productName, Integer rating,
                             String content, LocalDateTime createdAt,
                             Long productId, String imageUrl) {
        this(reviewId, memberName, productName, rating, content, createdAt);
        this.productId = productId;
        this.imageUrl = imageUrl;
    }

    public Long getProductId() {
        return productId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

}
