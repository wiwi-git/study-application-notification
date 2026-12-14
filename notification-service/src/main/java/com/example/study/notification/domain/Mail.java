package com.example.study.notification.domain;

/** 발송할 메일. */
public record Mail(String to, String subject, String body) {
}
