package com.example.shopping_project.repository.order;

import com.example.shopping_project.entity.order.Order;
import com.example.shopping_project.entity.memberentity.MemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    // 회원의 전체 주문 내역 조회 (최신순)
    List<Order> findByMemberOrderByOrderedAtDesc(MemberEntity member);

    // 주문 번호로 주문 조회
    Optional<Order> findByOrderNumber(String orderNumber);
}