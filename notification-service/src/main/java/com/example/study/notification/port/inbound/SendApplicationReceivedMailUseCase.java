package com.example.study.notification.port.inbound;

import com.example.study.notification.domain.NotificationResult;

/** 접수 안내 메일 발송 유스케이스. */
public interface SendApplicationReceivedMailUseCase {

    NotificationResult send(SendApplicationReceivedMailCommand command);
}
