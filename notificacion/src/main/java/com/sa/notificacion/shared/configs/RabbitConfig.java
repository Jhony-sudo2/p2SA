package com.sa.notificacion.shared.configs;


import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "elecciones.exchange";
    public static final String REVISION_RESUELTA_QUEUE = "notificaciones.revision-resuelta.queue";
    public static final String REVISION_RESUELTA_KEY = "revision.resuelta";

    public static final String EMPADRONAMIENTO_CONFIRMADO_QUEUE = "notificaciones.empadronamiento-confirmado.queue";
    public static final String EMPADRONAMIENTO_CONFIRMADO_KEY = "empadronamiento.confirmado";

    public static final String DLX = "elecciones.dlx";
    public static final String DLQ = "elecciones.notificaciones.dlq";

    @Bean
    DirectExchange eleccionesExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    Queue revisionResueltaQueue() {
        return QueueBuilder.durable(REVISION_RESUELTA_QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding revisionResueltaBinding() {
        return BindingBuilder.bind(revisionResueltaQueue())
                .to(eleccionesExchange())
                .with(REVISION_RESUELTA_KEY);
    }

    @Bean
    Queue empadronamientoConfirmadoQueue() {
        return QueueBuilder.durable(EMPADRONAMIENTO_CONFIRMADO_QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding empadronamientoConfirmadoBinding() {
        return BindingBuilder.bind(empadronamientoConfirmadoQueue())
                .to(eleccionesExchange())
                .with(EMPADRONAMIENTO_CONFIRMADO_KEY);
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(DLX);
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(DLQ);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
