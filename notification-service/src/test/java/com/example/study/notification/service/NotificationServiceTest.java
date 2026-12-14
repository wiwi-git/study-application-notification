package com.example.study.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.study.notification.domain.Mail;
import com.example.study.notification.domain.MailSendResult;
import com.example.study.notification.domain.NotificationResult;
import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand;
import com.example.study.notification.port.outbound.MailSenderPort;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class NotificationServiceTest {

    private static class RecordingMailSender implements MailSenderPort {
        final List<Mail> mails = new ArrayList<>();
        private final RuntimeException failure;

        RecordingMailSender() {
            this(null);
        }

        RecordingMailSender(RuntimeException failure) {
            this.failure = failure;
        }

        @Override
        public MailSendResult send(Mail mail) {
            if (failure != null) {
                throw failure;
            }
            mails.add(mail);
            return new MailSendResult.Sent("test-message-id");
        }
    }

    private final SendApplicationReceivedMailCommand command = new SendApplicationReceivedMailCommand(
            UUID.fromString("b1a0f830-2e0d-4a97-a45d-77bf58bcf0ce"),
            UUID.fromString("918398b1-56fc-4c9a-a589-a594ef26d0fd"),
            "김하늘",
            "haneul@example.com"
    );

    @Test
    @DisplayName("이벤트의 이메일로 접수 안내 메일을 보내고 성공 결과를 로그로 남긴다")
    void sendsMail(CapturedOutput output) {
        RecordingMailSender sender = new RecordingMailSender();

        NotificationResult result = new NotificationService(sender).send(command);

        assertEquals(1, sender.mails.size());
        Mail mail = sender.mails.get(0);
        assertEquals("haneul@example.com", mail.to());
        assertTrue(mail.body().contains("918398b1-56fc-4c9a-a589-a594ef26d0fd"));
        assertTrue(result.succeeded());
        assertTrue(output.getOut().contains("접수 안내 메일 발송 성공"));
        assertTrue(output.getOut().contains("applicationId=918398b1-56fc-4c9a-a589-a594ef26d0fd"));
        assertTrue(output.getOut().contains("email=haneul@example.com"));
    }

    @Test
    @DisplayName("메일 발송이 실패하면 실패 결과를 로그로 남긴다")
    void logsFailure(CapturedOutput output) {
        RecordingMailSender sender = new RecordingMailSender(new RuntimeException("SMTP timeout"));

        NotificationResult result = new NotificationService(sender).send(command);

        assertFalse(result.succeeded());
        assertEquals(new MailSendResult.Failed("SMTP timeout"), result.mailResult());
        assertTrue(output.getOut().contains("접수 안내 메일 발송 실패"));
        assertTrue(output.getOut().contains("reason=SMTP timeout"));
    }
}
