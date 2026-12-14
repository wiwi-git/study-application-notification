package com.example.study.application.port.outbound;

import com.example.study.application.domain.StudyApplication;
import java.util.Optional;
import java.util.UUID;

/** 신청 조회 포트. */
public interface LoadApplicationPort {

    Optional<StudyApplication> load(UUID id);
}
