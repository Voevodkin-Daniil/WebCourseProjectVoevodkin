package ru.ssau.todo.test_service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.ssau.todo.entity.Algorithm;
import ru.ssau.todo.entity.Preset;
import ru.ssau.todo.entity.User;
import ru.ssau.todo.repository.AlgorithmRepository;
import ru.ssau.todo.repository.PresetRepository;
import ru.ssau.todo.repository.UserRepository;
import ru.ssau.todo.service.PresetService;

import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PresetServiceIntegrationTest {

    @Autowired
    private PresetService presetService;

    @Autowired
    private PresetRepository presetRepository;

    @Autowired
    private AlgorithmRepository algorithmRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User ownerUser;
    private User otherUser;
    private Algorithm algorithm;

    @BeforeEach
    void setUp() {
        presetRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
        algorithmRepository.deleteAllInBatch();

        ownerUser = new User();
        ownerUser.setUsername("owner");
        ownerUser.setPasswordHash(passwordEncoder.encode("pass"));
        ownerUser = userRepository.save(ownerUser);

        otherUser = new User();
        otherUser.setUsername("other");
        otherUser.setPasswordHash(passwordEncoder.encode("pass"));
        otherUser = userRepository.save(otherUser);

        algorithm = new Algorithm();
        algorithm.setName("Test Algorithm");
        algorithm = algorithmRepository.save(algorithm);
    }

    @Test
    void createPreset_ValidData_Success() {
        Preset preset = presetService.createPreset(algorithm.getId(), 8, true, ownerUser);

        assertNotNull(preset.getId());
        assertEquals(ownerUser.getId(), preset.getUser().getId());
        assertEquals(algorithm.getId(), preset.getAlgorithm().getId());
        assertEquals(8, preset.getColorCount());
        assertTrue(preset.getIsColor());
        assertNotNull(preset.getCreatedAt());
    }

    @Test
    void createPreset_ColorCountNull_Allowed() {
        Preset preset = presetService.createPreset(algorithm.getId(), null, false, ownerUser);

        assertNull(preset.getColorCount());
        assertFalse(preset.getIsColor());
    }

    @Test
    void createPreset_InvalidColorCount_ThrowsException() {
        Exception exception = assertThrows(IllegalArgumentException.class, () ->
                presetService.createPreset(algorithm.getId(), 3, true, ownerUser)
        );
        assertEquals("colorCount must be one of: 2, 4, 8, 16, 32, 64, 128, 256", exception.getMessage());
    }

    @Test
    void createPreset_IsColorNull_ThrowsException() {
        Exception exception = assertThrows(IllegalArgumentException.class, () ->
                presetService.createPreset(algorithm.getId(), 8, null, ownerUser)
        );
        assertEquals("isColor must be specified", exception.getMessage());
    }

    @Test
    void createPreset_AlgorithmNotFound_ThrowsException() {
        Long nonExistentId = 999L;
        Exception exception = assertThrows(NoSuchElementException.class, () ->
                presetService.createPreset(nonExistentId, 8, true, ownerUser)
        );
        assertEquals("Algorithm not found with id: " + nonExistentId, exception.getMessage());
    }

    @Test
    void getAllPresets_ReturnsAllPresets() {
        presetService.createPreset(algorithm.getId(), 2, true, ownerUser);
        presetService.createPreset(algorithm.getId(), 4, false, otherUser);

        List<Preset> allPresets = presetService.getAllPresets();

        assertEquals(2, allPresets.size());
    }

    @Test
    void getPresetsByUserId_ReturnsOnlyUserPresets() {
        presetService.createPreset(algorithm.getId(), 2, true, ownerUser);
        presetService.createPreset(algorithm.getId(), 4, false, ownerUser);
        presetService.createPreset(algorithm.getId(), 8, true, otherUser);

        List<Preset> ownerPresets = presetService.getPresetsByUserId(ownerUser.getId());

        assertEquals(2, ownerPresets.size());
        assertTrue(ownerPresets.stream().allMatch(p -> p.getUser().getId().equals(ownerUser.getId())));
    }

    @Test
    void getPresetsByUserId_NoPresets_ReturnsEmptyList() {
        List<Preset> presets = presetService.getPresetsByUserId(ownerUser.getId());
        assertTrue(presets.isEmpty());
    }

    @Test
    void getPresetByIdAndCheckAccess_Owner_ReturnsPreset() {
        Preset created = presetService.createPreset(algorithm.getId(), 16, true, ownerUser);

        Preset found = presetService.getPresetByIdAndCheckAccess(created.getId(), ownerUser, false);

        assertNotNull(found);
        assertEquals(created.getId(), found.getId());
    }

    @Test
    void getPresetByIdAndCheckAccess_Admin_CanAccessOtherPreset() {
        Preset created = presetService.createPreset(algorithm.getId(), 32, false, ownerUser);

        Preset found = presetService.getPresetByIdAndCheckAccess(created.getId(), otherUser, true);

        assertNotNull(found);
        assertEquals(created.getId(), found.getId());
    }

    @Test
    void getPresetByIdAndCheckAccess_NonOwnerNonAdmin_ThrowsAccessDenied() {
        Preset created = presetService.createPreset(algorithm.getId(), 64, true, ownerUser);

        assertThrows(AccessDeniedException.class, () ->
                presetService.getPresetByIdAndCheckAccess(created.getId(), otherUser, false)
        );
    }

    @Test
    void getPresetByIdAndCheckAccess_PresetNotFound_ThrowsException() {
        Long nonExistentId = 999L;
        assertThrows(NoSuchElementException.class, () ->
                presetService.getPresetByIdAndCheckAccess(nonExistentId, ownerUser, false)
        );
    }

    @Test
    void deletePreset_Owner_DeletesSuccessfully() {
        Preset created = presetService.createPreset(algorithm.getId(), 128, false, ownerUser);
        Long presetId = created.getId();

        presetService.deletePreset(presetId, ownerUser, false);

        assertFalse(presetRepository.findById(presetId).isPresent());
    }

    @Test
    void deletePreset_Admin_DeletesOtherUserPreset() {
        Preset created = presetService.createPreset(algorithm.getId(), 256, true, ownerUser);
        Long presetId = created.getId();

        presetService.deletePreset(presetId, otherUser, true);

        assertFalse(presetRepository.findById(presetId).isPresent());
    }

    @Test
    void deletePreset_NonOwnerNonAdmin_ThrowsAccessDenied() {
        Preset created = presetService.createPreset(algorithm.getId(), 2, true, ownerUser);
        Long presetId = created.getId();

        assertThrows(AccessDeniedException.class, () ->
                presetService.deletePreset(presetId, otherUser, false)
        );
        assertTrue(presetRepository.findById(presetId).isPresent());
    }

    @Test
    void deletePreset_PresetNotFound_ThrowsException() {
        Long nonExistentId = 999L;
        assertThrows(NoSuchElementException.class, () ->
                presetService.deletePreset(nonExistentId, ownerUser, false)
        );
    }
}