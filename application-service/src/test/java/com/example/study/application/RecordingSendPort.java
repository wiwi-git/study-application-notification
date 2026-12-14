package com.example.study.application;

import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.port.outbound.SendApplicationEventPort;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** 브로커 전송을 기록하는 가짜 포트. failure를 주면 브로커 장애를 흉내 낸다. */
public class RecordingSendPort implements SendApplicationEventPort {

    public final List<ApplicationSubmittedEvent> sent = new CopyOnWriteArrayList<>();
    private final RuntimeException failure;

    public RecordingSendPort() {
        this(null);
    }

    public RecordingSendPort(RuntimeException failure) {
        this.failure = failure;
    }

    @Override
    public void send(ApplicationSubmittedEvent event) {
        if (failure != null) {
            throw failure;
        }
        sent.add(event);
    }
}
