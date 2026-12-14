package com.example.study.application.adapter.outbound.messaging;

import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.port.outbound.SendApplicationEventPort;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 접수 이벤트를 JSON으로 직렬화해 토픽 익스체인지에 발행한다. */
@Component
public class RabbitApplicationEventSender implements SendApplicationEventPort {

    private static final Logger log = LoggerFactory.getLogger(RabbitApplicationEventSender.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String exchange;

    public RabbitApplicationEventSender(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            @Value("${study.messaging.exchange}") String exchange
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.exchange = exchange;
    }

    @Override
    public void send(ApplicationSubmittedEvent event) {
        byte[] body;
        try {
            body = objectMapper.writeValueAsBytes(ApplicationSubmittedMessage.from(event));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("접수 이벤트를 JSON으로 만들 수 없습니다.", ex);
        }
        Message message = MessageBuilder.withBody(body)
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                // 소비자가 중복 수신을 걸러낼 수 있도록 eventId를 messageId로도 싣는다.
                .setMessageId(event.eventId().toString())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();

        rabbitTemplate.send(exchange, ApplicationSubmittedMessage.ROUTING_KEY, message);
        log.info("접수 이벤트 발행 eventId={} applicationId={} routingKey={}",
                event.eventId(), event.applicationId(), ApplicationSubmittedMessage.ROUTING_KEY);
    }
}
