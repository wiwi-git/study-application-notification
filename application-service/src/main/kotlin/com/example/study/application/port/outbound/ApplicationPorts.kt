package com.example.study.application.port.outbound

import com.example.study.application.domain.ApplicationSubmittedEvent
import com.example.study.application.domain.StudyApplication
import java.util.UUID

/** 신청 저장 포트. */
interface SaveApplicationPort {
    fun save(application: StudyApplication): StudyApplication
}

/** 신청 조회 포트. */
interface LoadApplicationPort {
    fun load(id: UUID): StudyApplication?
}

/**
 * 접수 이벤트 발행 포트.
 *
 * 구현체는 현재 트랜잭션이 커밋된 뒤에만 이벤트를 브로커로 보내야 한다.
 * 트랜잭션이 롤백되면 이벤트는 버려진다.
 */
interface PublishApplicationEventPort {
    fun publishAfterCommit(event: ApplicationSubmittedEvent)
}

/** 브로커로 이벤트를 즉시 전송하는 포트. 커밋 시점 제어는 [PublishApplicationEventPort] 구현이 맡는다. */
interface SendApplicationEventPort {
    fun send(event: ApplicationSubmittedEvent)
}
