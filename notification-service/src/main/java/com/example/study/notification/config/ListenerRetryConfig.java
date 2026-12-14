package com.example.study.notification.config;

import java.util.Map;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.amqp.RabbitRetryTemplateCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

/**
 * 리스너 재시도 정책.
 *
 * <p>일시적인 오류는 설정된 횟수만큼 다시 시도하지만, {@link AmqpRejectAndDontRequeueException}
 * (예: 지원하지 않는 이벤트 버전)은 다시 해도 결과가 같으므로 재시도 없이 곧바로 DLQ로 보낸다.
 * 리스너 예외는 ListenerExecutionFailedException으로 감싸져 오므로 원인까지 따라가서 판단한다.
 */
@Configuration
public class ListenerRetryConfig {

    @Bean
    public RabbitRetryTemplateCustomizer skipRetryForRejectedMessages(
            @Value("${spring.rabbitmq.listener.simple.retry.max-attempts:3}") int maxAttempts
    ) {
        return (target, template) -> {
            if (target == RabbitRetryTemplateCustomizer.Target.LISTENER) {
                template.setRetryPolicy(retryPolicy(maxAttempts));
            }
        };
    }

    static SimpleRetryPolicy retryPolicy(int maxAttempts) {
        return new SimpleRetryPolicy(
                maxAttempts,
                Map.of(AmqpRejectAndDontRequeueException.class, false),
                true,
                true
        );
    }

    /** 테스트에서 정책만 따로 확인할 때 쓴다. */
    static RetryTemplate retryTemplate(int maxAttempts) {
        RetryTemplate template = new RetryTemplate();
        template.setRetryPolicy(retryPolicy(maxAttempts));
        return template;
    }
}
