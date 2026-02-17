package com.example.bankcards.dto;

import lombok.Data;

@Data
public class JwtRequestDto {
    private String username;
    private String password;
}
