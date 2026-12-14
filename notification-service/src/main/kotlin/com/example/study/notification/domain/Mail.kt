package com.example.study.notification.domain

import java.util.UUID

/** 발송할 메일. */
data class Mail(
    val to: String,
    val subject: String,
    val body: String,
)

/** 메일 발송 결과. */
sealed interface MailSendResult {
    data class Sent(val messageId: String) : MailSendResult
    data class Failed(val reason: String) : MailSendResult
}

/** 접수 안내 메일 한 건의 처리 결과. */
data class NotificationResult(
    val eventId: UUID,
    val applicationId: UUID,
    val email: String,
    val mailResult: MailSendResult,
) {
    val succeeded: Boolean get() = mailResult is MailSendResult.Sent
}
