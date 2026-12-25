package com.sa.elecciones.elections.infrastructure.events;

import org.springframework.amqp.rabbit.core.RabbitTemplate;

import com.sa.elecciones.shared.configs.RabbitConfig;

public class RevisionResueltaPublisher {
    private final RabbitTemplate rabbitTemplate;

    public RevisionResueltaPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void send(RevisionResueltaEvent event){
        rabbitTemplate.convertAndSend(RabbitConfig.EXCHANGE,RabbitConfig.ROUTING_KEY,event);
    }
    
}
