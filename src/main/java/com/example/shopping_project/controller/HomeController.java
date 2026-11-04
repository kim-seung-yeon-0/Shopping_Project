package com.example.shopping_project.controller;


import com.example.shopping_project.entity.memberentity.MemberEntity;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser != null) {
            model.addAttribute("loginUser", loginUser);
        }

        return "index";
    }

    // 메인 페이지
//    @GetMapping("/")
//    public String home() {
//        return "index";
//    }

    // 로그인 페이지
//    @GetMapping("/login")
//    public String login() {
//        return "login";
//    }

    // 회원가입 페이지
//    @GetMapping("/signup")
//    public String signup() {
//        return "signup";
//    }
}
