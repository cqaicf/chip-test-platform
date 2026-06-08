package com.example.chiptest.testresult;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotentRecordRepository extends JpaRepository<IdempotentRecord, String> {
}
