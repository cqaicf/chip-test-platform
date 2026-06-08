package com.example.chiptest.testresult;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * 幂等记录：以业务唯一键作为主键，依赖唯一约束在并发/重发下只放行一次。
 */
@Entity
@Table(name = "idempotent_record")
@Getter
@Setter
@NoArgsConstructor
public class IdempotentRecord {

    @Id
    @Column(name = "idempotent_key", length = 200)
    private String key;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private IdempotentStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public IdempotentRecord(String key, IdempotentStatus status) {
        this.key = key;
        this.status = status;
    }
}
