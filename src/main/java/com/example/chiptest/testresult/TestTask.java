package com.example.chiptest.testresult;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * 长时测试任务。
 */
@Entity
@Table(name = "test_task")
@Getter
@Setter
@NoArgsConstructor
public class TestTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false, unique = true)
    private String taskId;

    @Column(name = "machine_id", nullable = false)
    private String machineId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    @Column(name = "result_data", length = 4000)
    private String resultData;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public TestTask(String taskId, String machineId, TaskStatus status) {
        this.taskId = taskId;
        this.machineId = machineId;
        this.status = status;
    }
}
