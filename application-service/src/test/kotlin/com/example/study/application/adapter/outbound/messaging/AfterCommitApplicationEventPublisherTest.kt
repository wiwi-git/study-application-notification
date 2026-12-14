package com.example.study.application.adapter.outbound.messaging

import com.example.study.application.RecordingSendPort
import com.example.study.application.domain.ApplicationSubmittedEvent
import com.example.study.application.domain.StudyApplication
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AfterCommitApplicationEventPublisherTest {

    private val event = ApplicationSubmittedEvent.of(StudyApplication.submit("김하늘", "haneul@example.com"))

    @AfterEach
    fun tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization()
        }
    }

    @Test
    fun `커밋 전에는 보내지 않고 커밋된 뒤에 한 번 보낸다`() {
        val sender = RecordingSendPort()
        val publisher = AfterCommitApplicationEventPublisher(sender)
        TransactionSynchronizationManager.initSynchronization()

        publisher.publishAfterCommit(event)
        assertTrue(sender.sent.isEmpty(), "커밋 전에는 발행하면 안 된다")

        simulateCommit()

        assertEquals(listOf(event), sender.sent.toList())
    }

    @Test
    fun `트랜잭션이 롤백되면 보내지 않는다`() {
        val sender = RecordingSendPort()
        val publisher = AfterCommitApplicationEventPublisher(sender)
        TransactionSynchronizationManager.initSynchronization()

        publisher.publishAfterCommit(event)
        simulateRollback()

        assertTrue(sender.sent.isEmpty())
    }

    @Test
    fun `트랜잭션 밖에서는 발행을 예약하지 않고 예외를 던진다`() {
        val sender = RecordingSendPort()
        val publisher = AfterCommitApplicationEventPublisher(sender)

        assertThrows<IllegalStateException> { publisher.publishAfterCommit(event) }
        assertTrue(sender.sent.isEmpty())
    }

    @Test
    fun `커밋 후 브로커 전송이 실패해도 예외를 호출자에게 전파하지 않는다`() {
        val sender = RecordingSendPort(failure = RuntimeException("broker down"))
        val publisher = AfterCommitApplicationEventPublisher(sender)
        TransactionSynchronizationManager.initSynchronization()

        publisher.publishAfterCommit(event)

        assertDoesNotThrow { simulateCommit() }
    }

    private fun simulateCommit() {
        val synchronizations = TransactionSynchronizationManager.getSynchronizations()
        synchronizations.forEach { it.afterCommit() }
        synchronizations.forEach { it.afterCompletion(TransactionSynchronization.STATUS_COMMITTED) }
    }

    private fun simulateRollback() {
        TransactionSynchronizationManager.getSynchronizations()
            .forEach { it.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK) }
    }
}
