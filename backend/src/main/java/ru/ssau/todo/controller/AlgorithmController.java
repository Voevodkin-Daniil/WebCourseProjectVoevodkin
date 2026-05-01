package ru.ssau.todo.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.ssau.todo.entity.dto.AlgorithmDto;
import ru.ssau.todo.entity.dto.mapper.AlgorithmMapper;
import ru.ssau.todo.repository.AlgorithmRepository;

import java.util.List;

@RestController
@RequestMapping("/api/algorithms")
public class AlgorithmController {

    private AlgorithmRepository algorithmRepository;
    private AlgorithmMapper algorithmMapper;

    public AlgorithmController(AlgorithmRepository algorithmRepository, AlgorithmMapper algorithmMapper) {
        this.algorithmRepository = algorithmRepository;
        this.algorithmMapper = algorithmMapper;
    }

    @GetMapping
    public ResponseEntity<List<AlgorithmDto>> getAll() {
        List<AlgorithmDto> items = algorithmRepository.findAll().stream()
                .map(algorithmMapper::toDto)
                .toList();
        return ResponseEntity.ok(items);
    }
}
