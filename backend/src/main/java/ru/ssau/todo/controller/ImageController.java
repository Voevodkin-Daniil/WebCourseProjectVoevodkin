package ru.ssau.todo.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import ru.ssau.todo.entity.Image;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.entity.dto.ImageDto;
import ru.ssau.todo.entity.dto.ProcessedImageDto;
import ru.ssau.todo.entity.dto.mapper.ImageMapper;
import ru.ssau.todo.repository.UserRepository;
import ru.ssau.todo.service.ImageService;
import ru.ssau.todo.service.ProcessedImageService;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    private ImageService imageService;
    private ImageMapper imageMapper;
    private ProcessedImageService processedImageService;
    private UserRepository userRepository;

    public ImageController(ImageService imageService,
                           ImageMapper imageMapper,
                           ProcessedImageService processedImageService,
                           UserRepository userRepository) {
        this.imageService = imageService;
        this.imageMapper = imageMapper;
        this.processedImageService = processedImageService;
        this.userRepository = userRepository;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new IllegalArgumentException("User not authenticated");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    @PostMapping("/upload")
    public ResponseEntity<ImageDto> uploadImage(@RequestParam("file") MultipartFile file) {
        User user = getCurrentUser();
        Image image = imageService.uploadImage(file, user);
        ImageDto dto = imageMapper.toDto(image);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ImageDto>> getAllImages() {
        List<Image> images = imageService.getAllImages();
        List<ImageDto> dtos = images.stream().map(imageMapper::toDto).toList();
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/user/{username}")
    public ResponseEntity<List<ImageDto>> getImagesByUsername(@PathVariable String username) {
        User currentUser = getCurrentUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        if (!isAdmin && !currentUser.getUsername().equals(username)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        List<Image> images = imageService.getImagesByUsername(username);
        List<ImageDto> dtos = images.stream().map(imageMapper::toDto).toList();
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ImageDto> getImageById(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        Image image = imageService.getImageByIdAndCheckAccess(id, currentUser, isAdmin);
        return ResponseEntity.ok(imageMapper.toDto(image));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> downloadImageFile(@PathVariable Long id) throws MalformedURLException {
        Image image = imageService.getImageById(id);
        Path filePath = imageService.getImageFile(image);
        Resource resource = new UrlResource(filePath.toUri());
        if (!resource.exists() || !resource.isReadable()) {
            throw new RuntimeException("File not found or not readable");
        }
        String name = image.getOriginalFilename().toLowerCase();
        MediaType mediaType = name.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + image.getOriginalFilename() + "\"")
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteImage(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        imageService.deleteImage(id, currentUser, isAdmin);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/process")
    public ResponseEntity<ProcessedImageDto> processImage(
            @PathVariable Long id,
            @RequestParam Long presetId) {
        User currentUser = getCurrentUser();
        ProcessedImageDto dto = processedImageService.processImage(id, presetId, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @GetMapping("/{id}/processed")
    public ResponseEntity<List<ProcessedImageDto>> listProcessed(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        return ResponseEntity.ok(processedImageService.listForImage(id, currentUser));
    }
}
