package ru.ssau.todo.entity.dto.mapper;

import org.mapstruct.BeforeMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.ssau.todo.entity.Image;
import ru.ssau.todo.entity.dto.ImageDto;

@Mapper(componentModel = "spring", uses = UserMapper.class)
public interface ImageMapper {

    @Mapping(target = "username", ignore = true)
    ImageDto toDto(Image entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Image toEntity(ImageDto dto);

    @BeforeMapping
    default void setUsername(@MappingTarget ImageDto target, Image entity) {
        if (entity.getUser() != null) {
            target.setUsername(entity.getUser().getUsername());
        }
    }

}