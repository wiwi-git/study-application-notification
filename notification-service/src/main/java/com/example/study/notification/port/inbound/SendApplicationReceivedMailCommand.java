package com.example.study.notification.port.inbound;

import java.util.UUID;

/** 알림 처리에 필요한 데이터는 모두 이벤트에서 온다. 신청 서비스에 다시 묻지 않는다. */
public record SendApplicationReceivedMailCommand(
        UUID eventId,
        UUID applicationId,
        String applicantName,
        String email
) {
}
