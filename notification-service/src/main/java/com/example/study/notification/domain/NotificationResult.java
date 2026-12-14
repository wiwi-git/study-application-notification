package com.example.study.notification.domain;

import java.util.UUID;

/** 접수 안내 메일 한 건의 처리 결과. */
public record NotificationResult(UUID eventId, UUID applicationId, String email, MailSendResult mailResult) {

    public boolean succeeded() {
        return mailResult instanceof MailSendResult.Sent;
    }
}
