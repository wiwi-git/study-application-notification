package com.example.study.application.adapter.inbound.graphql

import com.example.study.application.domain.StudyApplication
import com.example.study.application.port.inbound.GetApplicationQuery
import com.example.study.application.port.inbound.SubmitApplicationCommand
import com.example.study.application.port.inbound.SubmitApplicationUseCase
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.MutationMapping
import org.springframework.graphql.data.method.annotation.QueryMapping
import org.springframework.stereotype.Controller
import java.util.UUID

data class SubmitApplicationInput(
    val applicantName: String,
    val email: String,
)

data class ApplicationResponse(
    val id: String,
    val applicantName: String,
    val email: String,
    val submittedAt: String,
) {
    companion object {
        fun from(application: StudyApplication) = ApplicationResponse(
            id = application.id.toString(),
            applicantName = application.applicantName,
            email = application.email,
            submittedAt = application.submittedAt.toString(),
        )
    }
}

@Controller
class ApplicationGraphQLController(
    private val submitApplicationUseCase: SubmitApplicationUseCase,
    private val getApplicationQuery: GetApplicationQuery,
) {

    @MutationMapping
    fun submitApplication(@Argument input: SubmitApplicationInput): ApplicationResponse {
        val application = submitApplicationUseCase.submit(
            SubmitApplicationCommand(applicantName = input.applicantName, email = input.email),
        )
        return ApplicationResponse.from(application)
    }

    @QueryMapping
    fun application(@Argument id: String): ApplicationResponse? {
        val applicationId = runCatching { UUID.fromString(id) }
            .getOrElse { throw IllegalArgumentException("UUID 형식이 아닙니다: $id") }
        return getApplicationQuery.getApplication(applicationId)?.let(ApplicationResponse::from)
    }
}
