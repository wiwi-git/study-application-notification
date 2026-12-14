package com.example.study.notification.adapter.outbound.mail

import com.example.study.notification.domain.Mail
import com.example.study.notification.domain.MailSendResult
import com.example.study.notification.port.outbound.MailSenderPort
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.util.UUID

/** 실제 메일을 보내지 않고 로그로 발송을 시뮬레이션한다. */
@Component
class LoggingMailSenderAdapter : MailSenderPort {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(mail: Mail): MailSendResult {
        val messageId = "sim-${UUID.randomUUID()}"
        log.info("[메일 시뮬레이션] to={} subject={} messageId={}\n{}", mail.to, mail.subject, messageId, mail.body)
        return MailSendResult.Sent(messageId)
    }
}
