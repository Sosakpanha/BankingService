package com.banking.notification.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration
 * Sets up queues, exchanges, and DLQ (Dead Letter Queue)
 */
@Configuration
public class RabbitMQConfig {

    // Queue names
    public static final String PAYMENT_QUEUE = "payment.notifications";
    public static final String PAYMENT_DLQ = "payment.notifications.dlq";

    // Exchange names
    public static final String PAYMENT_EXCHANGE = "payment.exchange";
    public static final String DLX_EXCHANGE = "dlx.exchange";

    /**
     * Main queue for payment notifications
     * With DLQ configuration
     */
    @Bean
    public Queue paymentQueue() {
        return QueueBuilder.durable(PAYMENT_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", PAYMENT_DLQ)
                .build();
    }

    /**
     * Dead Letter Queue
     * Messages go here after max retries exceeded
     */
    @Bean
    public Queue paymentDLQ() {
        return QueueBuilder.durable(PAYMENT_DLQ).build();
    }

    /**
     * Exchange for payment events
     */
    @Bean
    public TopicExchange paymentExchange() {
        return new TopicExchange(PAYMENT_EXCHANGE);
    }

    /**
     * Dead Letter Exchange
     */
    @Bean
    public DirectExchange dlxExchange() {
        return new DirectExchange(DLX_EXCHANGE);
    }

    /**
     * Bind payment queue to exchange
     */
    @Bean
    public Binding paymentBinding() {
        return BindingBuilder
                .bind(paymentQueue())
                .to(paymentExchange())
                .with("payment.#");
    }

    /**
     * Bind DLQ to DLX
     */
    @Bean
    public Binding dlqBinding() {
        return BindingBuilder
                .bind(paymentDLQ())
                .to(dlxExchange())
                .with(PAYMENT_DLQ);
    }

    /**
     * JSON message converter
     */
    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * RabbitTemplate with JSON converter
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }

    /**
     * Listener container factory with retry configuration
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(messageConverter());
        return factory;
    }
}
