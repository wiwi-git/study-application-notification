package com.example.study.notification.config

import com.example.study.notification.adapter.inbound.messaging.ApplicationSubmittedMessage
import com.fasterxml.jackson.databind.ObjectMapper
import org.springframework.amqp.core.Binding
import org.springframework.amqp.core.BindingBuilder
import org.springframework.amqp.core.Queue
import org.springframework.amqp.core.QueueBuilder
import org.springframework.amqp.core.TopicExchange
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.MessageConverter
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class RabbitConfig(
    @Value("\${study.messaging.exchange}") private val exchangeName: String,
    @Value("\${study.messaging.queue}") private val queueName: String,
) {

    @Bean
    fun applicationEventsExchange() = TopicExchange(exchangeName, true, false)

    @Bean
    fun deadLetterExchange() = TopicExchange("$exchangeName.dlx", true, false)

    @Bean
    fun applicationSubmittedQueue(): Queue =
        QueueBuilder.durable(queueName)
            .deadLetterExchange("$exchangeName.dlx")
            .deadLetterRoutingKey(ApplicationSubmittedMessage.ROUTING_KEY)
            .build()

    @Bean
    fun applicationSubmittedDeadLetterQueue(): Queue = QueueBuilder.durable("$queueName.dlq").build()

    @Bean
    fun applicationSubmittedBinding(): Binding =
        BindingBuilder.bind(applicationSubmittedQueue())
            .to(applicationEventsExchange())
            .with(ApplicationSubmittedMessage.ROUTING_KEY)

    @Bean
    fun applicationSubmittedDeadLetterBinding(): Binding =
        BindingBuilder.bind(applicationSubmittedDeadLetterQueue())
            .to(deadLetterExchange())
            .with(ApplicationSubmittedMessage.ROUTING_KEY)

    /** 리스너 메서드 파라미터 타입으로 JSON을 역직렬화한다(발행 측 클래스 이름에 의존하지 않음). */
    @Bean
    fun messageConverter(objectMapper: ObjectMapper): MessageConverter =
        Jackson2JsonMessageConverter(objectMapper)
}
