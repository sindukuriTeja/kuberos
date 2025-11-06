package com.kaiburr.taskbackend.controller;

import com.kaiburr.taskbackend.model.Task;
import com.kaiburr.taskbackend.model.TaskExecution;
import com.kaiburr.taskbackend.repository.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/tasks")
@CrossOrigin("*")
public class TaskController {

    @Autowired
    private TaskRepository taskRepository;

    @GetMapping
    public List<Task> getAllTasks() {
        return taskRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Task> getTaskById(@PathVariable String id) {
        Optional<Task> task = taskRepository.findById(id);
        return task.map(t -> ResponseEntity.ok(t)).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public ResponseEntity<List<Task>> searchTasks(@RequestParam String name) {
        List<Task> tasks = taskRepository.findByNameContainingIgnoreCase(name);
        if (tasks.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(tasks);
    }

    @PutMapping
    public Task createOrUpdateTask(@RequestBody Task task) {
        validateCommand(task.getCommand());
        if (task.getTaskExecutions() == null) {
            task.setTaskExecutions(new ArrayList<>());
        }
        return taskRepository.save(task);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable String id) {
        if (!taskRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        taskRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/execute")
    public ResponseEntity<Task> executeTask(@PathVariable String id) {
        Optional<Task> optionalTask = taskRepository.findById(id);
        if (!optionalTask.isPresent()) {
            return ResponseEntity.notFound().build();
        }
        Task task = optionalTask.get();
        validateCommand(task.getCommand());

        TaskExecution execution = new TaskExecution();
        execution.setStartTime(Instant.now());

        String output = executeCommand(task.getCommand());
        execution.setEndTime(Instant.now());
        execution.setOutput(output);

        if (task.getTaskExecutions() == null) {
            task.setTaskExecutions(new ArrayList<>());
        }
        task.getTaskExecutions().add(execution);

        taskRepository.save(task);
        return ResponseEntity.ok(task);
    }

    private void validateCommand(String command) {
        if (command == null || command.trim().isEmpty()) {
            throw new IllegalArgumentException("Command cannot be null or empty");
        }
        // Whitelist safe commands (e.g., echo, ls, pwd, date)
        String[] allowedCommands = {"echo", "ls", "pwd", "date", "whoami", "hostname"};
        String firstWord = command.trim().split("\\s+")[0];
        boolean isAllowed = false;
        for (String allowed : allowedCommands) {
            if (firstWord.equals(allowed)) {
                isAllowed = true;
                break;
            }
        }
        if (!isAllowed) {
            throw new IllegalArgumentException("Command not allowed: " + firstWord);
        }
        // Reject dangerous patterns
        if (command.contains(";") || command.contains("&&") || command.contains("||") ||
            command.contains("|") || command.contains(">") || command.contains("<") ||
            command.contains("`") || command.contains("$(") || command.contains("${")) {
            throw new IllegalArgumentException("Potentially dangerous command");
        }
    }

    private String executeCommand(String command) {
        try {
            ProcessBuilder pb = new ProcessBuilder("cmd", "/c", command); // Windows
            pb.redirectErrorStream(true);
            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }
            process.waitFor();
            return output.toString();
        } catch (IOException | InterruptedException e) {
            return "Error executing command: " + e.getMessage();
        }
    }
}