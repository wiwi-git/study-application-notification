package com.example.study.notification.adapter.inbound.messaging;

import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand;
import com.example.study.notification.port.inbound.SendApplicationReceivedMailUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/** RabbitMQ 접수 이벤트를 받아 알림 유스케이스로 넘기는 인바운드 어댑터. */
@Component
public class ApplicationSubmittedListener {

    private static final Logger log = LoggerFactory.getLogger(ApplicationSubmittedListener.class);

    private final SendApplicationReceivedMailUseCase sendApplicationReceivedMailUseCase;

    public ApplicationSubmittedListener(SendApplicationReceivedMailUseCase sendApplicationReceivedMailUseCase) {
        this.sendApplicationReceivedMailUseCase = sendApplicationReceivedMailUseCase;
    }

    @RabbitListener(queues = "${study.messaging.queue}")
    public void onApplicationSubmitted(ApplicationSubmittedMessage message) {
        ApplicationSubmittedMessage.Metadata metadata = message.metadata();
        log.info("접수 이벤트 수신 eventId={} version={}", metadata.eventId(), metadata.version());

        if (metadata.version() != ApplicationSubmittedMessage.SUPPORTED_VERSION) {
            // 재시도해도 처리할 수 없는 메시지이므로 다시 큐에 넣지 않고 DLQ로 보낸다.
            throw new AmqpRejectAndDontRequeueException(
                    "지원하지 않는 이벤트 버전입니다: " + metadata.version() + " (eventId=" + metadata.eventId() + ")");
        }

        ApplicationSubmittedMessage.Payload payload = message.payload();
        sendApplicationReceivedMailUseCase.send(new SendApplicationReceivedMailCommand(
                metadata.eventId(),
                payload.applicationId(),
                payload.applicantName(),
                payload.email()
        ));
    }
}
