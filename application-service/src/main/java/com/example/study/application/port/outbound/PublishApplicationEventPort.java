package com.example.study.application.port.outbound;

import com.example.study.application.domain.ApplicationSubmittedEvent;

/**
 * 접수 이벤트 발행 포트.
 *
 * <p>구현체는 현재 트랜잭션이 커밋된 뒤에만 이벤트를 브로커로 보내야 한다.
 * 트랜잭션이 롤백되면 이벤트는 버려진다.
 */
public interface PublishApplicationEventPort {

    void publishAfterCommit(ApplicationSubmittedEvent event);
}
