package com.example.study.application.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    /** 접수 이벤트를 발행하는 토픽 익스체인지. 큐는 구독하는 쪽(알림 서비스)이 선언한다. */
    @Bean
    public TopicExchange applicationEventsExchange(@Value("${study.messaging.exchange}") String exchange) {
        return new TopicExchange(exchange, true, false);
    }
}
