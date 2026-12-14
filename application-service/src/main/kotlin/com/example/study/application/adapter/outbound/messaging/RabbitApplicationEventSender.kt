package com.example.study.application.adapter.outbound.messaging

import com.example.study.application.domain.ApplicationSubmittedEvent
import com.example.study.application.port.outbound.SendApplicationEventPort
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.amqp.core.MessageBuilder
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** 접수 이벤트를 JSON으로 직렬화해 토픽 익스체인지에 발행한다. */
@Component
class RabbitApplicationEventSender(
    private val rabbitTemplate: RabbitTemplate,
    private val objectMapper: ObjectMapper,
    @Value("\${study.messaging.exchange}") private val exchange: String,
) : SendApplicationEventPort {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(event: ApplicationSubmittedEvent) {
        val body = objectMapper.writeValueAsBytes(ApplicationSubmittedMessage.from(event))
        val message = MessageBuilder.withBody(body)
            .setContentType(MessageProperties.CONTENT_TYPE_JSON)
            .setContentEncoding(Charsets.UTF_8.name())
            // 소비자가 중복 수신을 걸러낼 수 있도록 eventId를 messageId로도 싣는다.
            .setMessageId(event.eventId.toString())
            .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
            .build()

        rabbitTemplate.send(exchange, ApplicationSubmittedMessage.ROUTING_KEY, message)
        log.info(
            "접수 이벤트 발행 eventId={} applicationId={} routingKey={}",
            event.eventId, event.applicationId, ApplicationSubmittedMessage.ROUTING_KEY,
        )
    }
}
