package com.sa.votacion.shared.configs;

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
    public static final String ELECCION_PROGRAMADA_QUEUE = "votacion.eleccion-programada.queue";
    public static final String ELECCION_PROGRAMADA_KEY = "eleccion.programada";
    public static final String ELECCION_ABIERTA_QUEUE = "votacion.eleccion-abierta.queue";
    public static final String ELECCION_ABIERTA_KEY = "eleccion.abierta";
    public static final String ELECCION_CERRADA_QUEUE = "votacion.eleccion-cerrada.queue";
    public static final String ELECCION_CERRADA_KEY = "eleccion.cerrada";
    public static final String RESULTADOS_DEFINITIVOS_KEY = "resultados.definitivos-publicados";

    public static final String DLX = "elecciones.dlx";
    public static final String DLQ = "elecciones.votacion.dlq";

    @Bean
    DirectExchange eleccionesExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    Queue eleccionProgramadaQueue() {
        return QueueBuilder.durable(ELECCION_PROGRAMADA_QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding eleccionProgramadaBinding() {
        return BindingBuilder.bind(eleccionProgramadaQueue())
                .to(eleccionesExchange())
                .with(ELECCION_PROGRAMADA_KEY);
    }

    @Bean
    Queue eleccionAbiertaQueue() {
        return QueueBuilder.durable(ELECCION_ABIERTA_QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding eleccionAbiertaBinding() {
        return BindingBuilder.bind(eleccionAbiertaQueue())
                .to(eleccionesExchange())
                .with(ELECCION_ABIERTA_KEY);
    }

    @Bean
    Queue eleccionCerradaQueue() {
        return QueueBuilder.durable(ELECCION_CERRADA_QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding eleccionCerradaBinding() {
        return BindingBuilder.bind(eleccionCerradaQueue())
                .to(eleccionesExchange())
                .with(ELECCION_CERRADA_KEY);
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
