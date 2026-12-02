package com.example.shopping_project.dto.cartitem;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CartAddRequestDto {
    private Long productId;
    private int quantity = 1;
    private boolean force = false;
}