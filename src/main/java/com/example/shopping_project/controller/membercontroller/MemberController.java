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

import java.util.List;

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
    public String signup(MemberJoinDto dto, Model model) {

        try {
            memberService.join(dto);
        } catch (IllegalStateException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "member/signup";
        }

        return "redirect:/login";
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

    // 마이페이지 이동
    @GetMapping("/mypage")
    public String mypage(HttpSession session, Model model) {
        Object loginUser = session.getAttribute("loginUser");

        if(loginUser==null) {
            return "redirect:/login";
        }

        model.addAttribute("member", loginUser);;
        return "member/mypage";
    }

    // 회원 탈퇴 처리
    @PostMapping("/delete-member")
    public String deleteMember(HttpSession session) {

        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser != null) {
            memberService.deleteMember(loginUser.getUsername());
            session.invalidate();
        }

        return "redirect:/";
    }

    // 회원정보 수정
    @GetMapping("/mypage/edit")
    public String editForm(HttpSession session, Model model) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser == null) {
            return "redirect:/login";
        }

        model.addAttribute("member", loginUser);
        return "member/edit";
    }

    @PostMapping("/mypage/edit")
    public String updateMember(String password, String email, String phone, HttpSession session) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser != null) {
            memberService.updateMember(loginUser.getUsername(), password, email, phone);

            MemberEntity updateUser = memberService.findByUsername(loginUser.getUsername());
            session.setAttribute("loginUser", updateUser);
        }

        return "redirect:/mypage";
    }

    // 관리자용 회원 목록 페이지 이동
    @GetMapping("/admin/member-list")
    public String adminMemberList(HttpSession session, Model model) {

        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null || !"ADMIN".equals(loginUser.getRole())) {
            return "redirect:/";
        }

        List<MemberEntity> memberList = memberService.getAllMembers();
        model.addAttribute("members", memberList);

        return "admin/member-list";
    }

    // 장바구니에서 리다이렉트 시킨 주소와 정확히 일치시켜야 합니다!
//    장바구니 진입시 로그인이 안되어 있다면 다음으로->
    @GetMapping("/member/login")
    public String loginPage() {
        // templates/member/login.html 파일을 화면에 띄워라
        return "member/login";
    }
}
