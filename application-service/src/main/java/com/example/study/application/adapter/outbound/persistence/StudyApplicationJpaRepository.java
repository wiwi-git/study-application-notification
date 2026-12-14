package com.example.study.application.adapter.outbound.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudyApplicationJpaRepository extends JpaRepository<StudyApplicationJpaEntity, UUID> {
}
