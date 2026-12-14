package com.example.study.notification.adapter.inbound.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.study.notification.domain.MailSendResult;
import com.example.study.notification.domain.NotificationResult;
import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand;
import com.example.study.notification.port.inbound.SendApplicationReceivedMailUseCase;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;

class ApplicationSubmittedListenerTest {

    private static class RecordingUseCase implements SendApplicationReceivedMailUseCase {
        final List<SendApplicationReceivedMailCommand> commands = new ArrayList<>();

        @Override
        public NotificationResult send(SendApplicationReceivedMailCommand command) {
            commands.add(command);
            return new NotificationResult(command.eventId(), command.applicationId(), command.email(),
                    new MailSendResult.Sent("id"));
        }
    }

    private final Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(new ObjectMapper());

    /** 브로커에서 받은 AMQP 메시지를 리스너 파라미터 타입으로 변환한다(실행 시 컨테이너가 하는 일과 같다). */
    private ApplicationSubmittedMessage receive(String json) {
        Message message = MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .build();
        message.getMessageProperties().setInferredArgumentType(ApplicationSubmittedMessage.class);
        return (ApplicationSubmittedMessage) converter.fromMessage(message);
    }

    private String eventJson(int version) {
        return """
                {
                  "metadata": {
                    "eventId": "b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce",
                    "eventType": "study.application.submitted",
                    "version": %d,
                    "occurredAt": "2026-12-14T00:00:00Z"
                  },
                  "payload": {
                    "applicationId": "918398b1-56fc-4c9a-a589-a594ef26d0fd",
                    "applicantName": "김하늘",
                    "email": "haneul@example.com"
                  }
                }
                """.formatted(version);
    }

    @Test
    @DisplayName("수신한 이벤트만으로 신청 ID와 이메일을 읽어 알림 유스케이스를 호출한다")
    void readsEvent() {
        RecordingUseCase useCase = new RecordingUseCase();
        ApplicationSubmittedListener listener = new ApplicationSubmittedListener(useCase);

        listener.onApplicationSubmitted(receive(eventJson(1)));

        assertEquals(1, useCase.commands.size());
        SendApplicationReceivedMailCommand command = useCase.commands.get(0);
        assertEquals(UUID.fromString("b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce"), command.eventId());
        assertEquals(UUID.fromString("918398b1-56fc-4c9a-a589-a594ef26d0fd"), command.applicationId());
        assertEquals("haneul@example.com", command.email());
        assertEquals("김하늘", command.applicantName());
    }

    @Test
    @DisplayName("지원하지 않는 버전의 이벤트는 처리하지 않고 재전달 없이 거절한다")
    void rejectsUnsupportedVersion() {
        RecordingUseCase useCase = new RecordingUseCase();
        ApplicationSubmittedListener listener = new ApplicationSubmittedListener(useCase);

        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> listener.onApplicationSubmitted(receive(eventJson(2))));
        assertTrue(useCase.commands.isEmpty());
    }
}
