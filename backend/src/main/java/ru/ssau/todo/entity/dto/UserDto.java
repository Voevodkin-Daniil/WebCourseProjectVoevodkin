package ru.ssau.todo.entity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.time.Instant;
import java.util.List;

@Data
public class UserDto {
    private Long id;

    @NotBlank(message = "Имя не может быть пустым")
    private String username;

    private Instant createdAt;

    private List<String> roles;
}
