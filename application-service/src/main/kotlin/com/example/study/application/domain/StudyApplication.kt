package com.example.study.application.domain

import java.time.Instant
import java.util.UUID

/** 스터디 신청. 프레임워크에 의존하지 않는 도메인 모델이다. */
data class StudyApplication(
    val id: UUID,
    val applicantName: String,
    val email: String,
    val submittedAt: Instant,
) {
    init {
        require(applicantName.isNotBlank()) { "신청자 이름은 비어 있을 수 없습니다." }
        require(EMAIL_PATTERN.matches(email)) { "이메일 형식이 올바르지 않습니다: $email" }
    }

    companion object {
        private val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

        fun submit(applicantName: String, email: String, now: Instant = Instant.now()): StudyApplication =
            StudyApplication(
                id = UUID.randomUUID(),
                applicantName = applicantName.trim(),
                email = email.trim(),
                submittedAt = now,
            )
    }
}
