package com.example.shopping_project.controller;

import com.example.shopping_project.entity.productentity.ProductEntity;
import com.example.shopping_project.entity.productentity.ProductSort;
import com.example.shopping_project.service.productservice.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private static final int BEST_LIMIT = 8;
    private static final int NEW_LIMIT = 4;

    /** 카테고리명 → 메인 페이지 카테고리 타일 이미지 */
    private static final Map<String, String> CATEGORY_IMAGES = Map.of(
            "사료", "/images/gallery/food-box.jpg",
            "간식", "/images/gallery/snack-box.jpg",
            "장난감", "/images/gallery/toy-box.jpg",
            "산책용품", "/images/gallery/walk-box.jpg",
            "미용·목욕", "/images/gallery/bath-box.jpg",
            "하우스·생활용품", "/images/gallery/house-box.jpg",
            "의류·패션", "/images/gallery/fashion-box.jpg",
            "위생·배변용품", "/images/gallery/hygiene-box.jpg"
    );

    private final ProductService productService;

    public HomeController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 메인(랜딩) 페이지.
     * 상품 목록/필터는 /products 로 이동했으며,
     * 예전 주소(/?categoryId=1 등)로 들어오면 /products 로 그대로 넘겨준다.
     */
    @GetMapping("/")
    public String home(HttpServletRequest request, Model model) {
        String query = request.getQueryString();
        if (query != null && !query.isBlank()) {
            return "redirect:/products?" + query;
        }

        List<ProductEntity> bestProducts = productService.findBestsellers(BEST_LIMIT);
        List<ProductEntity> newProducts = productService
                .searchActive(null, null, null, null, null, ProductSort.LATEST, false, 0)
                .getContent()
                .stream()
                .limit(NEW_LIMIT)
                .toList();

        model.addAttribute("bestProducts", bestProducts);
        model.addAttribute("newProducts", newProducts);
        model.addAttribute("categoryImages", CATEGORY_IMAGES);
        model.addAttribute("isHome", true);
        return "index";
    }
}
