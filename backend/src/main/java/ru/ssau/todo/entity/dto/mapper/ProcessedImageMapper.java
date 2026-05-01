package ru.ssau.todo.entity.dto.mapper;

import org.mapstruct.BeforeMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.ssau.todo.entity.ProcessedImage;
import ru.ssau.todo.entity.dto.ProcessedImageDto;

@Mapper(componentModel = "spring", uses = {ImageMapper.class, PresetMapper.class})
public interface ProcessedImageMapper {

    @Mapping(target = "originalImageId", ignore = true)
    @Mapping(target = "presetId", ignore = true)
    @Mapping(target = "presetName", ignore = true)
    @Mapping(target = "processedFileUrl", ignore = true)
    ProcessedImageDto toDto(ProcessedImage entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "originalImage", ignore = true)
    @Mapping(target = "preset", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    ProcessedImage toEntity(ProcessedImageDto dto);

    @BeforeMapping
    default void fillDtoFields(@MappingTarget ProcessedImageDto target, ProcessedImage entity) {
        if (entity.getOriginalImage() != null) {
            target.setOriginalImageId(entity.getOriginalImage().getId());
        }
        if (entity.getPreset() != null) {
            target.setPresetId(entity.getPreset().getId());
            String algo = entity.getPreset().getAlgorithm().getName();
            String colorMode = entity.getPreset().getIsColor() ? "цветное" : "ч/б";
            Integer colors = entity.getPreset().getColorCount();
            target.setPresetName(String.format("%s (%s, %d цветов)", algo, colorMode, colors));
        }
        target.setProcessedFileUrl("/processed/" + entity.getId() + "/file");
    }
}