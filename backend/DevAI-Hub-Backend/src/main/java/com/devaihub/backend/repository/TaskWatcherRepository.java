package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TaskWatcher;
import com.devaihub.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskWatcherRepository extends JpaRepository<TaskWatcher, Long> {

    List<TaskWatcher> findByTask(Task task);

    Optional<TaskWatcher> findByTaskAndUser(Task task, User user);

    boolean existsByTaskAndUser(Task task, User user);

    void deleteByTaskAndUser(Task task, User user);

    void deleteByTask(Task task);
}