package com.example.study.notification.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.retry.support.RetryTemplate;

class ListenerRetryConfigTest {

    private final RetryTemplate template = ListenerRetryConfig.retryTemplate(3);

    @Test
    @DisplayName("일시적인 오류는 설정된 횟수(3회)만큼 시도한다")
    void retriesTransientFailure() {
        AtomicInteger attempts = new AtomicInteger();

        assertThrows(ListenerExecutionFailedException.class, () -> template.execute(ctx -> {
            attempts.incrementAndGet();
            throw new ListenerExecutionFailedException("listener failed", new RuntimeException("SMTP timeout"));
        }));

        assertEquals(3, attempts.get());
    }

    @Test
    @DisplayName("재전달 거절 예외(미지원 버전)는 한 번만 시도하고 바로 포기한다")
    void doesNotRetryRejectedMessage() {
        AtomicInteger attempts = new AtomicInteger();

        assertThrows(ListenerExecutionFailedException.class, () -> template.execute(ctx -> {
            attempts.incrementAndGet();
            throw new ListenerExecutionFailedException("listener failed",
                    new AmqpRejectAndDontRequeueException("지원하지 않는 이벤트 버전입니다: 2"));
        }));

        assertEquals(1, attempts.get());
    }
}
