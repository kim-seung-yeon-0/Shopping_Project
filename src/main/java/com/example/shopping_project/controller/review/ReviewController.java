package com.example.shopping_project.controller.review;

import com.example.shopping_project.dto.review.ReviewCreateRequestDTO;
import com.example.shopping_project.dto.review.ReviewResponseDTO;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.service.review.ReviewService;
import jakarta.servlet.http.HttpSession;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/reviews")
public class ReviewController {

    // 한 페이지에 보여줄 리뷰 개수
    private static final int PAGE_SIZE = 5;

    private static final Set<String> SORT_OPTIONS =
            Set.of("latest", "high", "low", "photo");

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    // 상품별 리뷰 목록 (정렬 + 페이징 + 별점 분포)
    @GetMapping("/product/{productId}")
    public String reviewList(
            @PathVariable Long productId,
            @RequestParam(required = false) Long orderItemId,
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "0") int page,
            HttpSession session,
            Model model) {

        if (!SORT_OPTIONS.contains(sort)) {
            sort = "latest";
        }

        Page<ReviewResponseDTO> reviewPage =
                reviewService.getReviewPage(productId, sort, page, PAGE_SIZE);

        // 없는 페이지 번호로 들어오면 마지막 페이지로 보정
        if (reviewPage.getTotalPages() > 0
                && page >= reviewPage.getTotalPages()) {
            reviewPage = reviewService.getReviewPage(
                    productId, sort, reviewPage.getTotalPages() - 1, PAGE_SIZE);
        }

        Double averageRating =
                reviewService.getAverageRating(productId);

        long reviewCount =
                reviewService.getReviewCount(productId);

        Map<Integer, Long> ratingDistribution =
                reviewService.getRatingDistribution(productId);

        model.addAttribute("reviews", reviewPage.getContent());
        model.addAttribute("reviewPage", reviewPage);
        model.addAttribute("sort", sort);
        model.addAttribute("averageRating", averageRating);
        model.addAttribute("reviewCount", reviewCount);
        model.addAttribute("ratingDistribution", ratingDistribution);
        model.addAttribute("photoReviewCount",
                reviewService.getPhotoReviewCount(productId));
        model.addAttribute("productId", productId);

        // 리뷰 작성 폼 표시 여부
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        boolean alreadyReviewed = false;

        if (loginUser != null && orderItemId != null) {
            model.addAttribute("orderItemId", orderItemId);

            alreadyReviewed = reviewService.hasReview(
                    loginUser.getId(), productId
            );
        }

        model.addAttribute("alreadyReviewed", alreadyReviewed);

        return "review/review-list";
    }

    // 리뷰 작성 (사진 첨부 가능)
    @PostMapping("/create")
    public String createReview(
            @RequestParam Long productId,
            @ModelAttribute ReviewCreateRequestDTO request,
            @RequestParam(value = "image", required = false) MultipartFile image,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            reviewService.createReview(loginUser.getId(), request, image);

            redirectAttributes.addFlashAttribute(
                    "message", "리뷰가 등록되었습니다. 소중한 후기 감사합니다!");

            return "redirect:/reviews/product/" + productId;

        } catch (IllegalArgumentException e) {

            // 실패 시 작성 화면으로 돌아가서 메시지 표시
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());

            return "redirect:/reviews/product/" + productId
                    + (request.getOrderItemId() != null
                    ? "?orderItemId=" + request.getOrderItemId()
                    : "");
        }
    }

    // 마이페이지 상품평 수정 화면
    @GetMapping("/edit/{reviewId}")
    public String editReviewForm(
            @PathVariable Long reviewId,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            // 본인 리뷰인지 확인하면서 기존 리뷰 조회
            ReviewResponseDTO review =
                    reviewService.getMyReview(reviewId, loginUser.getId());

            model.addAttribute("review", review);

            return "review/review-edit";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/mypage/reviews";
        }
    }

    // 리뷰 수정 (사진 교체 / 삭제 가능)
    @PostMapping("/update/{reviewId}")
    public String updateReview(
            @PathVariable Long reviewId,
            @RequestParam(required = false) Long productId,
            @RequestParam Integer rating,
            @RequestParam String content,
            @RequestParam(value = "image", required = false) MultipartFile image,
            @RequestParam(defaultValue = "false") boolean removeImage,
            @RequestParam(defaultValue = "false") boolean fromMypage,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            ReviewResponseDTO updated = reviewService.updateReview(
                    reviewId,
                    loginUser.getId(),
                    rating,
                    content,
                    image,
                    removeImage
            );

            redirectAttributes.addFlashAttribute("message", "리뷰가 수정되었습니다.");

            if (fromMypage) {
                return "redirect:/mypage/reviews";
            }

            return "redirect:/reviews/product/"
                    + (productId != null ? productId : updated.getProductId());

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/reviews/edit/" + reviewId;
        }
    }

    // 리뷰 삭제
    @PostMapping("/delete/{reviewId}")
    public String deleteReview(
            @PathVariable Long reviewId,
            @RequestParam(required = false) Long productId,
            @RequestParam(defaultValue = "false") boolean fromMypage,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        try {
            reviewService.deleteReview(reviewId, loginUser.getId());
            redirectAttributes.addFlashAttribute("message", "리뷰가 삭제되었습니다.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        // 마이페이지에서 삭제했거나 상품 정보가 없는 경우
        if (fromMypage || productId == null) {
            return "redirect:/mypage/reviews";
        }

        // 상품 상세 리뷰 페이지에서 삭제한 경우
        return "redirect:/reviews/product/" + productId;
    }
}
