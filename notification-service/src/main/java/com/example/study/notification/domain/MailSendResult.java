package com.example.study.notification.domain;

/** 메일 발송 결과. */
public sealed interface MailSendResult {

    record Sent(String messageId) implements MailSendResult {
    }

    record Failed(String reason) implements MailSendResult {
    }
}
