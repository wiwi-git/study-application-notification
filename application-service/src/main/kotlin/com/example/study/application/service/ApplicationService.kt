package com.example.study.application.service

import com.example.study.application.domain.ApplicationSubmittedEvent
import com.example.study.application.domain.StudyApplication
import com.example.study.application.port.inbound.GetApplicationQuery
import com.example.study.application.port.inbound.SubmitApplicationCommand
import com.example.study.application.port.inbound.SubmitApplicationUseCase
import com.example.study.application.port.outbound.LoadApplicationPort
import com.example.study.application.port.outbound.PublishApplicationEventPort
import com.example.study.application.port.outbound.SaveApplicationPort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class ApplicationService(
    private val saveApplicationPort: SaveApplicationPort,
    private val loadApplicationPort: LoadApplicationPort,
    private val publishApplicationEventPort: PublishApplicationEventPort,
) : SubmitApplicationUseCase, GetApplicationQuery {

    /**
     * 신청을 저장하고, 같은 트랜잭션이 커밋된 뒤 접수 이벤트가 발행되도록 예약한다.
     * 저장에서 예외가 나면 발행 예약까지 가지 않고, 이후 롤백되면 예약된 이벤트도 버려진다.
     */
    @Transactional
    override fun submit(command: SubmitApplicationCommand): StudyApplication {
        val application = StudyApplication.submit(command.applicantName, command.email)
        val saved = saveApplicationPort.save(application)
        publishApplicationEventPort.publishAfterCommit(ApplicationSubmittedEvent.of(saved))
        return saved
    }

    @Transactional(readOnly = true)
    override fun getApplication(id: UUID): StudyApplication? = loadApplicationPort.load(id)
}
