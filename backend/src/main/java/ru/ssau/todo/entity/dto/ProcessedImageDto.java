package ru.ssau.todo.entity.dto;

import lombok.Data;
import java.time.Instant;

@Data
public class ProcessedImageDto {
    private Long id;

    private Long originalImageId;

    private Long presetId;

    private String presetName;

    private Long fileSize;

    private Integer processingTimeMs;

    private Instant createdAt;

    private String processedFileUrl;
}