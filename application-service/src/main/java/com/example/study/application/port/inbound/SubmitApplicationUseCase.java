package com.example.study.application.port.inbound;

import com.example.study.application.domain.StudyApplication;

/** 신청 접수 유스케이스. */
public interface SubmitApplicationUseCase {

    StudyApplication submit(SubmitApplicationCommand command);
}
