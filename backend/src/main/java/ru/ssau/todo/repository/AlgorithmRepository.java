package ru.ssau.todo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssau.todo.entity.Algorithm;

public interface AlgorithmRepository extends JpaRepository<Algorithm, Long> {
}