package com.example.study.application.port.inbound

import com.example.study.application.domain.StudyApplication
import java.util.UUID

data class SubmitApplicationCommand(
    val applicantName: String,
    val email: String,
)

/** 신청 접수 유스케이스. */
interface SubmitApplicationUseCase {
    fun submit(command: SubmitApplicationCommand): StudyApplication
}

/** 신청 조회 유스케이스. */
interface GetApplicationQuery {
    fun getApplication(id: UUID): StudyApplication?
}
