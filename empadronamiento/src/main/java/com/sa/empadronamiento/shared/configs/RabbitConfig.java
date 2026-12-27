package com.sa.empadronamiento.shared.configs;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {
  public static final String EXCHANGE = "elecciones.exchange";
  public static final String EMPADRONAMIENTO_CONFIRMADO_KEY = "empadronamiento.confirmado";

  @Bean
  DirectExchange eleccionesExchange() {
    return new DirectExchange(EXCHANGE);
  }

  @Bean
  MessageConverter jsonMessageConverter() {
    return new JacksonJsonMessageConverter();
  }
}
