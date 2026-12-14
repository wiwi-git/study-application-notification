package com.example.study.notification.adapter.inbound.messaging

import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand
import com.example.study.notification.port.inbound.SendApplicationReceivedMailUseCase
import org.slf4j.LoggerFactory
import org.springframework.amqp.AmqpRejectAndDontRequeueException
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Component

/** RabbitMQ 접수 이벤트를 받아 알림 유스케이스로 넘기는 인바운드 어댑터. */
@Component
class ApplicationSubmittedListener(
    private val sendApplicationReceivedMailUseCase: SendApplicationReceivedMailUseCase,
) {

    private val log = LoggerFactory.getLogger(javaClass)

    @RabbitListener(queues = ["\${study.messaging.queue}"])
    fun onApplicationSubmitted(message: ApplicationSubmittedMessage) {
        val metadata = message.metadata
        log.info("접수 이벤트 수신 eventId={} version={}", metadata.eventId, metadata.version)

        if (metadata.version != ApplicationSubmittedMessage.SUPPORTED_VERSION) {
            // 재시도해도 처리할 수 없는 메시지이므로 다시 큐에 넣지 않고 DLQ로 보낸다.
            throw AmqpRejectAndDontRequeueException(
                "지원하지 않는 이벤트 버전입니다: ${metadata.version} (eventId=${metadata.eventId})",
            )
        }

        val payload = message.payload
        sendApplicationReceivedMailUseCase.send(
            SendApplicationReceivedMailCommand(
                eventId = metadata.eventId,
                applicationId = payload.applicationId,
                applicantName = payload.applicantName,
                email = payload.email,
            ),
        )
    }
}
