package com.example.study.application.domain;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

/** 스터디 신청. 프레임워크에 의존하지 않는 도메인 모델이다. */
public record StudyApplication(
        UUID id,
        String applicantName,
        String email,
        Instant submittedAt
) {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    public StudyApplication {
        if (applicantName == null || applicantName.isBlank()) {
            throw new IllegalArgumentException("신청자 이름은 비어 있을 수 없습니다.");
        }
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("이메일 형식이 올바르지 않습니다: " + email);
        }
    }

    public static StudyApplication submit(String applicantName, String email) {
        return submit(applicantName, email, Instant.now());
    }

    public static StudyApplication submit(String applicantName, String email, Instant now) {
        return new StudyApplication(UUID.randomUUID(), trim(applicantName), trim(email), now);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
