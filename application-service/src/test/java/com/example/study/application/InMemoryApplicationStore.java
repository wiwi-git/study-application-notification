package com.example.study.application;

import com.example.study.application.domain.StudyApplication;
import com.example.study.application.port.outbound.LoadApplicationPort;
import com.example.study.application.port.outbound.SaveApplicationPort;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** DB 대신 Map에 저장하는 가짜 저장소. */
public class InMemoryApplicationStore implements SaveApplicationPort, LoadApplicationPort {

    private final Map<UUID, StudyApplication> store = new HashMap<>();

    @Override
    public StudyApplication save(StudyApplication application) {
        store.put(application.id(), application);
        return application;
    }

    @Override
    public Optional<StudyApplication> load(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    public int count() {
        return store.size();
    }
}
