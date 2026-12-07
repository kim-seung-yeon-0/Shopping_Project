package com.example.shopping_project.controller.order;

import com.example.shopping_project.controller.review.AdminReviewController;
import com.example.shopping_project.controller.review.ReviewController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

// 주문/리뷰 화면에서 처리하지 못한 오류 → 하얀 에러 페이지 대신 안내 화면
// (다른 팀원 컨트롤러에는 영향 없도록 주문/리뷰 컨트롤러로 범위 제한)
@ControllerAdvice(assignableTypes = {
        OrderController.class,
        AdminOrderController.class,
        ReviewController.class,
        AdminReviewController.class
})
public class OrderReviewExceptionHandler {

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public String handleError(RuntimeException e,
                              HttpServletRequest request,
                              Model model) {

        String referer = request.getHeader("Referer");

        model.addAttribute("errorMessage", e.getMessage() != null
                ? e.getMessage()
                : "요청을 처리하는 중 문제가 발생했습니다.");
        model.addAttribute("backUrl", referer);

        return "order/error";
    }
}
