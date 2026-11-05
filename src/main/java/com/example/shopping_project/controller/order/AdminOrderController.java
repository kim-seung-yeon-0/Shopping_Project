package com.example.shopping_project.controller.order;

import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.service.order.OrderService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // 관리자 주문 목록
    @GetMapping
    public String orderList(HttpSession session, Model model) {

        MemberEntity loginUser =
                (MemberEntity) session.getAttribute("loginUser");

        // 로그인하지 않은 경우
        if (loginUser == null) {
            return "redirect:/login";
        }

        // 관리자가 아닌 경우
        if (!"ADMIN".equals(loginUser.getRole())) {
            return "redirect:/";
        }

        model.addAttribute(
                "orders",
                orderService.getAllOrderList()
        );

        return "admin/order-list";
    }
}