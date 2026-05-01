package ru.ssau.todo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssau.todo.entity.Preset;
import java.util.List;

public interface PresetRepository extends JpaRepository<Preset, Long> {
    List<Preset> findByUserId(Long userId);
}