package com.example.shopping_project.service.petservice;

import java.util.List;
import com.example.shopping_project.dto.petdto.PetSaveDto;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.entity.petentity.PetEntity;
import com.example.shopping_project.repository.memberrepository.MemberRepository;
import com.example.shopping_project.repository.petrepository.PetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
@Service
public class PetService {

    private final PetRepository petRepository;
    private final MemberRepository memberRepository;

    // 반려동물 등록
    @Transactional
    public void registerPet(String username, PetSaveDto dto) {

        // 회원 존재 여부 확인
        MemberEntity member = memberRepository.findByUsername(username);

        if(member == null) {
            throw new IllegalStateException("회원 정보를 찾을 수 없습니다.");
        }

        // 체크박스(allergies)가 하나라도 체크되어 있다면 true, 아니면 false
        boolean calculatedHasAllergy = (dto.getAllergies() != null && !dto.getAllergies().isEmpty());

        // 선택된 알러지가 있다면 콤마로 결합, 없으면 null
        String allergyInfoResult = calculatedHasAllergy ? String.join(",", dto.getAllergies()) : null;

        // 반려동물 엔티티 생성
        PetEntity petEntity = new PetEntity(
                member,
                dto.getPetType(),
                dto.getName(),
                dto.getBreed(),
                dto.getBirthDate(),
                dto.getGender(),
                dto.getIsNeutered(),
                dto.getWeight(),
                calculatedHasAllergy,
                allergyInfoResult
        );

        // DB에 반려동물 저장
        petRepository.save(petEntity);
    }

    // 회원의 반려동물 목록 조회
    public List<PetEntity> getPetsByMember(Long memberId) {
        return petRepository.findByMemberId(memberId);
    }

    // 반려동물 삭제
    public void deletePet(Long id) {
        petRepository.deleteById(id);
    }

    // 수정할 때 기존 정보 불러오기용 (ID로 펫 1마리 조회)
    public PetEntity getPetById(Long id) {
        return petRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 반려동물입니다. ID: " + id));
    }

    // 수정 내용 저장
    @Transactional // 데이터 변경이 일어날 때는 꼭 붙여주어야 안전합니다!
    public void updatePet(Long id, PetSaveDto dto) {
        PetEntity pet = petRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 반려동물입니다. ID: " + id));

        // 1. 등록할 때와 마찬가지로 알러지 정보 가공 처리
        boolean calculatedHasAllergy = (dto.getAllergies() != null && !dto.getAllergies().isEmpty());
        String allergyInfoResult = calculatedHasAllergy ? String.join(",", dto.getAllergies()) : null;

        // 2. PetEntity에 만들어두었던 수정용 메서드 호출
        pet.updatePet(
                dto.getPetType(),
                dto.getName(),
                dto.getBreed(),
                dto.getBirthDate(),
                dto.getGender(),
                dto.getIsNeutered(),
                dto.getWeight(),
                calculatedHasAllergy,
                allergyInfoResult
        );
    }
}