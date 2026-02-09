package com.kakaopaysec.ranking.infra.messaging;

import com.kakaopaysec.ranking.domain.ranking.service.RankingService;
import com.kakaopaysec.ranking.domain.stock.entity.StockView;
import com.kakaopaysec.ranking.domain.stock.repository.StockViewRepository;
import com.kakaopaysec.ranking.domain.stock.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StockViewEventListener {

    private final StockViewRepository stockViewRepository;
    private final StockService stockService;

    @RabbitListener(queues = RabbitMQConfig.STOCK_VIEW_QUEUE)
    public void handleViewEvent(StockViewEvent event) {
        try {
            log.debug("Received view event for stock: {}", event.getStockCode());

            // 조회수 증가 및 인기 순위 갱신
            stockService.incrementViewCount(event.getStockCode());

            // 조회 이력 저장
            StockView stockView = StockView.of(event.getStockId());
            stockViewRepository.save(stockView);

            log.debug("Processed view event for stock: {}", event.getStockCode());
        } catch (Exception e) {
            log.error("Failed to handle view event for stock: {}", event.getStockCode(), e);
        }
    }
}
