package com.devaihub.backend.services;

import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TaskWatcher;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.TaskWatcherRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class TaskWatcherService {

    private final TaskWatcherRepository taskWatcherRepository;

    public TaskWatcherService(TaskWatcherRepository taskWatcherRepository) {
        this.taskWatcherRepository = taskWatcherRepository;
    }

    public TaskWatcher addWatcher(Task task, User user) {

        Optional<TaskWatcher> existingWatcher =
                taskWatcherRepository.findByTaskAndUser(task, user);

        if (existingWatcher.isPresent()) {
            throw new RuntimeException("User is already watching this task");
        }

        TaskWatcher watcher = new TaskWatcher(task, user);

        return taskWatcherRepository.save(watcher);
    }

    public List<TaskWatcher> getWatchers(Task task) {
        return taskWatcherRepository.findByTask(task);
    }

    public void removeWatcher(Task task, User user) {

        Optional<TaskWatcher> watcher =
                taskWatcherRepository.findByTaskAndUser(task, user);

        if (watcher.isEmpty()) {
            throw new RuntimeException("User is not watching this task");
        }

        taskWatcherRepository.delete(watcher.get());
    }
}