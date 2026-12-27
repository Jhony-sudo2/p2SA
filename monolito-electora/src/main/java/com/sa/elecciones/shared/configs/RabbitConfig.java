package com.sa.elecciones.shared.configs;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** El intercambio y la cola del evento que consume el monolito. Cada consumidor declara las suyas. */
@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "elecciones.exchange";
    public static final String REVISION_RESUELTA_KEY = "revision.resuelta";
    public static final String ELECCION_PROGRAMADA_KEY = "eleccion.programada";
    public static final String ELECCION_ABIERTA_KEY = "eleccion.abierta";
    public static final String ELECCION_CERRADA_KEY = "eleccion.cerrada";

    public static final String RESULTADOS_DEFINITIVOS_QUEUE = "monolito.resultados-definitivos-publicados.queue";
    public static final String RESULTADOS_DEFINITIVOS_KEY = "resultados.definitivos-publicados";

    public static final String DLX = "elecciones.dlx";
    public static final String DLQ = "elecciones.monolito.dlq";

    @Bean
    DirectExchange eleccionesExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    Queue resultadosDefinitivosQueue() {
        return QueueBuilder.durable(RESULTADOS_DEFINITIVOS_QUEUE)
                .deadLetterExchange(DLX)
                .deadLetterRoutingKey(DLQ)
                .build();
    }

    @Bean
    Binding resultadosDefinitivosBinding() {
        return BindingBuilder.bind(resultadosDefinitivosQueue())
                .to(eleccionesExchange())
                .with(RESULTADOS_DEFINITIVOS_KEY);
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
