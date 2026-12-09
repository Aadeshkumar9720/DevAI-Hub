package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TestCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TestCaseRepository extends JpaRepository<TestCase, Long> {

    List<TestCase> findByTask(Task task);

    Optional<TestCase> findByIdAndTask(Long id, Task task);
}