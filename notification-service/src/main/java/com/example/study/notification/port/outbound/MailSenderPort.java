package com.example.study.notification.port.outbound;

import com.example.study.notification.domain.Mail;
import com.example.study.notification.domain.MailSendResult;

/** 메일 발송 포트. 실제 메일 연동 대신 시뮬레이션 어댑터를 붙인다. */
public interface MailSenderPort {

    MailSendResult send(Mail mail);
}
