package ru.ssau.todo.entity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlgorithmDto {
    private Long id;

    @NotBlank(message = "Имя алгоритма не может быть пустым")
    private String name;

    private String description;
}
