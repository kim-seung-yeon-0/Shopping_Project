package com.example.shopping_project.dto.memberdto;

import lombok.Data;

@Data
public class MemberJoinDto {
    private String username;
    private String password;
    private String name;
    private String email;
    private String phone;
}
