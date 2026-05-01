package ru.ssau.todo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.ssau.todo.entity.Image;
import ru.ssau.todo.entity.ProcessedImage;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.repository.ImageRepository;
import ru.ssau.todo.repository.ProcessedImageRepository;
import ru.ssau.todo.repository.UserRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class ImageService {

    private final String storagePath;
    private final ImageRepository imageRepository;
    private final UserRepository userRepository;
    private final ProcessedImageRepository processedImageRepository;

    public ImageService(@Value("${app.storage.path:./uploads}") String storagePath,
                        ImageRepository imageRepository,
                        UserRepository userRepository,
                        ProcessedImageRepository processedImageRepository) {
        this.storagePath = storagePath;
        this.imageRepository = imageRepository;
        this.userRepository = userRepository;
        this.processedImageRepository = processedImageRepository;
        initStorage();
    }

    private void initStorage() {
        try {
            Path path = Paths.get(storagePath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not create storage directory", e);
        }
    }

    @Transactional
    public Image uploadImage(MultipartFile file, User user) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || (!originalFilename.toLowerCase().endsWith(".png") && !originalFilename.toLowerCase().endsWith(".jpg"))) {
            throw new IllegalArgumentException("Only PNG and JPG files are allowed");
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        String storedName = UUID.randomUUID() + extension;
        Path targetPath = Paths.get(storagePath, storedName);
        try {
            Files.copy(file.getInputStream(), targetPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save file", e);
        }

        Image image = new Image();
        image.setUser(user);
        image.setOriginalFilename(originalFilename);
        image.setStoragePath(targetPath.toString());
        image.setFileSize(file.getSize());
        image.setCreatedAt(Instant.now());

        return imageRepository.save(image);
    }

    @Transactional(readOnly = true)
    public List<Image> getAllImages() {
        return imageRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Image> getImagesByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NoSuchElementException("User not found: " + username));
        return imageRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public Image getImageByIdAndCheckAccess(Long imageId, User currentUser, boolean isAdmin) {
        Image image = imageRepository.findById(imageId)
                .orElseThrow(() -> new NoSuchElementException("Image not found with id: " + imageId));
        if (!isAdmin && !image.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to access this image");
        }
        return image;
    }

    @Transactional(readOnly = true)
    public Image getImageById(Long imageId) {
        return imageRepository.findById(imageId)
                .orElseThrow(() -> new NoSuchElementException("Image not found with id: " + imageId));
    }

    @Transactional(readOnly = true)
    public Path getImageFile(Image image) {
        return Paths.get(image.getStoragePath());
    }

    @Transactional
    public void deleteImage(Long imageId, User currentUser, boolean isAdmin) {
        Image image = getImageByIdAndCheckAccess(imageId, currentUser, isAdmin);
        for (ProcessedImage processed : processedImageRepository.findByOriginalImage_Id(image.getId())) {
            try {
                Files.deleteIfExists(Paths.get(processed.getStoragePath()));
            } catch (IOException e) {
                throw new RuntimeException("Failed to delete processed file", e);
            }
        }
        processedImageRepository.deleteByOriginalImage_Id(image.getId());
        try {
            Files.deleteIfExists(Paths.get(image.getStoragePath()));
        } catch (IOException e) {
            throw new RuntimeException("Failed to delete image file", e);
        }
        imageRepository.delete(image);
    }
}