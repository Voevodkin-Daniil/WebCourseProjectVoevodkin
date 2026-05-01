package ru.ssau.todo.entity.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.Instant;

@Data
public class PresetDto {
    private Long id;

    @NotNull(message = "Алгоритм обязателен")
    private String algorithmName;

    @Min(value = 2, message = "Количество цветов не менее 2")
    private Integer colorCount;

    @NotNull(message = "Укажите, цветное или ч/б")
    private Boolean isColor;

    private Instant createdAt;

    private String createdByUsername;
}