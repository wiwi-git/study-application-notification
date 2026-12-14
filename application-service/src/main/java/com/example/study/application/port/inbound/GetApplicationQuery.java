package com.example.study.application.port.inbound;

import com.example.study.application.domain.StudyApplication;
import java.util.Optional;
import java.util.UUID;

/** 신청 조회 유스케이스. */
public interface GetApplicationQuery {

    Optional<StudyApplication> getApplication(UUID id);
}
