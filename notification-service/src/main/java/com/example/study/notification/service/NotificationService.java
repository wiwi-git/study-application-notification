package com.example.study.notification.service;

import com.example.study.notification.domain.Mail;
import com.example.study.notification.domain.MailSendResult;
import com.example.study.notification.domain.NotificationResult;
import com.example.study.notification.port.inbound.SendApplicationReceivedMailCommand;
import com.example.study.notification.port.inbound.SendApplicationReceivedMailUseCase;
import com.example.study.notification.port.outbound.MailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService implements SendApplicationReceivedMailUseCase {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final MailSenderPort mailSenderPort;

    public NotificationService(MailSenderPort mailSenderPort) {
        this.mailSenderPort = mailSenderPort;
    }

    @Override
    public NotificationResult send(SendApplicationReceivedMailCommand command) {
        Mail mail = new Mail(
                command.email(),
                "[스터디 모집] 신청이 접수되었습니다",
                command.applicantName() + "님, 스터디 신청이 정상적으로 접수되었습니다.\n"
                        + "신청 번호: " + command.applicationId()
        );

        MailSendResult mailResult;
        try {
            mailResult = mailSenderPort.send(mail);
        } catch (Exception ex) {
            mailResult = new MailSendResult.Failed(
                    ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName());
        }

        NotificationResult result = new NotificationResult(
                command.eventId(), command.applicationId(), command.email(), mailResult);

        switch (mailResult) {
            case MailSendResult.Sent sent -> log.info(
                    "접수 안내 메일 발송 성공 eventId={} applicationId={} email={} messageId={}",
                    command.eventId(), command.applicationId(), command.email(), sent.messageId());
            case MailSendResult.Failed failed -> log.warn(
                    "접수 안내 메일 발송 실패 eventId={} applicationId={} email={} reason={}",
                    command.eventId(), command.applicationId(), command.email(), failed.reason());
        }
        return result;
    }
}
