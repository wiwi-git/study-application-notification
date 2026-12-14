package com.example.study.notification.service

import com.example.study.notification.domain.Mail
import com.example.study.notification.domain.MailSendResult
import com.example.study.notification.domain.NotificationResult
import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand
import com.example.study.notification.port.inbound.SendApplicationReceivedMailUseCase
import com.example.study.notification.port.outbound.MailSenderPort
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class NotificationService(
    private val mailSenderPort: MailSenderPort,
) : SendApplicationReceivedMailUseCase {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(command: SendApplicationReceivedMailCommand): NotificationResult {
        val mail = Mail(
            to = command.email,
            subject = "[스터디 모집] 신청이 접수되었습니다",
            body = """
                |${command.applicantName}님, 스터디 신청이 정상적으로 접수되었습니다.
                |신청 번호: ${command.applicationId}
            """.trimMargin(),
        )

        val mailResult = runCatching { mailSenderPort.send(mail) }
            .getOrElse { MailSendResult.Failed(it.message ?: it.javaClass.simpleName) }

        val result = NotificationResult(
            eventId = command.eventId,
            applicationId = command.applicationId,
            email = command.email,
            mailResult = mailResult,
        )

        when (mailResult) {
            is MailSendResult.Sent -> log.info(
                "접수 안내 메일 발송 성공 eventId={} applicationId={} email={} messageId={}",
                command.eventId, command.applicationId, command.email, mailResult.messageId,
            )
            is MailSendResult.Failed -> log.warn(
                "접수 안내 메일 발송 실패 eventId={} applicationId={} email={} reason={}",
                command.eventId, command.applicationId, command.email, mailResult.reason,
            )
        }
        return result
    }
}
