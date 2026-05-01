package ru.ssau.todo.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import ru.ssau.todo.entity.Preset;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.entity.dto.PresetDto;
import ru.ssau.todo.entity.dto.mapper.PresetMapper;
import ru.ssau.todo.repository.UserRepository;
import ru.ssau.todo.service.PresetService;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/presets")
public class PresetController {

    private PresetService presetService;
    private PresetMapper presetMapper;
    private UserRepository userRepository;

    public PresetController(PresetService presetService, PresetMapper presetMapper, UserRepository userRepository) {
        this.presetService = presetService;
        this.presetMapper = presetMapper;
        this.userRepository = userRepository;
    }

    private User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new AccessDeniedException("Not authenticated");
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new AccessDeniedException("Not authenticated"));
    }

    @PostMapping
    public ResponseEntity<PresetDto> createPreset(@RequestParam Long algorithmId,
                                                  @RequestParam(required = false) Integer colorCount,
                                                  @RequestParam Boolean isColor) {
        User currentUser = getCurrentUser();
        Preset preset = presetService.createPreset(algorithmId, colorCount, isColor, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(presetMapper.toDto(preset));
    }

    @GetMapping
    public ResponseEntity<List<PresetDto>> getAllPresets() {
        User currentUser = getCurrentUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        List<Preset> presets;
        if (isAdmin) {
            presets = presetService.getAllPresets();
        } else {
            presets = presetService.getPresetsByUserId(currentUser.getId());
        }
        List<PresetDto> dtos = presets.stream().map(presetMapper::toDto).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PresetDto> getPresetById(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        Preset preset = presetService.getPresetByIdAndCheckAccess(id, currentUser, isAdmin);
        return ResponseEntity.ok(presetMapper.toDto(preset));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePreset(@PathVariable Long id) {
        User currentUser = getCurrentUser();
        boolean isAdmin = currentUser.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"));
        presetService.deletePreset(id, currentUser, isAdmin);
        return ResponseEntity.noContent().build();
    }
}