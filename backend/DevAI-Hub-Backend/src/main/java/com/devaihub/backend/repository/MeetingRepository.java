package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Meeting;
import com.devaihub.backend.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    List<Meeting> findByProjectOrderByScheduledAtAsc(Project project);

    Optional<Meeting> findByIdAndProject(Long id, Project project);
}