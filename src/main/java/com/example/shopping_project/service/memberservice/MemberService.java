package com.example.shopping_project.service.memberservice;

import com.example.shopping_project.dto.memberdto.MemberJoinDto;
import com.example.shopping_project.dto.memberdto.MemberLoginDto;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import com.example.shopping_project.repository.memberrepository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class MemberService {

    private final MemberRepository memberRepository;

    public void join(MemberJoinDto dto) {
        MemberEntity memberEntity = new MemberEntity(
                dto.getUsername(),
                dto.getPassword(),
                dto.getName(),
                dto.getEmail(),
                dto.getPhone()
        );
        memberRepository.save(memberEntity);
    }

    public MemberEntity login(MemberLoginDto dto) {
        MemberEntity member = memberRepository.findByUsername(dto.getUsername());

        if(member==null || !member.getPassword().equals(dto.getPassword())) {
            return null;
        }

        return member;
    }
}
