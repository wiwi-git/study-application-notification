package com.example.study.application;

import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.port.outbound.PublishApplicationEventPort;
import java.util.ArrayList;
import java.util.List;

/** 발행 예약을 기록만 하는 가짜 포트. */
public class RecordingPublishPort implements PublishApplicationEventPort {

    public final List<ApplicationSubmittedEvent> events = new ArrayList<>();

    @Override
    public void publishAfterCommit(ApplicationSubmittedEvent event) {
        events.add(event);
    }
}
