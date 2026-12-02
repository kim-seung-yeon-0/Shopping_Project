package com.example.shopping_project.dto.cartitem;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

@Getter
@AllArgsConstructor
public class CartAddResponseDto {
    private boolean needConfirm;
    private String message;
    private List<String> allergens;

    public static CartAddResponseDto warning(String warningMessage) {
        return new CartAddResponseDto(true, warningMessage, Collections.emptyList());
    }

    public static CartAddResponseDto success(String message) {
        return new CartAddResponseDto(false, message, Collections.emptyList());
    }
}