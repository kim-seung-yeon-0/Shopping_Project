package com.example.shopping_project.repository.product;

import com.example.shopping_project.entity.product.ProductEntity; // 👈 이 부분이 반드시 있어야 합니다!
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<ProductEntity, Long> {
}
