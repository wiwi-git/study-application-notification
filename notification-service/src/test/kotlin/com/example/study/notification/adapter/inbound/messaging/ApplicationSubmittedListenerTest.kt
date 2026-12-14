package com.example.study.notification.adapter.inbound.messaging

import com.example.study.notification.domain.MailSendResult
import com.example.study.notification.domain.NotificationResult
import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand
import com.example.study.notification.port.inbound.SendApplicationReceivedMailUseCase
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.amqp.AmqpRejectAndDontRequeueException
import org.springframework.amqp.core.MessageBuilder
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationSubmittedListenerTest {

    private class RecordingUseCase : SendApplicationReceivedMailUseCase {
        val commands = mutableListOf<SendApplicationReceivedMailCommand>()

        override fun send(command: SendApplicationReceivedMailCommand): NotificationResult {
            commands += command
            return NotificationResult(command.eventId, command.applicationId, command.email, MailSendResult.Sent("id"))
        }
    }

    private val converter = Jackson2JsonMessageConverter(jacksonObjectMapper())

    /** 브로커에서 받은 AMQP 메시지를 리스너 파라미터 타입으로 변환한다(실행 시 컨테이너가 하는 일과 같다). */
    private fun receive(json: String): ApplicationSubmittedMessage {
        val message = MessageBuilder.withBody(json.toByteArray())
            .setContentType(MessageProperties.CONTENT_TYPE_JSON)
            .build()
        message.messageProperties.inferredArgumentType = ApplicationSubmittedMessage::class.java
        return converter.fromMessage(message) as ApplicationSubmittedMessage
    }

    private fun eventJson(version: Int) = """
        {
          "metadata": {
            "eventId": "b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce",
            "eventType": "study.application.submitted",
            "version": $version,
            "occurredAt": "2026-12-14T00:00:00Z"
          },
          "payload": {
            "applicationId": "918398b1-56fc-4c9a-a589-a594ef26d0fd",
            "applicantName": "김하늘",
            "email": "haneul@example.com"
          }
        }
    """.trimIndent()

    @Test
    fun `수신한 이벤트만으로 신청 ID와 이메일을 읽어 알림 유스케이스를 호출한다`() {
        val useCase = RecordingUseCase()
        val listener = ApplicationSubmittedListener(useCase)

        listener.onApplicationSubmitted(receive(eventJson(version = 1)))

        val command = useCase.commands.single()
        assertEquals(UUID.fromString("b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce"), command.eventId)
        assertEquals(UUID.fromString("918398b1-56fc-4c9a-a589-a594ef26d0fd"), command.applicationId)
        assertEquals("haneul@example.com", command.email)
        assertEquals("김하늘", command.applicantName)
    }

    @Test
    fun `지원하지 않는 버전의 이벤트는 처리하지 않고 재전달 없이 거절한다`() {
        val useCase = RecordingUseCase()
        val listener = ApplicationSubmittedListener(useCase)

        assertThrows<AmqpRejectAndDontRequeueException> {
            listener.onApplicationSubmitted(receive(eventJson(version = 2)))
        }
        assertTrue(useCase.commands.isEmpty())
    }
}
