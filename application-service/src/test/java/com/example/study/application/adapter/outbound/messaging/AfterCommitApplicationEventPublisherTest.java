package com.example.study.application.adapter.outbound.messaging;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.study.application.RecordingSendPort;
import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.domain.StudyApplication;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

class AfterCommitApplicationEventPublisherTest {

    private final ApplicationSubmittedEvent event =
            ApplicationSubmittedEvent.of(StudyApplication.submit("김하늘", "haneul@example.com"));

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    @DisplayName("커밋 전에는 보내지 않고 커밋된 뒤에 한 번 보낸다")
    void sendsOnlyAfterCommit() {
        RecordingSendPort sender = new RecordingSendPort();
        AfterCommitApplicationEventPublisher publisher = new AfterCommitApplicationEventPublisher(sender);
        TransactionSynchronizationManager.initSynchronization();

        publisher.publishAfterCommit(event);
        assertTrue(sender.sent.isEmpty(), "커밋 전에는 발행하면 안 된다");

        simulateCommit();

        assertEquals(List.of(event), List.copyOf(sender.sent));
    }

    @Test
    @DisplayName("트랜잭션이 롤백되면 보내지 않는다")
    void doesNotSendOnRollback() {
        RecordingSendPort sender = new RecordingSendPort();
        AfterCommitApplicationEventPublisher publisher = new AfterCommitApplicationEventPublisher(sender);
        TransactionSynchronizationManager.initSynchronization();

        publisher.publishAfterCommit(event);
        simulateRollback();

        assertTrue(sender.sent.isEmpty());
    }

    @Test
    @DisplayName("트랜잭션 밖에서는 발행을 예약하지 않고 예외를 던진다")
    void rejectsOutsideTransaction() {
        RecordingSendPort sender = new RecordingSendPort();
        AfterCommitApplicationEventPublisher publisher = new AfterCommitApplicationEventPublisher(sender);

        assertThrows(IllegalStateException.class, () -> publisher.publishAfterCommit(event));
        assertTrue(sender.sent.isEmpty());
    }

    @Test
    @DisplayName("커밋 후 브로커 전송이 실패해도 예외를 호출자에게 전파하지 않는다")
    void brokerFailureIsNotPropagated() {
        RecordingSendPort sender = new RecordingSendPort(new RuntimeException("broker down"));
        AfterCommitApplicationEventPublisher publisher = new AfterCommitApplicationEventPublisher(sender);
        TransactionSynchronizationManager.initSynchronization();

        publisher.publishAfterCommit(event);

        assertDoesNotThrow(this::simulateCommit);
    }

    private void simulateCommit() {
        List<TransactionSynchronization> synchronizations = TransactionSynchronizationManager.getSynchronizations();
        synchronizations.forEach(TransactionSynchronization::afterCommit);
        synchronizations.forEach(it -> it.afterCompletion(TransactionSynchronization.STATUS_COMMITTED));
    }

    private void simulateRollback() {
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(it -> it.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));
    }
}
