package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.Sprint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SprintRepository
        extends JpaRepository<Sprint, Long> {

    List<Sprint> findByProject(Project project);

    Optional<Sprint> findByIdAndProject(
            Long id,
            Project project
    );
}
