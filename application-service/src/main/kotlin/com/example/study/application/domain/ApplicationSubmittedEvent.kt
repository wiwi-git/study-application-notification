package com.example.study.application.domain

import java.time.Instant
import java.util.UUID

/** 신청이 접수됐다는 도메인 이벤트. 직렬화 형식(JSON, 버전)은 메시징 어댑터가 정한다. */
data class ApplicationSubmittedEvent(
    val eventId: UUID,
    val occurredAt: Instant,
    val applicationId: UUID,
    val applicantName: String,
    val email: String,
) {
    companion object {
        fun of(application: StudyApplication, now: Instant = Instant.now()): ApplicationSubmittedEvent =
            ApplicationSubmittedEvent(
                eventId = UUID.randomUUID(),
                occurredAt = now,
                applicationId = application.id,
                applicantName = application.applicantName,
                email = application.email,
            )
    }
}
