package com.example.shopping_project.controller.petcontroller;

import com.example.shopping_project.dto.petdto.PetSaveDto;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.entity.petentity.PetEntity;
import com.example.shopping_project.service.petservice.PetService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RequiredArgsConstructor
@Controller
public class PetController {
    private final PetService petService;
    // 내 반려동물 메뉴 추가_261109
    @GetMapping("/mypage/pets")
    public String petList(HttpSession session, Model model) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser == null) {
            return "redirect:/login";
        }

        List<PetEntity> pets = petService.getPetsByMember(loginUser.getId());
        model.addAttribute("pets", pets);

        model.addAttribute("currentMenu", "pets");

        return "pet/pet-list";

    }

    // 반려동물 등록 페이지 이동
    @GetMapping("/mypage/pets/new")
    public String petForm(HttpSession session, Model model) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser == null) {
            return "redirect:/login";
        }

        model.addAttribute("currentMenu", "pets");

        return "pet/pet-form";

    }

    // 반려동물 등록 저장
    @PostMapping("/mypage/pets/add")
    public String addPet(PetSaveDto dto, HttpSession session) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if(loginUser == null) {
            return "redirect:/login";
        }

        petService.registerPet(loginUser.getUsername(), dto);

        return "redirect:/mypage/pets";

    }

    // 반려동물 삭제 처리
    @GetMapping("/mypage/pets/delete")
    public String deletePet(@RequestParam("id") Long id, HttpSession session) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        // 서비스 또는 리포지토리를 통해 삭제 실행
        petService.deletePet(id); // 만약 서비스에 메서드가 없다면 petRepository.deleteById(id);를 쓰셔도 됩니다!

        return "redirect:/mypage/pets";

    }

    // 수정 페이지 이동
    @GetMapping("/mypage/pets/edit")
    public String editPetForm(@RequestParam("id") Long id, HttpSession session, Model model) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        // 기존 펫 정보를 가져와서 폼에 전달
        PetEntity pet = petService.getPetById(id);
        model.addAttribute("pet", pet);

        model.addAttribute("currentMenu", "pets");

        return "pet/pet-edit"; // 수정용 HTML 파일 (아래에서 만들 예정입니다)

    }

    // 수정 내용 저장
    @PostMapping("/mypage/pets/edit")
    public String updatePet(@RequestParam("id") Long id, PetSaveDto dto, HttpSession session) {
        MemberEntity loginUser = (MemberEntity) session.getAttribute("loginUser");

        if (loginUser == null) {
            return "redirect:/login";
        }

        petService.updatePet(id, dto);

        return "redirect:/mypage/pets";

    }
}
