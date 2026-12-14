package com.example.study.application.adapter.outbound.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.domain.StudyApplication;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApplicationSubmittedMessageTest {

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    @Test
    @DisplayName("라우팅 키는 study.application.submitted.v1 이다")
    void routingKey() {
        assertEquals("study.application.submitted.v1", ApplicationSubmittedMessage.ROUTING_KEY);
    }

    @Test
    @DisplayName("JSON은 버전 정보(metadata)와 신청 데이터(payload)를 구분해 담는다")
    void jsonShape() throws Exception {
        StudyApplication application = StudyApplication.submit("김하늘", "haneul@example.com");
        ApplicationSubmittedEvent event = ApplicationSubmittedEvent.of(application);

        JsonNode json = objectMapper.readTree(
                objectMapper.writeValueAsString(ApplicationSubmittedMessage.from(event)));

        JsonNode metadata = json.get("metadata");
        assertEquals(event.eventId().toString(), metadata.get("eventId").asText());
        assertEquals(1, metadata.get("version").asInt());
        assertEquals("study.application.submitted", metadata.get("eventType").asText());

        JsonNode payload = json.get("payload");
        assertEquals(application.id().toString(), payload.get("applicationId").asText());
        assertEquals("김하늘", payload.get("applicantName").asText());
        assertEquals("haneul@example.com", payload.get("email").asText());
        assertFalse(payload.has("version"), "버전 정보는 payload에 섞지 않는다");
    }
}
