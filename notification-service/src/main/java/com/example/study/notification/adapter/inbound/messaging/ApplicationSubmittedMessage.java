package com.example.study.notification.adapter.inbound.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

/**
 * 구독하는 접수 이벤트의 JSON 계약(study.application.submitted.v1).
 * 알림 서비스는 신청 서비스의 코드에 의존하지 않고, 자기가 읽을 필드만 정의한다.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApplicationSubmittedMessage(Metadata metadata, Payload payload) {

    public static final String ROUTING_KEY = "study.application.submitted.v1";
    public static final int SUPPORTED_VERSION = 1;

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Metadata(UUID eventId, int version) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payload(UUID applicationId, String applicantName, String email) {
    }
}
