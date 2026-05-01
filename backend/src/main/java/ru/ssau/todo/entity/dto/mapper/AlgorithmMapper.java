package ru.ssau.todo.entity.dto.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.ssau.todo.entity.Algorithm;
import ru.ssau.todo.entity.dto.AlgorithmDto;

@Mapper(componentModel = "spring")
public interface AlgorithmMapper {

    AlgorithmDto toDto(Algorithm entity);

    @Mapping(target = "id", ignore = true)
    Algorithm toEntity(AlgorithmDto dto);
}