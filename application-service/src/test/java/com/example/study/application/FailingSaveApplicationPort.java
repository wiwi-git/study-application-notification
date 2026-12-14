package com.example.study.application;

import com.example.study.application.domain.StudyApplication;
import com.example.study.application.port.outbound.SaveApplicationPort;

/** 항상 저장에 실패하는 가짜 저장소. */
public class FailingSaveApplicationPort implements SaveApplicationPort {

    @Override
    public StudyApplication save(StudyApplication application) {
        throw new IllegalStateException("DB 저장 실패");
    }
}
