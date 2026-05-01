package ru.ssau.todo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssau.todo.entity.ProcessedImage;
import java.util.List;

public interface ProcessedImageRepository extends JpaRepository<ProcessedImage, Long> {
    List<ProcessedImage> findByOriginalImage_Id(Long originalImageId);

    void deleteByOriginalImage_Id(Long originalImageId);
}