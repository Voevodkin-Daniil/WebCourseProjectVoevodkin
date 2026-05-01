package ru.ssau.todo.test_service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import ru.ssau.todo.entity.Algorithm;
import ru.ssau.todo.entity.Preset;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.repository.AlgorithmRepository;
import ru.ssau.todo.repository.PresetRepository;
import ru.ssau.todo.service.PresetService;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PresetServiceTest {

    @Mock
    private PresetRepository presetRepository;

    @Mock
    private AlgorithmRepository algorithmRepository;

    @InjectMocks
    private PresetService presetService;

    private User testUser;
    private Algorithm testAlgorithm;
    private Preset testPreset;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");

        testAlgorithm = new Algorithm();
        testAlgorithm.setId(1L);
        testAlgorithm.setName("Floyd‑Steinberg");

        testPreset = new Preset();
        testPreset.setId(1L);
        testPreset.setUser(testUser);
        testPreset.setAlgorithm(testAlgorithm);
        testPreset.setColorCount(16);
        testPreset.setIsColor(true);
    }

    @Test
    void createPreset_success() {
        when(algorithmRepository.findById(1L)).thenReturn(Optional.of(testAlgorithm));
        when(presetRepository.save(any(Preset.class))).thenReturn(testPreset);

        Preset created = presetService.createPreset(1L, 16, true, testUser);

        assertNotNull(created);
        assertEquals(testUser.getId(), created.getUser().getId());
        assertEquals(16, created.getColorCount());
        assertTrue(created.getIsColor());
        verify(presetRepository).save(any(Preset.class));
    }

    @Test
    void createPreset_algorithmNotFound_throwsException() {
        when(algorithmRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class,
                () -> presetService.createPreset(99L, 16, true, testUser));
    }


    @Test
    void getAllPresets_returnsList() {
        when(presetRepository.findAll()).thenReturn(List.of(testPreset));
        List<Preset> result = presetService.getAllPresets();
        assertFalse(result.isEmpty());
        assertEquals(1, result.size());
    }

    @Test
    void getPresetsByUserId_returnsUserPresets() {
        when(presetRepository.findByUserId(1L)).thenReturn(List.of(testPreset));
        List<Preset> result = presetService.getPresetsByUserId(1L);
        assertFalse(result.isEmpty());
        assertEquals(testUser.getId(), result.get(0).getUser().getId());
    }

    @Test
    void getPresetByIdAndCheckAccess_asOwner_returnsPreset() {
        when(presetRepository.findById(1L)).thenReturn(Optional.of(testPreset));
        Preset result = presetService.getPresetByIdAndCheckAccess(1L, testUser, false);
        assertEquals(testPreset.getId(), result.getId());
    }

    @Test
    void getPresetByIdAndCheckAccess_notOwnerAndNotAdmin_throwsAccessDenied() {
        User otherUser = new User();
        otherUser.setId(2L);
        when(presetRepository.findById(1L)).thenReturn(Optional.of(testPreset));
        assertThrows(AccessDeniedException.class,
                () -> presetService.getPresetByIdAndCheckAccess(1L, otherUser, false));
    }

    @Test
    void getPresetByIdAndCheckAccess_asAdmin_returnsPresetEvenIfNotOwner() {
        User admin = new User();
        admin.setId(99L);

        when(presetRepository.findById(1L)).thenReturn(Optional.of(testPreset));
        Preset result = presetService.getPresetByIdAndCheckAccess(1L, admin, true);
        assertNotNull(result);
    }

    @Test
    void getPresetByIdAndCheckAccess_notFound_throwsException() {
        when(presetRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class,
                () -> presetService.getPresetByIdAndCheckAccess(99L, testUser, false));
    }

    @Test
    void deletePreset_asOwner_success() {
        when(presetRepository.findById(1L)).thenReturn(Optional.of(testPreset));
        presetService.deletePreset(1L, testUser, false);
        verify(presetRepository).delete(testPreset);
    }

    @Test
    void deletePreset_notOwnerAndNotAdmin_throwsAccessDenied() {
        User otherUser = new User();
        otherUser.setId(2L);
        when(presetRepository.findById(1L)).thenReturn(Optional.of(testPreset));
        assertThrows(AccessDeniedException.class,
                () -> presetService.deletePreset(1L, otherUser, false));
        verify(presetRepository, never()).delete(any());
    }

    @Test
    void deletePreset_asAdmin_removesAnyPreset() {
        User admin = new User();
        admin.setId(99L);
        when(presetRepository.findById(1L)).thenReturn(Optional.of(testPreset));
        presetService.deletePreset(1L, admin, true);
        verify(presetRepository).delete(testPreset);
    }
}