package ru.ssau.todo.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.ssau.todo.entity.Algorithm;
import ru.ssau.todo.entity.Preset;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.repository.AlgorithmRepository;
import ru.ssau.todo.repository.PresetRepository;

import java.time.Instant;
import java.util.Set;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class PresetService {
    private static final Set<Integer> ALLOWED_COLOR_COUNTS = Set.of(2, 4, 8, 16, 32, 64, 128, 256);

    private final PresetRepository presetRepository;
    private final AlgorithmRepository algorithmRepository;

    public PresetService(PresetRepository presetRepository, AlgorithmRepository algorithmRepository) {
        this.presetRepository = presetRepository;
        this.algorithmRepository = algorithmRepository;
    }

    @Transactional
    public Preset createPreset(Long algorithmId, Integer colorCount, Boolean isColor, User currentUser) {
        Algorithm algorithm = algorithmRepository.findById(algorithmId)
                .orElseThrow(() -> new NoSuchElementException("Algorithm not found with id: " + algorithmId));

        if (colorCount != null && !ALLOWED_COLOR_COUNTS.contains(colorCount)) {
            throw new IllegalArgumentException("colorCount must be one of: 2, 4, 8, 16, 32, 64, 128, 256");
        }
        if (isColor == null) {
            throw new IllegalArgumentException("isColor must be specified");
        }

        Preset preset = new Preset();
        preset.setUser(currentUser);
        preset.setAlgorithm(algorithm);
        preset.setColorCount(colorCount);
        preset.setIsColor(isColor);
        preset.setCreatedAt(Instant.now());

        return presetRepository.save(preset);
    }

    @Transactional(readOnly = true)
    public List<Preset> getAllPresets() {
        return presetRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Preset> getPresetsByUserId(Long userId) {
        return presetRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Preset getPresetByIdAndCheckAccess(Long presetId, User currentUser, boolean isAdmin) {
        Preset preset = presetRepository.findById(presetId)
                .orElseThrow(() -> new NoSuchElementException("Preset not found with id: " + presetId));
        if (!isAdmin && !preset.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to access this preset");
        }
        return preset;
    }

    @Transactional
    public void deletePreset(Long presetId, User currentUser, boolean isAdmin) {
        Preset preset = presetRepository.findById(presetId)
                .orElseThrow(() -> new NoSuchElementException("Preset not found with id: " + presetId));
        if (!isAdmin && !preset.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You do not have permission to delete this preset");
        }
        presetRepository.delete(preset);
    }
}