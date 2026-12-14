package com.example.study.notification.adapter.inbound.messaging

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.util.UUID

/**
 * 구독하는 접수 이벤트의 JSON 계약(study.application.submitted.v1).
 * 알림 서비스는 신청 서비스의 코드에 의존하지 않고, 자기가 읽을 필드만 정의한다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
data class ApplicationSubmittedMessage(
    val metadata: Metadata,
    val payload: Payload,
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Metadata(
        val eventId: UUID,
        val version: Int,
    )

    @JsonIgnoreProperties(ignoreUnknown = true)
    data class Payload(
        val applicationId: UUID,
        val applicantName: String,
        val email: String,
    )

    companion object {
        const val ROUTING_KEY = "study.application.submitted.v1"
        const val SUPPORTED_VERSION = 1
    }
}
