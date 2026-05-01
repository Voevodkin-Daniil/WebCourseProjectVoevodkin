package ru.ssau.todo.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ssau.todo.entity.ProcessedImage;
import ru.ssau.todo.service.ProcessedImageService;

import java.net.MalformedURLException;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/processed")
public class ProcessedImageController {

    private ProcessedImageService processedImageService;

    public ProcessedImageController(ProcessedImageService processedImageService) {
        this.processedImageService = processedImageService;
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> downloadProcessedFile(@PathVariable Long id) throws MalformedURLException {
        ProcessedImage processed = processedImageService.getProcessedById(id);
        Path filePath = Path.of(processed.getStoragePath());
        Resource resource = new UrlResource(filePath.toUri());
        if (!resource.exists() || !resource.isReadable()) {
            throw new RuntimeException("File not found or not readable");
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"processed-" + id + ".png\"")
                .body(resource);
    }
}
