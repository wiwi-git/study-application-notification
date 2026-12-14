package com.example.study.application.adapter.outbound.messaging;

import com.example.study.application.domain.ApplicationSubmittedEvent;
import java.time.Instant;
import java.util.UUID;

/**
 * RabbitMQ로 전송하는 접수 이벤트의 JSON 계약.
 * metadata에는 이벤트 식별·버전 정보를, payload에는 신청 데이터만 담는다.
 */
public record ApplicationSubmittedMessage(Metadata metadata, Payload payload) {

    public static final String ROUTING_KEY = "study.application.submitted.v1";
    public static final String EVENT_TYPE = "study.application.submitted";
    public static final int VERSION = 1;

    public record Metadata(UUID eventId, String eventType, int version, Instant occurredAt) {
    }

    public record Payload(UUID applicationId, String applicantName, String email) {
    }

    public static ApplicationSubmittedMessage from(ApplicationSubmittedEvent event) {
        return new ApplicationSubmittedMessage(
                new Metadata(event.eventId(), EVENT_TYPE, VERSION, event.occurredAt()),
                new Payload(event.applicationId(), event.applicantName(), event.email())
        );
    }
}
