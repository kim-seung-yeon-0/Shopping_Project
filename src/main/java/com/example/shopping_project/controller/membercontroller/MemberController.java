package com.example.shopping_project.controller.membercontroller;

import com.example.shopping_project.dto.memberdto.MemberJoinDto;
import com.example.shopping_project.dto.memberdto.MemberLoginDto;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.service.memberservice.MemberService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

@RequiredArgsConstructor
@Controller
public class MemberController {
    private final MemberService memberService;

    // 회원가입 페이지
    @GetMapping("/signup")
    public String signupForm() {
        return "member/signup";
    }

    @PostMapping("/signup")
    public String signup(MemberJoinDto dto) {
        memberService.join(dto);
        return "redirect:/";
    }

    // 로그인 페이지
    @GetMapping("/login")
    public String loginForm() {
        return "member/login";
    }

    @PostMapping("/login")
    public String login(MemberLoginDto dto, HttpSession session, Model model) {
        MemberEntity member = memberService.login(dto);

        if(member==null) {
            model.addAttribute("error", "아이디 또는 비밀번호가 올바르지 않습니다. 입력한 정보를 다시 확인해 주세요.");
            return "member/login";
        }

        session.setAttribute("loginUser", member);

        return "redirect:/";
    }

    // 로그아웃
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();

    return "redirect:/";
    }

    // 장바구니에서 리다이렉트 시킨 주소와 정확히 일치시켜야 합니다!
//    장바구니 진입시 로그인이 안되어 있다면 다음으로->
    @GetMapping("/member/login")
    public String loginPage() {
        // templates/member/login.html 파일을 화면에 띄워라
        return "member/login";
    }
}
