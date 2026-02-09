package com.kakaopaysec.ranking.infra.messaging;

import com.kakaopaysec.ranking.domain.ranking.service.RankingService;
import com.kakaopaysec.ranking.domain.stock.entity.Stock;
import com.kakaopaysec.ranking.domain.stock.repository.StockRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RankingUpdateEventListener {

    private final StockRepository stockRepository;
    private final RankingService rankingService;

    @RabbitListener(queues = RabbitMQConfig.RANKING_UPDATE_QUEUE)
    public void handleRankingUpdate(RankingUpdateEvent event) {
        try {
            log.debug("Received ranking update event for stock: {}", event.getStockCode());

            Stock stock = stockRepository.findByCode(event.getStockCode())
                    .orElseThrow(() -> new IllegalArgumentException("Stock not found: " + event.getStockCode()));

            rankingService.updateStockRanking(stock);

            log.debug("Processed ranking update for stock: {}", event.getStockCode());
        } catch (Exception e) {
            log.error("Failed to handle ranking update for stock: {}", event.getStockCode(), e);
        }
    }
}
