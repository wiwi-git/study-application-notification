package com.example.study.application.adapter.inbound.graphql;

import com.example.study.application.domain.StudyApplication;

public record ApplicationResponse(String id, String applicantName, String email, String submittedAt) {

    public static ApplicationResponse from(StudyApplication application) {
        return new ApplicationResponse(
                application.id().toString(),
                application.applicantName(),
                application.email(),
                application.submittedAt().toString()
        );
    }
}
