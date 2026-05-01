package ru.ssau.todo.entity.dto.mapper;

import org.mapstruct.BeforeMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.ssau.todo.entity.Preset;
import ru.ssau.todo.entity.dto.PresetDto;

@Mapper(componentModel = "spring", uses = {AlgorithmMapper.class, UserMapper.class})
public interface PresetMapper {

    @Mapping(target = "algorithmName", ignore = true)
    @Mapping(target = "createdByUsername", ignore = true)
    PresetDto toDto(Preset entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "algorithm", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Preset toEntity(PresetDto dto);

    @BeforeMapping
    default void fillDtoFields(@MappingTarget PresetDto target, Preset entity) {
        if (entity.getAlgorithm() != null) {
            target.setAlgorithmName(entity.getAlgorithm().getName());
        }
        if (entity.getUser() != null) {
            target.setCreatedByUsername(entity.getUser().getUsername());
        }
    }
}