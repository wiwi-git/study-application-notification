package com.example.study.application.adapter.inbound.graphql;

import com.example.study.application.domain.StudyApplication;
import com.example.study.application.port.inbound.GetApplicationQuery;
import com.example.study.application.port.inbound.SubmitApplicationCommand;
import com.example.study.application.port.inbound.SubmitApplicationUseCase;
import java.util.UUID;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
public class ApplicationGraphQLController {

    private final SubmitApplicationUseCase submitApplicationUseCase;
    private final GetApplicationQuery getApplicationQuery;

    public ApplicationGraphQLController(
            SubmitApplicationUseCase submitApplicationUseCase,
            GetApplicationQuery getApplicationQuery
    ) {
        this.submitApplicationUseCase = submitApplicationUseCase;
        this.getApplicationQuery = getApplicationQuery;
    }

    @MutationMapping
    public ApplicationResponse submitApplication(@Argument SubmitApplicationInput input) {
        StudyApplication application = submitApplicationUseCase.submit(
                new SubmitApplicationCommand(input.applicantName(), input.email())
        );
        return ApplicationResponse.from(application);
    }

    /** 없는 신청이면 null을 돌려주고, GraphQL 응답에서는 application: null이 된다. */
    @QueryMapping
    public ApplicationResponse application(@Argument String id) {
        UUID applicationId;
        try {
            applicationId = UUID.fromString(id);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("UUID 형식이 아닙니다: " + id);
        }
        return getApplicationQuery.getApplication(applicationId)
                .map(ApplicationResponse::from)
                .orElse(null);
    }
}
