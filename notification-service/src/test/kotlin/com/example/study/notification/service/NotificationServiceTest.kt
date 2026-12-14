package com.example.study.notification.service

import com.example.study.notification.domain.Mail
import com.example.study.notification.domain.MailSendResult
import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand
import com.example.study.notification.port.outbound.MailSenderPort
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@ExtendWith(OutputCaptureExtension::class)
class NotificationServiceTest {

    private class RecordingMailSender(private val failure: Exception? = null) : MailSenderPort {
        val mails = mutableListOf<Mail>()

        override fun send(mail: Mail): MailSendResult {
            failure?.let { throw it }
            mails += mail
            return MailSendResult.Sent("test-message-id")
        }
    }

    private val command = SendApplicationReceivedMailCommand(
        eventId = UUID.fromString("b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce"),
        applicationId = UUID.fromString("918398b1-56fc-4c9a-a589-a594ef26d0fd"),
        applicantName = "김하늘",
        email = "haneul@example.com",
    )

    @Test
    fun `이벤트의 이메일로 접수 안내 메일을 보내고 성공 결과를 로그로 남긴다`(output: CapturedOutput) {
        val sender = RecordingMailSender()

        val result = NotificationService(sender).send(command)

        val mail = sender.mails.single()
        assertEquals("haneul@example.com", mail.to)
        assertTrue(mail.body.contains("918398b1-56fc-4c9a-a589-a594ef26d0fd"))
        assertTrue(result.succeeded)
        assertTrue(output.out.contains("접수 안내 메일 발송 성공"))
        assertTrue(output.out.contains("applicationId=918398b1-56fc-4c9a-a589-a594ef26d0fd"))
        assertTrue(output.out.contains("email=haneul@example.com"))
    }

    @Test
    fun `메일 발송이 실패하면 실패 결과를 로그로 남긴다`(output: CapturedOutput) {
        val sender = RecordingMailSender(failure = RuntimeException("SMTP timeout"))

        val result = NotificationService(sender).send(command)

        assertFalse(result.succeeded)
        assertEquals(MailSendResult.Failed("SMTP timeout"), result.mailResult)
        assertTrue(output.out.contains("접수 안내 메일 발송 실패"))
        assertTrue(output.out.contains("reason=SMTP timeout"))
    }
}
