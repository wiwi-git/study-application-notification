package com.example.study.notification.config;

import com.example.study.notification.adapter.inbound.messaging.ApplicationSubmittedMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    private final String exchangeName;
    private final String queueName;

    public RabbitConfig(
            @Value("${study.messaging.exchange}") String exchangeName,
            @Value("${study.messaging.queue}") String queueName
    ) {
        this.exchangeName = exchangeName;
        this.queueName = queueName;
    }

    @Bean
    public TopicExchange applicationEventsExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public TopicExchange deadLetterExchange() {
        return new TopicExchange(exchangeName + ".dlx", true, false);
    }

    @Bean
    public Queue applicationSubmittedQueue() {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(exchangeName + ".dlx")
                .deadLetterRoutingKey(ApplicationSubmittedMessage.ROUTING_KEY)
                .build();
    }

    @Bean
    public Queue applicationSubmittedDeadLetterQueue() {
        return QueueBuilder.durable(queueName + ".dlq").build();
    }

    @Bean
    public Binding applicationSubmittedBinding() {
        return BindingBuilder.bind(applicationSubmittedQueue())
                .to(applicationEventsExchange())
                .with(ApplicationSubmittedMessage.ROUTING_KEY);
    }

    @Bean
    public Binding applicationSubmittedDeadLetterBinding() {
        return BindingBuilder.bind(applicationSubmittedDeadLetterQueue())
                .to(deadLetterExchange())
                .with(ApplicationSubmittedMessage.ROUTING_KEY);
    }

    /** 리스너 메서드 파라미터 타입으로 JSON을 역직렬화한다(발행 측 클래스 이름에 의존하지 않음). */
    @Bean
    public MessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
