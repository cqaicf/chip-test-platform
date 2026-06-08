package com.example.chiptest.testresult;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TestTaskRepository extends JpaRepository<TestTask, Long> {
    Optional<TestTask> findByTaskId(String taskId);
}
