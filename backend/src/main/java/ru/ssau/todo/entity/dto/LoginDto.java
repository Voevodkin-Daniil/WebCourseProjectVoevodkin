package ru.ssau.todo.entity.dto;

import lombok.Data;

@Data
public class LoginDto {
    private String username;
    private String password;
}