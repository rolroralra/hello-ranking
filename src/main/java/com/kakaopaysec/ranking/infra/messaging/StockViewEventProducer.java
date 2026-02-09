package com.kakaopaysec.ranking.infra.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StockViewEventProducer {

    private final RabbitTemplate rabbitTemplate;

    public void sendViewEvent(Long stockId, String stockCode) {
        StockViewEvent event = new StockViewEvent(stockId, stockCode);
        rabbitTemplate.convertAndSend(RabbitMQConfig.STOCK_VIEW_QUEUE, event);
        log.debug("Sent view event for stock: {}", stockCode);
    }
}
