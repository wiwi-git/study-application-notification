package com.example.study.application.adapter.outbound.persistence;

import com.example.study.application.domain.StudyApplication;
import com.example.study.application.port.outbound.LoadApplicationPort;
import com.example.study.application.port.outbound.SaveApplicationPort;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ApplicationPersistenceAdapter implements SaveApplicationPort, LoadApplicationPort {

    private final StudyApplicationJpaRepository repository;

    public ApplicationPersistenceAdapter(StudyApplicationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public StudyApplication save(StudyApplication application) {
        return repository.save(StudyApplicationJpaEntity.from(application)).toDomain();
    }

    @Override
    public Optional<StudyApplication> load(UUID id) {
        return repository.findById(id).map(StudyApplicationJpaEntity::toDomain);
    }
}
