package ru.ssau.todo.entity.dto.mapper;

import org.mapstruct.BeforeMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.entity.Role;
import ru.ssau.todo.entity.dto.UserDto;
import ru.ssau.todo.entity.dto.RegistrationDto;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "roles", ignore = true)
    UserDto toDto(User entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "roles", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "presets", ignore = true)
    User toEntity(RegistrationDto dto);

    @BeforeMapping
    default void mapRoles(@MappingTarget UserDto target, User entity) {
        if (entity.getRoles() != null) {
            target.setRoles(
                    entity.getRoles().stream()
                            .map(Role::getName)
                            .toList()
            );
        }
    }
}