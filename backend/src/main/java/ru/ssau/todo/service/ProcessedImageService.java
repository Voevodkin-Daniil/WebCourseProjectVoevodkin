package ru.ssau.todo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ssau.todo.entity.Image;
import ru.ssau.todo.entity.Preset;
import ru.ssau.todo.entity.ProcessedImage;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.entity.dto.ProcessedImageDto;
import ru.ssau.todo.entity.dto.mapper.ProcessedImageMapper;
import ru.ssau.todo.repository.ProcessedImageRepository;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class ProcessedImageService {

    private final ImageService imageService;
    private final PresetService presetService;
    private final ProcessedImageRepository processedImageRepository;
    private final ProcessedImageMapper processedImageMapper;
    private final String processedStoragePath;

    public ProcessedImageService(ImageService imageService,
                                 PresetService presetService,
                                 ProcessedImageRepository processedImageRepository,
                                 ProcessedImageMapper processedImageMapper,
                                 @Value("${app.storage.processed-path:./uploads/processed}") String processedStoragePath) {
        this.imageService = imageService;
        this.presetService = presetService;
        this.processedImageRepository = processedImageRepository;
        this.processedImageMapper = processedImageMapper;
        this.processedStoragePath = processedStoragePath;
        initProcessedStorage();
    }

    private void initProcessedStorage() {
        try {
            Path path = Paths.get(processedStoragePath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not create processed storage directory", e);
        }
    }

    @Transactional
    public ProcessedImageDto processImage(Long imageId, Long presetId, User currentUser) {
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        Image image = imageService.getImageByIdAndCheckAccess(imageId, currentUser, isAdmin);
        Preset preset = presetService.getPresetByIdAndCheckAccess(presetId, currentUser, isAdmin);

        int colorCount = preset.getColorCount() != null ? preset.getColorCount() : 16;
        colorCount = Math.max(2, Math.min(255, colorCount));

        long started = System.currentTimeMillis();
        Path sourcePath = imageService.getImageFile(image);
        BufferedImage source;
        try {
            source = ImageIO.read(sourcePath.toFile());
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read source image", e);
        }
        if (source == null) {
            throw new IllegalArgumentException("Unsupported or empty image file");
        }

        BufferedImage working = toRgbCopy(source);
        if (!Boolean.TRUE.equals(preset.getIsColor())) {
            working = toGrayscale(working);
        }

        List<int[]> palette = buildPalette(colorCount, Boolean.TRUE.equals(preset.getIsColor()));
        BufferedImage output = applyPalette(working, palette);

        String storedName = UUID.randomUUID() + ".png";
        Path targetPath = Paths.get(processedStoragePath, storedName);
        try {
            ImageIO.write(output, "png", targetPath.toFile());
        } catch (IOException e) {
            throw new RuntimeException("Failed to save processed image", e);
        }

        int elapsed = (int) (System.currentTimeMillis() - started);
        long fileSize;
        try {
            fileSize = Files.size(targetPath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read processed file size", e);
        }

        ProcessedImage entity = new ProcessedImage();
        entity.setOriginalImage(image);
        entity.setPreset(preset);
        entity.setStoragePath(targetPath.toString());
        entity.setFileSize(fileSize);
        entity.setProcessingTimeMs(elapsed);
        entity.setCreatedAt(Instant.now());

        ProcessedImage saved = processedImageRepository.save(entity);
        return processedImageMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ProcessedImageDto> listForImage(Long imageId, User currentUser) {
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        imageService.getImageByIdAndCheckAccess(imageId, currentUser, isAdmin);
        return processedImageRepository.findByOriginalImage_Id(imageId).stream()
                .map(processedImageMapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProcessedImage getProcessedWithAccess(Long processedId, User currentUser) {
        ProcessedImage processed = processedImageRepository.findById(processedId)
                .orElseThrow(() -> new NoSuchElementException("Processed image not found with id: " + processedId));
        Image original = processed.getOriginalImage();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        if (!isAdmin && !original.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to access this file");
        }
        return processed;
    }

    @Transactional(readOnly = true)
    public ProcessedImage getProcessedById(Long processedId) {
        return processedImageRepository.findById(processedId)
                .orElseThrow(() -> new NoSuchElementException("Processed image not found with id: " + processedId));
    }

    private static BufferedImage toRgbCopy(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage rgb = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return rgb;
    }

    private static BufferedImage toGrayscale(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage gray = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int lum = (int) (0.299 * r + 0.587 * g + 0.114 * b);
                lum = Math.min(255, Math.max(0, lum));
                int out = (lum << 16) | (lum << 8) | lum;
                gray.setRGB(x, y, out);
            }
        }
        return gray;
    }

    private static List<int[]> buildPalette(int colorCount, boolean color) {
        List<int[]> palette = new ArrayList<>(colorCount);
        if (!color) {
            for (int i = 0; i < colorCount; i++) {
                int v = colorCount == 1 ? 0 : (int) Math.round(255.0 * i / (colorCount - 1));
                palette.add(new int[]{v, v, v});
            }
        } else {
            for (int i = 0; i < colorCount; i++) {
                float hue = i / (float) colorCount;
                int packed = Color.HSBtoRGB(hue, 0.65f, 0.92f);
                palette.add(new int[]{(packed >> 16) & 0xFF, (packed >> 8) & 0xFF, packed & 0xFF});
            }
        }
        return palette;
    }

    private static BufferedImage applyPalette(BufferedImage src, List<int[]> palette) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = src.getRGB(x, y);
                int nr = (rgb >> 16) & 0xFF;
                int ng = (rgb >> 8) & 0xFF;
                int nb = rgb & 0xFF;
                int best = 0;
                double bestDist = Double.MAX_VALUE;
                for (int i = 0; i < palette.size(); i++) {
                    int[] c = palette.get(i);
                    double dr = nr - c[0];
                    double dg = ng - c[1];
                    double db = nb - c[2];
                    double dist = dr * dr + dg * dg + db * db;
                    if (dist < bestDist) {
                        bestDist = dist;
                        best = i;
                    }
                }
                int[] chosen = palette.get(best);
                int packed = (chosen[0] << 16) | (chosen[1] << 8) | chosen[2];
                out.setRGB(x, y, packed);
            }
        }
        return out;
    }
}
