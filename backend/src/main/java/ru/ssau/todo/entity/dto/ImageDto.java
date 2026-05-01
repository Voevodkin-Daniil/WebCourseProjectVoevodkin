package ru.ssau.todo.entity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.time.Instant;

@Data
public class ImageDto {
    private Long id;

    @NotBlank(message = "Имя файла не может быть пустым")
    private String originalFilename;

    private Long fileSize;
    private Instant createdAt;

    private String username;
}
