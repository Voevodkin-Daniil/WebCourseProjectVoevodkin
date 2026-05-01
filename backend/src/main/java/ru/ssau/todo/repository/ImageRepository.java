package ru.ssau.todo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssau.todo.entity.Image;
import java.util.List;

public interface ImageRepository extends JpaRepository<Image, Long> {
    List<Image> findByUserIdOrderByCreatedAtDesc(Long userId);
}