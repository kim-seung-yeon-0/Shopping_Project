package com.example.shopping_project.repository.memberrepository;

import com.example.shopping_project.entity.memberentity.MemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<MemberEntity, Long> {
    MemberEntity findByUsername(String username);
}
