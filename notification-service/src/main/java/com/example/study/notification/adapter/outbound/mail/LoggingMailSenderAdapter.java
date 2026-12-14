package com.example.study.notification.adapter.outbound.mail;

import com.example.study.notification.domain.Mail;
import com.example.study.notification.domain.MailSendResult;
import com.example.study.notification.port.outbound.MailSenderPort;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** 실제 메일을 보내지 않고 로그로 발송을 시뮬레이션한다. */
@Component
public class LoggingMailSenderAdapter implements MailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingMailSenderAdapter.class);

    @Override
    public MailSendResult send(Mail mail) {
        String messageId = "sim-" + UUID.randomUUID();
        log.info("[메일 시뮬레이션] to={} subject={} messageId={}\n{}", mail.to(), mail.subject(), messageId, mail.body());
        return new MailSendResult.Sent(messageId);
    }
}
