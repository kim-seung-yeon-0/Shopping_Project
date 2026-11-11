package com.example.shopping_project.controller.membercontroller;

import com.example.shopping_project.service.memberservice.MemberService;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@RequiredArgsConstructor
@Controller
public class AdminController {

    private final MemberService memberService;

    // 관리자 페이지에서 회원관리 메뉴 클릭시 이동
    @GetMapping("/admin/members")
    public String adminMemberList(HttpSession session, Model model) {

        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser == null || !"ADMIN".equals(loginUser.getRole())) {
            return "redirect:/";
        }

        List<MemberEntity> memberList = memberService.getAllMembers();
        model.addAttribute("members", memberList);

        return "admin/member-list";
    }

    // 회원 상세 정보 페이지 보기
    @GetMapping("/admin/members/{id}")
    public String adminMemberDetail(@PathVariable("id") Long id, HttpSession session, Model model) {
        // 관리자 권한 체크
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");
        if(loginUser == null || !"ADMIN".equals(loginUser.getRole())) {
            return "redirect:/";
        }

        // DB에서 ID로 회원 정보를 조회해서 모델에 담기
        MemberEntity member = memberService.findById(id);
        model.addAttribute("member", member);

        return "admin/member-detail";
    }

    // 관리자에 의한 회원 강제 탈퇴 처리
    @PostMapping("/admin/members/delete/{id}")
    public String adminDeleteMember(@PathVariable("id") Long id, HttpSession session) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser == null || !"ADMIN".equals(loginUser.getRole())) {
            return "redirect:/";
        }

        // 회원 정보를 찾아서 기존에 만들어둔 deleteMember 메서드 활용 (username 전달)
        MemberEntity targetMember = memberService.findById(id);
        if(targetMember != null) {
            memberService.deleteMember(targetMember.getUsername());
        }

        return "redirect:/admin/members"; // 삭제 후 회원 목록 페이지로 이동
    }
}
