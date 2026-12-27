package com.sa.elecciones.shared.configs;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Solo el intercambio: cada consumidor declara su propia cola y la enlaza. */
@Configuration
public class RabbitConfig {
    public static final String EXCHANGE = "elecciones.exchange";
    public static final String REVISION_RESUELTA_KEY = "revision.resuelta";

    @Bean
    DirectExchange eleccionesExchange() {
        return new DirectExchange(EXCHANGE);
    }

    @Bean
    MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
