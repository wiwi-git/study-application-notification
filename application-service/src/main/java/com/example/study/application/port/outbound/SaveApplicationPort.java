package com.example.study.application.port.outbound;

import com.example.study.application.domain.StudyApplication;

/** 신청 저장 포트. */
public interface SaveApplicationPort {

    StudyApplication save(StudyApplication application);
}
