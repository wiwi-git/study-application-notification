package com.example.study.notification.port.inbound

import com.example.study.notification.domain.NotificationResult
import java.util.UUID

/** 알림 처리에 필요한 데이터는 모두 이벤트에서 온다. 신청 서비스에 다시 묻지 않는다. */
data class SendApplicationReceivedMailCommand(
    val eventId: UUID,
    val applicationId: UUID,
    val applicantName: String,
    val email: String,
)

/** 접수 안내 메일 발송 유스케이스. */
interface SendApplicationReceivedMailUseCase {
    fun send(command: SendApplicationReceivedMailCommand): NotificationResult
}
