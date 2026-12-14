package com.example.study.application.adapter.outbound.messaging;

import com.example.study.application.domain.ApplicationSubmittedEvent;
import com.example.study.application.port.outbound.PublishApplicationEventPort;
import com.example.study.application.port.outbound.SendApplicationEventPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 트랜잭션 커밋 이후에만 이벤트를 브로커로 보낸다.
 *
 * <ul>
 *   <li>활성 트랜잭션에 afterCommit 콜백을 등록하고, 콜백 안에서 {@link SendApplicationEventPort}를 호출한다.</li>
 *   <li>롤백되면 afterCommit이 호출되지 않으므로 이벤트는 발행되지 않는다.</li>
 *   <li>트랜잭션 밖에서 호출되면 커밋을 보장할 수 없으므로 발행하지 않고 예외를 던진다.</li>
 * </ul>
 */
@Component
public class AfterCommitApplicationEventPublisher implements PublishApplicationEventPort {

    private static final Logger log = LoggerFactory.getLogger(AfterCommitApplicationEventPublisher.class);

    private final SendApplicationEventPort sendApplicationEventPort;

    public AfterCommitApplicationEventPublisher(SendApplicationEventPort sendApplicationEventPort) {
        this.sendApplicationEventPort = sendApplicationEventPort;
    }

    @Override
    public void publishAfterCommit(ApplicationSubmittedEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("접수 이벤트는 신청 저장 트랜잭션 안에서만 예약할 수 있습니다.");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    sendApplicationEventPort.send(event);
                } catch (Exception ex) {
                    // 커밋은 이미 끝났으므로 여기서 예외를 던져도 신청은 되돌릴 수 없다.
                    // 유실 방지는 README의 Transactional Outbox 설계로 보완한다.
                    log.error("접수 이벤트 발행 실패 eventId={} applicationId={}",
                            event.eventId(), event.applicationId(), ex);
                }
            }

            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    log.info("트랜잭션 롤백으로 접수 이벤트를 발행하지 않음 applicationId={}", event.applicationId());
                }
            }
        });
    }
}
