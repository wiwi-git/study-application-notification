package com.example.study.application.adapter.outbound.messaging

import com.example.study.application.domain.ApplicationSubmittedEvent
import java.time.Instant
import java.util.UUID

/**
 * RabbitMQ로 전송하는 접수 이벤트의 JSON 계약.
 * metadata에는 이벤트 식별·버전 정보를, payload에는 신청 데이터만 담는다.
 */
data class ApplicationSubmittedMessage(
    val metadata: Metadata,
    val payload: Payload,
) {
    data class Metadata(
        val eventId: UUID,
        val eventType: String,
        val version: Int,
        val occurredAt: Instant,
    )

    data class Payload(
        val applicationId: UUID,
        val applicantName: String,
        val email: String,
    )

    companion object {
        const val ROUTING_KEY = "study.application.submitted.v1"
        const val EVENT_TYPE = "study.application.submitted"
        const val VERSION = 1

        fun from(event: ApplicationSubmittedEvent) = ApplicationSubmittedMessage(
            metadata = Metadata(
                eventId = event.eventId,
                eventType = EVENT_TYPE,
                version = VERSION,
                occurredAt = event.occurredAt,
            ),
            payload = Payload(
                applicationId = event.applicationId,
                applicantName = event.applicantName,
                email = event.email,
            ),
        )
    }
}
