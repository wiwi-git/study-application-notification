package com.example.study.application.adapter.outbound.messaging

import com.example.study.application.domain.ApplicationSubmittedEvent
import com.example.study.application.domain.StudyApplication
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ApplicationSubmittedMessageTest {

    private val objectMapper = jacksonObjectMapper()
        .registerModule(JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)

    @Test
    fun `라우팅 키는 study_application_submitted_v1 이다`() {
        assertEquals("study.application.submitted.v1", ApplicationSubmittedMessage.ROUTING_KEY)
    }

    @Test
    fun `JSON은 버전 정보(metadata)와 신청 데이터(payload)를 구분해 담는다`() {
        val application = StudyApplication.submit("김하늘", "haneul@example.com")
        val event = ApplicationSubmittedEvent.of(application)

        val json = objectMapper.readTree(objectMapper.writeValueAsString(ApplicationSubmittedMessage.from(event)))

        val metadata = json["metadata"]
        assertEquals(event.eventId.toString(), metadata["eventId"].asText())
        assertEquals(1, metadata["version"].asInt())
        assertEquals("study.application.submitted", metadata["eventType"].asText())

        val payload = json["payload"]
        assertEquals(application.id.toString(), payload["applicationId"].asText())
        assertEquals("김하늘", payload["applicantName"].asText())
        assertEquals("haneul@example.com", payload["email"].asText())
        assertFalse(payload.has("version"), "버전 정보는 payload에 섞지 않는다")
    }
}
