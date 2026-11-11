package com.example.shopping_project.controller.support;


import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SupportController {

    // 이용약관 페이지
    @GetMapping("/terms")
    public String terms() {
        return "support/terms"; // templates/support/terms.html
    }

    // 개인정보처리방침 페이지
    @GetMapping("/privacy")
    public String privacy() {
        return "support/privacy"; // templates/support/privacy.html
    }

    // 고객센터 페이지
    @GetMapping("/support")
    public String support() {
        return "support/support"; // templates/support/support.html
    }
}