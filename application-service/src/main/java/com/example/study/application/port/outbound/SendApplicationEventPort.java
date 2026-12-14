package com.example.study.application.port.outbound;

import com.example.study.application.domain.ApplicationSubmittedEvent;

/** 브로커로 이벤트를 즉시 전송하는 포트. 커밋 시점 제어는 {@link PublishApplicationEventPort} 구현이 맡는다. */
public interface SendApplicationEventPort {

    void send(ApplicationSubmittedEvent event);
}
