package com.example.study.application.domain;

import java.time.Instant;
import java.util.UUID;

/** 신청이 접수됐다는 도메인 이벤트. 직렬화 형식(JSON, 버전)은 메시징 어댑터가 정한다. */
public record ApplicationSubmittedEvent(
        UUID eventId,
        Instant occurredAt,
        UUID applicationId,
        String applicantName,
        String email
) {

    public static ApplicationSubmittedEvent of(StudyApplication application) {
        return of(application, Instant.now());
    }

    public static ApplicationSubmittedEvent of(StudyApplication application, Instant now) {
        return new ApplicationSubmittedEvent(
                UUID.randomUUID(),
                now,
                application.id(),
                application.applicantName(),
                application.email()
        );
    }
}
